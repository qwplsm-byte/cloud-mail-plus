package com.cloudmail.app

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

/**
 * 后台定期检查新邮件（WorkManager 最短间隔 15 分钟）。
 * 依赖 App 内开启通知时写入的 token / 服务器地址 / 已见最大 emailId。
 */
class MailSyncWorker(appContext: Context, params: WorkerParameters) : Worker(appContext, params) {
    override fun doWork(): Result {
        val ctx = applicationContext
        val prefs = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        if (!prefs.getBoolean("enabled", false)) return Result.success()
        val token = syncStore.read(ctx) ?: return Result.success()
        val base = (prefs.getString("base", "") ?: "").trimEnd('/')
        if (base.isEmpty()) return Result.success()

        val list = fetch(base, token) ?: return Result.retry()
        val maxId = list.maxOfOrNull { it.id } ?: 0L
        val lastId = prefs.getLong("lastId", 0L)
        if (lastId <= 0L) {
            prefs.edit().putLong("lastId", maxId).apply()
            return Result.success()
        }
        val fresh = list.filter { it.unread == 0 && it.id > lastId }
        if (fresh.isNotEmpty()) {
            fresh.take(3).forEach { mail ->
                MailNotifications.show(
                    ctx,
                    mail.name.ifBlank { mail.from },
                    mail.subject.ifBlank { "(无主题)" },
                    MailNotifications.newId()
                )
            }
            if (fresh.size > 3) {
                MailNotifications.show(
                    ctx, "新邮件", "还有 ${fresh.size - 3} 封未读邮件", MailNotifications.newId()
                )
            }
        }
        prefs.edit().putLong("lastId", maxOf(lastId, maxId)).apply()
        return Result.success()
    }

    private data class Mail(val id: Long, val from: String, val name: String, val subject: String, val unread: Int)

    private fun fetch(base: String, token: String): List<Mail>? {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL("$base/email/list?accountId=0&allReceive=1&type=0&timeSort=0&full=0&size=10")
            conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 15000
            conn.readTimeout = 15000
            conn.setRequestProperty("Authorization", token)
            conn.setRequestProperty("Accept", "application/json")
            if (conn.responseCode != 200) {
                return if (conn.responseCode == 401) emptyList() else null
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            if (json.optInt("code", -1) != 200) return emptyList()
            val arr = json.optJSONObject("data")?.optJSONArray("list") ?: return emptyList()
            val out = ArrayList<Mail>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out.add(
                    Mail(
                        id = o.optLong("emailId", 0L),
                        from = o.optString("sendEmail"),
                        name = o.optString("name"),
                        subject = o.optString("subject"),
                        unread = o.optInt("unread", 1)
                    )
                )
            }
            out
        } catch (e: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    companion object {
        private const val PREF = "cm_mail_sync"
        private const val WORK = "mail_sync"

        fun prefs(ctx: Context) = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)

        fun schedule(ctx: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequest.Builder(MailSyncWorker::class.java, 15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
        }

        fun cancel(ctx: Context) {
            WorkManager.getInstance(ctx).cancelUniqueWork(WORK)
        }
    }
}

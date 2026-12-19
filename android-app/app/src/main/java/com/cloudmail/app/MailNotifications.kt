package com.cloudmail.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

/** 新邮件通知：通道 + 点击打开 App */
object MailNotifications {
    private const val CHANNEL_ID = "new_mail_alerts"
    private const val LEGACY_CHANNEL_ID = "new_mail"

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val mgr = ctx.getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(CHANNEL_ID, "新邮件", NotificationManager.IMPORTANCE_HIGH)
            channel.description = "收到新邮件时在通知栏提醒"
            channel.setShowBadge(true)
            mgr.createNotificationChannel(channel)
            // v1.8 创建的旧通道默认重要性，删掉避免用户在设置里看到两个通道
            mgr.deleteNotificationChannel(LEGACY_CHANNEL_ID)
        }
    }

    fun show(ctx: Context, title: String, body: String, id: Int) {
        ensureChannel(ctx)
        val mgr = NotificationManagerCompat.from(ctx)
        if (!mgr.areNotificationsEnabled()) return
        val intent = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pending = PendingIntent.getActivity(
            ctx, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_mail_notify)
            .setContentTitle(title.ifBlank { "新邮件" })
            .setContentText(body.ifBlank { "你收到一封新邮件" })
            .setStyle(NotificationCompat.BigTextStyle().bigText(body.ifBlank { "你收到一封新邮件" }))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pending)
        try {
            mgr.notify(id, builder.build())
        } catch (e: SecurityException) {
            // 没有通知权限时静默失败
        }
    }

    fun newId(): Int = (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
}

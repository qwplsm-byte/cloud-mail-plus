package com.cloudmail.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.hardware.fingerprint.FingerprintManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.MediaStore
import android.util.Base64
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators
import androidx.biometric.BiometricPrompt
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import androidx.webkit.WebViewAssetLoader
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * 纯 WebView 壳：页面来自 assets/web（通过 WebViewAssetLoader 映射成 https 源，
 * 这样 localStorage / 相对路径都正常），系统栏使用沉浸式，安全区高度注入 CSS 变量。
 */
class MainActivity : FragmentActivity() {

    private lateinit var web: WebView
    private val assetLoader by lazy {
        WebViewAssetLoader.Builder()
            .setDomain(DOMAIN)
            .addPathHandler("/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()
    }

    private var safeTop = 0
    private var safeBottom = 0
    private var keyboard = 0

    // 页面手动切换深色时覆盖系统判断，用于同步状态栏图标
    private var forcedDark: Boolean? = null
    private var filePathCallback: ValueCallback<Array<Uri>>? = null

    private val density: Float
        get() = resources.displayMetrics.density

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        MailNotifications.ensureChannel(this)

        web = WebView(this)
        web.setBackgroundColor(if (isDark()) Color.BLACK else Color.rgb(242, 242, 247))
        web.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )

        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            allowFileAccess = false
            allowContentAccess = false
            textZoom = 100
            setSupportZoom(false)
            builtInZoomControls = false
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            userAgentString = "$userAgentString CloudMailApp/1.0"
        }

        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest
            ): WebResourceResponse? = assetLoader.shouldInterceptRequest(request.url)

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val url = request.url
                if (url.host == DOMAIN) return false
                // 外部链接交给系统浏览器，别在壳里打开
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, url))
                } catch (e: Exception) {
                    // 没有浏览器就忽略
                }
                return true
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                injectInsets()
            }
        }

        web.addJavascriptInterface(Bridge(), "Android")
        WebView.setWebContentsDebuggingEnabled(true)

        // 网页里的 <input type="file">（上传网盘、写信附件）走系统文件选择器
        web.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView,
                callback: ValueCallback<Array<Uri>>,
                params: FileChooserParams
            ): Boolean {
                filePathCallback?.onReceiveValue(null)
                filePathCallback = callback
                return try {
                    val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "*/*"
                        putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                    }
                    startActivityForResult(Intent.createChooser(intent, "选择文件"), FILE_CHOOSER_REQ)
                    true
                } catch (e: Exception) {
                    filePathCallback = null
                    false
                }
            }
        }

        setContentView(web)
        web.loadUrl("https://$DOMAIN/web/index.html")

        ViewCompat.setOnApplyWindowInsetsListener(web) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            safeTop = bars.top
            safeBottom = bars.bottom
            keyboard = (ime.bottom - bars.bottom).coerceAtLeast(0)
            injectInsets()
            insets
        }
        ViewCompat.requestApplyInsets(web)

        updateBarIcons()
    }

    private fun injectInsets() {
        val t = (safeTop / density).toInt()
        val b = (safeBottom / density).toInt()
        val k = (keyboard / density).toInt()
        web.post {
            web.evaluateJavascript(
                "document.documentElement.style.setProperty('--safe-t','${t}px');" +
                    "document.documentElement.style.setProperty('--safe-b','${b}px');" +
                    "document.documentElement.style.setProperty('--kb-h','${k}px');",
                null
            )
        }
    }

    private fun isDark(): Boolean {
        val mode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return mode == Configuration.UI_MODE_NIGHT_YES
    }

    private fun updateBarIcons() {
        val controller = WindowInsetsControllerCompat(window, web)
        val dark = forcedDark ?: isDark()
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val dark = forcedDark ?: isDark()
        web.setBackgroundColor(if (dark) Color.BLACK else Color.rgb(242, 242, 247))
        updateBarIcons()
        ViewCompat.requestApplyInsets(web)
    }

    fun vibrate(ms: Int) {
        val vibrator = getSystemService(VIBRATOR_SERVICE) as? Vibrator ?: return
        val len = ms.coerceIn(1, 30).toLong()
        if (Build.VERSION.SDK_INT >= 26) {
            vibrator.vibrate(VibrationEffect.createOneShot(len, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(len)
        }
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        // 页面里有浮层（邮件详情、图片预览）时先关浮层，返回 true 表示已消费
        web.evaluateJavascript("window.__appBack ? window.__appBack() : false") { result ->
            if (result != "true" && result != "\"true\"") finish()
        }
    }

    // 退到后台时让页面立刻把未完成的对话同步一次, 降低被系统回收时丢记录的概率
    override fun onPause() {
        try {
            web.evaluateJavascript("window.__aiFlush && window.__aiFlush()", null)
        } catch (e: Exception) {
        }
        super.onPause()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode == FILE_CHOOSER_REQ) {
            val cb = filePathCallback ?: return
            filePathCallback = null
            cb.onReceiveValue(
                if (resultCode == RESULT_OK && data != null) {
                    when {
                        data.clipData != null -> {
                            val clip = data.clipData!!
                            Array(clip.itemCount) { clip.getItemAt(it).uri }
                        }
                        data.data != null -> arrayOf(data.data!!)
                        else -> null
                    }
                } else {
                    null
                }
            )
            return
        }
        super.onActivityResult(requestCode, resultCode, data)
    }

    private fun toast(msg: String) {
        runOnUiThread {
            android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    /* ---------------- 生物识别快速登录 ---------------- */

    // Android 9 起可用；Android 11 起可同时放开锁屏密码（PIN/图案/密码）
    private fun biometricsAvailable(): Boolean {
        if (Build.VERSION.SDK_INT < 28) return false
        if (Build.VERSION.SDK_INT >= 30) {
            val bm = BiometricManager.from(this)
            return bm.canAuthenticate(Authenticators.BIOMETRIC_WEAK or Authenticators.DEVICE_CREDENTIAL) ==
                BiometricManager.BIOMETRIC_SUCCESS
        }
        @Suppress("DEPRECATION")
        val fm = getSystemService(FingerprintManager::class.java)
        @Suppress("DEPRECATION")
        val hasFingerprint = fm != null && fm.isHardwareDetected && fm.hasEnrolledFingerprints()
        val keyguard = getSystemService(KeyguardManager::class.java)
        // Android 10 可以用锁屏密码兜底
        return hasFingerprint || (Build.VERSION.SDK_INT >= 29 && keyguard != null && keyguard.isDeviceSecure)
    }

    private fun evaluateUnlock(id: Int, ok: Boolean, payload: String) {
        val quoted = org.json.JSONObject.quote(payload)
        web.post {
            web.evaluateJavascript("window.__nativeUnlock($id,$ok,$quoted)", null)
        }
    }

    private fun promptUnlock(id: Int) {
        if (Build.VERSION.SDK_INT < 28) {
            evaluateUnlock(id, false, "当前系统版本不支持生物识别")
            return
        }
        var done = false
        fun finish(ok: Boolean, msg: String) {
            if (done) return
            done = true
            evaluateUnlock(id, ok, msg)
        }
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                val token = bioStore.read(this@MainActivity)
                if (token.isNullOrEmpty()) {
                    bioStore.clear(this@MainActivity)
                    finish(false, "本地凭据已失效，请用密码重新登录")
                } else {
                    finish(true, token)
                }
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                val msg = when (errorCode) {
                    BiometricPrompt.ERROR_USER_CANCELED, BiometricPrompt.ERROR_NEGATIVE_BUTTON, BiometricPrompt.ERROR_CANCELED -> "已取消"
                    else -> errString.toString()
                }
                finish(false, msg)
            }
        }
        val prompt = BiometricPrompt(this, mainExecutor, callback)
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("解锁 CloudMail")
            .setSubtitle("使用指纹、面容或锁屏密码登录")
        if (Build.VERSION.SDK_INT >= 30) {
            info.setAllowedAuthenticators(Authenticators.BIOMETRIC_WEAK or Authenticators.DEVICE_CREDENTIAL)
        } else if (Build.VERSION.SDK_INT >= 29) {
            @Suppress("DEPRECATION")
            info.setDeviceCredentialAllowed(true)
        } else {
            info.setNegativeButtonText("取消")
        }
        try {
            prompt.authenticate(info.build())
        } catch (e: Exception) {
            finish(false, e.message ?: "无法启动验证")
        }
    }

    private fun hasNotifyPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= 33) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(this).areNotificationsEnabled()
        }
    }

    private fun dispatchNotifyPermission(granted: Boolean) {
        web.post { web.evaluateJavascript("window.__nativeNotifyPerm($granted)", null) }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == NOTIFY_PERM_REQ) dispatchNotifyPermission(hasNotifyPermission())
    }

    private inner class Bridge {
        @JavascriptInterface
        fun vibrate(ms: Int) = this@MainActivity.vibrate(ms)

        // 前端手动切深色时同步状态栏 / 导航栏图标
        @JavascriptInterface
        fun setTheme(dark: Boolean) {
            runOnUiThread {
                forcedDark = dark
                web.setBackgroundColor(if (dark) Color.BLACK else Color.rgb(242, 242, 247))
                updateBarIcons()
            }
        }

        // 用系统浏览器打开链接（通行密钥只能在浏览器里用）
        @JavascriptInterface
        fun openUrl(url: String) {
            val uri = try { Uri.parse(url) } catch (e: Exception) { return }
            if (uri.scheme != "https" && uri.scheme != "http") return
            runOnUiThread {
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, uri))
                } catch (e: Exception) {
                    toast("没有可用的浏览器")
                }
            }
        }

        /* 生物识别登录：token 用 Keystore 加密存在本地，验证通过后回传给网页 */

        @JavascriptInterface
        fun biometricAvailable(): Boolean = biometricsAvailable()

        @JavascriptInterface
        fun biometricHasToken(): Boolean = bioStore.has(this@MainActivity)

        @JavascriptInterface
        fun biometricSaveToken(token: String): Boolean = bioStore.save(this@MainActivity, token)

        @JavascriptInterface
        fun biometricClearToken() = bioStore.clear(this@MainActivity)

        @JavascriptInterface
        fun biometricUnlock(id: Int) {
            runOnUiThread { promptUnlock(id) }
        }

        /* ---------------- 新邮件通知 ---------------- */

        @JavascriptInterface
        fun notificationPermission(): Boolean = hasNotifyPermission()

        @JavascriptInterface
        fun requestNotificationPermission() {
            runOnUiThread {
                if (Build.VERSION.SDK_INT >= 33 && !hasNotifyPermission()) {
                    requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), NOTIFY_PERM_REQ)
                } else {
                    dispatchNotifyPermission(hasNotifyPermission())
                }
            }
        }

        @JavascriptInterface
        fun openNotificationSettings() {
            runOnUiThread {
                try {
                    startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                    )
                } catch (e: Exception) {
                    toast("无法打开系统通知设置")
                }
            }
        }

        @JavascriptInterface
        fun notifyMail(title: String, body: String) {
            MailNotifications.show(this@MainActivity, title, body, MailNotifications.newId())
        }

        @JavascriptInterface
        fun mailNotifyEnabled(): Boolean =
            MailSyncWorker.prefs(this@MainActivity).getBoolean("enabled", false)

        @JavascriptInterface
        fun mailNotifyLastId(): Long =
            MailSyncWorker.prefs(this@MainActivity).getLong("lastId", 0L)

        @JavascriptInterface
        fun mailNotifyEnable(token: String, base: String, lastId: Long): Boolean {
            if (!syncStore.save(this@MainActivity, token)) return false
            MailSyncWorker.prefs(this@MainActivity).edit()
                .putBoolean("enabled", true)
                .putString("base", base.trimEnd('/'))
                .putLong("lastId", lastId)
                .apply()
            MailSyncWorker.schedule(this@MainActivity)
            return true
        }

        @JavascriptInterface
        fun mailNotifyUpdateToken(token: String) {
            if (!mailNotifyEnabled()) return
            syncStore.save(this@MainActivity, token)
        }

        @JavascriptInterface
        fun mailNotifySetLastId(lastId: Long) {
            val prefs = MailSyncWorker.prefs(this@MainActivity)
            if (lastId > prefs.getLong("lastId", 0L)) {
                prefs.edit().putLong("lastId", lastId).apply()
            }
        }

        @JavascriptInterface
        fun mailNotifyDisable() {
            MailSyncWorker.prefs(this@MainActivity).edit().clear().apply()
            syncStore.clear(this@MainActivity)
            MailSyncWorker.cancel(this@MainActivity)
        }

        // 下载：base64 写入系统「下载」目录
        @JavascriptInterface
        fun saveFile(name: String, base64: String) {
            Thread {
                try {
                    val bytes = Base64.decode(base64, Base64.DEFAULT)
                    val safe = name.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "file" }
                    val ok = if (Build.VERSION.SDK_INT >= 29) {
                        val values = ContentValues().apply {
                            put(MediaStore.Downloads.DISPLAY_NAME, safe)
                            put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
                            put(MediaStore.Downloads.IS_PENDING, 1)
                        }
                        val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        if (uri == null) {
                            false
                        } else {
                            contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                            values.clear()
                            values.put(MediaStore.Downloads.IS_PENDING, 0)
                            contentResolver.update(uri, values, null, null)
                            true
                        }
                    } else {
                        val dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: filesDir
                        dir.mkdirs()
                        File(dir, safe).writeBytes(bytes)
                        true
                    }
                    toast(if (ok) "已保存到下载：$safe" else "保存失败")
                } catch (e: Exception) {
                    toast("保存失败：" + (e.message ?: "未知错误"))
                }
            }.start()
        }
    }

    companion object {
        private const val DOMAIN = "appassets.androidplatform.net"
        private const val FILE_CHOOSER_REQ = 1001
        private const val NOTIFY_PERM_REQ = 1002
    }
}

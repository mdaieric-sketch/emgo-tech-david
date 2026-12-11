package com.ericmedia.emgotech

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.webkit.*
import android.widget.Toast
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.webkit.HttpAuthHandler

class MainActivity : Activity() {
    private lateinit var web: WebView
    private val authTried = HashSet<String>()
    private val home = "http://62.146.239.16:8200/"

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        web = WebView(this)
        setContentView(web)
        val s = web.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        s.userAgentString = s.userAgentString + " EMGOTechApp"
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean {
                val url = r.url.toString()
                if (url.startsWith("intent:")) { launchIntentUrl(url); return true }
                return false
            }

            // OLT (Hioso dll.) memakai login bawaan browser (HTTP Auth): tampilkan kotak user/sandi dan ingat per alamat
            override fun onReceivedHttpAuthRequest(v: WebView, h: HttpAuthHandler, host: String, realm: String?) {
                val sp = getSharedPreferences("httpauth", Context.MODE_PRIVATE)
                val saved = sp.getString(host, null)
                if (saved != null && !authTried.contains(host)) {
                    authTried.add(host)
                    val p = saved.split("\u0000", limit = 2)
                    if (p.size == 2) { h.proceed(p[0], p[1]); return }
                }
                val box = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 24, 48, 0) }
                val u = EditText(this@MainActivity).apply { hint = "User"; setSingleLine() }
                val pw = EditText(this@MainActivity).apply { hint = "Sandi"; setSingleLine(); inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD }
                box.addView(u); box.addView(pw)
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Login perangkat")
                    .setMessage(host + (if (realm.isNullOrEmpty()) "" else " (" + realm + ")"))
                    .setView(box)
                    .setPositiveButton("Masuk") { _, _ ->
                        val a = u.text.toString(); val b = pw.text.toString()
                        sp.edit().putString(host, a + "\u0000" + b).apply()
                        h.proceed(a, b)
                    }
                    .setNegativeButton("Batal") { _, _ -> h.cancel() }
                    .setOnCancelListener { h.cancel() }
                    .show()
            }
        }
        web.webChromeClient = WebChromeClient()
        web.setDownloadListener { url, _, _, _, _ ->
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
        if (b == null) web.loadUrl(home) else web.restoreState(b)
    }

    // Buka aplikasi lain lewat nama paket; kalau belum terpasang, buka Play Store
    private fun launchIntentUrl(url: String) {
        try {
            val i = Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
            val pkg = i.`package` ?: return
            val launch = packageManager.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(launch)
            } else {
                try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))) }
                catch (e: ActivityNotFoundException) {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg")))
                }
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Tidak bisa membuka aplikasi", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onSaveInstanceState(o: Bundle) { super.onSaveInstanceState(o); web.saveState(o) }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { if (web.canGoBack()) web.goBack() else super.onBackPressed() }
}

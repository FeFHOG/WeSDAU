package com.sdau.campuskit

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.json.JSONObject

/**
 * 学校统一身份认证（金智 CAS）承载页：智能门锁、图书馆预约等系统共用。
 *
 * 目标系统会把未登录的访问 302 到 `auths.sdau.edu.cn/authserver/login`。登录表单由学校页面
 * 自己加密和提交，所以这里不实现 CAS 协议：用 WebView 承载跳转，检测到 CAS 登录页时把
 * 已保存的账号密码填进去并点一次登录；Cookie 由 WebView 持久化，之后再次进入无需重登。
 */
internal class UnifiedAuthWebViewPage(
    context: Context,
    title: String,
    private val startUrl: String,
    private var account: String,
    private var password: String,
    private val onClose: () -> Unit,
    private val onSettings: () -> Unit
) : FrameLayout(context) {
    private val webView = WebView(context)
    private var autoLoginAttempted = false

    private val density = resources.displayMetrics.density
    private fun dp(value: Number) = (value.toFloat() * density).toInt().coerceAtLeast(1)

    private fun resolveTopInset(): Int {
        val decorInsets = (context as? Activity)?.window?.decorView?.let {
            ViewCompat.getRootWindowInsets(it)
        }
        val rootInsets = ViewCompat.getRootWindowInsets(this) ?: decorInsets
        val insetTop = rootInsets?.getInsetsIgnoringVisibility(
            WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout()
        )?.top ?: 0
        if (insetTop > 0) return insetTop
        val resId = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resId > 0) resources.getDimensionPixelSize(resId) else dp(28)
    }

    init {
        val colors = campusAndroidColors(context)
        setBackgroundColor(colors.pageBackground)
        isClickable = true
        isFocusable = true

        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(colors.pageBackground)
            isClickable = true
        }
        val barContentHeight = dp(52)
        val initialTopInset = resolveTopInset()
        val bar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(colors.surface)
            setPadding(dp(10), dp(6) + initialTopInset, dp(10), dp(6))
            isClickable = true
        }
        val barLayoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            barContentHeight + initialTopInset
        )
        bar.addView(
            ImageView(context).apply {
                setImageResource(R.drawable.ic_back)
                imageTintList = ColorStateList.valueOf(colors.primaryText)
                setPadding(dp(9), dp(9), dp(9), dp(9))
                contentDescription = "返回"
                setOnClickListener { if (!goBack()) onClose() }
            },
            LinearLayout.LayoutParams(dp(40), dp(40))
        )
        bar.addView(
            TextView(context).apply {
                text = title
                textSize = 17f
                setTextColor(colors.primaryText)
                includeFontPadding = false
            },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(6)
            }
        )
        bar.addView(
            ImageView(context).apply {
                setImageResource(R.drawable.ic_menu_refresh)
                imageTintList = ColorStateList.valueOf(colors.secondaryText)
                setPadding(dp(9), dp(9), dp(9), dp(9))
                contentDescription = "刷新"
                setOnClickListener { webView.reload() }
            },
            LinearLayout.LayoutParams(dp(40), dp(40))
        )
        bar.addView(
            ImageView(context).apply {
                setImageResource(R.drawable.ic_radial_settings)
                imageTintList = ColorStateList.valueOf(colors.secondaryText)
                setPadding(dp(9), dp(9), dp(9), dp(9))
                contentDescription = "账号设置"
                setOnClickListener { onSettings() }
            },
            LinearLayout.LayoutParams(dp(40), dp(40))
        )
        column.addView(bar, barLayoutParams)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            cacheMode = WebSettings.LOAD_DEFAULT
            builtInZoomControls = true
            displayZoomControls = false
            allowFileAccess = false
            allowContentAccess = false
        }
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, true)
        }
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String) {
                super.onPageFinished(view, url)
                if (isCasLoginPage(url)) {
                    // 等学校页面的登录脚本就绪，再填表并点一次登录。
                    view.postDelayed({ autoLoginIfPossible(view) }, 500L)
                }
            }
        }
        column.addView(webView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        addView(column, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        fun applyTopInset() {
            val topInset = resolveTopInset()
            val targetHeight = barContentHeight + topInset
            if (bar.paddingTop == dp(6) + topInset && barLayoutParams.height == targetHeight) return
            bar.setPadding(dp(10), dp(6) + topInset, dp(10), dp(6))
            barLayoutParams.height = targetHeight
            bar.layoutParams = barLayoutParams
            if (width > 0 && height > 0) {
                column.measure(
                    MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY)
                )
                column.layout(0, 0, width, height)
            } else {
                column.requestLayout()
            }
        }
        ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
            applyTopInset()
            insets
        }
        post { applyTopInset() }
        webView.loadUrl(startUrl)
    }

    private fun isCasLoginPage(url: String): Boolean =
        url.contains("auths.sdau.edu.cn") && url.contains("login")

    /**
     * One attempt per page instance: a wrong password must not resubmit on every reload and
     * lock the account. The form values stay filled so the user can retry by hand.
     */
    private fun autoLoginIfPossible(view: WebView) {
        if (autoLoginAttempted) return
        if (account.isBlank() || password.isBlank()) return
        if (account == "114514") return
        autoLoginAttempted = true
        val user = JSONObject.quote(account.trim())
        val pass = JSONObject.quote(password)
        val script = """
            (function () {
              var user = $user;
              var pass = $pass;
              var attempts = 0;
              function closestDoc() {
                var docs = [document];
                var frames = document.querySelectorAll('iframe');
                for (var i = 0; i < frames.length; i++) {
                  try { if (frames[i].contentDocument) docs.push(frames[i].contentDocument); } catch (e) { }
                }
                return docs;
              }
              function attempt() {
                if (attempts++ > 12) return;
                try {
                  var docs = closestDoc();
                  for (var i = 0; i < docs.length; i++) {
                    var doc = docs[i];
                    var u = doc.querySelector('#username, input[name="username"], input[name="userName"], input[type="text"]');
                    var p = doc.querySelector('#password, #passwd, input[name="password"], input[type="password"]');
                    if (!u || !p) continue;
                    u.value = user;
                    p.value = pass;
                    ['input', 'change', 'keyup', 'blur'].forEach(function (name) {
                      u.dispatchEvent(new Event(name, { bubbles: true }));
                      p.dispatchEvent(new Event(name, { bubbles: true }));
                    });
                    // A captcha cannot be guessed: fill the fields and let the user finish.
                    if (doc.querySelector('#captcha, input[name="captcha"], input[name="verifyCode"]')) return;
                    var button = doc.querySelector('#login_submit, #login, .login-btn, button[type="submit"], input[type="submit"]');
                    if (button) { button.click(); return; }
                    if (p.form) { p.form.submit(); return; }
                  }
                } catch (error) { }
                setTimeout(attempt, 400);
              }
              attempt();
            })();
        """.trimIndent()
        view.evaluateJavascript(script, null)
    }

    /** 账号密码改动后丢弃旧会话，用新凭据重新走一遍统一身份认证。 */
    fun updateCredentials(newAccount: String, newPassword: String) {
        account = newAccount
        password = newPassword
        autoLoginAttempted = false
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        }
        webView.clearCache(true)
        webView.loadUrl(startUrl)
    }

    /** Returns true when the WebView handled the back press itself. */
    fun goBack(): Boolean {
        if (webView.canGoBack()) {
            webView.goBack()
            return true
        }
        return false
    }

    fun release() {
        runCatching { CookieManager.getInstance().flush() }
        runCatching {
            webView.stopLoading()
            webView.loadUrl("about:blank")
            webView.removeAllViews()
            webView.destroy()
        }
    }
}

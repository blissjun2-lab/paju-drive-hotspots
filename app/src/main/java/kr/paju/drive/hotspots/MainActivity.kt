package kr.paju.drive.hotspots

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import java.net.URISyntaxException

/**
 * 🚗 파주 드라이브 핫플
 *
 * 로컬 asset(index.html + hotspots.js/hotspots.json)으로 UI를 띄우고,
 * 새로고침 시 GitHub raw의 data/hotspots.json을 내려받아 최신 핫플 목록을 표시한다.
 * 외부 https 링크(네이버 블로그 등)는 WebView 안이 아니라 기본 브라우저로 연다.
 *
 * v1.2.0: 카드의 "🧭 카카오내비 길안내" 버튼(kakaonavi:// 딥링크, intent://)을 가로채서
 *  - 카카오내비 앱이 설치되어 있으면 바로 실행하고(목적지 이름·좌표 전달),
 *  - 설치되어 있지 않거나 실행할 수 없으면 카카오맵 공식 길찾기 링크
 *    (https://map.kakao.com/link/to/{이름},{위도},{경도})로 폴백한다.
 */
class MainActivity : Activity() {

    private lateinit var webView: WebView

    companion object {
        private const val KAKAO_NAVI_PACKAGE = "com.locnall.KimGiSa"
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this).apply {
            setBackgroundColor(Color.WHITE)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = true
                allowFileAccessFromFileURLs = true
                allowUniversalAccessFromFileURLs = true
                cacheMode = WebSettings.LOAD_DEFAULT
                mediaPlaybackRequiresUserGesture = true
                textZoom = 100
                builtInZoomControls = false
                displayZoomControls = false
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val url = request?.url?.toString() ?: return false
                    return openExternalIfNeeded(url)
                }

                override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                    return openExternalIfNeeded(url ?: return false)
                }
            }
        }

        setContentView(webView)
        webView.loadUrl("file:///android_asset/index.html")
    }

    /** 로컬 asset이 아니면 카카오내비 딥링크/외부 브라우저로 연다. */
    private fun openExternalIfNeeded(url: String): Boolean {
        if (url.startsWith("file:///android_asset/") || url == "about:blank") return false
        if (url.startsWith("kakaonavi://", ignoreCase = true)) return launchKakaoNavi(url)
        if (url.startsWith("intent://", ignoreCase = true)) return launchIntentUri(url)
        return openInBrowser(url)
    }

    /**
     * 카카오내비 딥링크(kakaonavi://navigate?name=..&x=..(경도)&y=..(위도)&coord_type=wgs84)를
     * 카카오내비 앱으로 실행한다. 앱이 없거나 실행할 수 없으면 카카오맵 길찾기 링크로 폴백한다.
     */
    private fun launchKakaoNavi(url: String): Boolean {
        val uri = Uri.parse(url)
        val fallbackUrl = kakaoMapFallbackUrl(uri)
        val naviIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            `package` = KAKAO_NAVI_PACKAGE
        }
        return try {
            startActivity(naviIntent)
            true
        } catch (e: ActivityNotFoundException) {
            openInBrowser(fallbackUrl) // 카카오내비 미설치 → 카카오맵 길찾기(카카오맵 앱/모바일웹)로 폴백
        } catch (e: SecurityException) {
            openInBrowser(fallbackUrl)
        }
    }

    /** 안드로이드 모바일 브라우저용 intent:// 링크(주로 docs 웹앱) 처리. 실패 시 browser_fallback_url로 폴백. */
    private fun launchIntentUri(url: String): Boolean {
        return try {
            val intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
            val fallbackUrl = intent.getStringExtra("browser_fallback_url")
            if (intent.resolveActivity(packageManager) != null) {
                startActivity(intent)
                true
            } else if (!fallbackUrl.isNullOrBlank()) {
                openInBrowser(fallbackUrl)
            } else {
                true
            }
        } catch (e: URISyntaxException) {
            true
        } catch (e: ActivityNotFoundException) {
            true
        } catch (e: SecurityException) {
            true
        }
    }

    /** kakaonavi:// 딥링크의 목적지(name, x=경도, y=위도)로 카카오맵 공식 길찾기 링크를 만든다. */
    private fun kakaoMapFallbackUrl(uri: Uri): String {
        val name = uri.getQueryParameter("name")?.takeIf { it.isNotBlank() } ?: "목적지"
        val x = uri.getQueryParameter("x") // 경도(lng)
        val y = uri.getQueryParameter("y") // 위도(lat)
        if (x.isNullOrBlank() || y.isNullOrBlank()) {
            return "https://map.kakao.com/link/search/" + Uri.encode(name)
        }
        return "https://map.kakao.com/link/to/" + Uri.encode(name) + "," + y.trim() + "," + x.trim()
    }

    private fun openInBrowser(url: String): Boolean {
        return try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            true
        } catch (e: ActivityNotFoundException) {
            true
        } catch (e: SecurityException) {
            true
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (this::webView.isInitialized && webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        if (this::webView.isInitialized) {
            webView.destroy()
        }
        super.onDestroy()
    }
}

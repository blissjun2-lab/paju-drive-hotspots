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
 * v1.2.1: 카드의 "🧭 티맵 길안내" 버튼(tmap:// 딥링크, intent://)을 가로채서
 *  - 티맵 앱이 설치되어 있으면 바로 실행하고(목적지 이름·좌표 전달),
 *  - 설치되어 있지 않거나 실행할 수 없으면 카카오맵 공식 길찾기 링크
 *    (https://map.kakao.com/link/to/{이름},{위도},{경도})로 폴백한다.
 */
class MainActivity : Activity() {

    private lateinit var webView: WebView

    companion object {
        private const val TMAP_PACKAGE = "com.skt.tmap.ku"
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

    /** 로컬 asset이 아니면 티맵 딥링크/외부 브라우저로 연다. */
    private fun openExternalIfNeeded(url: String): Boolean {
        if (url.startsWith("file:///android_asset/") || url == "about:blank") return false
        if (url.startsWith("tmap://", ignoreCase = true)) return launchTmap(url)
        if (url.startsWith("intent://", ignoreCase = true)) return launchIntentUri(url)
        return openInBrowser(url)
    }

    /**
     * 티맵 딥링크(tmap://route?goalname=..&goalx=..(경도)&goaly=..(위도), WGS84)를
     * 티맵 앱(com.skt.tmap.ku)으로 실행한다.
     * 앱이 없거나 실행할 수 없으면 카카오맵 길찾기 링크로 폴백한다.
     */
    private fun launchTmap(url: String): Boolean {
        val uri = Uri.parse(url)
        val fallbackUrl = kakaoMapFallbackUrl(uri)
        val naviIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage(TMAP_PACKAGE)
        }
        return try {
            startActivity(naviIntent)
            true
        } catch (e: ActivityNotFoundException) {
            openInBrowser(fallbackUrl) // 티맵 미설치 → 카카오맵 길찾기(카카오맵 앱/모바일웹)로 폴백
        } catch (e: SecurityException) {
            openInBrowser(fallbackUrl)
        }
    }

    /**
     * 안드로이드 모바일 브라우저용 intent:// 링크(주로 docs 웹앱) 처리.
     * 티맵을 향한 intent(scheme=tmap / package=com.skt.tmap.ku)면 티맵 패키지를 지정해 실행하고,
     * 실행할 수 없으면 browser_fallback_url(없으면 tmap 좌표로 만든 카카오맵 링크)로 폴백한다.
     */
    private fun launchIntentUri(url: String): Boolean {
        val intent: Intent
        try {
            intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
        } catch (e: URISyntaxException) {
            return true
        }
        val tmapTarget = isTmapTarget(intent)
        val fallbackUrl = intent.getStringExtra("browser_fallback_url")
            ?: if (tmapTarget) kakaoMapFallbackUrl(intent.data ?: Uri.parse(url)) else null
        if (tmapTarget) {
            intent.setPackage(TMAP_PACKAGE)
        }
        return try {
            if (intent.resolveActivity(packageManager) != null) {
                startActivity(intent)
                true
            } else {
                openFallback(fallbackUrl)
            }
        } catch (e: ActivityNotFoundException) {
            openFallback(fallbackUrl)
        } catch (e: SecurityException) {
            openFallback(fallbackUrl)
        }
    }

    /** 티맵 앱을 향한 intent인지 판별한다. */
    private fun isTmapTarget(intent: Intent): Boolean {
        val scheme = intent.data?.scheme
        return intent.`package` == TMAP_PACKAGE || "tmap".equals(scheme, ignoreCase = true)
    }

    private fun openFallback(fallbackUrl: String?): Boolean {
        if (fallbackUrl.isNullOrBlank()) return true
        return openInBrowser(fallbackUrl)
    }

    /** tmap:// 딥링크의 목적지(goalname, goalx=경도, goaly=위도)로 카카오맵 공식 길찾기 링크를 만든다. */
    private fun kakaoMapFallbackUrl(uri: Uri): String {
        val name = uri.getQueryParameter("goalname")?.takeIf { it.isNotBlank() } ?: "목적지"
        val x = uri.getQueryParameter("goalx") // 경도(lng)
        val y = uri.getQueryParameter("goaly") // 위도(lat)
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

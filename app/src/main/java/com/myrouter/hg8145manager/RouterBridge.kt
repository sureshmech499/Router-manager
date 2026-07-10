package com.myrouter.hg8145manager

import android.webkit.JavascriptInterface

/**
 * Exposed to the router's web pages inside the WebView as `AndroidBridge`.
 * The injected JS (see JsScripts.kt) calls these methods with scraped data.
 * This is a workaround for the fact that Huawei doesn't publish an API for
 * this router: we drive the same web admin panel a browser would, and just
 * pull the results into native Android UI instead of showing raw HTML.
 */
class RouterBridge(private val listener: BridgeListener) {

    interface BridgeListener {
        fun onDevicesScraped(json: String)
        fun onWifiInfoScraped(ssid: String, password: String)
        fun onWifiSaveResult(success: Boolean, message: String)
        fun onDebugLog(message: String)
    }

    @JavascriptInterface
    fun onDevicesReceived(json: String) {
        listener.onDevicesScraped(json)
    }

    @JavascriptInterface
    fun onWifiInfoReceived(ssid: String, password: String) {
        listener.onWifiInfoScraped(ssid, password)
    }

    @JavascriptInterface
    fun onWifiSaveResult(success: Boolean, message: String) {
        listener.onWifiSaveResult(success, message)
    }

    @JavascriptInterface
    fun log(message: String) {
        listener.onDebugLog(message)
    }
}

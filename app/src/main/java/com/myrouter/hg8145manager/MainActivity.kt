package com.myrouter.hg8145manager

import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import org.json.JSONArray

// Change this if your router's admin IP is different (e.g. 192.168.100.1)
private const val ROUTER_BASE_URL = "http://192.168.1.1/"

class MainActivity : AppCompatActivity(), RouterBridge.BridgeListener {

    private lateinit var webView: WebView
    private lateinit var recyclerDevices: RecyclerView
    private lateinit var swipeDevices: SwipeRefreshLayout
    private lateinit var scrollWifi: android.widget.ScrollView
    private lateinit var emptyDevicesText: android.widget.TextView
    private lateinit var wifiStatusText: android.widget.TextView
    private lateinit var inputSsid: TextInputEditText
    private lateinit var inputPassword: TextInputEditText
    private lateinit var btnRefreshWifi: MaterialButton
    private lateinit var btnSaveWifi: MaterialButton
    private lateinit var bottomNav: BottomNavigationView

    private val adapter = DeviceAdapter(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        webView = findViewById(R.id.webView)
        recyclerDevices = findViewById(R.id.recyclerDevices)
        swipeDevices = findViewById(R.id.swipeDevices)
        scrollWifi = findViewById(R.id.scrollWifi)
        emptyDevicesText = findViewById(R.id.emptyDevicesText)
        wifiStatusText = findViewById(R.id.wifiStatusText)
        inputSsid = findViewById(R.id.inputSsid)
        inputPassword = findViewById(R.id.inputPassword)
        btnRefreshWifi = findViewById(R.id.btnRefreshWifi)
        btnSaveWifi = findViewById(R.id.btnSaveWifi)
        bottomNav = findViewById(R.id.bottomNav)

        setupWebView()
        setupDevicesList()
        setupWifiPanel()
        setupBottomNav()

        webView.loadUrl(ROUTER_BASE_URL)
    }

    private fun setupWebView() {
        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true

        // Keep the router's login session alive between tab switches / app relaunches
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)

        webView.addJavascriptInterface(RouterBridge(this), "AndroidBridge")
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                title = "Router Manager"
            }
        }
    }

    private fun setupDevicesList() {
        recyclerDevices.layoutManager = LinearLayoutManager(this)
        recyclerDevices.adapter = adapter
        swipeDevices.setOnRefreshListener {
            webView.evaluateJavascript(JsScripts.SCRAPE_DEVICES, null)
        }
    }

    private fun setupWifiPanel() {
        btnRefreshWifi.setOnClickListener {
            wifiStatusText.text = "Refreshing…"
            webView.evaluateJavascript(JsScripts.SCRAPE_WIFI_INFO, null)
        }
        btnSaveWifi.setOnClickListener {
            val newPass = inputPassword.text?.toString().orEmpty()
            if (newPass.length < 8) {
                Toast.makeText(this, "WiFi password must be at least 8 characters", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            webView.evaluateJavascript(JsScripts.setWifiPassword(newPass), null)
        }
    }

    private fun setupBottomNav() {
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_devices -> {
                    showOnly(swipeDevices)
                    webView.evaluateJavascript(JsScripts.SCRAPE_DEVICES, null)
                    true
                }
                R.id.nav_wifi -> {
                    showOnly(scrollWifi)
                    true
                }
                R.id.nav_browser -> {
                    showOnly(webView)
                    true
                }
                else -> false
            }
        }
    }

    private fun showOnly(view: android.view.View) {
        swipeDevices.visibility = if (view == swipeDevices) android.view.View.VISIBLE else android.view.View.GONE
        scrollWifi.visibility = if (view == scrollWifi) android.view.View.VISIBLE else android.view.View.GONE
        webView.visibility = if (view == webView) android.view.View.VISIBLE else android.view.View.GONE
        emptyDevicesText.visibility = android.view.View.GONE
    }

    // ----- RouterBridge.BridgeListener callbacks (run on JS thread -> already posted to UI thread by WebView) -----

    override fun onDevicesScraped(json: String) {
        runOnUiThread {
            swipeDevices.isRefreshing = false
            try {
                val arr = JSONArray(json)
                val list = mutableListOf<Device>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        Device(
                            host = o.optString("host"),
                            type = o.optString("type"),
                            ip = o.optString("ip"),
                            mac = o.optString("mac"),
                            status = o.optString("status")
                        )
                    )
                }
                adapter.updateData(list)
                emptyDevicesText.visibility = if (list.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
                if (list.isEmpty()) {
                    Toast.makeText(
                        this,
                        "No devices found. Open 'Router Login' tab and navigate to Status > User Device Information first.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this, "Couldn't read device list: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onWifiInfoScraped(ssid: String, password: String) {
        runOnUiThread {
            if (ssid.isBlank() && password.isBlank()) {
                wifiStatusText.text =
                    "Couldn't read WiFi settings. Open 'Router Login' tab and navigate to WLAN > 2.4G Basic Network Settings first, then Refresh here."
            } else {
                wifiStatusText.text = "Current network: $ssid"
                inputSsid.setText(ssid)
                inputPassword.setText(password)
            }
        }
    }

    override fun onWifiSaveResult(success: Boolean, message: String) {
        runOnUiThread {
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            if (success) inputPassword.setText("")
        }
    }

    override fun onDebugLog(message: String) {
        android.util.Log.d("RouterManager", message)
    }
}

package com.myrouter.hg8145manager

/**
 * These scripts are injected into the router's own admin web pages loaded
 * in the hidden WebView. They read the same HTML tables/forms a human would
 * see and hand the data back to Kotlin via AndroidBridge.
 *
 * NOTE: These were written from screenshots of the HG8145V5 GUI
 * (Status > User Device Information, and WLAN > 2.4G Basic Network Settings).
 * If your ISP's firmware build renders the page differently, the row/column
 * detection below is deliberately loose (pattern-matched, not id-based) so
 * it should keep working, but may need small tweaks — see comments.
 */
object JsScripts {

    // Run on the "Status > User Device Information" page.
    const val SCRAPE_DEVICES = """
        (function() {
            try {
                var macPattern = /^[0-9A-Fa-f]{2}(:[0-9A-Fa-f]{2}){5}$/;
                var rows = document.querySelectorAll('table tr');
                var results = [];
                rows.forEach(function(row) {
                    var cells = row.querySelectorAll('td');
                    if (cells.length < 6) return;
                    var texts = [];
                    for (var i = 0; i < cells.length; i++) {
                        texts.push(cells[i].innerText.trim());
                    }
                    // Find which cell looks like a MAC address; use it to anchor columns
                    var macIndex = -1;
                    for (var j = 0; j < texts.length; j++) {
                        if (macPattern.test(texts[j])) { macIndex = j; break; }
                    }
                    if (macIndex === -1) return; // not a data row (likely header)
                    results.push({
                        host: texts[0] || '',
                        type: texts[macIndex - 2] || texts[2] || '',
                        ip: texts[macIndex - 1] || texts[3] || '',
                        mac: texts[macIndex] || '',
                        status: texts[macIndex + 1] || ''
                    });
                });
                AndroidBridge.onDevicesReceived(JSON.stringify(results));
                AndroidBridge.log('Scraped ' + results.length + ' device rows');
            } catch (e) {
                AndroidBridge.log('scrapeDevices error: ' + e.message);
                AndroidBridge.onDevicesReceived('[]');
            }
        })();
    """

    // Run on the "WLAN > 2.4G Basic Network Settings" page to read current SSID/password.
    const val SCRAPE_WIFI_INFO = """
        (function() {
            try {
                var ssidInput = document.querySelector('input[id*="SSID" i], input[name*="SSID" i]');
                var pskInput = null;
                var rows = document.querySelectorAll('tr');
                for (var i = 0; i < rows.length; i++) {
                    if (rows[i].innerText.indexOf('PreSharedKey') !== -1) {
                        pskInput = rows[i].querySelector('input[type="password"], input[type="text"]');
                        if (pskInput) break;
                    }
                }
                var ssid = ssidInput ? ssidInput.value : '';
                var pwd = pskInput ? pskInput.value : '';
                AndroidBridge.onWifiInfoReceived(ssid, pwd);
                AndroidBridge.log('Wifi info scraped, ssidFound=' + !!ssidInput + ' pskFound=' + !!pskInput);
            } catch (e) {
                AndroidBridge.log('scrapeWifiInfo error: ' + e.message);
                AndroidBridge.onWifiInfoReceived('', '');
            }
        })();
    """

    // Run on the "WLAN > 2.4G Basic Network Settings" page to set a new password and submit.
    fun setWifiPassword(newPassword: String): String {
        val escaped = newPassword.replace("\\", "\\\\").replace("'", "\\'")
        return """
        (function() {
            try {
                var pskInput = null;
                var rows = document.querySelectorAll('tr');
                for (var i = 0; i < rows.length; i++) {
                    if (rows[i].innerText.indexOf('PreSharedKey') !== -1) {
                        pskInput = rows[i].querySelector('input[type="password"], input[type="text"]');
                        if (pskInput) break;
                    }
                }
                if (!pskInput) {
                    AndroidBridge.onWifiSaveResult(false, 'Could not find the WiFi password field on this page.');
                    return;
                }
                pskInput.value = '$escaped';
                // fire input/change events in case the page has JS validation listening
                pskInput.dispatchEvent(new Event('input', { bubbles: true }));
                pskInput.dispatchEvent(new Event('change', { bubbles: true }));

                var applyBtn = null;
                var candidates = document.querySelectorAll('input[type="button"], button, input[type="submit"]');
                for (var j = 0; j < candidates.length; j++) {
                    var label = (candidates[j].value || candidates[j].innerText || '').trim();
                    if (label === 'Apply') { applyBtn = candidates[j]; break; }
                }
                if (!applyBtn) {
                    AndroidBridge.onWifiSaveResult(false, 'Found the password field but could not find the Apply button.');
                    return;
                }
                applyBtn.click();
                AndroidBridge.onWifiSaveResult(true, 'Apply clicked. Check the WiFi tab in a few seconds to confirm.');
            } catch (e) {
                AndroidBridge.onWifiSaveResult(false, 'Script error: ' + e.message);
            }
        })();
        """
    }
}

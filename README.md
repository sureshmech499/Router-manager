# Router Manager (Huawei HG8145V5)

An Android app that gives you a TP-Link-Tether-style experience for a router
that doesn't have an official API: it drives your router's existing web admin
panel (the same one at `192.168.1.1` you already use in a browser) and
presents the results as native cards instead of raw HTML.

## Why it works this way

Huawei doesn't publish a consumer API for the HG8145V5 the way TP-Link does
for Tether. The only interface is the web admin panel. So this app embeds a
real (invisible) browser session, logs in through it, then reads/writes the
same HTML pages a person would use — just formatted nicely.

## Build a free APK with GitHub (no Android Studio needed)

This project includes a GitHub Actions workflow (`.github/workflows/build-apk.yml`)
that compiles the APK for you on GitHub's servers, for free.

1. Create a new repo on [github.com](https://github.com) (public or private —
   both get free Actions minutes)
2. Upload this whole folder's contents to that repo (drag-and-drop on the
   GitHub website works, or use `git push` if you're comfortable with git)
3. Go to the **Actions** tab of your repo — a "Build APK" run should start
   automatically (or click **Run workflow** if it didn't)
4. Wait ~2-3 minutes for it to finish (green checkmark)
5. Click into the finished run → scroll to **Artifacts** →  download
   `router-manager-apk` — that's a zip containing `app-debug.apk`
6. Transfer that APK to your phone (email it to yourself, Google Drive, USB,
   etc.) and tap it to install (you'll need to allow "install from unknown
   sources" the first time)

## Build it with Android Studio instead

1. Install [Android Studio](https://developer.android.com/studio).
2. Open this folder as a project (`File > Open`). It will auto-generate the
   Gradle wrapper files it needs on first sync.
3. Let it sync Gradle (needs internet the first time, to download Gradle +
   dependencies).
4. Plug in your Android phone (with USB debugging on) or use an emulator,
   and click Run — or use **Build > Build Bundle(s)/APK(s) > Build APK(s)**
   to just get the APK file from `app/build/outputs/apk/debug/`.


## How to use it

1. Make sure your phone is connected to your home WiFi (the router's admin
   panel is only reachable on your local network).
2. Open the app → tap the **Router Login** tab at the bottom. This shows the
   real router login page.
3. Log in with your router admin username/password.
4. Still in that tab, click through to **Status > User Device Information**
   once (same as in your browser).
5. Switch to the **Devices** tab and pull down to refresh — it will read
   whatever page is currently loaded and pull out the device list.
6. For WiFi password changes: in the **Router Login** tab, navigate to
   **WLAN > 2.4G Basic Network Settings**, then switch to the **WiFi** tab
   and tap **Refresh** to pull in the current SSID, edit the password field,
   and tap **Save Password**.

The app doesn't need to know the exact URLs of those pages — it just reads
whatever page is currently open in the background browser session, so it
should keep working even if your ISP's firmware build has slightly different
page addresses than a stock Huawei build.

## If device scraping or WiFi saving doesn't work

The scraping logic in `JsScripts.kt` was written from screenshots of your
router's pages, using pattern matching (looking for a MAC-address-shaped
cell, or a table row containing the text "PreSharedKey") rather than exact
HTML ids, so it should be fairly resilient. But firmware varies. If it comes
back empty:

1. Switch to the **Router Login** tab and confirm you're actually on the
   right page (Status > User Device Information, or WLAN > 2.4G Basic
   Network Settings).
2. Check Android Studio's **Logcat**, filter by tag `RouterManager` — the
   scripts log what they find (or don't find).
3. Send me that log output and I'll adjust the matching logic in
   `JsScripts.kt` for your exact firmware.

## Notes

- Only 2.4GHz WiFi password change is wired up (matches the page you
  screenshotted). The same pattern can be extended to 5GHz — just point the
  WLAN tab of the router at "5G Basic Network Settings" before refreshing;
  it uses the same PreSharedKey-row detection so it may already work as-is.
- The app uses plain HTTP (`usesCleartextTraffic="true"` in the manifest)
  because the router's admin panel isn't served over HTTPS — this is normal
  for local router admin pages, not a security downgrade of anything else.
- Router IP is hardcoded to `192.168.1.1` at the top of `MainActivity.kt`
  (`ROUTER_BASE_URL`). Change it there if yours is `192.168.100.1` or
  something else.

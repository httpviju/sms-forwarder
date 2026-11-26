<div align="center">

<img src="assets/banner.svg" alt="SMS Forwarder by Vijuu" width="100%" />

<br />

[![Release](https://img.shields.io/github/v/release/httpviju/sms-forwarder?style=for-the-badge&color=0F5C4D)](https://github.com/httpviju/sms-forwarder/releases/latest)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%E2%80%9336)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/httpviju/sms-forwarder/releases/latest)
[![Offline](https://img.shields.io/badge/Internet-Not%20Required-157A66?style=for-the-badge)](https://github.com/httpviju/sms-forwarder)
[![Author](https://img.shields.io/badge/Author-Vijuu%20(%40httpviju)-093B31?style=for-the-badge&logo=github&logoColor=white)](https://github.com/httpviju)

<h3>Minimal, Ad-Free, 100% Offline SMS-to-SMS Auto Forwarder</h3>

<p>
  Enter one destination phone number, turn the switch <strong>ON</strong>, and every incoming SMS forwards automatically over the cellular network — even when the app is closed or offline.
</p>

<a href="https://github.com/httpviju/sms-forwarder/releases/download/v1.0.0/app-release.apk">
  <img src="https://img.shields.io/badge/Download%20APK-v1.0.0%20(1.12%20MB)-0F5C4D?style=for-the-badge&logo=android&logoColor=white" alt="Download APK v1.0.0" />
</a>

</div>

---

## Why This App?

Most SMS forwarder apps on Play Store bundle heavy ad SDKs, trackers, subscriptions, and dozens of menus you never asked for. **SMS Forwarder** does one job cleanly:

| Feature | Details |
| :--- | :--- |
| **100% Offline Cellular SMS** | Uses Android's `SmsManager` over your SIM network — **no `INTERNET` permission** in the manifest. |
| **Zero Ads & Zero Bloat** | No ad SDKs, no analytics, no accounts, no popups (`1.12 MB` signed release APK). |
| **1-Screen Simplicity** | Enter the target phone number, tap **Save & Start**, and you're done. |
| **Runs After App Close** | Manifest-registered `SmsReceiver`, sticky `SmsForwarderService` (`stopWithTask="false"` + 1s `AlarmManager` restart), and `BootReceiver` on device reboot. |
| **Multipart & Dual-SIM Aware** | Combines long multipart SMS PDUs and forwards using the incoming SIM subscription when available. |
| **Self-Loop Guard** | Automatically skips forwarding if an SMS arrives from the configured destination number itself. |

---

## Quick Setup (4 Steps)

1. **Install** [app-release.apk](https://github.com/httpviju/sms-forwarder/releases/latest) on your Android phone (Android 8.0+).
2. Tap **Grant Permissions** (`SMS`, `Phone`, `Notifications`).
3. Tap **Allow** on **Allow Background Running** to exempt the app from battery optimization.
4. Enter your destination number (e.g. `+919876543210`) and tap **Save & Start** (use **Send Test** to verify).

> [!TIP]
> **Xiaomi / MIUI, Vivo, Oppo & Samsung users:** For maximum reliability after swiping the app out of Recents, also enable **AutoStart** / **Unrestricted battery** for **SMS Forwarder** in Android App Info settings.
>
> Standard cellular carrier SMS charges/plan apply. Incoming **RCS chats** (internet messages) must fall back to SMS to be captured by `SMS_RECEIVED`.

---

## Permissions Transparency

Every permission declared in [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml) exists strictly for local SMS forwarding:

| Permission | Purpose |
| :--- | :--- |
| `RECEIVE_SMS`, `READ_SMS`, `SEND_SMS` | Read incoming SMS broadcasts and forward them via `SmsManager`. |
| `READ_PHONE_STATE` | Detect the incoming SIM subscription for multi-SIM routing. |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_REMOTE_MESSAGING`, `POST_NOTIFICATIONS` | Show the persistent status notification so Android keeps forwarding alive. |
| `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Auto-start after reboot and prevent Doze mode from delaying SMS forwards. |

**Explicitly absent:** `INTERNET` — this app cannot send your SMS data over the internet.

---

## Build from Source

```bash
git clone https://github.com/httpviju/sms-forwarder.git
cd sms-forwarder
./gradlew testDebugUnitTest assembleRelease
```

To produce a signed release APK (`app/build/outputs/apk/release/app-release.apk`), add `keystore.properties` at the repository root alongside `app/release.jks`:

```properties
storeFile=release.jks
storePassword=your-store-password
keyAlias=your-key-alias
keyPassword=your-key-password
```

---

<div align="center">
  <sub>Crafted by <strong>Vijuu</strong> · <a href="https://github.com/httpviju">@httpviju</a> · Clean-Room Ad-Free Build</sub>
</div>

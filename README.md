# SMS Forwarder (Ad-Free)

Minimal, ad-free Android app that automatically forwards every incoming SMS to a single configured phone number, running reliably in the background even after the app is closed.

## Features
- **No ads, no analytics, no `INTERNET` permission**
- **Single-screen UI**: toggle Auto Forward ON/OFF, enter target phone number, view recent forwarding logs
- **Background persistence**: manifest `SmsReceiver` (`SMS_RECEIVED`) + sticky `SmsForwarderService` + `BootReceiver` + battery optimization prompt
- **Loop guard**: ignores incoming SMS from the target forward number itself

## Build
```bash
./gradlew testDebugUnitTest assembleRelease
```
For a signed release APK, create `keystore.properties` at the repo root (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) alongside `app/release.jks`.

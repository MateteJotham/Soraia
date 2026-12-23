# Soraia — Prototype, Sideloading & Tester Notes

Soraia is a privacy-first digital parenting habit timer, alert hub, and setup co-pilot built with Jetpack Compose and Firebase Firestore. *Previously prototyped as Kindred.*

## Sideloading & Prototype Installs (APK)
- Installing an APK outside Google Play requires enabling **Install unknown apps** for the browser or file manager used to open the APK.
- Android and Play Protect may show standard warnings for unsigned or non-Play sideloaded builds. Verify the APK came from your trusted build pipeline before continuing.
- Sideloaded APKs **do not auto-update** like Google Play Store builds; install newer releases manually to pick up fixes.
- **Security hygiene:** Never commit or distribute local keystores (`*.jks`, `debug.keystore`), signing passwords, service account keys, or `.env` secrets alongside builds.

## Privacy & Scope Posture
- Soraia uses **owner-scoped Firebase Authentication (Google Sign-In)** and Cloud Firestore security rules so each guardian can only read and write their own household records.
- Soraia **does not** request `AccessibilityService`, `NotificationListenerService`, SMS/call log access, or background app-usage spying permissions.
- The **Reviewed / Installed Apps** log under **Limits** is a **manual, guardian-maintained inventory** synced to your account—it does not scan a child's device in the background.
- For **hard OS-level app locks, Play Store install approvals, Chrome website restrictions, and bedtime enforcement**, hand off to **Google Family Link** directly from the app's setup checklists and shortcuts.

## Curated News & Tips
- The **News** tab currently displays **curated, dated editorial digests** (not live RSS scraping). Connect a backend RSS/news API in a future release for automatic live feeds.
- **Daily** and **Weekly Tip** cards rotate by calendar date/week and persist dismiss/helpful state in your account preferences without startup pop-ups.

## Suggested Tester Checklist
1. Sign in with Google, add 2 kid profiles (one cropped photo via Photo Picker, one preset avatar), and switch between them and **All Kids**.
2. Tap the **Guardian Avatar** in Home or Alerts & Controls to upload/change/remove a guardian photo or emblem.
3. Adjust sliders, presets (`School Day`, `Weekend`, `Wind-Down`), live timer controls, and log apps in **Reviewed / Installed Apps**.
4. Open **Guides** to verify per-child checklist badges across Family Link, TikTok, Instagram, Facebook & Messenger, and the **Quick Account & 2FA Audit**.
5. Open **News** to filter curated digests, tap **Action to Check**, and step through the **Weekly Tips Deck**.
6. Switch **Display Mode** (`System` / `Light` / `Dark`), verify persistence across relaunch, and test **Reset Timers**, **Test Alert**, and **Clear All** in **Alerts & Controls**.

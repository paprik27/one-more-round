# Releasing One More Round

## Files in this folder

| File | What it is |
|---|---|
| `store-listing.md` | App name, short and full description in English and Croatian, category |
| `privacy-policy.md` | Privacy policy (the app collects nothing). Needs a public URL, see step 4 |
| `screenshots/` | Six 1080×1920 phone screenshots with captions, ready for Play |
| `graphics/icon-512.png` | 512×512 store icon |
| `graphics/feature-graphic-1024x500.png` | Feature graphic (required by Play) |
| `make-graphics.ps1` | Rebuilds the screenshots and graphics from raw emulator shots |

The signed builds are **not** in git. Build them with:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"; .\gradlew.bat assembleRelease bundleRelease
```

- APK for friends: `app\build\outputs\apk\release\app-release.apk`
- AAB for Google Play: `app\build\outputs\bundle\release\app-release.aab`

Before every new build you hand out or upload, raise `versionCode` (and usually `versionName`) in `app/build.gradle.kts`. Phones and Play refuse an update with the same or lower `versionCode`.

## The signing key

`C:\Users\patri\Documents\OneMoreRound-signing\` holds the key (`one-more-round-release.jks`), its passwords (`keystore.properties`) and a readme. The build finds it automatically. **Back this folder up** (USB stick, password manager or private cloud). Without it you cannot ship updates to people who installed the APK.

## Sharing the APK with friends (free, now)

Friends open the APK on their phone, allow "Install unknown apps" for their browser or file manager when Android asks, and install. Updates install over the old version as long as they are signed with the same key, and saved scores stay.

## Google Play (when you're ready to pay)

1. **Create a developer account** at https://play.google.com/console/signup. Choose **Personal**, pay the one-time US$25 fee, and verify your identity (ID document) and a phone number. Verification can take a few days.
2. **Create the app**: Create app → name "One More Round", default language English, App (not game) or Game, Free. Accept the declarations.
   - Pick **Game → Board** if you want it found next to board game apps, or App → Tools. Either is fine.
3. **Turn on Play App Signing** (default for new apps). Upload the AAB; Google keeps the final app signing key and your key becomes the "upload key". If you ever lose the upload key, Google support can reset it.
   - Note: Play-installed copies are signed with Google's key, so friends who sideloaded the APK must uninstall it before installing from Play (their saved scores are lost once). After that, all updates come from Play.
4. **Privacy policy URL**: Play needs a public web page. Options: make the GitHub repo public and link the file; or publish `privacy-policy.md` as a public GitHub Gist; or any free page (Google Sites). Fill in the contact email placeholder first.
5. **App content** section (left menu → Policy → App content):
   - Privacy policy: paste the URL.
   - Ads: **No ads**.
   - App access: **All functionality is available without special access**.
   - Content rating: fill in the IARC questionnaire. Category "Utility, productivity, communication or other" or "Game"; answer **No** to violence, sex, language, drugs, and to gambling (the poker screen only counts chips for a real table, there is no betting or prizes). Expect rating PEGI 3 / Everyone.
   - Target audience: choose **18 and over** (or 13+). Avoid ages under 13; that brings in the stricter Families policy.
   - Data safety: **No data collected, no data shared**. "Is all user data encrypted in transit?" not applicable. "Do you provide a way for users to request deletion?" the app stores nothing off-device.
   - Government app: No. Financial features: None. Health: None. News: No.
6. **Store listing**: copy text from `store-listing.md`, upload `graphics/icon-512.png`, `graphics/feature-graphic-1024x500.png` and the six screenshots. Add Croatian under "Manage translations" if you want.
7. **Closed test (required for new personal accounts)**: Testing → Closed testing → create track, upload the AAB, add **at least 12 testers** by Gmail address (an email list or a Google Group), and send them the opt-in link. They must stay opted in for **14 days in a row**. Ask them to actually open the app a few times; Google can reject tests with no real use. If someone drops out, the count can restart, so invite 15 or more.
8. **Apply for production access** (Dashboard) after the 14 days. You answer a few questions about the test. Review usually takes a few days.
9. **Release to production**: Production → Create release → add the same (or newer) AAB → roll out.

## Before you submit: trademark risk

The app and its home screen show "7 Wonders", "Magic the Gathering" and "Lords of Waterdeep". Those names belong to their publishers (Repos Production; Wizards of the Coast for the other two). The store text in `store-listing.md` already avoids them, and the screenshots don't show the 7 Wonders or Waterdeep screens, but **the home screen screenshot (01-home) does show all three names**. Google sometimes rejects apps whose listing or screenshots use other companies' trademarks. If that happens, either drop `01-home.png` or rename the games in `GameRegistry.kt` to generic names and rebuild. Nothing has been renamed.

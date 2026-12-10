# Love Paragraphs for Her & Him

Android app (launcher name **Paragraphs**) for US / UK / CA / AU users looking for long love texts:
paragraphs for her, paragraphs for him, goodnight and good morning paragraphs, apologies, and more.
It is offline and has no accounts and no backend.

- Package / applicationId: `com.bytecraft.love.paragraphs.for.her.him.texts`
- Kotlin namespace: `com.bytecraft.love.paragraphs`. `for` is a Java/Kotlin keyword, so it cannot be a
  source package segment. The applicationId keeps it and the APK builds with it.
- Toolchain: same as RomanticMessage. AGP 9.2.1 with built-in Kotlin 2.4.0, Gradle 9.4.1,
  compile/target SDK 37, min SDK 26, GMA Next-Gen SDK 1.4.0, UMP 4.0.0.

## Build

Use JDK `C:\Users\nutri\.jdks\corretto-23.0.2`, set only for the build process (never globally):

```powershell
$env:JAVA_HOME = "C:\Users\nutri\.jdks\corretto-23.0.2"; .\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

`local.properties` (with `sdk.dir`) is git-ignored. Android Studio creates it.

## Owner placeholders (must be done before release)

| What | Where | Current state |
|---|---|---|
| AdMob app ID + 3 ad units | `gradle.properties` (commented keys) or, better, `~/.gradle/gradle.properties`: `ADMOB_APP_ID_RELEASE`, `ADMOB_SPLASH_APP_OPEN_RELEASE`, `ADMOB_TOPIC_LIST_NATIVE_RELEASE`, `ADMOB_AUDIENCE_SWITCH_INTERSTITIAL_RELEASE` | Debug and release both use Google's **sample** IDs (test ads only). All IDs are defined only in `app/build.gradle.kts`. |
| Firebase | Put `app/google-services.json` in place (git-ignored). The Google services plugin is applied only when the file exists. | No file. `firebase-analytics` is a dependency but does nothing without the file. |
| Privacy policy page | Publish the policy at `https://loveparagraphs.bytecraft.pk/#privacy` (the URL Settings opens; set in `app/build.gradle.kts`, override with gradle property `PRIVACY_POLICY_URL`) | URL is set; the page must be live before release. |
| Release signing | Keystore kept outside the repo, plus a `signingConfig` in `app/build.gradle.kts` (or sign in Android Studio) | None. `*.jks`/`*.keystore` are git-ignored. |
| UMP consent messages | AdMob console → Privacy & messaging: create the GDPR (UK/EEA) message and, if wanted, the US state message | Splash runs UMP (`requestConsentInfoUpdate` + `loadAndShowConsentFormIfRequired`) before any ad request; ads are initialised and requested only when `canRequestAds()` is true; Settings shows "Privacy options" when `privacyOptionsRequirementStatus` is REQUIRED. |
| Store listing | Play Console | See "Store listing" below. |

## Features (MVP)

- **Splash:** the launcher screen; runs consent and the App Open ad (see Ads), then opens Home.
- **Home:** For Her | For Him switch (remembered), then 8 topic cards: Long Love Paragraphs,
  Goodnight, Good Morning, I'm Sorry, Miss You, Anniversary, After a Fight, Just Because.
- **Topic list:** each preview shows 2 lines, a word count and a Short / Medium / Long badge
  (≤100 / ≤170 / more words).
- **Reader:** the full paragraph in Lora serif with an optional "Their name" field that fills
  `{name}` in the text. Previous, Copy, Favourite and Next sit in a floating toolbar, next to a coral
  Share FAB that opens the share sheet directly.
  Without a name the text uses "love", capitalised at the start of a sentence.
- **Favourites:** opened from the heart icon on Home's toolbar. Covers both audiences.
- **Settings:** rate, share app, privacy policy, privacy options (only when UMP requires it), version.
- **Content:** 240 originally written paragraphs (2 audiences × 8 topics × 15), 61–215 words each,
  in `app/src/main/assets/paragraphs.json`. `BundledContentTest` checks the counts, lengths and
  `{name}` use.

## Ads (this app's own placement)

| Placement | Rule | Code |
|---|---|---|
| App Open, Splash | Cold start: Splash runs UMP, then (only if ads are allowed) requests an App Open ad while a loader runs. The ad shows as soon as it loads; Home opens after it closes, or at 12 s without it (UMP time counts inside the 12 s, but an open consent form is never cut off), or at once when ads aren't allowed or the request failed. | `ui/SplashActivity.kt`, `ads/AdTimings.kt`, `monetization/AppOpenSlot.kt` |
| Native, topic list | After the 2nd preview, then after every 4th (6th, 10th, 14th, …). Never the last row. The ad card is the same size as a preview card (icon, one-line headline and body, small CTA, no media). A slot with no ad takes no space. | `ads/ListAdPlan.kt`, `ui/ParagraphListAdapter.kt`, `ads/ParagraphNativeRenderer.kt` |
| Interstitial, For Her ↔ For Him switch | At most once per session (process lifetime), no other condition. The once-per-session slot is used by the first switch even if no ad loads, so the loader never repeats. A full-screen "Ad is loading…" dialog always comes first: at least 0.7 s, then the ad as soon as it is loaded; at 6 s (or at once after a failed load) the dialog closes and the app continues without the ad. | `ads/OncePerSessionGate.kt`, `ads/AdTimings.kt`, `ads/AppAds.kt`, `ui/AdGateDialog.kt` |

These are the only placements. The Reader, Favourites and Settings have no ads, and nothing appears
between Share and the share sheet.

`:monetization` is a trimmed take on RomanticMessage's module: one `MobileAds.initialize` owner
(`AdsSdk`, background thread, only after UMP allows ads), one consent owner (`ConsentGate`), and
one class per format. It has no Remote Config, analytics or mediation yet.

## Design (Material 3 Expressive, XML Views)

Material Components 1.14.0 (newest stable; it ships the Expressive theme and widgets for Views):

- Theme parent `Theme.Material3Expressive.Light.NoActionBar`, with the app's own colours on top.
- For Her | For Him: a connected button group (`Widget.Material3Expressive.MaterialButtonToggleGroup`).
- Topic cards: an asymmetric "note" corner shape, and each topic number sits in its own rounded
  polygon (heart-like cookie, sun, clover, flower, …). The polygons are drawn with
  `androidx.graphics.shapes`, because MDC's `MaterialShapes` presets are `@RestrictTo` in 1.14.0
  and fail lint.
- Reader: `FloatingToolbarLayout` plus `Widget.Material3Expressive.FloatingActionButton.Medium`.
- Topic and Favourites lists show `LoadingIndicator` (contained) while content loads off the main thread.
- Spring motion: the paragraph springs in on Next / Previous and the favourite heart pops. Both use
  the theme's `motionSpringDefaultSpatial` token through `MotionUtils.resolveThemeSpringForce`.


A "notes / letter" look: cream paper (`#FAF5EC`), charcoal ink (`#2A2826`), one coral accent
(`#E2574A`), Lora serif for paragraphs and titles, Inter for the UI (both SIL OFL 1.1, licences in
`licenses/`). The adaptive icon is a coral speech bubble with text lines and a small heart on cream,
with a monochrome layer for themed icons.

## Store listing suggestions (US/UK)

- **Title (30 max):** `Love Paragraphs for Her & Him` (29)
- **Short description (80 max):** `Cute long paragraphs for your girlfriend or boyfriend. Copy, add a name, send.` (78)
- **Full-description keywords** (use naturally in sentences, don't stuff them): paragraphs for her,
  paragraphs for him, cute paragraphs for your girlfriend, cute paragraphs for your boyfriend, long
  love paragraphs, love texts for her, love texts for him, goodnight paragraphs for her / him, good
  morning paragraphs, sweet texts to send your boyfriend, deep love messages, apology paragraph,
  I'm sorry paragraph for girlfriend, miss you texts, long distance relationship texts, anniversary
  paragraph for boyfriend, anniversary message for wife / husband, make up after a fight, just
  because texts, paragraphs to make her cry (happy tears), copy and paste love paragraphs. UK
  spelling variants: "favourite", plus "texts for my girlfriend" and "message for my partner".

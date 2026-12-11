# Love Paragraphs for Her & Him

Android app (launcher name **Paragraphs**) for US / UK / CA / AU users looking for long love texts:
paragraphs for her, paragraphs for him, goodnight and good morning paragraphs, apologies, and more.
It works offline and has no accounts. Content comes from the Bytecraft content API, with a bundled copy for offline use.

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

## Release setup and owner checklist

| What | Where | Current state |
|---|---|---|
| AdMob IDs | `ReleaseAdIds` in `app/build.gradle.kts` (release only; debug keeps Google's sample IDs). A gradle property `ADMOB_*_RELEASE` overrides one. | Done: app `ca-app-pub-8717624487420640~6788067216`; App Open `/5474985546`; interstitial `/5339254179`; native `/5577772373` (one unit for every native slot). |
| Firebase (Analytics, FCM, Crashlytics) | `app/google-services.json` (project `love-paragraph`; git-ignored, never committed). The Google services and Crashlytics plugins are applied only when the file exists (`BuildConfig.FIREBASE_CONFIGURED`). | Done. Debug builds send nothing to Analytics or Crashlytics (manifest switch `FIREBASE_COLLECTION`); release collects. Analytics consent mode v2 follows UMP's TCF answer (`analytics/FirebaseConsentMode.kt`; manifest defaults until UMP first answers). |
| Remote config / content API | `https://content.bytecraft.pk/api/v1/apps/love-paragraphs/{config,content}` (base URL in `app/build.gradle.kts`, override with gradle property `CONFIG_BASE_URL`) | Live. |
| Privacy policy page | Publish the policy at `https://loveparagraphs.bytecraft.pk/#privacy` (the URL Settings opens; set in `app/build.gradle.kts`, override with gradle property `PRIVACY_POLICY_URL`) | URL is set; the page must be live before release. |
| Release signing | Upload key outside the repo. `local.properties` (git-ignored) holds `RELEASE_KEYSTORE`, `RELEASE_KEY_ALIAS`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_PASSWORD`. The release `signingConfig` is created only when all four are set and the keystore exists; otherwise the release build is unsigned. | Done. `.\gradlew.bat :app:bundleRelease` gives `app/build/outputs/bundle/release/app-release.aab`. |
| app-ads.txt | `https://bytecraft.pk/app-ads.txt` (the developer website in Play Console must be `bytecraft.pk`) must contain the line `google.com, pub-8717624487420640, DIRECT, f08c47fec0942fa0` | Owner to check before release; AdMob limits serving until it verifies. |
| UMP consent messages | AdMob console → Privacy & messaging: create the GDPR (UK/EEA) message and, if wanted, the US state message | Splash runs UMP (`requestConsentInfoUpdate` + `loadAndShowConsentFormIfRequired`) before any ad request; ads are initialised and requested only when `canRequestAds()` is true; Settings shows "Privacy options" when `privacyOptionsRequirementStatus` is REQUIRED. |
| Store listing | Play Console | See "Store listing" below. |

## Features (MVP)

- **Splash:** the launcher screen; runs consent, the remote config and the App Open ad (see below), then opens Home.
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
- **Content:** 240 originally written paragraphs (2 audiences × 8 topics × 15), 61–215 words each.
  They are served by the content API and also bundled in `app/src/main/assets/paragraphs.json` (the
  offline / first-launch copy). `BundledContentTest` checks the bundle's counts, lengths and `{name}`
  use. See "Content API" below.

## Content API

`GET {CONFIG_BASE_URL}apps/love-paragraphs/content` (live, version 3). The contract is in the backend
repo, `docs/API_CONTRACT.md`, section "Content document". Topics are the API categories, and the
audience is `attributes.audience`. The length badge is still computed from the word count.

- **Load (never waits on the network):** the cached API response if it is still valid, otherwise the
  bundled JSON. It is loaded once per process and kept in memory (`data/ParagraphRepository.kt`,
  `ContentRules.choose`).
- **Refresh:** Splash starts it once per process, in the background. It is not part of the 12 s App
  Open cap, and nothing waits for it.
  - The request sends `If-None-Match` with the saved ETag.
  - `304` keeps the cache.
  - `200` is validated, then written atomically (`files/content_api.json` via `AtomicFile`). The ETag
    is saved after the write. The new content is used from the next app start.
  - `404`, errors, timeouts and invalid JSON keep what the app has (`data/ContentRefresh.kt`,
    `ContentStore.kt`).
- **Parsing:** unknown keys are ignored. An invalid category or item is skipped: no id, no text,
  unknown category, unknown audience, or a duplicate id. A document from another app, or with no valid
  item, is rejected as a whole (`data/ApiContentParser.kt`).
- **Topics on Home:** the API categories' names, subtitles and order. A topic with no paragraphs for
  the chosen audience is hidden. A topic the app has no art for gets a generic shape.
- **Favourites:** these are keyed by the item id. The live API uses the same 240 ids as the bundle, so
  nothing changes today. If an id ever changes, a saved favourite is mapped to the API item with the
  same text (`ContentRules.migrateFavourites`).
- **Tests:** `ApiContentTest` parses the contract example and a saved copy of the live response
  (`app/src/test/resources/`).

## Remote config, push and prompts

**Remote config.** Splash fetches `{CONFIG_BASE_URL}apps/love-paragraphs/config` in parallel with UMP and
the App Open request (3 s timeouts):

```json
{"maintenance":{"enabled":false,"message":""},
 "update":{"min_version_code":1,"latest_version_code":1,"message":""},
 "store_url":"https://play.google.com/store/apps/details?id=com.bytecraft.love.paragraphs.for.her.him.texts"}
```

The last good response is cached. Splash waits up to 3 s for a fresh answer, then uses the cache. With no
answer and no cache it fails open. Missing fields also fail open. The checks run in this order:

1. `maintenance.enabled` shows a full-screen maintenance screen with the message and "Try again".
   "Try again" fetches again; when the server no longer blocks, the app restarts through Splash.
2. `versionCode < min_version_code` shows a full-screen required-update screen. "Update" opens
   `store_url` (fallback: this app's Play page). There is no way past it; back closes the app.
3. `versionCode < latest_version_code` shows a bottom sheet on Home (Update / Later). "Later" keeps it
   quiet for 24 h.

Splash never shows the App Open ad with maintenance or a required update, and it never cuts off an open
consent form. Code: `config/` (`ConfigDecision` holds the rules), `ui/BlockingActivity.kt`,
`ui/PromptSheet.kt`.

Debug builds only: `adb shell setprop debug.lp.config maintenance|hard|soft` forces a state on top of
whatever config there is. Clear it with `adb shell "setprop debug.lp.config ''"`. Each Splash reads it.

**Push (FCM).** This needs `google-services.json`. On start, the app creates the notification channel
"Paragraphs" and subscribes to the topic `all`. A background push is shown by the system with the
app's channel, icon and coral colour. A foreground push is shown by `push/ParagraphsMessagingService`.
A tap opens the app through Splash.

**Prompts after a copy or share.** A "return" is the next time the Reader comes back after a Share
(the share sheet closed) or after a Copy once the user left the app to paste.

- 1st return: Play's in-app review flow, once for good. Play decides whether the card actually shows.
- 2nd return: on Android 13+ without the permission, a small explainer sheet. "Allow" opens the system
  `POST_NOTIFICATIONS` request. It is asked once for good.

Each return gets at most one prompt. There is no prompt while an ad, the "Ad is loading" dialog or
another sheet is on screen; that prompt moves to a later return. Code: `prompts/`, wired in
`ui/ReaderActivity.kt`. State is kept in `shared_prefs/prompts.xml`.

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

# Reelief validation record

## v3.3.1 release artifact — 2026-12-18

Rebuilt from the pinned development assembly with the embedded Reelief version set to `3.3.1`. All 38 automated tests and the eight-patch build, DEX verifier, alignment, and APK signature checks passed. The certificate matches v3.3.0. The user confirmed the floating-navigation development build works on their phone; the final versioned artifact has not been installed for a separate device check. Timed expiry playback and the broader acceptance gaps remain open.

Release artifact: `Reelief-v3.3.1-arm64-v8a.apk`; SHA-256 `7a71de72c910ae99237190109ba1f00d02867fbe3eff521ceac94a048c2d8497`. Package `com.instagram.android.reelsblocker`, base version `457.0.0.55.73`, version code `386314341`, arm64-v8a. Publication is pending.

## Prefer floating navigation — 2026-12-17

The pinned base has native `FLOATING`, `FIXED`, and `FIXED_IN_FLOATING_POSITION` tab-bar styles. The patch overrides only the MobileConfig experiment result in the shared floating-navigation gate (`LX/01AI;->A01`), preserving earlier compatibility checks and native styling/inset/temporary transitions. **Force floating bar** defaults on; turning it off restores the native experiment selection. The settings activity rebuilds navigation immediately when changed.

All 38 repository tests and the eight-patch build/independent DEX verification passed, including the default override, persisted opt-out, and native fallback. Aligned signed development APK: `native-patches/.local/floating-nav-457/Reelief-floating-nav.apk`, SHA-256 `e8a8f4d14dbb9decc43959888da1edde4626f978eb3a9e99154a1e937e420974`. Its signature matches the previous pause-grace build. The user confirmed the floating bar works on their phone on 2026-12-18. ADB remains unavailable in the sandbox; detailed navigation/inset behavior and opt-out still require separate device checks.

## Finish the current reel after pause expiry — 2026-12-17

The pause deadline still restores reel launch, tab selection and paging restrictions immediately. The navigation task rebuild needed to remove the Reels tab is deferred while a tracked Clips pager is visible in the focused host window. It is retried every 500 ms until the viewer is no longer visible; unfocused hosts retry on window focus. The saved hide-tab setting remains independent. Settings explain the new behavior.

All 37 repository tests passed, including ten deterministic pause-controller scenarios with synthetic Android views and clock. The eight-patch build and independent generated DEX verifier passed. The unsigned output is `native-patches/.local/pause-grace-457-final/result-unsigned.apk`. The aligned, signed development APK is `native-patches/.local/pause-grace-457-final/Reelief-pause-grace.apk`, SHA-256 `8cb5d60f5431ccf4c88ac2ab8cc9fa5118d0664ae7a47e3680a6aabcf4137a4a`. APK verification confirmed the same signing certificate as v3.3.0. It has not been installed: ADB could not start in the current sandbox. Real device checks remain necessary for playback continuity, swipe/auto-advance resistance, native Back/tab switching, comments overlays, and hiding the tab after leaving the viewer. The prior forced-return behavior described below is superseded by this development change.

## Pause navigation regression fix — 2026-12-07

The native tab controller now registers its host directly. A visibility change rebuilds the main task without restoring Instagram's previous tab or swipe position. Direct and swipe-based Reels destinations consult the pause deadline.

The signed build installed in place on the A059 test phone and retained its original installation timestamp. Three pause activations showed Reels immediately after leaving settings. The first two used early resume and restored the hidden tab. During the third, Reels was selected when the full five-minute timer expired. Reelief returned to navigation with the tab hidden. Home swipes in both directions stayed out of Reels after early resume and after timed expiry.

All 34 repository tests, the generated DEX verifier, and the Android ART smoke test passed. The ART test also checked that expiry defers the navigation rebuild while another window has focus and applies it when navigation regains focus. Full hardware expiry was tested with Reels open in the foreground.

## Pause reveals the Reels tab — 2026-12-05

A five-minute blocking pause now temporarily overrides **Hide Reels tab** without changing its saved value. The native navigation Activity is recreated when effective visibility changes, so the tab list and pager indexes are rebuilt together. Expiry or early resume restores the saved visibility; a tab already configured as visible remains visible. Window focus also checks expiry after device sleep.

All 34 automated tests, the eight-patch build, and the expanded generated DEX verifier passed. The Android smoke-test artifact compiles with additional assertions for pause visibility, saved-preference preservation, expiry, early resume, and an already-visible tab. Signed output: `.local/pause-tab-457/Reelief-pause-tab.apk`. The same-key streamed update succeeded on the connected A059 phone on 2026-12-05, preserving the original first-install timestamp of 2026-11-26 13:56:00. Launch verification returned `Status: ok`. The user confirmed that the pause-tab change works on the phone. Automated smoke-test execution and separate timed-expiry, early-resume, and sleep/wake observations remain unverified.

The supported development target is **Instagram 457.0.0.55.73**, arm64, with output package `com.instagram.android.reelsblocker`. The latest recorded device observations are from **2026-11-28 on Android 17**.

## Current behavior

Reel limiting stays enabled. Known DM and Home-feed source names may open a single reel; unknown sources are blocked. Viewer paging and identified next/previous/auto-advance commands are intercepted. Home defaults to Following, Home responses are filtered for identified ad formats, and the Reels tab is removed. Existing saved Home/tab/ad preferences remain readable.

Release v3.0.0 has no controls entry. The development settings build restores the controls behind a long press on the native profile menu, with a timed pause for reel blocking.

## Recorded evidence

| Area | Observed result | Limit |
| --- | --- | --- |
| Original input | Play Store version `457.0.0.55.73`, version code `386314341`; base and six split signatures/digests verified | Production APK allowlist remains empty |
| Assembly | All 33 base DEX files and audited resource IDs preserved | Development input, not release approval |
| Clone startup | Signed side-by-side clone launched; streamed same-key update retained the signed-in session and first-install timestamp | One phone/account configuration |
| First-run label | Preserving the resource-backed application label fixed `WaitingForStringsActivity` startup failure; launcher alias carries Reelief | Android 17 observation |
| Navigation | Home, Direct, Search, and Profile visible without Reels | Complete route coverage pending |
| DM reel | Native viewer showed video; two upward swipes and one downward swipe retained the reel; pager reported `scrollable=false`; Back returned to the DM | Sampled shared attachment only |
| Following Home | Native one-page Home, story tray, and Following end marker visible | Feed had no populated posts available for pagination sampling |
| Home ad filter | Seven synthetic device cases preserved absent/organic items and dropped sponsored metadata plus three dedicated ad types | Live ad delivery not observed |
| Build inspection | Patch report, package/label metadata, and independent generated DEX checks passed on recorded builds | Static checks cannot prove complete runtime enforcement |

Earlier representative signed output digests, retained to identify local evidence:

| Build | SHA-256 |
| --- | --- |
| First-run label fix and sampled DM playback | `e4342f64b01b5795aa2675f53ff2921c8477b5d607cd5a2435b4d05a7d055277` |
| Following Home | `f06b14e7729bd951301d4213dd578650a1b4f1275b692cd36e5d84d71e04ae28` |
| Home ad filter | `9e421342284d9309ad241e0a1c8b846cb7d8b1810947f117756d9356e31dce94` |
| Historical controls build, now superseded | `3fa3d450c7ec5ede4671ffff216a55af1c461c6314181cb4d2716c833ef87981` |

These are historical outputs, not hashes of a newly signed artifact from the cleaned repository. Capture receipts, assemblies, and device artifacts remain ignored locally.

## Remaining acceptance checks

| Area | Required checks |
| --- | --- |
| Allowed playback | Home-feed reel playback; additional DM variants; Back and swipe resistance across repeated openings |
| Restricted entry | Profiles, Explore, search, hashtags, saved content, notifications, external links, cached media; no visible frames or audio on blocked routes |
| Home content | Populated Following feed, refresh, pagination, and live sponsored delivery |
| Preserved features | Login, DMs, attachments, notifications, Stories, inline video, sharing, links, and profile browsing |
| Lifecycle | Rotation, cold/warm launch, rapid navigation, background/resume, and process recreation |
| Updates | Same-key streamed updates preserve installation identity and session |
| Personal use | Seven days without unresolved bypasses, crashes, or preserved-feature regressions; not yet completed |

Record exact input/output digests, tool versions, hook matches, device/Android version, and pass/fail for new checks. Avoid account identifiers, message text, credentials, media, and response bodies in logs. Each future Instagram release needs its own binary review, hook audit, build inspection, and device acceptance.

## Repository cleanup verification — 2026-11-26

All 23 preparation and synthetic bytecode tests passed with the pinned JADX dependency present. The cleaned patch compiled and applied exactly the four expected patches to the pinned development assembly. Package identity, resource-backed application label, Reelief launcher label, and independent generated DEX verification passed. The unsigned output SHA-256 is `1cdf1f89940e4c2dd47c2700d603d64aa4187902a4d614f89cd3e53ecaedd23f`.

The build still emits deprecation warnings for the pinned Morphe API. No signed installation or new runtime device checks were performed during this cleanup; the remaining acceptance checks above still apply.

## Seen-post hiding and bulk cutoff — 2026-11-26

All 30 preparation, synthetic DEX, and seen-history tests passed. The five-patch build passed package/label checks and independent generated DEX verification. An opt-in app_process test ran the actual smali bridges on Android ART with synthetic accounts/media, covering qualified views, carousel recording, account/module isolation, non-post units, immutable input lists, all-seen pages, persisted history, publication cutoffs, and fail-open cases.

The signed update installed in place on the Android 17 test phone. Android retained firstInstallTime `2026-11-26 13:56:00`; the signed-in Home remained available. The user confirmed that viewed posts disappear correctly. Native carousel-container tracking was also added because that path can bypass the standard impression builders.

The requested bulk action returned `marked_all=true` and persisted cutoff `1795698575` (2026-11-26T18:39:35+05:30) for the active Following account using temporary same-signature local instrumentation. A cold Home launch after the action showed no post rows and no loading indicator, with the Home tab and native page host intact. The temporary maintenance package and synthetic runner were then removed. This marks unloaded posts by native publication time; newer posts remain eligible, and unknown publication timestamps fail open.

Signed build: ignored `.local/reelief-seen-457-r4/reelief.apk`, SHA-256 `701768b4e3ffd9e51c03e783c70fe7f4a1078fb343773c01d4cc91a9a1e6bf4a`. Complete real-world route/lifecycle/pagination coverage and the seven-day acceptance period above remain pending.

## Empty-feed shimmer fix — 2026-11-26

The earlier post-count/loading-ID inspection missed a visually persistent skeleton: Instagram retained its native `local_shimmer` adapter item after an all-filtered delivery. A device screenshot confirmed the defect. The bridge now returns a native modern end-of-feed demarcator with stable local identity, title, and refresh guidance whenever filtering empties a page. It preserves the original list and does not change pagination metadata.

All 30 automated tests passed. The expanded ART bridge test passed, including the Redex model constructor hierarchy, native terminal-row identity/copy, unchanged truly empty input, and existing account/visibility/cutoff checks. The signed build passed the output DEX verifier and installed in place. A hardware screenshot and UI dump confirmed one end-of-feed container, the caught-up heading and copy, preserved Stories and navbar, and no skeleton. Native refresh still waits for Instagram's request completion; this fix does not claim faster server responses.

## Reelief branding and Nothing OS — 2026-11-26

The user-supplied outline wordmark is retained in `assets/branding/`, with black/white variants and an authored R symbol. The resource patch updates local labels, native header wordmarks, splash assets, launcher aliases, foreground/background layers, and the dedicated monochrome layer while preserving resource IDs and a resource-backed app label. Downloaded resource templates are branded before format arguments; URLs, identifiers, policy titles, and styled text are protected.

All 33 automated tests passed, and the six-patch build passed the independent DEX verifier. The signed update installed in place on the Nothing phone using the existing key. A temporary same-signature instrumentation test returned `branding_passed=true`: app label Reelief, adaptive launcher icon, non-null transparent monochrome layer, 1,419 ink pixels, and maximum ink radius 32.596 pixels in the 108-pixel viewport (inside the safe circle). Protected URL and Android span checks passed. The test package was removed afterward. The device resolves Home to `com.nothing.launcher/com.android.searchlauncher.SearchLauncher`.

The second same-signature confirmation returned `light_dark_wordmarks_passed=true`, verifying black ink in a light configuration and white ink in a dark configuration without changing system theme settings. A cropped hardware capture also confirmed the centered white R in the Nothing launcher’s circular icon. A hardware screenshot confirmed the white supplied wordmark in the dark Home header with native Stories, navigation, and caught-up state intact. Server-rendered UI outside the patched resource wrappers may still name Instagram's service. No claim is made for every Nothing OS release or third-party icon pack. Signed APK SHA-256: `43ec1663b4682e93450aa1f14de58fd08b4d0026eebd1375d9498ef9c60a8949`.

## v3.0.0-beta.1 release artifact — 2026-11-26

The wordmark generator and both Android wordmark vectors now use 94.5 × 30 dp, exactly 75% of the prior 126 × 40 dp intrinsic size. The final build passed the exact-input patch report, independent generated DEX checks, and APK signature verification with the existing signer. All 33 automated tests passed. The final sizing build was not installed by the maintainer; the user requested an install command and chose to install it themselves.

Published artifact name: `Reelief-v3.0.0-beta.1-arm64-v8a.apk`; SHA-256 `c697c3a15b9440dbc4c1fc4d70c4802e7591746971fd67c12724ac68987cb885`. Base version `457.0.0.55.73`, version code `386314341`, package `com.instagram.android.reelsblocker`, arm64-v8a, declared minimum SDK 28. No private on-device account data or signing keys are included in this artifact. Existing runtime acceptance gaps still apply, so the release is labeled prerelease.


## v3.0.0 release artifact — 2026-11-26

The native load-more visibility check now suppresses its footer only when a Following adapter ends with Reelief's local caught-up marker. Network request state/cursors and the separate pull-to-refresh controls are unchanged. The empty-state copy no longer includes the refresh sentence.

The bottom startup lettering is 50% smaller: legacy splash dimensions are 63 × 20 dp, and Android 12+ uses a centered 0.5 scale inside the system branding-image canvas. Both light/dark configurations use the supplied outline; Home header dimensions remain 94.5 × 30 dp. Compiled APK resource inspection confirmed the new dimensions, transform, and splash style references.

All 33 automated tests passed. The synthetic Android ART bridge checks passed on the connected Android 17 phone, including footer hiding, other-module isolation, nonterminal/new-post/empty-page behavior, and uninitialized-loader fail-open handling. The six-patch build, independent output DEX verifier, and same-key APK signature checks passed. The final APK was supplied to the user for installation; no maintainer-installed visual or cold-start verification is claimed for these changes. Existing acceptance gaps above remain open.

Published artifact name: `Reelief-v3.0.0-arm64-v8a.apk`; SHA-256 `43e8bd643bf5025e0ecb9259db1b53663626b438e9cee6403c5749935ab807a8`. Package `com.instagram.android.reelsblocker`, base version `457.0.0.55.73`, version code `386314341`, arm64-v8a. No signing material or on-device account data is included.

## Stories ad filter development build — 2026-11-28

The signed build from the pinned Instagram 457 assembly passed all 33 repository tests and the independent DEX verifier. The verifier checks that the pool inserter returns its native rejection status, the backing list skips ads before modification, and the viewer projection advances past paid candidates. An Android ART smoke test of the actual classifier passed paid, organic, null, and disabled cases with a synthetic Story model.

The APK installed as an in-place update on the Nothing test phone with its original install time preserved. The user reported that paid cards were absent with the filter enabled and appeared frequently after disabling it on the same phone. The user then re-enabled the filter.

## Settings development build — 2026-11-28

The settings build passed all 33 repository tests and the independent DEX verifier. The Android ART checks covered the seen-post preference and history retention, the five-minute deadline, early resume, and expiry. On the Nothing test phone, a normal tap opened Instagram's profile menu, a long press opened Reelief settings, and the Stories ads and Reels tab switches changed state and were restored. A real five-minute pause in the preceding visual revision returned the page to **Reel blocking on** automatically. The final build passed the on-device pause and early resume checks. Hardware captures verified the short labels and switch contrast in dark mode and in light mode with 130% text scaling. Live pager behavior for a Reel already open at expiry was not exercised on the phone.

The settings card revision adds a separate info action for all six controls, with explanations in native dialogs. Switch colors are monochrome. The pause countdown appears in the existing button so starting a pause keeps the settings layout stable. The revision passed all 33 repository tests and the output DEX verifier.

Hardware checks of the card revision confirmed all six info dialogs, dismissal through the button, Back, and outside taps, and stable toggle bounds before and after pausing at default and 130% text scale. The final signed update uses concise explanations in styled monochrome dialogs. Its installation and short pause/Stories descriptions were verified on the phone.

## v3.1.0 release artifact — 2026-11-29

A fresh seven-patch build passed all 33 automated tests and the independent generated DEX verifier. Alignment and same-key signature checks passed. The rebuilt signed APK has the same digest as the final settings build tested on the phone.

Published artifact name: `Reelief-v3.1.0-arm64-v8a.apk`; SHA-256 `33fdd837447ddb90579110bdb8b866af6cdc4af38df08b08c8270307e1bc2fdb`. Package `com.instagram.android.reelsblocker`, base version `457.0.0.55.73`, version code `386314341`, arm64-v8a. Existing runtime coverage limits above remain open.

## v3.1.1 notification icon fix — 2026-11-29

The resource patch replaces every configuration of `notification_icon` (0x7f08172e) and `direct_notification_icon` (0x7f08064f) with a dedicated 24 dp white Reelief R on transparency. Both source images were Instagram camera symbols. Resource IDs and native theme references are preserved; the patch fails if either expected resource is absent.

All 34 automated tests and the independent generated DEX verifier passed. Compiled APK inspection confirmed both original IDs resolve to the new vector geometry, dimensions, and white fill. The APK was aligned, signed with the existing key, and installed using a streamed in-place update on the Nothing phone. Its on-device SHA-256 matches the signed artifact and the original installation timestamp was preserved. A newly received notification has not yet been visually verified. Existing runtime coverage limits remain open.

Published artifact name: `Reelief-v3.1.1-arm64-v8a.apk`; SHA-256 `390beed421cc1798cefddcb0970ddc02b70a45d61d925058115cc2e77cf7a89c`. Package `com.instagram.android.reelsblocker`, base version `457.0.0.55.73`, version code `386314341`, arm64-v8a.

## Reels ad filter development build — 2026-11-29

Added the independent **Hide Reels ads** preference, enabled by default. The filter uses the native Clips sponsored flag and media sponsorship metadata. Batch add/update paths filter before native bookkeeping, and single/capability/replacement paths reject paid candidates before insertion. Caller-owned lists are preserved. The filter does not depend on reel blocking or its pause deadline; already loaded viewer content may require reopening.

All 34 existing automated tests passed. The eight-patch development build and expanded independent generated DEX verifier passed, including the Reels classifier and insertion guards. The unsigned output is retained locally at `.local/reels-ads-457-final/result-unsigned.apk`. No signing, installation, or device testing was performed for this change. Live sponsored delivery, organic paging, all-ad batches, and toggling during paused playback remain for user testing.

The Reels ad development build was subsequently aligned, signed with the existing personal signer, and installed with a streamed in-place update at the user's request. ADB reported `Success`. Signed artifact: `.local/reels-ads-457-final/Reelief-reels-ads-test.apk`; SHA-256 `792568b8a2c8b94f12fde69c24c14fa4eb0b1ae5ae3a46c85d5678ed28cdb286`. Live ad filtering remains for user testing.

The user confirmed that Reels ad filtering works on the installed development build. The update preserved firstInstallTime `2026-11-26 13:56:00`. This confirmation covers the user’s sampled playback; broader route and lifecycle acceptance checks remain open. The source revision is tagged `v3.2.0`.

## Immediate layout settings — 2026-11-29

Changing **Hide Reels tab** or **Following Home** now saves and activates the preferences and immediately rebuilds the main task, returning to Home. The separate apply action and pending-layout visibility state have been removed. Other switches still update without rebuilding the task. Info descriptions explain the immediate return to Home.

All 34 automated tests, the eight-patch build, and the independent generated DEX verifier passed. Compiled callback inspection confirmed that only the two layout keys activate layout and restart the main task, after saving the selected value. The update uses the existing personal signing certificate. Signed artifact: `.local/layout-auto-apply-457/Reelief-layout-auto-apply.apk`; SHA-256 `236bf497236edbf438f8401c6e539aee31efa9622fc0bde07c37fb8d02f26737`.

ADB reported `Success` for the streamed in-place installation. Live toggle behavior remains for user testing.

## Keep settings visible during layout changes — 2026-11-29

The layout-toggle restart now builds the task with Reelief settings as its top Activity, suppresses the navigation transition, and passes the settings scroll position into the replacement Activity. Back reveals native navigation built from the new preferences. No apply button or confirmation is required. This supersedes the return-to-Home interaction described in the preceding development entry.

All 34 automated tests, the eight-patch build, generated DEX verification, and same-key APK signature verification passed. Signed artifact: `.local/layout-stay-settings-457/Reelief-stay-in-settings.apk`; SHA-256 `3363e5c7f5eddec109551f59c4ec2a0ce5b790ac376f72ee457a2d5039bbf83a`. Live settings continuity and scroll restoration remain for user testing.

The streamed in-place update completed successfully on the connected phone (`adb install` returned `Success`).

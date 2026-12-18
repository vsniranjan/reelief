# Reelief technical notes

## Source layout

| Path | Purpose |
| --- | --- |
| `native-patches/prepare.py` | Capture installed APKs, inspect signatures, assemble splits, and audit hooks |
| `native-patches/fetch_tools.py` | Restore checksum-pinned inspection tools |
| `native-patches/upstream.lock.json` | Upstream provenance, tool digests, input policy, and output identity |
| `native-patches/audit/HookAudit.java` | Resource-anchored DEX discovery with unique-match requirements |
| `native-patches/prototype/ReeliefBranding.kt` | Existing-ID resource branding and native resource-template wrapper hooks |
| `native-patches/branding/` | Standard-library vector generator and bundled Android branding assets |
| `native-patches/prototype/ReelPrototype.kt` | Exact-version Morphe clone, navigation, Home, and ad patches |
| `native-patches/prototype/PrototypeUi.java` | Allowed source names, tab filtering, and blocked screens |
| `native-patches/prototype/BlockedFragment457.smali` | Native blocked fragment and configuration/bundle source guards |
| `native-patches/prototype/ReeliefBridge457.smali` | Native Following-feed enum bridge |
| `native-patches/prototype/HomeAdFilter457.smali` | Home response item classification |
| `native-patches/prototype/StoryAdFilter457.smali` | Native paid Story classification |
| `native-patches/prototype/SeenPostHistory.java` | Account-scoped, bounded history of viewed post digests |
| `native-patches/prototype/SeenPosts.java` | Private persistence and qualified-view policy adapter |
| `native-patches/prototype/SeenPosts457.smali` | Native Following delivery and viewed-impression bridges |
| `native-patches/prototype/ReeliefPreferences.java` | Internal preference initialization; preserves earlier installed values |
| `native-patches/prototype/ReeliefMenu.java` | Profile menu shortcut and native settings Activity |
| `native-patches/prototype/ReelPause.java` | Five-minute pause deadline and pager relocking |
| `native-patches/prototype/Verify457.java` | Independent inspection of generated DEX hooks |
| `native-patches/tests/` | Preparation and synthetic bytecode discovery tests |

The `prototype` directory and internal Java namespace remain accurate development identifiers. The public app name is Reelief. Its Android package stays `com.instagram.android.reelsblocker` so same-key updates can retain local app data.

## Navigation and playback

The patch filters `CLIPS` out of Instagram's shared tab list before the navbar and pager consume it, then hides the corresponding view as a second guard. Six launch methods and two fragment factories enforce the source policy. Unknown or missing sources fail closed.

Allowed sources are `DIRECT`, `BLEND`, and the explicitly listed `FEED_TIMELINE*` variants in `PrototypeUi.allowsSingle`. `BLEND` was observed for a DM attachment on the test phone. This is an explicit list, not a wildcard.

For an allowed single reel, the patch disables native viewer pager input at binding and subsequent scroll-state updates. It also intercepts the identified next, previous, and auto-advance commands. These hooks are build-specific; static verification cannot prove every possible runtime entry path.

Restricted factories return a dedicated Instagram-compatible fragment without initializing the original reel player. Restricted launchers show a blocked dialog. Both use the text “Reels are blocked” and a Back action.

## Home

Home uses Instagram's native one-page switcher with Following selected before page creation. Native refresh and pagination remain Instagram's responsibility.

Home ad filtering runs immediately after an item is parsed and before Instagram's existing null-item guard. Sponsored metadata and three dedicated ad-unit fields cause the filter to return null. This scope does not imply filtering Stories, Explore, DMs, or every advertising format.

## Stories

The Stories patch uses Instagram's native `ADS_REEL` type check. The Stories pool inserter (`0GRN.ENj`) returns its existing rejection status for that type before updating indexes or delivery state. A guard at the backing list (`071v.A01`) covers direct insertions, and the viewer's projection (`0GTN.A00`) skips paid pool entries before deriving its list and ID mappings. The independent internal `hide_story_ads` preference defaults on. Paid partnership disclosures on ordinary Stories are outside this type check.

## Hiding viewed posts

The `Hide seen Following posts 457` patch filters only the incoming page argument of `LX/00u4;->A08`, Instagram's Home loader. The existing adapter list is not mutated. This covers both network and native cache delivery and preserves non-post feed units and response pagination metadata. Filtering is restricted to the exact `feed_timeline_following` module. If removal empties a page, the bridge inserts a stable `reelief_caught_up` item using Instagram's modern `XDTEndOfFeedDemarcator` model (`04GQ`/`0041`). A real adapter item is necessary: delivering an empty list leaves the initial native `local_shimmer` row visible. The native renderer supplies theme-aware checkmark, heading, and explanatory copy; Stories and refresh remain native. Genuinely empty unfiltered responses are left unchanged.

`LX/08Lb;->A02` records the native carousel-container view path through `LX/014f;`. `LX/06pO;->A0C` and `A0D` forward their media, session, module, and event before analytics sampling. Only `viewed_impression` qualifies; ordinary impressions, sub-impressions, and other surfaces do not. An item must also have been delivered through the Following filter for that same account. Carousel child views use the native parent ID, with the media's strong ID as fallback. Native bridge exceptions return the original page or skip recording.

The history stores SHA-256 digests of account plus canonical post ID and the first viewed timestamp, with no post contents or raw IDs in persisted state. It retains at most 5,000 entries across accounts for 30 days. Duplicate callbacks are idempotent; older entries expire or are evicted. Missing identity, invalid timestamps, oversized/corrupt state, and unavailable storage fail open. Views are coalesced into asynchronous private SharedPreferences writes with a one-second delay, so an abrupt process kill can lose the most recent unflushed views. History begins after installing this feature and is local to that installation.

An explicit `SeenPosts.markAllSeen` maintenance action persists an inclusive publication-time cutoff for the last active Following account. Delivery reads native `Media.A6e()` (`taken_at`, epoch seconds), so old posts do not have to be downloaded or individually visited to be hidden. This cutoff remains separate from the expiring individual-view history. It never applies automatically to a new install or another account. Missing/invalid publication times fail open. The active account pointer is stored as a digest, and the action is available only inside the app process (for example, same-signature local instrumentation); no exported provider or remote command endpoint is added.

The feed is filtered on delivery, not while an existing page remains on screen. Returning to an already open screen need not trigger a delivery; pull to refresh applies the history. Native pagination and end-of-feed presentation remain Instagram's responsibility. Profile and DM lists are never filtered.

## Reels ad filtering

The independent `hide_reels_ads` preference defaults to enabled and is exposed as **Hide Reels ads**. `ReelsAdFilter457` checks the native Clips item's sponsored flag (`EiT` / `A19`) and sponsorship metadata (`A0K` / `Media.A38`). Batch add/update methods filter before native ID, position, and notification bookkeeping. Single, capability, and swap insertions reject sponsored items before side effects. Filtering preserves organic order and caller-owned lists, and does not consult the reel-blocking deadline. Changes apply to subsequent deliveries; already loaded reels may require reopening the viewer.

## Stored state and UI

A non-exported content provider initializes private preferences at startup. The restored settings Activity is also non-exported. Pressing and holding the native menu button on the user's own profile opens it. The older profile toolbar's debug long press opens the same page. A normal tap still opens Instagram's menu.

The page writes existing Home, tab, and ad preferences and adds a seen-post switch. The ad and history filters read the saved values at delivery time. Turning history off preserves its data and stops new view recording until it is switched back on. Changing **Hide Reels tab** or **Following Home** activates the saved layout preferences and immediately rebuilds the main task with settings on top, preserving the settings scroll position. There is no separate apply step. Other settings continue to apply without restarting the main task.

**Force floating bar** defaults to enabled and overrides the native floating-navigation experiment result in the shared startup and inset gate. Native device/layout eligibility checks and screen-specific temporary styles remain intact. Disabling this setting restores Instagram's own experiment result rather than forcing the flat style. Changing it uses the same immediate layout rebuild as the other navigation settings.

Reel blocking uses a five-minute deadline measured with Android's elapsed clock. A cold start resumes blocking, and an active pause cannot be extended. Reel entry guards, explicit paging, and direct or swipe-based tab selection consult the deadline. The viewer pager is relocked at expiry or on early resume. The pause temporarily overrides the saved **Hide Reels tab** preference. When the change affects tab visibility, the settings button starts a fresh main task with settings on top. A fresh task rebuilds both the tab list and swipe pager without restoring their previous position. The native tab controller registers its host activity so expiry can start a fresh task when that activity is focused. If a Clips pager is attached and visible inside that host, the tab-removal rebuild is deferred without extending the pause or unlocking paging. While the focused host has a pending rebuild, the controller rechecks visibility every 500 ms and rebuilds navigation once the viewer is no longer visible. Cached offscreen and detached pagers do not delay removal. If the activity is covered or the device sleeps, the next window-focus callback checks for expiry and reconciles navigation. The existing fresh-task rebuild still returns to Home when applied.

## Build and validation boundaries

The clone patch changes package identity, declared permissions, provider authorities, and exact matching string references. The launcher alias displays Reelief while the application label retains its resource reference; a literal application label caused a first-run Android 17 crash.

The build script checks the exact development assembly digest and Morphe jar digest, requires exactly the eight expected patches to succeed, checks package/label metadata, and independently verifies generated DEX before signing. The seen-post patch separately verifies native field/signature anchors and its output delivery/view hooks. The production input allowlist is still empty: the development assembly pin does not grant general input approval.

APKs, tool caches, capture receipts, decompiled third-party material, and signing keys stay outside Git. See the [build guide](../native-patches/README.md) and [validation record](../native-patches/VALIDATION.md).

## Branding and Nothing OS

The resource patch reuses existing resource entries for launcher layers, native wordmarks, splash assets, and labels. It preserves the application label's resource reference and changes its value, preventing the first-run `labelRes == 0` failure. Launcher aliases use the same adaptive R icon. A dedicated transparent monochrome layer provides Android/Nothing OS themed-icon support; the foreground fits the adaptive safe circle.

Status-bar notifications use a separate 24 dp white R on transparency. The patch replaces every configuration of `notification_icon` and `direct_notification_icon`, retaining the resource IDs used by the native notification themes. These icons have their own padding rather than the launcher's adaptive safe-circle inset.

The exact-version resource wrappers `LX/0XUW;` and `LX/0XUt;` brand unformatted resource templates in their `getString(int)` and `getText(int)` returns. Formatted lookups obtain that branded template first and then apply arguments using the resource configuration's locale. This preserves account/content arguments. The text adapter preserves Android spans and protected URL/identifier/policy tokens. No network responses, user-generated strings, service URLs, or internal package/class names are rewritten.

The source SVG is outlined lettering, so Android vectors can retain the supplied shapes without a font dependency. The black/white variants inherit native light/dark selection. Remaining server-rendered UI outside these resource wrappers may still use Instagram's service name.

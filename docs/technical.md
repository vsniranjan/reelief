# Reelief technical notes

## Source layout

| Path | Purpose |
| --- | --- |
| `native-patches/prepare.py` | Capture installed APKs, inspect signatures, assemble splits, and audit hooks |
| `native-patches/fetch_tools.py` | Restore checksum-pinned inspection tools |
| `native-patches/upstream.lock.json` | Upstream provenance, tool digests, input policy, and output identity |
| `native-patches/audit/HookAudit.java` | Resource-anchored DEX discovery with unique-match requirements |
| `native-patches/prototype/ReelPrototype.kt` | Exact-version Morphe clone, navigation, Home, and ad patches |
| `native-patches/prototype/PrototypeUi.java` | Allowed source names, tab filtering, and blocked screens |
| `native-patches/prototype/BlockedFragment457.smali` | Native blocked fragment and configuration/bundle source guards |
| `native-patches/prototype/ReeliefBridge457.smali` | Native Following-feed enum bridge |
| `native-patches/prototype/HomeAdFilter457.smali` | Home response item classification |
| `native-patches/prototype/ReeliefPreferences.java` | Internal preference initialization; preserves earlier installed values |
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

## Stored state and UI

A non-exported content provider initializes private preferences at startup. Existing `hide_reels_tab`, `following_only`, and `hide_home_ads` values remain readable for installed prototypes, defaulting to true. Reel limiting always returns true, regardless of older `limit_reels` values. The unused settings sheet and its bridge have been removed; there are no preference writers in the current UI.

## Build and validation boundaries

The clone patch changes package identity, declared permissions, provider authorities, and exact matching string references. The launcher alias displays Reelief while the application label retains its resource reference; a literal application label caused a first-run Android 17 crash.

The build script checks the exact development assembly digest and Morphe jar digest, requires exactly the four expected patches to succeed, checks package/label metadata, and independently verifies generated DEX before signing. The production input allowlist is still empty: the development assembly pin does not grant general input approval.

APKs, tool caches, capture receipts, decompiled third-party material, and signing keys stay outside Git. See the [build guide](../native-patches/README.md) and [validation record](../native-patches/VALIDATION.md).

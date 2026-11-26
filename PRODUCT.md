# Reelief

Reelief is a personal Android client patch for Instagram. It runs beside the stock app, shows the native Following feed, hides previously viewed posts, and limits allowed shared reels to a single viewer item without paging into a feed.

The current target is Instagram 457.0.0.55.73 on arm64 Android. Instagram still supplies accounts, content, messaging, Stories, and networking. Reelief supplies local navigation/content policies and app branding. It is a development prototype, with remaining runtime acceptance checks recorded in `native-patches/VALIDATION.md`.

The app should make checking followed accounts and DMs feel finite. Home, Stories, DMs, search, profile, and system Back remain native. An all-hidden feed shows a caught-up state, with native pull-to-refresh available.

The user supplied an outlined Reelief wordmark and chose black-and-white branding. Nothing OS launcher compatibility is an explicit requirement. Package identity and the existing signing key remain stable for updates that preserve local data and sign-in.

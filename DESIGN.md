# Reelief Android branding

Mode: Operate. Keep the native app's navigation, controls, spacing, system insets, text scaling, and theme behavior. The branding change covers the app identity, launcher icon, splash, wordmarks, and resource-template labels.

## Wordmark

The visual authority is the user-supplied outline in `assets/branding/reelief-wordmark.svg`. Preserve its path geometry and proportions. No font file or substitute typeface is needed. Use black ink on light surfaces and the white-ink variant on dark surfaces. Native header placement uses a 94.5 × 30 dp intrinsic size (75% of the original 126 × 40 dp); never squeeze or crop the lettering to fit a square.

The bottom startup wordmark renders at 50% of its previous size. Legacy splash bounds are 63 × 20 dp; Android 12+ uses centered 50% artwork inside its system-controlled branding bounds.

## Symbol and launcher

The authored R symbol echoes the wordmark's open bowl and rising curved terminal. The standard launcher icon uses white ink on a black background. The adaptive icon has independent background, foreground, and monochrome layers; Nothing OS supplies themed colors and its own mask.

The foreground and monochrome path are centered in a 108 × 108 viewport and scaled to 76% around the center. Keep all ink inside the central adaptive-icon safe circle. The monochrome layer contains only the symbol on transparent pixels, never a filled square or pre-applied corner mask. Android/Nothing OS owns the final outer shape.

## Application boundaries

Rebrand local resource templates before format arguments are inserted. Preserve user messages, posts, account names, links, service/package identifiers, and actual policy titles. The app display name is Reelief; its installed package remains `com.instagram.android.reelsblocker`.

Use existing resource IDs and native light/dark configurations. Application labels remain resource-backed for first-run startup. Keep the launcher artwork vector-based so mask changes and high-density displays remain sharp.

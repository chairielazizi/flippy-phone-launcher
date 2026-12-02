package io.github.chairielazizi.flippylauncher.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------------
// Accent palette — One UI leans on a single, confident accent against a
// near-monochrome canvas rather than a busy tri-color Material scheme.
// FlippyPrimary is the "Galaxy" indigo used for every interactive/selected
// state. Secondary/Tertiary are reserved for rare, deliberate highlights
// (e.g. the dock-visibility toggle, the fast-scroll letter badge).
// ---------------------------------------------------------------------------

/** Holds the main flagship Sapphire Blue accent color used for active buttons, switches, and selected items in dark mode. */
val FlippyPrimary = Color(0xFF3B82F6)
/** Holds the softer dark-blue container fill paired with [FlippyPrimary] for highlighted pills and selected cards. */
val FlippyPrimaryContainer = Color(0xFF172554)
/** Holds the light-blue text/icon color drawn on top of [FlippyPrimaryContainer] so labels stay easy to read. */
val FlippyOnPrimaryContainer = Color(0xFFDBEAFE)
/** Holds crisp white ink drawn on top of [FlippyPrimary] buttons for clean modern contrast. */
val FlippyOnPrimary = Color(0xFFFFFFFF)

/** Holds the refined emerald-mint accent color (replacing harsh pastel neon mint). */
val FlippySecondary = Color(0xFF10B981)
/** Holds the deep emerald container fill used behind elements styled with [FlippySecondary]. */
val FlippySecondaryContainer = Color(0xFF064E3B)
/** Holds crisp white ink drawn on top of [FlippySecondary] buttons. */
val FlippyOnSecondary = Color(0xFFFFFFFF)
/** Holds the warm amber tertiary accent used sparingly for attention badges such as the fast-scroll letter bubble. */
val FlippyTertiary = Color(0xFFF59E0B)
/** Holds the dark bronze container background paired with [FlippyTertiary]. */
val FlippyTertiaryContainer = Color(0xFF451A03)
/** Holds crisp dark ink drawn on top of [FlippyTertiary]. */
val FlippyOnTertiary = Color(0xFF1F1300)

// ---------------------------------------------------------------------------
// Semantic status colors — battery/call/destructive-action indicators used
// across the overlay. Named here (rather than inlined as magic hex literals
// at each call site) per the One UI restyle's "no Color(0xFF...) outside
// Color.kt" rule.
// ---------------------------------------------------------------------------

/** Holds the alert-red color used for destructive actions like clearing notifications or removing items. */
val FlippyDestructiveColor = Color(0xFFD32F2F)
/** Holds the status-green color indicating active battery charging on the cover screen. */
val FlippyBatteryChargingColor = Color(0xFF4CAF50)
/** Holds the deep green pill color shown when an active phone or VoIP call is in progress. */
val FlippyCallActiveColor = Color(0xFF1B5E20)
/** Holds the top slate-blue color of the fallback media gradient when a song has no album artwork. */
val FlippyMediaPlaceholderGradientStart = Color(0xFF2C3E50)
/** Holds the bottom pure-black color of the fallback media gradient so controls fade cleanly into the screen. */
val FlippyMediaPlaceholderGradientEnd = Color(0xFF000000)

// ---------------------------------------------------------------------------
// Dark palette — true, AMOLED-friendly black rather than a tinted navy, so
// the wallpaper and blur layers read as the actual surface of the screen.
// ---------------------------------------------------------------------------

/** Holds the deep obsidian OLED canvas color. */
val FlippyDarkBackground = Color(0xFF090B10)
/** Holds the elevated dark-slate card surface lifted cleanly above [FlippyDarkBackground]. */
val FlippyDarkSurface = Color(0xFF141720)
/** Holds a slightly lighter slate surface for nested tracks, sliders, and secondary containers. */
val FlippyDarkSurfaceVariant = Color(0xFF1E2330)
/** Holds the subtle cool-slate color used for thin 1dp borders and dividers between dark cards. */
val FlippyDarkOutline = Color(0xFF2B3142)

/** Holds pure white text/icon ink for content placed directly on [FlippyDarkBackground]. */
val FlippyDarkOnBackground = Color(0xFFFFFFFF)
/** Holds slightly softened off-white ink for card text, reducing harsh glare on OLED displays. */
val FlippyDarkOnSurface = Color(0xFFF2F3F5)
/** Holds muted cool-gray ink for secondary subtitles, timestamps, and inactive icons in dark mode. */
val FlippyDarkOnSurfaceVariant = Color(0xFFA6AAB4)

// ---------------------------------------------------------------------------
// Light palette — kept for parity / future light-cover theming.
// ---------------------------------------------------------------------------

/** Holds the soft cool-gray light-mode backdrop that lets white cards pop out clearly. */
val FlippyLightBackground = Color(0xFFF4F5F9)
/** Holds the pure-white surface color for elevated cards in light mode. */
val FlippyLightSurface = Color(0xFFFFFFFF)
/** Holds the recessed light-gray surface used for slider tracks, chips, and inner containers in light mode. */
val FlippyLightSurfaceVariant = Color(0xFFE9EBF2)
/** Holds the medium-gray outline color used for borders and dividers in light mode. */
val FlippyLightOutline = Color(0xFF797D89)

/** Holds the deeper light-mode primary indigo tuned to stay crisp against white backgrounds. */
val FlippyLightPrimary = Color(0xFF4860B8)
/** Holds white ink rendered on top of [FlippyLightPrimary] buttons. */
val FlippyLightOnPrimary = Color(0xFFFFFFFF)
/** Holds the pale blue container tint paired with [FlippyLightPrimary]. */
val FlippyLightPrimaryContainer = Color(0xFFDDE4FF)
/** Holds deep navy ink rendered inside [FlippyLightPrimaryContainer]. */
val FlippyLightOnPrimaryContainer = Color(0xFF1A2A63)

/** Holds the light-mode secondary teal-green accent. */
val FlippyLightSecondary = Color(0xFF266B55)
/** Holds white ink rendered on top of [FlippyLightSecondary]. */
val FlippyLightOnSecondary = Color(0xFFFFFFFF)
/** Holds the soft mint container tint paired with [FlippyLightSecondary]. */
val FlippyLightSecondaryContainer = Color(0xFFB5F1DC)
/** Holds deep forest-green ink rendered inside [FlippyLightSecondaryContainer]. */
val FlippyLightOnSecondaryContainer = Color(0xFF0A271F)

/** Holds the light-mode tertiary warm amber-brown accent. */
val FlippyLightTertiary = Color(0xFF8A4F1A)
/** Holds white ink rendered on top of [FlippyLightTertiary]. */
val FlippyLightOnTertiary = Color(0xFFFFFFFF)
/** Holds the soft peach container tint paired with [FlippyLightTertiary]. */
val FlippyLightTertiaryContainer = Color(0xFFFFDCC0)
/** Holds dark brown ink rendered inside [FlippyLightTertiaryContainer]. */
val FlippyLightOnTertiaryContainer = Color(0xFF2D1500)

/** Holds near-black ink for primary text on [FlippyLightBackground]. */
val FlippyLightOnBackground = Color(0xFF14161B)
/** Holds near-black ink for primary text inside [FlippyLightSurface] cards. */
val FlippyLightOnSurface = Color(0xFF14161B)
/** Holds muted slate-gray ink for secondary captions and hints in light mode. */
val FlippyLightOnSurfaceVariant = Color(0xFF53586A)
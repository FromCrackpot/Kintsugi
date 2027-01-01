package fromcrackpot.kintsugi.compose.style

import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.toArgb
import fromcrackpot.kintsugi.scenegraph.style.Color

/**
 * Returns this color as the equivalent sRGB Compose `Color`, channel-exact.
 *
 * @receiver The renderer-neutral color to bridge.
 * @return The matching sRGB Compose `Color`.
 */
public fun Color.toComposeColor(): ComposeColor = ComposeColor(red = r, green = g, blue = b, alpha = a)

/**
 * Returns this Compose `Color` as the equivalent [Color].
 *
 * - Non-sRGB colors convert to sRGB and each channel rounds to 8 bits; sRGB integer colors round-trip.
 *
 * @receiver The Compose color to bridge.
 * @return The matching packed color.
 */
public fun ComposeColor.toKintsugiColor(): Color {
    val argb = toArgb()
    return Color.rgb(
        r = (argb shr 16) and 0xFF,
        g = (argb shr 8) and 0xFF,
        b = argb and 0xFF,
        a = (argb shr 24) and 0xFF,
    )
}

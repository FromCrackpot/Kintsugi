package fromcrackpot.kintsugi.compose.style

import androidx.compose.ui.graphics.Color as ComposeColor
import fromcrackpot.kintsugi.scenegraph.style.Color
import kotlin.test.Test
import kotlin.test.assertEquals

class ColorBridgeTest {

    @Test
    fun `opaque rgb round-trips byte-exact through Compose Color`() {
        val cases = listOf(
            Color.rgb(0, 0, 0),
            Color.rgb(255, 255, 255),
            Color.rgb(255, 0, 0),
            Color.rgb(0, 128, 255),
            Color.rgb(17, 34, 51),
        )
        for (c in cases) assertEquals(c, c.toComposeColor().toKintsugiColor())
    }

    @Test
    fun `alpha round-trips byte-exact through Compose Color`() {
        val cases = listOf(
            Color.rgb(255, 0, 0, a = 0x80),
            Color.rgb(17, 34, 51, a = 0x44),
            Color.rgb(0, 0, 0, a = 0x00),
        )
        for (c in cases) assertEquals(c, c.toComposeColor().toKintsugiColor())
    }

    @Test
    fun `fractional float channels convert via toArgb rounding - not truncation`() {
        // 0.5f · 255 = 127.5 must round to 128. The "simplified" (f * 255).toInt() bridge
        // would truncate to 127. Pins the toArgb() path the module gotcha warns about.
        val c = ComposeColor(red = 0.5f, green = 0.25f, blue = 0.75f, alpha = 0.5f)
        assertEquals(Color.rgb(128, 64, 191, a = 128), c.toKintsugiColor())
    }
}

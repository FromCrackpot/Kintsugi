package fromcrackpot.kintsugi.scenegraph.style

import kotlin.test.Test
import kotlin.test.assertEquals

class ColorTest {

    /*
    PACKING
     */

    @Test
    fun `rgb factory packs components into argb`() {
        val c = Color.rgb(0x11, 0x22, 0x33)
        assertEquals(0x11, c.r)
        assertEquals(0x22, c.g)
        assertEquals(0x33, c.b)
        assertEquals(0xFF, c.a)
    }

    @Test
    fun `rgb factory accepts explicit alpha`() {
        val c = Color.rgb(0x11, 0x22, 0x33, 0x44)
        assertEquals(0x44, c.a)
    }

    /*
    EQUIVALENCE CLASS
     */

    @Test
    fun `NONE equals transparent black rgba 0 0 0 0`() {
        assertEquals(Color.NONE, Color.rgb(0, 0, 0, 0))
    }
}

// SPDX-License-Identifier: Apache-2.0

package io.github.endfw.bridgefortic.bluetooth

import org.junit.Assert.assertEquals
import org.junit.Test

class BleAdvertisedNameTest {

    @Test
    fun shortensLongAdapterNamesAfterRemovingSpaces() {
        assertEquals("Bangle.js TicWatchPro3Ult", BleAdvertisedName.format("TicWatch Pro 3 Ultra GPS"))
        assertEquals("Bangle.js TicWatch", BleAdvertisedName.format("TicWatch"))
    }

    @Test
    fun replacesThePrefixWhenTheAdapterWasAlreadyRenamed() {
        val formatted = BleAdvertisedName.format("Bangle.js TicWatch Pro 3 Ultra GPS")

        assertEquals("Bangle.js TicWatchPro3Ult", formatted)
        assertEquals(formatted, BleAdvertisedName.format(formatted))
    }

    @Test
    fun fallsBackWhenTheAdapterHasNoUsableName() {
        assertEquals("Bangle.js Smartwatch", BleAdvertisedName.format(null))
        assertEquals("Bangle.js Smartwatch", BleAdvertisedName.format("Bangle.js    "))
    }

    @Test
    fun limitsMultibyteNamesToTheAvailableScanResponseBytes() {
        val formatted = BleAdvertisedName.format("á".repeat(15))

        assertEquals("Bangle.js " + "á".repeat(9), formatted)
        assertEquals(28, formatted.toByteArray(Charsets.UTF_8).size)
    }

    @Test
    fun truncatesWholeUnicodeCodePoints() {
        val formatted = BleAdvertisedName.format("⌚😀😀😀😀😀")

        assertEquals("Bangle.js ⌚😀😀😀😀", formatted)
        assertEquals(29, formatted.toByteArray(Charsets.UTF_8).size)
    }
}

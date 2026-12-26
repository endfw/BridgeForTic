// SPDX-License-Identifier: Apache-2.0

package io.github.endfw.bridgefortic.bluetooth

internal object BleAdvertisedName {
    private const val PREFIX = "Bangle.js "
    private const val FALLBACK = "Smartwatch"
    private const val MAX_SUFFIX_CODE_POINTS = 15
    // The scan response contains only the name AD field: 31 bytes minus its length and type.
    private const val MAX_NAME_BYTES = 29

    fun format(adapterName: String?): String {
        val name = adapterName.orEmpty().removePrefix(PREFIX).replace(" ", "").ifEmpty { FALLBACK }
        val codePoints = minOf(name.codePointCount(0, name.length), MAX_SUFFIX_CODE_POINTS)
        var end = name.offsetByCodePoints(0, codePoints)
        var candidate = PREFIX + name.substring(0, end)
        while (candidate.toByteArray(Charsets.UTF_8).size > MAX_NAME_BYTES) {
            end = name.offsetByCodePoints(end, -1)
            candidate = PREFIX + name.substring(0, end)
        }
        return candidate
    }
}

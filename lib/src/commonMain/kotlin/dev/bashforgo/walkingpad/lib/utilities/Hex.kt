package dev.bashforgo.walkingpad.lib.utilities

/** [data] as upper-case hex, two digits per byte, with [separator] between the bytes. */
internal fun hex(data: ByteArray, separator: String = " "): String = data.toHexString(
    HexFormat {
        upperCase = true
        bytes.byteSeparator = separator
    },
)

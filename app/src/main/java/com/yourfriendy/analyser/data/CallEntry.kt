package com.yourfriendy.analyser.data

enum class Kind { INCOMING, OUTGOING, MISSED, REJECTED, OTHER }

/** One row of the device call log. [date] is epoch millis, [duration] seconds. */
data class CallEntry(
    val number: String,
    val name: String?,
    val type: Int,
    val date: Long,
    val duration: Long,
) {
    val kind: Kind
        get() = when (type) {
            1, 7 -> Kind.INCOMING
            2 -> Kind.OUTGOING
            3 -> Kind.MISSED
            5, 6 -> Kind.REJECTED
            else -> Kind.OTHER
        }

    /** Same person across formats: last 10 digits of the number. */
    val key: String
        get() = number.filter { it.isDigit() }.takeLast(10).ifEmpty { "unknown" }

    val label: String
        get() = name?.takeIf { it.isNotBlank() } ?: number.takeIf { it.isNotBlank() } ?: "Unknown"
}

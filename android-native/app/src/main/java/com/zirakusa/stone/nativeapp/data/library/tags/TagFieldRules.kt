package com.zirakusa.stone.nativeapp.data.library.tags

/**
 * Simple checks for the tag editors' fields, shown under the field that caused them. Only what the person changes is
 * checked: a value that already came in the file never blocks saving the rest.
 */
object TagFieldRules {
    enum class Problem { NAME_REQUIRED, DATE_FORMAT }

    private val date = Regex("""(\d{4})(?:-(\d{2})(?:-(\d{2}))?)?""")

    /** The name may not be erased: blank is a problem only when the file had one. */
    fun name(value: String, original: String): Problem? =
        if (value.isBlank() && original.isNotBlank()) Problem.NAME_REQUIRED else null

    /** Empty, YYYY, YYYY-MM or YYYY-MM-DD with a real month (1-12) and day (1-31); unchanged values always pass. */
    fun date(value: String, original: String): Problem? {
        val text = value.trim()
        if (text.isEmpty() || text == original.trim()) return null
        val match = date.matchEntire(text) ?: return Problem.DATE_FORMAT
        val month = match.groupValues[2].toIntOrNull()
        val day = match.groupValues[3].toIntOrNull()
        if (month != null && month !in 1..12) return Problem.DATE_FORMAT
        if (day != null && day !in 1..31) return Problem.DATE_FORMAT
        return null
    }
}

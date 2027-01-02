package net.lifeupapp.lifeup.api.content.records

import android.net.Uri

internal fun pagedLedgerUri(
    base: String,
    offset: Int,
    limit: Int,
    timeRangeStart: Long?,
    timeRangeEnd: Long?,
): Uri {
    return Uri.parse(base).buildUpon()
        .appendQueryParameter("offset", offset.toString())
        .appendQueryParameter("limit", limit.toString())
        .apply {
            if (timeRangeStart != null && timeRangeEnd != null && timeRangeStart < timeRangeEnd) {
                appendQueryParameter("time_range_start", timeRangeStart.toString())
                appendQueryParameter("time_range_end", timeRangeEnd.toString())
            }
        }
        .build()
}

/** Preserve older range defaults unless the caller explicitly asks for a closed interval. */
internal fun focusParameters(start: Long?, end: Long?, includeStart: Boolean): Map<String, String> {
    if (start == null || end == null || start >= end) {
        require(!includeStart) { "include_start requires time_range_start < time_range_end" }
        return emptyMap()
    }
    return buildMap {
        put("time_range_start", start.toString())
        put("time_range_end", end.toString())
        if (includeStart) put("include_start", "true")
    }
}

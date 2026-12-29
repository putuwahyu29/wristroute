package com.awd.wristroute.watch

/**
 * Hard size guards for the Huawei Wear Engine P2P channel: a message is at
 * most 1 KB and a file at most 4 MB
 * (https://developer.huawei.com/consumer/en/doc/connectivity-Guides/send-message-0000001052540469).
 *
 * The legacy `nav_state` JSON is normally ~210 bytes, but an unbounded street
 * name could push it past 1 KB, so every message is fitted here before it is
 * handed to a transport. Fitting only ever shortens free-text fields
 * (street first, then eta, then distance text); structural fields stay
 * intact and the result is always valid JSON of the same shape.
 */
object PayloadGuard {

    const val MAX_MESSAGE_BYTES = 1024
    const val MAX_FILE_BYTES = 4 * 1024 * 1024

    fun fitsMessage(json: String): Boolean =
        json.toByteArray(Charsets.UTF_8).size <= MAX_MESSAGE_BYTES

    fun fitsFile(sizeBytes: Int): Boolean = sizeBytes in 1..MAX_FILE_BYTES

    /** Returns a copy of [payload] whose JSON is guaranteed <= 1 KB. */
    fun fitNavState(payload: WatchNavPayload): WatchNavPayload {
        if (fitsMessage(payload.toJson())) return payload
        var fitted = payload.copy(
            streetName = truncateToFit(payload.streetName) { candidate ->
                payload.copy(streetName = candidate).toJson()
            }
        )
        if (fitsMessage(fitted.toJson())) return fitted
        fitted = fitted.copy(
            etaText = truncateToFit(fitted.etaText) { candidate ->
                fitted.copy(etaText = candidate).toJson()
            }
        )
        if (fitsMessage(fitted.toJson())) return fitted
        return fitted.copy(
            distanceText = truncateToFit(fitted.distanceText) { candidate ->
                fitted.copy(distanceText = candidate).toJson()
            }
        )
    }

    /**
     * Fits an arbitrary JSON message (e.g. a telemetry envelope) by
     * shortening its `"street"` string value. If there is no street field or
     * it still does not fit, the message is returned unchanged and callers
     * must check [fitsMessage] before sending.
     */
    fun fitJsonMessage(json: String): String {
        if (fitsMessage(json)) return json
        val street = locateStringField(json, "street") ?: return json
        val (valueStart, valueEnd) = street
        val rawValue = json.substring(valueStart, valueEnd)
        // Shorten the raw (still escaped) value; never split an escape pair
        // or a surrogate pair, so the JSON stays valid.
        var keep = rawValue.length
        while (keep > 0) {
            var end = keep
            if (end > 0 && rawValue[end - 1] == '\\') end--
            if (end > 0 && rawValue[end - 1].isHighSurrogate()) end--
            val candidate = json.substring(0, valueStart) +
                rawValue.substring(0, end) + json.substring(valueEnd)
            if (fitsMessage(candidate)) return candidate
            keep = end - 1
        }
        return json.substring(0, valueStart) + json.substring(valueEnd)
    }

    /** Longest prefix of [value] for which [render] stays within the limit. */
    private fun truncateToFit(value: String, render: (String) -> String): String {
        if (fitsMessage(render(value))) return value
        var lo = 0
        var hi = value.length
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            if (fitsMessage(render(value.take(mid)))) lo = mid else hi = mid - 1
        }
        // Never end on a lone high surrogate.
        var end = lo
        if (end > 0 && value[end - 1].isHighSurrogate()) end--
        return value.take(end)
    }

    /**
     * Finds the raw content range (between the quotes) of the first
     * `"field":"..."` string value, honouring backslash escapes.
     */
    private fun locateStringField(json: String, field: String): Pair<Int, Int>? {
        val key = "\"$field\""
        var searchFrom = 0
        while (true) {
            val keyAt = json.indexOf(key, searchFrom)
            if (keyAt < 0) return null
            var i = keyAt + key.length
            while (i < json.length && json[i].isWhitespace()) i++
            if (i < json.length && json[i] == ':') {
                i++
                while (i < json.length && json[i].isWhitespace()) i++
                if (i < json.length && json[i] == '"') {
                    val valueStart = i + 1
                    var j = valueStart
                    while (j < json.length) {
                        when (json[j]) {
                            '\\' -> j += 2
                            '"' -> return valueStart to j
                            else -> j++
                        }
                    }
                    return null
                }
            }
            searchFrom = keyAt + key.length
        }
    }
}

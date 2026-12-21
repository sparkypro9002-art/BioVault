package com.personal.biovault.util

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

sealed class ParsedMapLocation {
    data class Coordinates(
        val latitude: Double,
        val longitude: Double,
        val formattedCoordinates: String,
        val geoUri: String
    ) : ParsedMapLocation()

    data class WebUrl(val url: String) : ParsedMapLocation()

    data object Invalid : ParsedMapLocation()
}

/**
 * Pure-Kotlin input parsers, format validators, and sanitizers for search queries, maps, and socials.
 */
object InputParsers {
    private val urlRegex = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)
    private val decimalCoordRegex = Regex("""(?<![\d.])(-?\d{1,3}\.\d+)\s*,\s*(-?\d{1,3}\.\d+)(?![\d.])""")
    private val integerCoordRegex = Regex("""^(-?\d{1,3})\s*,\s*(-?\d{1,3})$""")

    private val phoneStripRegex = Regex("""[\s\-()]""")
    private val localMobileRegex = Regex("""^[6-9][0-9]{9}$""")
    private val intlPhoneRegex = Regex("""^\+[0-9]{7,15}$""")

    private val instagramHandleRegex = Regex("""^[a-zA-Z0-9._]{1,30}$""")
    private val instagramUrlRegex = Regex(
        """^(?:https?://)?(?:www\.)?instagram\.com/([^/?#]+)(?:/.*|\?.*|#.*)?$""",
        RegexOption.IGNORE_CASE
    )

    private val facebookHandleRegex = Regex("""^[a-zA-Z0-9.]{5,50}$""")
    private val facebookUrlRegex = Regex(
        """^(?:https?://)?(?:www\.|m\.|mbasic\.)?(?:facebook\.com|fb\.com)/(\S+)$""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Escapes SQL LIKE wildcards (`\`, `%`, `_`) and wraps non-blank queries in `%...%`.
     */
    fun sanitizeSearchQuery(rawQuery: String): String {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return ""
        val escaped = trimmed
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_")
        return "%$escaped%"
    }

    /**
     * Offline phone number validator. Empty/blank values are valid (optional field).
     */
    fun isValidPhoneNumber(input: String): Boolean {
        val cleaned = input.trim().replace(phoneStripRegex, "")
        if (cleaned.isEmpty()) return true
        return localMobileRegex.matches(cleaned) || intlPhoneRegex.matches(cleaned)
    }

    /**
     * Offline Instagram validator. Empty/blank values are valid (optional field).
     */
    fun isValidInstagram(input: String): Boolean {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return true

        val urlMatch = instagramUrlRegex.matchEntire(trimmed)
        if (urlMatch != null) {
            return isValidInstagramHandleSegment(urlMatch.groupValues[1])
        }

        if (trimmed.contains("instagram.com", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return false
        }

        val handle = if (trimmed.startsWith("@")) trimmed.substring(1) else trimmed
        return isValidInstagramHandleSegment(handle)
    }

    private fun isValidInstagramHandleSegment(handle: String): Boolean {
        if (!instagramHandleRegex.matches(handle)) return false
        if (handle.startsWith(".") || handle.endsWith(".") || handle.contains("..")) return false
        return true
    }

    /**
     * Offline Facebook validator. Empty/blank values are valid (optional field).
     */
    fun isValidFacebook(input: String): Boolean {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return true
        if (trimmed.any { it.isWhitespace() }) return false

        val urlMatch = facebookUrlRegex.matchEntire(trimmed)
        if (urlMatch != null) {
            return urlMatch.groupValues[1].isNotBlank()
        }

        if (trimmed.contains("facebook.com", ignoreCase = true) ||
            trimmed.contains("fb.com", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return false
        }

        return facebookHandleRegex.matches(trimmed)
    }

    /**
     * Extracts a Google Maps/web URL or `lat,lng` coordinate pair from raw or multi-line pasted text.
     */
    fun parseMapsLocation(rawInput: String, label: String = ""): ParsedMapLocation {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ParsedMapLocation.Invalid

        val urlMatch = urlRegex.find(trimmed)
        if (urlMatch != null) {
            val cleanedUrl = trimTrailingUrlPunctuation(urlMatch.value)
            if (cleanedUrl.isNotEmpty()) {
                return ParsedMapLocation.WebUrl(cleanedUrl)
            }
        }

        val coordTarget = if (trimmed.startsWith("geo:", ignoreCase = true)) {
            trimmed.substringAfter(':').substringBefore('?')
        } else {
            trimmed
        }

        val coordMatch = decimalCoordRegex.find(coordTarget)
            ?: integerCoordRegex.matchEntire(coordTarget.trim())

        if (coordMatch != null) {
            val latStr = coordMatch.groupValues[1]
            val lngStr = coordMatch.groupValues[2]
            val lat = latStr.toDoubleOrNull()
            val lng = lngStr.toDoubleOrNull()
            if (lat != null && lng != null && lat in -90.0..90.0 && lng in -180.0..180.0) {
                val cleanLabel = label.trim()
                val geoUri = if (cleanLabel.isNotEmpty()) {
                    val encoded = URLEncoder.encode(cleanLabel, StandardCharsets.UTF_8.name())
                        .replace("+", "%20")
                    "geo:$latStr,$lngStr?q=$latStr,$lngStr($encoded)"
                } else {
                    "geo:$latStr,$lngStr?q=$latStr,$lngStr"
                }
                return ParsedMapLocation.Coordinates(
                    latitude = lat,
                    longitude = lng,
                    formattedCoordinates = "$latStr,$lngStr",
                    geoUri = geoUri
                )
            }
        }

        return ParsedMapLocation.Invalid
    }

    /**
     * Extracts a clean URL or `lat,lng` string from multi-line Maps share text when saving forms.
     */
    fun extractMapsInput(rawInput: String): String {
        val trimmed = rawInput.trim()
        return when (val parsed = parseMapsLocation(trimmed)) {
            is ParsedMapLocation.WebUrl -> parsed.url
            is ParsedMapLocation.Coordinates -> parsed.formattedCoordinates
            ParsedMapLocation.Invalid -> trimmed
        }
    }

    /**
     * Normalizes an Instagram handle (`@user`, `user`, or full URL) into an HTTPS URL.
     */
    fun normalizeInstagramUrl(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return trimmed
        }
        if (trimmed.contains("instagram.com/", ignoreCase = true)) {
            return "https://${trimmed.trimStart('/')}"
        }
        val handle = trimmed.trimStart('@', ' ').trim().trimEnd('/')
        if (handle.isEmpty() || handle.any { it.isWhitespace() }) return null
        return "https://www.instagram.com/$handle/"
    }

    /**
     * Normalizes a Facebook username or URL into an HTTPS URL.
     */
    fun normalizeFacebookUrl(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return trimmed
        }
        if (trimmed.contains("facebook.com/", ignoreCase = true) ||
            trimmed.contains("fb.com/", ignoreCase = true)
        ) {
            return "https://${trimmed.trimStart('/')}"
        }
        val handle = trimmed.trimStart('@', ' ').trim().trimEnd('/')
        if (handle.isEmpty() || handle.any { it.isWhitespace() }) return null
        return "https://www.facebook.com/$handle"
    }

    /**
     * Normalizes a WhatsApp number (falling back to phone number), auto-prefixing `91` for 10-digit numbers.
     */
    fun normalizeWhatsAppUrl(whatsappNumber: String, fallbackPhoneNumber: String = ""): String? {
        val source = whatsappNumber.trim().ifEmpty { fallbackPhoneNumber.trim() }
        if (source.isEmpty()) return null
        val digits = source.replace(Regex("[^0-9]"), "").trimStart('0')
        if (digits.isEmpty()) return null
        val finalDigits = if (digits.length == 10) "91$digits" else digits
        return "https://wa.me/$finalDigits"
    }

    private fun trimTrailingUrlPunctuation(url: String): String {
        var result = url
        while (result.isNotEmpty()) {
            val last = result.last()
            val shouldTrim = when (last) {
                ',', ';', '.' -> true
                ')' -> result.count { it == ')' } > result.count { it == '(' }
                else -> false
            }
            if (shouldTrim) {
                result = result.dropLast(1)
            } else {
                break
            }
        }
        return result
    }
}

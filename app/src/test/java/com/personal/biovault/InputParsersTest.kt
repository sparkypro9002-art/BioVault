package com.personal.biovault

import com.personal.biovault.util.InputParsers
import com.personal.biovault.util.ParsedMapLocation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InputParsersTest {

    @Test
    fun parseMapsLocation_coordinates_returnsGeoUriWithEncodedLabel() {
        val result = InputParsers.parseMapsLocation("12.9716, 77.5946", "John Doe")
        assertTrue(result is ParsedMapLocation.Coordinates)
        val coords = result as ParsedMapLocation.Coordinates
        assertEquals(12.9716, coords.latitude, 0.0001)
        assertEquals(77.5946, coords.longitude, 0.0001)
        assertEquals("12.9716,77.5946", coords.formattedCoordinates)
        assertEquals("geo:12.9716,77.5946?q=12.9716,77.5946(John%20Doe)", coords.geoUri)
    }

    @Test
    fun parseMapsLocation_negativeAndGeoUri_returnsCoordinates() {
        val result = InputParsers.parseMapsLocation("geo:-33.8688,151.2093?z=15", "")
        assertTrue(result is ParsedMapLocation.Coordinates)
        val coords = result as ParsedMapLocation.Coordinates
        assertEquals("geo:-33.8688,151.2093?q=-33.8688,151.2093", coords.geoUri)
    }

    @Test
    fun parseMapsLocation_multilineGoogleMapsShareText_extractsFirstUrl() {
        val shareText = """
            Home Pin
            Near City Park
            https://maps.app.goo.gl/xyz987ABC
        """.trimIndent()

        val result = InputParsers.parseMapsLocation(shareText, "Home")
        assertTrue(result is ParsedMapLocation.WebUrl)
        assertEquals("https://maps.app.goo.gl/xyz987ABC", (result as ParsedMapLocation.WebUrl).url)
        assertEquals("https://maps.app.goo.gl/xyz987ABC", InputParsers.extractMapsInput(shareText))
    }

    @Test
    fun parseMapsLocation_invalidAndOutOfRangeCoordinates_returnInvalid() {
        assertEquals(ParsedMapLocation.Invalid, InputParsers.parseMapsLocation(""))
        assertEquals(ParsedMapLocation.Invalid, InputParsers.parseMapsLocation("Near central market"))
        assertEquals(ParsedMapLocation.Invalid, InputParsers.parseMapsLocation("95.1234, 190.5678"))
        assertEquals(ParsedMapLocation.Invalid, InputParsers.parseMapsLocation("Flat 12, 34 Main Road"))
    }

    @Test
    fun normalizeInstagramUrl_handlesAtPrefixPlainUsernameAndFullUrl() {
        assertEquals(
            "https://www.instagram.com/alex_smith/",
            InputParsers.normalizeInstagramUrl("@alex_smith")
        )
        assertEquals(
            "https://www.instagram.com/alex_smith/",
            InputParsers.normalizeInstagramUrl("  alex_smith  ")
        )
        assertEquals(
            "https://instagram.com/alex_smith",
            InputParsers.normalizeInstagramUrl("instagram.com/alex_smith")
        )
        assertEquals(
            "https://www.instagram.com/alex_smith/?hl=en",
            InputParsers.normalizeInstagramUrl("https://www.instagram.com/alex_smith/?hl=en")
        )
        assertNull(InputParsers.normalizeInstagramUrl("   "))
        assertNull(InputParsers.normalizeInstagramUrl("@invalid user"))
    }

    @Test
    fun normalizeFacebookUrl_handlesUsernameAndFullUrl() {
        assertEquals(
            "https://www.facebook.com/jane.doe",
            InputParsers.normalizeFacebookUrl("jane.doe")
        )
        assertEquals(
            "https://www.facebook.com/jane.doe",
            InputParsers.normalizeFacebookUrl("https://www.facebook.com/jane.doe")
        )
        assertEquals(
            "https://fb.com/jane.doe",
            InputParsers.normalizeFacebookUrl("fb.com/jane.doe")
        )
        assertNull(InputParsers.normalizeFacebookUrl(""))
    }

    @Test
    fun normalizeWhatsAppUrl_autoPrefixes10DigitAndPreservesInternational() {
        assertEquals(
            "https://wa.me/919876543210",
            InputParsers.normalizeWhatsAppUrl("9876543210")
        )
        assertEquals(
            "https://wa.me/919876543210",
            InputParsers.normalizeWhatsAppUrl("(09876) 543-210")
        )
        assertEquals(
            "https://wa.me/919876543210",
            InputParsers.normalizeWhatsAppUrl("", "+09876543210")
        )
        assertEquals(
            "https://wa.me/14155550199",
            InputParsers.normalizeWhatsAppUrl("+1 (415) 555-0199")
        )
        assertEquals(
            "https://wa.me/447700900077",
            InputParsers.normalizeWhatsAppUrl("0044 7700 900077")
        )
        assertNull(InputParsers.normalizeWhatsAppUrl("   ", "---"))
    }

    @Test
    fun sanitizeSearchQuery_handlesEmptyWildcardsAndSpecialChars() {
        assertEquals("", InputParsers.sanitizeSearchQuery(""))
        assertEquals("", InputParsers.sanitizeSearchQuery("    "))
        assertEquals("%Alice%", InputParsers.sanitizeSearchQuery("  Alice  "))
        assertEquals("%100\\%%", InputParsers.sanitizeSearchQuery("100%"))
        assertEquals("%john\\_doe%", InputParsers.sanitizeSearchQuery("john_doe"))
        assertEquals("%a\\\\b\\%\\_c%", InputParsers.sanitizeSearchQuery("a\\b%_c"))
    }

    @Test
    fun isValidPhoneNumber_validatesBlankIndianMobileInternationalAndInvalidInputs() {
        assertTrue(InputParsers.isValidPhoneNumber(""))
        assertTrue(InputParsers.isValidPhoneNumber("   "))
        assertTrue(InputParsers.isValidPhoneNumber("9876543210"))
        assertTrue(InputParsers.isValidPhoneNumber("6123456789"))
        assertTrue(InputParsers.isValidPhoneNumber("(789) 456-1230"))
        assertTrue(InputParsers.isValidPhoneNumber("+91 98765-43210"))
        assertTrue(InputParsers.isValidPhoneNumber("+14155550199"))

        assertFalse(InputParsers.isValidPhoneNumber("5876543210"))
        assertFalse(InputParsers.isValidPhoneNumber("1234567890"))
        assertFalse(InputParsers.isValidPhoneNumber("98765"))
        assertFalse(InputParsers.isValidPhoneNumber("+12345"))
        assertFalse(InputParsers.isValidPhoneNumber("98765abc10"))
    }

    @Test
    fun isValidInstagram_validatesHandlesUrlsAndRejectsMalformed() {
        assertTrue(InputParsers.isValidInstagram(""))
        assertTrue(InputParsers.isValidInstagram("@user"))
        assertTrue(InputParsers.isValidInstagram("user.name_1"))
        assertTrue(InputParsers.isValidInstagram("https://www.instagram.com/user.name_1/"))
        assertTrue(InputParsers.isValidInstagram("instagram.com/user_1"))

        assertFalse(InputParsers.isValidInstagram("..user"))
        assertFalse(InputParsers.isValidInstagram(".user"))
        assertFalse(InputParsers.isValidInstagram("user."))
        assertFalse(InputParsers.isValidInstagram("user..name"))
        assertFalse(InputParsers.isValidInstagram("user name"))
        assertFalse(InputParsers.isValidInstagram("@"))
        assertFalse(InputParsers.isValidInstagram("a".repeat(31)))
        assertFalse(InputParsers.isValidInstagram("https://instagram.com/"))
    }

    @Test
    fun isValidFacebook_validatesHandlesUrlsAndRejectsShortOrSpaces() {
        assertTrue(InputParsers.isValidFacebook(""))
        assertTrue(InputParsers.isValidFacebook("john.doe99"))
        assertTrue(InputParsers.isValidFacebook("https://www.facebook.com/john.doe"))
        assertTrue(InputParsers.isValidFacebook("facebook.com/profile.php?id=100012345"))

        assertFalse(InputParsers.isValidFacebook("john"))
        assertFalse(InputParsers.isValidFacebook("john doe"))
        assertFalse(InputParsers.isValidFacebook("john_doe"))
        assertFalse(InputParsers.isValidFacebook("a".repeat(51)))
        assertFalse(InputParsers.isValidFacebook("https://facebook.com/"))
    }
}

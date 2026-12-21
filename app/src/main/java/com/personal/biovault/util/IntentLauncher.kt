package com.personal.biovault.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Safely launches external Intents (Maps, Dialer, Social) with lock suppression and Snackbar fallbacks.
 */
object IntentLauncher {

    fun openMaps(
        context: Context,
        mapsLocation: String,
        fullName: String,
        onBeforeLaunch: () -> Unit,
        onError: (String) -> Unit
    ) {
        val targetUri = when (val parsed = InputParsers.parseMapsLocation(mapsLocation, fullName)) {
            is ParsedMapLocation.Coordinates -> parsed.geoUri
            is ParsedMapLocation.WebUrl -> parsed.url
            ParsedMapLocation.Invalid -> {
                onError("No Maps app found or invalid location link.")
                return
            }
        }
        launchViewIntent(
            context = context,
            uriString = targetUri,
            onBeforeLaunch = onBeforeLaunch,
            fallbackError = "No Maps app found or invalid location link.",
            onError = onError
        )
    }

    fun dialPhone(
        context: Context,
        phoneNumber: String,
        onBeforeLaunch: () -> Unit,
        onError: (String) -> Unit
    ) {
        val trimmed = phoneNumber.trim()
        if (trimmed.isEmpty()) {
            onError("No phone number saved.")
            return
        }
        try {
            onBeforeLaunch()
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(trimmed)}"))
            context.startActivity(intent)
        } catch (_: Exception) {
            onError("No phone dialer app found.")
        }
    }

    fun openInstagram(
        context: Context,
        instagramInput: String,
        onBeforeLaunch: () -> Unit,
        onError: (String) -> Unit
    ) {
        val url = InputParsers.normalizeInstagramUrl(instagramInput)
        if (url == null) {
            onError("Invalid Instagram handle or link.")
            return
        }
        launchViewIntent(
            context = context,
            uriString = url,
            onBeforeLaunch = onBeforeLaunch,
            fallbackError = "No app found to open Instagram link.",
            onError = onError
        )
    }

    fun openFacebook(
        context: Context,
        facebookInput: String,
        onBeforeLaunch: () -> Unit,
        onError: (String) -> Unit
    ) {
        val url = InputParsers.normalizeFacebookUrl(facebookInput)
        if (url == null) {
            onError("Invalid Facebook link or username.")
            return
        }
        launchViewIntent(
            context = context,
            uriString = url,
            onBeforeLaunch = onBeforeLaunch,
            fallbackError = "No app found to open Facebook link.",
            onError = onError
        )
    }

    fun openWhatsApp(
        context: Context,
        whatsappNumber: String,
        fallbackPhoneNumber: String,
        onBeforeLaunch: () -> Unit,
        onError: (String) -> Unit
    ) {
        val url = InputParsers.normalizeWhatsAppUrl(whatsappNumber, fallbackPhoneNumber)
        if (url == null) {
            onError("No valid WhatsApp number available.")
            return
        }
        launchViewIntent(
            context = context,
            uriString = url,
            onBeforeLaunch = onBeforeLaunch,
            fallbackError = "No app found to open WhatsApp link.",
            onError = onError
        )
    }

    fun copyToClipboard(
        context: Context,
        label: String,
        text: String,
        onCopied: () -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            if (clipboard == null) {
                onError("Clipboard is unavailable.")
                return
            }
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
            onCopied()
        } catch (_: Exception) {
            onError("Could not copy to clipboard.")
        }
    }

    private fun launchViewIntent(
        context: Context,
        uriString: String,
        onBeforeLaunch: () -> Unit,
        fallbackError: String,
        onError: (String) -> Unit
    ) {
        try {
            onBeforeLaunch()
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString))
            context.startActivity(intent)
        } catch (_: Exception) {
            onError(fallbackError)
        }
    }
}

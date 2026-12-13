// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

// Compact captions retain explicit non-official origin and lack of identity/authority verification.
// The full DocumentProvenance notice remains unchanged for other document presentations.
internal const val DEFAULT_PREVIEW_TOP_CAPTION = "WZÓR NIEURZĘDOWY — niewydany przez organ"
internal const val DEFAULT_PREVIEW_BOTTOM_CAPTION = "Oświadczenie własne lub organizacyjne. Nie potwierdza tożsamości ani uprawnień."
internal const val MAX_PREVIEW_CAPTION_LENGTH = 160

internal data class LocalPreviewCaptions(
    val top: String = DEFAULT_PREVIEW_TOP_CAPTION,
    val bottom: String = DEFAULT_PREVIEW_BOTTOM_CAPTION
)

internal fun cleanPreviewCaption(value: String): String =
    value.filterNot { it.isISOControl() || Character.getType(it) == Character.FORMAT.toInt() }
        .take(MAX_PREVIEW_CAPTION_LENGTH)

/** The permanent provenance notices remain independent of user-editable captions.
 * The default wording is already represented by those notices, so avoid duplicating it.
 */
internal fun supplementalPreviewCaption(value: String, default: String): String? =
    cleanPreviewCaption(value).trim().takeIf { it.isNotEmpty() && it != default }
        ?.let { "Adnotacja użytkownika: " + it }

/** Upgrade only the old exact placeholder defaults, never a custom caption. */
internal fun upgradePreviewCaption(value: String?, top: Boolean): String {
    val default = if (top) DEFAULT_PREVIEW_TOP_CAPTION else DEFAULT_PREVIEW_BOTTOM_CAPTION
    val legacy = if (top) setOf("WZÓR*", "WZÓR • Podgląd lokalny — nie potwierdza autentyczności",
        "WZÓR • Podgląd oświadczenia — treść podana przez oświadczającego, nie przez organ")
    else setOf("Dokument nieurzędowy*", "Dokument obywatelski*", "Dokument obywatelski",
        "Dokument nieurzędowy — nie potwierdza tożsamości ani uprawnień.", DocumentProvenance.LOCAL_PREVIEW_NOTICE)
    return if (value == null || value in legacy) default else cleanPreviewCaption(value)
}

internal object LocalPreviewCaptionPreferences {
    private const val PREFS = "local_preview_caption_preferences"
    private const val TOP = "top_caption"
    private const val BOTTOM = "bottom_caption"

    fun preferences(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun read(p: SharedPreferences): LocalPreviewCaptions = LocalPreviewCaptions(
        upgradePreviewCaption(p.getString(TOP, null), top = true),
        upgradePreviewCaption(p.getString(BOTTOM, null), top = false)
    )

    fun save(p: SharedPreferences, captions: LocalPreviewCaptions) {
        p.edit().putString(TOP, cleanPreviewCaption(captions.top))
            .putString(BOTTOM, cleanPreviewCaption(captions.bottom)).apply()
    }
}

@Composable
internal fun rememberLocalPreviewCaptions(): LocalPreviewCaptions {
    val context = LocalContext.current
    val p = remember(context) { LocalPreviewCaptionPreferences.preferences(context) }
    var captions by remember(p) { mutableStateOf(LocalPreviewCaptionPreferences.read(p)) }
    DisposableEffect(p) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            captions = LocalPreviewCaptionPreferences.read(p)
        }
        p.registerOnSharedPreferenceChangeListener(listener)
        captions = LocalPreviewCaptionPreferences.read(p)
        onDispose { p.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return captions
}

@Composable
internal fun LocalPreviewCaptionsEditor() {
    val context = LocalContext.current
    val p = remember(context) { LocalPreviewCaptionPreferences.preferences(context) }
    var captions by remember(p) { mutableStateOf(LocalPreviewCaptionPreferences.read(p)) }
    var saved by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Domyślne napisy można przywrócić. Własne adnotacje są dodatkowymi napisami i nie zastępują stałego oznaczenia oświadczenia i informacji o jego pochodzeniu.",
            style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(captions.top, { captions = captions.copy(top = cleanPreviewCaption(it)); saved = false },
            label = { Text("Tekst nad legitymacją") }, minLines = 2, maxLines = 4,
            modifier = Modifier.fillMaxWidth().testTag("preview-caption-top"))
        OutlinedTextField(captions.bottom, { captions = captions.copy(bottom = cleanPreviewCaption(it)); saved = false },
            label = { Text("Tekst pod legitymacją") }, minLines = 2, maxLines = 4,
            modifier = Modifier.fillMaxWidth().testTag("preview-caption-bottom"))
        Button(onClick = { LocalPreviewCaptionPreferences.save(p, captions); saved = true },
            modifier = Modifier.fillMaxWidth().testTag("preview-captions-save")) { Text("Zapisz napisy") }
        OutlinedButton(onClick = { captions = LocalPreviewCaptions(); saved = false },
            modifier = Modifier.fillMaxWidth()) { Text("Przywróć domyślne napisy") }
        if (saved) Text("Zapisano napisy.")
    }
}

@Composable
internal fun LocalPreviewUserCaption(top: Boolean) {
    val captions = rememberLocalPreviewCaptions()
    val note = if (top) supplementalPreviewCaption(captions.top, DEFAULT_PREVIEW_TOP_CAPTION)
        else supplementalPreviewCaption(captions.bottom, DEFAULT_PREVIEW_BOTTOM_CAPTION)
    note?.let {
        Text(it, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag(if (top) "preview-user-caption-top" else "preview-user-caption-bottom"),
            color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center)
    }
}

// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import android.content.Context
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import java.util.Locale
import org.json.JSONObject

internal const val LOCAL_CREDENTIAL_PREVIEW_NOTICE_PL =
    "WZÓR • Dokument nieurzędowy — nie potwierdza autentyczności, tożsamości ani uprawnień."

/** Only packaged, versioned translations; never read mutable user document fields. */
internal fun localCredentialPreviewNotice(context: Context, language: String): String {
    val code = language.substringBefore('-').substringBefore('_').lowercase(Locale.ROOT)
    return runCatching {
        val root = context.assets.open("content/credential_preview_notice.json")
            .bufferedReader(Charsets.UTF_8).use { JSONObject(it.readText()) }
        require(root.optInt("schemaVersion") == 1)
        val labels = root.getJSONObject("translations")
        labels.optString(code).takeIf { it.isNotBlank() }
            ?: labels.optString("pl").takeIf { it.isNotBlank() }
            ?: LOCAL_CREDENTIAL_PREVIEW_NOTICE_PL
    }.getOrDefault(LOCAL_CREDENTIAL_PREVIEW_NOTICE_PL)
}

@Composable
internal fun LocalCredentialPreviewNotice() {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val language = ConfigurationCompat.getLocales(configuration)[0]?.language ?: "pl"
    val notice = remember(context, language) { localCredentialPreviewNotice(context, language) }
    Text(
        notice,
        modifier = Modifier.fillMaxWidth().testTag("local-credential-preview-notice")
            .padding(horizontal = 12.dp, vertical = 10.dp),
        color = MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
    )
}

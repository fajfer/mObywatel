// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import android.content.Intent
import android.graphics.Bitmap
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import ezvcard.VCardVersion
import kotlinx.coroutines.*

@Composable
internal fun MailContactsScreen(account: MailAccountConfig, onBack: () -> Unit,
    onCompose: (String) -> Unit, onHistory: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var contacts by remember(account) { mutableStateOf<List<MailContact>>(emptyList()) }
    var snapshot by remember(account) { mutableStateOf(MailContactSnapshot.LOADING) }
    var query by remember { mutableStateOf("") }
    var selectedGroup by remember(account) { mutableStateOf<String?>(null) }
    var groupMenu by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var version by remember { mutableStateOf(VCardVersion.V4_0) }
    var exportVersionMenu by remember { mutableStateOf(false) }
    var editor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<MailContact?>(null) }
    var davOpen by remember { mutableStateOf(false) }
    var exportAndroidConfirm by remember { mutableStateOf(false) }
    var davUpload by remember { mutableStateOf<MailContact?>(null) }
    var conflictCopies by remember(account) { mutableStateOf<List<MailContact>>(emptyList()) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var groups by remember { mutableStateOf("") }
    var endpoint by remember { mutableStateOf("") }
    var login by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<MailContact?>(null) }
    var merge by remember { mutableStateOf<Pair<MailContact, MailContact>?>(null) }
    var qr by remember { mutableStateOf<Bitmap?>(null) }

    fun work(onConflict: (() -> Unit)? = null, onSuccess: (() -> Unit)? = null, action: () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                contacts = withContext(Dispatchers.IO) { action(); MailContactStore.load(context, account) }
                snapshot = MailContactSnapshot.READY
                status = "Zapisano książkę adresową."
                onSuccess?.invoke()
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: MailCardDavConflict) {
                status = "Konflikt CardDAV: odśwież kontakt. Nie nadpisano danych na serwerze."
                onConflict?.invoke()
            }
            catch (_: Exception) { status = "Nie wykonano operacji. Sprawdź dane, połączenie i uprawnienia." }
            finally { busy = false }
        }
    }

    LaunchedEffect(account) {
        busy = true
        snapshot = MailContactSnapshot.LOADING
        try {
            contacts = withContext(Dispatchers.IO) { MailContactStore.load(context, account) }
            snapshot = MailContactSnapshot.READY
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) {
            snapshot = MailContactSnapshot.FAILED
            status = "Nie można odczytać książki adresowej."
        } finally { busy = false }
    }

    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) work {
            val text = requireNotNull(context.contentResolver.openInputStream(uri)).use {
                String(readMailBytes(it, MailContactCodec.MAX_IMPORT_BYTES), Charsets.UTF_8)
            }
            MailContactStore.add(context, account, MailContactCodec.parse(text))
        }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/vcard")) { uri ->
        if (uri != null) {
            val snapshot = contacts
            val format = version
            work {
                val text = MailContactCodec.export(snapshot, format)
                requireNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { it.write(text.toByteArray(Charsets.UTF_8)) }
            }
        }
    }
    fun exportAndroid() {
        val local = contacts.filter { it.source == "local" }
        work {
            MailAndroidContacts.exportMissing(context, local)
            MailContactStore.replaceSource(context, account, MailAndroidContacts.SOURCE, MailAndroidContacts.read(context))
        }
    }

    val writeAndroidPermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        val readGranted = androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CONTACTS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        val writeGranted = androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.WRITE_CONTACTS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (readGranted && writeGranted) exportAndroid() else status = "Nie przyznano uprawnień do kontaktów Androida."
    }
    val readAndroidPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) work {
            MailContactStore.replaceSource(context, account, MailAndroidContacts.SOURCE, MailAndroidContacts.read(context))
        } else status = "Nie przyznano dostępu do kontaktów Androida."
    }
    // Refresh the native snapshot after the system editor returns, even if it supplies no result URI.
    val editAndroid = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CONTACTS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED) {
            work { MailContactStore.replaceSource(context, account, MailAndroidContacts.SOURCE, MailAndroidContacts.read(context)) }
        }
    }
    val pickAndroid = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data
        if (result.resultCode == android.app.Activity.RESULT_OK && uri != null) work {
            val contact = requireNotNull(context.contentResolver.query(uri, arrayOf(
                ContactsContract.CommonDataKinds.Email.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Email.ADDRESS), null, null, null)).use {
                require(it.moveToFirst())
                MailContactCodec.create(it.getString(0).orEmpty(), it.getString(1))
            }
            MailContactStore.add(context, account, listOf(contact))
        }
    }

    val availableGroups = remember(contacts) { mailContactGroups(contacts) }
    val activeGroup = selectedGroup?.takeIf { it in availableGroups }
    LaunchedEffect(availableGroups) {
        if (selectedGroup != null && activeGroup == null) selectedGroup = null
    }
    val filteredContacts = remember(contacts, query, activeGroup) { filterMailContacts(contacts, query, activeGroup) }
    val duplicate = remember(contacts) { MailContactCodec.duplicatePairs(contacts.filter { it.source == "local" }).firstOrNull() }
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onBack, enabled = !busy) { Text("‹ Powrót") }
            Text("Kontakty", style = MaterialTheme.typography.headlineSmall)
        }
        OutlinedTextField(query, { query = it.take(200) }, label = { Text("Szukaj kontaktu lub grupy") },
            modifier = Modifier.fillMaxWidth(), singleLine = true)
        if (availableGroups.isNotEmpty()) {
            Box {
                OutlinedButton(onClick = { groupMenu = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Grupa: ${activeGroup ?: "Wszystkie"}")
                }
                DropdownMenu(expanded = groupMenu, onDismissRequest = { groupMenu = false }) {
                    DropdownMenuItem(text = { Text("Wszystkie grupy") }, onClick = {
                        selectedGroup = null; groupMenu = false
                    })
                    availableGroups.forEach { group ->
                        DropdownMenuItem(text = { Text(group) }, onClick = {
                            selectedGroup = group; groupMenu = false
                        })
                    }
                }
            }
        }
        CollapsibleGraphicSettingsSection("Import, eksport i synchronizacja") {
            OutlinedButton(onClick = { importPicker.launch(arrayOf("text/vcard", "text/x-vcard", "text/plain", "application/octet-stream")) },
                enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Importuj vCard") }
            Box {
                OutlinedButton(onClick = { exportVersionMenu = true }, enabled = !busy && contacts.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()) { Text("Eksportuj vCard") }
                DropdownMenu(expanded = exportVersionMenu, onDismissRequest = { exportVersionMenu = false }) {
                    listOf("2.1" to VCardVersion.V2_1, "3.0" to VCardVersion.V3_0, "4.0" to VCardVersion.V4_0).forEach { (label, format) ->
                        DropdownMenuItem(text = { Text("vCard $label") }, onClick = {
                            exportVersionMenu = false; version = format; export.launch("kontakty.vcf")
                        })
                    }
                }
            }
            OutlinedButton(onClick = { davUpload = null; davOpen = true }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Pobierz kontakty CardDAV") }
            OutlinedButton(onClick = {
                work {
                    val client = MailCardDavClient.nextcloud(requireNotNull(NextcloudAccountStore.load(context)))
                    val downloaded = client.readHome(MailContactStore.load(context, account))
                    MailContactStore.replaceSource(context, account, client.source, downloaded)
                }
            }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Pobierz kontakty Nextcloud") }
            OutlinedButton(onClick = {
                if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CONTACTS)
                    == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    work { MailContactStore.replaceSource(context, account, MailAndroidContacts.SOURCE, MailAndroidContacts.read(context)) }
                } else readAndroidPermission.launch(android.Manifest.permission.READ_CONTACTS)
            }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Synchronizuj książkę Androida") }
            OutlinedButton(onClick = { exportAndroidConfirm = true },
                enabled = !busy && contacts.any { it.source == "local" }, modifier = Modifier.fillMaxWidth()) {
                Text("Eksportuj brakujące lokalne kontakty do Androida")
            }
            OutlinedButton(onClick = {
                runCatching { pickAndroid.launch(Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Email.CONTENT_URI)) }
                    .onFailure { status = "Brak systemowego wyboru kontaktu." }
            }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Wybierz kontakt Androida") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { editing = null; name = ""; email = ""; groups = ""; editor = true }, enabled = !busy) { Text("Dodaj kontakt") }
            if (duplicate != null) OutlinedButton(onClick = { merge = duplicate }, enabled = !busy) { Text("Scal duplikat") }
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (status.isNotBlank()) Text(status, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodySmall)
        conflictCopies.firstOrNull()?.let { copy ->
            Text("Niezapisane zmiany kontaktu: " + copy.name + " (" + conflictCopies.size + ")")
            Text("Możesz zachować osobną kopię lokalną, bez nadpisywania serwera.", style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = {
                work(onSuccess = { conflictCopies = conflictCopies.filterNot { it.id == copy.id } }) {
                    MailContactStore.add(context, account, listOf(copy))
                }
            }, enabled = !busy) { Text("Zapisz kopię lokalną") }
            TextButton(onClick = { conflictCopies = conflictCopies.filterNot { it.id == copy.id } },
                enabled = !busy) { Text("Odrzuć tę kopię") }
        }
        if (snapshot == MailContactSnapshot.READY) {
            MailContactFilterSummary(filteredContacts.size, contacts.size, query.isNotEmpty() || activeGroup != null) {
                query = ""
                selectedGroup = null
                groupMenu = false
            }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            item { MailContactListFeedback(snapshot, contacts.size, filteredContacts.size) }
            items(if (snapshot == MailContactSnapshot.READY) filteredContacts else emptyList(), key = { it.id }) { contact ->
                Card(onClick = { selected = contact }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(contact.name, style = MaterialTheme.typography.titleMedium)
                        Text(contact.emails.joinToString(", "), style = MaterialTheme.typography.bodySmall)
                        if (contact.groups.isNotEmpty()) Text(contact.groups.joinToString(" • "), style = MaterialTheme.typography.labelSmall)
                        if (contact.source != "local") Text(if (contact.source == MailAndroidContacts.SOURCE) "Android • kopia lokalna" else "CardDAV • kopia lokalna", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
    if (exportAndroidConfirm) AlertDialog(onDismissRequest = { exportAndroidConfirm = false },
        title = { Text("Zapisz kontakty w Androidzie?") },
        text = { Text("Zostaną dodane brakujące kontakty lokalne z adresami e-mail lub numerami telefonu. Istniejące kontakty nie będą nadpisywane ani usuwane. System może synchronizować książkę adresową z kontem urządzenia.") },
        confirmButton = { TextButton(onClick = {
            exportAndroidConfirm = false
            val permissions = arrayOf(android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.WRITE_CONTACTS)
            if (permissions.all { androidx.core.content.ContextCompat.checkSelfPermission(context, it) == android.content.pm.PackageManager.PERMISSION_GRANTED }) exportAndroid()
            else writeAndroidPermissions.launch(permissions)
        }) { Text("Potwierdź eksport") } },
        dismissButton = { TextButton(onClick = { exportAndroidConfirm = false }) { Text("Anuluj") } })
    if (editor) AlertDialog(onDismissRequest = { editor = false }, title = { Text(if (editing == null) "Nowy kontakt" else "Edytuj kontakt") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(name, { name = it.take(200) }, label = { Text("Nazwa") })
            OutlinedTextField(email, { email = it.take(4096) }, label = { Text("E-mail (przecinki)") })
            OutlinedTextField(groups, { groups = it.take(500) }, label = { Text("Grupy (przecinki)") })
        } }, confirmButton = {
            TextButton(enabled = name.isNotBlank() && (if (editing == null) validContactEmail(email) != null
                else email.isBlank() || email.split(',').all { validContactEmail(it) != null }), onClick = {
                val original = editing
                val result = runCatching {
                    if (original == null) MailContactCodec.create(name, email, groups.split(','))
                    else MailContactCodec.edit(original, name, email, groups)
                }
                result.onSuccess { contact ->
                    editor = false; editing = null; name = ""; email = ""; groups = ""
                    if (contact.source.startsWith("carddav:")) {
                        // Do not change the cached remote resource before the conditional PUT succeeds.
                        davUpload = contact; davOpen = true
                    } else work { MailContactStore.add(context, account, listOf(contact)) }
                }.onFailure { status = "Nie można zapisać kontaktu." }
            }) { Text(if (editing?.source?.startsWith("carddav:") == true) "Przejdź do zapisu na serwerze" else "Zapisz") }
        }, dismissButton = { TextButton(onClick = { editor = false }) { Text("Anuluj") } })
    if (davOpen) AlertDialog(onDismissRequest = { davOpen = false; secret = "" }, title = { Text(if (davUpload == null) "CardDAV" else "Wyślij wybrany kontakt do CardDAV") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(if (davUpload == null) "Podaj adres HTTPS konkretnej książki adresowej. Zostaną pobrane zmienione kontakty." else "Potwierdź przesłanie wizytówki: " + davUpload?.name + ". Dane zostaną zapisane na wybranym serwerze.")
            if (davUpload?.source?.startsWith("carddav:") == true) OutlinedButton(onClick = {
                val upload = davUpload ?: return@OutlinedButton
                davOpen = false; secret = ""; davUpload = null
                work(onConflict = { conflictCopies = conflictCopies + mailCardDavConflictCopy(upload) }) {
                    val client = MailCardDavClient.nextcloud(requireNotNull(NextcloudAccountStore.load(context)))
                    require(upload.source == client.source && upload.href.isNotBlank()) { "Kontakt nie należy do tej książki Nextcloud." }
                    MailContactStore.add(context, account, listOf(client.upload(upload)))
                }
            }) { Text("Potwierdź zapis w skonfigurowanym Nextcloud") }
            OutlinedTextField(endpoint, { endpoint = it.take(2048) }, label = { Text("Adres książki") })
            OutlinedTextField(login, { login = it.take(256) }, label = { Text("Login") })
            OutlinedTextField(secret, { secret = it.take(512) }, label = { Text("Hasło aplikacji") }, visualTransformation = PasswordVisualTransformation())
        } }, confirmButton = {
            TextButton(enabled = endpoint.isNotBlank() && login.isNotBlank() && secret.isNotBlank(), onClick = {
                val url = endpoint; val user = login; val password = secret; val upload = davUpload
                davOpen = false; secret = ""; davUpload = null
                work(onConflict = {
                    if (upload != null) conflictCopies = conflictCopies + mailCardDavConflictCopy(upload)
                }) {
                    val client = MailCardDavClient(url, user, password)
                    val previous = MailContactStore.load(context, account)
                    if (upload != null) {
                        require(!upload.source.startsWith("carddav:") || upload.source == client.source) { "Podaj adres tej samej książki CardDAV." }
                        val saved = client.upload(upload)
                        MailContactStore.add(context, account, listOf(saved))
                    } else {
                        val token = MailContactStore.cardDavToken(context, account, client.source)
                        val snapshot = client.readIncremental(previous, token)
                        MailContactStore.replaceCardDav(context, account, client.source, snapshot)
                    }
                }
            }) { Text(if (davUpload == null) "Synchronizuj" else "Wyślij kontakt") }
        }, dismissButton = { TextButton(onClick = { davOpen = false; secret = "" }) { Text("Anuluj") } })
    merge?.let { pair ->
        AlertDialog(onDismissRequest = { merge = null }, title = { Text("Scal lokalne kontakty?") },
            text = { Text(pair.first.name + " + " + pair.second.name + "\nDane z serwera pozostaną bez zmian.") },
            confirmButton = { TextButton(onClick = { merge = null; work { MailContactStore.mergeLocal(context, account, pair.first.id, pair.second.id) } }) { Text("Scal") } },
            dismissButton = { TextButton(onClick = { merge = null }) { Text("Anuluj") } })
    }
    selected?.let { contact ->
        AlertDialog(onDismissRequest = { selected = null }, title = { Text(contact.name) }, text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                contact.emails.forEach { address ->
                    Text(address)
                    Row {
                        TextButton(onClick = { selected = null; onCompose(address) }) { Text("Napisz") }
                        TextButton(onClick = { selected = null; onHistory(address) }) { Text("Historia") }
                    }
                }
                OutlinedButton(onClick = {
                    runCatching {
                        val matrix = com.google.zxing.qrcode.QRCodeWriter().encode(contact.vcard,
                            com.google.zxing.BarcodeFormat.QR_CODE, 600, 600,
                            mapOf(com.google.zxing.EncodeHintType.CHARACTER_SET to "UTF-8"))
                        Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888).apply {
                            for (y in 0 until matrix.height) for (x in 0 until matrix.width)
                                setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
                        }
                    }.onSuccess { selected = null; qr = it }.onFailure { status = "Wizytówka jest za duża do pojedynczego QR."; selected = null }
                }) { Text("Pokaż vCard jako QR") }
                if (contact.source == MailAndroidContacts.SOURCE && contact.href.isNotBlank()) OutlinedButton(onClick = {
                    runCatching { editAndroid.launch(MailAndroidContacts.editIntent(contact)) }
                        .onFailure { status = "Nie można otworzyć oryginalnego kontaktu Androida." }
                    selected = null
                }) { Text("Edytuj oryginał w Androidzie") }
                if (contact.source != MailAndroidContacts.SOURCE) OutlinedButton(onClick = {
                    selected = null; editing = contact; name = contact.name; email = contact.emails.joinToString(", "); groups = contact.groups.joinToString(", "); editor = true
                }) { Text("Edytuj kontakt") }
                OutlinedButton(onClick = { selected = null; davUpload = contact; davOpen = true }) { Text("Wyślij do CardDAV") }
                OutlinedButton(onClick = {
                    val intent = Intent(Intent.ACTION_INSERT).setType(ContactsContract.Contacts.CONTENT_TYPE)
                        .putExtra(ContactsContract.Intents.Insert.NAME, contact.name)
                        .putExtra(ContactsContract.Intents.Insert.EMAIL, contact.emails.firstOrNull().orEmpty())
                    runCatching { editAndroid.launch(intent) }.onFailure { status = "Brak systemowego edytora kontaktów." }
                    selected = null
                }) { Text("Zapisz w kontaktach Androida") }
            }
        }, confirmButton = { TextButton(onClick = { selected = null }) { Text("Zamknij") } })
    }
    qr?.let { bitmap ->
        AlertDialog(onDismissRequest = { qr = null }, title = { Text("Wizytówka — QR") },
            text = { Image(bitmap.asImageBitmap(), contentDescription = "Kod QR wizytówki", modifier = Modifier.fillMaxWidth()) },
            confirmButton = { TextButton(onClick = { qr = null }) { Text("Zamknij") } })
    }
}

/** Reset the local search and group selection together without touching the stored contacts. */
@Composable
internal fun MailContactFilterSummary(matching: Int, total: Int, hasFilters: Boolean, onClear: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text("${matching} z ${total} kontaktów", style = MaterialTheme.typography.labelMedium)
        if (hasFilters) TextButton(onClick = onClear) { Text("Wyczyść filtry") }
    }
}


internal enum class MailContactSnapshot { LOADING, FAILED, READY }

/** Distinguish an unavailable snapshot from an empty book or a filtered result. */
@Composable
internal fun MailContactListFeedback(snapshot: MailContactSnapshot, total: Int, matching: Int) {
    val message = when {
        snapshot == MailContactSnapshot.LOADING -> "Wczytywanie książki adresowej…"
        snapshot == MailContactSnapshot.FAILED -> "Brak potwierdzonej listy kontaktów."
        total == 0 -> "Książka adresowa jest pusta."
        matching == 0 -> "Brak kontaktów pasujących do filtra."
        else -> null
    }
    message?.let {
        Text(it, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodySmall)
    }
}

// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
package pl.gov.obywatel.android

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

/** Native Tables browser; no rows are persisted or forwarded to other services. */
@Composable
internal fun NextcloudTablesPanel(account: NextcloudAccount) {
    val scope = rememberCoroutineScope()
    var tables by remember(account) { mutableStateOf<List<NextcloudTable>>(emptyList()) }
    var table by remember(account) { mutableStateOf<NextcloudTable?>(null) }
    var columns by remember(account) { mutableStateOf<List<NextcloudTableColumn>>(emptyList()) }
    var rows by remember(account) { mutableStateOf<List<NextcloudTableRow>>(emptyList()) }
    var offset by remember(account) { mutableIntStateOf(0) }
    var busy by remember(account) { mutableStateOf(false) }
    var status by remember(account) { mutableStateOf("") }
    var loaded by remember(account) { mutableStateOf(false) }
    var editing by remember(account) { mutableStateOf(false) }
    var editRow by remember(account) { mutableStateOf<NextcloudTableRow?>(null) }
    var deleteRow by remember(account) { mutableStateOf<NextcloudTableRow?>(null) }
    var draft by remember(account) { mutableStateOf<Map<Long, String>>(emptyMap()) }
    var refreshRequired by remember(account) { mutableStateOf(false) }
    var tableQuery by remember(account) { mutableStateOf("") }
    var rowQuery by remember(account) { mutableStateOf("") }
    var sortColumn by remember(account) { mutableStateOf<Long?>(null) }
    var descending by remember(account) { mutableStateOf(false) }

    fun run(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        status = ""
        scope.launch {
            try { block() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { status = "Nie udało się odczytać danych Tables. Sprawdź dostępność aplikacji, wersję API i uprawnienia." }
            finally { busy = false }
        }
    }
    fun open(target: NextcloudTable, start: Int) = run {
        val result = withContext(Dispatchers.IO) {
            val client = NextcloudClient(account)
            client.tableColumns(target.id) to client.tableRows(target.id, start)
        }
        if (table?.id != target.id) { rowQuery = ""; sortColumn = null; descending = false }
        table = target
        columns = result.first
        rows = result.second
        offset = start
        refreshRequired = false
    }

    fun mutate(target: NextcloudTable, action: (NextcloudClient) -> Unit) = run {
        refreshRequired = true
        try {
            withContext(Dispatchers.IO) { action(NextcloudClient(account)) }
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) {
            status = "Nie potwierdzono operacji. Odśwież tabelę przed ponowieniem; zapis mógł dotrzeć do serwera."
            return@run
        }
        try {
            val result = withContext(Dispatchers.IO) { NextcloudClient(account).tableRows(target.id, offset) }
            rows = result
            refreshRequired = false
            status = "Serwer potwierdził operację. Odświeżono wiersze."
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { status = "Serwer potwierdził operację, ale odświeżenie nie powiodło się." }
    }

    CollapsibleGraphicSettingsSection("Dostępne tabele") {
        Button(enabled = !busy, onClick = {
            run {
                tables = withContext(Dispatchers.IO) { NextcloudClient(account).tables() }
                loaded = true
                table = null; columns = emptyList(); rows = emptyList(); offset = 0; refreshRequired = false
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Pobierz listę tabel") }
        if (loaded && tables.isEmpty()) Text("Brak dostępnych tabel.")
        OutlinedTextField(tableQuery, { tableQuery = it.take(160) }, label = { Text("Szukaj tabeli") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        val matchingTables = filterNextcloudTables(tables, tableQuery)
        if (tables.isNotEmpty() && matchingTables.isEmpty()) Text("Brak tabel pasujących do wyszukiwania.")
        if (tableQuery.isNotEmpty()) {
            TextButton(onClick = { tableQuery = "" }) { Text("Wyczyść wyszukiwanie tabel") }
        }
        matchingTables.forEach { entry ->
            OutlinedButton(enabled = !busy, onClick = { open(entry, 0) }, modifier = Modifier.fillMaxWidth()) {
                Text(entry.title + if (entry.rowsCount >= 0) " · ${entry.rowsCount} wierszy" else "")
            }
        }
    }
    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    if (status.isNotBlank()) Text(status, color = MaterialTheme.colorScheme.error)
    table?.let { current ->
        Text(current.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        TextButton(enabled = !busy, onClick = { open(current, offset) }) { Text("Odśwież tabelę") }
        if (refreshRequired) Text("Odśwież dane przed kolejną zmianą.", color = MaterialTheme.colorScheme.error)
        CollapsibleGraphicSettingsSection("Kolumny") {
            columns.forEach { column -> Text("${column.title} · ${column.type}") }
            if (columns.isEmpty()) Text("Brak kolumn.")
        }
        CollapsibleGraphicSettingsSection("Filtrowanie i sortowanie bieżącej strony") {
            OutlinedTextField(rowQuery, { rowQuery = it.take(160) }, label = { Text("Szukaj w wartościach wierszy") },
                singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("Filtr i sortowanie dotyczą tylko aktualnie pobranej strony (do 50 wierszy).")
            NextcloudSortOptions(columns.map { it.id to it.title }, sortColumn) { selected ->
                sortColumn = selected
                if (selected == null) descending = false
            }
            NextcloudDescendingOption(descending, enabled = sortColumn != null) { descending = it }
            if (rowQuery.isNotEmpty() || sortColumn != null || descending) {
                TextButton(onClick = {
                    rowQuery = ""
                    sortColumn = null
                    descending = false
                }) { Text("Wyczyść filtr i sortowanie") }
            }
        }
        CollapsibleGraphicSettingsSection("Wiersze") {
            Button(enabled = !busy && !refreshRequired && columns.any { it.supportsNativeEdit }, onClick = {
                editRow = null; draft = emptyMap(); editing = true
            }) { Text("Dodaj wiersz") }
            Text("Od: ${offset + 1} · na stronie: ${rows.size}")
            if (rows.isEmpty()) Text("Brak wierszy na tej stronie.")
            val visibleRows = filterNextcloudTablePage(rows, rowQuery, sortColumn, descending,
                numericSort = columns.any { it.id == sortColumn && it.type == "number" })
            if (rows.isNotEmpty() && visibleRows.isEmpty()) Text("Brak wyników na bieżącej stronie.")
            Text("Widoczne: ${visibleRows.size} z ${rows.size}")
            visibleRows.forEach { row ->
                androidx.compose.runtime.key(row.id) {
                    CollapsibleGraphicSettingsSection("Wiersz ${row.id}") {
                        columns.forEach { column ->
                            Text(column.title, fontWeight = FontWeight.SemiBold)
                            Text(column.displayValue(row.cells[column.id].orEmpty()).ifBlank { "—" })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(enabled = !busy && !refreshRequired && columns.any { it.supportsNativeEdit }, onClick = {
                                editRow = row; draft = emptyMap(); editing = true
                            }) { Text("Edytuj") }
                            TextButton(enabled = !busy && !refreshRequired, onClick = { deleteRow = row }) { Text("Usuń") }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(enabled = !busy && offset > 0, onClick = { open(current, (offset - NEXTCLOUD_TABLE_PAGE_SIZE).coerceAtLeast(0)) }) { Text("Poprzednia") }
                TextButton(enabled = !busy && rows.size == NEXTCLOUD_TABLE_PAGE_SIZE, onClick = { open(current, offset + NEXTCLOUD_TABLE_PAGE_SIZE) }) { Text("Następna") }
            }
        }
        if (editing) {
            val original = editRow
            val editable = columns.filter { it.supportsNativeEdit }
            AlertDialog(onDismissRequest = { editing = false; draft = emptyMap() },
                title = { Text(if (original == null) "Nowy wiersz" else "Edytuj wiersz ${original.id}") },
                text = {
                    Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Edytor obsługuje tekst, liczby, daty, godziny, pola logiczne i listy wyboru. Pozostałe kolumny nie będą zmieniane.")
                        editable.forEach { column ->
                            val old = original?.cells?.get(column.id).orEmpty()
                            val value = draft[column.id] ?: old
                            if (column.isSingleChoice || column.isMultiChoice) {
                                val selected = runCatching { column.selectedIds(value) }.getOrNull()
                                CollapsibleGraphicSettingsSection(column.title) {
                                    Text(column.displayValue(value).ifBlank { "Nie wybrano" })
                                    if (selected == null || selected.any { id -> column.options.none { it.id == id } }) {
                                        Text("Nieznana poprzednia wartość. Wybierz poprawną opcję lub wyczyść pole.")
                                    }
                                    TextButton(onClick = { draft = draft + (column.id to if (column.isMultiChoice) "[]" else "") }) { Text("Wyczyść wybór") }
                                    column.options.forEach { option ->
                                        Row {
                                            if (column.isSingleChoice) {
                                                RadioButton(selected = selected?.contains(option.id) == true, onClick = {
                                                    draft = draft + (column.id to option.id.toString())
                                                })
                                            } else {
                                                Checkbox(checked = selected?.contains(option.id) == true, onCheckedChange = { checked ->
                                                    val known = selected.orEmpty().filter { id -> column.options.any { it.id == id } }.toSet()
                                                    val next = if (checked) known + option.id else known - option.id
                                                    draft = draft + (column.id to org.json.JSONArray(next.sorted()).toString())
                                                })
                                            }
                                            Text(option.label, modifier = Modifier.padding(top = 12.dp))
                                        }
                                    }
                                }
                            } else if (column.type == "selection" && column.subtype == "check") {
                                Text(column.title, fontWeight = FontWeight.SemiBold)
                                listOf("true" to "Tak", "false" to "Nie").forEach { (id, label) ->
                                    Row {
                                        RadioButton(selected = value == id, onClick = { draft = draft + (column.id to id) })
                                        Text(label, modifier = Modifier.padding(top = 12.dp))
                                    }
                                }
                            } else {
                                val invalid = column.id in draft && runCatching { column.encodeInput(value) }.isFailure
                                OutlinedTextField(value, { next ->
                                    if (next.length <= 4000) draft = draft + (column.id to next)
                                }, label = { Text(column.title) }, supportingText = {
                                    Text(if (invalid) "Nieprawidłowa wartość. " + column.inputHint else column.inputHint)
                                }, isError = invalid, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            }
                        }
                    }
                },
                confirmButton = {
                    val changes = draft.filter { (id, value) -> original == null || value != original.cells[id].orEmpty() }
                    val valid = changes.isNotEmpty() && runCatching { NextcloudTablesCodec.textChanges(columns, changes) }.isSuccess
                    TextButton(enabled = !busy && !refreshRequired && valid, onClick = {
                        editing = false; draft = emptyMap()
                        mutate(current) { client ->
                            if (original == null) client.createTableRow(current.id, columns, changes)
                            else client.updateTableRow(current.id, original.id, columns, changes)
                        }
                    }) { Text("Zapisz na serwerze") }
                },
                dismissButton = { TextButton(onClick = { editing = false; draft = emptyMap() }) { Text("Anuluj") } }
            )
        }
        deleteRow?.let { row ->
            AlertDialog(onDismissRequest = { deleteRow = null }, title = { Text("Usunąć wiersz ${row.id}?") },
                text = { Text("Wiersz zostanie usunięty z tabeli „${current.title}” na serwerze Nextcloud.") },
                confirmButton = { TextButton(enabled = !busy && !refreshRequired, onClick = {
                    deleteRow = null
                    mutate(current) { it.deleteTableRow(current.id, row.id) }
                }) { Text("Usuń z serwera") } },
                dismissButton = { TextButton(onClick = { deleteRow = null }) { Text("Anuluj") } })
        }

    }
}

/** A single accessible selection target per sort option, including server order. */
@Composable
internal fun NextcloudSortOptions(
    columns: List<Pair<Long, String>>,
    selected: Long?,
    onSelect: (Long?) -> Unit
) {
    val options = listOf<Pair<Long?, String>>(null to "Kolejność serwera") + columns
    Column(Modifier.fillMaxWidth().selectableGroup()) {
        options.forEach { (id, label) ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .selectable(selected = selected == id, role = Role.RadioButton, onClick = { onSelect(id) })
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = selected == id, onClick = null)
                Text(label, modifier = Modifier.padding(start = 12.dp))
            }
        }
    }
}


/** Keep one labelled accessibility target for the entire sort-direction row. */
@Composable
internal fun NextcloudDescendingOption(checked: Boolean, enabled: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = onCheckedChange)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
        Text("Malejąco", modifier = Modifier.padding(start = 12.dp),
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f))
    }
}

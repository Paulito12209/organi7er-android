package app.organi7er.feature.contacts

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.organi7er.core.data.ContactRepository
import app.organi7er.core.designsystem.OrganiTheme
import app.organi7er.core.designsystem.Spacing
import app.organi7er.core.designsystem.components.EntryType
import app.organi7er.core.designsystem.components.Ms
import app.organi7er.core.designsystem.components.MsIcon
import app.organi7er.core.designsystem.components.SoftSwitch
import app.organi7er.core.model.Contact
import app.organi7er.core.model.Event
import app.organi7er.core.model.Note
import app.organi7er.core.model.Task
import app.organi7er.feature.common.AppHeader
import app.organi7er.feature.editor.EditorRequest
import app.organi7er.feature.editor.LocalAppActions
import app.organi7er.navigation.ContentBottomPadding
import coil3.compose.AsyncImage
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val DateFmt = DateTimeFormatter.ofPattern("dd.MM.yyyy")

@HiltViewModel
class ContactsViewModel @Inject constructor(private val repo: ContactRepository) : ViewModel() {
    val contacts: StateFlow<List<Contact>> = repo.contacts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun add(name: String) = viewModelScope.launch {
        val n = name.trim()
        if (n.isNotEmpty()) repo.save(Contact(name = n, colorHex = ContactRepository.PALETTE[contacts.value.size % ContactRepository.PALETTE.size]))
    }

    fun save(c: Contact) = viewModelScope.launch { repo.save(c) }
    fun delete(id: Long) = viewModelScope.launch { repo.delete(id) }
    fun events(id: Long) = repo.eventsOf(id)
    fun tasks(id: Long) = repo.tasksOf(id)
    fun notes(id: Long) = repo.notesOf(id)

    fun setBackground(c: Contact, uri: android.net.Uri) = viewModelScope.launch {
        repo.importImage(uri)?.let { repo.save(c.copy(backgroundPath = it)) }
    }

    fun importDevice(onDone: (Int) -> Unit) = viewModelScope.launch { onDone(repo.importFromDevice()) }
}

/** Tage bis zum nächsten Geburtstag (0 = heute). */
fun daysUntilBirthday(birthday: LocalDate, today: LocalDate = LocalDate.now()): Long {
    var next = birthday.withYear(today.year)
    if (next.isBefore(today)) next = next.plusYears(1)
    return ChronoUnit.DAYS.between(today, next)
}

private fun colorOf(hex: String) = Color(hex.toLong(16) or 0xFF000000)

@Composable
fun ContactsScreen(vm: ContactsViewModel = hiltViewModel()) {
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val actions = LocalAppActions.current
    val c = OrganiTheme.colors
    var adding by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf<Long?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) vm.importDevice { n -> actions.showMessage(if (n == 0) "Keine neuen Kontakte" else "$n Kontakte übernommen") }
        else actions.showMessage("Ohne Zugriff auf Kontakte geht der Import nicht")
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Spacing.page, end = Spacing.page, bottom = ContentBottomPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "head") { AppHeader("Kontakte") }
        item(key = "actions") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionPill("+ Kontakt", Modifier.weight(1f)) { adding = true }
                ActionPill("Aus Kontakten holen", Modifier.weight(1f)) { permission.launch(Manifest.permission.READ_CONTACTS) }
            }
        }
        if (contacts.isEmpty()) {
            item(key = "empty") { Text("Noch keine Kontakte.", style = OrganiTheme.type.body, color = c.textSoft, modifier = Modifier.padding(top = 8.dp)) }
        }
        items(contacts, key = { it.id }) { ct ->
            val image = ct.cardImage
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surface).clickable { open = ct.id },
            ) {
                if (image != null) {
                    AsyncImage(File(image), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                    Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.7f), Color.Black.copy(alpha = 0.25f)))))
                }
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Avatar(ct, 44)
                    Column(Modifier.weight(1f)) {
                        Text(ct.name, style = OrganiTheme.type.body, color = if (image != null) Color.White else c.text, maxLines = 1)
                        ct.birthday?.let {
                            val d = daysUntilBirthday(it)
                            Text(if (d == 0L) "Geburtstag heute" else "Geburtstag in $d Tagen", style = OrganiTheme.type.caption, color = if (image != null) Color.White.copy(alpha = 0.85f) else c.textSoft)
                        }
                    }
                }
            }
        }
    }

    if (adding) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text("Neuer Kontakt") },
            text = { OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true) },
            confirmButton = { TextButton(onClick = { vm.add(name); adding = false }) { Text("Sichern") } },
            dismissButton = { TextButton(onClick = { adding = false }) { Text("Abbrechen") } },
        )
    }
    open?.let { id -> contacts.firstOrNull { it.id == id }?.let { ct -> ContactDetail(ct, vm) { open = null } } }
}

@Composable
private fun ActionPill(text: String, modifier: Modifier, onClick: () -> Unit) {
    val c = OrganiTheme.colors
    Text(
        text,
        modifier.clip(RoundedCornerShape(20.dp)).background(c.surface).clickable(role = Role.Button, onClick = onClick).padding(14.dp),
        style = OrganiTheme.type.label,
        color = c.text,
        maxLines = 1,
    )
}

@Composable
private fun Avatar(ct: Contact, size: Int) {
    val photo = ct.photoPath ?: ct.backgroundPath
    Box(Modifier.size(size.dp).clip(CircleShape).background(colorOf(ct.colorHex)), contentAlignment = Alignment.Center) {
        if (photo != null) AsyncImage(File(photo), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Text(ct.initials, style = OrganiTheme.type.label, color = Color.White)
    }
}

/** Vollbild-Detail: Bild oben mit Schließen-Knopf, Name, Geburtstag, verknüpfte Einträge. */
@Composable
private fun ContactDetail(ct: Contact, vm: ContactsViewModel, onClose: () -> Unit) {
    val c = OrganiTheme.colors
    val actions = LocalAppActions.current
    val events by vm.events(ct.id).collectAsStateWithLifecycle(emptyList<Event>())
    val tasks by vm.tasks(ct.id).collectAsStateWithLifecycle(emptyList<Task>())
    val notes by vm.notes(ct.id).collectAsStateWithLifecycle(emptyList<Note>())
    var name by remember(ct.id) { mutableStateOf(ct.name) }
    var aliases by remember(ct.id) { mutableStateOf(ct.aliases) }
    var birthday by remember(ct.id) { mutableStateOf(ct.birthday?.takeIf { !ct.birthdayNoYear }?.format(DateFmt) ?: ct.birthday?.format(DateTimeFormatter.ofPattern("dd.MM.")).orEmpty()) }
    var confirmDelete by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let { vm.setBackground(ct, it) } }
    fun parse(): Pair<LocalDate?, Boolean> = runCatching {
        val p = birthday.trim().trim('.').split(".")
        if (p.size >= 3 && p[2].isNotBlank()) LocalDate.of(p[2].toInt(), p[1].toInt(), p[0].toInt()) to false
        else LocalDate.of(1604, p[1].toInt(), p[0].toInt()) to true
    }.getOrDefault(null to false)
    val commit = {
        val (bd, noYear) = if (birthday.isBlank()) null to false else parse()
        vm.save(ct.copy(name = name.trim().ifEmpty { ct.name }, aliases = aliases, birthday = bd, birthdayNoYear = noYear))
    }

    Dialog(onDismissRequest = { commit(); onClose() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(c.bg)) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Box(Modifier.fillMaxWidth().height(280.dp).background(colorOf(ct.colorHex))) {
                    ct.cardImage?.let { AsyncImage(File(it), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.3f), Color.Transparent, c.bg))))
                }
                Column(Modifier.padding(horizontal = Spacing.page).navigationBarsPadding().padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(aliases, { aliases = it }, Modifier.fillMaxWidth(), label = { Text("Weitere Namen (Mama, Mutti)") }, singleLine = true)
                    OutlinedTextField(birthday, { birthday = it }, Modifier.fillMaxWidth(), label = { Text("Geburtstag (TT.MM.JJJJ oder TT.MM.)") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Geburtstag im Kalender", Modifier.weight(1f), style = OrganiTheme.type.body, color = c.text)
                        SoftSwitch(ct.birthdayEvent, { vm.save(ct.copy(birthdayEvent = it)) }, contentDescription = "Geburtstag im Kalender")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActionPill("Hintergrundbild wählen", Modifier.weight(1f)) { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                        if (ct.backgroundPath != null) ActionPill("Entfernen", Modifier) { vm.save(ct.copy(backgroundPath = null)) }
                    }
                    Linked("Termine", events.map { it.title }) { i -> actions.openEditor(EditorRequest.EditEvent(events[i].id)) }
                    Linked("Aufgaben", tasks.map { it.title }) { i -> actions.openEditor(EditorRequest.EditTask(tasks[i].id)) }
                    Linked("Notizen", notes.map { it.title.ifBlank { "Ohne Titel" } }) { i -> actions.openNote(notes[i].id) }
                    TextButton(onClick = { confirmDelete = true }) { Text("Kontakt löschen", color = c.dangerText) }
                }
            }
            // Immer sichtbarer Schließen-Knopf oben.
            Box(
                Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp).size(44.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f))
                    .clickable(role = Role.Button, onClickLabel = "Schließen") { commit(); onClose() }
                    .semantics { contentDescription = "Schließen" },
                contentAlignment = Alignment.Center,
            ) { MsIcon(Ms.close, null, tint = Color.White, size = 22.dp) }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(ct.name) },
            text = { Text("Kontakt löschen? Verknüpfte Einträge bleiben erhalten.") },
            confirmButton = { TextButton(onClick = { vm.delete(ct.id); confirmDelete = false; onClose() }) { Text("Löschen") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Abbrechen") } },
        )
    }
}

@Composable
private fun Linked(title: String, items: List<String>, onClick: (Int) -> Unit) {
    if (items.isEmpty()) return
    val c = OrganiTheme.colors
    Text(title, Modifier.padding(top = 8.dp), style = OrganiTheme.type.label, color = c.textSoft)
    items.forEachIndexed { i, t ->
        Text(
            t,
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surface).clickable { onClick(i) }.padding(14.dp),
            style = OrganiTheme.type.body,
            color = c.text,
            maxLines = 1,
        )
    }
}

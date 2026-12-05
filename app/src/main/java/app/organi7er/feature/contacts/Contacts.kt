package app.organi7er.feature.contacts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.organi7er.core.data.db.ContactDao
import app.organi7er.core.designsystem.OrganiTheme
import app.organi7er.core.designsystem.Spacing
import app.organi7er.core.model.Contact
import app.organi7er.feature.common.AppHeader
import app.organi7er.navigation.ContentBottomPadding
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val Palette = listOf("3F63A8", "B8901F", "2F8F5B", "A8483F", "7A4FB0", "3F8FA8", "8A6A4A")

@HiltViewModel
class ContactsViewModel @Inject constructor(private val dao: ContactDao) : ViewModel() {
    val contacts: StateFlow<List<Contact>> = dao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun add(name: String, birthday: LocalDate?) = viewModelScope.launch {
        val n = name.trim()
        if (n.isNotEmpty()) dao.insert(Contact(name = n, birthday = birthday, colorHex = Palette[contacts.value.size % Palette.size]))
    }

    fun delete(id: Long) = viewModelScope.launch { dao.delete(id) }
}

/** Tage bis zum nächsten Geburtstag (0 = heute). */
fun daysUntilBirthday(birthday: LocalDate, today: LocalDate = LocalDate.now()): Long {
    var next = birthday.withYear(today.year)
    if (next.isBefore(today)) next = next.plusYears(1)
    return ChronoUnit.DAYS.between(today, next)
}

@Composable
fun ContactsScreen(vm: ContactsViewModel = hiltViewModel()) {
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val c = OrganiTheme.colors
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Contact?>(null) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Spacing.page, end = Spacing.page, bottom = ContentBottomPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "head") { AppHeader("Kontakte") }
        item(key = "add") {
            Text(
                "+ Kontakt hinzufügen",
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surface).clickable { adding = true }.padding(16.dp),
                style = OrganiTheme.type.body,
                color = c.text,
            )
        }
        if (contacts.isEmpty()) {
            item(key = "empty") { Text("Noch keine Kontakte.", style = OrganiTheme.type.body, color = c.textSoft, modifier = Modifier.padding(top = 8.dp)) }
        }
        items(contacts, key = { it.id }) { ct ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surface).clickable { deleting = ct }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(Color(ct.colorHex.toLong(16) or 0xFF000000)), contentAlignment = Alignment.Center) {
                    Text(ct.initials, style = OrganiTheme.type.label, color = Color.White)
                }
                Column(Modifier.weight(1f)) {
                    Text(ct.name, style = OrganiTheme.type.body, color = c.text, maxLines = 1)
                    ct.birthday?.let {
                        val d = daysUntilBirthday(it)
                        Text(if (d == 0L) "Geburtstag heute" else "Geburtstag in $d Tagen", style = OrganiTheme.type.caption, color = c.textSoft)
                    }
                }
            }
        }
    }

    if (adding) {
        var name by remember { mutableStateOf("") }
        var bday by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text("Neuer Kontakt") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(bday, { bday = it }, label = { Text("Geburtstag (TT.MM.JJJJ, optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val d = runCatching {
                        val p = bday.trim().split(".")
                        LocalDate.of(p[2].toInt(), p[1].toInt(), p[0].toInt())
                    }.getOrNull()
                    vm.add(name, d)
                    adding = false
                }) { Text("Sichern") }
            },
            dismissButton = { TextButton(onClick = { adding = false }) { Text("Abbrechen") } },
        )
    }
    deleting?.let { ct ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(ct.name) },
            text = { Text("Kontakt löschen?") },
            confirmButton = { TextButton(onClick = { vm.delete(ct.id); deleting = null }) { Text("Löschen") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Abbrechen") } },
        )
    }
}

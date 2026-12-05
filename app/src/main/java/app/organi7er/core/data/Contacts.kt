package app.organi7er.core.data

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import app.organi7er.core.data.db.CalendarDao
import app.organi7er.core.data.db.ContactDao
import app.organi7er.core.data.db.EventDao
import app.organi7er.core.model.Contact
import app.organi7er.core.model.Event
import app.organi7er.core.model.Status
import dagger.hilt.android.qualifiers.ApplicationContext
import java.text.Normalizer
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Findet im Composer-Text einen Kontakt („Günter besuchen“ → Günter, „Mamas Geburtstag“ → Mama).
 * Ohne Groß-/Kleinschreibung und Akzente, „th“ = „t“, Genitiv-s wird ignoriert, ab 5 Buchstaben ein Tippfehler erlaubt.
 */
object ContactMatcher {
    fun match(text: String, contacts: List<Contact>): Contact? {
        val words = tokens(text)
        if (words.isEmpty()) return null
        var best: Contact? = null
        var bestScore = 0
        for (c in contacts) {
            if (c.name.isBlank()) continue
            for (name in listOf(c.name) + c.aliasList) {
                val s = score(name, words) ?: continue
                if (s > bestScore) { best = c; bestScore = s }
            }
        }
        return best
    }

    fun mentionsBirthday(text: String): Boolean = tokens(text).any { it.startsWith("geburtstag") || it == "bday" }

    private fun score(name: String, words: List<String>): Int? {
        val parts = tokens(name)
        if (parts.isEmpty()) return null
        if (parts.size > 1 && containsSeq(words, parts)) return 100 + parts.size
        val first = parts[0]
        if (first.length < 2) return null
        var best: Int? = null
        for (w in words) {
            val s = when {
                w == first -> 50
                w.endsWith("s") && w.dropLast(1) == first -> 40
                first.length >= 5 && distance(w, first) <= 1 -> 20
                else -> null
            }
            if (s != null && s > (best ?: 0)) best = s
        }
        return best
    }

    private fun containsSeq(words: List<String>, seq: List<String>): Boolean {
        if (words.size < seq.size) return false
        for (i in 0..words.size - seq.size) if (words.subList(i, i + seq.size) == seq) return true
        return false
    }

    fun tokens(s: String): List<String> =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").replace("th", "t")
            .split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }

    private fun distance(a: String, b: String): Int {
        if (abs(a.length - b.length) > 1) return 2
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1)
            cur[0] = i
            for (j in 1..b.length) cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            prev = cur
        }
        return prev[b.length]
    }
}

@Singleton
class ContactRepository @Inject constructor(
    private val dao: ContactDao,
    private val events: EventDao,
    private val calendars: CalendarDao,
    private val images: ImageStore,
    @ApplicationContext private val context: Context,
) {
    val contacts: Flow<List<Contact>> = dao.observeAll()

    suspend fun all(): List<Contact> = dao.getAll()
    fun eventsOf(id: Long) = dao.eventsOf(id)
    fun tasksOf(id: Long) = dao.tasksOf(id)
    fun notesOf(id: Long) = dao.notesOf(id)
    suspend fun importImage(uri: Uri): String? = images.importUri(uri)

    suspend fun save(c: Contact): Long {
        val id = if (c.id == 0L) dao.insert(c) else { dao.update(c); c.id }
        syncBirthdays()
        return id
    }

    suspend fun delete(id: Long) {
        dao.deleteAutoBirthdays(id)
        dao.unlinkEvents(id)
        dao.unlinkTasks(id)
        dao.unlinkNotes(id)
        dao.delete(id)
    }

    /** „Mamas Geburtstag“, „Günters Geburtstag“, aber „Hans’ Geburtstag“. */
    fun birthdayTitle(name: String): String =
        if (name.lastOrNull()?.lowercaseChar() in listOf('s', 'ß', 'x', 'z')) "$name’ Geburtstag" else "${name}s Geburtstag"

    /** Ein automatischer ganztägiger Termin je Kontakt mit Geburtstag, immer auf dem nächsten. */
    suspend fun syncBirthdays(today: LocalDate = LocalDate.now()) {
        val cals = calendars.getAll()
        val calId = (cals.firstOrNull { it.name == "Privat" } ?: cals.firstOrNull())?.id ?: 0L
        val all = events.getAll()
        val contacts = dao.getAll()
        val ids = contacts.map { it.id }.toSet()
        all.filter { it.autoBirthday && it.contactId !in ids }.forEach { events.delete(it.id) }
        for (c in contacts) {
            val autos = all.filter { it.autoBirthday && it.contactId == c.id }
            val bd = c.birthday
            if (!c.birthdayEvent || c.name.isBlank() || bd == null) { autos.forEach { events.delete(it.id) }; continue }
            var next = bd.withYear(today.year)
            if (next.isBefore(today)) next = next.plusYears(1)
            val manual = all.any { !it.autoBirthday && it.isBirthday && it.contactId == c.id && it.start?.toLocalDate() == next }
            if (manual) { autos.forEach { events.delete(it.id) }; continue }
            val title = birthdayTitle(c.name.trim())
            val note = if (c.birthdayNoYear) "" else "wird ${next.year - bd.year}"
            val first = autos.firstOrNull()
            val start = next.atStartOfDay()
            if (first != null) {
                if (first.start != start || first.title != title || first.note != note) events.update(first.copy(start = start, title = title, note = note))
                autos.drop(1).forEach { events.delete(it.id) }
            } else {
                events.insert(Event(title = title, start = start, allDay = true, calendarId = calId, note = note, status = Status.ACTIVE, isBirthday = true, autoBirthday = true, contactId = c.id))
            }
        }
    }

    /** Liest Namen, Geburtstage und Fotos der Gerätekontakte (Berechtigung READ_CONTACTS nötig). Gibt die Zahl neuer/aktualisierter zurück. */
    suspend fun importFromDevice(): Int = withContext(Dispatchers.IO) {
        val cr = context.contentResolver
        val birthdays = mutableMapOf<Long, String>()
        cr.query(
            ContactsContract.Data.CONTENT_URI,
            arrayOf(ContactsContract.Data.CONTACT_ID, ContactsContract.CommonDataKinds.Event.START_DATE),
            "${ContactsContract.Data.MIMETYPE} = ? AND ${ContactsContract.CommonDataKinds.Event.TYPE} = ?",
            arrayOf(ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE, ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY.toString()),
            null,
        )?.use { c -> while (c.moveToNext()) c.getString(1)?.let { birthdays[c.getLong(0)] = it } }
        val existing = dao.getAll().associateBy { it.deviceKey }
        var n = 0
        cr.query(
            ContactsContract.Contacts.CONTENT_URI,
            arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.LOOKUP_KEY, ContactsContract.Contacts.DISPLAY_NAME_PRIMARY, ContactsContract.Contacts.PHOTO_URI),
            null, null, ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
        )?.use { c ->
            while (c.moveToNext()) {
                val name = c.getString(2)?.trim().orEmpty()
                if (name.isEmpty()) continue
                val key = c.getString(1) ?: continue
                val (bd, noYear) = parseBirthday(birthdays[c.getLong(0)])
                val photo = c.getString(3)?.let { images.importUri(Uri.parse(it)) }
                val old = existing[key]
                if (old == null) {
                    dao.insert(Contact(name = name, birthday = bd, birthdayNoYear = noYear, photoPath = photo, deviceKey = key, colorHex = PALETTE[(existing.size + n) % PALETTE.size]))
                    n++
                } else if (old.birthday != bd || (photo != null && photo != old.photoPath)) {
                    dao.update(old.copy(birthday = bd ?: old.birthday, birthdayNoYear = if (bd != null) noYear else old.birthdayNoYear, photoPath = photo ?: old.photoPath))
                    n++
                }
            }
        }
        syncBirthdays()
        n
    }

    private fun parseBirthday(s: String?): Pair<LocalDate?, Boolean> {
        if (s.isNullOrBlank()) return null to false
        return runCatching {
            if (s.startsWith("--")) LocalDate.of(1604, s.substring(2, 4).toInt(), s.substring(5, 7).toInt()) to true
            else LocalDate.parse(s.take(10)) to false
        }.getOrDefault(null to false)
    }

    companion object {
        val PALETTE = listOf("3F63A8", "B8901F", "2F8F5B", "A8483F", "7A4FB0", "3F8FA8", "8A6A4A")
    }
}

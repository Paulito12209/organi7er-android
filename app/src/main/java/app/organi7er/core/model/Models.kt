package app.organi7er.core.model

import androidx.compose.runtime.Immutable
import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

/** Lebenszyklus, gleich für Termine, Aufgaben und Notizen. */
enum class Status { DRAFT, ACTIVE, DONE }

enum class EventSubStatus(val label: String) { TENTATIVE("Vorläufig"), POSTPONED("Verschoben"), CANCELLED("Abgesagt") }

enum class TaskSubStatus(val label: String) { IN_PROGRESS("In Arbeit"), BLOCKED("Geblockt"), POSTPONED("Verschoben") }

enum class NoteSubStatus(val label: String) { IN_PROGRESS("In Arbeit") }

enum class Priority { NORMAL, HIGH }

enum class ThemeMode(val label: String) { SYSTEM("System"), LIGHT("Hell"), DARK("Dunkel") }

@Immutable
@Entity(tableName = "calendars")
data class CalendarEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: String,
)

@Immutable
@Entity(
    tableName = "events",
    indices = [Index("start"), Index("status"), Index("calendarId")],
)
data class Event(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    /** null bei Entwürfen (Termin-Idee ohne feste Zeit). */
    val start: LocalDateTime? = null,
    val end: LocalDateTime? = null,
    val allDay: Boolean = false,
    val location: String = "",
    val calendarId: Long = 0,
    val reminderMinutes: Int? = null,
    val note: String = "",
    val status: Status = Status.ACTIVE,
    val subStatus: EventSubStatus? = null,
    /** Ursprüngliche Zeit, wenn ein Termin verschoben wurde („vorher 11:00“). */
    val previousStart: LocalDateTime? = null,
    /** „Im Fokus“ auf der Übersicht (angeheftet). */
    val focused: Boolean = false,
    /** Zuletzt geöffnet, für den Verlauf. */
    val openedAt: Instant? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
    /** Link zum Termin, z. B. Remote-Meeting (Google Meet, Zoom); leer = keiner. */
    @ColumnInfo(defaultValue = "") val link: String = "",
    /** Titelbild des Termins (absoluter Pfad im App-Speicher), null = keins. */
    val imagePath: String? = null,
    /** Geburtstag: die Tageskachel schimmert dann (inaktiv) in dunklen Regenbogenfarben. */
    @ColumnInfo(defaultValue = "0") val isBirthday: Boolean = false,
    /** Verknüpfter Kontakt (null = keiner). */
    val contactId: Long? = null,
    /** Automatisch aus dem Geburtstag eines Kontakts angelegt (wird vom Abgleich verwaltet). */
    @ColumnInfo(defaultValue = "0") val autoBirthday: Boolean = false,
) {
    /** Ende für Berechnungen: ganztägig = Tagesende, sonst Ende oder Start + 1 h. */
    val effectiveEnd: LocalDateTime?
        get() = when {
            start == null -> null
            allDay -> (end ?: start).toLocalDate().plusDays(1).atStartOfDay()
            else -> end ?: start.plusHours(1)
        }

    /** Vergangene aktive Termine gelten automatisch als erledigt. */
    fun effectiveStatus(now: LocalDateTime): Status = when {
        status == Status.ACTIVE && effectiveEnd?.isBefore(now) == true -> Status.DONE
        else -> status
    }

    fun occursOn(day: LocalDate): Boolean {
        val s = start ?: return false
        val e = effectiveEnd ?: return false
        return !s.toLocalDate().isAfter(day) && e.isAfter(day.atStartOfDay())
    }
}

@Immutable
@Entity(tableName = "tasks", indices = [Index("dueAt"), Index("status")])
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val note: String = "",
    /** null = kein Datum. Ohne Datum ist eine Aufgabe ein Entwurf. */
    val dueAt: LocalDateTime? = null,
    /** false = nur ein Tag, die Uhrzeit wird nicht angezeigt. */
    val dueHasTime: Boolean = false,
    val priority: Priority = Priority.NORMAL,
    val status: Status = Status.ACTIVE,
    val subStatus: TaskSubStatus? = null,
    val doneAt: Instant? = null,
    val listName: String = "",
    /** „Im Fokus“ auf der Übersicht (angeheftet). */
    val focused: Boolean = false,
    /** Zuletzt geöffnet, für den Verlauf. */
    val openedAt: Instant? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
    val contactId: Long? = null,
)

@Immutable
@Entity(tableName = "notes", indices = [Index("status"), Index("createdAt")])
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val body: String = "",
    val reminderAt: LocalDateTime? = null,
    val status: Status = Status.ACTIVE,
    val subStatus: NoteSubStatus? = null,
    /** „Im Fokus“ auf der Übersicht (angeheftet). */
    val focused: Boolean = false,
    /** Zuletzt geöffnet, für den Verlauf. */
    val openedAt: Instant? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
    val contactId: Long? = null,
)

@Immutable
@Entity(
    tableName = "note_images",
    foreignKeys = [ForeignKey(entity = Note::class, parentColumns = ["id"], childColumns = ["noteId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("noteId")],
)
data class NoteImage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val noteId: Long,
    val filePath: String,
    val position: Int,
)

@Immutable
data class NoteWithImages(
    @Embedded val note: Note,
    @Relation(parentColumn = "id", entityColumn = "noteId")
    val images: List<NoteImage>,
) {
    val sortedImages: List<NoteImage> get() = images.sortedBy { it.position }
}

/** Mitschrift jeder ausgelösten Benachrichtigung für die Seite „Benachrichtigungen“. */
@Immutable
@Entity(tableName = "notification_log", indices = [Index("createdAt")])
data class NotificationEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Kanal: reminders, briefing, drafts. */
    val kind: String,
    val title: String,
    val text: String,
    val createdAt: Instant = Instant.now(),
    val read: Boolean = false,
)

@Immutable
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val showTomorrowTile: Boolean = true,
    /** 1 = Montag, 7 = Sonntag (java.time.DayOfWeek). */
    val weekStart: Int = 1,
    val reminderLeadMinutes: Int = 15,
    val morningBriefing: Boolean = true,
    /** Minuten nach Mitternacht. */
    val morningBriefingTime: Int = 7 * 60 + 30,
    val draftReminders: Boolean = false,
    val sampleDataSeeded: Boolean = false,
    val profileName: String = "",
    /** Absoluter Pfad im App-Speicher, null = noch kein Profilbild. */
    val profileImage: String? = null,
    /** Neues Layout: fester Kopf, Menü von links, Icon-Leiste. Aus = bisheriges Layout. */
    val newLayout: Boolean = true,
)

/** Person, die man im Kontakte-Reiter führt. */
@Immutable
@Entity(tableName = "contacts")
data class Contact(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val birthday: LocalDate? = null,
    val colorHex: String = "3F63A8",
    val note: String = "",
    val createdAt: Instant = Instant.now(),
    /** Profilfoto aus den Gerätekontakten (Pfad im App-Speicher). */
    val photoPath: String? = null,
    /** Eigenes Hintergrundbild; hat Vorrang vor [photoPath]. */
    val backgroundPath: String? = null,
    /** Weitere Namen für die Erkennung im Composer, mit Komma getrennt („Mama, Mutti“). */
    @ColumnInfo(defaultValue = "") val aliases: String = "",
    /** Geburtstag automatisch als ganztägigen Termin führen. */
    @ColumnInfo(defaultValue = "1") val birthdayEvent: Boolean = true,
    /** Geburtstag ohne bekanntes Jahr. */
    @ColumnInfo(defaultValue = "0") val birthdayNoYear: Boolean = false,
    /** Schlüssel des Gerätekontakts (LOOKUP_KEY), falls importiert. */
    val deviceKey: String? = null,
) {
    /** Bild für Karten: eigenes Hintergrundbild, sonst Kontaktfoto. */
    val cardImage: String? get() = backgroundPath ?: photoPath
    val aliasList: List<String> get() = aliases.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    val initials: String get() = name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }
}

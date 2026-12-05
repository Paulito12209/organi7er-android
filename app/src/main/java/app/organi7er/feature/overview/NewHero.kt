package app.organi7er.feature.overview

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.unit.em
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.organi7er.core.designsystem.OrganiTheme
import app.organi7er.core.designsystem.Spacing
import app.organi7er.core.designsystem.components.DotText
import app.organi7er.core.designsystem.components.EntryType
import app.organi7er.core.designsystem.components.Ms
import app.organi7er.core.designsystem.components.MsIcon
import app.organi7er.core.designsystem.components.liquidGlass
import app.organi7er.core.model.Meeting
import app.organi7er.feature.editor.AppActions
import app.organi7er.feature.editor.EditorRequest
import coil3.compose.AsyncImage
import java.io.File
import java.time.LocalDate
import kotlin.math.abs

/** Maße des Kopfes im neuen Layout (wie iOS `HeroLayout`). */
internal object HeroLayout {
    val height = 481.dp
    val cornerRadius = 36.dp
    val pickerHeight = 300.dp
    val pickerTop = height - cornerRadius - pickerHeight
    val pickerRest = 46.dp
    val pickerActive = 96.dp
    val cardInset = pickerRest + 8.dp
    val cardTopGap = 16.dp
    val cardMinHeight = 180.dp
}

/**
 * Neuer Übersicht-Kopf: Titel mit Zählern, KW-Pille, „Als Nächstes“-Glaskarte, Wochentage unten,
 * rechts der Tag-Picker (Jahr, Monat, Tag).
 */
@Composable
internal fun NewHero(
    state: OverviewState,
    actions: AppActions,
    onSelectDay: (LocalDate) -> Unit,
    onSelectWeek: (WeekUi) -> Unit,
    onDelete: (DayTileUi) -> Unit,
    onComplete: (Long) -> Unit,
    onTomorrow: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = OrganiTheme.colors
    val status = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val day = state.days.firstOrNull { it.date == state.selected } ?: state.days.firstOrNull()
    Box(modifier.fillMaxWidth().height(status + HeroLayout.height).heroBackground(c.isDark)) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(top = status + 76.dp).padding(horizontal = Spacing.page),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "Übersicht",
                    Modifier.weight(1f).semantics { heading() },
                    style = OrganiTheme.type.pageTitle.copy(fontSize = 36.sp, lineHeight = 40.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.035).em),
                    color = c.text,
                    maxLines = 1,
                )
                if (day != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (day.events > 0) HeroCount(Ms.calendarToday, day.events)
                        if (day.tasks > 0) HeroCount(Ms.checklist, day.tasks)
                        if (day.notes > 0) HeroCount(Ms.description, day.notes)
                    }
                }
            }
            Box(Modifier.padding(horizontal = Spacing.page)) { WeekPicker(state, onSelectWeek, Modifier.padding(top = 16.dp)) }
            if (day != null) {
                HeroCard(
                    day = day,
                    actions = actions,
                    onDelete = { onDelete(day) },
                    onComplete = onComplete,
                    onTomorrow = onTomorrow,
                    onStep = { n -> onSelectDay(state.selected.plusDays(n.toLong())) },
                    modifier = Modifier.padding(horizontal = HeroLayout.cardInset).padding(top = HeroLayout.cardTopGap).height(222.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 16.dp, bottom = 24.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                state.days.forEach { d ->
                    val sel = d.date == state.selected
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .then(if (sel) Modifier.background(c.text) else Modifier.border(1.dp, if (d.isToday) c.textMuted else c.text.copy(alpha = 0.12f), CircleShape))
                            .clickable(role = Role.Tab) { onSelectDay(d.date) }
                            .semantics { contentDescription = d.a11y },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(d.letter, style = OrganiTheme.type.label.copy(fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium), color = if (sel) c.bg else c.textMuted)
                    }
                }
            }
        }
        DayEdgePicker(state.selected, onSelectDay, Modifier.align(Alignment.TopEnd).padding(top = status + HeroLayout.pickerTop))
    }
}

@Composable
private fun HeroCount(icon: Int, n: Int) {
    val c = OrganiTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        MsIcon(icon, null, tint = c.textMuted, size = 16.dp)
        DotText("$n", height = 14.dp, color = c.text)
    }
}

/** „Als Nächstes“: Glas außen, matte Innenkarte (Art, Zeit, Titel), darunter ⋯ und eine lange Pille. */
@Composable
private fun HeroCard(
    day: DayTileUi,
    actions: AppActions,
    onDelete: () -> Unit,
    onComplete: (Long) -> Unit,
    onTomorrow: (Long) -> Unit,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = OrganiTheme.colors
    val uri = LocalUriHandler.current
    val outer = RoundedCornerShape(28.dp)
    val inner = RoundedCornerShape(20.dp)
    val onImage = day.nextImage != null
    val ink = if (onImage) Color.White else c.text
    val soft = if (onImage) Color.White else c.textMuted
    val shadow = if (onImage) Shadow(Color.Black.copy(alpha = 0.6f), Offset(0f, 1f), 6f) else null
    val open: () -> Unit = {
        when (day.nextType) {
            EntryType.Event -> day.nextId?.let { actions.openEditor(EditorRequest.EditEvent(it)) }
            EntryType.Task -> day.nextId?.let { actions.openEditor(EditorRequest.EditTask(it)) }
            else -> Unit
        }
    }
    Column(
        modifier
            .liquidGlass(outer)
            .padding(8.dp)
            .pointerInput(Unit) {
                var dx = 0f
                detectHorizontalDragGestures(onDragStart = { dx = 0f }, onDragEnd = { if (abs(dx) > 40.dp.toPx()) onStep(if (dx < 0) 1 else -1) }) { _, d -> dx += d }
            },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(inner)
                .background(if (c.isDark) Color(0xB82A2D33) else Color(0xB8FFFFFF))
                .clickable(enabled = day.nextType != null, onClick = open)
                .semantics { contentDescription = "${day.nextKind} ${day.nextTitle}" },
        ) {
            Box(Modifier.fillMaxSize()) {
                if (day.nextImage != null) {
                    AsyncImage(File(day.nextImage), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
                }
                Column(Modifier.fillMaxSize().padding(16.dp)) {
                    Row(Modifier.fillMaxWidth().height(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(day.nextKind, Modifier.weight(1f), style = OrganiTheme.type.label.copy(shadow = shadow), color = soft, maxLines = 1)
                        if (day.nextTime.isNotEmpty()) DotText(day.nextTime, height = 11.dp, color = ink)
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        day.nextTitle,
                        style = OrganiTheme.type.title.copy(fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold, shadow = shadow),
                        color = ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (day.nextType != null && day.nextId != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                var menu by remember { mutableStateOf(false) }
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(c.surface2).clickable(role = Role.Button, onClickLabel = "Mehr Aktionen") { menu = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("⋯", style = OrganiTheme.type.title.copy(fontSize = 20.sp), color = c.text)
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem(text = { Text("Bearbeiten") }, onClick = { menu = false; open() })
                        if (day.nextType == EntryType.Task) {
                            DropdownMenuItem(text = { Text("Erledigt") }, onClick = { menu = false; onComplete(day.nextId) })
                            DropdownMenuItem(text = { Text("Auf morgen") }, onClick = { menu = false; onTomorrow(day.nextId) })
                        }
                        DropdownMenuItem(text = { Text("Löschen") }, onClick = { menu = false; onDelete() })
                    }
                }
                val link = day.nextLink
                val place = day.nextLocation
                if (link.isNotEmpty()) {
                    Pill("Meeting öffnen", true, Modifier.weight(1f)) { runCatching { uri.openUri(Meeting.normalize(link)) } }
                    if (place.isNotEmpty()) {
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(c.surface2).clickable(role = Role.Button, onClickLabel = "Standort öffnen") { runCatching { uri.openUri("geo:0,0?q=${android.net.Uri.encode(place)}") } },
                            contentAlignment = Alignment.Center,
                        ) { MsIcon(Ms.locationOn, null, tint = c.text, size = 20.dp) }
                    }
                } else if (place.isNotEmpty()) {
                    Pill("Standort öffnen", true, Modifier.weight(1f)) { runCatching { uri.openUri("geo:0,0?q=${android.net.Uri.encode(place)}") } }
                } else {
                    Pill("Öffnen", false, Modifier.weight(1f), open)
                }
            }
        }
    }
}

@Composable
private fun Pill(text: String, arrow: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = OrganiTheme.colors
    Row(
        modifier.height(44.dp).clip(CircleShape).background(c.text).clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(text, style = OrganiTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.bg, maxLines = 1)
        if (arrow) MsIcon(Ms.arrowOutward, null, tint = c.bg, size = 16.dp, modifier = Modifier.padding(start = 6.dp))
    }
}

/**
 * Tag-Picker am rechten Rand: Jahr, Monat, Tag (Punktmatrix, um 90° gedreht). Jede Zeile einzeln nach oben/unten
 * ziehen ändert nur diese Einheit; Tipp auf den Tag springt auf heute.
 */
@Composable
internal fun DayEdgePicker(day: LocalDate, onDay: (LocalDate) -> Unit, modifier: Modifier = Modifier) {
    val c = OrganiTheme.colors
    var dragging by remember { mutableStateOf(false) }
    val width by androidx.compose.animation.core.animateDpAsState(if (dragging) HeroLayout.pickerActive else HeroLayout.pickerRest, androidx.compose.animation.core.tween(250), label = "pickerW")
    val step = with(LocalDensity.current) { 24.dp.toPx() }
    val latest = androidx.compose.runtime.rememberUpdatedState(day)
    fun cell(unit: Int, height: Dp, content: @Composable () -> Unit): @Composable () -> Unit = {
        Box(
            Modifier
                .fillMaxWidth()
                .height(height)
                .pointerInput(unit) {
                    var total = 0f
                    var steps = 0
                    detectVerticalDragGestures(
                        onDragStart = { total = 0f; steps = 0 },
                    ) { _, dy ->
                        total += dy
                        val s = (total / step).toInt()
                        if (s != steps) {
                            val d = latest.value
                            val n = (s - steps).toLong()
                            onDay(when (unit) { 0 -> d.plusYears(n); 1 -> d.plusMonths(n); else -> d.plusDays(n) })
                            steps = s
                        }
                    }
                }
                .then(if (unit == 2) Modifier.clickable { onDay(LocalDate.now()) } else Modifier),
            contentAlignment = Alignment.Center,
        ) { content() }
    }
    val yearCell = cell(0, 56.dp) { Box(Modifier.graphicsLayer { rotationZ = -90f }) { DotText("${day.year}", height = 11.dp, color = c.bg) } }
    val monthCell = cell(1, 52.dp) { Box(Modifier.graphicsLayer { rotationZ = -90f }) { DotText("%02d".format(day.monthValue), height = 13.dp, color = c.bg) } }
    val dayCell = cell(2, 64.dp) {
        Box(Modifier.size(width = width - 8.dp, height = 60.dp).clip(CircleShape).background(c.bg), contentAlignment = Alignment.Center) {
            Box(Modifier.graphicsLayer { rotationZ = -90f }) { DotText("${day.dayOfMonth}", height = 16.dp, color = c.text) }
        }
    }
    Column(
        modifier
            .width(width)
            .height(HeroLayout.pickerHeight)
            .drawBehind {
                // Rechte Kante gerade, linke als weicher, steiler S-Bogen.
                val curve = minOf(92.dp.toPx(), size.height / 2)
                val p = Path().apply {
                    moveTo(size.width, 0f)
                    cubicTo(size.width, curve * 0.62f, 0f, curve * 0.38f, 0f, curve)
                    lineTo(0f, size.height - curve)
                    cubicTo(0f, size.height - curve * 0.38f, size.width, size.height - curve * 0.62f, size.width, size.height)
                    close()
                }
                drawPath(p, c.text)
            },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        yearCell()
        monthCell()
        dayCell()
    }
}

/** „Heute“-Pille: erscheint, solange ein anderer Tag gewählt ist. */
@Composable
internal fun TodayPill(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = OrganiTheme.colors
    Row(
        modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(c.surface)
            .border(1.dp, c.border, CircleShape)
            .clickable(role = Role.Button, onClickLabel = "Springt auf den heutigen Tag", onClick = onClick)
            .padding(start = 16.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Heute", style = OrganiTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text)
        Box(Modifier.size(20.dp).border(1.5.dp, c.textSoft, CircleShape))
    }
}

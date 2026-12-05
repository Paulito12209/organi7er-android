package app.organi7er.navigation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.organi7er.core.designsystem.OrganiTheme
import app.organi7er.core.designsystem.components.Ms
import app.organi7er.core.designsystem.components.MsIcon
import app.organi7er.core.designsystem.components.liquidGlass
import app.organi7er.feature.common.SearchAnchor
import coil3.compose.AsyncImage
import java.io.File

/** Reiter des neuen Layouts: Titel, Icon, gefülltes Icon. */
data class NavTab(val title: String, val icon: Int, val iconFilled: Int)

val NavTabs = listOf(
    NavTab("Übersicht", Ms.home, Ms.homeFilled),
    NavTab("Termine", Ms.calendarToday, Ms.calendarTodayFilled),
    NavTab("Aufgaben", Ms.checklist, Ms.checklistFilled),
    NavTab("Notizen", Ms.description, Ms.descriptionFilled),
    NavTab("Kontakte", Ms.group, Ms.group),
)

/** Menü-Symbol: zwei Zeilen aus Punkten (oben 4, unten 3). */
@Composable
private fun MenuMark(color: Color) {
    Canvas(Modifier.size(25.dp)) {
        val k = size.width / 25f
        val r = 2.5f * k
        listOf(2.5f to 8.25f, 8.7f to 8.25f, 15.8f to 8.25f, 22f to 8.25f, 2.5f to 16.75f, 9.6f to 16.75f, 15.8f to 16.75f)
            .forEach { (x, y) -> drawCircle(color, r, Offset(x * k, y * k)) }
    }
}

/** Fester Kopf: Menü links, „x7“ in der Mitte (gescrollt: Seitentitel), Profil rechts. */
@Composable
fun NewHeaderBar(title: String, collapsed: Boolean, profileImage: String?, profileName: String, onMenu: () -> Unit, onProfile: () -> Unit, modifier: Modifier = Modifier) {
    val c = OrganiTheme.colors
    Row(
        modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 6.dp).height(40.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier.size(40.dp).clickable(role = Role.Button, onClickLabel = "Menü öffnen", onClick = onMenu).semantics { contentDescription = "Menü öffnen" },
            contentAlignment = Alignment.Center,
        ) { MenuMark(c.text) }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Text(
                if (collapsed) title else "x7",
                style = OrganiTheme.type.title.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                color = c.text,
                maxLines = 1,
            )
        }
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(c.surface)
                .clickable(role = Role.Button, onClickLabel = "Profil", onClick = onProfile),
            contentAlignment = Alignment.Center,
        ) {
            when {
                profileImage != null -> AsyncImage(File(profileImage), "Profil", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                profileName.isNotBlank() -> Text(profileName.take(1).uppercase(), style = OrganiTheme.type.title, color = c.text)
                else -> MsIcon(Ms.settings, "Profil", tint = c.text, size = 22.dp)
            }
        }
    }
}

/** Icon-Leiste unter dem Composer: Übersicht, Termine, Aufgaben, Auswahlfeld (Kontakte/Notizen), Suche. */
@Composable
fun NavIconRow(tabIndex: Int, onSelect: (Int) -> Unit, onReselect: () -> Unit, onSearch: () -> Unit, modifier: Modifier = Modifier) {
    val c = OrganiTheme.colors
    var more by remember { mutableStateOf(false) }
    val inMore = tabIndex == 3 || tabIndex == 4
    fun slot(active: Boolean) = Modifier.size(width = 48.dp, height = 40.dp)
    Row(modifier.fillMaxWidth().height(40.dp).padding(horizontal = 28.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        listOf(0, 1, 2).forEach { i ->
            val active = tabIndex == i
            Box(
                slot(active).clickable(role = Role.Tab, onClickLabel = NavTabs[i].title) { if (active) onReselect() else onSelect(i) }
                    .semantics { contentDescription = NavTabs[i].title },
                contentAlignment = Alignment.Center,
            ) { MsIcon(if (active) NavTabs[i].iconFilled else NavTabs[i].icon, null, tint = if (active) c.text else c.textSoft, size = 24.dp) }
        }
        Box(
            slot(inMore).clickable(role = Role.Button, onClickLabel = "Weitere Bereiche") { more = true }.semantics { contentDescription = "Weitere Bereiche" },
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (inMore) MsIcon(NavTabs[tabIndex].iconFilled, null, tint = c.text, size = 22.dp)
                MsIcon(Ms.unfoldMore, null, tint = if (inMore) c.text else c.textSoft, size = if (inMore) 16.dp else 24.dp)
            }
            DropdownMenu(more, { more = false }) {
                listOf(4, 3).forEach { i ->
                    DropdownMenuItem(
                        text = { Text(NavTabs[i].title, fontWeight = if (tabIndex == i) FontWeight.SemiBold else FontWeight.Normal) },
                        leadingIcon = { MsIcon(NavTabs[i].icon, null, size = 22.dp) },
                        onClick = { more = false; if (tabIndex == i) onReselect() else onSelect(i) },
                    )
                }
            }
        }
        Box(
            slot(false)
                .onGloballyPositioned { SearchAnchor.bounds = it.boundsInRoot() }
                .clickable(role = Role.Button, onClickLabel = "Suche öffnen", onClick = onSearch)
                .semantics { contentDescription = "Suchen" },
            contentAlignment = Alignment.Center,
        ) { MsIcon(Ms.search, null, tint = c.textSoft, size = 24.dp) }
    }
}

/** Menü von links: Profilbanner mit Layout-Schalter, Reiter, unten Modus und Einstellungen. */
@Composable
fun SideMenu(
    width: androidx.compose.ui.unit.Dp,
    tabIndex: Int,
    profileImage: String?,
    profileName: String,
    isDark: Boolean,
    onSelect: (Int) -> Unit,
    onLayout: (Boolean) -> Unit,
    onToggleMode: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = OrganiTheme.colors
    Column(modifier.fillMaxHeight().width(width).background(c.surface2)) {
        Column(
            Modifier.fillMaxWidth().background(c.hero).statusBarsPadding().padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("X7", Modifier.padding(top = 14.dp), style = OrganiTheme.type.label.copy(letterSpacing = 4.sp, fontWeight = FontWeight.Bold), color = c.onHero)
            Box(
                Modifier.padding(top = 18.dp).size(96.dp).clip(CircleShape).background(c.onHero.copy(alpha = 0.15f))
                    .border(3.dp, c.onHero.copy(alpha = 0.85f), CircleShape)
                    .clickable(role = Role.Button, onClickLabel = "Profil bearbeiten", onClick = onSettings),
                contentAlignment = Alignment.Center,
            ) {
                if (profileImage != null) AsyncImage(File(profileImage), "Profil", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Text(profileName.take(1).uppercase().ifEmpty { "7" }, style = OrganiTheme.type.title.copy(fontSize = 36.sp), color = c.onHero)
            }
            Text(profileName.ifBlank { "Dein Profil" }, Modifier.padding(top = 12.dp, start = 20.dp, end = 20.dp), style = OrganiTheme.type.title.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold), color = c.onHero, maxLines = 1)
            Row(
                Modifier.padding(top = 14.dp).clip(RoundedCornerShape(50)).background(c.onHero.copy(alpha = 0.14f)).padding(start = 14.dp, end = 6.dp).height(34.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Neues Layout", style = OrganiTheme.type.label, color = c.onHero)
                app.organi7er.core.designsystem.components.SoftSwitch(true, onLayout, contentDescription = "Neues Layout")
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp)) {
            listOf(0, 1, 2, 4, 3).forEach { i ->
                val sel = tabIndex == i
                Row(
                    Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(20.dp))
                        .background(if (sel) c.border.copy(alpha = 0.5f) else Color.Transparent)
                        .clickable(role = Role.Tab) { onSelect(i) }.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    MsIcon(if (sel) NavTabs[i].iconFilled else NavTabs[i].icon, null, tint = if (sel) c.text else c.textMuted, size = 22.dp)
                    Text(NavTabs[i].title, style = OrganiTheme.type.body.copy(fontSize = 17.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium), color = c.text)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.End) {
            Row(Modifier.clip(RoundedCornerShape(50)).background(c.surface).height(50.dp)) {
                Box(Modifier.size(50.dp).clickable(role = Role.Button, onClickLabel = "Modus wechseln", onClick = onToggleMode), contentAlignment = Alignment.Center) {
                    MsIcon(if (isDark) Ms.darkMode else Ms.lightMode, if (isDark) "Dunkler Modus, zu hell wechseln" else "Heller Modus, zu dunkel wechseln", tint = c.text)
                }
                Box(Modifier.size(50.dp).clickable(role = Role.Button, onClickLabel = "Einstellungen", onClick = onSettings), contentAlignment = Alignment.Center) {
                    MsIcon(Ms.settings, "Einstellungen", tint = c.text)
                }
            }
        }
    }
}

/** Gewählter Filter (0 Entwürfe, 1 Aktiv, 2 Erledigt) je Reiter; der Tab-Container sitzt in der App-Hülle, die Seiten lesen ihn. */
object StatusFilters {
    var events by androidx.compose.runtime.mutableIntStateOf(1)
    var tasks by androidx.compose.runtime.mutableIntStateOf(1)
}

/**
 * Tab-Container hinter dem Composer (Termine, Aufgaben): Glasfläche mit gerundeten oberen Ecken,
 * oben die Filter-Pillen. Nur die aktive Pille ist gefüllt (Reiterfarbe), die übrigen treten zurück.
 */
@Composable
fun TabContainer(selected: Int, onSelect: (Int) -> Unit, fill: Color, onFill: Color, height: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    val c = OrganiTheme.colors
    val shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    Column(modifier.fillMaxWidth().height(height).liquidGlass(shape), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Entwürfe", "Aktiv", "Erledigt").forEachIndexed { i, label ->
                val active = selected == i
                Box(
                    Modifier
                        .height(28.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (active) fill else Color.Transparent)
                        .clickable(role = Role.Tab) { onSelect(i) }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = OrganiTheme.type.label.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold), color = if (active) onFill else c.textSoft)
                }
            }
        }
    }
}

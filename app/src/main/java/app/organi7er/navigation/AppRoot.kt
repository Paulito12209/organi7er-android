package app.organi7er.navigation

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.util.lerp
import androidx.compose.ui.unit.LayoutDirection
import app.organi7er.core.designsystem.components.liquidGlass
import app.organi7er.feature.common.SearchAnchor
import app.organi7er.feature.search.SearchHit
import kotlinx.coroutines.Job
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import app.organi7er.core.designsystem.OrganiShapes
import app.organi7er.core.designsystem.OrganiTheme
import app.organi7er.core.designsystem.Primitives
import app.organi7er.core.designsystem.components.CaptureDock
import app.organi7er.core.designsystem.components.DockMinHeight
import app.organi7er.core.designsystem.components.EdgePicker
import app.organi7er.core.designsystem.components.EdgeBlue
import app.organi7er.core.designsystem.components.EdgeGold
import app.organi7er.core.designsystem.components.EdgeNavy
import app.organi7er.core.designsystem.components.EdgeSilver
import app.organi7er.core.designsystem.components.EdgeTab
import app.organi7er.core.designsystem.components.EntryType
import app.organi7er.core.designsystem.components.Ms
import app.organi7er.core.designsystem.components.aura
import app.organi7er.core.designsystem.components.rest
import app.organi7er.core.designsystem.components.shortLabel
import app.organi7er.core.designsystem.components.title
import app.organi7er.feature.calendar.CalendarScreen
import app.organi7er.feature.catalog.CatalogScreen
import app.organi7er.feature.contacts.ContactsScreen
import app.organi7er.feature.settings.SettingsViewModel
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.layout.systemBars
import app.organi7er.feature.common.LocalShell
import app.organi7er.feature.editor.AppActions
import app.organi7er.feature.editor.EditorRequest
import app.organi7er.feature.editor.EditorViewModel
import app.organi7er.feature.editor.EventSheet
import app.organi7er.feature.editor.LocalAppActions
import app.organi7er.feature.editor.NoteSheet
import app.organi7er.feature.editor.TaskSheet
import app.organi7er.feature.notes.NoteDetailScreen
import app.organi7er.feature.notes.NotesScreen
import app.organi7er.feature.notifications.NotificationsScreen
import app.organi7er.feature.overview.OverviewScreen
import app.organi7er.feature.search.SearchScreen
import app.organi7er.feature.search.SearchViewModel
import app.organi7er.feature.settings.SettingsScreen
import app.organi7er.feature.tasks.TasksScreen
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.io.File
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable data object OverviewRoute

@Serializable data object CalendarRoute

@Serializable data object TasksRoute

@Serializable data object NotesRoute

@Serializable data object ContactsRoute

@Serializable data object CatalogRoute

@Serializable data class NoteDetailRoute(val id: Long)

@Serializable data object NotificationsRoute

private val Tabs = listOf(
    EdgeTab("Übersicht", Ms.home, Ms.homeFilled, EdgeSilver),
    EdgeTab("Termine", Ms.calendarToday, Ms.calendarTodayFilled, EdgeNavy),
    EdgeTab("Aufgaben", Ms.checklist, Ms.checklistFilled, EdgeBlue),
    EdgeTab("Notizen", Ms.description, Ms.descriptionFilled, EdgeGold),
)
private val TabRoutes: List<Any> = listOf(OverviewRoute, CalendarRoute, TasksRoute, NotesRoute, ContactsRoute)

/** Platz, den Inhalte unten freihalten müssen (angedocktes Eingabefeld, beim Scrollen ohne Begrüßung). */
val ContentBottomPadding: Dp = 160.dp

@Composable
fun OrganiAppRoot() {
    val nav = rememberNavController()
    val editor: EditorViewModel = hiltViewModel()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val contentHaze = rememberHazeState()
    var request by remember { mutableStateOf<EditorRequest?>(null) }
    // Suche liegt als eigene Ebene über dem Inhalt (samt Dock). Sie wächst aus der Such-Pille auf:
    // searchP 0 = Pille, 1 = ganze Seite. Wird beim Herunterziehen live mitgeführt.
    var searchP by remember { mutableFloatStateOf(0f) }
    var searchActive by remember { mutableStateOf(false) }
    var searchJob by remember { mutableStateOf<Job?>(null) }
    val search: SearchViewModel = hiltViewModel()
    val haptic = LocalHapticFeedback.current
    val keyboard = LocalSoftwareKeyboardController.current
    val animateSearch: (Float) -> Unit = { to ->
        searchJob?.cancel()
        searchJob = scope.launch {
            // Öffnen weich mit einem Hauch Nachschwingen, Schließen straff ohne.
            val spec = if (to > searchP) spring<Float>(dampingRatio = 0.8f, stiffness = 260f) else spring<Float>(dampingRatio = 1f, stiffness = 520f)
            animate(searchP, to, animationSpec = spec) { v, _ -> searchP = v.coerceIn(0f, 1.02f) }
        }
    }
    val openSearch: () -> Unit = { searchActive = true; animateSearch(1f) }
    val closeSearch: () -> Unit = {
        searchActive = false
        keyboard?.hide()
        animateSearch(0f)
        search.query.value = ""
    }

    // Einstellungen als Panel von rechts; links bleibt ein Streifen der Übersicht sichtbar.
    val settings = remember { Animatable(0f) }
    val openSettingsPanel: () -> Unit = { scope.launch { settings.animateTo(1f, spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow)) } }
    val closeSettingsPanel: () -> Unit = { scope.launch { settings.animateTo(0f, spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow)) } }

    // Neues Layout: Menü von links (Inhalt rutscht um 82 % der Breite nach rechts).
    val menu = remember { Animatable(0f) }
    val menuSpec = tween<Float>(450, easing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f))
    val openMenu: () -> Unit = { scope.launch { menu.animateTo(1f, menuSpec) } }
    val closeMenu: () -> Unit = { scope.launch { menu.animateTo(0f, menuSpec) } }
    val settingsVm: SettingsViewModel = hiltViewModel()
    val appSettings by settingsVm.settings.collectAsStateWithLifecycle()
    var headerScroll by remember { mutableFloatStateOf(0f) }

    val entry by nav.currentBackStackEntryAsState()
    val dest = entry?.destination
    val tabIndex = when {
        dest == null -> 0
        dest.hasRoute(OverviewRoute::class) -> 0
        dest.hasRoute(CalendarRoute::class) -> 1
        dest.hasRoute(TasksRoute::class) -> 2
        dest.hasRoute(NotesRoute::class) -> 3
        dest.hasRoute(ContactsRoute::class) -> 4
        else -> -1
    }
    // Schnelles Erfassen: Dock unten, Eingabe direkt im Dock.
    // Der Typ des Schnell-Eintrags folgt dem Reiter.
    var composerOpen by remember { mutableStateOf(false) }
    var composerClose by remember { mutableIntStateOf(0) }
    val dockType = when (tabIndex) {
        1 -> EntryType.Event
        2 -> EntryType.Task
        else -> EntryType.Note
    }
    val shell by editor.shell.collectAsStateWithLifecycle()
    val newLayout = shell.newLayout
    val isDarkNow = OrganiTheme.colors.isDark
    // Hintergrund-Glow je Reiter: Übersicht neutral, Termine Navy, Aufgaben Blau, Notizen Gold.
    val glowTarget = when (tabIndex) {
        1 -> EdgeNavy.mid
        2 -> EdgeBlue.inner
        3 -> EdgeGold.mid
        else -> EdgeSilver.inner
    }
    val glow by animateColorAsState(glowTarget, tween(400), label = "tabGlow")

    // Bilder für Notizen direkt aus dem Feed (Platzhalter „Foto aufnehmen / oder aus Galerie“).
    var imageTarget by remember { mutableStateOf<Long?>(null) }
    var cameraFile by remember { mutableStateOf<File?>(null) }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        imageTarget?.let { id -> if (uris.isNotEmpty()) editor.addImages(id, uris) }
        imageTarget = null
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val id = imageTarget
        val file = cameraFile
        if (ok && id != null && file != null) editor.addImageFile(id, file.absolutePath) else file?.let { editor.discardFile(it.absolutePath) }
        imageTarget = null
        cameraFile = null
    }

    val actions = remember(nav, editor) {
        AppActions(
            openEditor = { r ->
                when (r) {
                    is EditorRequest.EditEvent -> editor.markOpened(EntryType.Event, r.id)
                    is EditorRequest.EditTask -> editor.markOpened(EntryType.Task, r.id)
                    else -> Unit
                }
                request = r
            },
            toggleTask = { task ->
                val done = task.status != app.organi7er.core.model.Status.DONE
                editor.setTaskDone(task.id, done)
                if (done) {
                    scope.launch {
                        snackbar.currentSnackbarData?.dismiss()
                        val r = snackbar.showSnackbar("„${task.title}“ erledigt", "Rückgängig", duration = SnackbarDuration.Short)
                        if (r == SnackbarResult.ActionPerformed) editor.setTaskDone(task.id, false)
                    }
                }
            },
            openNote = { id ->
                editor.markOpened(EntryType.Note, id)
                nav.navigate(NoteDetailRoute(id))
            },
            openTab = { i ->
                nav.navigate(TabRoutes[i]) {
                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            },
            openSettings = { openSettingsPanel() },
            openNotifications = { nav.navigate(NotificationsRoute) { launchSingleTop = true } },
            openSearch = { openSearch() },
            openCatalog = {
                scope.launch { settings.snapTo(0f) }
                nav.navigate(CatalogRoute)
            },
            back = { nav.popBackStack() },
            takePhoto = { id ->
                val (file, uri) = editor.newCameraTarget()
                imageTarget = id
                cameraFile = file
                camera.launch(uri)
            },
            pickImages = { id ->
                imageTarget = id
                gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            showMessage = { msg -> scope.launch { snackbar.showSnackbar(msg) } },
        )
    }

    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val showBar = tabIndex >= 0

    CompositionLocalProvider(LocalAppActions provides actions, LocalShell provides shell) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val screenWidth = maxWidth
            val travel = with(LocalDensity.current) { (screenWidth - SettingsPeek).toPx() }
            // Menü liegt hinten; der Inhalt rutscht darüber nach links weg (nicht verkleinert, nicht abgedunkelt).
            SettingsPanel(settings, closeSettingsPanel)
            if (newLayout && (menu.value > 0f || menu.isRunning)) {
                BackHandler(menu.targetValue > 0f, closeMenu)
                SideMenu(
                    width = screenWidth * 0.82f,
                    tabIndex = tabIndex,
                    profileImage = shell.profileImage,
                    profileName = shell.profileName,
                    isDark = OrganiTheme.colors.isDark,
                    onSelect = { i ->
                        if (i == tabIndex) Unit else actions.openTab(i)
                        closeMenu()
                    },
                    onLayout = { v -> settingsVm.update { it.copy(newLayout = v) }; closeMenu() },
                    onToggleMode = {
                        settingsVm.update { it.copy(themeMode = if (isDarkNow) app.organi7er.core.model.ThemeMode.LIGHT else app.organi7er.core.model.ThemeMode.DARK) }
                    },
                    onSettings = { closeMenu(); openSettingsPanel() },
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = settings.value
                        val m = menu.value
                        translationX = -p * travel + m * screenWidth.toPx() * 0.82f
                        // Rand des Inhalts abgerundet, mit Schatten aufs Menü.
                        shape = if (m > 0f) MenuShape else SettingsShape
                        clip = p > 0f || m > 0f
                        shadowElevation = 24.dp.toPx() * maxOf(p, m)
                    },
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        // Während die Suche aufgeht, tritt die Seite dahinter leicht zurück.
                        .graphicsLayer {
                            val k = searchP.coerceIn(0f, 1f)
                            scaleX = 1f - 0.06f * k
                            scaleY = 1f - 0.06f * k
                            alpha = 1f - 0.5f * k
                        }
                        .hazeSource(contentHaze),
                ) {
                    Box(Modifier.fillMaxSize().aura(glow))
                    // Oben weiter nach unten ziehen → die Suche wächst aus der Pille auf. Mit Widerstand:
                    // der Finger legt etwa das 2,5-Fache der sichtbaren Strecke zurück.
                    val pullTravel = with(LocalDensity.current) { 110.dp.toPx() }
                    // Totwert: die ersten Pixel des Ziehens zählen nicht, damit kein Versehen die Suche öffnet.
                    val pullDeadZone = with(LocalDensity.current) { 28.dp.toPx() }
                    // Gesamte Fingerbewegung der laufenden Geste (unabhängig davon, wer sie verbraucht).
                    // So lässt sich erkennen, ob die Geste eigentlich seitlich war (Wochentage, KW-Leiste, Karten).
                    // [0] Summe |dx|, [1] Summe |dy|, [2] = 1, sobald die Seite in dieser Geste gescrollt hat.
                    // Wer erst hochscrollt und dabei oben ankommt, löst die Suche nicht aus: die Seite rastet oben ein,
                    // erst ein neuer Zug von ganz oben zieht die Suche mit Widerstand auf.
                    val gesture = remember { floatArrayOf(0f, 0f, 0f) }
                    val pullConnection = remember(showBar) {
                        object : NestedScrollConnection {
                            var raw = 0f
                            var passed = false
                            private fun mostlyVertical() = gesture[0] * 1.6f < gesture[1]
                            private fun apply() {
                                searchJob?.cancel()
                                searchP = (((raw - pullDeadZone).coerceAtLeast(0f)) * 0.3f / pullTravel).coerceIn(0f, 1f)
                                val over = searchP >= 0.5f
                                if (over != passed) {
                                    passed = over
                                    haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                }
                            }

                            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                                if (raw > 0f && available.y < 0f) {
                                    val used = maxOf(available.y, -raw)
                                    raw += used
                                    apply()
                                    return Offset(0f, used)
                                }
                                return Offset.Zero
                            }

                            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                                if (consumed.y != 0f) {
                                    gesture[2] = 1f
                                    headerScroll = (headerScroll - consumed.y).coerceAtLeast(0f)
                                }
                                if (showBar && !composerOpen && !searchActive && source == NestedScrollSource.UserInput && available.y > 0f &&
                                    gesture[2] == 0f &&
                                    (raw > 0f || (mostlyVertical() && consumed.y == 0f && gesture[1] > pullDeadZone)) &&
                                    (raw == 0f || mostlyVertical())
                                ) {
                                    raw += available.y
                                    apply()
                                    return Offset(0f, available.y)
                                }
                                return Offset.Zero
                            }

                            override suspend fun onPreFling(available: Velocity): Velocity {
                                if (raw > 0f) {
                                    val open = searchP >= 0.5f
                                    raw = 0f
                                    passed = false
                                    if (open) openSearch() else animateSearch(0f)
                                }
                                return Velocity.Zero
                            }
                        }
                    }
                    Box(
                        Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                    gesture[0] = 0f
                                    gesture[1] = 0f
                                    gesture[2] = 0f
                                    do {
                                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                                        ev.changes.firstOrNull()?.let {
                                            val d = it.positionChange()
                                            gesture[0] += kotlin.math.abs(d.x)
                                            gesture[1] += kotlin.math.abs(d.y)
                                        }
                                    } while (ev.changes.any { it.pressed })
                                }
                            }
                            .nestedScroll(pullConnection),
                    ) {
                    NavHost(
                        navController = nav,
                        startDestination = OverviewRoute,
                        enterTransition = { fadeIn(tween(220)) },
                        exitTransition = { fadeOut(tween(180)) },
                    ) {
                        composable<OverviewRoute> { OverviewScreen() }
                        composable<CalendarRoute> { CalendarScreen() }
                        composable<TasksRoute> { TasksScreen() }
                        composable<NotesRoute> { NotesScreen() }
                        composable<NotificationsRoute>(
                            enterTransition = { slideInVertically(tween(280)) { -it } },
                            popExitTransition = { slideOutVertically(tween(240)) { -it } },
                        ) { NotificationsScreen() }
                        composable<ContactsRoute> { ContactsScreen() }
                        composable<CatalogRoute> { CatalogScreen() }
                        composable<NoteDetailRoute> { NoteDetailScreen(it.toRoute<NoteDetailRoute>().id) }
                    }
                    }
                }

                // Fester Blur-Bereich hinter Status- und Navigationsleiste, ohne Verlauf.
                SystemBarBlur(WindowInsets.statusBars.asPaddingValues().calculateTopPadding(), contentHaze, Modifier.align(Alignment.TopCenter))
                SystemBarBlur(navInset + if (newLayout && showBar) 46.dp else 0.dp, contentHaze, Modifier.align(Alignment.BottomCenter), if (newLayout && showBar) 0.9f else 0.55f)

                // Edge-Picker: Navigation am rechten Rand, liegt im Inhalt und rutscht mit ihm weg.
                // Immer sichtbar, auf allen Reiterseiten. Das Fenster passt sich der Tastatur an (adjustResize),
                // der Picker wandert mit dem Dock nach oben.
                if (showBar && newLayout) {
                    val collapsed by remember { derivedStateOf { headerScroll > 120f } }
                    androidx.compose.runtime.LaunchedEffect(tabIndex) { headerScroll = 0f }
                    NewHeaderBar(
                        title = if (tabIndex in NavTabs.indices) NavTabs[tabIndex].title else "",
                        collapsed = collapsed,
                        profileImage = shell.profileImage,
                        profileName = shell.profileName,
                        onMenu = openMenu,
                        onProfile = openSettingsPanel,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                    // Vom linken Rand nach rechts wischen öffnet das Menü.
                    if (menu.value == 0f && !composerOpen && !searchActive) {
                        Box(
                            Modifier
                                .align(Alignment.CenterStart)
                                // Android lässt höchstens 200 dp Höhe vom System-Zurück-Wisch ausnehmen.
                                .height(200.dp)
                                .width(28.dp)
                                .systemGestureExclusion()
                                .pointerInput(Unit) {
                                    var total = 0f
                                    detectHorizontalDragGestures(onDragStart = { total = 0f }, onDragEnd = { if (total > 40.dp.toPx()) openMenu() }) { _, dx -> total += dx }
                                },
                        )
                    }
                }
                if (showBar && !newLayout) {
                    EdgePicker(
                        // Alle Reiter, der aktive steht in der Mitte.
                        items = Tabs,
                        selected = tabIndex,
                        onSelect = { i -> actions.openTab(i) },
                        onSwipeLeft = openSettingsPanel,
                        // Hängt am Dock: das untere Ende der Kerbe läuft an dessen Oberkante in den Rand aus. Bleibt beim Composer stehen.
                        modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = navInset + DockMinHeight - 8.dp),
                    )
                }

                // Abdunkelung hinter dem aufgeklappten Composer: liegt über Inhalt und Edge-Picker, unter dem Composer.
                val scrim by androidx.compose.animation.core.animateFloatAsState(if (composerOpen) 1f else 0f, tween(220), label = "composerScrim")
                if (scrim > 0f) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.55f * scrim))
                            // Verschluckt jede Berührung (nichts dahinter reagiert); Tippen oder Ziehen klappt den Composer zu.
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown()
                                    down.consume()
                                    var closed = false
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        event.changes.forEach { it.consume() }
                                        val ch = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!closed && (ch.pressed.not() || (ch.position - down.position).getDistance() > viewConfiguration.touchSlop)) {
                                            closed = true
                                            composerClose++
                                        }
                                        if (!ch.pressed) break
                                    }
                                }
                            },
                    )
                }

                if (showBar && newLayout && (tabIndex == 1 || tabIndex == 2)) {
                    val cont by androidx.compose.animation.core.animateFloatAsState(if (composerOpen) 0f else 1f, tween(160), label = "tabContainer")
                    if (cont > 0f) {
                        val ev = tabIndex == 1
                        TabContainer(
                            selected = if (ev) StatusFilters.events else StatusFilters.tasks,
                            onSelect = { if (ev) StatusFilters.events = it else StatusFilters.tasks = it },
                            fill = if (ev) OrganiTheme.colors.typeEvent else OrganiTheme.colors.typeTask,
                            onFill = if (ev) OrganiTheme.colors.onTypeEvent else OrganiTheme.colors.onTypeTask,
                            height = navInset + 44.dp + DockMinHeight - 8.dp + 36.dp,
                            modifier = Modifier.align(Alignment.BottomCenter).graphicsLayer { alpha = cont },
                        )
                    }
                }
                val navRowLift by androidx.compose.animation.core.animateDpAsState(if (newLayout && !composerOpen) 44.dp else 0.dp, tween(220), label = "navRowLift")
                if (showBar && newLayout) {
                    // Weicher Unterbau, darauf die Icon-Leiste; weicht dem aufgeklappten Composer.
                    val rowAlpha by androidx.compose.animation.core.animateFloatAsState(if (composerOpen) 0f else 1f, tween(160), label = "navRowAlpha")
                    if (rowAlpha > 0f) {
                        NavIconRow(
                            tabIndex = tabIndex,
                            onSelect = { actions.openTab(it) },
                            onReselect = { actions.openTab(tabIndex) },
                            onSearch = openSearch,
                            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 2.dp).graphicsLayer { alpha = rowAlpha },
                        )
                    }
                }
                AnimatedVisibility(
                    showBar,
                    Modifier.align(Alignment.BottomCenter).padding(bottom = navRowLift),
                    enter = slideInVertically(tween(240)) { it } + fadeIn(tween(160)),
                    exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(120)),
                ) {
                    CaptureDock(
                        haze = contentHaze,
                        type = dockType,
                        onSave = { e ->
                            editor.quickAdd(e)
                            actions.showMessage("${e.type.shortLabel} gespeichert")
                        },
                        onDetails = { e ->
                            request = when (e.type) {
                                EntryType.Event -> EditorRequest.NewEvent(e.at?.toLocalDate(), e.title, e.rest, e.focused)
                                EntryType.Task -> EditorRequest.NewTask(e.at?.toLocalDate(), e.title, e.rest, e.focused)
                                EntryType.Note -> EditorRequest.NewNote(e.title, e.rest, e.focused)
                            }
                        },
                        onCamera = { request = EditorRequest.NewNote(startCamera = true) },
                        onMessage = actions.showMessage,
                        onExpandedChange = { composerOpen = it },
                        closeSignal = composerClose,
                    )
                }

                SearchOverlay(
                    progress = { searchP },
                    active = searchActive,
                    vm = search,
                    onOpen = { hit ->
                        closeSearch()
                        when (hit.type) {
                            EntryType.Event -> actions.openEditor(EditorRequest.EditEvent(hit.id))
                            EntryType.Task -> actions.openEditor(EditorRequest.EditTask(hit.id))
                            EntryType.Note -> actions.openNote(hit.id)
                        }
                    },
                    onClose = closeSearch,
                    onMessage = actions.showMessage,
                )

                SnackbarHost(
                    snackbar,
                    Modifier.align(Alignment.BottomCenter).padding(bottom = if (showBar) navInset + DockMinHeight + 12.dp else navInset + 16.dp),
                ) { data ->
                    val c = OrganiTheme.colors
                    val actionColor = if (c.isDark) androidx.compose.ui.graphics.Color(0xFF0A0A0B) else c.accent
                    val label = data.visuals.actionLabel
                    Snackbar(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        shape = OrganiShapes.medium,
                        containerColor = if (c.isDark) Primitives.Paper else c.hero,
                        contentColor = if (c.isDark) c.onAccent else c.onHero,
                        actionContentColor = actionColor,
                        action = if (label == null) {
                            null
                        } else {
                            {
                                TextButton(onClick = { data.performAction() }) {
                                    Text(label, style = OrganiTheme.type.buttonSmall, color = actionColor)
                                }
                            }
                        },
                    ) { Text(data.visuals.message, style = OrganiTheme.type.body) }
                }
                if (menu.value > 0f) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = menu.value * 0.45f }
                            .background(Color.Black),
                    )
                    val menuTravel = with(LocalDensity.current) { screenWidth.toPx() * 0.82f }
                    Box(
                        Modifier
                            .fillMaxSize()
                            .draggable(
                                rememberDraggableState { dx -> scope.launch { menu.snapTo((menu.value + dx / menuTravel).coerceIn(0f, 1f)) } },
                                Orientation.Horizontal,
                                onDragStopped = { v -> if (menu.value < 0.7f || v < -1200f) closeMenu() else openMenu() },
                            )
                            .clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null, onClickLabel = "Menü schließen", onClick = closeMenu)
                            .semantics { contentDescription = "Menü schließen" },
                    )
                }
                // Offenes Menü: Inhalt nicht bedienbar; Antippen schließt, Ziehen nach rechts auch.
                if (settings.value > 0f || settings.isRunning) {
                    // Erst wenn das Menü fast ganz offen ist, wird der Inhalt ausgegraut.
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = ((settings.value - 0.88f) / 0.12f).coerceIn(0f, 1f) * 0.5f }
                            .background(Color.Black),
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .draggable(
                                rememberDraggableState { dx -> scope.launch { settings.snapTo((settings.value - dx / travel).coerceIn(0f, 1f)) } },
                                Orientation.Horizontal,
                                onDragStopped = { v -> if (settings.value < 0.7f || v > 1200f) closeSettingsPanel() else openSettingsPanel() },
                            )
                            .clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null, onClickLabel = "Menü schließen", onClick = closeSettingsPanel)
                            .semantics { contentDescription = "Menü schließen" },
                    )
                }
            }
        }

        when (val r = request) {
            null -> Unit
            is EditorRequest.NewEvent, is EditorRequest.EditEvent, is EditorRequest.PlanEvent -> EventSheet(r, editor) { request = null }
            is EditorRequest.NewTask, is EditorRequest.EditTask, is EditorRequest.PlanTask -> TaskSheet(r, editor) { request = null }
            is EditorRequest.NewNote -> NoteSheet(r, editor) { request = null }
        }
    }
}

/** Rechteck, das von der Such-Pille ([SearchAnchor]) auf die ganze Seite aufwächst; die Rundung läuft auf 0. */
private data class ExpandShape(val p: Float, val pill: Rect) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = if (pill.isEmpty) Rect(size.width * 0.35f, 0f, size.width * 0.8f, 120f) else pill
        // Die Pillen-Rundung bleibt lange erhalten und läuft erst am Ende aus.
        val radius = lerp(r.height / 2f, 0f, p * p)
        return Outline.Rounded(
            RoundRect(
                lerp(r.left, 0f, p), lerp(r.top, 0f, p), lerp(r.right, size.width, p), lerp(r.bottom, size.height, p),
                CornerRadius(radius, radius),
            ),
        )
    }
}

/** Die Suche als Ebene: beginnt als Glas-Pille, füllt beim Aufziehen die Seite; Kopf, Treffer und Eingabe blenden gestaffelt ein. */
@Composable
private fun SearchOverlay(
    progress: () -> Float,
    active: Boolean,
    vm: SearchViewModel,
    onOpen: (SearchHit) -> Unit,
    onClose: () -> Unit,
    onMessage: (String) -> Unit,
) {
    val p = progress()
    if (p <= 0.001f) return
    val bg = OrganiTheme.colors.bg
    Box(
        Modifier
            .fillMaxSize()
            .liquidGlass(ExpandShape(p.coerceIn(0f, 1f), SearchAnchor.bounds))
            .background(bg.copy(alpha = (p * 1.6f).coerceIn(0f, 1f)))
            // Nichts darunter bedienbar, solange die Suche offen ist.
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        SearchScreen(vm, active, progress, onOpen, onClose, onMessage)
    }
}

/** Unscharfes, getöntes Band hinter einer Systemleiste: feste Kante, kein Verlauf. */
@Composable
private fun SystemBarBlur(height: Dp, haze: HazeState, modifier: Modifier = Modifier, tint: Float = 0.55f) {
    if (height <= 0.dp) return
    val bg = OrganiTheme.colors.bg
    val style = remember {
        HazeBlurStyle {
            blurRadius(20.dp)
            noiseFactor(0f)
        }
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .hazeBlur(HazeInput.Sources(haze), style)
            .background(bg.copy(alpha = tint)),
    )
}

private val SettingsPeek = 64.dp
private val MenuShape = RoundedCornerShape(36.dp)
private val SettingsShape = RoundedCornerShape(topEnd = 40.dp, bottomEnd = 40.dp)

/**
 * Menü (Profil + Einstellungen) liegt hinter dem Inhalt. Sichtbar ist es rechts von [SettingsPeek],
 * dem Streifen, auf dem der weggeschobene Inhalt liegen bleibt.
 */
@Composable
private fun SettingsPanel(progress: Animatable<Float, AnimationVector1D>, close: () -> Unit) {
    if (progress.value <= 0f && !progress.isRunning) return
    BackHandler(progress.targetValue > 0f, close)
    // Das Menü folgt dem Farbschema der App: hell im hellen, dunkel im dunklen Modus.
    OrganiTheme(darkTheme = OrganiTheme.colors.isDark) {
        Box(Modifier.fillMaxSize().background(OrganiTheme.colors.bg)) {
            SettingsScreen(onBack = close, startInset = SettingsPeek)
        }
    }
}

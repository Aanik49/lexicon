package com.lexicon.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.delay
import androidx.compose.animation.core.tween
import androidx.compose.ui.Modifier
import com.lexicon.app.data.*
import com.lexicon.app.ui.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repo = Repo(applicationContext)
        val prefs = Prefs(applicationContext)
        setContent {
            var theme by remember { mutableIntStateOf(prefs.theme) }
            LexiconTheme(theme) {
                var splash by rememberSaveable { mutableStateOf(true) }
                LaunchedEffect(Unit) { delay(1700); splash = false }
                Box {
                    App(repo, prefs, theme) { theme = it; prefs.theme = it }
                    AnimatedVisibility(splash, exit = fadeOut(tween(350))) { SplashScreen() }
                }
            }
        }
    }
}

@Composable
private fun App(repo: Repo, prefs: Prefs, theme: Int, onTheme: (Int) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    // Detail stack of "subject:<id>" / "entry:<key>"; ArrayList so it survives rotation.
    var stack by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var bookmarks by remember { mutableStateOf(prefs.bookmarks()) }
    var recents by remember { mutableStateOf(prefs.recents()) }
    var best by remember { mutableIntStateOf(prefs.bestQuiz) }
    var notify by remember { mutableStateOf(prefs.notify) }
    val ctx = androidx.compose.ui.platform.LocalContext.current.applicationContext
    var all by remember { mutableStateOf<List<Entry>>(emptyList()) }
    LaunchedEffect(Unit) { all = repo.allEntries() }

    fun push(s: String) { stack = ArrayList(stack + s) }
    fun open(e: Entry) {
        recents = (listOf(e.key) + recents.filter { it != e.key }).take(12).also(prefs::setRecents)
        push("entry:${e.key}")
    }
    fun toggle(e: Entry) {
        bookmarks = (if (e.key in bookmarks) bookmarks - e.key else bookmarks + e.key).also(prefs::setBookmarks)
    }
    BackHandler(stack.isNotEmpty()) { stack = ArrayList(stack.dropLast(1)) }
    BackHandler(stack.isEmpty() && tab != 0) { tab = 0 }

    val top = stack.lastOrNull()
    Scaffold(
        bottomBar = {
            if (top == null) NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                val items = listOf("Home" to Icons.Outlined.Home, "Search" to Icons.Outlined.Search,
                    "Saved" to Icons.Outlined.BookmarkBorder, "Settings" to Icons.Outlined.Settings)
                items.forEachIndexed { i, (label, icon) ->
                    NavigationBarItem(selected = tab == i, onClick = { tab = i },
                        icon = { Icon(icon, label) }, label = { Text(label) })
                }
            }
        }
    ) { pad ->
        Box(Modifier.padding(bottom = pad.calculateBottomPadding()).fillMaxSize()) {
            AnimatedContent(
                targetState = top ?: "tab$tab",
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "nav"
            ) { dest ->
                when {
                    dest.startsWith("subject:") -> SubjectScreen(repo, dest.removePrefix("subject:"),
                        onBack = { stack = ArrayList(stack.dropLast(1)) }, onOpen = ::open)
                    dest.startsWith("entry:") -> EntryScreen(repo, dest.removePrefix("entry:"),
                        bookmarks, onBack = { stack = ArrayList(stack.dropLast(1)) }, onToggle = ::toggle,
                        onNavigate = { k -> recents = (listOf(k) + recents.filter { it != k }).take(12).also(prefs::setRecents); stack = ArrayList(stack.dropLast(1) + "entry:$k") },
                        onSubject = { sid -> stack = ArrayList(stack.dropLast(1) + "subject:$sid") })
                    dest == "tab0" -> HomeScreen(repo, all, recents, onSubject = { push("subject:$it") }, onOpenKey = { push("entry:$it") },
                        onSearch = { tab = 1 }, onSettings = { tab = 3 }, onPractice = { push("quiz") })
                    dest == "quiz" -> QuizScreen(repo, all, best, onBest = { s -> if (s > best) { best = s; prefs.bestQuiz = s } },
                        onBack = { stack = ArrayList(stack.dropLast(1)) })
                    dest == "tab1" -> SearchScreen(repo, all, recents, onOpen = ::open)
                    dest == "tab2" -> SavedScreen(repo, bookmarks, onOpenKey = { push("entry:$it") }, onExplore = { tab = 0 })
                    else -> SettingsScreen(theme, onTheme, notify, onNotify = { on ->
                        notify = on; prefs.notify = on
                        if (on) Reminder.schedule(ctx) else Reminder.cancel(ctx)
                    }, onClear = {
                        bookmarks = emptySet(); recents = emptyList(); prefs.setBookmarks(emptySet()); prefs.setRecents(emptyList())
                    })
                }
            }
        }
    }
}

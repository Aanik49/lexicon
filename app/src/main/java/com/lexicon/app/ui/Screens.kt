package com.lexicon.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lexicon.app.data.Entry
import com.lexicon.app.data.Repo
import com.lexicon.app.data.Subject
import kotlinx.coroutines.launch
import java.util.Locale

private val Card = RoundedCornerShape(20.dp)

@Composable
private fun Title(text: String, sub: String? = null) {
    Column(Modifier.statusBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp)) {
        Text(text, style = MaterialTheme.typography.headlineLarge)
        if (sub != null) Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SearchBox(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value, onChange, modifier.fillMaxWidth().padding(horizontal = 16.dp),
        placeholder = { Text(hint) }, singleLine = true, shape = RoundedCornerShape(28.dp),
        leadingIcon = { Icon(Icons.Outlined.Search, null) },
        trailingIcon = { if (value.isNotEmpty()) IconButton({ onChange("") }) { Icon(Icons.Filled.Close, "Clear") } },
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            unfocusedBorderColor = Color.Transparent, focusedBorderColor = MaterialTheme.colorScheme.primary)
    )
}

@Composable
private fun SubjectChip(s: Subject?) {
    if (s == null) return
    Text(s.name, style = MaterialTheme.typography.labelMedium, color = s.color,
        modifier = Modifier.clip(CircleShape).background(s.color.copy(alpha = .12f)).padding(horizontal = 10.dp, vertical = 3.dp))
}

@Composable
private fun EntryRow(e: Entry, subject: Subject?, showSubject: Boolean, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(e.term, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f, false))
            if (showSubject) SubjectChip(subject)
        }
        Text(e.meaning, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun Empty(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, body: String) {
    Column(Modifier.fillMaxSize().padding(40.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        Icon(icon, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ---------- Home ----------
@Composable
fun HomeScreen(repo: Repo, all: List<Entry>, recents: List<String>, onSubject: (String) -> Unit,
               onOpenKey: (String) -> Unit, onSearch: () -> Unit) {
    val wod = remember(all) { repo.wordOfDay(all) }
    val byKey = remember(all) { all.associateBy { it.key } }
    val counts = remember(all) { all.groupingBy { it.subjectId }.eachCount() }
    LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(span = { GridItemSpan(2) }) {
            Column(Modifier.layout { m, c -> val p = m.measure(c.copy(maxWidth = c.maxWidth + 32.dp.roundToPx(), minWidth = c.maxWidth + 32.dp.roundToPx())); layout(c.maxWidth, p.height) { p.place(-16.dp.roundToPx(), 0) } }) {
                Title("Lexicon", "${repo.subjects.size} subjects" + if (all.isNotEmpty()) " · ${all.size} entries" else "")
                Box {
                    SearchBox("", {}, "Search every dictionary")
                    Box(Modifier.matchParentSize().clickable(onClick = onSearch))
                }
            }
        }
        if (wod != null) item(span = { GridItemSpan(2) }) {
            val s = repo.subjects.first { it.id == wod.subjectId }
            Column(Modifier.fillMaxWidth().clip(Card)
                .background(Brush.linearGradient(listOf(s.color, s.color.copy(alpha = .65f))))
                .clickable { onOpenKey(wod.key) }.padding(20.dp)) {
                Text("WORD OF THE DAY · ${s.name.uppercase()}", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(.85f))
                Text(wod.term, style = MaterialTheme.typography.headlineMedium, color = Color.White, modifier = Modifier.padding(top = 6.dp))
                Text(wod.meaning, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(.92f),
                    maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
            }
        }
        val rec = recents.mapNotNull { byKey[it] }
        if (rec.isNotEmpty()) {
            item(span = { GridItemSpan(2) }) { SectionLabel("Recently viewed") }
            item(span = { GridItemSpan(2) }) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(0.dp)) {
                    items(rec, key = { it.key }) { e ->
                        AssistChip(onClick = { onOpenKey(e.key) }, label = { Text(e.term) })
                    }
                }
            }
        }
        item(span = { GridItemSpan(2) }) { SectionLabel("Dictionaries") }
        items(repo.subjects, key = { it.id }) { s ->
            Column(Modifier.fillMaxWidth().height(124.dp).clip(Card)
                .background(s.color.copy(alpha = .12f)).border(1.dp, s.color.copy(alpha = .25f), Card)
                .clickable { onSubject(s.id) }.padding(16.dp), Arrangement.SpaceBetween) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(s.color), Alignment.Center) {
                    Text(s.name.first().toString(), color = Color.White, fontWeight = FontWeight.Bold)
                }
                Column {
                    Text(s.name, style = MaterialTheme.typography.titleMedium)
                    Text(counts[s.id]?.let { "$it terms" } ?: s.tag, style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(t: String) =
    Text(t, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))

// ---------- Subject list ----------
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SubjectScreen(repo: Repo, id: String, bookmarks: Set<String>, onBack: () -> Unit, onOpen: (Entry) -> Unit) {
    val subject = repo.subjects.first { it.id == id }
    var entries by remember { mutableStateOf<List<Entry>?>(null) }
    var q by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Entry>?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(id) { entries = repo.entries(id) }
    LaunchedEffect(q, entries) {
        val e = entries ?: return@LaunchedEffect
        results = if (q.isBlank()) null else repo.search(q, e, 200)
    }
    val state = rememberLazyListState()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.statusBarsPadding().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Column {
                Text(subject.name, style = MaterialTheme.typography.titleLarge)
                Text(entries?.let { "${it.size} terms" } ?: subject.tag, style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        SearchBox(q, { q = it }, "Search ${subject.name.lowercase()}")
        Spacer(Modifier.height(8.dp))
        val list = entries
        if (list == null) {
            Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        } else if (results != null) {
            if (results!!.isEmpty()) Empty(Icons.Outlined.SearchOff, "No match", "Try a shorter word.")
            else LazyColumn(Modifier.fillMaxSize(), contentPadding = WindowInsets.navigationBars.asPaddingValues()) {
                items(results!!, key = { it.key }) { EntryRow(it, subject, false) { onOpen(it) } }
            }
        } else {
            val groups = remember(list) { list.groupBy { it.letter } }
            val index = remember(groups) {
                var i = 0; groups.keys.associateWith { k -> i.also { i += 1 + groups[k]!!.size } }
            }
            Box(Modifier.fillMaxSize()) {
                LazyColumn(Modifier.fillMaxSize(), state, contentPadding = WindowInsets.navigationBars.asPaddingValues()) {
                    groups.forEach { (l, es) ->
                        stickyHeader(key = "h$l") {
                            Text(l.toString(), style = MaterialTheme.typography.titleMedium, color = subject.color,
                                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 20.dp, vertical = 6.dp))
                        }
                        items(es, key = { it.key }) { e -> EntryRow(e, subject, false) { onOpen(e) } }
                    }
                }
                Column(Modifier.align(Alignment.CenterEnd).padding(end = 2.dp).clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = .85f)).padding(vertical = 4.dp)) {
                    groups.keys.forEach { l ->
                        Text(l.toString(), style = MaterialTheme.typography.labelMedium, color = subject.color,
                            modifier = Modifier.clickable { scope.launch { state.scrollToItem(index[l] ?: 0) } }
                                .padding(horizontal = 7.dp, vertical = 1.dp))
                    }
                }
            }
        }
    }
}

// ---------- Entry detail ----------
@Composable
fun EntryScreen(repo: Repo, key: String, bookmarks: Set<String>, onBack: () -> Unit, onToggle: (Entry) -> Unit) {
    val ctx = LocalContext.current
    var entry by remember { mutableStateOf<Entry?>(null) }
    LaunchedEffect(key) { entry = repo.find(key) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) {
        val t = TextToSpeech(ctx) { st -> if (st == TextToSpeech.SUCCESS) tts?.language = Locale.getDefault() }
        tts = t
        onDispose { t.shutdown() }
    }
    val e = entry ?: return Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
    val s = repo.subjects.first { it.id == e.subjectId }
    val saved = e.key in bookmarks
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(s.color.copy(alpha = .22f), Color.Transparent)))
            .statusBarsPadding().padding(horizontal = 4.dp)) {
            Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Spacer(Modifier.weight(1f))
                IconButton({ tts?.speak(e.term, TextToSpeech.QUEUE_FLUSH, null, "t") }) { Icon(Icons.Outlined.VolumeUp, "Pronounce") }
                IconButton({ onToggle(e) }) {
                    Icon(if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder, "Bookmark",
                        tint = if (saved) s.color else MaterialTheme.colorScheme.onSurface)
                }
            }
            Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                SubjectChip(s)
                Text(e.term, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(top = 12.dp))
            }
        }
        Text(e.meaning, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(20.dp))
        Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton({
                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText(e.term, "${e.term}: ${e.meaning}"))
                Toast.makeText(ctx, "Copied", Toast.LENGTH_SHORT).show()
            }) { Icon(Icons.Outlined.ContentCopy, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Copy") }
            FilledTonalButton({
                val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "${e.term}: ${e.meaning}")
                ctx.startActivity(Intent.createChooser(i, "Share"))
            }) { Icon(Icons.Outlined.Share, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Share") }
        }
        Spacer(Modifier.navigationBarsPadding().height(24.dp))
    }
}

// ---------- Global search ----------
@Composable
fun SearchScreen(repo: Repo, all: List<Entry>, onOpen: (Entry) -> Unit) {
    var q by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Entry>>(emptyList()) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    LaunchedEffect(q, all) { results = repo.search(q, all) }
    val subj = remember { repo.subjects.associateBy { it.id } }
    Column(Modifier.fillMaxSize()) {
        Title("Search")
        SearchBox(q, { q = it }, "Term or meaning", Modifier.focusRequester(focus))
        Spacer(Modifier.height(8.dp))
        when {
            q.isBlank() -> Empty(Icons.Outlined.Search, "Search all dictionaries", "Results appear as you type.")
            results.isEmpty() -> Empty(Icons.Outlined.SearchOff, "No match", "Try a different word.")
            else -> LazyColumn(Modifier.fillMaxSize()) {
                items(results, key = { it.key }) { EntryRow(it, subj[it.subjectId], true) { onOpen(it) } }
            }
        }
    }
}

// ---------- Saved ----------
@Composable
fun SavedScreen(repo: Repo, bookmarks: Set<String>, onOpenKey: (String) -> Unit) {
    var items by remember { mutableStateOf<List<Entry>>(emptyList()) }
    LaunchedEffect(bookmarks) { items = bookmarks.mapNotNull { repo.find(it) }.sortedBy { it.term.lowercase() } }
    val subj = remember { repo.subjects.associateBy { it.id } }
    Column(Modifier.fillMaxSize()) {
        Title("Saved", "${items.size} bookmarked")
        if (items.isEmpty()) Empty(Icons.Outlined.BookmarkBorder, "Nothing saved yet", "Tap the bookmark on any entry.")
        else LazyColumn(Modifier.fillMaxSize()) {
            items(items, key = { it.key }) { EntryRow(it, subj[it.subjectId], true) { onOpenKey(it.key) } }
        }
    }
}

// ---------- Settings ----------
@Composable
fun SettingsScreen(theme: Int, onTheme: (Int) -> Unit, onClear: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Title("Settings")
        Text("Appearance", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 20.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(20.dp)) {
            listOf("System", "Light", "Dark").forEachIndexed { i, l ->
                SegmentedButton(theme == i, { onTheme(i) }, SegmentedButtonDefaults.itemShape(i, 3)) { Text(l) }
            }
        }
        TextButton({ confirm = true }, Modifier.padding(horizontal = 12.dp)) { Text("Clear bookmarks & history") }
        Spacer(Modifier.weight(1f))
        Text("Lexicon 1.0 · works fully offline", style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(20.dp))
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false },
        title = { Text("Clear data?") }, text = { Text("Bookmarks and recently viewed terms will be removed.") },
        confirmButton = { TextButton({ onClear(); confirm = false }) { Text("Clear") } },
        dismissButton = { TextButton({ confirm = false }) { Text("Cancel") } })
}

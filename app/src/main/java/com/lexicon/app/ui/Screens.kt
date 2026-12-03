package com.lexicon.app.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.Toast
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.lexicon.app.data.Entry
import com.lexicon.app.data.Repo
import com.lexicon.app.data.Subject
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private val Round16 = RoundedCornerShape(16.dp)
private val Round20 = RoundedCornerShape(20.dp)

private fun subjectIcon(id: String): ImageVector = when (id) {
    "legal" -> Icons.Outlined.Gavel
    "technical" -> Icons.Outlined.Engineering
    "economic" -> Icons.AutoMirrored.Outlined.TrendingUp
    "biographical" -> Icons.Outlined.Person
    "geographical" -> Icons.Outlined.Public
    "philosophical" -> Icons.Outlined.Lightbulb
    "psychological" -> Icons.Outlined.Psychology
    "historical" -> Icons.Outlined.HistoryEdu
    "musical" -> Icons.Outlined.MusicNote
    "business" -> Icons.Outlined.BusinessCenter
    "literary" -> Icons.AutoMirrored.Outlined.MenuBook
    "sociological" -> Icons.Outlined.Groups
    "educational" -> Icons.Outlined.School
    "environmental" -> Icons.Outlined.Eco
    else -> Icons.Outlined.Campaign
}

@Composable
private fun cardBorder() = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)

@Composable
private fun ScreenTitle(text: String, sub: String? = null) {
    Column(Modifier.statusBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp)) {
        Text(text, style = MaterialTheme.typography.headlineLarge)
        if (sub != null) Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Pill search field; with [onClick] it is a read-only launcher. */
@Composable
private fun PillSearch(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier,
                       onClick: (() -> Unit)? = null, onMic: (() -> Unit)? = null) {
    val cs = MaterialTheme.colorScheme
    Row(modifier.fillMaxWidth().padding(horizontal = 16.dp).height(52.dp).clip(CircleShape)
        .background(cs.surfaceContainerLow).border(cardBorder(), CircleShape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.Search, null, tint = cs.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        if (onClick != null) Text(hint, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
        else {
            BasicTextField(value, onChange, Modifier.weight(1f), singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = cs.onSurface),
                cursorBrush = SolidColor(cs.secondary),
                decorationBox = { inner -> Box { if (value.isEmpty()) Text(hint, color = cs.onSurfaceVariant); inner() } })
            if (value.isNotEmpty()) IconButton({ onChange("") }, Modifier.size(24.dp)) { Icon(Icons.Filled.Close, "Clear") }
            else if (onMic != null) IconButton(onMic, Modifier.size(24.dp)) { Icon(Icons.Outlined.Mic, "Voice search", tint = cs.secondary) }
        }
    }
}

@Composable
private fun SubjectPill(s: Subject?) {
    if (s == null) return
    Text(s.name, style = MaterialTheme.typography.labelMedium, color = s.color,
        modifier = Modifier.clip(CircleShape).background(s.color.copy(alpha = .12f)).padding(horizontal = 10.dp, vertical = 3.dp))
}

@Composable
private fun Highlight(text: String, q: String, style: TextStyle, color: Color) {
    val hi = MaterialTheme.colorScheme.secondary
    val annotated = remember(text, q, hi) {
        buildAnnotatedString {
            val n = q.trim().length
            val i = if (n == 0) -1 else text.indexOf(q.trim(), ignoreCase = true)
            if (i < 0) append(text) else {
                append(text.substring(0, i))
                withStyle(SpanStyle(color = hi, fontWeight = FontWeight.Bold)) { append(text.substring(i, i + n)) }
                append(text.substring(i + n))
            }
        }
    }
    Text(annotated, style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun EntryRow(e: Entry, subject: Subject?, showSubject: Boolean, q: String = "", modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { Highlight(e.term, q, MaterialTheme.typography.titleMedium, MaterialTheme.colorScheme.onSurface) }
            if (showSubject) SubjectPill(subject)
        }
        Text(e.meaning, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun EmptyState(icon: ImageVector, title: String, body: String, action: String? = null, onAction: () -> Unit = {}) {
    Column(Modifier.fillMaxSize().padding(40.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        Box(Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainer), Alignment.Center) {
            Icon(icon, null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp), textAlign = TextAlign.Center)
        if (action != null) FilledTonalButton(onAction, Modifier.padding(top = 16.dp)) { Text(action) }
    }
}

// ---------- Home ----------
@Composable
fun HomeScreen(repo: Repo, all: List<Entry>, recents: List<String>, onSubject: (String) -> Unit,
               onOpenKey: (String) -> Unit, onSearch: () -> Unit, onSettings: () -> Unit, onPractice: () -> Unit) {
    val wod = remember(all) { repo.wordOfDay(all) }
    val byKey = remember(all) { all.associateBy { it.key } }
    val counts = remember(all) { all.groupingBy { it.subjectId }.eachCount() }
    val cs = MaterialTheme.colorScheme
    LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(span = { GridItemSpan(2) }) {
            Row(Modifier.statusBarsPadding().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF3F3D9E)), Alignment.Center) {
                    androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.lexicon.app.R.drawable.ic_fg), null, Modifier.size(52.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Lexicon", style = MaterialTheme.typography.headlineLarge)
                    Text("Your Offline Learning World", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                }
                IconButton(onSettings) { Icon(Icons.Outlined.Settings, "Settings") }
            }
        }
        item(span = { GridItemSpan(2) }) {
            Box(Modifier.bleed16()) { PillSearch("", {}, "Search all dictionaries", onClick = onSearch) }
        }
        item(span = { GridItemSpan(2) }) {
            Row(Modifier.fillMaxWidth().clip(Round20).background(cs.primaryContainer).clickable(onClick = onPractice).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Quiz, null, tint = cs.onPrimaryContainer)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Practice quiz", style = MaterialTheme.typography.titleMedium, color = cs.onPrimaryContainer)
                    Text("10 questions · test what you know", style = MaterialTheme.typography.bodyMedium, color = cs.onPrimaryContainer)
                }
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = cs.onPrimaryContainer)
            }
        }
        if (wod != null) item(span = { GridItemSpan(2) }) {
            val s = repo.subjects.first { it.id == wod.subjectId }
            Column(Modifier.fillMaxWidth().clip(Round20).background(cs.surfaceContainerLow).border(cardBorder(), Round20)
                .clickable { onOpenKey(wod.key) }.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("WORD OF THE DAY", style = MaterialTheme.typography.labelSmall, color = cs.secondary)
                    SubjectPill(s)
                }
                Text(wod.term, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 10.dp))
                Text(wod.meaning, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant,
                    maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
            }
        }
        val rec = recents.mapNotNull { byKey[it] }
        if (rec.isNotEmpty()) {
            item(span = { GridItemSpan(2) }) { SectionHeader("Recently viewed") }
            item(span = { GridItemSpan(2) }) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(rec, key = { it.key }) { e ->
                        SuggestionChip(onClick = { onOpenKey(e.key) }, label = { Text(e.term) }, shape = CircleShape)
                    }
                }
            }
        }
        item(span = { GridItemSpan(2) }) {
            SectionHeader("Dictionaries", if (all.isNotEmpty()) "${repo.subjects.size} subjects · ${all.size} terms" else null)
        }
        items(repo.subjects, key = { it.id }) { s -> SubjectCard(s, counts[s.id]) { onSubject(s.id) } }
    }
}

/** Lets a child that pads itself by 16dp sit flush with the grid's content padding. */
private fun Modifier.bleed16() = this.layout { m, c ->
    val w = c.maxWidth + 32.dp.roundToPx()
    val p = m.measure(c.copy(minWidth = w, maxWidth = w))
    layout(c.maxWidth, p.height) { p.place(-16.dp.roundToPx(), 0) }
}

@Composable
private fun SectionHeader(title: String, trailing: String? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (trailing != null) Text(trailing, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SubjectCard(s: Subject, count: Int?, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .97f else 1f, spring(Spring.DampingRatioMediumBouncy), label = "press")
    Column(Modifier.fillMaxWidth().height(132.dp).scale(scale).clip(Round16)
        .background(MaterialTheme.colorScheme.surfaceContainerLow).border(cardBorder(), Round16)
        .clickable(src, null, onClick = onClick).padding(14.dp), Arrangement.SpaceBetween) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(s.color.copy(alpha = .13f)), Alignment.Center) {
                Icon(subjectIcon(s.id), null, Modifier.size(22.dp), tint = s.color)
            }
            Spacer(Modifier.weight(1f))
            if (count != null) Text("$count", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column {
            Text(s.name, style = MaterialTheme.typography.titleMedium)
            Text(s.tag, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// ---------- Subject list ----------
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SubjectScreen(repo: Repo, id: String, onBack: () -> Unit, onOpen: (Entry) -> Unit) {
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
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(subject.color.copy(alpha = .13f)), Alignment.Center) {
                Icon(subjectIcon(id), null, Modifier.size(20.dp), tint = subject.color)
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(subject.name, style = MaterialTheme.typography.headlineSmall)
                Text(entries?.let { "${it.size} terms" } ?: subject.tag, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        PillSearch(q, { q = it }, "Search ${subject.name.lowercase()}")
        Spacer(Modifier.height(8.dp))
        val list = entries
        val res = results
        if (list == null) Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        else if (res != null) {
            if (res.isEmpty()) EmptyState(Icons.Outlined.SearchOff, "No matches for “$q”", "Try a shorter root word.", "Clear search") { q = "" }
            else LazyColumn(Modifier.fillMaxSize(), contentPadding = WindowInsets.navigationBars.asPaddingValues()) {
                items(res, key = { it.key }) { EntryRow(it, subject, false, q, Modifier.animateItem()) { onOpen(it) } }
            }
        } else {
            val groups = remember(list) { list.groupBy { it.letter } }
            val index = remember(groups) { var i = 0; groups.keys.associateWith { k -> i.also { i += 1 + groups[k]!!.size } } }
            var active by remember { mutableStateOf<Char?>(null) }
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
                    .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = .9f)).padding(vertical = 4.dp)) {
                    groups.keys.forEach { l ->
                        Text(l.toString(), style = MaterialTheme.typography.labelSmall, color = subject.color,
                            modifier = Modifier.clickable { active = l; scope.launch { state.scrollToItem(index[l] ?: 0) } }
                                .padding(horizontal = 8.dp, vertical = 1.dp))
                    }
                }
                active?.let { l ->
                    LaunchedEffect(l) { delay(700); active = null }
                    Box(Modifier.align(Alignment.Center).size(64.dp).clip(CircleShape).background(subject.color), Alignment.Center) {
                        Text(l.toString(), style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    }
                }
            }
        }
    }
}

// ---------- Entry detail ----------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EntryScreen(repo: Repo, key: String, bookmarks: Set<String>, onBack: () -> Unit, onToggle: (Entry) -> Unit,
                onNavigate: (String) -> Unit, onSubject: (String) -> Unit) {
    val ctx = LocalContext.current
    var entry by remember { mutableStateOf<Entry?>(null) }
    var siblings by remember { mutableStateOf<List<Entry>>(emptyList()) }
    LaunchedEffect(key) {
        val e = repo.find(key); entry = e
        if (e != null) siblings = repo.entries(e.subjectId)
    }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) {
        val t = TextToSpeech(ctx) { }
        tts = t
        onDispose { t.shutdown() }
    }
    val e = entry ?: return Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
    val s = repo.subjects.first { it.id == e.subjectId }
    val cs = MaterialTheme.colorScheme
    val saved = e.key in bookmarks
    val pop by animateFloatAsState(if (saved) 1.15f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "pop")
    val idx = siblings.indexOfFirst { it.term == e.term }
    val related = if (idx >= 0) siblings.subList(maxOf(0, idx - 3), minOf(siblings.size, idx + 4)).filter { it.term != e.term } else emptyList()
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Row(Modifier.statusBarsPadding().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Spacer(Modifier.weight(1f))
                IconButton({ onToggle(e) }) {
                    Icon(if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder, "Bookmark",
                        Modifier.scale(pop), tint = if (saved) cs.secondary else cs.onSurface)
                }
            }
            Column(Modifier.padding(horizontal = 20.dp)) {
                Box(Modifier.clip(CircleShape).clickable { onSubject(s.id) }) { SubjectPill(s) }
                Text(e.term, style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = 12.dp))
                if (e.phonetic.isNotEmpty()) Text("/${e.phonetic.trim('/')}/", style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
            }
            Row(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ActionButton(Icons.Outlined.VolumeUp, "Listen") { tts?.speak(e.term, TextToSpeech.QUEUE_FLUSH, null, "t") }
                ActionButton(Icons.Outlined.ContentCopy, "Copy") {
                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText(e.term, "${e.term}: ${e.meaning}"))
                    Toast.makeText(ctx, "Copied", Toast.LENGTH_SHORT).show()
                }
                ActionButton(Icons.Outlined.Share, "Share") {
                    val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "${e.term}: ${e.meaning}")
                    ctx.startActivity(Intent.createChooser(i, "Share"))
                }
            }
            HorizontalDivider(color = cs.outlineVariant)
            Text("DEFINITION", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant,
                modifier = Modifier.padding(start = 20.dp, top = 20.dp))
            Row(Modifier.padding(20.dp).height(IntrinsicSize.Min)) {
                Box(Modifier.width(3.dp).fillMaxHeight().clip(CircleShape).background(s.color))
                Text(e.meaning, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 14.dp))
            }
            if (e.example.isNotEmpty()) {
                Text("EXAMPLE", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(start = 20.dp))
                Text("“${e.example}”", style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp))
            }
            if (related.isNotEmpty()) {
                Text("NEARBY TERMS", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 8.dp))
                FlowRow(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    related.forEach { r -> SuggestionChip(onClick = { onNavigate(r.key) }, label = { Text(r.term) }, shape = CircleShape) }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        if (idx >= 0) {
            HorizontalDivider(color = cs.outlineVariant)
            Row(Modifier.fillMaxWidth().background(cs.surfaceContainerLow).navigationBarsPadding().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                TextButton({ siblings.getOrNull(idx - 1)?.let { onNavigate(it.key) } }, enabled = idx > 0) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Previous")
                }
                Spacer(Modifier.weight(1f))
                Text("${idx + 1} / ${siblings.size}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                TextButton({ siblings.getOrNull(idx + 1)?.let { onNavigate(it.key) } }, enabled = idx < siblings.size - 1) {
                    Text("Next"); Spacer(Modifier.width(6.dp)); Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun ActionButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    TextButton(onClick) { Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(label) }
}

// ---------- Global search ----------
@Composable
fun SearchScreen(repo: Repo, all: List<Entry>, recents: List<String>, onOpen: (Entry) -> Unit) {
    var q by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf<String?>(null) }
    var results by remember { mutableStateOf<List<Entry>>(emptyList()) }
    val focus = remember { FocusRequester() }
    val ctx = LocalContext.current
    // System speech dialog: needs no RECORD_AUDIO permission.
    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { q = it }
    }
    val startVoice = {
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_PROMPT, "Say a term")
        try { voice.launch(i) } catch (_: ActivityNotFoundException) {
            Toast.makeText(ctx, "No speech recognizer on this device", Toast.LENGTH_SHORT).show()
        }
    }
    LaunchedEffect(Unit) { focus.requestFocus() }
    LaunchedEffect(q, all, filter) { results = repo.search(q, if (filter == null) all else all.filter { it.subjectId == filter }) }
    val subj = remember { repo.subjects.associateBy { it.id } }
    val byKey = remember(all) { all.associateBy { it.key } }
    Column(Modifier.fillMaxSize()) {
        ScreenTitle("Search")
        PillSearch(q, { q = it }, "Term or meaning", Modifier.focusRequester(focus), onMic = startVoice)
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { FilterChip(filter == null, { filter = null }, { Text("All") }, shape = CircleShape) }
            items(repo.subjects, key = { it.id }) { s ->
                FilterChip(filter == s.id, { filter = if (filter == s.id) null else s.id }, { Text(s.name) }, shape = CircleShape)
            }
        }
        when {
            q.isBlank() -> {
                val rec = recents.mapNotNull { byKey[it] }
                if (rec.isEmpty()) EmptyState(Icons.Outlined.Search, "Search every dictionary", "Results appear as you type.")
                else Column {
                    Text("RECENT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
                    LazyColumn { items(rec, key = { it.key }) { EntryRow(it, subj[it.subjectId], true) { onOpen(it) } } }
                }
            }
            results.isEmpty() -> EmptyState(Icons.Outlined.SearchOff, "No matches for “$q”",
                "Try a shorter root word or switch the subject filter to All.",
                if (filter != null) "Clear filter" else null) { filter = null }
            else -> LazyColumn(Modifier.fillMaxSize()) {
                items(results, key = { it.key }) { EntryRow(it, subj[it.subjectId], true, q, Modifier.animateItem()) { onOpen(it) } }
            }
        }
    }
}

// ---------- Saved ----------
@Composable
fun SavedScreen(repo: Repo, bookmarks: Set<String>, onOpenKey: (String) -> Unit, onExplore: () -> Unit) {
    var items by remember { mutableStateOf<List<Entry>>(emptyList()) }
    LaunchedEffect(bookmarks) { items = bookmarks.mapNotNull { repo.find(it) }.sortedBy { it.term.lowercase() } }
    val subj = remember { repo.subjects.associateBy { it.id } }
    Column(Modifier.fillMaxSize()) {
        ScreenTitle("Saved", "${items.size} bookmarked")
        if (items.isEmpty()) EmptyState(Icons.Outlined.BookmarkBorder, "No saved terms yet",
            "Tap the bookmark icon on any entry to build your personal glossary.", "Explore dictionaries", onExplore)
        else LazyColumn(Modifier.fillMaxSize()) {
            items(items, key = { it.key }) { EntryRow(it, subj[it.subjectId], true, "", Modifier.animateItem()) { onOpenKey(it.key) } }
        }
    }
}

// ---------- Practice quiz ----------
private class Question(val answer: Entry, val options: List<Entry>)

private fun makeQuiz(pool: List<Entry>, n: Int = 10): List<Question> {
    if (pool.size < 4) return emptyList()
    return pool.shuffled().take(n).map { a ->
        Question(a, (pool.filter { it.key != a.key }.shuffled().take(3) + a).shuffled())
    }
}

/** 10 questions: show a meaning, pick the matching term from 4. */
@Composable
fun QuizScreen(repo: Repo, all: List<Entry>, best: Int, onBest: (Int) -> Unit, onBack: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    var filter by rememberSaveable { mutableStateOf<String?>(null) }
    var round by remember { mutableIntStateOf(0) }
    val quiz = remember(all, filter, round) { makeQuiz(if (filter == null) all else all.filter { it.subjectId == filter }) }
    var idx by remember(quiz) { mutableIntStateOf(0) }
    var picked by remember(quiz) { mutableStateOf<Entry?>(null) }
    var score by remember(quiz) { mutableIntStateOf(0) }
    val done = quiz.isNotEmpty() && idx >= quiz.size
    LaunchedEffect(done) { if (done) onBest(score) }
    val good = Color(0xFF2E7D32); val bad = Color(0xFFC62828)
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.statusBarsPadding().padding(start = 4.dp, end = 20.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text("Practice", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            Text("Best $best/10", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { FilterChip(filter == null, { filter = null }, { Text("All") }, shape = CircleShape) }
            items(repo.subjects, key = { it.id }) { s ->
                FilterChip(filter == s.id, { filter = if (filter == s.id) null else s.id }, { Text(s.name) }, shape = CircleShape)
            }
        }
        when {
            quiz.isEmpty() -> EmptyState(Icons.Outlined.Quiz, "Getting questions ready", "One moment.")
            done -> Column(Modifier.fillMaxSize().padding(32.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                Text("$score / ${quiz.size}", style = MaterialTheme.typography.displayMedium)
                Text(when { score >= 9 -> "Outstanding"; score >= 6 -> "Well done"; else -> "Keep practising" },
                    style = MaterialTheme.typography.titleMedium, color = cs.secondary, modifier = Modifier.padding(top = 4.dp))
                Button({ round++ }, Modifier.padding(top = 24.dp)) { Text("Play again") }
            }
            else -> {
                val q = quiz[idx]
                Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LinearProgressIndicator(progress = { idx / quiz.size.toFloat() }, Modifier.fillMaxWidth())
                    Text("Question ${idx + 1} of ${quiz.size}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    Column(Modifier.fillMaxWidth().clip(Round20).background(cs.surfaceContainerLow).border(cardBorder(), Round20).padding(20.dp)) {
                        Text("WHICH TERM MEANS", style = MaterialTheme.typography.labelSmall, color = cs.secondary)
                        Text(q.answer.meaning, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 8.dp))
                    }
                    q.options.forEach { o ->
                        val p = picked
                        val color = when {
                            p == null -> cs.outlineVariant
                            o.key == q.answer.key -> good
                            o.key == p.key -> bad
                            else -> cs.outlineVariant
                        }
                        Text(o.term, style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.fillMaxWidth().clip(Round16).background(color.copy(alpha = if (color == cs.outlineVariant) 0f else .12f))
                                .border(BorderStroke(if (color == cs.outlineVariant) 1.dp else 2.dp, color), Round16)
                                .clickable(enabled = p == null) { picked = o; if (o.key == q.answer.key) score++ }
                                .padding(16.dp))
                    }
                    if (picked != null) Button({ idx++; picked = null }, Modifier.align(Alignment.End)) {
                        Text(if (idx == quiz.size - 1) "See result" else "Next")
                    }
                }
            }
        }
    }
}

// ---------- Settings ----------
@Composable
fun SettingsScreen(theme: Int, onTheme: (Int) -> Unit, notify: Boolean, onNotify: (Boolean) -> Unit, onClear: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onNotify(it) }
    val toggleNotify = { on: Boolean ->
        val needsAsk = on && Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsAsk) ask.launch(Manifest.permission.POST_NOTIFICATIONS) else onNotify(on)
    }
    Column(Modifier.fillMaxSize()) {
        ScreenTitle("Settings")
        Text("APPEARANCE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(20.dp)) {
            listOf("System", "Light", "Dark").forEachIndexed { i, l ->
                SegmentedButton(theme == i, { onTheme(i) }, SegmentedButtonDefaults.itemShape(i, 3)) { Text(l) }
            }
        }
        Text("REMINDERS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Daily Word of the Day", style = MaterialTheme.typography.titleMedium)
                Text("Notification every morning at 9:00", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(notify, toggleNotify)
        }
        TextButton({ confirm = true }, Modifier.padding(horizontal = 12.dp)) { Text("Clear bookmarks & history") }
        Spacer(Modifier.weight(1f))
        Text("Lexicon 1.0 · works fully offline", style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(20.dp))
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false },
        title = { Text("Clear data?") }, text = { Text("Bookmarks and recently viewed terms will be removed.") },
        confirmButton = { TextButton({ onClear(); confirm = false }) { Text("Clear") } },
        dismissButton = { TextButton({ confirm = false }) { Text("Cancel") } })
}

// ---------- Splash ----------
/** Light intro: icon scales in, name rises, subtitle fades. ~1s, then caller fades it out. */
@Composable
fun SplashScreen() {
    val icon = remember { androidx.compose.animation.core.Animatable(0f) }
    val name = remember { androidx.compose.animation.core.Animatable(0f) }
    val sub = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { icon.animateTo(1f, androidx.compose.animation.core.tween(600, easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
        delay(250); launch { name.animateTo(1f, androidx.compose.animation.core.tween(450)) }
        delay(200); sub.animateTo(1f, androidx.compose.animation.core.tween(400))
    }
    Column(Modifier.fillMaxSize().background(Color(0xFF3F3D9E)), Arrangement.Center, Alignment.CenterHorizontally) {
        androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.lexicon.app.R.drawable.ic_fg), null,
            Modifier.size(144.dp).graphicsLayer { val v = .8f + .2f * icon.value; scaleX = v; scaleY = v; alpha = icon.value })
        Text("Lexicon", style = MaterialTheme.typography.headlineLarge, color = Color.White,
            modifier = Modifier.graphicsLayer { alpha = name.value; translationY = (1f - name.value) * 24f })
        Text("Your Offline Learning World", style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = .75f), modifier = Modifier.padding(top = 6.dp).graphicsLayer { alpha = sub.value })
    }
}

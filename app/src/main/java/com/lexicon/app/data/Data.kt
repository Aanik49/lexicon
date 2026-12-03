package com.lexicon.app.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.Calendar

data class Subject(val id: String, val name: String, val tag: String, val color: Color)
data class Entry(val subjectId: String, val term: String, val meaning: String,
                 val phonetic: String = "", val example: String = "") {
    val key get() = "$subjectId|$term"
    val letter: Char get() = term.firstOrNull { it.isLetter() }?.uppercaseChar() ?: '#'
}

class Repo(private val ctx: Context) {
    val subjects: List<Subject> = parseSubjects(read("subjects.json"))
    private val cache = HashMap<String, List<Entry>>()
    private var all: List<Entry>? = null

    private fun read(name: String) = ctx.assets.open(name).bufferedReader().use { it.readText() }

    private fun parseSubjects(json: String): List<Subject> {
        val a = JSONArray(json)
        return List(a.length()) {
            val o = a.getJSONObject(it)
            Subject(o.getString("id"), o.getString("name"), o.getString("tag"),
                Color(android.graphics.Color.parseColor(o.getString("color"))))
        }
    }

    suspend fun entries(id: String): List<Entry> = withContext(Dispatchers.IO) {
        synchronized(cache) { cache[id] }?.let { return@withContext it }
        val a = JSONArray(read("$id.json"))
        val list = List(a.length()) {
            val o = a.getJSONObject(it)
            Entry(id, o.getString("term"), o.getString("meaning"), o.optString("phonetic"), o.optString("example"))
        }.sortedBy { it.term.lowercase() }
        synchronized(cache) { cache[id] = list }
        list
    }

    suspend fun allEntries(): List<Entry> = all ?: withContext(Dispatchers.IO) {
        subjects.flatMap { runCatching { entries(it.id) }.getOrDefault(emptyList()) }.also { all = it }
    }

    suspend fun find(key: String): Entry? {
        val (sid, term) = key.split("|", limit = 2).let { it[0] to it.getOrElse(1) { "" } }
        return entries(sid).firstOrNull { it.term == term }
    }

    suspend fun search(q: String, pool: List<Entry>, limit: Int = 80): List<Entry> = withContext(Dispatchers.Default) {
        val s = q.trim().lowercase()
        if (s.isEmpty()) return@withContext emptyList()
        val starts = ArrayList<Entry>(); val inTerm = ArrayList<Entry>(); val inMeaning = ArrayList<Entry>()
        for (e in pool) {
            val t = e.term.lowercase()
            when {
                t.startsWith(s) -> starts.add(e)
                t.contains(s) -> inTerm.add(e)
                e.meaning.lowercase().contains(s) -> inMeaning.add(e)
            }
        }
        (starts + inTerm + inMeaning).take(limit)
    }

    fun wordOfDay(pool: List<Entry>): Entry? {
        if (pool.isEmpty()) return null
        val c = Calendar.getInstance()
        return pool[(c.get(Calendar.YEAR) * 366 + c.get(Calendar.DAY_OF_YEAR)) * 7919 % pool.size]
    }
}

class Prefs(ctx: Context) {
    private val p = ctx.getSharedPreferences("lexicon", Context.MODE_PRIVATE)
    fun bookmarks(): Set<String> = p.getStringSet("bm", emptySet()) ?: emptySet()
    fun setBookmarks(s: Set<String>) = p.edit().putStringSet("bm", s).apply()
    fun recents(): List<String> = p.getString("recent", "")!!.split("\n").filter { it.isNotEmpty() }
    fun setRecents(l: List<String>) = p.edit().putString("recent", l.joinToString("\n")).apply()
    var notify: Boolean
        get() = p.getBoolean("notify", false)
        set(v) = p.edit().putBoolean("notify", v).apply()
    var bestQuiz: Int
        get() = p.getInt("bestQuiz", 0)
        set(v) = p.edit().putInt("bestQuiz", v).apply()
    var theme: Int
        get() = p.getInt("theme", 0)
        set(v) = p.edit().putInt("theme", v).apply()
}

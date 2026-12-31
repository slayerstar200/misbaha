package com.misbaha.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

private class BukhariBook(val id: Int, val name: String, val count: Int)

/** سطر العرض: عنوان باب (number == null) أو حديث. */
private class BukhariRow(val number: String?, val text: String)

private fun readJson(ctx: Context, name: String) =
    JSONArray(ctx.assets.open("bukhari/$name").bufferedReader().use { it.readText() })

private fun loadBooks(ctx: Context): List<BukhariBook> {
    val a = readJson(ctx, "books.json")
    return List(a.length()) { i ->
        val b = a.getJSONArray(i)
        BukhariBook(b.getInt(0), b.getString(1), b.getInt(2))
    }
}

private fun loadBook(ctx: Context, id: Int): List<BukhariRow> {
    val chapters = readJson(ctx, "$id.json")
    val rows = ArrayList<BukhariRow>()
    for (i in 0 until chapters.length()) {
        val c = chapters.getJSONObject(i)
        rows.add(BukhariRow(null, c.getString("n")))
        val h = c.getJSONArray("h")
        for (j in 0 until h.length()) {
            val x = h.getJSONArray(j)
            rows.add(BukhariRow(x.getString(0), x.getString(1)))
        }
    }
    return rows
}

/** صحيح البخاري: قائمة الكتب ثم أبواب وأحاديث الكتاب المختار. يعمل بلا إنترنت. */
@Composable
fun BukhariDialog(onClose: () -> Unit) {
    val ctx = LocalContext.current
    var open by remember { mutableStateOf<BukhariBook?>(null) }
    val books by produceState(emptyList<BukhariBook>()) {
        value = withContext(Dispatchers.IO) { runCatching { loadBooks(ctx) }.getOrDefault(emptyList()) }
    }
    val bookList = rememberLazyListState()
    val back: () -> Unit = { if (open != null) { open = null } else { onClose() } }
    Dialog(onDismissRequest = back, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(HomeNight)) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("رجوع", Modifier.clickable { back() }.padding(8.dp), color = Gold, fontSize = 15.sp)
                Text(open?.name ?: "صحيح البخاري", Modifier.weight(1f), color = MushafText, fontSize = 19.sp,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Spacer(Modifier.width(48.dp))
            }
            val book = open
            if (book == null) {
                LazyColumn(Modifier.weight(1f).padding(horizontal = 14.dp), state = bookList,
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(books) { i, b ->
                        Row(Modifier.fillMaxWidth().background(HomeCard).clickable { open = b }.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("${i + 1}. ${b.name}", Modifier.weight(1f), color = MushafText, fontSize = 17.sp)
                            Text("${b.count}", color = MushafMuted, fontSize = 13.sp)
                        }
                    }
                }
            } else key(book.id) {
                val rows by produceState<List<BukhariRow>?>(null) {
                    value = withContext(Dispatchers.IO) { runCatching { loadBook(ctx, book.id) }.getOrDefault(emptyList()) }
                }
                LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(rows.orEmpty()) { _, r ->
                        if (r.number == null) Text(r.text, Modifier.fillMaxWidth().padding(top = 8.dp), color = Gold,
                            fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        else Column(Modifier.fillMaxWidth().background(HomeCard).padding(14.dp)) {
                            Text("حديث ${r.number}", color = MushafMuted, fontSize = 12.sp)
                            Text(r.text, color = MushafText, fontSize = 18.sp, lineHeight = 30.sp)
                        }
                    }
                }
            }
        }
    }
}

package id.assifa.perpus

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.util.Locale

private val Ink = Color(0xFF171222)
private val Panel = Color(0xFF251B35)
private val Accent = Color(0xFFB78CFF)
private val MainText = Color(0xFFF8F4FF)
private val Muted = Color(0xFFC9BED8)
private val Categories = listOf("Anatomi", "Fisiologi", "Patologi", "Massage", "Shiatsu", "Meridian", "Refleksi")

data class SourceDoc(val name: String, val category: String, val text: String, val file: File, val relativePath: String = name, val chapter: String = "")
data class Evidence(val doc: SourceDoc, val excerpt: String, val score: Int)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Ink, surface = Panel, primary = Accent,
                onBackground = MainText, onSurface = MainText, onPrimary = Ink
            )) { Surface(Modifier.fillMaxSize(), color = Ink) { PerpusAssifaApp() } }
        }
    }
}

private fun categoryFor(name: String, text: String): String {
    val s = (name + " " + text.take(1500)).lowercase(Locale.ROOT)
    return when {
        listOf("patologi", "penyakit", "cedera", "kelainan", "klinis").any { it in s } -> "Patologi"
        listOf("fisiologi", "hormon", "metabolisme", "sistem saraf").any { it in s } -> "Fisiologi"
        listOf("shiatsu", "tsubo").any { it in s } -> "Shiatsu"
        listOf("meridian", "akupresur", "qi").any { it in s } -> "Meridian"
        listOf("refleksi", "reflexology").any { it in s } -> "Refleksi"
        listOf("massage", "pijat", "sport massage").any { it in s } -> "Massage"
        else -> "Anatomi"
    }
}

private fun copyAssetTree(context: Context, assetPath: String, target: File) {
    val children = context.assets.list(assetPath).orEmpty()
    if (children.isNotEmpty()) {
        if (!target.exists()) target.mkdirs()
        children.forEach { child -> copyAssetTree(context, "$assetPath/$child", File(target, child)) }
    } else {
        if (!target.exists()) {
            target.parentFile?.mkdirs()
            runCatching {
                context.assets.open(assetPath).use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
            }
        }
    }
}

private fun ensureBundledDocs(context: Context) {
    val folder = File(context.filesDir, "library").apply { mkdirs() }
    copyAssetTree(context, "library", folder)
}

private fun categoryFromPath(relative: String, name: String, text: String): String {
    val first = relative.substringBefore('/').lowercase(Locale.ROOT)
    val known = mapOf(
        "01 anatomi" to "Anatomi", "anatomi" to "Anatomi",
        "02 fisiologi" to "Fisiologi", "fisiologi" to "Fisiologi",
        "03 patologi" to "Patologi", "patologi" to "Patologi",
        "04 massage" to "Massage", "massage" to "Massage",
        "05 shiatsu" to "Shiatsu", "shiatsu" to "Shiatsu",
        "06 meridian" to "Meridian", "meridian" to "Meridian",
        "07 refleksi" to "Refleksi", "refleksi" to "Refleksi"
    )
    return known[first] ?: categoryFor(name, text)
}

private fun loadDocs(context: Context): List<SourceDoc> {
    val root = File(context.filesDir, "library")
    if (!root.exists()) return emptyList()
    return root.walkTopDown()
        .filter { it.isFile && it.extension.equals("txt", true) }
        .mapNotNull { file ->
            val body = runCatching { file.readText(Charsets.UTF_8) }.getOrDefault("")
            val relative = file.relativeTo(root).invariantSeparatorsPath
            val parent = file.parentFile?.relativeTo(root)?.invariantSeparatorsPath.orEmpty()
            val category = categoryFromPath(relative, file.name, body)
            val chapter = parent.substringAfter('/', "").replace('/', ' ').replace('_', ' ')
            SourceDoc(file.nameWithoutExtension.replace('_', ' '), category, body, file, relative, chapter)
        }
        .sortedWith(compareBy<SourceDoc> { it.category }.thenBy { it.relativePath.lowercase(Locale.ROOT) })
        .toList()
}
private fun importText(context: Context, uri: Uri): String {
    val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: "Materi.txt"
    val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        ?: error("Berkas tidak dapat dibaca")
    require(raw.isNotBlank()) { "Berkas kosong." }
    val folder = File(context.filesDir, "library").apply { mkdirs() }
    val safe = name.replace(Regex("[^A-Za-z0-9._-]"), "_").let { if (it.endsWith(".txt", true)) it else "$it.txt" }
    var target = File(folder, safe)
    var n = 2
    while (target.exists()) { target = File(folder, "${safe.substringBeforeLast(".txt")}_$n.txt"); n++ }
    target.writeText(raw, Charsets.UTF_8)
    return target.name
}

private fun terms(text: String): List<String> =
    Regex("[\\p{L}\\p{N}]{3,}").findAll(text.lowercase(Locale.ROOT)).map { it.value }.distinct().toList()

private fun findEvidence(query: String, docs: List<SourceDoc>): List<Evidence> {
    val q = terms(query).toSet()
    if (q.isEmpty()) return emptyList()
    return docs.mapNotNull { doc ->
        val body = doc.text
        val words = terms(body).toSet()
        val score = q.count { it in words }
        if (score == 0) null else {
            val lower = body.lowercase(Locale.ROOT)
            val first = q.map { lower.indexOf(it) }.filter { it >= 0 }.minOrNull() ?: 0
            val start = (first - 240).coerceAtLeast(0)
            val end = (first + 650).coerceAtMost(body.length)
            Evidence(doc, body.substring(start, end).replace(Regex("\\s+"), " ").trim(), score)
        }
    }.sortedWith(compareByDescending<Evidence> { it.score }.thenBy { it.doc.name }).take(5)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PerpusAssifaApp() {
    val context = LocalContext.current
    ensureBundledDocs(context)
    var docs by remember { mutableStateOf(loadDocs(context)) }
    val pager = rememberPagerState(pageCount = { 2 })
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val result = runCatching { importText(context, uri) }
            docs = loadDocs(context)
            result.onFailure { errorMessage = it.message ?: "Gagal mengimpor berkas." }
            result.onSuccess { errorMessage = "Materi berhasil ditambahkan: $it" }
        }
    }
    Column(Modifier.fillMaxSize().background(Ink)) {
        Text("PERPUS ASSIFA", Modifier.padding(start = 22.dp, top = 22.dp, bottom = 10.dp),
            color = MainText, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        HorizontalPager(state = pager, modifier = Modifier.weight(1f), beyondViewportPageCount = 1) { page ->
            if (page == 0) DiagnosisPage(docs) else LibraryPage(docs, onImport = { picker.launch(arrayOf("text/plain")) })
        }
        Text("Geser ke kiri: Perpustakaan. Geser ke kanan: Analisis.",
            Modifier.fillMaxWidth().padding(12.dp), color = Muted, fontSize = 13.sp)
    }
}

private var errorMessage by mutableStateOf<String?>(null)

@Composable
private fun DiagnosisPage(docs: List<SourceDoc>) {
    var complaint by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Evidence>?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Analisis keluhan", color = MainText, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text("Masukkan keluhan dan lokasi tubuh. Aplikasi mencari kecocokan pada materi teks yang tersimpan di perangkat. Analisis ini untuk pembelajaran, bukan diagnosis medis.", color = Muted, fontSize = 15.sp)
        OutlinedTextField(value = complaint, onValueChange = { complaint = it; results = null },
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Kolom keluhan pasien" },
            label = { Text("Keluhan pasien") }, placeholder = { Text("Contoh: nyeri bahu saat mengangkat lengan") }, minLines = 3)
        Button(onClick = { results = findEvidence(complaint, docs) }, enabled = complaint.isNotBlank(),
            modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Search, contentDescription = null); Spacer(Modifier.width(8.dp)); Text("Cari bukti dalam buku")
        }
        if (docs.isEmpty()) {
            InfoCard("Perpustakaan masih kosong", "Impor berkas .TXT melalui halaman Perpustakaan. Untuk PDF, salin atau ekspor teksnya menjadi .TXT terlebih dahulu. Pencarian berjalan sepenuhnya di perangkat.")
        }
        results?.let { found ->
            if (found.isEmpty()) InfoCard("Belum ditemukan kecocokan", "Tidak ada istilah keluhan yang cocok dengan materi tersimpan. Coba gunakan istilah anatomi atau nama bagian tubuh. Sistem tidak akan mengarang kesimpulan tanpa sumber.")
            else {
                InfoCard("Ringkasan hasil pencarian", "Ditemukan ${found.size} bagian materi yang memiliki istilah terkait. Ini adalah kecocokan kata, bukan penetapan diagnosis atau bukti bahwa kondisi pasien pasti sama.")
                found.forEachIndexed { i, item ->
                    InfoCard("Sumber ${i + 1}: ${item.doc.name}", "Kategori: ${item.doc.category}. Kecocokan istilah: ${item.score}.\n\n${item.excerpt}")
                }
            }
        }
        InfoCard("Batas keselamatan", "Jangan gunakan hasil ini untuk menetapkan diagnosis, menentukan titik terapi, atau melakukan manipulasi. Hentikan tindakan dan rujuk ke tenaga medis bila ada kelemahan mendadak, baal progresif, nyeri dada, sesak, demam tinggi, trauma berat, atau gangguan berkemih/buang air besar.")
        errorMessage?.let { InfoCard("Informasi", it) }
    }
}

@Composable
private fun LibraryPage(docs: List<SourceDoc>, onImport: () -> Unit) {
    var selected by remember { mutableStateOf("Semua") }
    var query by remember { mutableStateOf("") }
    var opened by remember { mutableStateOf<SourceDoc?>(null) }
    if (opened != null) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = { opened = null }) { Text("Kembali ke daftar materi") }
            Text(opened!!.name, color = MainText, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text("Kategori: ${opened!!.category}" + if (opened!!.chapter.isNotBlank()) " • Bab: ${opened!!.chapter}" else "", color = Accent, fontSize = 14.sp)
            Text(opened!!.text, color = MainText, fontSize = 16.sp, lineHeight = 25.sp,
                modifier = Modifier.semantics { contentDescription = "Isi materi ${opened!!.name}" })
        }
        return
    }
    val visible = docs.filter { (selected == "Semua" || it.category == selected) &&
        (query.isBlank() || it.name.contains(query, true) || it.text.contains(query, true)) }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Book, contentDescription = "Ikon perpustakaan", tint = Accent)
            Spacer(Modifier.width(10.dp))
            Text("Perpustakaan", color = MainText, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        }
        Button(onClick = onImport, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Add, contentDescription = null); Spacer(Modifier.width(8.dp)); Text("Impor materi TXT")
        }
        Text("Berkas teks tersimpan lokal: ${docs.size}", color = Muted, fontSize = 14.sp)
        OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
            label = { Text("Cari judul atau isi materi") }, singleLine = true)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(listOf("Semua") + Categories) { cat ->
                FilterChip(selected = selected == cat, onClick = { selected = cat }, label = { Text(cat) })
            }
        }
        if (visible.isEmpty()) {
            InfoCard("Belum ada materi", "Tekan Impor materi TXT untuk menambahkan buku atau catatan. Kategori ditentukan otomatis dari nama dan isi berkas; kamu tetap bisa mencari seluruh koleksi.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                items(visible, key = { it.relativePath }) { doc ->
                    Card(onClick = { opened = doc }, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Text(doc.name, color = MainText, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("${doc.category}" + if (doc.chapter.isNotBlank()) " • ${doc.chapter}" else "" + " • ${doc.text.length} karakter", color = Accent, fontSize = 13.sp)
                            Text(doc.text.take(280).replace(Regex("\\s+"), " ") + if (doc.text.length > 280) "…" else "",
                                color = Muted, fontSize = 14.sp, lineHeight = 20.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(title, color = Accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(body, color = MainText, fontSize = 14.sp, lineHeight = 21.sp)
        }
    }
}

package id.assifa.perpus

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF171222)
private val Panel = Color(0xFF251B35)
private val Accent = Color(0xFFB78CFF)
private val MainText = Color(0xFFF8F4FF)
private val Muted = Color(0xFFC9BED8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Ink,
                surface = Panel,
                primary = Accent,
                onBackground = MainText,
                onSurface = MainText,
                onPrimary = Ink
            )) {
                Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
                    PerpusAssifaApp()
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PerpusAssifaApp() {
    val pagerState = rememberPagerState(pageCount = { 2 })
    Column(Modifier.fillMaxSize().background(Ink)) {
        Text(
            text = "PERPUS ASSIFA",
            modifier = Modifier.padding(start = 22.dp, top = 24.dp, bottom = 14.dp),
            color = MainText,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
            beyondViewportPageCount = 1
        ) { page ->
            if (page == 0) DiagnosisPage() else LibraryPage()
        }
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Geser ke kiri: Perpustakaan  •  Geser ke kanan: Diagnosis",
                color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun DiagnosisPage() {
    var complaint by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Diagnosis", color = MainText, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Icon(Icons.Default.Search, contentDescription = "Pencarian analisis keluhan", tint = Accent)
        }
        Text(
            "Tuliskan keluhan dan lokasi nyeri pasien. Sistem akan mencocokkan keluhan dengan materi buku yang sudah dimasukkan.",
            color = Muted, fontSize = 15.sp
        )
        OutlinedTextField(
            value = complaint,
            onValueChange = { complaint = it; submitted = false },
            modifier = Modifier.fillMaxWidth().semantics {
                contentDescription = "Kolom keluhan pasien. Contoh: nyeri bahu kanan saat mengangkat lengan."
            },
            label = { Text("Keluhan pasien") },
            placeholder = { Text("Contoh: nyeri leher menjalar ke bahu kanan") },
            minLines = 3
        )
        Button(
            onClick = { submitted = complaint.isNotBlank() },
            modifier = Modifier.fillMaxWidth(),
            enabled = complaint.isNotBlank()
        ) {
            Icon(Icons.Default.Search, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Analisis keluhan")
        }
        if (submitted) {
            InfoCard(
                title = "Materi sumber belum tersedia",
                body = "Keluhan sudah dicatat: “$complaint”. Namun, isi buku belum tersedia di aplikasi. Karena itu sistem belum boleh menyimpulkan otot, saraf, kondisi, titik refleksi, atau teknik terapi. Masukkan koleksi buku terlebih dahulu agar analisis memiliki sumber yang dapat diperiksa."
            )
        } else {
            InfoCard(
                title = "Cara kerja analisis",
                body = "Hasil akan dibuat singkat: kemungkinan struktur anatomi yang terlibat, penjelasan istilah medis, dugaan kondisi (bukan diagnosis pasti), pilihan penanganan yang didukung buku, serta tanda bahaya untuk rujukan."
            )
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun LibraryPage() {
    val categories = listOf(
        "Anatomi", "Fisiologi", "Refleksi", "Shiatsu",
        "Meridian", "Massage", "Patologi"
    )
    var selected by rememberSaveable { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Book, contentDescription = "Perpustakaan buku", tint = Accent)
            Spacer(Modifier.width(12.dp))
            Text("Perpustakaan", color = MainText, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        }
        Text("Pilih kategori materi.", color = Muted, fontSize = 15.sp)
        categories.forEach { category ->
            Card(
                onClick = { selected = category },
                modifier = Modifier.fillMaxWidth().semantics {
                    contentDescription = "Kategori $category"
                },
                colors = CardDefaults.cardColors(containerColor = Panel),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(category, modifier = Modifier.padding(20.dp),
                    color = MainText, fontSize = 18.sp, fontWeight = FontWeight.Medium)
            }
        }
        if (selected.isNotEmpty()) {
            InfoCard(
                title = selected,
                body = "Belum ada dokumen dalam kategori ini. Setelah berkas buku dimasukkan, daftar judul dan pembaca materi akan ditampilkan di sini."
            )
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = Accent, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(body, color = MainText, fontSize = 15.sp, lineHeight = 22.sp)
        }
    }
}

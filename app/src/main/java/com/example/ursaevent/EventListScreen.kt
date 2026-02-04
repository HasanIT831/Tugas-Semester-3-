package com.example.ursaevent

import android.graphics.BitmapFactory
import android.util.Base64
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.google.firebase.firestore.FirebaseFirestore
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// ============================================================
// 🧠 HITUNG STATUS EVENT
// ============================================================
fun getEventStatus(tanggalMulai: String, tanggalAkhir: String): String {
    return try {
        val formatter = DateTimeFormatter.ofPattern("d/M/yyyy")
        val today = LocalDate.now()
        val start = LocalDate.parse(tanggalMulai.trim(), formatter)
        val end = LocalDate.parse(tanggalAkhir.trim(), formatter)

        when {
            today.isBefore(start) -> "Belum dimulai"
            today.isAfter(end) -> "Sudah berakhir"
            else -> "Sedang berlangsung"
        }
    } catch (e: Exception) {
        "-"
    }
}

// ============================================================
// 📋 EVENT LIST (ADMIN & USER)
// ============================================================
@Composable
fun EventListScreen(
    onEdit: (String) -> Unit = {},
    isEditable: Boolean = true,
    onBuy: (EventModel) -> Unit = {}
) {
    val firestore = FirebaseFirestore.getInstance()
    var events by remember { mutableStateOf<List<EventModel>>(emptyList()) }
    var selectedEvent by remember { mutableStateOf<EventModel?>(null) }

    LaunchedEffect(Unit) {
        firestore.collection("Event").get().addOnSuccessListener { result ->
            events = result.map { doc ->
                EventModel(
                    id = doc.id,
                    nama = doc.getString("nama") ?: "",
                    deskripsi = doc.getString("deskripsi") ?: "",
                    gambarBase64 = doc.getString("gambarBase64") ?: "",
                    harga = doc.getLong("harga") ?: 0,
                    stok = doc.getLong("stok") ?: 0,
                    tanggalMulai = doc.getString("tanggalMulai") ?: "",
                    tanggalAkhir = doc.getString("tanggalAkhir") ?: ""
                )
            }
        }
    }

    selectedEvent?.let { event ->
        EventDetailScreen(
            event = event,
            onBack = { selectedEvent = null },
            onBuy = {
                selectedEvent = null
                onBuy(it)
            }
        )
    } ?: LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp)
    ) {
        items(events) { event ->
            if (isEditable) {
                EventItemEditable(event, onEdit)
            } else {
                EventItemReadOnly(event) { selectedEvent = event }
            }
        }
    }
}

// ============================================================
// 🛠️ ITEM EVENT (ADMIN)
// ============================================================
@Composable
fun EventItemEditable(event: EventModel, onEdit: (String) -> Unit) {
    val status = getEventStatus(event.tanggalMulai, event.tanggalAkhir)

    Column(Modifier.fillMaxWidth().padding(12.dp)) {

        if (event.gambarBase64.isNotEmpty()) {
            val bytes = Base64.decode(event.gambarBase64, Base64.DEFAULT)
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clickable { onEdit(event.id) }
            )
        }

        Spacer(Modifier.height(6.dp))

        Text("Nama: ${event.nama}")
        Text("Harga: Rp ${event.harga}")
        Text("Stok: ${event.stok}")
        Text("Tanggal: ${event.tanggalMulai} - ${event.tanggalAkhir}")
        Text("Status: $status")

        Divider(Modifier.padding(vertical = 10.dp))
    }
}

// ============================================================
// 👤 ITEM EVENT (USER)
// ============================================================
@Composable
fun EventItemReadOnly(event: EventModel, onClick: () -> Unit) {
    val status = getEventStatus(event.tanggalMulai, event.tanggalAkhir)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(Modifier.padding(12.dp)) {

            if (event.gambarBase64.isNotEmpty()) {
                val bytes = Base64.decode(event.gambarBase64, Base64.DEFAULT)
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth().height(150.dp)
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(event.nama, style = MaterialTheme.typography.titleMedium)
            Text("Harga: Rp ${event.harga}")
            Text("Status: $status")
        }
    }
}

// ============================================================
// 📄 DETAIL EVENT (USER)
// ============================================================
@Composable
fun EventDetailScreen(
    event: EventModel,
    onBack: () -> Unit,
    onBuy: (EventModel) -> Unit = {}
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val status = getEventStatus(event.tanggalMulai, event.tanggalAkhir)

    // 🔒 LOGIKA KUNCI BELI
    val isNotStarted = status == "Belum dimulai"
    val isEnded = status == "Sudah berakhir"
    val isOutOfStock = event.stok <= 0
    val isDisabled = isNotStarted || isEnded || isOutOfStock

    // 🎨 WARNA STATUS
    val statusColor = when (status) {
        "Belum dimulai" -> Color(0xFFFFA000)
        "Sedang berlangsung" -> Color(0xFF2E7D32)
        "Sudah berakhir" -> Color(0xFFD32F2F)
        else -> Color.Gray
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {

        Button(onClick = onBack) {
            Text("← Kembali")
        }

        Spacer(Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
        ) {

            if (event.gambarBase64.isNotEmpty()) {
                val bytes = Base64.decode(event.gambarBase64, Base64.DEFAULT)
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            }

            Spacer(Modifier.height(16.dp))
            Text(event.nama, style = MaterialTheme.typography.titleLarge)
            Text(event.deskripsi)

            Spacer(Modifier.height(12.dp))
            Text("Harga: Rp ${event.harga}")
            Text("Stok: ${if (isOutOfStock) "Habis" else event.stok}")

            Spacer(Modifier.height(8.dp))
            Text("Tanggal: ${event.tanggalMulai} - ${event.tanggalAkhir}")
            Text("Status: $status", color = statusColor)
        }

        // 🛒 TOMBOL BELI
        Button(
            onClick = {
                when {
                    isNotStarted ->
                        Toast.makeText(context, "Event belum dimulai", Toast.LENGTH_SHORT).show()
                    isEnded ->
                        Toast.makeText(context, "Event sudah berakhir", Toast.LENGTH_SHORT).show()
                    isOutOfStock ->
                        Toast.makeText(context, "Tiket sudah habis", Toast.LENGTH_SHORT).show()
                    else ->
                        onBuy(event)
                }
            },
            enabled = !isDisabled,
            colors = ButtonDefaults.buttonColors(
                containerColor = when {
                    isNotStarted || isEnded || isOutOfStock -> Color.Gray
                    else -> Color(0xFF25D366)
                }
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                when {
                    isNotStarted -> "Event Belum Dimulai"
                    isEnded -> "Event Berakhir"
                    isOutOfStock -> "Tiket Habis"
                    else -> "💬 Beli Tiket"
                }
            )
        }
    }
}

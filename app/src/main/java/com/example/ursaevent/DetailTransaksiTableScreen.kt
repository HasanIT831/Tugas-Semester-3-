package com.example.ursaevent

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.window.Dialog

// ============================================================
// 📄 DETAIL TRANSAKSI
// ============================================================
@Composable
fun DetailTransaksiTableScreen(
    trx: TransactionModel,
    onBack: () -> Unit,
    bottomNavHeight: Dp = 72.dp
) {
    val scrollState = rememberScrollState()
    val isBuktiAvailable = trx.buktiBase64.isNotEmpty()

    var showFullImage by remember { mutableStateOf(false) }
    var fullImageBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    // Decode bukti transaksi (sekali saja)
    if (isBuktiAvailable && fullImageBitmap == null) {
        val bytes = Base64.decode(trx.buktiBase64, Base64.DEFAULT)
        fullImageBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {

        // ===== Header (Button Back) =====
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, start = 4.dp, bottom = 12.dp)
        ) {
            Button(
                onClick = onBack,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "← Kembali",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        // ===== Konten Scroll =====
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(bottom = bottomNavHeight)
        ) {

            Text(
                text = "Detail Transaksi",
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(modifier = Modifier.height(16.dp))

            DetailItem("Nama Pembeli", trx.namaPembeli)
            DetailItem("Alamat", trx.alamat)
            DetailItem("Tanggal Lahir", trx.tanggalLahir)
            DetailItem("NIK", trx.nik)
            DetailItem("Nama Event", trx.namaEvent)
            DetailItem("Tanggal Transaksi", trx.tanggalTransaksi)
            DetailItem("Payment", trx.payment)

            Spacer(modifier = Modifier.height(20.dp))

            // ===== Bukti Transaksi =====
            if (isBuktiAvailable && fullImageBitmap != null) {
                Image(
                    bitmap = fullImageBitmap!!.asImageBitmap(),
                    contentDescription = "Bukti Transaksi",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showFullImage = true }
                )

                Spacer(modifier = Modifier.height(16.dp))
            } else {
                Text(
                    text = "Bukti Transaksi: Belum tersedia",
                    color = Color.Gray
                )
            }
        }
    }

    // ===== Fullscreen Image =====
    if (showFullImage && fullImageBitmap != null) {
        Dialog(onDismissRequest = { showFullImage = false }) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = fullImageBitmap!!.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showFullImage = false }
                )
            }
        }
    }
}

// ============================================================
// Komponen Detail Item
// ============================================================
@Composable
fun DetailItem(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelMedium)
        Text(text = value, style = MaterialTheme.typography.bodyLarge)
    }
}

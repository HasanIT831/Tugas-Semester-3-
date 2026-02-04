package com.example.ursaevent

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

import com.google.firebase.firestore.FirebaseFirestore

// ---------------------------------------
// SCREEN TRANSAKSI SUPER ADMIN
// ---------------------------------------
@Composable
fun TransactionTableScreen(
    onTransactionClick: (TransactionModel) -> Unit // <-- callback untuk klik baris
) {
    val firestore = FirebaseFirestore.getInstance()
    var transaksiList by remember { mutableStateOf<List<TransactionModel>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        firestore.collection("Transaksi")
            .addSnapshotListener { snapshot, _ ->
                transaksiList = snapshot
                    ?.documents
                    ?.mapNotNull { it.toObject(TransactionModel::class.java) }
                    ?: emptyList()
                isLoading = false
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Detail Transaksi",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(16.dp))

        when {
            isLoading -> CircularProgressIndicator()
            transaksiList.isEmpty() -> Text("Belum ada transaksi")
            else -> TransactionTable(
                data = transaksiList,
                onTransactionClick = onTransactionClick
            )
        }
    }
}

// ---------------------------------------
// TABEL TRANSAKSI
// ---------------------------------------
@Composable
fun TransactionTable(
    data: List<TransactionModel>,
    onTransactionClick: (TransactionModel) -> Unit // <-- callback klik
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color.LightGray, RoundedCornerShape(10.dp))
    ) {

        // HEADER
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFD32F2F))
                .padding(10.dp)
        ) {
            TableCell("Nama", 1f, Color.White, true)
            TableCell("NIK", 1f, Color.White, true)
            TableCell("Nama Event", 1f, Color.White, true)
            TableCell("Payment", 1f, Color.White, true)
        }

        Divider()

        // ISI DATA
        LazyColumn {
            items(data) { trx ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                        .clickable { onTransactionClick(trx) } // <-- baris bisa diklik
                ) {
                    TableCell(trx.namaPembeli, 1f)
                    TableCell(trx.nik, 1f)
                    TableCell(trx.namaEvent, 1f)
                    TableCell(trx.payment, 1f)
                }
                Divider()
            }
        }
    }
}

// ---------------------------------------
// CELL TABEL (WAJIB RowScope)
// ---------------------------------------
@Composable
fun RowScope.TableCell(
    text: String,
    cellWeight: Float,
    color: Color = Color.Black,
    isHeader: Boolean = false
) {
    Text(
        text = text,
        modifier = Modifier.weight(cellWeight),
        color = color,
        style = if (isHeader)
            MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
        else
            MaterialTheme.typography.bodySmall
    )
}

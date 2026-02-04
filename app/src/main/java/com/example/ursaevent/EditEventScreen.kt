package com.example.ursaevent

import android.app.DatePickerDialog
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.util.Calendar
import com.google.firebase.firestore.FieldValue


@Composable
fun EditEventScreen(
    eventId: String?,
    onDone: () -> Unit = {}
) {
    if (eventId == null) {
        Text("❌ Event tidak ditemukan")
        return
    }

    val context = LocalContext.current
    val db = FirebaseFirestore.getInstance()

    // ===================== STATE =====================
    var nama by remember { mutableStateOf("") }
    var deskripsi by remember { mutableStateOf("") }
    var harga by remember { mutableStateOf("") }
    var stok by remember { mutableStateOf("") }
    var tanggalMulai by remember { mutableStateOf("") }
    var tanggalAkhir by remember { mutableStateOf("") }
    var gambarBase64 by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var isSaved by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    // ===================== IMAGE PICKER =====================
    val pickerLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let { gambarBase64 = uriToBase64(context, it) ?: "" }
        }

    // ===================== DATE PICKER =====================
    val calendar = Calendar.getInstance()
    fun showDatePicker(onDateSelected: (String) -> Unit) {
        DatePickerDialog(
            context,
            { _, year, month, day -> onDateSelected("$day/${month + 1}/$year") },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    // ===================== LOAD DATA =====================
    LaunchedEffect(eventId) {
        val data = db.collection("Event").document(eventId).get().await()
        if (data.exists()) {
            nama = data.getString("nama") ?: ""
            deskripsi = data.getString("deskripsi") ?: ""
            harga = (data.getLong("harga") ?: 0).toString()
            stok = (data.getLong("stok") ?: 0).toString()
            tanggalMulai = data.getString("tanggalMulai") ?: ""
            tanggalAkhir = data.getString("tanggalAkhir") ?: ""
            gambarBase64 = data.getString("gambarBase64") ?: ""
        }
        isLoading = false
    }

    // ===================== LOADING =====================
    if (isLoading) {
        Box(
            Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    // ===================== UI =====================
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // ---------- HEADER ----------
        Text(
            text = "✏ Edit Event",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(Modifier.height(16.dp))

        // ---------- FORM CARD ----------
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.background
            ),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(Modifier.padding(16.dp)) {

                // ---------- PREVIEW GAMBAR ----------
                if (gambarBase64.isNotEmpty()) {
                    val bytes = Base64.decode(gambarBase64, Base64.DEFAULT)
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Event Image",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clickable { pickerLauncher.launch("image/*") }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clickable { pickerLauncher.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("📷 Klik untuk memilih gambar")
                    }
                }

                Spacer(Modifier.height(16.dp))

                // ---------- INPUT FORM ----------
                OutlinedTextField(
                    value = nama,
                    onValueChange = { nama = it },
                    label = { Text("Nama Event") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = deskripsi,
                    onValueChange = { deskripsi = it },
                    label = { Text("Deskripsi") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = harga,
                    onValueChange = { harga = it },
                    label = { Text("Harga") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                // ---------- INPUT STOK INTERAKTIF ----------
                Text(
                    text = "Stok",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(bottom = 4.dp)
                )

                var showDialog by remember { mutableStateOf(false) }
                var tempValue by remember { mutableStateOf(stok) }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(8.dp)
                        )
                ) {
                    // Tombol -
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .fillMaxHeight()
                            .clickable {
                                val current = stok.toLongOrNull() ?: 0
                                if (current > 0) stok = (current - 1).toString()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "−",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Angka stok di tengah
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable {
                                tempValue = stok
                                showDialog = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stok.ifEmpty { "0" },
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }

                    // Tombol +
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .fillMaxHeight()
                            .clickable {
                                val current = stok.toLongOrNull() ?: 0
                                stok = (current + 1).toString()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Dialog Edit Manual
                if (showDialog) {
                    AlertDialog(
                        onDismissRequest = { showDialog = false },
                        confirmButton = {
                            TextButton(onClick = {
                                stok = tempValue.ifEmpty { "0" }
                                showDialog = false
                            }) {
                                Text("OK")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showDialog = false }) {
                                Text("Batal")
                            }
                        },
                        title = { Text("Edit Stok Manual") },
                        text = {
                            OutlinedTextField(
                                value = tempValue,
                                onValueChange = {
                                    tempValue = it.filter { c -> c.isDigit() }
                                },
                                label = { Text("Masukkan Stok") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    )
                }

                Spacer(Modifier.height(8.dp))

                // ---------- INPUT TANGGAL ----------
                OutlinedTextField(
                    value = tanggalMulai,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Tanggal Mulai") },
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker { tanggalMulai = it } }) {
                            Icon(Icons.Default.DateRange, contentDescription = null)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = tanggalAkhir,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Tanggal Akhir") },
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker { tanggalAkhir = it } }) {
                            Icon(Icons.Default.DateRange, contentDescription = null)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(16.dp))

                // ---------- BUTTON SIMPAN ----------
                Button(
                    onClick = {
                        val h = harga.toLongOrNull() ?: 0
                        val s = stok.toLongOrNull() ?: 0

                        val data = mapOf(
                            "nama" to nama,
                            "deskripsi" to deskripsi,
                            "harga" to h,
                            "stok" to s,
                            "tanggalMulai" to tanggalMulai,
                            "tanggalAkhir" to tanggalAkhir,
                            "gambarBase64" to gambarBase64,
                            "updatedAt" to FieldValue.serverTimestamp() // 🔥 KUNCI UTAMA
                        )

                        db.collection("Event").document(eventId)
                            .update(data)
                            .addOnSuccessListener {
                                isSaved = true
                                onDone()
                            }
                            .addOnFailureListener { it.printStackTrace() }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Simpan Perubahan")
                }

                if (isSaved) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "✅ Data berhasil diperbarui",
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
    }
}

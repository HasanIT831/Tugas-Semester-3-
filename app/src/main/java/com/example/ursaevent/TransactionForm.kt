package com.example.ursaevent

import android.app.DatePickerDialog
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionFormScreen(
    event: EventModel,
    userName: String = "",
    onSaved: () -> Unit = {},
    onCancel: () -> Unit = {}
) {

    // --------------------------------------------------------
    // BASIC SETUP
    // --------------------------------------------------------
    val context = LocalContext.current
    val firestore = FirebaseFirestore.getInstance()
    val scrollState = rememberScrollState()

    // --------------------------------------------------------
    // FORM STATE
    // --------------------------------------------------------
    var nama by remember { mutableStateOf(userName) }
    var alamat by remember { mutableStateOf("") }
    var tanggalLahir by remember { mutableStateOf("") }
    var nik by remember { mutableStateOf("") }
    var namaEvent by remember { mutableStateOf(event.nama) }

    var buktiUri by remember { mutableStateOf<Uri?>(null) }
    var buktiBase64 by remember { mutableStateOf("") }

    // --------------------------------------------------------
    // PAYMENT
    // --------------------------------------------------------
    var paymentExpanded by remember { mutableStateOf(false) }
    var selectedPayment by remember { mutableStateOf("") }

    val paymentList = listOf(
        "SeaBank - 901102645591",
        "Gopay - 082324904763",
        "Dana - 082324904763"
    )

    // --------------------------------------------------------
    // LIVE TIMESTAMP
    // --------------------------------------------------------
    val format = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()) }
    var tanggalTransaksi by remember { mutableStateOf(format.format(Date())) }

    LaunchedEffect(Unit) {
        while (true) {
            tanggalTransaksi = format.format(Date())
            delay(1000)
        }
    }

    // --------------------------------------------------------
    // IMAGE PICKER
    // --------------------------------------------------------
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            buktiUri = it
            buktiBase64 = uriToBase64(context, it) ?: ""
        }
    }

    // --------------------------------------------------------
    // DATE PICKER
    // --------------------------------------------------------
    val calendar = Calendar.getInstance()
    val displayFormatter = SimpleDateFormat("dd MMMM yyyy", Locale("id"))

    val datePicker = DatePickerDialog(
        context,
        { _, year, month, day ->
            val cal = Calendar.getInstance()
            cal.set(year, month, day)
            tanggalLahir = displayFormatter.format(cal.time)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    // --------------------------------------------------------
    // UI
    // --------------------------------------------------------
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Form Transaksi") },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(scrollState)
        ) {

            OutlinedTextField(
                value = nama,
                onValueChange = { nama = it },
                label = { Text("Nama") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = alamat,
                onValueChange = { alamat = it },
                label = { Text("Alamat") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = tanggalLahir,
                onValueChange = {},
                readOnly = true,
                label = { Text("Tanggal Lahir") },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { datePicker.show() },
                trailingIcon = {
                    IconButton(onClick = { datePicker.show() }) {
                        Icon(
                            painterResource(android.R.drawable.ic_menu_my_calendar),
                            contentDescription = null
                        )
                    }
                }
            )
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = nik,
                onValueChange = { nik = it },
                label = { Text("NIK") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = namaEvent,
                onValueChange = {},
                readOnly = true,
                label = { Text("Nama Event") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(16.dp))

            // --------------------------------------------------------
            // PAYMENT DROPDOWN
            // --------------------------------------------------------
            ExposedDropdownMenuBox(
                expanded = paymentExpanded,
                onExpandedChange = { paymentExpanded = !paymentExpanded }
            ) {
                OutlinedTextField(
                    value = selectedPayment,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Payment") },
                    placeholder = { Text("Pilih metode pembayaran") },
                    trailingIcon = {
                        Icon(
                            if (paymentExpanded) Icons.Default.ArrowDropUp
                            else Icons.Default.ArrowDropDown,
                            contentDescription = null
                        )
                    },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )

                ExposedDropdownMenu(
                    expanded = paymentExpanded,
                    onDismissRequest = { paymentExpanded = false }
                ) {
                    paymentList.forEach {
                        DropdownMenuItem(
                            text = { Text(it) },
                            onClick = {
                                selectedPayment = it
                                paymentExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // --------------------------------------------------------
            // UPLOAD BUKTI PEMBAYARAN (SAMA DENGAN EVENT)
            // --------------------------------------------------------
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.06f))
                    .border(
                        2.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                        RoundedCornerShape(14.dp)
                    )
                    .clickable { launcher.launch("image/*") },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.InsertDriveFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )

                    Spacer(Modifier.width(12.dp))

                    Column {
                        Text(
                            text = if (buktiUri == null)
                                "Upload Bukti Pembayaran"
                            else
                                "Bukti Pembayaran Dipilih",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            text = if (buktiUri == null)
                                "PNG / JPG, tekan untuk memilih"
                            else
                                "Tekan untuk ganti gambar",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
            }

            buktiUri?.let {
                Spacer(Modifier.height(12.dp))
                Image(
                    painter = rememberAsyncImagePainter(it),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(Modifier.height(20.dp))
            Text("Tanggal Transaksi: $tanggalTransaksi")
            Spacer(Modifier.height(24.dp))

            // --------------------------------------------------------
            // ACTION BUTTONS
            // --------------------------------------------------------
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Button(
                    onClick = onCancel,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Batal", color = Color.White)
                }

                Button(
                    onClick = {

                        if (
                            nama.isBlank() ||
                            alamat.isBlank() ||
                            tanggalLahir.isBlank() ||
                            nik.isBlank() ||
                            buktiBase64.isBlank() ||
                            selectedPayment.isBlank()
                        ) {
                            Toast.makeText(context, "Lengkapi semua data!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        val eventRef = firestore.collection("Event").document(event.id)
                        val transRef = firestore.collection("Transaksi").document()

                        val transaksi = TransactionModel(
                            id = transRef.id,
                            namaPembeli = nama,
                            alamat = alamat,
                            tanggalLahir = tanggalLahir,
                            nik = nik,
                            namaEvent = namaEvent,
                            buktiBase64 = buktiBase64,
                            tanggalTransaksi = tanggalTransaksi,
                            payment = selectedPayment
                        )

                        firestore.runTransaction { tx ->
                            val snap = tx.get(eventRef)
                            val stok = snap.getLong("stok") ?: 0L

                            if (stok <= 0) throw Exception("STOK_HABIS")

                            tx.update(eventRef, "stok", stok - 1)
                            tx.set(transRef, transaksi)
                            null
                        }
                            .addOnSuccessListener {
                                Toast.makeText(context, "Transaksi Berhasil!", Toast.LENGTH_SHORT).show()
                                onSaved()
                            }
                            .addOnFailureListener {
                                Toast.makeText(context, "Stok tiket habis.", Toast.LENGTH_SHORT).show()
                            }

                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Kirim", color = Color.White)
                }
            }
        }
    }
}



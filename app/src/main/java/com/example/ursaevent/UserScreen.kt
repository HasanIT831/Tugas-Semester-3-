package com.example.ursaevent

import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import android.content.Context


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserScreen(
    onLogout: () -> Unit
) {
    val context = LocalContext.current

    // Nama user (bisa berasal dari FirebaseAuth atau Firestore fallback)
    var userDisplay by remember { mutableStateOf("Pengguna") }

    // selected event diangkat ke parent agar header bisa bereaksi
    var selectedEvent by remember { mutableStateOf<EventModel?>(null) }

    // control tampilan form transaksi
    var showTransactionForm by remember { mutableStateOf(false) }

    // Firestore instance (fallback)
    val firestore = FirebaseFirestore.getInstance()

    // helper untuk ekstrak nama dari email
    fun extractNameFromEmail(email: String): String {
        val local = email.substringBefore("@").trim()
        if (local.isEmpty()) return "Pengguna"
        val words = local.replace('.', ' ')
            .replace('_', ' ')
            .replace('-', ' ')
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .map { it.replaceFirstChar { c -> c.uppercase() } }
        return if (words.isEmpty()) "Pengguna" else words.joinToString(" ")
    }

    // helper set userDisplay KHUSUS dari Firestore (tanpa email)
    fun setDisplayFromFirestore(doc: com.google.firebase.firestore.DocumentSnapshot?) {
        if (doc == null) {
            userDisplay = "Pengguna"
            return
        }

        Log.d("UserScreen", "Firestore doc=${doc.id}, data=${doc.data}")

        val nama = listOf("Nama", "nama", "Name", "name")
            .firstNotNullOfOrNull { doc.getString(it) }
            ?.trim()

        userDisplay = if (!nama.isNullOrEmpty()) {
            nama
        } else {
            "Pengguna"
        }
    }

    LaunchedEffect(Unit) {

        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val provider = prefs.getString("login_provider", null)
        val savedEmail = prefs.getString("logged_in_email", null)

        Log.d("UserScreen", "provider=$provider, email=$savedEmail")

        // ======================
        // 1️⃣ LOGIN GOOGLE
        // ======================
        if (provider == "google") {
            val currentUser = FirebaseAuth.getInstance().currentUser

            currentUser?.displayName?.takeIf { it.isNotBlank() }?.let {
                userDisplay = it
                return@LaunchedEffect
            }

            currentUser?.email?.let {
                userDisplay = extractNameFromEmail(it)
                return@LaunchedEffect
            }
        }

        // ======================
        // 2️⃣ LOGIN MANUAL (EMAIL BIASA)
        // ======================
        if (provider == "manual" && !savedEmail.isNullOrEmpty()) {
            firestore.collection("login")
                .whereEqualTo("Email", savedEmail)
                .limit(1)
                .get()
                .addOnSuccessListener { snap ->
                    if (!snap.isEmpty) {
                        setDisplayFromFirestore(snap.documents.first())
                    } else {
                        userDisplay = "Pengguna"
                    }
                }
                .addOnFailureListener {
                    userDisplay = "Pengguna"
                }
        } else {
            userDisplay = "Pengguna"
        }
    }


    // UI state for header filter & menu
    var statusFilter by remember { mutableStateOf("Semua") }
    var filterExpanded by remember { mutableStateOf(false) }

    val headerGradient = Brush.verticalGradient(colors = listOf(Color(0xFFFF6B6B), Color(0xFFD32F2F)))
    val headerHeight = 200.dp
    val extraTopGap = 8.dp

    // Google sign-in client untuk logout (reuse context)
    val gso = remember {
        GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .build()
    }
    val googleSignInClient = remember { GoogleSignIn.getClient(context, gso) }

    // Root white background
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerHeight)
                .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                .background(headerGradient)
                .align(Alignment.TopCenter)
                .zIndex(10f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo),
                    contentDescription = "Logo UrsaEvent",
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Selamat Datang, $userDisplay",
                        style = MaterialTheme.typography.titleLarge.copy(color = Color.White)
                    )
                }

                // Logout button (Firebase + Google sign out + revoke)
                IconButton(
                    onClick = {
                        try {
                            FirebaseAuth.getInstance().signOut()
                        } catch (t: Throwable) {
                            Log.w("UserScreen", "Firebase signOut failed: ${t.localizedMessage}")
                        }

                        googleSignInClient.signOut().addOnCompleteListener {
                            googleSignInClient.revokeAccess().addOnCompleteListener {
                                Toast.makeText(context, "Berhasil logout", Toast.LENGTH_SHORT).show()
                                onLogout()
                            }
                        }
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                ) {
                    Icon(Icons.Default.Logout, contentDescription = "Logout", tint = Color.White)
                }
            }

            // Filter: hanya tampil jika tidak sedang melihat detail atau form transaksi
            if (selectedEvent == null && !showTransactionForm) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .align(Alignment.BottomCenter),
                    contentAlignment = Alignment.Center
                ) {
                    OutlinedButton(
                        onClick = { filterExpanded = !filterExpanded },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        border = BorderStroke(1.dp, Color.White),
                        modifier = Modifier
                            .height(38.dp)
                            .widthIn(max = 260.dp)
                    ) {
                        Text("Filter: $statusFilter", color = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Color.White)
                    }

                    DropdownMenu(
                        expanded = filterExpanded,
                        onDismissRequest = { filterExpanded = false }
                    ) {
                        listOf("Semua", "Belum dimulai", "Sedang berlangsung", "Sudah berakhir")
                            .forEach { option ->
                                DropdownMenuItem(text = { Text(option) }, onClick = {
                                    statusFilter = option
                                    filterExpanded = false
                                })
                            }
                    }
                }
            }
        }

        // Content area
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = headerHeight + extraTopGap)
        ) {
            // Jika sedang menampilkan form transaksi -> tampilkan TransactionFormScreen
            if (showTransactionForm && selectedEvent != null) {
                TransactionFormScreen(
                    event = selectedEvent!!,
                    userName = userDisplay,
                    onSaved = {
                        // setelah tersimpan -> tutup form & kembali ke daftar
                        showTransactionForm = false
                        selectedEvent = null
                    },
                    onCancel = {
                        // batalkan -> tutup form (kembali ke detail/daftar)
                        showTransactionForm = false
                    }
                )
                return@Box
            }

            // Jika parent telah memberikan selectedEvent -> tampilkan detail menggunakan wrapper
            if (selectedEvent != null) {
                // pass onBuy agar tombol Beli di detail membuka TransactionFormScreen
                AdminEventDetailWrapperForUser(
                    event = selectedEvent!!,
                    onBack = { selectedEvent = null },
                    onBuy = { evt ->
                        selectedEvent = evt
                        showTransactionForm = true
                    }
                )
                return@Box
            }

            // Default: daftar event (UserEventGrid tetap mempertahankan tampilan grid/gambar)
            UserEventGrid(
                modifier = Modifier.fillMaxSize(),
                selectedFilter = statusFilter,
                onOpenDetail = { evt ->
                    // buka detail ketika card/grid diklik
                    selectedEvent = evt
                }
            )
        }
    }
}

/** ---------------------------
 *  UserEventGrid
 *  -------------------------- */
@Composable
fun UserEventGrid(
    modifier: Modifier = Modifier,
    selectedFilter: String = "Semua",
    onOpenDetail: (EventModel) -> Unit = {}
) {
    val firestore = FirebaseFirestore.getInstance()
    var events by remember { mutableStateOf<List<EventModel>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        loading = true
        firestore.collection("Event")
            .get()
            .addOnSuccessListener { result ->
                events = result.map { doc ->
                    EventModel(
                        id = doc.id,
                        nama = doc.getString("nama") ?: "",
                        deskripsi = doc.getString("deskripsi") ?: "",
                        gambarBase64 = doc.getString("gambarBase64") ?: "",
                        harga = doc.getLong("harga") ?: 0,
                        stok = doc.getLong("stok") ?: 0,
                        tanggalMulai = doc.getString("tanggalMulai") ?: "",
                        tanggalAkhir = doc.getString("tanggalAkhir") ?: "",
                        createdAt = doc.getTimestamp("createdAt"),
                        updatedAt = doc.getTimestamp("updatedAt")
                    )
                }

                loading = false
            }
            .addOnFailureListener {
                loading = false
            }
    }

    val filteredAndSorted = remember(events, selectedFilter) {

        val filtered = events.filter { e ->
            if (selectedFilter == "Semua") true
            else getEventStatus(e.tanggalMulai, e.tanggalAkhir) == selectedFilter
        }

        // 🔥 SORT: update terbaru di atas
        filtered.sortedByDescending { event ->
            event.updatedAt
                ?: event.createdAt
                ?: com.google.firebase.Timestamp(0, 0)
        }
    }

        Box(modifier = modifier) {
        if (loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Box
        }

        if (filteredAndSorted.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Belum ada event sesuai filter", color = Color.Gray)
            }
            return@Box
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(6.dp)
        ) {
            items(filteredAndSorted) { event ->
            UserEventCardGrid(
                    event = event,
                    onOpenDetail = { onOpenDetail(it) }
                )
            }
        }
    }
}

/**
 * Wrapper: panggil EventDetailScreen (menggunakan overload yang ada saat ini)
 */
@Composable
private fun AdminEventDetailWrapperForUser(
    event: EventModel,
    onBack: () -> Unit,
    onBuy: (EventModel) -> Unit
) {
    // Memanggil EventDetailScreen dari implementasimu (signature: event + onBack + onBuy)
    EventDetailScreen(
        event = event,
        onBack = onBack,
        onBuy = onBuy
    )
}

@Composable
fun UserEventCardGrid(event: EventModel, onOpenDetail: (EventModel) -> Unit) {
    val bitmap = remember(event.gambarBase64) {
        if (event.gambarBase64.isNotEmpty()) {
            try {
                val bytes = Base64.decode(event.gambarBase64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } catch (e: Exception) {
                null
            }
        } else null
    }

    Box(
        modifier = Modifier
            .height(180.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onOpenDetail(event) }
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = event.nama,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFBDBDBD))
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .align(Alignment.TopStart)
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent)))
        )

        Text(
            text = if (event.nama.length > 30) event.nama.take(30) + "..." else event.nama,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 10.dp, top = 8.dp)
        )

        val status = getEventStatus(event.tanggalMulai, event.tanggalAkhir)
        val statusColor = when (status) {
            "Belum dimulai" -> Color(0xFF1976D2)
            "Sedang berlangsung" -> Color(0xFF388E3C)
            "Sudah berakhir" -> Color(0xFFD32F2F)
            else -> Color.DarkGray
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = statusColor.copy(alpha = 0.88f),
            modifier = Modifier
                .padding(8.dp)
                .align(Alignment.BottomStart)
        ) {
            Text(
                text = status,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}
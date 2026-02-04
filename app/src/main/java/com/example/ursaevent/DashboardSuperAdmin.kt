package com.example.ursaevent

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.firebase.firestore.FirebaseFirestore

// Pastikan EventModel dan getEventStatus tersedia di package ini.

// ---------------------------
// Helper: decode base64 -> Bitmap
// ---------------------------
private fun decodeBase64ToBitmap(base64: String) =
    try {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (e: Exception) {
        null
    }

// ---------------------------
// Layout constants
// ---------------------------
private val BottomNavHeight = 88.dp // adjust sesuai tinggi bottom nav + safe margin

// =========================
// DASHBOARD SUPER ADMIN
// =========================
@Composable
fun DashboardSuperAdmin(
    userRole: String,
    statusFilter: String,
    onEditEvent: (String) -> Unit
) {
    val navController = rememberNavController()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                top = 40.dp,      // mencegah gambar tembus header
                start = 12.dp,
                end = 12.dp,
                bottom = BottomNavHeight // pastikan ada ruang di bawah supaya konten tidak tertutup nav
            )
    ) {
        NavHostContainer(
            navController = navController,
            onEditEvent = onEditEvent,
            statusFilter = statusFilter
        )
    }
}

// =========================
// NAV HOST CONTAINER
// =========================
@Composable
fun NavHostContainer(
    navController: NavHostController,
    onEditEvent: (String) -> Unit,
    statusFilter: String
) {
    NavHost(navController = navController, startDestination = "list") {

        // LIST EVENT
        composable("list") {
            SuperAdminEventListScreen(
                onEdit = { id -> onEditEvent(id) },
                onOpenDetail = { id -> navController.navigate("detail/$id") },
                statusFilter = statusFilter
            )
        }

        // DETAIL EVENT
        composable(
            route = "detail/{eventId}",
            arguments = listOf(navArgument("eventId") { type = NavType.StringType })
        ) { backStackEntry ->
            val eventId = backStackEntry.arguments?.getString("eventId")
            if (eventId != null) {
                EventDetailScreen(
                    eventId = eventId,
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> onEditEvent(id) }
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = "Event tidak ditemukan", color = Color.Red)
                }
            }
        }
    }
}

// =========================
// SuperAdminEventListScreen
// - menerima statusFilter dari parent (tidak menggambar filter sendiri)
// - PENTING: tambahkan bottom padding supaya item terakhir tidak tertutup nav
// =========================
@Composable
fun SuperAdminEventListScreen(
    onEdit: (String) -> Unit,
    onOpenDetail: (String) -> Unit,
    statusFilter: String
) {
    val firestore = FirebaseFirestore.getInstance()
    var events by remember { mutableStateOf<List<EventModel>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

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
                        tanggalAkhir = doc.getString("tanggalAkhir") ?: ""
                    )
                }
                loading = false
            }
            .addOnFailureListener { e ->
                error = e.localizedMessage ?: "Gagal mengambil data"
                loading = false
            }
    }

    val filteredEvents = events.filter { event ->
        if (statusFilter == "Semua") true
        else getEventStatus(event.tanggalMulai, event.tanggalAkhir) == statusFilter
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Box
        }

        if (error != null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = error ?: "Error", color = Color.Red)
            }
            return@Box
        }

        // Grid 2 kolom — rapatkan padding sehingga gambar lebih besar
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 8.dp,
                end = 8.dp,
                top = 8.dp,
                bottom = BottomNavHeight + 12.dp // <-- pastikan ruang ekstra di bawah
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filteredEvents) { event ->
                SuperAdminEventCardGrid(
                    event = event,
                    onEdit = onEdit,
                    onOpenDetail = onOpenDetail
                )
            }
        }
    }
}

// =========================
// SuperAdminEventCardGrid
// - kartu lebih besar, overlay kecil, gambar memenuhi
// =========================
@Composable
fun SuperAdminEventCardGrid(
    event: EventModel,
    onEdit: (String) -> Unit,
    onOpenDetail: (String) -> Unit
) {
    val bitmap = remember(event.gambarBase64) {
        if (event.gambarBase64.isNotEmpty()) decodeBase64ToBitmap(event.gambarBase64) else null
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.95f)
            .clickable { onOpenDetail(event.id) },
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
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

            // overlay atas tipis
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .align(Alignment.TopStart)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.36f), Color.Transparent)
                        )
                    )
            )

            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = "Favorite",
                tint = Color.White.copy(alpha = 0.95f),
                modifier = Modifier
                    .size(20.dp)
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
            )

            Text(
                text = if (event.nama.length > 30) event.nama.take(30) + "..." else event.nama,
                color = Color.White,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 8.dp, top = 6.dp)
            )
        }
    }
}

// =========================
// EventDetailScreen
// - decode once, maintain aspect ratio, tombol Edit di kanan bawah
// - tambahkan bottom padding agar konten tidak tertutup nav
// =========================
@Composable
fun EventDetailScreen(
    eventId: String,
    onBack: () -> Unit,
    onEdit: (String) -> Unit
) {
    val firestore = FirebaseFirestore.getInstance()
    var event by remember { mutableStateOf<EventModel?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(eventId) {
        loading = true
        firestore.collection("Event").document(eventId)
            .get()
            .addOnSuccessListener { doc ->
                if (doc != null && doc.exists()) {
                    event = EventModel(
                        id = doc.id,
                        nama = doc.getString("nama") ?: "",
                        deskripsi = doc.getString("deskripsi") ?: "",
                        gambarBase64 = doc.getString("gambarBase64") ?: "",
                        harga = doc.getLong("harga") ?: 0,
                        stok = doc.getLong("stok") ?: 0,
                        tanggalMulai = doc.getString("tanggalMulai") ?: "",
                        tanggalAkhir = doc.getString("tanggalAkhir") ?: ""
                    )
                    loading = false
                } else {
                    error = "Data event tidak ditemukan"
                    loading = false
                }
            }
            .addOnFailureListener { e ->
                error = e.localizedMessage ?: "Gagal mengambil data"
                loading = false
            }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(16.dp)
    ) {
        if (loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Box
        }

        if (error != null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = error ?: "Error", color = Color.Red)
            }
            return@Box
        }

        event?.let { e ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = BottomNavHeight) // <-- penting agar bagian bawah aman
            ) {
                // Back button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Gray.copy(alpha = 0.15f)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(text = "Kembali", color = Color.Black, style = MaterialTheme.typography.bodySmall)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // decode bitmap once and compute aspect ratio
                val bitmap = remember(e.gambarBase64) {
                    if (e.gambarBase64.isNotEmpty()) decodeBase64ToBitmap(e.gambarBase64) else null
                }

                val aspectRatio = remember(bitmap) {
                    bitmap?.let { it.width.toFloat() / it.height.toFloat() } ?: (16f / 9f)
                }

                // Gambar (mengikuti aspect ratio)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspectRatio)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = e.nama,
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier.matchParentSize().background(Color(0xFFEEEEEE)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "Tidak ada gambar", color = Color.Gray)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Judul
                Text(text = e.nama, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(12.dp))

                // Deskripsi
                Text(text = "Deskripsi", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (e.deskripsi.isNotBlank()) e.deskripsi else "-",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp, lineHeight = 22.sp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Harga
                Text(text = "Harga", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = "Rp ${e.harga}", style = MaterialTheme.typography.bodyLarge)

                Spacer(modifier = Modifier.height(12.dp))

                // Stok
                Text(text = "Stok", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = "${e.stok}", style = MaterialTheme.typography.bodyLarge)

                Spacer(modifier = Modifier.height(12.dp))

                // Tanggal & Status
                Text(text = "Tanggal", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = "${e.tanggalMulai}  —  ${e.tanggalAkhir}", style = MaterialTheme.typography.bodyLarge)

                Spacer(modifier = Modifier.height(12.dp))

                Text(text = "Status", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                val status = getEventStatus(e.tanggalMulai, e.tanggalAkhir)
                val statusColor = when (status) {
                    "Belum dimulai" -> Color(0xFF1976D2)
                    "Sedang berlangsung" -> Color(0xFF388E3C)
                    "Sudah berakhir" -> Color(0xFFD32F2F)
                    else -> Color.DarkGray
                }
                Text(text = status, color = statusColor, style = MaterialTheme.typography.bodyLarge)

                Spacer(modifier = Modifier.height(24.dp))

                // Tombol Edit di pojok kanan bawah
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = { onEdit(e.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F), contentColor = Color.White),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit", tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Edit", style = MaterialTheme.typography.bodySmall)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp)) // ruang akhir
            }
        }
    }
}

package com.example.ursaevent

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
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
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.firebase.firestore.FirebaseFirestore
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.ScrollState

/**
 * DashboardAdmin.kt (lengkap)
 *
 * - DashboardAdmin menerima selectedFilter dari AdminScreen
 * - Berisi NavHost (list + detail)
 * - Semua komposabel terkait ada di file ini termasuk AdminEventDetailScreen
 *
 * Pastikan EventModel dan getEventStatus(...) didefinisikan di project.
 */

@Composable
fun DashboardAdmin(
    onEditEvent: (String) -> Unit = {},
    selectedFilter: String = "Semua",
    // optional: jika butuh menyesuaikan padding terhadap navbar
    navBarHeight: androidx.compose.ui.unit.Dp = 72.dp
) {
    val navController = rememberNavController()

    // Root container transparent agar menyatu dengan AdminScreen background
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        AdminNavHostContainer(navController = navController, onEditEvent = onEditEvent, selectedFilter = selectedFilter)
    }
}

@Composable
fun AdminNavHostContainer(
    navController: NavHostController,
    onEditEvent: (String) -> Unit,
    selectedFilter: String
) {
    NavHost(navController = navController, startDestination = "list") {
        composable("list") {
            AdminEventGrid(onOpenDetail = { id -> navController.navigate("detail/$id") }, selectedFilter = selectedFilter)
        }

        composable(
            route = "detail/{eventId}",
            arguments = listOf(navArgument("eventId") { type = NavType.StringType })
        ) { backStackEntry ->
            val eventId = backStackEntry.arguments?.getString("eventId")
            if (eventId != null) {
                AdminEventDetailScreen(
                    eventId = eventId,
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> onEditEvent(id) }
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Event tidak ditemukan", color = Color.Red)
                }
            }
        }
    }
}

@Composable
fun AdminEventGrid(
    onOpenDetail: (String) -> Unit,
    selectedFilter: String
) {
    val firestore = FirebaseFirestore.getInstance()
    var events by remember { mutableStateOf<List<EventModel>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    val gridState = rememberLazyGridState()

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
            .addOnFailureListener {
                loading = false
            }
    }

    val filtered = events.filter { e ->
        if (selectedFilter == "Semua") true
        else getEventStatus(e.tanggalMulai, e.tanggalAkhir) == selectedFilter
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Box
        }

        // Grid: atur padding kecil kiri/kanan supaya gambar tidak terlalu 'menempel'
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = gridState,
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(6.dp)
        ) {
            items(filtered) { event ->
                AdminEventCardGrid(event = event, onOpenDetail = onOpenDetail)
            }
        }
    }
}

@Composable
fun AdminEventCardGrid(
    event: EventModel,
    onOpenDetail: (String) -> Unit
) {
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

    // Card dengan rounding; gambar full-cover agar menyatu dengan background
    Box(
        modifier = Modifier
            .height(180.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onOpenDetail(event.id) }
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = event.nama,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(modifier = Modifier.fillMaxSize().background(Color(0xFFBDBDBD)))
        }

        // overlay gradient untuk keterbacaan judul
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .align(Alignment.TopStart)
                .background(
                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent))
                )
        )

        Text(
            text = if (event.nama.length > 30) event.nama.take(30) + "..." else event.nama,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 10.dp, top = 8.dp)
        )
    }
}

@Composable
fun AdminEventDetailScreen(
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

    Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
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
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = Color.Gray.copy(alpha = 0.12f))) {
                        Text("Kembali", color = Color.Black)
                    }
                }
                Spacer(Modifier.height(12.dp))

                val bitmap = remember(e.gambarBase64) {
                    if (e.gambarBase64.isNotEmpty()) {
                        try {
                            val bytes = Base64.decode(e.gambarBase64, Base64.DEFAULT)
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        } catch (ex: Exception) { null }
                    } else null
                }
                val aspect = remember(bitmap) { bitmap?.let { it.width.toFloat() / it.height.toFloat() } ?: (16f/9f) }

                Box(modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspect)
                    .clip(RoundedCornerShape(12.dp))
                ) {
                    if (bitmap != null) {
                        Image(bitmap = bitmap.asImageBitmap(), contentDescription = e.nama, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                    } else {
                        Box(modifier = Modifier.fillMaxSize().background(Color(0xFFEEEEEE)), contentAlignment = Alignment.Center) {
                            Text("Tidak ada gambar", color = Color.Gray)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Text(text = e.nama, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                Text(text = "Deskripsi", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Text(text = if (e.deskripsi.isNotBlank()) e.deskripsi else "-", style = MaterialTheme.typography.bodyLarge)

                Spacer(Modifier.height(12.dp))
                Text(text = "Harga", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Text(text = "Rp ${e.harga}", style = MaterialTheme.typography.bodyLarge)

                Spacer(Modifier.height(12.dp))
                Text(text = "Stok", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Text(text = "${e.stok}", style = MaterialTheme.typography.bodyLarge)

                Spacer(Modifier.height(12.dp))
                Text(text = "Tanggal", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Text(text = "${e.tanggalMulai} — ${e.tanggalAkhir}", style = MaterialTheme.typography.bodyLarge)

                Spacer(Modifier.height(12.dp))
                Text(text = "Status", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                val status = getEventStatus(e.tanggalMulai, e.tanggalAkhir)
                val statusColor = when (status) {
                    "Belum dimulai" -> Color(0xFF1976D2)
                    "Sedang berlangsung" -> Color(0xFF388E3C)
                    "Sudah berakhir" -> Color(0xFFD32F2F)
                    else -> Color.DarkGray
                }
                Text(text = status, color = statusColor, style = MaterialTheme.typography.bodyLarge)

                Spacer(Modifier.height(20.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Button(onClick = { onEdit(e.id) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F), contentColor = Color.White)) {
                        Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit")
                        Spacer(Modifier.width(8.dp))
                        Text("Edit")
                    }
                }

                Spacer(Modifier.height(40.dp))
            }
        }
    }
}

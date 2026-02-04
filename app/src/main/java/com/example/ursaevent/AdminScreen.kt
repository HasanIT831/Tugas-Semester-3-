package com.example.ursaevent

import android.content.Context
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.google.firebase.firestore.FirebaseFirestore

// ===============================
// ADMIN SCREEN
// ===============================
@Composable
fun AdminScreen(
    onLogout: () -> Unit = {},
    onAddEvent: () -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE) }
    val savedDocId = remember { prefs.getString("current_doc", null) }

    var selectedMenu by rememberSaveable { mutableStateOf("Dashboard") }
    var selectedEventId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedTransaction by rememberSaveable { mutableStateOf<TransactionModel?>(null) }

    var userDisplay by remember { mutableStateOf("Pengguna") }
    val firestore = FirebaseFirestore.getInstance()

    var statusFilter by rememberSaveable { mutableStateOf("Semua") }
    var filterExpanded by remember { mutableStateOf(false) }

    val headerGradient = Brush.verticalGradient(listOf(Color(0xFFFF6B6B), Color(0xFFD32F2F)))
    val headerHeight = if (selectedMenu == "Dashboard") 230.dp else 180.dp

    // Ambil nama login Admin
    LaunchedEffect(savedDocId) {
        fetchAdminUser(firestore, savedDocId) { doc ->
            userDisplay = extractNameFromDoc(doc)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {

        // ---------- HEADER ----------
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerHeight)
                .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                .background(headerGradient)
                .align(Alignment.TopCenter)
                .zIndex(10f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(6.dp))
                Image(
                    painter = painterResource(id = R.drawable.logo),
                    contentDescription = "Logo Event",
                    modifier = Modifier.size(84.dp).clip(CircleShape)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Selamat Datang, $userDisplay",
                    style = MaterialTheme.typography.titleLarge.copy(color = Color.White)
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (selectedMenu == "Dashboard") {
                    AdminFilterBar(
                        status = statusFilter,
                        expanded = filterExpanded,
                        onExpandToggle = { filterExpanded = !filterExpanded },
                        onSelect = { newStatus ->
                            statusFilter = newStatus
                            filterExpanded = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // ---------- KONTEN ----------
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = when {
                        selectedTransaction != null -> headerHeight
                        selectedMenu == "Dashboard" -> headerHeight + 8.dp
                        else -> headerHeight - 15.dp
                    },
                    bottom = when {
                        selectedTransaction != null -> 0.dp
                        else -> 104.dp
                    }
                )
        ) {

            when {
                selectedTransaction != null -> {
                    DetailTransaksiTableScreen(
                        trx = selectedTransaction!!,
                        onBack = { selectedTransaction = null }
                    )
                }

                selectedMenu == "Dashboard" -> {
                    DashboardAdmin(
                        onEditEvent = { eventId ->
                            selectedEventId = eventId
                            selectedMenu = "Edit Event"
                        },
                        selectedFilter = statusFilter
                    )
                }

                selectedMenu == "Event" -> {
                    Event(modifier = Modifier.fillMaxSize())
                }

                selectedMenu == "Edit Event" && selectedEventId != null -> {
                    EditEventScreen(
                        eventId = selectedEventId!!,
                        onDone = {
                            selectedEventId = null
                            selectedMenu = "Dashboard"
                        }
                    )
                }

                selectedMenu == "Transaksi" -> {
                    TransactionTableScreen(
                        onTransactionClick = { trx ->
                            selectedTransaction = trx
                        }
                    )
                }
            }
        }

        // ---------- BOTTOM NAV ----------
        BottomNavBar(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp, vertical = 20.dp),

            selectedMenu = if (selectedTransaction != null) "" else selectedMenu,

            onMenuSelected = { menu ->
                selectedTransaction = null      // 🔥 RESET DETAIL
                selectedEventId = null
                selectedMenu = menu
                if (menu != "Dashboard") filterExpanded = false
            },

            onCenterClick = {
                selectedTransaction = null      // 🔥 RESET DETAIL
                selectedEventId = null
                selectedMenu = "Event"
                filterExpanded = false
                onAddEvent()
            },

            onTransactionClick = {
                selectedTransaction = null      // 🔥 RESET DETAIL
                selectedMenu = "Transaksi"
            },

            onLogout = {
                selectedTransaction = null
                onLogout()
            }
        )
    }
}
        // =============================
// FETCH USER
// =============================
private fun fetchAdminUser(
    firestore: FirebaseFirestore,
    savedDocId: String?,
    onFound: (com.google.firebase.firestore.DocumentSnapshot?) -> Unit
) {
    if (!savedDocId.isNullOrBlank()) {
        firestore.collection("login").document(savedDocId)
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) onFound(doc)
                else fetchFirstAdmin(firestore, onFound)
            }
            .addOnFailureListener { fetchFirstAdmin(firestore, onFound) }
    } else {
        fetchFirstAdmin(firestore, onFound)
    }
}

private fun fetchFirstAdmin(
    firestore: FirebaseFirestore,
    onFound: (com.google.firebase.firestore.DocumentSnapshot?) -> Unit
) {
    firestore.collection("login")
        .whereEqualTo("Role", "Admin")
        .limit(1)
        .get()
        .addOnSuccessListener { snap ->
            if (!snap.isEmpty) onFound(snap.documents[0])
            else firestore.collection("login").limit(1).get()
                .addOnSuccessListener { snap2 -> onFound(snap2.documents.firstOrNull()) }
                .addOnFailureListener { onFound(null) }
        }
        .addOnFailureListener { onFound(null) }
}

private fun extractNameFromDoc(doc: com.google.firebase.firestore.DocumentSnapshot?): String {
    if (doc == null) return "Pengguna"

    val nama = listOf("Nama", "nama", "Name", "name").firstNotNullOfOrNull { key -> doc.getString(key) }
    if (!nama.isNullOrBlank()) return nama.trim()

    val email = listOf("Email", "email").firstNotNullOfOrNull { key -> doc.getString(key) }
    if (!email.isNullOrBlank()) {
        val local = email.substringBefore("@").trim()
        val words = local.replace('.', ' ').replace('_', ' ').replace('-', ' ')
            .split(Regex("\\s+")).filter { it.isNotBlank() }
            .map { it.replaceFirstChar { c -> c.uppercase() } }
        return if (words.isEmpty()) "Pengguna" else words.joinToString(" ")
    }

    return "Pengguna"
}

// =============================
// FILTER BAR
// =============================
@Composable
fun AdminFilterBar(
    status: String,
    expanded: Boolean,
    onExpandToggle: () -> Unit,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        OutlinedButton(
            onClick = onExpandToggle,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
            border = BorderStroke(1.dp, Color.White),
            modifier = Modifier.fillMaxWidth().height(44.dp)
        ) {
            Text("Filter: $status", color = Color.White)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Color.White)
        }

        DropdownMenu(expanded = expanded, onDismissRequest = onExpandToggle) {
            listOf("Semua", "Belum dimulai", "Sedang berlangsung", "Sudah berakhir").forEach { option ->
                DropdownMenuItem(text = { Text(option) }, onClick = { onSelect(option) })
            }
        }
    }
}

// =============================
// BOTTOM NAV
// =============================
@Composable
fun BottomNavBar(
    modifier: Modifier = Modifier,
    selectedMenu: String,
    onMenuSelected: (String) -> Unit,
    onCenterClick: () -> Unit,
    onLogout: () -> Unit,
    onTransactionClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(24.dp))
            .shadow(8.dp, RoundedCornerShape(24.dp)),
        color = Color(0xFFD32F2F)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                NavIcon(
                    isSelected = selectedMenu == "Dashboard",
                    onClick = { onMenuSelected("Dashboard") },
                    icon = Icons.Default.Home,
                    contentDescription = "Dashboard"
                )
            }

            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                IconButton(onClick = { onCenterClick() }, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Default.InsertDriveFile, contentDescription = "Event", tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }

            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                IconButton(onClick = { onTransactionClick() }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.ReceiptLong, contentDescription = "Detail Transaksi", tint = Color.White, modifier = Modifier.size(26.dp))
                }
            }

            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                NavIcon(isSelected = false, onClick = { onLogout() }, icon = Icons.Default.ExitToApp, contentDescription = "Logout")
            }
        }
    }
}

@Composable
private fun NavIcon(
    isSelected: Boolean,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String
) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp).clip(CircleShape)) {
        if (isSelected) {
            Box(
                modifier = Modifier.fillMaxSize().clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.92f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription, tint = Color(0xFFD32F2F), modifier = Modifier.size(24.dp))
            }
        } else {
            Icon(icon, contentDescription, tint = Color.White, modifier = Modifier.size(24.dp))
        }
    }
}

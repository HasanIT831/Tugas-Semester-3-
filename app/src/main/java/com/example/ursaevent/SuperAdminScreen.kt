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
import com.google.firebase.firestore.DocumentSnapshot

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuperAdminScreen(
    userRole: String = "SuperAdmin",
    onLogout: () -> Unit = {}
) {
    /* ================= CONTEXT & PREF ================= */
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    }
    val savedDocId = remember { prefs.getString("current_doc", null) }

    val firestore = FirebaseFirestore.getInstance()

    /* ================= STATE ================= */
    var selectedMenu by rememberSaveable { mutableStateOf("Dashboard") }
    var selectedEventId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedTransaction by rememberSaveable { mutableStateOf<TransactionModel?>(null) }

    var userDisplay by remember { mutableStateOf("Pengguna") }

    var statusFilter by rememberSaveable { mutableStateOf("Semua") }
    var filterExpanded by rememberSaveable { mutableStateOf(false) }

    /* ================= HEADER HEIGHT (ASLI) ================= */
    val headerHeight = if (selectedMenu == "Dashboard") 230.dp else 180.dp

    /* ================= HELPER ================= */
    fun extractNameFromEmail(email: String): String =
        email.substringBefore("@")
            .replace('.', ' ')
            .replace('_', ' ')
            .replace('-', ' ')
            .split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
            .ifBlank { "Pengguna" }

    fun setDisplayFromDoc(doc: DocumentSnapshot?) {
        doc ?: return
        userDisplay =
            doc.getString("Nama")
                ?: doc.getString("nama")
                        ?: doc.getString("Name")
                        ?: doc.getString("name")
                        ?: doc.getString("Email")?.let(::extractNameFromEmail)
                        ?: "Pengguna"
    }

    /* ================= LOAD USER ================= */
    LaunchedEffect(savedDocId) {
        if (!savedDocId.isNullOrBlank()) {
            firestore.collection("login")
                .document(savedDocId)
                .get()
                .addOnSuccessListener { setDisplayFromDoc(it) }
                .addOnFailureListener {
                    fetchFirstSuperAdmin(firestore, ::setDisplayFromDoc)
                }
        } else {
            fetchFirstSuperAdmin(firestore, ::setDisplayFromDoc)
        }
    }

    /* ================= ROOT ================= */
    Box(modifier = Modifier.fillMaxSize()) {

        /* ================= HEADER ================= */
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(headerHeight)
                .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFFF6B6B), Color(0xFFD32F2F))
                    )
                )
                .align(Alignment.TopCenter)
                .zIndex(10f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(6.dp))

                Image(
                    painter = painterResource(id = R.drawable.logo),
                    contentDescription = "Logo Event",
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "Selamat Datang, $userDisplay",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )

                Spacer(Modifier.height(10.dp))

                if (selectedMenu == "Dashboard") {
                    FilterBar(
                        status = statusFilter,
                        expanded = filterExpanded,
                        onExpandToggle = { filterExpanded = !filterExpanded },
                        onSelect = {
                            statusFilter = it
                            filterExpanded = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        /* ================= CONTENT ================= */
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = headerHeight - 15.dp, bottom = 30.dp)
        ) {
            when {
                selectedTransaction != null -> {
                    DetailTransaksiTableScreen(
                        trx = selectedTransaction!!,
                        onBack = { selectedTransaction = null }
                    )
                }

                selectedMenu == "Dashboard" -> {
                    DashboardSuperAdmin(
                        userRole = userDisplay,
                        statusFilter = statusFilter,
                        onEditEvent = {
                            selectedEventId = it
                            selectedMenu = "Edit Event"
                        }
                    )
                }

                selectedMenu == "Event" -> {
                    Event(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 16.dp)
                    )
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

                selectedMenu == "User Management" -> {
                    UserManagementSuperAdmin()
                }

                selectedMenu == "Transaksi" -> {
                    TransactionTableScreen(
                        onTransactionClick = { selectedTransaction = it }
                    )
                }
            }
        }

        /* ================= BOTTOM NAV ================= */
        BottomNavBar(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = (-8).dp)   // 🔼 NAIKKAN SEDIKIT
                .padding(12.dp),
            selectedMenu = if (selectedTransaction != null) "" else selectedMenu,
            onMenuSelected = { menu ->
                selectedTransaction = null
                selectedEventId = null
                selectedMenu = menu
                if (menu != "Dashboard") filterExpanded = false
            },
            onLogout = onLogout
        )
    }
}

        /* ================= FIREBASE HELPER ================= */
fun fetchFirstSuperAdmin(
    firestore: FirebaseFirestore,
    onFound: (DocumentSnapshot?) -> Unit
) {
    firestore.collection("login")
        .whereEqualTo("Role", "SuperAdmin")
        .limit(1)
        .get()
        .addOnSuccessListener { onFound(it.documents.firstOrNull()) }
        .addOnFailureListener {
            firestore.collection("login")
                .limit(1)
                .get()
                .addOnSuccessListener { onFound(it.documents.firstOrNull()) }
                .addOnFailureListener { onFound(null) }
        }
}

/* ================= FILTER BAR ================= */
@Composable
fun FilterBar(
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
            border = BorderStroke(1.dp, Color.White),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            Text("Filter: $status", color = Color.White)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Default.ArrowDropDown, null, tint = Color.White)
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onExpandToggle
        ) {
            listOf(
                "Semua",
                "Belum dimulai",
                "Sedang berlangsung",
                "Sudah berakhir"
            ).forEach {
                DropdownMenuItem(
                    text = { Text(it) },
                    onClick = { onSelect(it) }
                )
            }
        }
    }
}

// -----------------------------
// BottomNavBar
// -----------------------------
@Composable
fun BottomNavBar(
    modifier: Modifier = Modifier,
    selectedMenu: String,
    onMenuSelected: (String) -> Unit,
    onLogout: () -> Unit
) {
    val barHeight = 64.dp
    Surface(
        modifier = modifier.fillMaxWidth().height(barHeight).clip(RoundedCornerShape(24.dp)).shadow(8.dp, RoundedCornerShape(24.dp)),
        color = Color(0xFFD32F2F)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val iconSize = 24.dp
            val hitbox = 48.dp

            // DASHBOARD
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                NavIcon(isSelected = selectedMenu == "Dashboard", onClick = { onMenuSelected("Dashboard") }, icon = Icons.Default.Home, contentDescription = "Dashboard")
            }

            // EVENT
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                IconButton(onClick = { onMenuSelected("Event") }, modifier = Modifier.size(56.dp)) {
                    Icon(imageVector = Icons.Default.InsertDriveFile, contentDescription = "Event", tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }

            // USER MANAGEMENT
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                NavIcon(isSelected = selectedMenu == "User Management", onClick = { onMenuSelected("User Management") }, icon = Icons.Default.Person, contentDescription = "User Management")
            }

            // TRANSAKSI
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                IconButton(onClick = { onMenuSelected("Transaksi") }, modifier = Modifier.size(48.dp)) {
                    Icon(imageVector = Icons.Default.ReceiptLong, contentDescription = "Detail Transaksi", tint = Color.White, modifier = Modifier.size(26.dp))
                }
            }

            // LOGOUT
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
    val hitbox = 48.dp
    val iconSize = 24.dp
    IconButton(onClick = onClick, modifier = Modifier.size(hitbox).clip(CircleShape)) {
        if (isSelected) {
            Box(modifier = Modifier.fillMaxSize().clip(CircleShape).background(Color.White.copy(alpha = 0.92f)), contentAlignment = Alignment.Center) {
                Icon(imageVector = icon, contentDescription = contentDescription, tint = Color(0xFFD32F2F), modifier = Modifier.size(iconSize))
            }
        } else {
            Icon(imageVector = icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(iconSize))
        }
    }
}

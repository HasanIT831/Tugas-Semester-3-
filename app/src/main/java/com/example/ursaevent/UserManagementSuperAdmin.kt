package com.example.ursaevent

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore
import com.example.ursaevent.customHash

@Composable
fun UserManagementSuperAdmin() {

    val context = LocalContext.current
    val firestore = FirebaseFirestore.getInstance()

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val roles = listOf("SuperAdmin", "Admin")
    var expanded by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf(roles.first()) }

    // 🌟 ❗ TIDAK ADA BACKGROUND DI SINI
    //    UserManagement mengikuti background dari SuperAdminScreen saja.

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {

        // Title pakai warna putih supaya cocok dengan background merah dari SuperAdminScreen
        Text(
            text = "👥 Manajemen Pengguna",
            style = MaterialTheme.typography.headlineSmall,
            color = Color.Black
        )

        Spacer(Modifier.height(20.dp))

        // 🌟 Card putih tetap ada supaya form terlihat jelas
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(6.dp)
        ) {

            Column(modifier = Modifier.padding(16.dp)) {

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))

                // 🔽 ROLE DROPDOWN
                Box {
                    OutlinedTextField(
                        value = selectedRole,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Role") },
                        trailingIcon = {
                            IconButton(onClick = { expanded = !expanded }) {
                                Icon(
                                    imageVector = if (expanded)
                                        Icons.Default.KeyboardArrowUp
                                    else Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Pilih Role"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expanded = true }
                    )

                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        roles.forEach { role ->
                            DropdownMenuItem(
                                text = { Text(role) },
                                onClick = {
                                    selectedRole = role
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = {
                        val emailTrimmed = email.trim()
                        val passwordTrimmed = password.trim()

                        if (emailTrimmed.isEmpty() || passwordTrimmed.isEmpty()) {
                            Toast.makeText(context, "⚠️ Lengkapi semua field", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        val hashedPassword = customHash(passwordTrimmed)

                        firestore.collection("login")
                            .whereEqualTo("Email", emailTrimmed)
                            .get()
                            .addOnSuccessListener { result ->
                                if (!result.isEmpty) {
                                    Toast.makeText(context, "⚠️ Email sudah terdaftar", Toast.LENGTH_SHORT).show()
                                } else {
                                    val user = hashMapOf(
                                        "Email" to emailTrimmed,
                                        "Password" to hashedPassword,
                                        "Role" to selectedRole
                                    )

                                    firestore.collection("login")
                                        .add(user)
                                        .addOnSuccessListener {
                                            Toast.makeText(context, "✅ User berhasil ditambahkan", Toast.LENGTH_SHORT).show()
                                            email = ""
                                            password = ""
                                            selectedRole = roles.first()
                                        }
                                        .addOnFailureListener {
                                            Toast.makeText(context, "❌ Gagal: ${it.message}", Toast.LENGTH_SHORT).show()
                                        }
                                }
                            }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Tambah User")
                }
            }
        }
    }
}

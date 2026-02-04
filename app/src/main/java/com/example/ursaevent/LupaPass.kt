package com.example.ursaevent

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun LupaPasswordScreen(
    onPasswordReset: () -> Unit,
    onBackToLogin: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmVisible by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val db = FirebaseFirestore.getInstance()

    // 🔒 Fungsi Validasi Password
    fun isPasswordValid(pass: String): Boolean {
        val hasUpper = pass.any { it.isUpperCase() }
        val hasDigit = pass.any { it.isDigit() }
        return pass.length >= 8 && hasUpper && hasDigit
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFF6B6B), Color(0xFFD32F2F))
                )
            )
            .padding(24.dp)
    ) {
        Card(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(8.dp),
            shape = MaterialTheme.shapes.medium
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Reset Password",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFD32F2F),
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    "Masukkan email dan password baru kamu.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = Color.Gray),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Email
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Password Baru
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password Baru") },
                    singleLine = true,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        val icon = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(imageVector = icon, contentDescription = null)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Konfirmasi Password
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Konfirmasi Password") },
                    singleLine = true,
                    visualTransformation = if (confirmVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        val icon = if (confirmVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff
                        IconButton(onClick = { confirmVisible = !confirmVisible }) {
                            Icon(imageVector = icon, contentDescription = null)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Tombol Reset Password
                Button(
                    onClick = {
                        if (email.isBlank() || password.isBlank() || confirmPassword.isBlank()) {
                            Toast.makeText(context, "Semua field harus diisi", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        // 🔍 Validasi Password Baru
                        if (!isPasswordValid(password)) {
                            Toast.makeText(
                                context,
                                "Password minimal 8 karakter, ada huruf besar & angka!",
                                Toast.LENGTH_LONG
                            ).show()
                            return@Button
                        }

                        if (password != confirmPassword) {
                            Toast.makeText(context, "Password dan konfirmasi tidak sama", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        loading = true
                        val hashedPassword = customHash(password.trim())

                        db.collection("login")
                            .whereEqualTo("Email", email.trim())
                            .get()
                            .addOnSuccessListener { result ->
                                loading = false
                                if (result.isEmpty) {
                                    Toast.makeText(context, "Email tidak ditemukan", Toast.LENGTH_SHORT).show()
                                } else {
                                    val userDoc = result.documents[0]
                                    val oldPassword = userDoc.getString("Password") ?: ""

                                    if (oldPassword == hashedPassword) {
                                        Toast.makeText(context, "Password tidak boleh sama dengan sebelumnya", Toast.LENGTH_SHORT).show()
                                        return@addOnSuccessListener
                                    }

                                    db.collection("login")
                                        .document(userDoc.id)
                                        .update("Password", hashedPassword)
                                        .addOnSuccessListener {
                                            Toast.makeText(context, "Password berhasil direset", Toast.LENGTH_SHORT).show()
                                            onPasswordReset()
                                        }
                                        .addOnFailureListener { e ->
                                            Toast.makeText(context, "Gagal reset password: ${e.message}", Toast.LENGTH_SHORT).show()
                                        }
                                }
                            }
                            .addOnFailureListener { e ->
                                loading = false
                                Toast.makeText(context, "Gagal akses database: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    enabled = !loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text("Reset Password", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Link ke Login
                val loginText = buildAnnotatedString {
                    append("Sudah punya akun? ")
                    pushStringAnnotation("LOGIN", "login")
                    withStyle(SpanStyle(color = Color(0xFFD32F2F), fontWeight = FontWeight.Bold)) {
                        append("Login")
                    }
                    pop()
                }

                ClickableText(
                    text = loginText,
                    onClick = { offset ->
                        loginText.getStringAnnotations("LOGIN", offset, offset)
                            .firstOrNull()?.let { onBackToLogin() }
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Color.Black,
                        textAlign = TextAlign.Center
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

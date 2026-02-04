package com.example.ursaevent

import android.util.Log
import android.widget.Toast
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
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun RegisterScreen(
    onRegisterSuccess: () -> Unit = {},
    onBackToLogin: () -> Unit = {}
) {
    // ================= STATE =================
    var nama by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val db = FirebaseFirestore.getInstance()

    // ================= VALIDASI PASSWORD =================
    fun isPasswordValid(pass: String): Boolean {
        val hasUpper = pass.any { it.isUpperCase() }
        val hasDigit = pass.any { it.isDigit() }
        return pass.length >= 8 && hasUpper && hasDigit
    }

    // ================= UI =================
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
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                // ================= TITLE =================
                Text(
                    text = "Daftar Akun",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD32F2F)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Buat akun baru untuk mulai menggunakan UrsaEvent.",
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                // ================= NAMA =================
                OutlinedTextField(
                    value = nama,
                    onValueChange = { nama = it },
                    label = { Text("Nama") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                // ================= EMAIL =================
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                // ================= PASSWORD =================
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation =
                        if (passwordVisible) VisualTransformation.None
                        else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible }
                        ) {
                            Icon(
                                imageVector =
                                    if (passwordVisible) Icons.Default.Visibility
                                    else Icons.Default.VisibilityOff,
                                contentDescription = null
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                // ================= KONFIRMASI PASSWORD =================
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Konfirmasi Password") },
                    singleLine = true,
                    visualTransformation =
                        if (confirmPasswordVisible) VisualTransformation.None
                        else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(
                            onClick = { confirmPasswordVisible = !confirmPasswordVisible }
                        ) {
                            Icon(
                                imageVector =
                                    if (confirmPasswordVisible) Icons.Default.Visibility
                                    else Icons.Default.VisibilityOff,
                                contentDescription = null
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(24.dp))

                // ================= BUTTON DAFTAR =================
                Button(
                    enabled = !loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD32F2F)
                    ),
                    onClick = {
                        if (nama.isBlank() || email.isBlank()
                            || password.isBlank() || confirmPassword.isBlank()
                        ) {
                            Toast.makeText(
                                context,
                                "Semua kolom harus diisi!",
                                Toast.LENGTH_SHORT
                            ).show()
                            return@Button
                        }

                        if (!isPasswordValid(password)) {
                            Toast.makeText(
                                context,
                                "Password minimal 8 karakter, huruf besar & angka!",
                                Toast.LENGTH_LONG
                            ).show()
                            return@Button
                        }

                        if (password != confirmPassword) {
                            Toast.makeText(
                                context,
                                "Password tidak sama!",
                                Toast.LENGTH_SHORT
                            ).show()
                            return@Button
                        }

                        loading = true

                        db.collection("login")
                            .whereEqualTo("Email", email.trim())
                            .get()
                            .addOnSuccessListener { result ->
                                if (!result.isEmpty) {
                                    loading = false
                                    Toast.makeText(
                                        context,
                                        "Akun sudah terdaftar",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    val userData = hashMapOf(
                                        "Nama" to nama.trim(),
                                        "Email" to email.trim(),
                                        "Password" to customHash(password.trim()),
                                        "Role" to "User"
                                    )

                                    db.collection("login")
                                        .add(userData)
                                        .addOnSuccessListener {
                                            loading = false
                                            Toast.makeText(
                                                context,
                                                "Pendaftaran berhasil!",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            onRegisterSuccess()
                                        }
                                        .addOnFailureListener {
                                            loading = false
                                            Toast.makeText(
                                                context,
                                                "Gagal mendaftar",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                }
                            }
                            .addOnFailureListener {
                                loading = false
                                Log.e("Firestore", "Error", it)
                                Toast.makeText(
                                    context,
                                    "Terjadi kesalahan",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                    }
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Text(
                            text = "Daftar",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ================= LINK LOGIN =================
                val annotated = buildAnnotatedString {
                    append("Sudah punya akun? ")
                    pushStringAnnotation("LOGIN", "")
                    withStyle(
                        SpanStyle(
                            color = Color(0xFFD32F2F),
                            fontWeight = FontWeight.Bold
                        )
                    ) {
                        append("Login")
                    }
                    pop()
                }

                ClickableText(
                    text = annotated,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        textAlign = TextAlign.Center,
                        fontSize = 15.sp
                    ),
                    onClick = { onBackToLogin() }
                )
            }
        }
    }
}

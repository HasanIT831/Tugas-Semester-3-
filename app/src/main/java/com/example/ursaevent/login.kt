package com.example.ursaevent

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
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
import android.util.Log

@Composable
fun LoginScreenUI(
    modifier: Modifier = Modifier,
    onRegisterClick: () -> Unit = {},
    onForgotClick: () -> Unit = {},
    onLoginSuccess: (String) -> Unit,
    onGoogleLoginClick: () -> Unit = {}
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }

    val db = FirebaseFirestore.getInstance()
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFFF6B6B), Color(0xFFD32F2F))
                )
            )
            .padding(24.dp)
    ) {
        Card(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .shadow(10.dp, shape = MaterialTheme.shapes.medium),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                // Logo & Judul (tidak berubah)
                Image(
                    painter = painterResource(id = R.drawable.logo),
                    contentDescription = "Logo UrsaEvent",
                    modifier = Modifier
                        .size(120.dp)
                        .padding(bottom = 8.dp)
                )

                Text(
                    text = "Selamat Datang di",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = Color.Gray,
                        fontWeight = FontWeight.Light
                    )
                )

                Text(
                    text = "URSAEVENT",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = Color(0xFFD32F2F),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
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

                // Password
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = if (passwordVisible)
                        VisualTransformation.None
                    else
                        PasswordVisualTransformation(),
                    trailingIcon = {
                        val icon = if (passwordVisible) {
                            Icons.Default.Visibility
                        } else {
                            Icons.Default.VisibilityOff
                        }
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = icon,
                                contentDescription = if (passwordVisible) {
                                    "Sembunyikan password"
                                } else {
                                    "Tampilkan password"
                                }
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Lupa Password
                val forgotText = buildAnnotatedString {
                    append("Lupa Password? ")
                    pushStringAnnotation(tag = "FORGOT", annotation = "forgot")
                    withStyle(
                        style = SpanStyle(
                            color = Color(0xFFD32F2F),
                            fontWeight = FontWeight.Bold
                        )
                    ) {
                        append("Forgot")
                    }
                    pop()
                }

                ClickableText(
                    text = forgotText,
                    onClick = { offset ->
                        forgotText.getStringAnnotations("FORGOT", offset, offset)
                            .firstOrNull()
                            ?.let { onForgotClick() }
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Color.Black,
                        textAlign = TextAlign.Center
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )

                // Tombol Login email/password
                Button(
                    onClick = {
                        if (email.isBlank() || password.isBlank()) {
                            Toast.makeText(
                                context,
                                "Email dan password wajib diisi",
                                Toast.LENGTH_SHORT
                            ).show()
                            return@Button
                        }

                        loading = true
                        val typedEmail = email.trim()
                        val typedPassword = password.trim()
                        val hashedInput = customHash(typedPassword)

                        // 1) Coba query langsung (fast path)
                        db.collection("login")
                            .whereEqualTo("Email", typedEmail)
                            .whereEqualTo("Password", hashedInput)
                            .get()
                            .addOnSuccessListener { result ->
                                loading = false
                                if (!result.isEmpty) {
                                    val userDoc = result.documents[0]
                                    handleLoginSuccess(
                                        context = context,
                                        prefs = prefs,
                                        userDoc = userDoc,
                                        onLoginSuccess = onLoginSuccess
                                    )
                                } else {
                                    // 2) coba query dengan lowercase field 'email' & 'password' (dalam kasus variasi nama field)
                                    loading = true
                                    db.collection("login")
                                        .whereEqualTo("email", typedEmail)
                                        .whereEqualTo("Password", hashedInput)
                                        .get()
                                        .addOnSuccessListener { r2 ->
                                            loading = false
                                            if (!r2.isEmpty) {
                                                val userDoc = r2.documents[0]
                                                handleLoginSuccess(
                                                    context = context,
                                                    prefs = prefs,
                                                    userDoc = userDoc,
                                                    onLoginSuccess = onLoginSuccess
                                                )
                                            } else {
                                                // 3) fallback: scan seluruh koleksi cari doc yang punya field value == email
                                                Log.d("LoginScreen", "Initial queries empty — doing full scan fallback")
                                                loading = true
                                                db.collection("login")
                                                    .get()
                                                    .addOnSuccessListener { allSnap ->
                                                        loading = false
                                                        var matched: com.google.firebase.firestore.DocumentSnapshot? = null
                                                        for (doc in allSnap.documents) {
                                                            // cari apakah dokumen ini mengandung email pada salah satu field string
                                                            val foundEmailField = doc.data?.values
                                                                ?.filterIsInstance<String>()
                                                                ?.firstOrNull { it.equals(typedEmail, ignoreCase = true) }

                                                            if (foundEmailField != null) {
                                                                // cek password cocok (bandingkan stored password)
                                                                val storedPwd = doc.getString("Password") ?: doc.getString("password")
                                                                val storedPwdPlain = doc.getString("plainPassword") // kalau ada
                                                                val passwordMatches =
                                                                    (storedPwd != null && (storedPwd == hashedInput || storedPwd == typedPassword)) ||
                                                                            (storedPwdPlain != null && storedPwdPlain == typedPassword)

                                                                if (passwordMatches) {
                                                                    matched = doc
                                                                    break
                                                                }
                                                                // jika email cocok tapi password tidak cocok, lewati
                                                            }
                                                        }

                                                        if (matched != null) {
                                                            handleLoginSuccess(
                                                                context = context,
                                                                prefs = prefs,
                                                                userDoc = matched,
                                                                onLoginSuccess = onLoginSuccess
                                                            )
                                                        } else {
                                                            Toast.makeText(
                                                                context,
                                                                "Email atau password salah",
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        }
                                                    }
                                                    .addOnFailureListener { e ->
                                                        loading = false
                                                        Toast.makeText(
                                                            context,
                                                            "Gagal membaca database: ${e.message}",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                            }
                                        }
                                        .addOnFailureListener { e ->
                                            loading = false
                                            Toast.makeText(
                                                context,
                                                "Gagal login: ${e.message}",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                }
                            }
                            .addOnFailureListener { e ->
                                loading = false
                                Toast.makeText(
                                    context,
                                    "Gagal login: ${e.message}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = MaterialTheme.shapes.medium,
                    enabled = !loading
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = "Login",
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ... (sisa UI sama seperti sebelumnya: pembatas, Google Login, register link) ...
                // Pembatas
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Divider(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.dp),
                        color = Color.LightGray
                    )
                    Text(
                        text = "  atau  ",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray)
                    )
                    Divider(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.dp),
                        color = Color.LightGray
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Tombol Login Google
                OutlinedButton(
                    onClick = { onGoogleLoginClick() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = MaterialTheme.shapes.medium,
                    border = ButtonDefaults.outlinedButtonBorder
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.google),
                        contentDescription = "Login dengan Google",
                        modifier = Modifier
                            .size(24.dp)
                            .padding(end = 8.dp)
                    )

                    Text(
                        text = "Login dengan Google",
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Link Register
                val registerText = buildAnnotatedString {
                    append("Belum punya akun? ")
                    pushStringAnnotation(tag = "REGISTER", annotation = "register")
                    withStyle(
                        style = SpanStyle(
                            color = Color(0xFFD32F2F),
                            fontWeight = FontWeight.Bold
                        )
                    ) {
                        append("Daftar")
                    }
                    pop()
                }

                ClickableText(
                    text = registerText,
                    onClick = { offset ->
                        registerText.getStringAnnotations("REGISTER", offset, offset)
                            .firstOrNull()
                            ?.let { onRegisterClick() }
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Color.Black,
                        textAlign = TextAlign.Center
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )
            }
        }
    }
}

/** helper untuk menyelesaikan login sukses: simpan current_doc + panggil callback */
private fun handleLoginSuccess(
    context: Context,
    prefs: android.content.SharedPreferences,
    userDoc: com.google.firebase.firestore.DocumentSnapshot,
    onLoginSuccess: (String) -> Unit
) {
    val role = userDoc.getString("Role") ?: "User"
    val docId = userDoc.id

    // 🔴 TAMBAHKAN INI (WAJIB)
    val email = userDoc.getString("Email")
        ?: userDoc.getString("email")

    prefs.edit()
        .putString("current_doc", docId)
        .putString("login_provider", "manual")   // ✅ penting
        .putString("logged_in_email", email)     // ✅ penting
        .apply()

    Log.d(
        "LoginScreen",
        "Login success. provider=manual, email=$email, docId=$docId"
    )

    Toast.makeText(context, "Login sebagai $role", Toast.LENGTH_SHORT).show()
    onLoginSuccess(role)
}


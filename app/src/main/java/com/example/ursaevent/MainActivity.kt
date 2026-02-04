package com.example.ursaevent

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.example.ursaevent.ui.theme.UrsaEventTheme
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import android.content.Context

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            UrsaEventTheme {
                Surface {

                    val context = LocalContext.current

                    // Firebase
                    val auth = remember { FirebaseAuth.getInstance() }
                    val db = remember { FirebaseFirestore.getInstance() }

                    var currentScreen by remember { mutableStateOf("Login") }
                    var userRole by remember { mutableStateOf("") }

                    // --- Konfigurasi Google Sign-In ---
                    val googleSignInClient = remember {
                        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                            .requestIdToken(context.getString(R.string.default_web_client_id))
                            .requestEmail()
                            .build()

                        GoogleSignIn.getClient(context, gso)
                    }

                    // Navigasi berdasarkan role
                    val navigateByRole: (String) -> Unit = { role ->
                        userRole = role
                        currentScreen = when (role) {
                            "SuperAdmin" -> "SuperAdmin"
                            "Admin" -> "Admin"
                            else -> "User"
                        }
                    }

                    // Fungsi auth Google + simpan ke Firestore
                    val firebaseAuthWithGoogle: (String) -> Unit = { idToken ->
                        val credential = GoogleAuthProvider.getCredential(idToken, null)
                        auth.signInWithCredential(credential)
                            .addOnCompleteListener { task ->
                                if (task.isSuccessful) {
                                    val user = auth.currentUser
                                    if (user != null) {
                                        val uid = user.uid
                                        val email = user.email ?: ""
                                        val name = user.displayName ?: ""

                                        val data = hashMapOf(
                                            "Email" to email,
                                            "Password" to "",          // tidak ada password manual
                                            "Role" to "User",          // default
                                            "Provider" to "google",    // pembeda login Google
                                            "Nama" to name
                                        )

                                        db.collection("login")
                                            .document(uid)
                                            .set(data, SetOptions.merge())
                                            .addOnSuccessListener {

                                                // 🔴 TAMBAHKAN BLOK INI
                                                val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                                                prefs.edit()
                                                    .putString("login_provider", "google")
                                                    .putString("logged_in_email", email)
                                                    .apply()

                                                Toast.makeText(
                                                    context,
                                                    "Login Google berhasil",
                                                    Toast.LENGTH_SHORT
                                                ).show()

                                                navigateByRole("User")
                                            }

                                            .addOnFailureListener { e ->
                                                Toast.makeText(
                                                    context,
                                                    "Gagal simpan ke Firestore: ${e.message}",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                    }
                                } else {
                                    Toast.makeText(
                                        context,
                                        "Firebase auth gagal: ${task.exception?.message}",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                    }

                    // Launcher untuk Google Sign-In
                    val googleLauncher =
                        rememberLauncherForActivityResult(
                            contract = ActivityResultContracts.StartActivityForResult()
                        ) { result ->
                            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                            try {
                                val account = task.getResult(ApiException::class.java)
                                val idToken = account.idToken
                                if (idToken != null) {
                                    firebaseAuthWithGoogle(idToken)
                                } else {
                                    Toast.makeText(
                                        context,
                                        "Token Google null",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            } catch (e: ApiException) {
                                Toast.makeText(
                                    context,
                                    "Google sign in gagal: ${e.message}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }

                    // --- Routing Screen ---
                    when (currentScreen) {

                        "Login" -> LoginScreenUI(
                            onLoginSuccess = { role ->
                                navigateByRole(role)
                            },
                            onRegisterClick = { currentScreen = "Register" },
                            onForgotClick = { currentScreen = "LupaPassword" },
                            onGoogleLoginClick = {
                                val intent = googleSignInClient.signInIntent
                                googleLauncher.launch(intent)
                            }
                        )

                        "Register" -> RegisterScreen(
                            onRegisterSuccess = { currentScreen = "Login" },
                            onBackToLogin = { currentScreen = "Login" }
                        )

                        "LupaPassword" -> LupaPasswordScreen(
                            onPasswordReset = { currentScreen = "Login" },
                            onBackToLogin = { currentScreen = "Login" }
                        )

                        "SuperAdmin" -> SuperAdminScreen(
                            userRole = userRole,
                            onLogout = { currentScreen = "Login" }
                        )

                        "Admin" -> AdminScreen(
                            onLogout = { currentScreen = "Login" }
                        )

                        "User" -> UserScreen(
                            onLogout = { currentScreen = "Login" }
                        )
                    }
                }
            }
        }
    }
}

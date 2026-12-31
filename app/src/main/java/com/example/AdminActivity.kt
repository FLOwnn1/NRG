package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.authStateFlow
import com.example.data.repository.AdminRepository
import com.example.data.repository.isVerifiedAdminUser
import com.example.ui.screens.AdminAppRoot
import com.example.ui.theme.AzCanliTheme
import com.example.ui.viewmodel.AdminViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class AdminActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            AzCanliTheme {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val credentialManager = remember(context) { CredentialManager.create(context) }
                val auth = remember { Firebase.auth }
                val currentUser by remember(auth) { auth.authStateFlow() }
                    .collectAsStateWithLifecycle(initialValue = auth.currentUser)

                LaunchedEffect(Unit) {
                    attemptAutoSignIn(context, credentialManager, scope)
                }

                val adminViewModel: AdminViewModel? = if (isVerifiedAdminUser(currentUser)) {
                    val repo = remember(context) { AdminRepository(context) }
                    viewModel(
                        key = "admin_${currentUser?.uid}",
                        factory = object : ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                return AdminViewModel(repo) as T
                            }
                        },
                    )
                } else {
                    null
                }

                AdminAppRoot(
                    currentUser = currentUser,
                    viewModel = adminViewModel,
                )
            }
        }
    }
}

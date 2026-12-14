package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FirebaseSnapAiRepository
import com.example.data.FirestoreAssetRepository
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutFromSnapStudio
import com.example.ui.SnapStudioApp
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.SnapStudioTheme
import com.example.viewmodel.SnapStudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // CRITICAL: Initialize Firebase App Check FIRST before setContent, ViewModels, or Firebase AI Logic calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            SnapStudioTheme {
                SnapStudioRoot()
            }
        }
    }
}

@Composable
private fun SnapStudioRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                // Firebase.auth.authStateFlow() automatically transitions to the signed-in workspace.
            }
        )
    } else {
        key(user.uid) {
            val uid = user.uid
            val displayName = user.displayName
            val photoUrl = user.photoUrl?.toString()

            val studioViewModel: SnapStudioViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        SnapStudioViewModel(
                            assetRepository = FirestoreAssetRepository(db),
                            currentUserId = uid,
                            userDisplayName = displayName,
                            userPhotoUrl = photoUrl,
                            aiRepository = FirebaseSnapAiRepository()
                        )
                    }
                }
            )

            SnapStudioApp(
                viewModel = studioViewModel,
                userDisplayName = displayName,
                onSignOut = {
                    signOutFromSnapStudio(
                        credentialManager = credentialManager,
                        scope = scope
                    )
                }
            )
        }
    }
}

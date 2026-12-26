package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

const val BOOTSTRAP_DKM_EMAIL = "joeystokes3415@gmail.com"

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
): Job? {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return null
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return null
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id).trim()
    } catch (_: Exception) {
        onUnauthenticated()
        return null
    }
    if (clientId.isEmpty()) {
        onUnauthenticated()
        return null
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    return scope.launch {
        try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d("Auth", "Silent auto sign-in unavailable (${e::class.java.simpleName}): ${e.message}")
            onUnauthenticated()
        }
    }
}

private fun formatGoogleSignInError(e: Exception): String = when (e) {
    is NoCredentialException ->
        "Tidak ada akun Google yang tersedia di perangkat ini. Pastikan Anda sudah login akun Google di Pengaturan perangkat."
    is GetCredentialProviderConfigurationException ->
        "Layanan Google Sign-In belum dikonfigurasi dengan benar (periksa SHA-1/OAuth atau perbarui Google Play Services)."
    is GetCredentialUnsupportedException ->
        "Perangkat ini tidak mendukung Credential Manager untuk login Google."
    is GetCredentialInterruptedException ->
        "Proses login Google terinterupsi. Silakan ketuk tombol Masuk dengan Google lagi."
    is GoogleIdTokenParsingException ->
        "Token login Google tidak dapat dibaca. Silakan coba lagi."
    is FirebaseNetworkException ->
        "Tidak ada koneksi internet. Periksa jaringan Anda lalu coba lagi."
    is FirebaseAuthException -> when (e.errorCode) {
        "ERROR_OPERATION_NOT_ALLOWED" ->
            "Provider login Google belum diaktifkan di Firebase Console."
        "ERROR_INVALID_CREDENTIAL" ->
            "Kredensial Google tidak valid atau kedaluwarsa. Silakan coba masuk lagi."
        "ERROR_USER_DISABLED" ->
            "Akun Google ini telah dinonaktifkan."
        else ->
            "Autentikasi Firebase gagal (${e.errorCode}): ${e.localizedMessage ?: "silakan coba lagi."}"
    }
    is GetCredentialException ->
        "Gagal mengambil akun Google (${e.type}). Periksa akun Google & kecocokan SHA-1 APK."
    else ->
        e.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Gagal masuk dengan Google. Silakan coba lagi."
}

private fun isConfigurationCancellationMessage(message: String?): Boolean {
    if (message.isNullOrBlank()) return false
    val lower = message.lowercase()
    return lower.contains("developer") ||
        lower.contains("28444") ||
        lower.contains("10:") ||
        lower.contains("sha") ||
        lower.contains("signature") ||
        lower.contains("oauth") ||
        lower.contains("client id") ||
        lower.contains("reauth")
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Tidak dapat membuka Google Sign-In tanpa konteks Activity.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id).trim()
    } catch (_: Exception) {
        onAuthError("Konfigurasi Google Sign-In belum tersedia (default_web_client_id tidak ditemukan).")
        return
    }
    if (clientId.isEmpty()) {
        onAuthError("Konfigurasi Google Sign-In kosong (default_web_client_id belum terisi).")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Tipe kredensial Google tidak dikenali.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            if (isConfigurationCancellationMessage(e.message)) {
                onAuthError(
                    "Login Google dibatalkan oleh sistem karena ketidakcocokan sertifikat SHA-1 / konfigurasi OAuth APK. " +
                        "Pastikan aplikasi dibangun dengan debug.keystore yang terdaftar di Firebase."
                )
            } else {
                onAuthCancelled()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed (${e::class.java.simpleName})", e)
            onAuthError(formatGoogleSignInError(e))
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onBeforeSignOut: suspend () -> Unit = {},
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                onBeforeSignOut()
            } catch (e: Exception) {
                Log.w("Auth", "Failed before-signout hook: ${e.message}")
            }
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

fun isCurrentUserBootstrapAdmin(): Boolean {
    val user = Firebase.auth.currentUser ?: return false
    return user.isEmailVerified && user.email.equals(BOOTSTRAP_DKM_EMAIL, ignoreCase = true)
}

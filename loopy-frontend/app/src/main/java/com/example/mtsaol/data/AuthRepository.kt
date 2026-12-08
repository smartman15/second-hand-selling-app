package com.example.mtsaol.data

import android.content.Context
import android.util.Base64
import android.util.Patterns
import com.example.mtsaol.data.remote.LoginRequest
import com.example.mtsaol.data.remote.NetworkModule
import com.example.mtsaol.data.remote.NetworkResult
import com.example.mtsaol.data.remote.RegisterRequest
import com.example.mtsaol.data.remote.safeApiCall
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom

sealed class AuthResult {
    data class Success(val user: UserAccount, val message: String) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

class AuthRepository private constructor(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val tokenManager = NetworkModule.getTokenManager(context.applicationContext)
    private val apiService = NetworkModule.apiService

    private val _currentUser = MutableStateFlow<UserAccount?>(null)
    val currentUser: StateFlow<UserAccount?> = _currentUser.asStateFlow()

    init {
        restoreSession()
    }

    private fun restoreSession() {
        val activeUserId = prefs.getString(KEY_ACTIVE_USER_ID, null) ?: return
        val users = loadAllUsers()
        _currentUser.value = users.find { it.id == activeUserId }
    }

    fun register(
        fullName: String,
        email: String,
        phone: String,
        location: String,
        password: String,
        confirmPassword: String
    ): AuthResult {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim().lowercase()
        val cleanPhone = phone.trim()
        val cleanLocation = location.trim().ifEmpty { "Jakarta Selatan" }

        if (cleanName.isEmpty()) {
            return AuthResult.Error("Nama lengkap wajib diisi.")
        }
        if (cleanName.length < 3) {
            return AuthResult.Error("Nama lengkap minimal 3 karakter.")
        }
        if (cleanEmail.isEmpty()) {
            return AuthResult.Error("Alamat email wajib diisi.")
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return AuthResult.Error("Format alamat email tidak valid.")
        }
        if (password.isEmpty()) {
            return AuthResult.Error("Password wajib diisi.")
        }
        if (password.length < 6) {
            return AuthResult.Error("Password minimal 6 karakter.")
        }
        if (!password.any { it.isDigit() } || !password.any { it.isLetter() }) {
            return AuthResult.Error("Password harus mengandung kombinasi huruf dan angka.")
        }
        if (confirmPassword != password) {
            return AuthResult.Error("Konfirmasi password tidak cocok dengan password.")
        }

        val users = loadAllUsers().toMutableList()
        if (users.any { it.email.equals(cleanEmail, ignoreCase = true) }) {
            return AuthResult.Error("Email sudah terdaftar. Silakan gunakan email lain atau Sign In.")
        }

        val salt = generateSalt()
        val hash = hashPassword(password, salt)

        val newUser = UserAccount(
            fullName = cleanName,
            email = cleanEmail,
            phone = cleanPhone,
            location = cleanLocation,
            bio = "Member Loopy sejak 2026",
            passwordHash = hash,
            passwordSalt = salt
        )

        users.add(newUser)
        saveAllUsers(users)

        // Tidak langsung login; pengguna diarahkan ke Sign In sesuai alur wajib
        return AuthResult.Success(newUser, "Registrasi berhasil! Silakan Sign In menggunakan akun Anda.")
    }

    fun login(email: String, password: String): AuthResult {
        val cleanEmail = email.trim().lowercase()

        if (cleanEmail.isEmpty()) {
            return AuthResult.Error("Email wajib diisi.")
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return AuthResult.Error("Format email tidak valid.")
        }
        if (password.isEmpty()) {
            return AuthResult.Error("Password wajib diisi.")
        }

        val users = loadAllUsers()
        val user = users.find { it.email.equals(cleanEmail, ignoreCase = true) }
            ?: return AuthResult.Error("Akun dengan email tersebut belum terdaftar.")

        val computedHash = hashPassword(password, user.passwordSalt)
        if (computedHash != user.passwordHash) {
            return AuthResult.Error("Password yang Anda masukkan salah.")
        }

        prefs.edit().putString(KEY_ACTIVE_USER_ID, user.id).apply()
        _currentUser.value = user
        return AuthResult.Success(user, "Login berhasil. Selamat datang kembali, ${user.fullName}!")
    }

    suspend fun registerRemote(
        fullName: String,
        email: String,
        password: String,
        confirmPassword: String,
        username: String? = null,
        dateOfBirth: String? = null
    ): AuthResult {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim().lowercase()

        if (cleanName.isEmpty()) return AuthResult.Error("Nama lengkap wajib diisi.")
        if (cleanName.length < 2) return AuthResult.Error("Nama lengkap minimal 2 karakter.")
        if (cleanEmail.isEmpty()) return AuthResult.Error("Alamat email wajib diisi.")
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return AuthResult.Error("Format alamat email tidak valid.")
        }
        if (password.length < 8) {
            return AuthResult.Error("Password minimal 8 karakter.")
        }
        if (!password.any { it.isUpperCase() } || !password.any { it.isLowerCase() } || !password.any { it.isDigit() }) {
            return AuthResult.Error("Password harus mengandung huruf besar, huruf kecil, dan angka.")
        }
        if (confirmPassword != password) {
            return AuthResult.Error("Konfirmasi password tidak cocok dengan password.")
        }

        val derivedUsername = (username?.trim()?.takeIf { it.isNotEmpty() } ?: deriveUsernameFromEmail(cleanEmail))
        val request = RegisterRequest(
            username = derivedUsername,
            email = cleanEmail,
            password = password,
            name = cleanName,
            dateOfBirth = dateOfBirth
        )

        return when (val result = safeApiCall { apiService.register(request) }) {
            is NetworkResult.Success -> {
                val userAccount = result.data.user.toUserAccount()
                // Tidak langsung login; pengguna diarahkan ke Sign In sesuai alur UI
                AuthResult.Success(userAccount, "Registrasi berhasil! Silakan Sign In menggunakan akun Anda.")
            }
            is NetworkResult.Error -> AuthResult.Error(parseBackendError(result))
        }
    }

    suspend fun loginRemote(identifier: String, password: String): AuthResult {
        val cleanIdentifier = identifier.trim()
        if (cleanIdentifier.isEmpty()) return AuthResult.Error("Email atau username wajib diisi.")
        if (password.isEmpty()) return AuthResult.Error("Password wajib diisi.")

        val request = LoginRequest(identifier = cleanIdentifier, password = password)
        return when (val result = safeApiCall { apiService.login(request) }) {
            is NetworkResult.Success -> {
                tokenManager.saveTokens(result.data.accessToken, result.data.refreshToken)
                val userAccount = result.data.user.toUserAccount()
                prefs.edit().putString(KEY_ACTIVE_USER_ID, userAccount.id).apply()
                _currentUser.value = userAccount
                AuthResult.Success(userAccount, "Login berhasil. Selamat datang kembali, ${userAccount.fullName}!")
            }
            is NetworkResult.Error -> AuthResult.Error(parseBackendError(result))
        }
    }

    suspend fun fetchCurrentUser(): AuthResult {
        if (!tokenManager.hasTokens()) {
            return AuthResult.Error("Sesi login tidak ditemukan.")
        }
        return when (val result = safeApiCall { apiService.getMe() }) {
            is NetworkResult.Success -> {
                val userAccount = result.data.toUserAccount()
                prefs.edit().putString(KEY_ACTIVE_USER_ID, userAccount.id).apply()
                _currentUser.value = userAccount
                AuthResult.Success(userAccount, "Sesi berhasil dipulihkan.")
            }
            is NetworkResult.Error -> {
                if (result.code == 401) {
                    tokenManager.clearTokens()
                    prefs.edit().remove(KEY_ACTIVE_USER_ID).apply()
                    _currentUser.value = null
                }
                AuthResult.Error(parseBackendError(result))
            }
        }
    }

    suspend fun logoutRemote() {
        if (tokenManager.hasTokens()) {
            safeApiCall { apiService.logout() }
        }
        tokenManager.clearTokens()
        prefs.edit().remove(KEY_ACTIVE_USER_ID).apply()
        _currentUser.value = null
    }

    fun hasActiveToken(): Boolean = tokenManager.hasTokens()

    private fun deriveUsernameFromEmail(email: String): String {
        val localPart = email.substringBefore("@")
            .replace(Regex("[^a-zA-Z0-9_]"), "_")
            .trim('_')
        val base = if (localPart.length >= 3) localPart else "user_${localPart.ifEmpty { "loopy" }}"
        return base.take(30)
    }

    private fun parseBackendError(error: NetworkResult.Error): String {
        val rawBody = error.errorBody
        if (!rawBody.isNullOrBlank()) {
            try {
                val json = JSONObject(rawBody)
                val msg = json.opt("message")
                if (msg is JSONArray && msg.length() > 0) {
                    return (0 until msg.length()).joinToString("\n") { msg.getString(it) }
                }
                if (msg is String && msg.isNotBlank()) {
                    return msg
                }
            } catch (_: Exception) {
                // Fallback ke pesan default di bawah
            }
        }
        return when (error.code) {
            401 -> "Email/username atau password salah, atau sesi telah berakhir."
            409 -> "Email atau username sudah terdaftar."
            400 -> "Data yang dimasukkan tidak valid."
            else -> error.message
        }
    }

    fun updateProfile(
        fullName: String,
        phone: String,
        location: String,
        bio: String
    ): AuthResult {
        val active = _currentUser.value ?: return AuthResult.Error("Sesi login tidak ditemukan.")
        val cleanName = fullName.trim()
        val cleanLocation = location.trim()

        if (cleanName.length < 3) {
            return AuthResult.Error("Nama lengkap minimal 3 karakter.")
        }
        if (cleanLocation.isEmpty()) {
            return AuthResult.Error("Lokasi wajib diisi.")
        }

        val updated = active.copy(
            fullName = cleanName,
            phone = phone.trim(),
            location = cleanLocation,
            bio = bio.trim()
        )

        val users = loadAllUsers().map { if (it.id == active.id) updated else it }
        saveAllUsers(users)
        _currentUser.value = updated
        return AuthResult.Success(updated, "Profil berhasil diperbarui.")
    }

    fun logout() {
        prefs.edit().remove(KEY_ACTIVE_USER_ID).apply()
        _currentUser.value = null
    }

    fun getAllUsers(): List<UserAccount> = loadAllUsers()

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private fun hashPassword(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val combined = "$salt:$password".toByteArray(Charsets.UTF_8)
        val hashed = digest.digest(combined)
        return Base64.encodeToString(hashed, Base64.NO_WRAP)
    }

    private fun loadAllUsers(): List<UserAccount> {
        val raw = prefs.getString(KEY_USERS_JSON, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<UserAccount>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    UserAccount(
                        id = obj.getString("id"),
                        fullName = obj.getString("fullName"),
                        email = obj.getString("email"),
                        phone = obj.optString("phone", ""),
                        location = obj.optString("location", "Jakarta Selatan"),
                        bio = obj.optString("bio", ""),
                        passwordHash = obj.getString("passwordHash"),
                        passwordSalt = obj.getString("passwordSalt"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun saveAllUsers(users: List<UserAccount>) {
        val arr = JSONArray()
        users.forEach { u ->
            val obj = JSONObject().apply {
                put("id", u.id)
                put("fullName", u.fullName)
                put("email", u.email)
                put("phone", u.phone)
                put("location", u.location)
                put("bio", u.bio)
                put("passwordHash", u.passwordHash)
                put("passwordSalt", u.passwordSalt)
                put("createdAt", u.createdAt)
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_USERS_JSON, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "loopy_auth_prefs"
        private const val KEY_USERS_JSON = "registered_users_v2"
        private const val KEY_ACTIVE_USER_ID = "active_user_id"

        @Volatile
        private var INSTANCE: AuthRepository? = null

        fun getInstance(context: Context): AuthRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AuthRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
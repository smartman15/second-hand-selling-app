package com.example.mtsaol.data

import android.content.Context
import android.util.Base64
import android.util.Patterns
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
package com.example.mtsaol.data.remote

import com.example.mtsaol.data.UserAccount

data class RegisterRequest(
    val username: String,
    val email: String,
    val password: String,
    val name: String,
    val dateOfBirth: String? = null
)

data class LoginRequest(
    val identifier: String,
    val password: String
)

data class RefreshTokenRequest(
    val refreshToken: String
)

data class BackendUserDto(
    val userId: String,
    val username: String,
    val email: String,
    val name: String,
    val dateOfBirth: String? = null,
    val role: String = "USER",
    val createdAt: String = ""
) {
    fun toUserAccount(): UserAccount = UserAccount(
        id = userId,
        fullName = name,
        email = email,
        phone = "",
        location = "Jakarta Selatan",
        bio = "@$username • Member Loopy"
    )
}

data class AuthResponseDto(
    val accessToken: String,
    val refreshToken: String,
    val user: BackendUserDto
)

data class AuthTokensDto(
    val accessToken: String,
    val refreshToken: String
)

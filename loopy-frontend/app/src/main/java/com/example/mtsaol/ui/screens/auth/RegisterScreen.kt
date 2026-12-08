package com.example.mtsaol.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mtsaol.R
import com.example.mtsaol.data.AuthResult
import com.example.mtsaol.ui.theme.LoopyBgCream
import com.example.mtsaol.ui.theme.LoopyDarkTeal
import com.example.mtsaol.ui.theme.LoopyInputBorder
import com.example.mtsaol.ui.theme.LoopyRedText
import com.example.mtsaol.ui.theme.LoopyTextDark
import com.example.mtsaol.ui.theme.LoopyTextMuted
import com.example.mtsaol.ui.viewmodel.MainViewModel

@Composable
fun RegisterScreen(
    viewModel: MainViewModel,
    onRegisterSuccessToLogin: () -> Unit,
    onNavigateBackToLogin: () -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LoopyBgCream)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp)
    ) {
        // Header Logo Loopy (Ikon Tas Belanja + Teks Loopy rata kiri)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(id = R.drawable.loopy_brand_logo),
                contentDescription = "Loopy Logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Loopy",
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = LoopyDarkTeal
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Judul & Subjudul
        Text(
            text = "Create an Account",
            fontSize = 23.sp,
            fontWeight = FontWeight.ExtraBold,
            color = LoopyDarkTeal
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Access your account to manage orders, save your favorites, and enjoy personalized.",
            fontSize = 12.sp,
            color = LoopyTextMuted,
            lineHeight = 18.sp
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Full Name
        Text(
            text = "Full Name",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = LoopyTextDark
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it; errorMessage = null },
            placeholder = { Text("Nama Lengkap", fontSize = 13.sp, color = LoopyTextMuted) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = null,
                    tint = LoopyTextMuted,
                    modifier = Modifier.size(18.dp)
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = LoopyDarkTeal,
                unfocusedBorderColor = LoopyInputBorder
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Email
        Text(
            text = "Email",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = LoopyTextDark
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = email,
            onValueChange = { email = it; errorMessage = null },
            placeholder = { Text("nama@gmail.com", fontSize = 13.sp, color = LoopyTextMuted) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Email,
                    contentDescription = null,
                    tint = LoopyTextMuted,
                    modifier = Modifier.size(18.dp)
                )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = LoopyDarkTeal,
                unfocusedBorderColor = LoopyInputBorder
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Password
        Text(
            text = "Password",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = LoopyTextDark
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; errorMessage = null },
            placeholder = { Text("••••••••••", fontSize = 13.sp, color = LoopyTextMuted) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = LoopyTextMuted,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                Text(
                    text = if (passwordVisible) "Hide" else "Show",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LoopyTextMuted,
                    modifier = Modifier
                        .clickable { passwordVisible = !passwordVisible }
                        .padding(end = 12.dp)
                )
            },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = LoopyDarkTeal,
                unfocusedBorderColor = LoopyInputBorder
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Confirm Password
        Text(
            text = "Confirm Password",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = LoopyTextDark
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it; errorMessage = null },
            placeholder = { Text("••••••••••", fontSize = 13.sp, color = LoopyTextMuted) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = LoopyTextMuted,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                Text(
                    text = if (confirmVisible) "Hide" else "Show",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LoopyTextMuted,
                    modifier = Modifier
                        .clickable { confirmVisible = !confirmVisible }
                        .padding(end = 12.dp)
                )
            },
            visualTransformation = if (confirmVisible) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = LoopyDarkTeal,
                unfocusedBorderColor = LoopyInputBorder
            ),
            modifier = Modifier.fillMaxWidth()
        )

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = errorMessage.orEmpty(),
                fontSize = 12.sp,
                color = LoopyRedText,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Tombol Sign Up
        Button(
            onClick = {
                if (isLoading) return@Button
                isLoading = true
                errorMessage = null
                viewModel.registerRemote(
                    fullName = fullName.trim(),
                    email = email.trim(),
                    password = password,
                    confirmPassword = confirmPassword
                ) { res ->
                    isLoading = false
                    when (res) {
                        is AuthResult.Success -> onRegisterSuccessToLogin()
                        is AuthResult.Error -> errorMessage = res.message
                    }
                }
            },
            enabled = !isLoading,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = LoopyDarkTeal),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(
                text = "Sign Up",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Already have an account? Sign in
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Already have an account? ",
                fontSize = 12.sp,
                color = LoopyTextMuted
            )
            Text(
                text = "Sign in",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = LoopyDarkTeal,
                modifier = Modifier.clickable { onNavigateBackToLogin() }
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Divider "or"
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = LoopyInputBorder)
            Text(
                text = "or",
                fontSize = 12.sp,
                color = LoopyTextMuted,
                modifier = Modifier.padding(horizontal = 14.dp)
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = LoopyInputBorder)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Tombol Google & Apple
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onNavigateBackToLogin,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, LoopyInputBorder),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
            ) {
                Text(
                    text = "G",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFDB4437)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Google",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LoopyTextDark
                )
            }

            OutlinedButton(
                onClick = onNavigateBackToLogin,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, LoopyInputBorder),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White),
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
            ) {
                Text(
                    text = "",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Apple",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LoopyTextDark
                )
            }
        }
    }
}
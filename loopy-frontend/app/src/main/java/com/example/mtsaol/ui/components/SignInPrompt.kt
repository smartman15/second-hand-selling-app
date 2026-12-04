package com.example.mtsaol.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp

@Composable
fun SignInPrompt(
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val annotatedText = buildAnnotatedString {
        withStyle(
            style = SpanStyle(
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
        ) {
            append("Already have an account? ")
        }
        withStyle(
            style = SpanStyle(
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        ) {
            append("Sign in")
        }
    }

    Text(
        text = annotatedText,
        fontSize = 14.sp,
        fontFamily = FontFamily.SansSerif,
        textAlign = TextAlign.Center,
        modifier = modifier.clickable { onSignInClick() }
    )
}

package com.example.mtsaol.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import java.io.File

@Composable
fun RentalItemImage(
    imageResName: String,
    imagePath: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current

    val localBitmap = remember(imagePath) {
        if (imagePath.isNotBlank()) {
            val file = File(imagePath)
            if (file.exists()) {
                BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
            } else {
                null
            }
        } else {
            null
        }
    }

    val drawableId = remember(imageResName) {
        if (imageResName.isNotBlank()) {
            context.resources.getIdentifier(imageResName, "drawable", context.packageName)
        } else {
            0
        }
    }

    when {
        localBitmap != null -> {
            Image(
                bitmap = localBitmap,
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        }
        drawableId != 0 -> {
            Image(
                painter = painterResource(id = drawableId),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        }
        else -> {
            Box(
                modifier = modifier.background(Color(0xFFEFF3F6)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = contentDescription,
                    tint = Color(0xFF7B8794),
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}
package com.example.ui.components

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.FeaturePreferencesStore
import com.example.ui.theme.BrandIndigo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Current profile photo path from local preferences (empty when not set). */
@Composable
fun rememberProfilePhotoPath(): String {
    val context = LocalContext.current
    val store = remember(context) { FeaturePreferencesStore(context) }
    return store.profilePhotoFlow.collectAsStateWithLifecycle(initialValue = "").value
}

/** Copy the picked image into app storage so it stays after the picker closes. */
suspend fun saveProfilePhoto(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        val target = File(context.filesDir, "profile_photo.jpg")
        val input = context.contentResolver.openInputStream(uri) ?: return@runCatching null
        input.use { source ->
            target.outputStream().use { sink -> source.copyTo(sink) }
        }
        target.absolutePath
    }.getOrNull()
}

/** Circular profile photo; falls back to the name initial when no photo is set. */
@Composable
fun ProfileAvatar(
    name: String,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val path = rememberProfilePhotoPath()
    val initial = name.trim().firstOrNull()?.uppercase() ?: "M"
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(BrandIndigo),
        contentAlignment = Alignment.Center
    ) {
        if (path.isNotBlank() && File(path).exists()) {
            AsyncImage(
                model = File(path),
                contentDescription = "Profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initial,
                color = Color.White,
                fontSize = (size.value * 0.4f).sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

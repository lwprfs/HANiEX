package com.yenaly.han1meviewer.SitesHub.Strawberry.ui.auth

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R

@Composable
internal fun StrawberryCaptchaImage(
    bytes: ByteArray?,
    modifier: Modifier = Modifier,
) {
    val bitmap = remember(bytes) {
        bytes?.let { runCatching { BitmapFactory.decodeByteArray(it, 0, it.size) }.getOrNull() }
    }
    if (bitmap == null) {
        Text(
            text = stringResource(R.string.strawberry_failed_to_load_captcha),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    } else {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = stringResource(R.string.strawberry_captcha),
            modifier = modifier.heightIn(max = 120.dp),
            contentScale = ContentScale.Fit,
        )
    }
}

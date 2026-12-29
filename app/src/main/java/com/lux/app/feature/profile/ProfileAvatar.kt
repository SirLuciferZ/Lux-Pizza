package com.lux.app.feature.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImage
import com.lux.app.R
import java.io.File

/** Round profile picture; the default placeholder person picture when there is no saved file. */
@Composable
fun ProfileAvatar(
    picturePath: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = stringResource(R.string.cd_profile_avatar),
) {
    val imageModifier = modifier
        .size(size)
        .clip(CircleShape)
    val path = picturePath?.takeIf { it.isNotBlank() }
    if (path == null) {
        Image(
            painter = painterResource(R.drawable.avatar_default),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = imageModifier,
        )
    } else {
        AsyncImage(
            model = File(path),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = imageModifier,
        )
    }
}

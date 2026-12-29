package com.lux.app.feature.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.lux.app.R
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.domain.model.PROFILE_NAME_MAX_LENGTH
import com.lux.app.domain.model.UserProfile
import com.lux.app.feature.bookmarks.CategoryPicturePicker
import com.lux.app.feature.bookmarks.RedesignCategoryNameField
import com.lux.app.feature.redesign.RedesignActionRow
import com.lux.app.feature.redesign.RedesignLightButton
import com.lux.app.feature.redesign.RedesignSheet
import com.lux.app.feature.redesign.RedesignSheetHeader
import java.io.File

/** Edit profile sheet: name field with counter, picture picker and Save changes. */
@Composable
fun EditProfileSheet(
    profile: UserProfile,
    viewModel: ProfileViewModel,
    onDismiss: () -> Unit,
) {
    val colors = RedesignTheme.colors
    val context = LocalContext.current
    var name by remember(profile.name) { mutableStateOf(profile.name) }
    var picture by remember(profile.picturePath) { mutableStateOf(profile.picturePath) }
    var chooserOpen by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var pendingCameraPath by remember { mutableStateOf<String?>(null) }

    // A picture picked but not saved yet is removed when the sheet closes.
    val dismiss: () -> Unit = {
        if (!busy) {
            if (picture != profile.picturePath) viewModel.deletePicture(picture)
            onDismiss()
        }
    }

    val applyImported: (String) -> Unit = { imported ->
        val previous = picture
        picture = imported
        if (previous != null && previous != profile.picturePath) viewModel.deletePicture(previous)
    }
    val removePicture: () -> Unit = {
        val current = picture
        if (current != null && current != profile.picturePath) viewModel.deletePicture(current)
        picture = null
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.importPicture(uri) { path ->
                if (path != null) applyImported(path)
            }
        }
    }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val path = pendingCameraPath
        pendingCameraPath = null
        if (success && path != null) {
            val file = File(path)
            viewModel.importPicture(Uri.fromFile(file)) { imported ->
                if (imported != null) applyImported(imported)
                runCatching { file.delete() }
            }
        }
    }
    val launchCamera: () -> Unit = {
        runCatching {
            val dir = File(context.cacheDir, "profile_photo").apply { mkdirs() }
            val file = File(dir, "camera_${System.currentTimeMillis()}.jpg")
            pendingCameraPath = file.absolutePath
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            cameraLauncher.launch(uri)
        }
    }
    val pickGallery: () -> Unit = {
        galleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    RedesignSheet(onDismiss = dismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 16.dp, bottom = 40.dp),
        ) {
            RedesignSheetHeader(
                title = stringResource(R.string.profile_edit_title),
                subtitle = stringResource(R.string.profile_edit_sub),
                onClose = dismiss,
            )
            Spacer(modifier = Modifier.height(24.dp))
            CategoryPicturePicker(
                model = picture?.takeIf { it.isNotBlank() }?.let { File(it) }
                    ?: R.drawable.avatar_default,
                description = stringResource(R.string.profile_picture_cd),
                label = stringResource(R.string.redesign_category_change_picture),
                onClick = { chooserOpen = true },
                onRemove = null,
            )
            Spacer(modifier = Modifier.height(24.dp))
            RedesignCategoryNameField(
                value = name,
                onValueChange = { name = it },
                enabled = !busy,
                placeholder = stringResource(R.string.profile_name_hint),
                maxLength = PROFILE_NAME_MAX_LENGTH,
            )
            Text(
                text = stringResource(
                    R.string.profile_name_counter,
                    name.length,
                    PROFILE_NAME_MAX_LENGTH,
                ),
                style = RedesignType.note,
                color = colors.gray,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, end = 4.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            RedesignLightButton(
                text = stringResource(R.string.redesign_edit_category_save),
                enabled = !busy,
                onClick = {
                    busy = true
                    viewModel.saveProfile(name, picture, profile.picturePath) {
                        busy = false
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (chooserOpen) {
        val closeChooser: () -> Unit = { chooserOpen = false }
        RedesignSheet(onDismiss = closeChooser) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(top = 16.dp, bottom = 40.dp),
            ) {
                RedesignSheetHeader(
                    title = stringResource(R.string.redesign_category_change_picture),
                    onClose = closeChooser,
                )
                Spacer(modifier = Modifier.height(24.dp))
                RedesignActionRow(
                    title = stringResource(R.string.onboarding_camera),
                    subtitle = stringResource(R.string.profile_camera_sub),
                    onClick = {
                        chooserOpen = false
                        launchCamera()
                    },
                )
                Spacer(modifier = Modifier.height(8.dp))
                RedesignActionRow(
                    title = stringResource(R.string.onboarding_gallery),
                    subtitle = stringResource(R.string.profile_gallery_sub),
                    onClick = {
                        chooserOpen = false
                        pickGallery()
                    },
                )
                if (picture != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    RedesignActionRow(
                        title = stringResource(R.string.redesign_category_remove_picture),
                        subtitle = stringResource(R.string.profile_remove_picture_sub),
                        onClick = {
                            chooserOpen = false
                            removePicture()
                        },
                        destructive = true,
                    )
                }
            }
        }
    }
}

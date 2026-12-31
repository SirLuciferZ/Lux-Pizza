package com.lux.app.feature.onboarding

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil3.compose.AsyncImage
import com.lux.app.R
import com.lux.app.core.designsystem.component.WhiteStatusBarIcons
import androidx.compose.runtime.ReadOnlyComposable
import com.lux.app.core.designsystem.theme.LocalLuxFontFamily
import com.lux.app.core.designsystem.theme.LuxPaper
import com.lux.app.core.designsystem.theme.luxInputFontFamily
import com.lux.app.core.designsystem.theme.RedesignDimens
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.domain.model.PROFILE_NAME_MAX_LENGTH
import com.lux.app.feature.redesign.RedesignGlassButton
import com.lux.app.feature.redesign.RedesignLightButton
import com.lux.app.feature.redesign.RedesignRedButton
import java.io.File
import com.lux.app.core.locale.mirrorInRtl

private val TitleStyle: TextStyle
    @Composable @ReadOnlyComposable get() = TextStyle(
    fontFamily = LocalLuxFontFamily.current,
    fontWeight = FontWeight.Black,
    fontSize = 40.sp,
    lineHeight = 40.sp,
    letterSpacing = (-0.8).sp,
)
private val SubtitleStyle: TextStyle
    @Composable @ReadOnlyComposable get() = TextStyle(
    fontFamily = LocalLuxFontFamily.current,
    fontWeight = FontWeight.Medium,
    fontSize = 13.sp,
    lineHeight = 18.sp,
)
private val WordmarkStyle: TextStyle
    @Composable @ReadOnlyComposable get() = TextStyle(
    fontFamily = LocalLuxFontFamily.current,
    fontWeight = FontWeight.Black,
    fontSize = 16.sp,
    lineHeight = 20.sp,
    letterSpacing = 2.sp,
)
private val NameFieldStyle: TextStyle
    @Composable @ReadOnlyComposable get() = TextStyle(
    fontFamily = LocalLuxFontFamily.current,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 22.sp,
    lineHeight = 26.sp,
)
private val SkipStyle: TextStyle
    @Composable @ReadOnlyComposable get() = TextStyle(
    fontFamily = LocalLuxFontFamily.current,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 15.sp,
    lineHeight = 20.sp,
)

private val TopRowStart = 20.dp
private val TopRowEnd = 24.dp
private val TopRowTop = 8.dp
private val TopRowHeight = 40.dp
private val TitleStart = 24.dp
private val TitleEnd = 20.dp
private val TitleToSubtitle = 16.dp
private val BottomPadding = 11.dp
private val ButtonHeight = 58.dp
private val SkipGap = 11.dp
private val SkipHeight = 44.dp
private val RedToButtonGap = 30.dp

// Red block and content positions measured from the 390 x 844 dp mockups.
private const val StepTwoRedFraction = 0.4502f
private const val StepThreeRedFraction = 0.3555f
private val StepOneTitleTop = 280.dp
private val StepTwoTitleFromRedBottom = 201.dp
private val StepThreeTitleFromRedBottom = 164.dp
private val FieldTopGap = 40.dp
private val FieldHeight = 62.dp
private val FieldRadius = 22.dp
private val CircleTopGap = 46.dp
private val PictureCircleSize = 180.dp
private val CircleToButtons = 33.dp
private val SourceButtonHeight = 52.dp
private val SourceButtonGap = 10.dp

/**
 * First-launch welcome flow: welcome, name and picture. Full screen with no bottom bar; the red
 * block goes behind the status bar. Done and Skip both save what the user entered and finish.
 */
@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val context = LocalContext.current
    val step = viewModel.step
    val name = viewModel.name
    val picture = viewModel.picture
    var pendingCameraPath by remember { mutableStateOf<String?>(null) }

    WhiteStatusBarIcons()
    BackHandler(enabled = step > 0) { viewModel.back() }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) viewModel.importPicture(uri)
    }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val path = pendingCameraPath
        pendingCameraPath = null
        if (success && path != null) {
            val file = File(path)
            viewModel.importPicture(Uri.fromFile(file)) { runCatching { file.delete() } }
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

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        val screenHeight = maxHeight
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
        val keyboardOpen = imeBottom > 0.dp
        val bottomBlock = navBottom + BottomPadding + SkipHeight + SkipGap + ButtonHeight
        val redHeight = when (step) {
            0 -> (screenHeight - bottomBlock - RedToButtonGap).coerceAtLeast(0.dp)
            1 -> screenHeight * StepTwoRedFraction
            else -> screenHeight * StepThreeRedFraction
        }
        val titleTop = when (step) {
            0 -> StepOneTitleTop
            1 -> (redHeight - StepTwoTitleFromRedBottom).coerceAtLeast(0.dp)
            else -> (redHeight - StepThreeTitleFromRedBottom).coerceAtLeast(0.dp)
        }
        val title = stringResource(
            when (step) {
                0 -> R.string.onboarding_welcome_title
                1 -> R.string.onboarding_name_title
                else -> R.string.onboarding_picture_title
            },
        )
        val subtitle = stringResource(
            when (step) {
                0 -> R.string.onboarding_welcome_sub
                1 -> R.string.onboarding_name_sub
                else -> R.string.onboarding_picture_sub
            },
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(redHeight)
                .clip(
                    RoundedCornerShape(
                        bottomStart = RedesignDimens.headerCorner,
                        bottomEnd = RedesignDimens.headerCorner,
                    ),
                )
                .background(colors.red),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = TopRowStart, end = TopRowEnd, top = TopRowTop)
                        .height(TopRowHeight),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (step == 0) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = WordmarkStyle,
                            color = Color.White,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    } else {
                        RedesignGlassButton(
                            onClick = { viewModel.back() },
                            contentDescription = stringResource(R.string.cd_back),
                            size = 40.dp,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp).mirrorInRtl(),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    StepProgress(step = step)
                }
                val rowBottom = statusTop + TopRowTop + TopRowHeight
                Spacer(modifier = Modifier.height((titleTop - rowBottom).coerceAtLeast(0.dp)))
                Text(
                    text = title,
                    style = TitleStyle,
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = TitleStart, end = TitleEnd),
                )
                Spacer(modifier = Modifier.height(TitleToSubtitle))
                Text(
                    text = subtitle,
                    style = SubtitleStyle,
                    color = LuxPaper,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = TitleStart, end = TitleEnd),
                )
            }
        }

        if (step == 1) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = redHeight + FieldTopGap),
            ) {
                OnboardingNameField(
                    value = name,
                    onValueChange = viewModel::onNameChange,
                    modifier = Modifier.padding(horizontal = RedesignDimens.pageHorizontal),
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
                        .padding(top = 12.dp, start = RedesignDimens.pageHorizontal, end = RedesignDimens.pageHorizontal),
                )
            }
        }

        if (step == 2) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = redHeight + CircleTopGap),
            ) {
                PictureCircle(
                    picturePath = picture,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                Spacer(modifier = Modifier.height(CircleToButtons))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = RedesignDimens.pageHorizontal),
                    horizontalArrangement = Arrangement.spacedBy(SourceButtonGap),
                ) {
                    PictureSourceButton(
                        text = stringResource(R.string.onboarding_camera),
                        onClick = launchCamera,
                        modifier = Modifier.weight(1f),
                    )
                    PictureSourceButton(
                        text = stringResource(R.string.onboarding_gallery),
                        onClick = pickGallery,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = RedesignDimens.pageHorizontal)
                .padding(
                    bottom = if (keyboardOpen) imeBottom + 8.dp else navBottom + BottomPadding,
                ),
        ) {
            OnboardingPrimaryButton(
                text = stringResource(
                    if (step == 2) R.string.onboarding_done else R.string.onboarding_next,
                ),
                onClick = { if (step == 2) viewModel.finish() else viewModel.next() },
                modifier = Modifier.fillMaxWidth(),
            )
            if (!keyboardOpen) {
                Spacer(modifier = Modifier.height(SkipGap))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(SkipHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    if (step > 0) {
                        Text(
                            text = stringResource(R.string.onboarding_skip),
                            style = SkipStyle,
                            color = colors.gray,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { viewModel.finish() },
                                )
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }
    }
}

/** 3-step progress on the red block: the active step is a 22 x 7 pill, the others 7 dp dots. */
@Composable
private fun StepProgress(
    step: Int,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.onboarding_progress_cd, step + 1, 3)
    Row(
        modifier = modifier.semantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { index ->
            val active = index == step
            Box(
                modifier = Modifier
                    .size(width = if (active) 22.dp else 7.dp, height = 7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (active) LuxPaper else Color.White.copy(alpha = 0.37f)),
            )
        }
    }
}

@Composable
private fun OnboardingPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (RedesignTheme.colors.isLight) {
        RedesignRedButton(text = text, onClick = onClick, modifier = modifier)
    } else {
        RedesignLightButton(text = text, onClick = onClick, modifier = modifier)
    }
}

/** Outlined rounded name field (62 high, radius 22) with the placeholder "Your name". */
@Composable
private fun OnboardingNameField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val focusManager = LocalFocusManager.current
    val shape = RoundedCornerShape(FieldRadius)
    val borderColor = if (colors.isLight) colors.red else LuxPaper
    val placeholder = stringResource(R.string.profile_name_hint)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .height(FieldHeight),
        singleLine = true,
        textStyle = NameFieldStyle.copy(
            color = colors.title,
            fontFamily = luxInputFontFamily(value),
        ),
        cursorBrush = SolidColor(colors.title),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        decorationBox = { inner ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(colors.card, shape)
                    .border(1.5.dp, borderColor, shape)
                    .padding(horizontal = 22.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = NameFieldStyle,
                        color = colors.gray,
                        maxLines = 1,
                    )
                }
                inner()
            }
        },
    )
}

/** 180 dp dashed circle with a camera icon; the picked picture shows inside the circle. */
@Composable
private fun PictureCircle(
    picturePath: String?,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val ringColor = if (colors.isLight) colors.red else LuxPaper
    Box(
        modifier = modifier.size(PictureCircleSize),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 1.5.dp.toPx()
            val radius = size.minDimension / 2f - stroke / 2f
            drawCircle(color = colors.card, radius = radius)
            drawCircle(
                color = ringColor,
                radius = radius,
                style = Stroke(
                    width = stroke,
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(7.dp.toPx(), 6.dp.toPx()),
                        0f,
                    ),
                ),
            )
        }
        if (picturePath != null) {
            AsyncImage(
                model = File(picturePath),
                contentDescription = stringResource(R.string.profile_picture_cd),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(PictureCircleSize - 16.dp)
                    .clip(CircleShape),
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.PhotoCamera,
                contentDescription = stringResource(R.string.onboarding_picture_hint_cd),
                tint = colors.title,
                modifier = Modifier.size(36.dp),
            )
        }
    }
}

/** Camera / Gallery button: 52 high, radius 22, card fill, white (dark) or dark (light) text. */
@Composable
private fun PictureSourceButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .height(SourceButtonHeight)
            .clip(shape)
            .background(colors.card, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = RedesignType.button,
            color = colors.title,
            maxLines = 1,
        )
    }
}

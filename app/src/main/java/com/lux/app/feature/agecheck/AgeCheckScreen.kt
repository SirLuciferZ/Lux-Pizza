package com.lux.app.feature.agecheck

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lux.app.R
import com.lux.app.core.designsystem.theme.LocalLuxFontFamily
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.feature.redesign.RedesignLightButton
import com.lux.app.core.locale.LuxLocalizedContent

@Composable
fun AgeCheckScreen(
    onYes: () -> Unit,
    onNo: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        LuxLocalizedContent {
        val colors = RedesignTheme.colors
    val luxFont = LocalLuxFontFamily.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.61f)
                    .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                    .background(colors.red)
                    .padding(top = 120.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(140.dp)
                        .clip(CircleShape)
                        .background(colors.light, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.age_check_badge),
                        style = TextStyle(
                            fontFamily = luxFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 48.sp,
                            lineHeight = 52.sp,
                        ),
                        color = colors.onLight,
                        maxLines = 1,
                    )
                }
                Spacer(modifier = Modifier.height(38.dp))
                Text(
                    text = stringResource(R.string.age_check_title),
                    style = TextStyle(
                        fontFamily = luxFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 40.sp,
                        lineHeight = 40.sp,
                        letterSpacing = (-0.8).sp,
                    ),
                    color = colors.onRed,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.age_check_body),
                    style = TextStyle(
                        fontFamily = luxFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                    ),
                    color = colors.onRedMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 300.dp),
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 34.dp),
            ) {
                RedesignLightButton(
                    text = stringResource(R.string.age_check_yes),
                    onClick = onYes,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                AgeCheckDarkButton(
                    text = stringResource(R.string.age_check_no),
                    onClick = onNo,
                )
            }
        }
            }
    }
}

@Composable
private fun AgeCheckDarkButton(
    text: String,
    onClick: () -> Unit,
) {
    val colors = RedesignTheme.colors
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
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
            textAlign = TextAlign.Center,
        )
    }
}

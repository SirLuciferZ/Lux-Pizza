package com.lux.app.feature.doughmaker

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lux.app.R
import com.lux.app.core.designsystem.theme.RedesignTheme
import com.lux.app.core.designsystem.theme.RedesignType
import com.lux.app.domain.model.UnitSystem
import com.lux.app.feature.redesign.RedesignCloseButton
import com.lux.app.feature.redesign.RedesignLightButton
import com.lux.app.feature.redesign.RedesignSheet
import com.lux.app.feature.redesign.RedesignSlider
import com.lux.app.core.locale.localizeNumber

/**
 * Hydration editor: big percent with minus/plus circles, slider, Flour and Water boxes and
 * Apply. Minus/plus and the slider move by 0.5 and update the recipe at once.
 */
@Composable
fun HydrationSheet(
    currentTenths: Int,
    defaultTenths: Int,
    minTenths: Int,
    maxTenths: Int,
    stepTenths: Int,
    flourGrams: Int,
    waterGrams: Int,
    unitSystem: UnitSystem,
    onValueChange: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = RedesignTheme.colors
    val context = LocalContext.current
    val tenths = currentTenths.coerceIn(minTenths, maxTenths)
    val text = DoughFormat.formatHydrationPercent(tenths)
    val number = text.removeSuffix("%").removeSuffix("٪")
    val flour = DoughFormat.formatWeight(context, flourGrams.toDouble(), 0, unitSystem)
    val water = DoughFormat.formatWeight(context, waterGrams.toDouble(), 0, unitSystem)
    val decreaseLabel = stringResource(R.string.dough_hydration_decrease_cd)
    val increaseLabel = stringResource(R.string.dough_hydration_increase_cd)
    val sliderLabel = stringResource(R.string.dough_hydration_field_cd)
    val sliderState = stringResource(R.string.dough_hydration_box_state, text)

    RedesignSheet(
        onDismiss = onDismiss,
        containerColor = colors.background,
        contentColor = colors.title,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 150.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.redesign_dough_hydration_title),
                        style = RedesignType.sheetTitle,
                        color = colors.title,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.redesign_dough_hydration_sub),
                        style = RedesignType.subtitle,
                        color = colors.gray,
                    )
                }
                RedesignCloseButton(onClick = onDismiss)
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HydrationStepButton(
                    icon = Icons.Rounded.Remove,
                    contentDescription = decreaseLabel,
                    enabled = tenths > minTenths,
                    onClick = { onValueChange((tenths - stepTenths).coerceAtLeast(minTenths)) },
                )
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = number,
                        style = RedesignType.hydrationValue,
                        color = colors.title,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Text(
                        text = localizeNumber("%"),
                        style = RedesignType.tileTitleBig,
                        color = colors.title,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                HydrationStepButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = increaseLabel,
                    enabled = tenths < maxTenths,
                    onClick = { onValueChange((tenths + stepTenths).coerceAtMost(maxTenths)) },
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            RedesignSlider(
                value = tenths,
                range = minTenths..maxTenths,
                onValueChange = onValueChange,
                contentDescription = sliderLabel,
                stateDescription = sliderState,
                step = stepTenths,
                showTicks = false,
                filledColor = colors.ringProgress,
                unfilledColor = colors.dark,
                thumbColor = colors.light,
                trackHeight = 14.dp,
                thumbSize = 32.dp,
            )

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HydrationBox(
                    label = stringResource(R.string.redesign_dough_flour),
                    value = flour.value,
                    unit = hydrationUnit(flour.unitLabel, unitSystem),
                    modifier = Modifier.weight(1f),
                )
                HydrationBox(
                    label = stringResource(R.string.redesign_dough_water),
                    value = water.value,
                    unit = hydrationUnit(water.unitLabel, unitSystem),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            RedesignLightButton(
                text = stringResource(R.string.redesign_dough_apply),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun hydrationUnit(unitLabel: String?, unitSystem: UnitSystem): String = when {
    unitLabel == null -> ""
    unitSystem == UnitSystem.METRIC -> stringResource(R.string.redesign_dough_gram_short)
    else -> unitLabel.lowercase()
}

@Composable
private fun HydrationStepButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = RedesignTheme.colors
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(if (enabled) colors.card else colors.card.copy(alpha = 0.5f), CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) colors.title else colors.title.copy(alpha = 0.35f),
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun HydrationBox(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
) {
    val colors = RedesignTheme.colors
    Column(
        modifier = modifier
            .height(65.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.card)
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = label,
            style = RedesignType.tileSub.copy(fontWeight = FontWeight.ExtraBold, fontSize = 13.sp),
            color = colors.title,
            maxLines = 1,
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = RedesignType.rowTitle.copy(fontSize = 22.sp, lineHeight = 24.sp),
                color = colors.title,
                maxLines = 1,
                softWrap = false,
            )
            if (unit.isNotEmpty()) {
                Text(
                    text = unit,
                    style = RedesignType.tileSub.copy(fontWeight = FontWeight.ExtraBold, fontSize = 13.sp),
                    color = colors.title,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 2.dp, bottom = 1.dp),
                )
            }
        }
    }
}

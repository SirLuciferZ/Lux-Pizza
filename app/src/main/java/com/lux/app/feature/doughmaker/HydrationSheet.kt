package com.lux.app.feature.doughmaker

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lux.app.R
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme

/**
 * Hydration editor. Minus/plus move by 0.5 and valid typed values update the recipe at once.
 * A value outside 50 to 90 shows a gentle error and never changes the recipe.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HydrationSheet(
    currentTenths: Int,
    defaultTenths: Int,
    minTenths: Int,
    maxTenths: Int,
    stepTenths: Int,
    onValueChange: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LuxTheme.colors
    val animationsEnabled = rememberAnimationsEnabled()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var text by remember { mutableStateOf(DoughFormat.formatHydrationInput(currentTenths)) }
    var lastValidTenths by remember { mutableIntStateOf(currentTenths) }
    var showError by remember { mutableStateOf(false) }

    fun applyTenths(tenths: Int) {
        val safe = tenths.coerceIn(minTenths, maxTenths)
        lastValidTenths = safe
        text = DoughFormat.formatHydrationInput(safe)
        showError = false
        if (safe != currentTenths) onValueChange(safe)
    }

    fun validateAndClose() {
        val parsed = DoughFormat.parseHydrationTenths(text)
        if (parsed == null || parsed !in minTenths..maxTenths) {
            showError = true
        } else {
            if (parsed != currentTenths) onValueChange(parsed)
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardSurface,
        contentColor = colors.cardContent,
        scrimColor = colors.sheetScrim,
        shape = RoundedCornerShape(
            topStart = LuxDimens.doughSheetCorner,
            topEnd = LuxDimens.doughSheetCorner,
        ),
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.cardMuted) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = LuxDimens.doughSheetHorizontal)
                .padding(bottom = LuxDimens.doughSheetBottom),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.dough_hydration_sheet_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.cardContent,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.dough_close_cd),
                        tint = colors.cardContent,
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            RollingFitText(
                text = DoughFormat.formatHydrationPercent(lastValidTenths),
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 52.sp, lineHeight = 56.sp),
                color = colors.cardContent,
                maxFontSize = 52.sp,
                enabled = animationsEnabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = stringResource(R.string.dough_hydration_sheet_hint),
                style = MaterialTheme.typography.labelLarge,
                color = colors.cardMuted,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HydrationStepButton(
                    icon = Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.dough_hydration_decrease_cd),
                    enabled = lastValidTenths > minTenths,
                    onClick = { applyTenths(lastValidTenths - stepTenths) },
                )
                val fieldDescription = stringResource(R.string.dough_hydration_field_cd)
                val errorText = stringResource(R.string.dough_hydration_error)
                OutlinedTextField(
                    value = text,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' }.take(6)
                        if (!Regex("^\\d{0,3}(\\.\\d?)?$").matches(filtered)) return@OutlinedTextField
                        text = filtered
                        val parsed = DoughFormat.parseHydrationTenths(filtered)
                        if (parsed != null && parsed in minTenths..maxTenths) {
                            showError = false
                            lastValidTenths = parsed
                            if (parsed != currentTenths) onValueChange(parsed)
                        } else {
                            val numeric = filtered.toDoubleOrNull()
                            showError = filtered.length >= 2 && numeric != null &&
                                (numeric < minTenths / 10.0 || numeric > maxTenths / 10.0)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = fieldDescription },
                    singleLine = true,
                    isError = showError,
                    textStyle = MaterialTheme.typography.headlineMedium.copy(
                        color = colors.cardContent,
                        textAlign = TextAlign.Center,
                        fontSize = 26.sp,
                    ),
                    label = {
                        Text(
                            text = "%",
                            style = MaterialTheme.typography.titleLarge,
                        )
                    },
                    suffix = {
                        Text(
                            text = "%",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.cardMuted,
                        )
                    },
                    supportingText = if (showError) {
                        {
                            Text(
                                text = errorText,
                                color = colors.errorText,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    } else {
                        null
                    },
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { validateAndClose() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.cardContent,
                        unfocusedTextColor = colors.cardContent,
                        cursorColor = colors.cardContent,
                        focusedBorderColor = colors.cardContent,
                        unfocusedBorderColor = colors.cardMuted,
                        focusedLabelColor = colors.cardContent,
                        unfocusedLabelColor = colors.cardMuted,
                        errorBorderColor = colors.errorText,
                        errorLabelColor = colors.errorText,
                        errorCursorColor = colors.errorText,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        errorContainerColor = Color.Transparent,
                    ),
                )
                HydrationStepButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.dough_hydration_increase_cd),
                    enabled = lastValidTenths < maxTenths,
                    onClick = { applyTenths(lastValidTenths + stepTenths) },
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    onClick = { applyTenths(defaultTenths) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = stringResource(R.string.dough_hydration_reset),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.cardContent,
                    )
                }
                DoughPrimaryButton(
                    text = stringResource(R.string.dough_hydration_done),
                    onClick = { validateAndClose() },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun HydrationStepButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = LuxTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .border(
                width = 1.dp,
                color = if (enabled) colors.divider else colors.divider.copy(alpha = 0.15f),
                shape = CircleShape,
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .background(if (enabled) colors.cardSurface else Color.Transparent, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) colors.cardContent else colors.cardMuted.copy(alpha = 0.4f),
            modifier = Modifier.size(26.dp),
        )
    }
}

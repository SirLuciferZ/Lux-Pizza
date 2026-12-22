package com.lux.app.feature.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.lux.app.R
import com.lux.app.core.designsystem.component.entranceTransform
import com.lux.app.core.designsystem.component.rememberEntranceProgress
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxTheme
import java.util.Locale

@Composable
fun LoadingState(
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LuxTheme.colors
    val loadingLabel = stringResource(R.string.home_loading)
    val progress = rememberEntranceProgress(
        key = "loading",
        enabled = animationsEnabled,
        index = 0,
    )
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier
                .size(LuxDimens.loadingSize)
                .entranceTransform(progress)
                .semantics { contentDescription = loadingLabel },
            color = colors.loadingIndicator,
            strokeWidth = LuxDimens.loadingStrokeWidth,
        )
    }
}

@Composable
fun LoadErrorState(modifier: Modifier = Modifier) {
    val colors = LuxTheme.colors
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = LuxDimens.placeholderHorizontal)
                .padding(
                    bottom = LuxDimens.bottomBarHeight +
                        LuxDimens.archRise +
                        navBottom +
                        LuxDimens.bottomContentClearance,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(LuxDimens.placeholderGap),
        ) {
            Text(
                text = stringResource(R.string.home_load_error_title),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.errorTitle,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
            Text(
                text = stringResource(R.string.home_load_error_body),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.errorBody,
                textAlign = TextAlign.Center,
                maxLines = 4,
            )
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.SearchOff,
) {
    val colors = LuxTheme.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.emptyIcon,
            modifier = Modifier.size(LuxDimens.emptyIcon),
        )
        Spacer(modifier = Modifier.height(LuxDimens.emptyGap))
        Text(
            text = title.uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.headlineMedium,
            color = colors.placeholderTitle,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(LuxDimens.emptyBodyGap))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.placeholderBody,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

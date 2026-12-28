package com.lux.app.feature.section

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lux.app.R
import com.lux.app.feature.redesign.RedesignActionRow
import com.lux.app.feature.redesign.RedesignSheet
import com.lux.app.feature.redesign.RedesignSheetHeader

/**
 * Long-press action sheet for a recipe card on History and My recipes.
 * History shows Delete only; My recipes shows Edit and Delete.
 */
@Composable
fun RedesignRecipeActionSheet(
    title: String,
    subtitle: String,
    deleteSubtitle: String,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    onEdit: (() -> Unit)? = null,
) {
    RedesignSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 16.dp, bottom = 40.dp),
        ) {
            RedesignSheetHeader(
                title = title,
                subtitle = subtitle,
                onClose = onDismiss,
            )
            Spacer(modifier = Modifier.height(24.dp))
            if (onEdit != null) {
                RedesignActionRow(
                    title = stringResource(R.string.category_actions_edit),
                    subtitle = stringResource(R.string.redesign_recipe_edit_sub),
                    onClick = {
                        onDismiss()
                        onEdit()
                    },
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            RedesignActionRow(
                title = stringResource(R.string.redesign_recipe_delete),
                subtitle = deleteSubtitle,
                onClick = {
                    onDismiss()
                    onDelete()
                },
                destructive = true,
            )
        }
    }
}

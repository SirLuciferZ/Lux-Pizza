package com.lux.app.feature.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.lux.app.domain.model.RecipeKind
import kotlin.math.abs

fun isPlaceholderImageRef(ref: Any?): Boolean =
    ref is String && ref.startsWith("placeholder://")

@Composable
fun RecipePlaceholderPhoto(
    kind: RecipeKind,
    seed: String,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    val palette = placeholderPalette(kind, seed)
    Box(
        modifier = modifier.background(Brush.linearGradient(palette)),
        contentAlignment = Alignment.Center,
    ) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    letterSpacing = 1.sp,
                ),
                color = Color.White.copy(alpha = 0.78f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun placeholderPalette(kind: RecipeKind, seed: String): List<Color> {
    val palettes = when (kind) {
        RecipeKind.DRINK -> listOf(
            listOf(Color(0xFF5A1F1F), Color(0xFF2A1414)),
            listOf(Color(0xFF3E5A2A), Color(0xFF1E2A16)),
            listOf(Color(0xFF6A2A3A), Color(0xFF2A141C)),
            listOf(Color(0xFF5A3A1F), Color(0xFF2A1A0F)),
            listOf(Color(0xFF1F4A4A), Color(0xFF0F2424)),
            listOf(Color(0xFF3A2A5A), Color(0xFF1A142A)),
        )
        RecipeKind.BAKERY -> listOf(
            listOf(Color(0xFF5A3A1F), Color(0xFF2A1A0F)),
            listOf(Color(0xFF4A3A1F), Color(0xFF241A0F)),
            listOf(Color(0xFF5A2A1F), Color(0xFF2A140F)),
            listOf(Color(0xFF3A2A1F), Color(0xFF1A140F)),
        )
        RecipeKind.FOOD -> listOf(
            listOf(Color(0xFF5A3A1F), Color(0xFF2A1A0F)),
            listOf(Color(0xFF4A5A2A), Color(0xFF242A16)),
            listOf(Color(0xFF5A2A2A), Color(0xFF2A1414)),
        )
        RecipeKind.DOUGH -> listOf(
            listOf(Color(0xFF6A5A3A), Color(0xFF322A1A)),
            listOf(Color(0xFF5A4A2A), Color(0xFF2A2214)),
            listOf(Color(0xFF4A3A2A), Color(0xFF221A12)),
        )
        RecipeKind.INGREDIENT -> listOf(
            listOf(Color(0xFF2A5A4A), Color(0xFF142A22)),
            listOf(Color(0xFF4A5A3A), Color(0xFF222A1A)),
            listOf(Color(0xFF5A4A3A), Color(0xFF2A221A)),
        )
        RecipeKind.DESSERT -> listOf(
            listOf(Color(0xFF5A2A3A), Color(0xFF2A141C)),
            listOf(Color(0xFF5A3A2A), Color(0xFF2A1C14)),
            listOf(Color(0xFF4A2A4A), Color(0xFF221422)),
            listOf(Color(0xFF5A4A2A), Color(0xFF2A2214)),
        )
        RecipeKind.STARTER -> listOf(
            listOf(Color(0xFF4A5A2A), Color(0xFF242A16)),
            listOf(Color(0xFF5A3A1F), Color(0xFF2A1A0F)),
            listOf(Color(0xFF5A2A2A), Color(0xFF2A1414)),
            listOf(Color(0xFF2A5A4A), Color(0xFF142A22)),
        )
        RecipeKind.SIDE_DISH -> listOf(
            listOf(Color(0xFF3A5A2A), Color(0xFF1C2A16)),
            listOf(Color(0xFF5A4A1F), Color(0xFF2A2214)),
            listOf(Color(0xFF4A3A2A), Color(0xFF221A12)),
            listOf(Color(0xFF2A4A5A), Color(0xFF14222A)),
        )
        RecipeKind.PIZZA -> listOf(listOf(Color(0xFF3D3837), Color(0xFF242323)))
    }
    val index = abs(seed.hashCode()) % palettes.size
    return palettes[index]
}

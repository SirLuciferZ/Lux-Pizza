package com.lux.app.feature.redesign

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.lux.app.R
import com.lux.app.domain.search.MatchReason
import com.lux.app.domain.search.MatchReasonKind

/** Short line shown on a search result card explaining why it matched. Null for name matches. */
@Composable
fun reasonLabel(reason: MatchReason?): String? = when (reason?.kind) {
    null, MatchReasonKind.NAME -> null
    MatchReasonKind.INGREDIENT -> stringResource(R.string.redesign_reason_contains, reason.text.orEmpty())
    MatchReasonKind.DESCRIPTION -> stringResource(R.string.redesign_reason_description)
    MatchReasonKind.STEPS -> stringResource(R.string.redesign_reason_steps)
    MatchReasonKind.NOTE -> stringResource(R.string.redesign_reason_note)
    MatchReasonKind.TAG -> stringResource(R.string.redesign_reason_matches, reason.text.orEmpty())
    MatchReasonKind.SYNONYM -> stringResource(R.string.redesign_reason_matches, reason.text.orEmpty())
}

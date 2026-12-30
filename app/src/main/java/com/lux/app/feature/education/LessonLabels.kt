package com.lux.app.feature.education

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.lux.app.R

/** Topic and level stay canonical English keys on [com.lux.app.domain.model.Lesson]; these show them in the app language. */
@Composable
fun lessonTopicLabel(topic: String): String = when (topic) {
    "Dough" -> stringResource(R.string.redesign_learn_topic_dough)
    "Sauce" -> stringResource(R.string.redesign_learn_topic_sauce)
    "Cheese" -> stringResource(R.string.redesign_learn_topic_cheese)
    "Baking" -> stringResource(R.string.redesign_learn_topic_baking)
    "Cleaning" -> stringResource(R.string.redesign_learn_topic_cleaning)
    "Tools" -> stringResource(R.string.redesign_learn_topic_tools)
    "Cooking" -> stringResource(R.string.redesign_learn_topic_cooking)
    "Drinks" -> stringResource(R.string.redesign_learn_topic_drinks)
    "Ingredients" -> stringResource(R.string.redesign_learn_topic_ingredients)
    else -> topic
}

@Composable
fun lessonLevelLabel(level: String): String = when (level) {
    "Easy" -> stringResource(R.string.redesign_filter_easy)
    "Normal" -> stringResource(R.string.redesign_filter_normal)
    "Hard" -> stringResource(R.string.redesign_filter_hard)
    else -> level
}

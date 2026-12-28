package com.lux.app.feature.education

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.lux.app.R
import com.lux.app.core.designsystem.component.KeepScreenOnEffect
import com.lux.app.core.designsystem.component.rememberAnimationsEnabled
import com.lux.app.core.designsystem.theme.LocalAppSettings
import com.lux.app.core.designsystem.theme.LuxAccent
import com.lux.app.core.designsystem.theme.LuxDimens
import com.lux.app.core.designsystem.theme.LuxPaper
import com.lux.app.core.designsystem.theme.LuxSettingDivider
import com.lux.app.core.designsystem.theme.LuxTheme
import com.lux.app.core.designsystem.theme.LuxWhite
import com.lux.app.domain.model.ArticleBlock
import com.lux.app.domain.model.Lesson
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.domain.model.upNext
import com.lux.app.feature.bookmarks.LocalCategoryPicker
import com.lux.app.feature.bookmarks.PickerRequest
import com.lux.app.feature.navigation.BottomChromeState
import com.lux.app.feature.settings.SettingsHeader
import kotlinx.coroutines.launch

@Composable
fun LessonRoute(
    onBack: () -> Unit,
    onLessonClick: (String) -> Unit,
    onOpenDough: () -> Unit,
    chrome: BottomChromeState,
    viewModel: LessonViewModel = hiltViewModel(),
) {
    val colors = LuxTheme.colors
    val isSaved by viewModel.isSaved.collectAsStateWithLifecycle()
    val startSeconds by viewModel.startSeconds.collectAsStateWithLifecycle()
    val lesson = viewModel.lesson
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val animationsEnabled = rememberAnimationsEnabled()
    val handle = remember { PlayerHandle() }
    KeepScreenOnEffect(enabled = LocalAppSettings.current.keepScreenOn)

    Box(Modifier.fillMaxSize().background(colors.background), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = PageWidth).fillMaxSize()) {
            SettingsHeader(onBack = onBack, title = (if (lesson?.isVideo == false) "Article" else "Lesson").caps())
            if (lesson == null) {
                Text(
                    text = "Nothing found".caps(),
                    style = luxStyle(24),
                    color = colors.mutedText,
                    modifier = Modifier.padding(Side),
                )
                return@Column
            }
            val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                LuxDimens.bottomBarHeight + LuxDimens.archRise + 30.dp
            Column(
                Modifier
                    .fillMaxSize()
                    .nestedScroll(chrome.nestedScrollConnection)
                    .verticalScroll(scroll),
            ) {
                if (lesson.isVideo) {
                    val videoModifier = Modifier.padding(top = 4.dp).fillMaxWidth().height(220.dp)
                    val start = startSeconds
                    if (start == null) {
                        Spacer(videoModifier)
                    } else {
                        VideoPlayer(
                            videoId = lesson.youtubeId,
                            startSeconds = start,
                            handle = handle,
                            onProgress = viewModel::saveProgress,
                            modifier = videoModifier,
                        )
                    }
                }
                TitleBlock(lesson, isSaved, viewModel::toggleSaved)
                if (lesson.description.isNotBlank()) {
                    Text(
                        text = lesson.description.caps(),
                        style = luxStyle(20, 1.35f),
                        color = colors.topBarContent,
                        modifier = Modifier.padding(start = Side, end = Side, top = 14.dp),
                    )
                }
                if (lesson.isVideo && lesson.timestamps.isNotEmpty()) {
                    Chapters(lesson) { seconds ->
                        handle.jumpTo(seconds)
                        scope.launch {
                            if (animationsEnabled) scroll.animateScrollTo(0) else scroll.scrollTo(0)
                        }
                    }
                }
                lesson.article.forEach { ArticleBlockView(it) }
                if (lesson.doughLesson) {
                    Box(
                        modifier = Modifier
                            .padding(start = Side, end = Side, top = 18.dp)
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(LuxAccent)
                            .clickable(role = Role.Button, onClick = onOpenDough),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Open Dough Maker".caps(), style = luxStyle(24), color = LuxWhite)
                    }
                }
                val next = upNext(lesson, viewModel.lessons)
                if (next.isNotEmpty()) {
                    SectionHeading("Up next")
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        next.forEach { item ->
                            val length = if (item.isVideo) "${item.length} min" else "${item.length} min read"
                            LessonRow(lesson = item, subtitle = length, onClick = { onLessonClick(item.id) })
                        }
                    }
                }
                Spacer(Modifier.height(bottom))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TitleBlock(lesson: Lesson, isSaved: Boolean, onSave: () -> Unit) {
    val colors = LuxTheme.colors
    val picker = LocalCategoryPicker.current
    val haptic = LocalHapticFeedback.current
    Row(Modifier.padding(start = Side, end = Side, top = 16.dp)) {
        Column(Modifier.weight(1f)) {
            Text(lesson.title.caps(), style = luxStyle(32, 1.1f), color = colors.topBarContent)
            val details = if (lesson.isVideo) {
                "${lesson.topic} · ${lesson.length} min · ${lesson.level} · YouTube"
            } else {
                "${lesson.topic} · ${lesson.level} · ${lesson.length} min read"
            }
            Text(details.caps(), style = luxStyle(17), color = colors.mutedText)
        }
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (isSaved) LuxAccent else colors.cardSurface)
                .combinedClickable(
                    role = Role.Button,
                    onClick = onSave,
                    onLongClickLabel = stringResource(R.string.cd_choose_categories),
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        picker(PickerRequest(SavedItemRef.lesson(lesson.id), title = lesson.title))
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(
                    if (isSaved) R.drawable.ic_dough_bookmark_filled else R.drawable.ic_dough_bookmark_outline,
                ),
                contentDescription = stringResource(
                    if (isSaved) R.string.dough_remove_saved_cd else R.string.dough_save_cd,
                ),
                tint = LuxWhite,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun Chapters(lesson: Lesson, onJump: (Int) -> Unit) {
    val colors = LuxTheme.colors
    SectionHeading("In this video")
    Column(
        Modifier
            .padding(horizontal = Side)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.cardSurface),
    ) {
        lesson.timestamps.forEachIndexed { index, stamp ->
            if (index > 0) {
                HorizontalDivider(Modifier.padding(horizontal = 14.dp), 1.dp, LuxSettingDivider)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { stamp.seconds?.let(onJump) }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // At least 40dp; wider when a long time or a large font needs it.
                Text(stamp.at, style = luxStyle(21), color = LuxPaper, modifier = Modifier.widthIn(min = 40.dp))
                Spacer(Modifier.width(14.dp))
                Text(stamp.label.caps(), style = luxStyle(21), color = colors.cardContent)
            }
        }
    }
}

@Composable
private fun ArticleBlockView(block: ArticleBlock) {
    val colors = LuxTheme.colors
    val inset = Modifier.padding(start = Side, end = Side, top = 14.dp)
    block.heading?.let {
        Text(it.caps(), style = luxStyle(26), color = colors.topBarContent, modifier = inset)
    }
    block.text?.let {
        Text(it.caps(), style = luxStyle(20, 1.35f), color = colors.topBarContent, modifier = inset)
    }
    block.bullets.forEach { bullet ->
        Row(Modifier.padding(start = Side, end = Side, top = 6.dp)) {
            Text("•", style = luxStyle(20, 1.35f), color = colors.topBarContent)
            Spacer(Modifier.width(10.dp))
            Text(bullet.caps(), style = luxStyle(20, 1.35f), color = colors.topBarContent)
        }
    }
    block.image?.takeIf { it.isNotBlank() }?.let { image ->
        AsyncImage(
            model = if (image.startsWith("http")) image else "file:///android_asset/$image",
            contentDescription = null,
            contentScale = ContentScale.FillWidth,
            modifier = inset.fillMaxWidth().clip(RoundedCornerShape(16.dp)),
        )
    }
}

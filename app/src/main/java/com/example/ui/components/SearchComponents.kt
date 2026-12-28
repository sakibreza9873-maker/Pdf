package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.registry.ToolCatalog
import com.example.ui.screens.SplashAuthColors
import com.example.ui.theme.FasynqMotion
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGrid
import java.util.Locale

/**
 * Reusable Voice-to-Text microphone button for Search bars and input fields.
 * Launches system speech recognition and passes the recognized transcript to [onResult].
 */
@Composable
fun VoiceToTextMicButton(
    onResult: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "voice_mic_btn",
    prompt: String = "Speak tool name or text…",
    tint: Color = MaterialTheme.colorScheme.primary,
) {
    val context = LocalContext.current
    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { activityResult ->
        if (activityResult.resultCode == Activity.RESULT_OK) {
            val spokenMatches = activityResult.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val bestTranscript = spokenMatches?.firstOrNull()?.trim().orEmpty()
            if (bestTranscript.isNotEmpty()) {
                onResult(bestTranscript)
            }
        }
    }

    IconButton(
        onClick = {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
            }
            com.example.core.SafePickerLaunchers.launch(
                launcher = speechLauncher,
                input = intent,
                context = context,
                fallbackErrorMessage = "Voice recognition is not available on this device.",
            )
        },
        modifier = modifier
            .size(StudioGrid.TouchTarget)
            .testTag(testTag),
    ) {
        Icon(
            imageVector = Icons.Rounded.Mic,
            contentDescription = "Voice to text input",
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * High-contrast yellow highlight palette tuned for both Dark Mode (#0B0F17/#131A26)
 * and Light Mode surfaces so live matched substrings and match ticks stand out clearly.
 */
object SearchHighlightTokens {
    val MatchYellow = Color(0xFFFACC15)       // Crisp Amber-Yellow 400
    val MatchYellowDarkBg = Color(0xFFFEF08A) // Soft bright yellow highlight on dark cards
    val MatchYellowLightBg = Color(0xFFFDE047) // Saturated yellow highlight on light cards
    val MatchInk = Color(0xFF0B0F17)           // Razor-sharp dark text inside yellow highlights
    val MatchChipDarkBg = Color(0xFF2B240C)
    val MatchChipLightBg = Color(0xFFFEF9C3)
    val MatchChipLightText = Color(0xFF854D0E)
}

/**
 * Single-line Search Bar with instant keyboard focus when tapping either the search icon
 * or anywhere on the bar. Strictly adheres to StudioGrid spacing and 48dp touch targets.
 */
@Composable
fun FasynqSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    modifier: Modifier = Modifier,
    matchCount: Int? = null,
    onSearchSubmit: (() -> Unit)? = null,
    onFocusChanged: ((Boolean) -> Unit)? = null,
) {
    val palette = SplashAuthColors.current
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val barInteraction = remember { MutableInteractionSource() }
    var isFocused by remember { mutableStateOf(false) }

    val focusAndShowKeyboard: () -> Unit = {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    val animatedBorderColor by animateColorAsState(
        targetValue = if (isFocused || query.isNotBlank()) palette.primary else palette.outlineVariant,
        animationSpec = tween(durationMillis = FasynqMotion.SearchFocusMs),
        label = "search_bar_border",
    )
    val animatedContainerColor by animateColorAsState(
        targetValue = if (isFocused) palette.surfaceContainerLow else palette.cardSurface,
        animationSpec = tween(durationMillis = FasynqMotion.SearchFocusMs),
        label = "search_bar_container",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = barInteraction,
                indication = null,
                onClick = focusAndShowKeyboard,
            ),
        shape = RoundedCornerShape(18.dp),
        color = animatedContainerColor,
        border = BorderStroke(
            width = StudioGrid.HairlineBorder,
            color = animatedBorderColor.copy(alpha = if (isFocused || query.isNotBlank()) 0.72f else 0.16f),
        ),
        shadowElevation = if (StudioGlass.isDarkThemeSurface()) 0.dp else if (isFocused) 4.dp else 1.5.dp,
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .onFocusChanged { state ->
                    isFocused = state.isFocused
                    onFocusChanged?.invoke(state.isFocused)
                }
                .testTag(testTag),
            placeholder = {
                Text(
                    text = placeholder,
                    color = palette.supportingText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                IconButton(
                    onClick = focusAndShowKeyboard,
                    modifier = Modifier
                        .size(StudioGrid.TouchTarget)
                        .testTag("${testTag}_icon_btn"),
                ) {
                    LuminousVectorIcon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Focus search",
                        size = 22.dp,
                        active = true,
                        tintOverride = if (query.isNotBlank()) SearchHighlightTokens.MatchYellow else null,
                    )
                }
            },
            trailingIcon = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
                    modifier = Modifier.padding(end = StudioGrid.Space4),
                ) {
                    if (query.isNotEmpty() && matchCount != null) {
                        SearchMatchIndicatorChip(
                            label = "$matchCount",
                            compact = true,
                        )
                    }
                    VoiceToTextMicButton(
                        onResult = { spokenText ->
                            onQueryChange(spokenText)
                            onSearchSubmit?.invoke()
                        },
                        testTag = "${testTag}_voice_mic_btn",
                        prompt = placeholder,
                    )
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                onQueryChange("")
                                focusAndShowKeyboard()
                            },
                            modifier = Modifier
                                .size(StudioGrid.TouchTarget)
                                .testTag("${testTag}_clear_btn"),
                        ) {
                            LuminousVectorIcon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                size = 20.dp,
                                active = false,
                            )
                        }
                    }
                }
            },
            singleLine = true,
            maxLines = 1,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    onSearchSubmit?.invoke()
                    keyboardController?.hide()
                },
            ),
            shape = StudioGrid.ShapeLg,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
            ),
        )
    }
}

/**
 * Builds an [AnnotatedString] that highlights every letter/word matching the active search query
 * (and its expanded smart aliases) in high-contrast yellow with bold ink lettering.
 */
@Composable
fun rememberHighlightedSearchText(
    text: String,
    query: String,
): AnnotatedString {
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f || isSystemInDarkTheme()
    val highlightBg = if (isDarkSurface) SearchHighlightTokens.MatchYellowDarkBg else SearchHighlightTokens.MatchYellowLightBg
    val highlightInk = SearchHighlightTokens.MatchInk

    return remember(text, query, isDarkSurface) {
        buildHighlightedSearchText(
            text = text,
            query = query,
            highlightBg = highlightBg,
            highlightInk = highlightInk,
        )
    }
}

fun buildHighlightedSearchText(
    text: String,
    query: String,
    highlightBg: Color,
    highlightInk: Color,
): AnnotatedString {
    val trimmed = query.trim()
    if (trimmed.isEmpty() || text.isEmpty()) return AnnotatedString(text)

    val terms = ToolCatalog.highlightTermsForQuery(trimmed)
    if (terms.isEmpty()) return AnnotatedString(text)

    val lowerText = text.lowercase()
    val ranges = mutableListOf<IntRange>()

    for (term in terms) {
        if (term.isEmpty()) continue
        var startIndex = 0
        while (startIndex < lowerText.length) {
            val found = lowerText.indexOf(term, startIndex = startIndex)
            if (found < 0) break
            ranges.add(found until (found + term.length))
            startIndex = found + term.length
        }
    }

    if (ranges.isEmpty()) return AnnotatedString(text)

    // Merge overlapping / adjacent ranges cleanly
    val sorted = ranges.sortedBy { it.first }
    val merged = mutableListOf<IntRange>()
    for (range in sorted) {
        if (merged.isEmpty()) {
            merged.add(range)
        } else {
            val prev = merged.last()
            if (range.first <= prev.last + 1) {
                merged[merged.lastIndex] = prev.first..maxOf(prev.last, range.last)
            } else {
                merged.add(range)
            }
        }
    }

    val highlightStyle = SpanStyle(
        background = highlightBg,
        color = highlightInk,
        fontWeight = FontWeight.Bold,
    )

    return buildAnnotatedString {
        append(text)
        for (span in merged) {
            addStyle(
                style = highlightStyle,
                start = span.first,
                end = (span.last + 1).coerceAtMost(text.length),
            )
        }
    }
}

/**
 * Crisp yellow match indicator with a check-tick icon so users can immediately confirm
 * why and where a tool matched their live search query.
 */
@Composable
fun SearchMatchIndicatorChip(
    label: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val bgColor = if (isDarkSurface) SearchHighlightTokens.MatchChipDarkBg else SearchHighlightTokens.MatchChipLightBg
    val fgColor = if (isDarkSurface) SearchHighlightTokens.MatchYellow else SearchHighlightTokens.MatchChipLightText
    val borderColor = SearchHighlightTokens.MatchYellow.copy(alpha = if (isDarkSurface) 0.55f else 0.85f)

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(StudioGrid.HairlineBorder, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) StudioGrid.Space8 else StudioGrid.Space8,
                vertical = StudioGrid.Space4,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(StudioGrid.Space4),
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Search match",
                tint = if (isDarkSurface) SearchHighlightTokens.MatchYellow else Color(0xFFCA8A04),
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

package com.pure.launcher.ui.apps.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pure.launcher.designsystem.PureTheme
import com.pure.launcher.util.HangulUtils
import java.util.Locale

@Composable
fun AlphabetIndex(
    availableLetters: Set<Char>,
    onLetterSelected: (Char) -> Unit,
    modifier: Modifier = Modifier
) {
    val isKoreanLocale = remember { Locale.getDefault().language == "ko" }

    // Construct alphabet rail: incorporates active Korean Choseong if present
    val alphabet = remember(availableLetters, isKoreanLocale) {
        val koreanLetters = HangulUtils.CHOSEONG_LIST.filter { availableLetters.contains(it) }
        val englishLetters = ('A'..'Z').toList()

        when {
            koreanLetters.isEmpty() -> englishLetters + listOf('#')
            isKoreanLocale -> koreanLetters + englishLetters + listOf('#')
            else -> englishLetters + koreanLetters + listOf('#')
        }
    }

    var columnHeightPx by remember { mutableIntStateOf(1) }

    Column(
        modifier = modifier
            .onGloballyPositioned { coordinates ->
                columnHeightPx = coordinates.size.height.coerceAtLeast(1)
            }
            .pointerInput(alphabet) {
                detectTapGestures { offset ->
                    val itemHeight = columnHeightPx / alphabet.size.toFloat()
                    val index = (offset.y / itemHeight).toInt().coerceIn(0, alphabet.lastIndex)
                    onLetterSelected(alphabet[index])
                }
            }
            .pointerInput(alphabet) {
                detectVerticalDragGestures { change, _ ->
                    val itemHeight = columnHeightPx / alphabet.size.toFloat()
                    val index = (change.position.y / itemHeight).toInt().coerceIn(0, alphabet.lastIndex)
                    onLetterSelected(alphabet[index])
                }
            }
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        alphabet.forEach { letter ->
            val hasApps = availableLetters.contains(letter)
            Text(
                text = letter.toString(),
                style = PureTheme.typography.micro.copy(fontSize = 9.sp),
                color = if (hasApps) PureTheme.colors.textSecondary else PureTheme.colors.textTertiary.copy(alpha = 0.35f)
            )
        }
    }
}

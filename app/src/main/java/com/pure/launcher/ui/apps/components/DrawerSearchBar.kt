package com.pure.launcher.ui.apps.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.pure.launcher.designsystem.PureTheme

@Composable
fun DrawerSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(
                color = PureTheme.colors.surfaceSubtle,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = PureTheme.spacing.md),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                // Korean/Japanese IME fix: `query` comes from AppDrawerViewModel's combine()
                // StateFlow pipeline and can lag one recomposition behind the keystroke.
                // Binding BasicTextField's value directly to that lagging state resets the
                // IME's in-progress jamo composition on every recomposition (e.g. typing
                // "웹" renders as "ㅞㅇ"). Buffer locally first and only re-sync from `query`
                // when it actually differs (e.g. external clear).
                var localQuery by remember(query) { mutableStateOf(query) }

                if (localQuery.isEmpty()) {
                    Text(
                        text = "Search apps",
                        style = PureTheme.typography.body,
                        color = PureTheme.colors.textTertiary
                    )
                }

                BasicTextField(
                    value = localQuery,
                    onValueChange = {
                        localQuery = it
                        onQueryChange(it)
                    },
                    singleLine = true,
                    textStyle = PureTheme.typography.body.copy(color = PureTheme.colors.textPrimary),
                    cursorBrush = SolidColor(PureTheme.colors.textPrimary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (query.isNotEmpty()) {
                Text(
                    text = "✕",
                    style = PureTheme.typography.body,
                    color = PureTheme.colors.textTertiary,
                    modifier = Modifier
                        .clickable { onQueryChange("") }
                        .padding(start = PureTheme.spacing.xs, end = PureTheme.spacing.xxs)
                )
            }
        }
    }
}

// SPDX-License-Identifier: AGPL-3.0-or-later
package top.lucas04.hyperchanger

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal data class ConfigurationSearchResult(
    val key: String,
    val title: String,
    val description: String,
    val scopes: String,
    val iconRes: Int? = null,
    val requiresService: Boolean = true,
    val onClick: () -> Unit,
)

@Composable
internal fun SearchResultPreference(result: ConfigurationSearchResult, enabled: Boolean, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    result.title,
                    style = MiuixTheme.textStyles.body1,
                    color = colors.onSurface.copy(alpha = if (enabled) 1f else .38f),
                )
                if (result.description.isNotBlank()) {
                    Text(
                        result.description,
                        modifier = Modifier.padding(top = 4.dp),
                        style = MiuixTheme.textStyles.body2,
                        color = colors.onSurfaceVariantSummary.copy(alpha = if (enabled) 1f else .38f),
                    )
                }
            }
            result.iconRes?.let { resource ->
                androidx.compose.foundation.Image(
                    painter = painterResource(resource),
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    colorFilter = ColorFilter.tint(colors.primary.copy(alpha = if (enabled) 1f else .38f)),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                result.scopes,
                modifier = Modifier.weight(1f),
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary.copy(alpha = if (enabled) 1f else .38f),
            )
            androidx.compose.foundation.Image(
                painter = rememberSymbolPainter(MiuixIcons.Symbol.ChevronForward),
                contentDescription = null,
                modifier = Modifier.padding(start = 12.dp).size(18.dp),
                colorFilter = ColorFilter.tint(colors.onSurfaceVariantSummary.copy(alpha = if (enabled) 1f else .38f)),
            )
        }
    }
}

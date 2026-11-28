package io.github.guimc233.oplusprivacyguard.ui.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guimc233.oplusprivacyguard.model.ContributorCatalog
import io.github.guimc233.oplusprivacyguard.ui.state.AppUiState
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun MiuixContributorsSection(ui: AppUiState) {
    MiuixSectionTitle(text = "贡献者")
    Card {
        val contributors = ContributorCatalog.ALL
        contributors.forEachIndexed { idx, contributor ->
            ArrowPreference(
                title = "${contributor.name} (${contributor.handle})",
                summary = contributor.role,
                onClick = { ui.openExternalUrl(contributor.url) },
                startAction = {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MiuixTheme.colorScheme.secondaryContainer),
                    ) {
                        Text(
                            text = contributor.name.take(1),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MiuixTheme.colorScheme.primary,
                        )
                    }
                },
            )
            if (idx != contributors.lastIndex) {
                HorizontalDivider()
            }
        }
    }
}

package io.github.guimc233.oplusprivacyguard.ui.miuix

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.guimc233.oplusprivacyguard.model.ContributorCatalog
import io.github.guimc233.oplusprivacyguard.ui.components.ContributorAvatar
import io.github.guimc233.oplusprivacyguard.ui.state.AppUiState
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.preference.ArrowPreference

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
                    ContributorAvatar(
                        avatarRes = contributor.avatarRes,
                        contentDescription = contributor.name,
                        size = 36.dp,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                },
            )
            if (idx != contributors.lastIndex) {
                HorizontalDivider()
            }
        }
    }
}

package io.github.guimc233.oplusprivacyguard.ui.md3e

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guimc233.oplusprivacyguard.model.ContributorCatalog
import io.github.guimc233.oplusprivacyguard.ui.components.ContributorAvatar
import io.github.guimc233.oplusprivacyguard.ui.state.AppUiState

@Composable
internal fun Md3ContributorsSection(ui: AppUiState) {
    Md3SectionTitle("贡献者")
    val contributors = ContributorCatalog.ALL
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        contributors.forEachIndexed { index, contributor ->
            Surface(
                shape = expressiveSegmentShape(index, contributors.size),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                onClick = { ui.openExternalUrl(contributor.url) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ContributorAvatar(
                        avatarRes = contributor.avatarRes,
                        contentDescription = contributor.name,
                        size = 40.dp,
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${contributor.name} · ${contributor.handle}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = contributor.role,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "›",
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

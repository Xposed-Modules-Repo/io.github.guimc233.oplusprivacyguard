package io.github.guimc233.oplusprivacyguard.ui.kawaii

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guimc233.oplusprivacyguard.model.ContributorCatalog
import io.github.guimc233.oplusprivacyguard.ui.state.AppUiState

@Composable
internal fun KawaiiContributorsSection(ui: AppUiState) {
    KawaiiSectionTitle("贡献者")
    val contributors = ContributorCatalog.ALL
    KawaiiSoftCard(padding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)) {
        contributors.forEachIndexed { idx, contributor ->
            val bg = if (idx % 2 == 0) KawaiiTokens.PinkWash else KawaiiTokens.LavenderWash
            val fg = if (idx % 2 == 0) KawaiiTokens.DeepPinkText else KawaiiTokens.LavenderText
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { ui.openExternalUrl(contributor.url) }
                    .padding(vertical = 12.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(bg)
                        .border(1.dp, KawaiiTokens.PinkBorder, CircleShape),
                ) {
                    Text(
                        text = contributor.name.take(1),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = fg,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${contributor.name} · ${contributor.handle}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = KawaiiTokens.StoneText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = contributor.role,
                        fontSize = 12.5.sp,
                        color = KawaiiTokens.MutedStone,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text("›", fontSize = 18.sp, color = KawaiiTokens.DeepPink)
            }
            if (idx != contributors.lastIndex) {
                KawaiiDivider()
            }
        }
    }
}

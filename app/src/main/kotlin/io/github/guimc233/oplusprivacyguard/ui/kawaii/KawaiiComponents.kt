package io.github.guimc233.oplusprivacyguard.ui.kawaii

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@Composable
internal fun KawaiiSoftCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && (onClick != null || onLongClick != null)) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 420f),
        label = "kawaiiCardScale",
    )
    val shape = RoundedCornerShape(KawaiiTokens.CardRadius)
    Surface(
        shape = shape,
        color = KawaiiTokens.PureWhite,
        border = BorderStroke(1.dp, KawaiiTokens.PinkBorder),
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = KawaiiTokens.PinkShadow.copy(alpha = 0.45f),
                spotColor = KawaiiTokens.PinkShadow.copy(alpha = 0.45f),
            )
            .clip(shape)
            .let { mod ->
                if (onClick != null || onLongClick != null) {
                    mod.combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { onClick?.invoke() },
                        onLongClick = onLongClick,
                    )
                } else {
                    mod
                }
            },
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

@Composable
internal fun KawaiiPastelChip(
    text: String,
    containerColor: Color,
    contentColor: Color,
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(containerColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
        )
    }
}

@Composable
internal fun KawaiiBouncyButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 420f),
        label = "kawaiiBtnScale",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.48f
            }
            .shadow(
                elevation = 6.dp,
                shape = CircleShape,
                ambientColor = KawaiiTokens.PinkShadow,
                spotColor = KawaiiTokens.PinkShadow,
            )
            .clip(CircleShape)
            .background(KawaiiTokens.Pink)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Text(
            text = text,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = KawaiiTokens.PureWhite,
            maxLines = 1,
        )
    }
}

@Composable
internal fun KawaiiSecondaryButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(CircleShape)
            .background(KawaiiTokens.PinkWash)
            .border(1.dp, KawaiiTokens.PinkBorder, CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Text(
            text = text,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = KawaiiTokens.StoneText,
            maxLines = 1,
        )
    }
}

@Composable
internal fun KawaiiSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) KawaiiTokens.Pink else Color(0xFFF3ECE4),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "kawaiiTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 3.dp,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 420f),
        label = "kawaiiThumb",
    )
    Box(
        modifier = Modifier
            .width(50.dp)
            .height(29.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(vertical = 3.dp),
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(23.dp)
                .clip(CircleShape)
                .background(KawaiiTokens.PureWhite),
        )
    }
}

@Composable
internal fun KawaiiSectionTitle(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp,
        color = KawaiiTokens.DeepPinkText,
        modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
    )
}

@Composable
internal fun KawaiiDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(KawaiiTokens.PinkBorder.copy(alpha = 0.55f)),
    )
}

@Composable
internal fun KawaiiDialogShell(
    title: String,
    summary: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(KawaiiTokens.PanelRadius),
            color = KawaiiTokens.PureWhite,
            border = BorderStroke(1.dp, KawaiiTokens.PinkBorder),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(KawaiiTokens.PanelRadius),
                    ambientColor = KawaiiTokens.PinkShadow,
                    spotColor = KawaiiTokens.PinkShadow,
                ),
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Text(
                    text = title,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = KawaiiTokens.StoneText,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = summary,
                    fontSize = 13.5.sp,
                    color = KawaiiTokens.MutedStone,
                )
                Spacer(modifier = Modifier.height(16.dp))
                content()
            }
        }
    }
}

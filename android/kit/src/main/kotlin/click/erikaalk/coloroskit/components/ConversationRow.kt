package click.erikaalk.coloroskit.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import click.erikaalk.coloroskit.material.CoPressMask
import click.erikaalk.coloroskit.tokens.CoTokens

/** 会话列表行（spec 10 §8）。未读状态同时反映在标题、红点和读屏描述上。 */
@Composable
fun CoConversationRow(
    title: String, preview: String, time: String, avatar: @Composable () -> Unit, onClick: () -> Unit,
    modifier: Modifier = Modifier, note: String? = null, unread: Boolean = false,
) {
    val row = CoTokens.Chat.Conversation
    val c = CoTokens.Color
    val text = CoTokens.Type
    val interaction = remember { MutableInteractionSource() }
    val secondary = text.bodyL.toTextStyle().copy(color = c.label2.current)
    Box(modifier.fillMaxWidth().heightIn(min = row.minHeight)
        .clickable(interaction, indication = null, role = Role.Button, onClick = onClick)
        .semantics { if (unread) stateDescription = "未读" }, contentAlignment = Alignment.CenterStart) {
        Row(Modifier.fillMaxWidth().padding(horizontal = row.paddingH, vertical = row.paddingV), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(row.avatar).clip(CircleShape).clearAndSetSemantics {}, contentAlignment = Alignment.Center) { avatar() }
            Spacer(Modifier.width(row.avatarGap))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicText(buildAnnotatedString {
                        append(title)
                        if (!note.isNullOrEmpty()) withStyle(secondary.toSpanStyle()) { append("  "); append(note) }
                    }, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = text.bodyXL.toTextStyle().copy(color = c.label1.current, fontWeight = if (unread) FontWeight.Bold else FontWeight.Medium))
                    BasicText(time, maxLines = 1, overflow = TextOverflow.Ellipsis, style = text.caption.toTextStyle().copy(color = c.label2.current))
                }
                Spacer(Modifier.height(row.previewGap))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicText(preview, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, style = secondary)
                    if (unread) Box(Modifier.clearAndSetSemantics {}) { CoRedDot() }
                }
            }
        }
        CoPressMask(interaction, RectangleShape, CoTokens.List.pressMask, CoTokens.List.pressMaskMinProgress, Modifier.matchParentSize())
    }
}

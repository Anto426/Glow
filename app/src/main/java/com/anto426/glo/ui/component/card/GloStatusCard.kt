package com.anto426.glo.ui.component.card

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.anto426.glo.ui.component.GloComponentDefaults

data class GloStatusMetric(
    val label: String,
    val value: String
)

data class GloCardAction(
    val text: String,
    val onClick: () -> Unit,
    val icon: ImageVector? = null,
    val style: GloCardActionStyle = GloCardActionStyle.Primary,
    val enabled: Boolean = true,
)

enum class GloCardActionStyle {
    Primary,
    Secondary,
    Destructive
}

@Composable
fun GloStatusCard(
    title: String,
    statusText: String,
    statusColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    shape: Shape = GloComponentDefaults.CardShape,
    containerColor: Color = GloComponentDefaults.CardContainer,
    contentColor: Color = GloComponentDefaults.PrimaryText,
    supportingContentColor: Color = GloComponentDefaults.SecondaryText,
    border: BorderStroke? = GloComponentDefaults.CardBorder,
    iconContainerColor: Color = GloComponentDefaults.AccentContainer,
    iconTint: Color = GloComponentDefaults.AccentContent,
    metrics: List<GloStatusMetric> = emptyList(),
    primaryAction: GloCardAction? = null,
    secondaryAction: GloCardAction? = null,
    actionsStacked: Boolean = false
) {
    GloCard(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        containerColor = containerColor,
        contentColor = contentColor,
        border = border,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GloIconBadge(
                icon = icon,
                containerColor = iconContainerColor,
                iconTint = iconTint
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GloStatusDot(color = statusColor)
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = supportingContentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (metrics.isNotEmpty()) {
            HorizontalDivider(color = GloComponentDefaults.DividerColor)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                metrics.forEach { metric ->
                    GloMetricBlock(
                        metric = metric,
                        modifier = Modifier.fillMaxWidth(),
                        contentColor = contentColor,
                        supportingContentColor = supportingContentColor,
                        accentColor = statusColor
                    )
                }
            }
        }

        if (primaryAction != null || secondaryAction != null) {
            if (actionsStacked) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    primaryAction?.let {
                        GloActionButton(
                            action = it,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    secondaryAction?.let {
                        GloActionButton(
                            action = it,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    primaryAction?.let {
                        GloActionButton(
                            action = it,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    secondaryAction?.let {
                        GloActionButton(
                            action = it,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GloActionButton(
    action: GloCardAction,
    modifier: Modifier = Modifier,
    alignContentStart: Boolean = false
) {
    when (action.style) {
        GloCardActionStyle.Primary -> {
            Button(
                onClick = action.onClick,
                enabled = action.enabled,
                modifier = modifier.heightIn(min = 40.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                GloActionButtonContent(action, alignContentStart)
            }
        }

        GloCardActionStyle.Secondary -> {
            OutlinedButton(
                onClick = action.onClick,
                enabled = action.enabled,
                modifier = modifier.heightIn(min = 40.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                GloActionButtonContent(action, alignContentStart)
            }
        }

        GloCardActionStyle.Destructive -> {
            OutlinedButton(
                onClick = action.onClick,
                enabled = action.enabled,
                modifier = modifier.heightIn(min = 40.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                GloActionButtonContent(action, alignContentStart)
            }
        }
    }
}

@Composable
private fun GloMetricBlock(
    metric: GloStatusMetric,
    modifier: Modifier = Modifier,
    contentColor: Color = GloComponentDefaults.PrimaryText,
    supportingContentColor: Color = GloComponentDefaults.SecondaryText,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 3.dp, height = 24.dp)
                .background(accentColor.copy(alpha = 0.6f), RoundedCornerShape(2.dp))
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = metric.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = supportingContentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = metric.value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GloActionButtonContent(
    action: GloCardAction,
    alignContentStart: Boolean
) {
    Row(
        modifier = if (alignContentStart) Modifier.fillMaxWidth() else Modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (alignContentStart) Arrangement.Start else Arrangement.Center
    ) {
        action.icon?.let { icon ->
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = action.text,
            modifier = if (alignContentStart) Modifier.weight(1f, fill = false) else Modifier,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GloIconBadge(
    icon: ImageVector,
    containerColor: Color,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(40.dp),
        shape = CircleShape,
        color = containerColor,
        contentColor = iconTint
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun GloStatusDot(
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(8.dp)
            .background(color, CircleShape)
    )
}

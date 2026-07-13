package com.anto426.glo.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocationSearching
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.anto426.glo.navigation.AppNavigationConfig
import com.anto426.glo.navigation.AppRoute
import com.anto426.glo.navigation.AppRouteSpec
import com.anto426.glo.ui.motion.GloMotionDuration
import com.anto426.glo.ui.motion.MotionCenter

enum class GloNavigationBarStyle {
    Docked,
    Floating
}

@Composable
fun GloNavigationBar(
    currentSpec: AppRouteSpec,
    onRouteSelected: (AppRouteSpec) -> Unit,
    modifier: Modifier = Modifier,
    routes: List<AppRouteSpec> = AppNavigationConfig.topLevelRoutes,
    style: GloNavigationBarStyle = GloNavigationBarStyle.Floating,
    containerOpacity: Float = 1f,
    showLabels: Boolean = true
) {
    when (style) {
        GloNavigationBarStyle.Docked -> {
            NavigationBar(
                modifier = modifier,
                containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = containerOpacity)
            ) {
                routes.forEach { spec ->
                    val selected = currentSpec.route.id == spec.route.id
                    NavigationBarItem(
                        selected = selected,
                        onClick = { onRouteSelected(spec) },
                        icon = {
                            Icon(
                                imageVector = spec.route.navigationIcon(),
                                contentDescription = stringResource(spec.titleRes)
                            )
                        },
                        label = if (showLabels) {
                            {
                                GloNavigationLabel(text = stringResource(spec.titleRes))
                            }
                        } else {
                            null
                        }
                    )
                }
            }
        }

        GloNavigationBarStyle.Floating -> {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .background(Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .wrapContentWidth()
                        .height(if (showLabels) 76.dp else 64.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = containerOpacity),
                    tonalElevation = 3.dp,
                    shadowElevation = 8.dp,
                    border = null
                ) {
                    CompositionLocalProvider(
                        LocalTextStyle provides LocalTextStyle.current.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            routes.forEach { spec ->
                                GloFloatingNavigationItem(
                                    spec = spec,
                                    selected = currentSpec.route.id == spec.route.id,
                                    showLabel = showLabels,
                                    onClick = { onRouteSelected(spec) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GloFloatingNavigationItem(
    spec: AppRouteSpec,
    selected: Boolean,
    showLabel: Boolean,
    onClick: () -> Unit
) {
    val itemAnimation = MotionCenter.tweenSpec<Float>(GloMotionDuration.Short)
    val colorAnimation = MotionCenter.tweenSpec<Color>(GloMotionDuration.Short)
    
    val alpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0.58f,
        animationSpec = itemAnimation,
        label = "GloNavAlpha"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.96f,
        animationSpec = itemAnimation,
        label = "GloNavScale"
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = colorAnimation,
        label = "GloNavContainer"
    )

    Surface(
        modifier = Modifier
            .scale(scale)
            .alpha(alpha)
            .width(if (showLabel) 102.dp else 54.dp)
            .height(if (showLabel) 62.dp else 48.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        shape = CircleShape,
        color = containerColor,
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = spec.route.navigationIcon(),
                contentDescription = stringResource(spec.titleRes),
                modifier = Modifier.size(24.dp)
            )
            if (showLabel) {
                GloNavigationLabel(text = stringResource(spec.titleRes))
            }
        }
    }
}

@Composable
private fun GloNavigationLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .width(100.dp)
            .basicMarquee(iterations = Int.MAX_VALUE),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center
    )
}

fun AppRoute.navigationIcon(): ImageVector = when (this) {
    AppRoute.Home -> Icons.Rounded.Home
    AppRoute.Greetings -> Icons.Rounded.Favorite
    AppRoute.Sessions -> Icons.Rounded.History
    AppRoute.Settings -> Icons.Rounded.Settings
    AppRoute.FindDevice -> Icons.Rounded.LocationSearching
    AppRoute.Theme, AppRoute.Language, AppRoute.ManageDevices,
    AppRoute.Account, AppRoute.AppInfo, AppRoute.DeviceSettings, AppRoute.Firmware -> Icons.Rounded.Settings
}

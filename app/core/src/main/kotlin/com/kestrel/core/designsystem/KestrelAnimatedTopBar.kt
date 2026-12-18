// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.core.designsystem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.kestrel.domain.model.UserProfile
import kotlinx.coroutines.delay

/**
 * Reusable circular icon button with Kestrel spring compression, tap-glow shimmer,
 * and optional micro-rotation pulse on click.
 */
@Composable
fun KestrelSpringIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 20.dp,
    tint: Color = Color.White,
    containerColor: Color = Color.Black.copy(alpha = 0.46f),
    borderColor: Color = Color.White.copy(alpha = 0.20f),
    rotateOnClickDegrees: Float = 0f,
    badgeCount: Int = 0
) {
    val colors = KestrelTheme.colors
    val liquid = KestrelTheme.liquidGlass
    var clickNonce by remember { mutableIntStateOf(0) }
    var pulsing by remember { mutableStateOf(false) }

    LaunchedEffect(clickNonce) {
        if (clickNonce > 0 && rotateOnClickDegrees != 0f) {
            pulsing = true
            delay(220L)
            pulsing = false
        }
    }

    val rotation by animateFloatAsState(
        targetValue = if (pulsing) rotateOnClickDegrees else 0f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 420f),
        label = "kestrelIconPulseRot"
    )

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(
                if (liquid.enabled) {
                    Modifier.iosLiquidGlass(
                        tokens = liquid,
                        cornerRadius = 50.dp,
                        elevated = true
                    )
                } else {
                    Modifier
                        .background(containerColor)
                        .border(1.dp, borderColor, CircleShape)
                }
            )
            .kestrelButtonSpring(glowColor = colors.accent) {
                clickNonce++
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer { rotationZ = rotation }
        )

        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 4.dp)
                    .clip(CircleShape)
                    .background(colors.accent)
                    .padding(horizontal = 4.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                    color = colors.onAccent,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 10.sp
                )
            }
        }
    }
}

/**
 * Animated Top Bar with GPU spring entrance/exit, smooth provider-label morphing,
 * tactile press-glow buttons, and origin-top-right frosted dropdown reveal.
 * Drop-in companion for [HubTopBar] inside `KestrelAppShell.kt`.
 */
@Composable
fun KestrelAnimatedTopBar(
    visible: Boolean,
    activeProfile: UserProfile,
    onOpenSingleProviderSearch: () -> Unit,
    onSwitchProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    activeProviderName: String? = null,
    onOpenNotifications: (() -> Unit)? = null,
    unreadNotificationsCount: Int = 0
) {
    val colors = KestrelTheme.colors
    val liquid = KestrelTheme.liquidGlass
    var menuExpanded by remember { mutableStateOf(false) }

    AnimatedVisibility(
        visible = visible,
        enter = kestrelTopBarEnterTransition(),
        exit = kestrelTopBarExitTransition(),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Top-Left Single-Provider Search Pill with animated provider label morph
                Row(
                    modifier = Modifier
                        .height(42.dp)
                        .clip(CircleShape)
                        .then(
                            if (liquid.enabled) {
                                Modifier.iosLiquidGlass(
                                    tokens = liquid,
                                    cornerRadius = 50.dp,
                                    elevated = true
                                )
                            } else {
                                Modifier
                                    .background(Color.Black.copy(alpha = 0.48f))
                                    .border(
                                        1.2.dp,
                                        if (!activeProviderName.isNullOrBlank()) {
                                            colors.accent.copy(alpha = 0.58f)
                                        } else {
                                            Color.White.copy(alpha = 0.22f)
                                        },
                                        CircleShape
                                    )
                            }
                        )
                        .kestrelButtonSpring(glowColor = colors.accent, onClick = onOpenSingleProviderSearch)
                        .padding(horizontal = if (!activeProviderName.isNullOrBlank()) 13.dp else 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Search selected provider",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )

                    AnimatedContent(
                        targetState = activeProviderName.orEmpty(),
                        transitionSpec = {
                            (fadeIn(tween(180)) + slideInVertically(tween(200)) { it / 2 })
                                .togetherWith(fadeOut(tween(120)) + slideOutVertically(tween(140)) { -it / 2 })
                        },
                        label = "topBarProviderLabel"
                    ) { label ->
                        if (label.isNotBlank()) {
                            Text(
                                text = label,
                                color = Color.White.copy(alpha = 0.94f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 104.dp)
                            )
                        }
                    }
                }

                // Top-Right Action Cluster (Optional Bell + Settings Gear + Profile Avatar)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onOpenNotifications != null) {
                        KestrelSpringIconButton(
                            icon = Icons.Outlined.Notifications,
                            contentDescription = "Notifications",
                            onClick = onOpenNotifications,
                            rotateOnClickDegrees = -14f,
                            badgeCount = unreadNotificationsCount
                        )
                    }

                    KestrelSpringIconButton(
                        icon = Icons.Outlined.Settings,
                        contentDescription = "Open Settings",
                        onClick = onOpenSettings,
                        rotateOnClickDegrees = 45f
                    )

                    Box {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.46f))
                                .border(1.5.dp, colors.accent.copy(alpha = 0.72f), CircleShape)
                                .kestrelButtonSpring(glowColor = colors.accent) {
                                    menuExpanded = !menuExpanded
                                }
                                .padding(3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ProfileAvatarBadge(
                                name = activeProfile.name,
                                avatarUrl = activeProfile.avatarUrl,
                                avatarColorHex = activeProfile.avatarColorHex,
                                size = 34.dp,
                                borderColor = Color.Transparent
                            )
                        }

                        if (menuExpanded) {
                            val slidePx = with(LocalDensity.current) { 18.dp.toPx() }
                            Popup(
                                alignment = Alignment.TopEnd,
                                offset = IntOffset(0, 126),
                                onDismissRequest = { menuExpanded = false },
                                properties = PopupProperties(focusable = true)
                            ) {
                                val popupProgress = remember { Animatable(0f) }
                                LaunchedEffect(Unit) {
                                    popupProgress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = spring(dampingRatio = 0.74f, stiffness = 480f)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(if (liquid.enabled) liquid.cardCornerDp else 22.dp),
                                    color = if (liquid.enabled) Color.Transparent else colors.surfaceLow.copy(alpha = 0.96f),
                                    shadowElevation = if (liquid.enabled) 0.dp else 18.dp,
                                    modifier = Modifier
                                        .width(224.dp)
                                        .kestrelTopRightPopoverReveal(
                                            progress = popupProgress.value,
                                            slidePx = slidePx
                                        )
                                        .then(
                                            if (liquid.enabled) {
                                                Modifier.iosLiquidGlass(
                                                    tokens = liquid,
                                                    cornerRadius = liquid.cardCornerDp,
                                                    elevated = true
                                                )
                                            } else {
                                                Modifier.border(
                                                    1.dp,
                                                    colors.borderStrong,
                                                    RoundedCornerShape(22.dp)
                                                )
                                            }
                                        )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 4.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            ProfileAvatarBadge(
                                                name = activeProfile.name,
                                                avatarUrl = activeProfile.avatarUrl,
                                                avatarColorHex = activeProfile.avatarColorHex,
                                                size = 34.dp
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = activeProfile.name,
                                                    color = colors.textPrimary,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "Active Profile",
                                                    color = colors.textMuted,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }

                                        HorizontalDivider(color = colors.borderSubtle)

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(colors.surfaceHigh.copy(alpha = 0.65f))
                                                .kestrelButtonSpring(glowColor = colors.accent) {
                                                    menuExpanded = false
                                                    onSwitchProfile()
                                                }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.PersonOutline,
                                                contentDescription = null,
                                                tint = colors.textPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Switch Profile",
                                                color = colors.textPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp
                                            )
                                        }

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(colors.accentDim)
                                                .border(1.dp, colors.accentBorder, RoundedCornerShape(14.dp))
                                                .kestrelButtonSpring(glowColor = colors.accent) {
                                                    menuExpanded = false
                                                    onOpenSettings()
                                                }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Settings,
                                                contentDescription = null,
                                                tint = colors.accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Settings",
                                                color = colors.textPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

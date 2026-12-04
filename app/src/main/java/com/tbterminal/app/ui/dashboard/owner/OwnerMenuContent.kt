package com.tbterminal.app.ui.dashboard.owner

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tbterminal.app.data.model.UserProfile
import com.tbterminal.app.ui.common.LocalStoreIdentity
import com.tbterminal.app.ui.common.displayStoreName
import com.tbterminal.app.ui.components.TbLayoutInfo
import com.tbterminal.app.ui.dashboard.LocalBackofficeAccountSheet
import com.tbterminal.app.ui.dashboard.admin.AdminDestination
import com.tbterminal.app.ui.theme.TbOutline
import com.tbterminal.app.ui.theme.TbSurface
import java.util.Locale
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val MenuBrandGreen = Color(0xFF047857)
private val MenuBrandTint = Color(0xFFECFDF5)
private val MenuCardBorder = TbOutline.copy(alpha = 0.25f)
private val MenuRowDivider = Color(0xFFF1F5F9)
private val MenuBadgeBg = Color(0xFFF1F5F9)
private val MenuTextPrimary = Color(0xFF1E293B)
private val MenuTextSecondary = Color(0xFF64748B)
private val MenuBadgeText = Color(0xFF475569)
private val MenuChevron = Color(0xFF94A3B8)
private val MenuDestructiveRed = Color(0xFFE11D48)
private val MenuDestructiveTint = Color(0xFFFFF1F2)
private val HubMotionEaseOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

@Composable
internal fun OwnerMenuContent(
    layout: TbLayoutInfo,
    sessionName: String,
    role: String,
    profile: UserProfile?,
    onProfileClick: () -> Unit,
    onNavigate: (AdminDestination) -> Unit,
    onLogout: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val groups = remember(role) { ownerMenuGroups(role) }
    val columns = remember(groups, layout.isCompact) { ownerMenuColumns(groups, expanded = !layout.isCompact) }
    val entrance = rememberStaggeredEntrance(stepCount = 1 + groups.size)
    val density = LocalDensity.current
    val profileSlidePx = remember(density) { with(density) { 14.dp.toPx() } }
    val groupBaseSlidePx = remember(density) { with(density) { 18.dp.toPx() } }
    val groupStepSlidePx = remember(density) { with(density) { 4.dp.toPx() } }
    val displayName = profile?.name?.takeIf(String::isNotBlank) ?: sessionName
    val username = profile?.username?.takeIf(String::isNotBlank)
    val storeName = LocalStoreIdentity.current.displayStoreName()
    val roleLabel = when {
        username != null -> "@$username · Pemilik Toko"
        storeName.isNotBlank() -> "Pemilik · $storeName"
        else -> "Pemilik Toko"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = if (layout.isCompact) 12.dp else 0.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(if (layout.isCompact) 14.dp else 18.dp),
    ) {
        val openAccountSheet = LocalBackofficeAccountSheet.current
        RoleMenuProfileCard(
            displayName = displayName,
            roleLabel = roleLabel,
            onClick = { openAccountSheet?.invoke() ?: onProfileClick() },
            testTag = "owner-menu-profile",
            modifier = (if (layout.isCompact) Modifier.padding(horizontal = 16.dp) else Modifier)
                .staggeredEntrance(profileSlidePx) { entrance.progress(0) },
        )
        if (layout.isCompact) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                groups.forEachIndexed { index, group ->
                    OwnerMenuGroupSection(
                        group = group,
                        compact = true,
                        onNavigate = onNavigate,
                        onLogout = onLogout,
                        modifier = Modifier.staggeredEntrance(groupBaseSlidePx + index * groupStepSlidePx) {
                            entrance.progress(1 + index)
                        },
                    )
                }
            }
        } else {
            val groupIndices = remember(groups) {
                groups.mapIndexed { idx, group -> group.titleRes to idx }.toMap()
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                columns.forEach { column ->
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        column.forEach { group ->
                            val index = groupIndices[group.titleRes] ?: 0
                            OwnerMenuGroupSection(
                                group = group,
                                compact = false,
                                onNavigate = onNavigate,
                                onLogout = onLogout,
                                modifier = Modifier.staggeredEntrance(groupBaseSlidePx + index * groupStepSlidePx) {
                                    entrance.progress(1 + index)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerMenuGroupSection(
    group: OwnerMenuGroup,
    compact: Boolean,
    onNavigate: (AdminDestination) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val openAccountSheet = LocalBackofficeAccountSheet.current
    val groupTitle = stringResource(group.titleRes)
    val items = group.actions.map { action ->
        RoleMenuItemSpec(
            key = action.name,
            icon = action.icon(),
            title = stringResource(action.titleRes),
            subtitle = action.subtitle,
            isDestructive = action == OwnerMenuAction.LOGOUT,
            testTag = "owner-menu-${action.name}",
            onClick = {
                when (action) {
                    OwnerMenuAction.LOGOUT -> onLogout()
                    OwnerMenuAction.ACCOUNT -> openAccountSheet?.invoke() ?: Unit
                    else -> action.destination?.let(onNavigate)
                }
            },
        )
    }
    RoleMenuGroupCard(
        title = groupTitle,
        items = items,
        modifier = modifier,
        compact = compact,
    )
}

private fun OwnerMenuAction.icon(): ImageVector = when (this) {
    OwnerMenuAction.CUSTOMERS -> Icons.Outlined.Groups
    OwnerMenuAction.SUPPLIERS -> Icons.Outlined.Group
    OwnerMenuAction.QUOTATIONS -> Icons.Outlined.Description
    OwnerMenuAction.USERS -> Icons.Outlined.Person
    OwnerMenuAction.EXPORT_DATA -> Icons.Outlined.Download
    OwnerMenuAction.STORE_SETTINGS -> Icons.Outlined.Storefront
    OwnerMenuAction.DEVICE_SETTINGS -> Icons.Outlined.Print
    OwnerMenuAction.SETTINGS -> Icons.Outlined.Settings
    OwnerMenuAction.SYNC -> Icons.Outlined.Sync
    OwnerMenuAction.ACTIVITY -> Icons.Outlined.Security
    OwnerMenuAction.SECURITY_LOG -> Icons.Outlined.Lock
    OwnerMenuAction.ACCOUNT -> Icons.Outlined.Person
    OwnerMenuAction.LOGOUT -> Icons.AutoMirrored.Outlined.Logout
}

private class StaggeredEntranceState(
    private val steps: List<Animatable<Float, *>>,
) {
    fun progress(index: Int): Float = steps.getOrNull(index)?.value ?: 1f
}

@Composable
private fun rememberStaggeredEntrance(stepCount: Int): StaggeredEntranceState {
    val steps = remember(stepCount) { List(stepCount.coerceAtLeast(1)) { Animatable(0f) } }
    LaunchedEffect(steps) {
        coroutineScope {
            steps.forEachIndexed { index, anim ->
                launch {
                    delay(index * 45L)
                    anim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = 320,
                            easing = HubMotionEaseOut,
                        ),
                    )
                }
            }
        }
    }
    return remember(steps) { StaggeredEntranceState(steps) }
}

private fun Modifier.staggeredEntrance(
    slideDistancePx: Float,
    progress: () -> Float,
): Modifier = graphicsLayer {
    val current = progress()
    alpha = current
    translationY = (1f - current) * slideDistancePx
}

private data class RoleMenuItemSpec(
    val key: String,
    val icon: ImageVector,
    val title: String,
    val subtitle: String = "",
    val badgeText: String? = null,
    val badgeDotColor: Color? = null,
    val badgeBgColor: Color? = null,
    val badgeTextColor: Color? = null,
    val isDestructive: Boolean = false,
    val testTag: String,
    val onClick: () -> Unit,
)

@Composable
private fun RoleMenuProfileCard(
    displayName: String,
    roleLabel: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val initial = displayName.trim().firstOrNull()?.uppercase(Locale.ROOT) ?: "U"
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = TbSurface,
        border = BorderStroke(1.dp, MenuCardBorder),
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MenuBrandTint),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = initial,
                    color = MenuBrandGreen,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = displayName,
                    color = MenuTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = roleLabel,
                    color = MenuTextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Buka profil",
                tint = MenuChevron,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun RoleMenuGroupCard(
    title: String,
    items: List<RoleMenuItemSpec>,
    modifier: Modifier = Modifier,
    compact: Boolean = true,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (compact) Modifier.padding(horizontal = 16.dp) else Modifier),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title.uppercase(Locale.ROOT),
            modifier = Modifier.padding(horizontal = 4.dp),
            color = MenuTextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.7.sp,
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = TbSurface,
            border = BorderStroke(1.dp, MenuCardBorder),
            shadowElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp)),
            ) {
                items.forEachIndexed { index, item ->
                    RoleMenuRow(item = item)
                    if (index < items.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 62.dp, end = 16.dp),
                            color = MenuRowDivider,
                            thickness = 1.dp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleMenuRow(item: RoleMenuItemSpec) {
    val iconBg = if (item.isDestructive) MenuDestructiveTint else MenuBrandTint
    val iconTint = if (item.isDestructive) MenuDestructiveRed else MenuBrandGreen
    val textColor = if (item.isDestructive) MenuDestructiveRed else MenuTextPrimary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag(item.testTag)
            .clickable(role = Role.Button, onClick = item.onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = item.title,
            color = textColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (item.badgeText != null) {
            Surface(
                shape = CircleShape,
                color = item.badgeBgColor ?: MenuBadgeBg,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (item.badgeDotColor != null) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(item.badgeDotColor),
                        )
                    }
                    Text(
                        text = item.badgeText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = item.badgeTextColor ?: MenuBadgeText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MenuChevron,
            modifier = Modifier.size(18.dp),
        )
    }
}

package com.tbterminal.app.ui.users

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tbterminal.app.ui.customers.CustomerFilterOptionCard
import com.tbterminal.app.ui.dashboard.owner.ownerTextStyle
import com.tbterminal.app.ui.theme.Brand
import com.tbterminal.app.ui.theme.Ink
import com.tbterminal.app.ui.theme.Muted
import com.tbterminal.app.ui.theme.OnBrand

enum class UserStatusFilter(val label: String, val chipLabel: String) {
    All("Semua status", "Semua"),
    Active("Aktif", "Aktif"),
    Inactive("Nonaktif", "Nonaktif"),
}

enum class UserRoleFilter(val label: String) {
    All("Semua"),
    Kasir("Kasir"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun UserFilterSheet(
    roleFilter: UserRoleFilter,
    statusFilter: UserStatusFilter,
    onApplyFilter: (UserRoleFilter, UserStatusFilter) -> Unit,
    onDismiss: () -> Unit,
    sortOrder: UserSortOrder? = null,
    onSortApply: ((UserSortOrder) -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tempRoleFilter by remember(roleFilter) { mutableStateOf(roleFilter) }
    var tempStatusFilter by remember(statusFilter) { mutableStateOf(statusFilter) }
    var tempSortOrder by remember(sortOrder) { mutableStateOf(sortOrder ?: UserSortOrder.NAME_ASC) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 4.dp)
                        .background(Color(0xFFCBD5E1), RoundedCornerShape(2.dp)),
                )
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .testTag("user-filter-sheet"),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Filter Pengguna",
                        style = ownerTextStyle(
                            fontSize = 18.sp,
                            lineHeight = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Ink,
                        ),
                    )
                    Text(
                        text = if (sortOrder != null && onSortApply != null) {
                            "Atur peran, status, dan urutan pengguna"
                        } else {
                            "Atur peran dan status akun pengguna"
                        },
                        style = ownerTextStyle(
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Normal,
                            color = Muted,
                        ),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF1F5F9))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Tutup filter",
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Text(
                text = "Peran pengguna",
                style = ownerTextStyle(
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                ),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("user-filter"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                UserRoleFilter.entries.forEach { filter ->
                    CustomerFilterOptionCard(
                        label = filter.label,
                        isSelected = filter == tempRoleFilter,
                        onClick = { tempRoleFilter = filter },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("user-role-filter-${filter.name}"),
                    )
                }
            }

            Text(
                text = "Status akun",
                style = ownerTextStyle(
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                ),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                UserStatusFilter.entries.forEach { statusOption ->
                    CustomerFilterOptionCard(
                        label = statusOption.chipLabel,
                        isSelected = tempStatusFilter == statusOption,
                        onClick = { tempStatusFilter = statusOption },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("user-status-option-${statusOption.name}"),
                    )
                }
            }

            if (sortOrder != null && onSortApply != null) {
                Text(
                    text = "Urutan",
                    style = ownerTextStyle(
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Ink,
                    ),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    UserSortOrder.entries.forEach { order ->
                        CustomerFilterOptionCard(
                            label = order.label,
                            isSelected = tempSortOrder == order,
                            onClick = { tempSortOrder = order },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("user-sort-option-${order.name}"),
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = {
                        tempRoleFilter = UserRoleFilter.All
                        tempStatusFilter = UserStatusFilter.All
                        tempSortOrder = UserSortOrder.NAME_ASC
                        onApplyFilter(UserRoleFilter.All, UserStatusFilter.All)
                        onSortApply?.invoke(UserSortOrder.NAME_ASC)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("user-filter-reset"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Brand,
                    ),
                    border = BorderStroke(1.dp, Brand),
                ) {
                    Text(
                        text = "Reset",
                        style = ownerTextStyle(
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Brand,
                        ),
                    )
                }
                Button(
                    onClick = {
                        onApplyFilter(tempRoleFilter, tempStatusFilter)
                        onSortApply?.invoke(tempSortOrder)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("user-filter-done"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Brand,
                        contentColor = Color.White,
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                ) {
                    Text(
                        text = "Terapkan",
                        style = ownerTextStyle(
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = OnBrand,
                        ),
                    )
                }
            }
        }
    }
}

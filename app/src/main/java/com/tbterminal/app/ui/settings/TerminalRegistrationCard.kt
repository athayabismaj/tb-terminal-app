package com.tbterminal.app.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tbterminal.app.data.local.receipt.ReceiptNumberFormatter
import com.tbterminal.app.ui.theme.OnBrand
import com.tbterminal.app.ui.theme.OwnerBorder
import com.tbterminal.app.ui.theme.OwnerDivider
import com.tbterminal.app.ui.theme.TbAmber
import com.tbterminal.app.ui.theme.TbAmberLight
import com.tbterminal.app.ui.theme.TbError
import com.tbterminal.app.ui.theme.TbGreen
import com.tbterminal.app.ui.theme.TbGreenLight
import com.tbterminal.app.ui.theme.TbOutline
import com.tbterminal.app.ui.theme.TbSurface
import com.tbterminal.app.ui.theme.TbSurfaceMuted
import com.tbterminal.app.ui.theme.TbText
import com.tbterminal.app.ui.theme.TbTextMuted
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

data class TerminalCardActions(
    val onSyncTerminalStatus: () -> Unit,
    val onTerminalCodeInputChanged: (String) -> Unit,
    val onTerminalLabelInputChanged: (String) -> Unit,
    val onRegisterTerminal: () -> Unit,
    val onReassignTerminal: (targetCode: String, label: String?) -> Unit,
    val onDismissReassignWarning: () -> Unit,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TerminalRegistrationCard(
    role: String,
    uiState: SettingsUiState,
    actions: TerminalCardActions,
    modifier: Modifier = Modifier,
) {
    TerminalRegistrationCard(
        role = role,
        uiState = uiState,
        onSyncTerminalStatus = actions.onSyncTerminalStatus,
        onTerminalCodeInputChanged = actions.onTerminalCodeInputChanged,
        onTerminalLabelInputChanged = actions.onTerminalLabelInputChanged,
        onRegisterTerminal = actions.onRegisterTerminal,
        onReassignTerminal = actions.onReassignTerminal,
        onDismissReassignWarning = actions.onDismissReassignWarning,
        modifier = modifier,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TerminalRegistrationCard(
    role: String,
    uiState: SettingsUiState,
    onSyncTerminalStatus: () -> Unit,
    onTerminalCodeInputChanged: (String) -> Unit,
    onTerminalLabelInputChanged: (String) -> Unit,
    onRegisterTerminal: () -> Unit,
    onReassignTerminal: (targetCode: String, label: String?) -> Unit,
    onDismissReassignWarning: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val canManageTerminals = canManageTerminalsForRole(role)
    var showReassignDialog by rememberSaveable { mutableStateOf(false) }

    val badgeText: String
    val badgeBg: androidx.compose.ui.graphics.Color
    val badgeFg: androidx.compose.ui.graphics.Color
    when {
        uiState.requiresPostRestoreRecovery -> {
            badgeText = "Perlu Sinkronisasi"
            badgeBg = TbAmberLight
            badgeFg = TbAmber
        }
        !uiState.terminalCode.isNullOrBlank() -> {
            badgeText = "Aktif • Kode ${uiState.terminalCode}"
            badgeBg = TbGreenLight
            badgeFg = TbGreen
        }
        else -> {
            badgeText = "Belum Terdaftar"
            badgeBg = TbAmberLight
            badgeFg = TbAmber
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings-terminal-card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = TbSurface),
        border = BorderStroke(1.dp, OwnerBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(TbGreenLight),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Devices,
                            contentDescription = null,
                            tint = TbGreen,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "Terminal & Nomor Nota",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TbText,
                        )
                        Text(
                            text = "Kode terminal perangkat (01–99)",
                            fontSize = 11.sp,
                            color = TbTextMuted,
                        )
                    }
                }
                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.testTag("terminal-status-badge"),
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            HorizontalDivider(color = OwnerDivider)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(TbSurfaceMuted)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Device ID",
                        fontSize = 11.sp,
                        color = TbTextMuted,
                    )
                    Text(
                        text = uiState.deviceId.ifBlank { "-" },
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        color = TbText,
                    )
                }
                if (uiState.deviceId.isNotBlank()) {
                    IconButton(
                        onClick = { copyDeviceId(context, uiState.deviceId) },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Salin Device ID",
                            tint = TbTextMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            if (!uiState.terminalCode.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Kode Terminal", fontSize = 11.sp, color = TbTextMuted)
                        Text(
                            text = uiState.terminalCode,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = TbText,
                        )
                    }
                    Column(modifier = Modifier.weight(2f)) {
                        Text("Label Perangkat", fontSize = 11.sp, color = TbTextMuted)
                        Text(
                            text = uiState.terminalLabel?.takeIf(String::isNotBlank) ?: "Belum diberi label",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = TbText,
                        )
                    }
                }
            }

            uiState.terminalSyncedAtMillis?.let { syncedAt ->
                Text(
                    text = "Terakhir sinkron: ${formatTerminalSyncedAtWib(syncedAt)}",
                    fontSize = 11.sp,
                    color = TbTextMuted,
                )
            }

            if (uiState.requiresPostRestoreRecovery) {
                Surface(
                    color = TbAmberLight,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = TbAmber,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Database baru dipulihkan dari backup. Tekan Sinkron Status saat terhubung ke server sebelum transaksi pertama.",
                            fontSize = 12.sp,
                            color = TbAmber,
                        )
                    }
                }
            }

            uiState.reassignWarningMessage?.let { warning ->
                Surface(
                    color = TbAmberLight,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = warning,
                            fontSize = 12.sp,
                            color = TbAmber,
                        )
                        TextButton(
                            onClick = onDismissReassignWarning,
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Text("Mengerti", color = TbAmber, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onSyncTerminalStatus,
                enabled = !uiState.isTerminalSyncing && !uiState.isTerminalSubmitting,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, TbGreen),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TbGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("terminal-sync-button"),
            ) {
                if (uiState.isTerminalSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = TbGreen,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (uiState.isTerminalSyncing) "Menyinkronkan..." else "Sinkron Status",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            if (!canManageTerminals) {
                if (uiState.terminalCode.isNullOrBlank()) {
                    Text(
                        text = "HP ini belum didaftarkan ke kode terminal. Minta Owner untuk mendaftarkan perangkat ini di menu Pengaturan Perangkat.",
                        fontSize = 12.sp,
                        color = TbTextMuted,
                    )
                }
            } else if (uiState.terminalCode.isNullOrBlank()) {
                HorizontalDivider(color = OwnerDivider)

                Text(
                    text = "Daftarkan Perangkat Baru",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TbText,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = uiState.terminalCodeInput,
                        onValueChange = onTerminalCodeInputChanged,
                        label = { Text("Kode (01–99)", fontSize = 12.sp) },
                        placeholder = { Text("01") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("terminal-code-input"),
                    )
                    OutlinedTextField(
                        value = uiState.terminalLabelInput,
                        onValueChange = onTerminalLabelInputChanged,
                        label = { Text("Label (Opsional)", fontSize = 12.sp) },
                        placeholder = { Text("HP Kasir Depan") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(2f)
                            .testTag("terminal-label-input"),
                    )
                }

                if (uiState.registeredTerminals.isNotEmpty()) {
                    val usedList = uiState.registeredTerminals
                        .filter { it.isActive }
                        .joinToString(", ") { "${it.terminalCode}${it.label?.let { l -> " ($l)" }.orEmpty()}" }
                    if (usedList.isNotBlank()) {
                        Text(
                            text = "Kode terpakai: $usedList",
                            fontSize = 11.sp,
                            color = TbTextMuted,
                        )
                    }
                }

                Button(
                    onClick = onRegisterTerminal,
                    enabled = !uiState.isTerminalSubmitting && !uiState.isTerminalSyncing,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TbGreen, contentColor = OnBrand),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("terminal-register-button"),
                ) {
                    if (uiState.isTerminalSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = OnBrand,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = "Daftarkan Terminal",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                OutlinedButton(
                    onClick = { showReassignDialog = true },
                    enabled = !uiState.isTerminalSubmitting && !uiState.isTerminalSyncing,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, TbAmber),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TbAmber),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("terminal-reassign-open-button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SwapHoriz,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Pindah Kode (HP Rusak / Hilang)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }

    if (showReassignDialog) {
        ReassignTerminalDialog(
            registeredCodes = uiState.registeredTerminals.map { it.terminalCode }.distinct().sorted(),
            initialCode = uiState.registeredTerminals.firstOrNull()?.terminalCode.orEmpty(),
            initialLabel = uiState.terminalLabelInput,
            onDismiss = { showReassignDialog = false },
            onConfirm = { targetCode, label ->
                showReassignDialog = false
                onReassignTerminal(targetCode, label)
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReassignTerminalDialog(
    registeredCodes: List<String>,
    initialCode: String,
    initialLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (targetCode: String, label: String?) -> Unit,
) {
    var targetCode by remember { mutableStateOf(initialCode) }
    var labelInput by remember { mutableStateOf(initialLabel) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Pindah Kode Terminal",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = TbText,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = TbAmberLight,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "HANYA untuk HP lama yang rusak atau hilang. Setelah dipindahkan, semua transaksi offline di HP lama yang belum tersinkron akan ditolak server. Jika HP lama masih hidup, daftarkan HP ini dengan kode terminal BARU.",
                        fontSize = 12.sp,
                        color = TbAmber,
                        modifier = Modifier.padding(10.dp),
                    )
                }

                if (registeredCodes.isNotEmpty()) {
                    Text("Pilih kode terminal terdaftar:", fontSize = 12.sp, color = TbTextMuted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        registeredCodes.forEach { code ->
                            val selected = targetCode == code
                            Surface(
                                color = if (selected) TbGreenLight else TbSurfaceMuted,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (selected) TbGreen else TbOutline),
                                modifier = Modifier.clickable {
                                    targetCode = code
                                    validationError = null
                                },
                            ) {
                                Text(
                                    text = code,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (selected) TbGreen else TbText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = targetCode,
                    onValueChange = {
                        targetCode = it.filter(Char::isDigit).take(2)
                        validationError = null
                    },
                    label = { Text("Kode Terminal (01–99)", fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = labelInput,
                    onValueChange = { labelInput = it.take(60) },
                    label = { Text("Label HP Pengganti (Opsional)", fontSize = 12.sp) },
                    placeholder = { Text("HP Kasir Depan (Pengganti)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                validationError?.let { err ->
                    Text(text = err, fontSize = 12.sp, color = TbError)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = targetCode.trim()
                    val padded = if (trimmed.length == 1 && trimmed[0].isDigit()) "0$trimmed" else trimmed
                    if (!ReceiptNumberFormatter.isValidTerminalCode(padded)) {
                        validationError = "Kode terminal harus 2 digit angka antara 01 dan 99."
                    } else {
                        onConfirm(padded, labelInput.trim().takeIf(String::isNotBlank))
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = TbAmber, contentColor = OnBrand),
            ) {
                Text("Pindahkan Kode")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = TbTextMuted)
            }
        },
    )
}

internal fun canManageTerminalsForRole(role: String?): Boolean =
    role?.trim()?.equals("owner", ignoreCase = true) == true

private fun copyDeviceId(context: Context, deviceId: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("Device ID", deviceId))
    Toast.makeText(context, "Device ID disalin", Toast.LENGTH_SHORT).show()
}

private fun formatTerminalSyncedAtWib(epochMillis: Long): String {
    val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm 'WIB'", Locale.forLanguageTag("id-ID"))
    return Instant.ofEpochMilli(epochMillis)
        .atZone(ReceiptNumberFormatter.WIB_ZONE)
        .format(formatter)
}

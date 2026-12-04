package com.tbterminal.app.ui.managerapproval

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tbterminal.app.data.model.ManagerApprovalContext
import com.tbterminal.app.data.model.ManagerApprovalGrant
import com.tbterminal.app.data.repository.ManagerApprovalRepository
import com.tbterminal.app.data.repository.RepositoryResult
import com.tbterminal.app.data.validation.CredentialValidator
import kotlinx.coroutines.launch

data class OwnerPinSetupBridge(
    val isActiveSessionOwner: Boolean,
    val isCurrentUserPinConfirmed: suspend () -> Boolean,
    val createOwnerPin: suspend (currentPassword: String, newPin: String) -> RepositoryResult<Unit>,
)

internal val LocalOwnerPinSetupBridge = staticCompositionLocalOf<OwnerPinSetupBridge?> { null }

@Composable
fun ManagerApprovalDialog(
    context: ManagerApprovalContext,
    repository: ManagerApprovalRepository,
    onDismiss: () -> Unit,
    onApproved: (ManagerApprovalGrant) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ManagerApprovalViewModel = viewModel(
        key = "manager-approval-${context.action}-${context.resourceId}",
        factory = ManagerApprovalViewModel.factory(context, repository),
    ),
    canCreateOwnerPinOnDemand: Boolean? = null,
    onCreateOwnerPin: (suspend (currentPassword: String, newPin: String) -> RepositoryResult<Unit>)? = null,
) {
    ManagerApprovalDialogContent(
        context = context,
        repository = repository,
        onDismiss = onDismiss,
        onApproved = onApproved,
        modifier = modifier,
        viewModel = viewModel,
        canCreateOwnerPinOnDemand = canCreateOwnerPinOnDemand,
        onCreateOwnerPin = onCreateOwnerPin,
        wrapInAlertDialog = true,
        autoFocusUsername = true,
    )
}

@Composable
internal fun ManagerApprovalDialogContent(
    context: ManagerApprovalContext,
    repository: ManagerApprovalRepository,
    onDismiss: () -> Unit,
    onApproved: (ManagerApprovalGrant) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ManagerApprovalViewModel = viewModel(
        key = "manager-approval-${context.action}-${context.resourceId}",
        factory = ManagerApprovalViewModel.factory(context, repository),
    ),
    canCreateOwnerPinOnDemand: Boolean? = null,
    onCreateOwnerPin: (suspend (currentPassword: String, newPin: String) -> RepositoryResult<Unit>)? = null,
    wrapInAlertDialog: Boolean = true,
    autoFocusUsername: Boolean = true,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val bridge = LocalOwnerPinSetupBridge.current
    val createPinAction = onCreateOwnerPin ?: bridge?.createOwnerPin
    var canOfferPinSetup by remember(canCreateOwnerPinOnDemand, bridge) {
        mutableStateOf(canCreateOwnerPinOnDemand == true)
    }
    var showCreatePinDialog by remember { mutableStateOf(false) }
    var pinCreatedMessage by remember { mutableStateOf<String?>(null) }
    val usernameFocus = androidx.compose.runtime.remember { FocusRequester() }
    val pinFocus = androidx.compose.runtime.remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val submitting = state.phase == ManagerApprovalUiPhase.SUBMITTING

    LaunchedEffect(canCreateOwnerPinOnDemand, bridge) {
        if (canCreateOwnerPinOnDemand == null && bridge != null && bridge.isActiveSessionOwner) {
            canOfferPinSetup = !runCatching { bridge.isCurrentUserPinConfirmed() }.getOrDefault(true)
        }
    }

    LaunchedEffect(state.errorMessage, canCreateOwnerPinOnDemand, bridge) {
        val error = state.errorMessage ?: return@LaunchedEffect
        val allowSetup = canCreateOwnerPinOnDemand ?: (bridge?.isActiveSessionOwner == true)
        if (allowSetup && isPinNotSetApprovalError("", error)) {
            canOfferPinSetup = true
        }
    }

    LaunchedEffect(state.grant?.approvalId) {
        val grant = state.grant ?: return@LaunchedEffect
        viewModel.acknowledgeSuccess()
        onApproved(grant)
        onDismiss()
    }

    fun dismissSafely() {
        if (submitting) return
        focusManager.clearFocus(force = true)
        viewModel.clearSensitiveData()
        onDismiss()
    }

    val dialogTitle: @Composable () -> Unit = {
        Text(
            text = "Persetujuan Owner Diperlukan",
            fontWeight = FontWeight.Bold,
        )
    }
    val dialogBody: @Composable () -> Unit = {
        if (autoFocusUsername) {
            LaunchedEffect(Unit) {
                runCatching { usernameFocus.requestFocus() }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Tindakan", style = MaterialTheme.typography.labelMedium)
                Text(
                    text = context.action.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            val currentError = state.errorMessage
            val isUsernameError = currentError != null && (
                currentError.contains("akun", ignoreCase = true) ||
                    currentError.contains("username", ignoreCase = true) ||
                    ((currentError.contains("owner", ignoreCase = true) || currentError.contains("manager", ignoreCase = true)) &&
                        !currentError.contains("PIN", ignoreCase = true))
                )
            val isPinError = currentError != null && !isUsernameError

            OutlinedTextField(
                value = state.approverUsername,
                onValueChange = viewModel::onUsernameChanged,
                enabled = !submitting,
                label = { Text("Akun owner") },
                leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                singleLine = true,
                isError = isUsernameError,
                supportingText = if (isUsernameError) {
                    { Text(currentError.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                } else null,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { pinFocus.requestFocus() }),
                modifier = Modifier.fillMaxWidth().focusRequester(usernameFocus).testTag("approval-username-input"),
                shape = RoundedCornerShape(14.dp),
            )
            OutlinedTextField(
                value = state.approverPin,
                onValueChange = viewModel::onPinChanged,
                enabled = !submitting,
                label = { Text("PIN owner") },
                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                isError = isPinError,
                supportingText = if (isPinError) {
                    { Text(currentError.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                } else null,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = {
                    focusManager.clearFocus()
                    viewModel.submit()
                }),
                modifier = Modifier.fillMaxWidth().focusRequester(pinFocus).testTag("approval-pin-input"),
                shape = RoundedCornerShape(14.dp),
            )
            Text(
                text = "PIN hanya digunakan untuk verifikasi dan tidak disimpan pada perangkat.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
            if (pinCreatedMessage != null) {
                Text(
                    text = pinCreatedMessage.orEmpty(),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                )
            }
            if (canOfferPinSetup && createPinAction != null) {
                TextButton(
                    onClick = { showCreatePinDialog = true },
                    enabled = !submitting,
                    modifier = Modifier.testTag("approval-create-pin-button"),
                ) {
                    Text("Belum punya PIN? Buat PIN")
                }
            }
        }
    }
    val confirmBtn: @Composable () -> Unit = {
        Button(
            onClick = {
                focusManager.clearFocus()
                viewModel.submit()
            },
            enabled = !submitting,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("approval-submit-button"),
        ) {
            if (submitting) {
                Row(horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Memverifikasi")
                }
            } else {
                Text("Setujui")
            }
        }
    }
    val dismissBtn: @Composable () -> Unit = {
        TextButton(onClick = ::dismissSafely, enabled = !submitting) {
            Text("Batal")
        }
    }

    if (wrapInAlertDialog) {
        AlertDialog(
            modifier = modifier,
            onDismissRequest = ::dismissSafely,
            shape = RoundedCornerShape(24.dp),
            icon = {
                Icon(
                    imageVector = Icons.Outlined.AdminPanelSettings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            title = dialogTitle,
            text = dialogBody,
            confirmButton = confirmBtn,
            dismissButton = dismissBtn,
        )
    } else {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                dialogTitle()
                dialogBody()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    dismissBtn()
                    Spacer(Modifier.width(8.dp))
                    confirmBtn()
                }
            }
        }
    }

    if (showCreatePinDialog && createPinAction != null) {
        OnDemandOwnerPinCreateDialog(
            onDismiss = { showCreatePinDialog = false },
            onPinCreated = {
                showCreatePinDialog = false
                canOfferPinSetup = false
                pinCreatedMessage = "PIN berhasil dibuat. Masukkan PIN baru untuk menyetujui."
            },
            onSubmit = createPinAction,
            wrapInAlertDialog = wrapInAlertDialog,
        )
    }
}

@Composable
private fun OnDemandOwnerPinCreateDialog(
    onDismiss: () -> Unit,
    onPinCreated: () -> Unit,
    onSubmit: suspend (currentPassword: String, newPin: String) -> RepositoryResult<Unit>,
    wrapInAlertDialog: Boolean = true,
) {
    val scope = rememberCoroutineScope()
    var currentPassword by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun clearSensitive() {
        currentPassword = ""
        newPin = ""
        confirmPin = ""
    }

    DisposableEffect(Unit) {
        onDispose { clearSensitive() }
    }

    val createTitle: @Composable () -> Unit = {
        Text("Buat PIN Owner", fontWeight = FontWeight.Bold)
    }
    val createBody: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Buat 4–6 digit PIN owner untuk persetujuan dan kunci layar.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = currentPassword,
                onValueChange = {
                    currentPassword = it
                    errorMessage = null
                },
                enabled = !isSaving,
                label = { Text("Kata sandi saat ini") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth().testTag("approval-create-pin-password"),
            )
            OutlinedTextField(
                value = newPin,
                onValueChange = {
                    newPin = it.filter(Char::isDigit).take(CredentialValidator.PIN_MAX_LENGTH)
                    errorMessage = null
                },
                enabled = !isSaving,
                label = { Text("PIN baru (4–6 digit)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth().testTag("approval-create-pin-new"),
            )
            OutlinedTextField(
                value = confirmPin,
                onValueChange = {
                    confirmPin = it.filter(Char::isDigit).take(CredentialValidator.PIN_MAX_LENGTH)
                    errorMessage = null
                },
                enabled = !isSaving,
                label = { Text("Konfirmasi PIN baru") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done,
                ),
                modifier = Modifier.fillMaxWidth().testTag("approval-create-pin-confirm"),
            )
            if (errorMessage != null) {
                Text(
                    text = errorMessage.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
    val createConfirmBtn: @Composable () -> Unit = {
        Button(
            enabled = !isSaving,
            onClick = {
                if (currentPassword.isBlank()) {
                    errorMessage = "Kata sandi saat ini wajib diisi."
                    return@Button
                }
                if (!CredentialValidator.isValidPin(newPin)) {
                    errorMessage = "PIN baru harus terdiri dari ${CredentialValidator.PIN_MIN_LENGTH} sampai ${CredentialValidator.PIN_MAX_LENGTH} digit angka."
                    return@Button
                }
                if (newPin != confirmPin) {
                    errorMessage = "Konfirmasi PIN tidak cocok."
                    return@Button
                }
                val passwordSnap = currentPassword
                val pinSnap = newPin
                clearSensitive()
                isSaving = true
                errorMessage = null
                scope.launch {
                    when (val res = onSubmit(passwordSnap, pinSnap)) {
                        is RepositoryResult.Success -> {
                            isSaving = false
                            onPinCreated()
                        }
                        is RepositoryResult.Error -> {
                            isSaving = false
                            errorMessage = res.message
                        }
                        is RepositoryResult.Exception -> {
                            isSaving = false
                            errorMessage = "Gagal menyimpan PIN. Periksa koneksi."
                        }
                    }
                }
            },
            modifier = Modifier.testTag("approval-create-pin-submit"),
        ) {
            Text(if (isSaving) "Menyimpan..." else "Simpan PIN")
        }
    }
    val createDismissBtn: @Composable () -> Unit = {
        TextButton(
            enabled = !isSaving,
            onClick = {
                clearSensitive()
                onDismiss()
            },
        ) {
            Text("Batal")
        }
    }

    if (wrapInAlertDialog) {
        AlertDialog(
            modifier = Modifier.testTag("approval-create-pin-dialog"),
            onDismissRequest = {
                if (!isSaving) {
                    clearSensitive()
                    onDismiss()
                }
            },
            shape = RoundedCornerShape(24.dp),
            title = createTitle,
            text = createBody,
            confirmButton = createConfirmBtn,
            dismissButton = createDismissBtn,
        )
    } else {
        Surface(
            modifier = Modifier.testTag("approval-create-pin-dialog"),
            shape = RoundedCornerShape(24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                createTitle()
                createBody()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    createDismissBtn()
                    Spacer(Modifier.width(8.dp))
                    createConfirmBtn()
                }
            }
        }
    }
}

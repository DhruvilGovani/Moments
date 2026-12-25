package com.moments.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.moments.app.ui.theme.MomentsPalette

enum class PinDialogMode {
    UNLOCK,
    SETUP,
    CHANGE
}

private enum class PinStage {
    ENTER_CURRENT,
    ENTER_NEW,
    CONFIRM_NEW
}

@Composable
fun PinPadDialog(
    mode: PinDialogMode,
    isNightGarden: Boolean,
    isBusy: Boolean,
    onUnlock: (String, (Boolean) -> Unit) -> Unit,
    onSetup: (String, (Boolean) -> Unit) -> Unit,
    onChange: (String, String, (Boolean) -> Unit) -> Unit,
    onForgotPin: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val accent = if (isNightGarden) MomentsPalette.GoldLeaf else MomentsPalette.Terracotta

    var stage by remember(mode) {
        mutableStateOf(
            when (mode) {
                PinDialogMode.UNLOCK -> PinStage.ENTER_CURRENT
                PinDialogMode.SETUP -> PinStage.ENTER_NEW
                PinDialogMode.CHANGE -> PinStage.ENTER_CURRENT
            }
        )
    }
    var entered by remember { mutableStateOf("") }
    var currentPinBuffer by remember { mutableStateOf("") }
    var newPinBuffer by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val title = when {
        mode == PinDialogMode.UNLOCK -> "Private Herbarium"
        mode == PinDialogMode.SETUP && stage == PinStage.ENTER_NEW -> "Set Private PIN"
        mode == PinDialogMode.SETUP && stage == PinStage.CONFIRM_NEW -> "Confirm PIN"
        mode == PinDialogMode.CHANGE && stage == PinStage.ENTER_CURRENT -> "Current PIN"
        mode == PinDialogMode.CHANGE && stage == PinStage.ENTER_NEW -> "New PIN"
        else -> "Confirm New PIN"
    }

    val subtitle = when {
        errorText != null -> errorText!!
        mode == PinDialogMode.UNLOCK -> "Enter your 4–6 digit PIN"
        stage == PinStage.ENTER_CURRENT -> "Verify your current 4–6 digit PIN"
        stage == PinStage.ENTER_NEW -> "Choose a 4–6 digit numeric PIN"
        else -> "Re-enter the same PIN to confirm"
    }

    fun submit() {
        if (isBusy || entered.length !in 4..6) return
        errorText = null
        when (mode) {
            PinDialogMode.UNLOCK -> {
                onUnlock(entered) { ok ->
                    if (!ok) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        errorText = "Wrong PIN • Try again"
                        entered = ""
                    } else {
                        onDismiss()
                    }
                }
            }
            PinDialogMode.SETUP -> {
                if (stage == PinStage.ENTER_NEW) {
                    newPinBuffer = entered
                    entered = ""
                    stage = PinStage.CONFIRM_NEW
                } else {
                    if (entered == newPinBuffer) {
                        onSetup(entered) { ok ->
                            if (ok) {
                                onDismiss()
                            } else {
                                errorText = "Could not save PIN"
                                entered = ""
                            }
                        }
                    } else {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        errorText = "PINs didn't match • Start again"
                        entered = ""
                        newPinBuffer = ""
                        stage = PinStage.ENTER_NEW
                    }
                }
            }
            PinDialogMode.CHANGE -> {
                when (stage) {
                    PinStage.ENTER_CURRENT -> {
                        currentPinBuffer = entered
                        entered = ""
                        stage = PinStage.ENTER_NEW
                    }
                    PinStage.ENTER_NEW -> {
                        newPinBuffer = entered
                        entered = ""
                        stage = PinStage.CONFIRM_NEW
                    }
                    PinStage.CONFIRM_NEW -> {
                        if (entered == newPinBuffer) {
                            onChange(currentPinBuffer, entered) { ok ->
                                if (ok) {
                                    onDismiss()
                                } else {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    errorText = "Current PIN was wrong"
                                    currentPinBuffer = ""
                                    newPinBuffer = ""
                                    entered = ""
                                    stage = PinStage.ENTER_CURRENT
                                }
                            }
                        } else {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            errorText = "New PINs didn't match"
                            entered = ""
                            newPinBuffer = ""
                            stage = PinStage.ENTER_NEW
                        }
                    }
                }
            }
        }
    }

    Dialog(onDismissRequest = { if (!isBusy) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (errorText != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 6-slot PIN indicator dots (minimum 4 required)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.height(22.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = accent
                        )
                    } else {
                        for (i in 0 until 6) {
                            val filled = i < entered.length
                            val required = i < 4
                            Box(
                                modifier = Modifier
                                    .size(if (filled) 12.dp else 10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            filled -> accent
                                            required -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
                                            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                        }
                                    )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // 3×4 Numeric Keypad
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowDigits ->
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            rowDigits.forEach { digit ->
                                PinDigitKey(
                                    label = digit,
                                    enabled = !isBusy && entered.length < 6,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        errorText = null
                                        if (entered.length < 6) entered += digit
                                    }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Backspace key
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .clickable(enabled = !isBusy && entered.isNotEmpty()) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    errorText = null
                                    entered = entered.dropLast(1)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Backspace,
                                contentDescription = "Backspace",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Zero key
                        PinDigitKey(
                            label = "0",
                            enabled = !isBusy && entered.length < 6,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                errorText = null
                                if (entered.length < 6) entered += "0"
                            }
                        )

                        // Confirm / Unlock key (enabled at 4..6 digits)
                        val canSubmit = !isBusy && entered.length in 4..6
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(
                                    if (canSubmit) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                )
                                .clickable(enabled = canSubmit) { submit() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Submit PIN",
                                tint = if (canSubmit) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (mode == PinDialogMode.UNLOCK) Arrangement.SpaceBetween else Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (mode == PinDialogMode.UNLOCK) {
                        TextButton(
                            onClick = onForgotPin,
                            enabled = !isBusy
                        ) {
                            Text(
                                text = "Forgot PIN?",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isBusy
                    ) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}

@Composable
private fun PinDigitKey(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(62.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                shape = CircleShape
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun ForgotPinDialog(
    isBusy: Boolean,
    onConfirmReset: () -> Unit,
    onDismiss: () -> Unit
) {
    var stepTwo by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = { if (!isBusy) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockReset,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = if (stepTwo) "Final Confirmation" else "Reset Private Vault?",
                        style = MaterialTheme.typography.headlineSmall
                    )
                }

                Text(
                    text = if (stepTwo) {
                        "Are you absolutely sure? All private albums and their encrypted photos & videos inside Moments will be permanently erased. Your regular albums will NOT be affected."
                    } else {
                        "Because your vault is encrypted with your PIN, there is no recovery key. Resetting clears your PIN and deletes all private albums inside Moments."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, enabled = !isBusy) {
                        Text("Cancel")
                    }
                    Button(
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        shape = CircleShape,
                        onClick = {
                            if (!stepTwo) {
                                stepTwo = true
                            } else {
                                onConfirmReset()
                            }
                        }
                    ) {
                        Text(if (stepTwo) "Erase Vault" else "Continue")
                    }
                }
            }
        }
    }
}

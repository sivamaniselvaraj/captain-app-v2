package com.octanovus.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas as DrawCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.octanovus.data.NotificationHub
import com.octanovus.viewmodel.ProfileViewModel


/**
 * Profile: the waiter, the restaurant, this phone and the desktop it is paired with, the app version,
 * and Sign out. Sign out asks first, removes the phone on the desktop (POST /api/signout), forgets the
 * token and PIN on the phone, and returns to pairing.
 */
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    onSignedOut: () -> Unit,
    vm: ProfileViewModel = viewModel(),
) {
    val state by vm.state.collectAsState()
    val connection by NotificationHub.connection.collectAsState()
    var confirming by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.load() }
    LaunchedEffect(state.signedOut) {
        if (state.signedOut) {
            vm.consumeSignedOut()
            onSignedOut()
        }
    }
    BackHandler(enabled = !state.busy, onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Canvas),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RoundIconButton("Back", { if (!state.busy) onBack() }) { BackIcon() }
            Text("Profile", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Who is signed in.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(OkGreen),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(initials(state.waiterName), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        state.waiterName,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        state.restaurantName ?: "Signed in on this phone",
                        fontSize = 13.sp,
                        color = Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // This phone and the desktop.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                InfoRow("Desktop", state.serverUrl.ifBlank { "Not set" })
                InfoRow(
                    "Connection",
                    when (connection) {
                        NotificationHub.Connection.CONNECTED -> "Live updates on"
                        NotificationHub.Connection.CONNECTING -> "Connecting..."
                        NotificationHub.Connection.OFFLINE -> "Desktop not reachable"
                    },
                    valueColor = when (connection) {
                        NotificationHub.Connection.CONNECTED -> OkGreen
                        NotificationHub.Connection.CONNECTING -> Muted
                        NotificationHub.Connection.OFFLINE -> BadRed
                    },
                )
                InfoRow("This phone", state.deviceName)
                InfoRow("App version", state.appVersion.ifBlank { "-" }, last = true)
            }

            // PIN lock on or off. On by default.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Ask for PIN when the app opens", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text(
                        if (state.pinLock) "On. You enter your PIN each time."
                        else "Off. The app opens straight to Tables. Anyone holding this phone can take orders as you.",
                        fontSize = 12.sp,
                        color = if (state.pinLock) Muted else BadRed,
                    )
                }
                Switch(
                    checked = state.pinLock,
                    onCheckedChange = vm::setPinLock,
                    enabled = !state.busy,
                    colors = SwitchDefaults.colors(checkedTrackColor = OkGreen, checkedThumbColor = Color.White),
                )
            }

            Text(
                "To change your PIN or remove this phone, ask your manager to open Settings, Mobile devices on the desktop.",
                fontSize = 12.sp,
                color = Muted,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }

        // Sign out, pinned at the bottom.
        SignOutButton(
            busy = state.busy,
            onClick = { confirming = true },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        )
    }

    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text("Sign out of this phone?") },
            text = {
                Text(
                    "This phone will be removed from the desktop. To use it again, a manager shows a new " +
                        "pairing code and you sign in with your email and password, then create a new PIN.",
                )
            },
            confirmButton = {
                TextButton(onClick = { confirming = false; vm.signOut() }) {
                    Text("Sign out", color = BadRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) { Text("Cancel", color = Ink) }
            },
            containerColor = Color.White,
        )
    }

    if (state.pinPrompt) {
        AlertDialog(
            onDismissRequest = vm::cancelPinPrompt,
            title = { Text("Turn off the PIN screen?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Enter your PIN once. The phone keeps it encrypted and uses it for you, so the app " +
                            "opens straight to Tables. Anyone holding this phone can then take orders as you.",
                    )
                    OutlinedTextField(
                        value = state.pinDraft,
                        onValueChange = vm::onPinDraftChange,
                        label = { Text("Your PIN") },
                        singleLine = true,
                        enabled = !state.pinBusy,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        isError = state.pinError != null,
                        supportingText = state.pinError?.let { e -> { Text(e, color = BadRed) } },
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = vm::confirmPinForQuickOpen,
                    enabled = state.pinDraft.length == 4 && !state.pinBusy,
                ) {
                    Text(if (state.pinBusy) "Checking..." else "Turn off", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = vm::cancelPinPrompt) { Text("Cancel", color = Ink) }
            },
            containerColor = Color.White,
        )
    }

    state.unreachable?.let { message ->
        AlertDialog(
            onDismissRequest = vm::dismissUnreachable,
            title = { Text("Couldn't reach the desktop") },
            text = {
                Text(
                    "$message\n\nYou can sign out on this phone only. The phone then stays on the desktop's " +
                        "list until a manager removes it in Settings, Mobile devices.",
                )
            },
            confirmButton = {
                TextButton(onClick = vm::signOutLocally) {
                    Text("Sign out anyway", color = BadRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = vm::dismissUnreachable) { Text("Cancel", color = Ink) }
            },
            containerColor = Color.White,
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String, valueColor: Color = Ink, last: Boolean = false) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(label, fontSize = 14.sp, color = Muted)
            Text(
                value,
                fontSize = 14.sp,
                color = valueColor,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        if (!last) Spacer(Modifier.fillMaxWidth().height(1.dp).background(Pale))
    }
}

/** Red outlined button with a door-and-arrow symbol. */
@Composable
private fun SignOutButton(busy: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val color = if (busy) Dot else BadRed
    Row(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Color.White)
            .border(1.dp, color, RoundedCornerShape(28.dp))
            .clickable(enabled = !busy, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        SignOutIcon(color = color)
        Text(
            if (busy) "Signing out..." else "Sign out",
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
        )
    }
}

/** An open door frame with an arrow pointing out to the right. */
@Composable
private fun SignOutIcon(modifier: Modifier = Modifier, color: Color) {
    DrawCanvas(modifier.size(20.dp)) {
        val s = size.width / 24f
        val stroke = Stroke(width = 2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val frame = Path().apply {
            moveTo(10f * s, 4f * s)
            lineTo(5f * s, 4f * s)
            lineTo(5f * s, 20f * s)
            lineTo(10f * s, 20f * s)
        }
        drawPath(frame, color, style = stroke)
        drawLine(color, Offset(10f * s, 12f * s), Offset(20f * s, 12f * s), strokeWidth = 2f * s, cap = StrokeCap.Round)
        val head = Path().apply {
            moveTo(16f * s, 8f * s)
            lineTo(20f * s, 12f * s)
            lineTo(16f * s, 16f * s)
        }
        drawPath(head, color, style = stroke)
    }
}

/** "Ravi Kumar" -> "RK", "Ravi" -> "R". */
private fun initials(name: String): String =
    name.trim().split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "?" }

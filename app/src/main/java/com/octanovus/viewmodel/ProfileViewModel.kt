package com.octanovus.viewmodel

import android.app.Application
import android.os.Build
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.octanovus.data.ApiClient
import com.octanovus.data.ApiResult
import com.octanovus.data.AppPrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The profile screen: who is signed in on this phone, and sign out.
 *
 * [unreachable] is set when the desktop could not be reached, so the phone could not be removed
 * there. The waiter can then sign out on this phone only; a manager removes the phone on the desktop.
 */
data class ProfileState(
    val waiterName: String = "",
    val restaurantName: String? = null,
    val serverUrl: String = "",
    val deviceName: String = "",
    val appVersion: String = "",
    val busy: Boolean = false,
    val unreachable: String? = null,
    val signedOut: Boolean = false,
    /** True (the default) when the app asks for the PIN each time it opens. */
    val pinLock: Boolean = true,
    /** The waiter is turning the PIN screen off: ask for the PIN once to check and keep it. */
    val pinPrompt: Boolean = false,
    val pinDraft: String = "",
    val pinBusy: Boolean = false,
    val pinError: String? = null,
)

class ProfileViewModel(private val app: Application) : AndroidViewModel(app) {

    private val prefs = AppPrefs(app)
    private val api = ApiClient(prefs)

    private val _state = MutableStateFlow(ProfileState())
    val state: StateFlow<ProfileState> = _state.asStateFlow()

    /** Reads the stored details again. Called each time the screen opens. */
    fun load() {
        _state.value = ProfileState(
            waiterName = prefs.pairedUserName?.takeIf { it.isNotBlank() } ?: "Waiter",
            restaurantName = prefs.restaurantName?.takeIf { it.isNotBlank() },
            serverUrl = prefs.serverUrl.removePrefix("http://").removePrefix("https://"),
            deviceName = deviceName(),
            appVersion = appVersion(),
            pinLock = !prefs.quickOpen,
        )
    }

    /** The "Ask for PIN when the app opens" switch. Turning it off asks for the PIN first. */
    fun setPinLock(on: Boolean) {
        if (on) {
            prefs.disableQuickOpen()
            _state.update { it.copy(pinLock = true) }
        } else {
            _state.update { it.copy(pinPrompt = true, pinDraft = "", pinError = null) }
        }
    }

    fun onPinDraftChange(value: String) =
        _state.update { it.copy(pinDraft = value.filter(Char::isDigit).take(4), pinError = null) }

    fun cancelPinPrompt() = _state.update { it.copy(pinPrompt = false, pinDraft = "", pinError = null) }

    /** Checks the PIN with the desktop (POST /api/pin/verify) and keeps it only if it is right. */
    fun confirmPinForQuickOpen() {
        val pin = _state.value.pinDraft
        if (pin.length != 4 || _state.value.pinBusy) return
        _state.update { it.copy(pinBusy = true, pinError = null) }
        viewModelScope.launch {
            when (val result = api.loginWithPin(pin)) {
                is ApiResult.Ok -> {
                    prefs.enableQuickOpen(pin)
                    _state.update { it.copy(pinBusy = false, pinPrompt = false, pinDraft = "", pinLock = false) }
                }
                is ApiResult.Err -> when {
                    // Too many wrong PINs revoked the phone, or it was removed on the desktop.
                    result.code == 401 -> {
                        _state.update { it.copy(pinBusy = false, pinPrompt = false) }
                        finish()
                    }
                    result.apiCode == "WRONG_PIN" -> _state.update {
                        it.copy(
                            pinBusy = false,
                            pinDraft = "",
                            pinError = result.attemptsLeft?.let { n -> "Wrong PIN. $n ${if (n == 1) "try" else "tries"} left." }
                                ?: "Wrong PIN.",
                        )
                    }
                    else -> _state.update { it.copy(pinBusy = false, pinDraft = "", pinError = result.message) }
                }
            }
        }
    }

    /**
     * POST /api/signout, then forget the pairing on this phone. 200, 404 (device already gone) and
     * 401 (token already revoked) all end with the phone signed out. A network error keeps the waiter
     * here and asks whether to sign out on this phone only.
     */
    fun signOut() {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, unreachable = null) }
        viewModelScope.launch {
            when (val result = api.signOut()) {
                is ApiResult.Ok -> finish()
                is ApiResult.Err ->
                    if (result.code == 401 || result.code == 404) finish()
                    else _state.update { it.copy(busy = false, unreachable = result.message) }
            }
        }
    }

    /** The desktop could not be reached and the waiter chose to sign out on this phone anyway. */
    fun signOutLocally() = finish()

    fun dismissUnreachable() = _state.update { it.copy(unreachable = null) }

    /** The app has gone to the pairing screen. */
    fun consumeSignedOut() = _state.update { it.copy(signedOut = false) }

    /** Deletes the device token, the PIN flag, the unlock token and the notifications. The address stays. */
    private fun finish() {
        prefs.clearPairing()
        _state.update { it.copy(busy = false, unreachable = null, signedOut = true) }
    }

    /** The same name the phone was paired with: phone model plus the last 4 characters of the phone ID. */
    private fun deviceName(): String {
        val androidId = Settings.Secure.getString(app.contentResolver, Settings.Secure.ANDROID_ID).orEmpty()
        val suffix = androidId.takeLast(4)
        val model = Build.MODEL.ifBlank { "Android phone" }
        return (if (suffix.isBlank()) model else "$model · $suffix").take(60)
    }

    private fun appVersion(): String =
        try {
            @Suppress("DEPRECATION")
            app.packageManager.getPackageInfo(app.packageName, 0).versionName ?: ""
        } catch (e: Exception) {
            ""
        }
}

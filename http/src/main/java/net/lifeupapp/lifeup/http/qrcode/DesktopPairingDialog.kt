package net.lifeupapp.lifeup.http.qrcode

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.lifeupapp.lifeup.http.R
import net.lifeupapp.lifeup.http.service.KtorService
import net.lifeupapp.lifeup.http.service.LifeUpService
import java.io.IOException

internal fun handleDesktopPairing(activity: AppCompatActivity, text: String): Boolean {
    if (!text.startsWith("lifeupcloud://pair", ignoreCase = true)) return false
    val invitation = DesktopInvitation.parse(text)
    fun message(@StringRes res: Int) = Toast.makeText(activity, res, Toast.LENGTH_LONG).show()
    fun running() = KtorService.isRunning.value == LifeUpService.RunningState.RUNNING
    when {
        invitation == null -> message(R.string.pair_invalid)
        !running() -> message(R.string.pair_start_service)
        else -> {
            MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.pair_title)
                .setMessage(activity.getString(R.string.pair_question, invitation.address.hostAddress))
                .setNegativeButton(R.string.pair_deny, null)
                .setPositiveButton(R.string.pair_allow) { _, _ ->
                    if (!running()) {
                        message(R.string.pair_start_service)
                    } else {
                        activity.lifecycleScope.launch {
                            val sent = invitation.sendToDesktop(KtorService.port.value)
                            message(if (sent) R.string.pair_sent else R.string.pair_failed)
                        }
                    }
                }.show()
        }
    }
    return true
}

private suspend fun DesktopInvitation.sendToDesktop(port: Int): Boolean = withContext(Dispatchers.IO) {
    try {
        send(port)
    } catch (_: IOException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

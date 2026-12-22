package com.xperiencemusic.app

import android.app.AlertDialog
import androidx.activity.ComponentActivity
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability

/**
 * Each time the app comes to the front, asks Google Play whether a newer version is out. If so, Play
 * offers to download it (the app stays usable meanwhile); once downloaded, a dialog offers to restart
 * on the new version. Outside a Play install (debug build, APK sent by hand) the question fails and
 * nothing happens.
 */
class AppUpdater(private val activity: ComponentActivity) : DefaultLifecycleObserver {
    private val manager = AppUpdateManagerFactory.create(activity)

    // Accepting or refusing Play's offer needs no follow-up: a refusal is simply asked again at the next launch.
    private val offer = activity.registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {}
    private val installListener = InstallStateUpdatedListener { state ->
        if (state.installStatus() == InstallStatus.DOWNLOADED) offerRestart()
    }
    private var isAskingRestart = false

    override fun onStart(owner: LifecycleOwner) {
        manager.registerListener(installListener)
        manager.appUpdateInfo.addOnSuccessListener { info ->
            when {
                // Downloaded earlier but never installed.
                info.installStatus() == InstallStatus.DOWNLOADED -> offerRestart()
                info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                    info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) ->
                    manager.startUpdateFlowForResult(info, offer, AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build())
            }
        }
    }

    override fun onStop(owner: LifecycleOwner) {
        manager.unregisterListener(installListener)
    }

    private fun offerRestart() {
        if (isAskingRestart || activity.isFinishing || activity.isDestroyed) return
        isAskingRestart = true
        AlertDialog.Builder(activity)
            .setTitle(R.string.update_ready_title)
            .setMessage(R.string.update_ready_message)
            .setPositiveButton(R.string.update_ready_restart) { _, _ -> manager.completeUpdate() }
            .setNegativeButton(R.string.update_ready_later, null)
            .setOnDismissListener { isAskingRestart = false }
            .show()
    }
}

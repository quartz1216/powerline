package dev.quxomiya.powerline.utils

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper

// The flashlight (System: "toggle light"). Needs no permission. Android only tells the torch
// state through a callback, so one is registered when the flash is first looked up, well before
// the first toggle.
object Torch {

    @Volatile
    private var cameraId: String? = null
    @Volatile
    private var isOn = false
    private var watching = false

    private fun cameraManager(context: Context) = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    @Synchronized
    fun isAvailable(context: Context): Boolean {
        if (watching) return cameraId != null
        val manager = cameraManager(context) ?: return false
        val id = try {
            manager.cameraIdList.firstOrNull {
                manager.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (e: Exception) {
            null
        } ?: return false
        cameraId = id
        watching = true
        manager.registerTorchCallback(object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(changedId: String, enabled: Boolean) {
                if (changedId == id) isOn = enabled
            }
        }, Handler(Looper.getMainLooper()))
        return true
    }

    // False when the flash is gone or in use (the camera app holds it)
    fun toggle(context: Context): Boolean {
        val id = cameraId ?: return false
        return try {
            cameraManager(context)?.setTorchMode(id, !isOn) != null
        } catch (e: Exception) {
            false
        }
    }
}

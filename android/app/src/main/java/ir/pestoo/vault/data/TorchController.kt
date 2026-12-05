package ir.pestoo.vault.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager

/**
 * Hardware torch control.
 *
 * `CameraManager.setTorchMode` throws SecurityException on many devices when
 * the app has no CAMERA permission. The old code swallowed every exception and
 * showed "no flashlight", so the LED simply never came on. Here the failure
 * modes are separated so the UI can react: ask for the permission, or fall back
 * to a screen light.
 */
object TorchController {

    sealed interface Result {
        data object Ok : Result
        /** The device refused without CAMERA permission; retry after granting. */
        data object NeedsPermission : Result
        /** No flash unit, or the camera service refused for another reason. */
        data object Unavailable : Result
    }

    /** Camera id of the first device that actually has a flash unit. */
    fun torchCameraId(context: Context): String? = runCatching {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        manager.cameraIdList.firstOrNull { id ->
            manager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }.getOrNull()

    fun hasPermission(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    fun set(context: Context, enabled: Boolean): Result {
        val cameraId = torchCameraId(context) ?: return Result.Unavailable
        return try {
            val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            manager.setTorchMode(cameraId, enabled)
            Result.Ok
        } catch (_: SecurityException) {
            Result.NeedsPermission
        } catch (_: Exception) {
            Result.Unavailable
        }
    }

    /** Best-effort switch-off, used when the screen goes away. */
    fun forceOff(context: Context) {
        runCatching { set(context, false) }
    }
}

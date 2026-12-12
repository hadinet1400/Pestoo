package ir.pestoo.myket

import android.net.Uri

/**
 * Hand-off slot between MainActivity and the view model.
 *
 * A share can arrive from any app — gallery, a messenger, a browser, a file
 * manager — and it always arrives long before the vault is unlocked. The
 * payload is parked here, the view model copies the bytes into app cache
 * immediately (the read grant from the sending app does not last), and the
 * import runs once the vault is open.
 *
 * A `.pestoo` transfer package is kept apart because it needs the transfer
 * passcode, not a plain import.
 */
object IncomingPackage {

    /** One share: the files, and the text when only text was shared. */
    data class Payload(val uris: List<Uri>, val text: String?)

    @Volatile
    var packageUri: Uri? = null

    @Volatile
    var payload: Payload? = null

    fun takePackage(): Uri? {
        val value = packageUri
        packageUri = null
        return value
    }

    fun takePayload(): Payload? {
        val value = payload
        payload = null
        return value
    }

    fun clear() {
        packageUri = null
        payload = null
    }
}

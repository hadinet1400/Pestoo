package ir.pestoo.vault

import android.net.Uri

/**
 * Hand-off slot between MainActivity and the view model.
 *
 * When the user shares a `.pestoo` file from a messenger to Pestoo, the intent
 * arrives long before the vault is unlocked. The Uri is parked here, the view
 * model copies it into app cache immediately (the read grant from the sending
 * app does not last), and the import sheet opens once the vault is open.
 */
object IncomingPackage {
    @Volatile
    var uri: Uri? = null
}

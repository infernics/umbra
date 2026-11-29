package infernics.umbra

/** The main-storage PIN never applies to the separate secret-vault namespace. */
internal fun requiresMainStoragePin(storageDirectoryName: String): Boolean =
    storageDirectoryName != HiddenVault.DIRECTORY_NAME

/** Treat partially persisted verifier metadata as protected, never as unlocked. */
internal fun isNotePinProtected(note: Note): Boolean =
    note.pinSalt != null || note.pinHash != null


/** A partially stored verifier remains a failed PIN gate instead of opening access. */
internal fun pinVerifierFromStoredValues(salt: String?, hash: String?): PinCode.Verifier? {
    if (salt == null && hash == null) return null
    return PinCode.Verifier(salt.orEmpty(), hash.orEmpty())
}

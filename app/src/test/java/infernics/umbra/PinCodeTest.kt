package infernics.umbra

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinCodeTest {
    @Test fun acceptsOnlyFourToTenDigits() {
        assertTrue(PinCode.validate("1234"))
        assertTrue(PinCode.validate("0123456789"))
        assertFalse(PinCode.validate("123"))
        assertFalse(PinCode.validate("12345678901"))
        assertFalse(PinCode.validate("12a4"))
        assertFalse(PinCode.validate("１２３４"))
    }

    @Test fun saltedVerifierAcceptsOnlyMatchingPin() {
        val verifier = PinCode.create("0042")
        assertTrue(PinCode.verify("0042", verifier.saltHex, verifier.hashHex))
        assertFalse(PinCode.verify("0043", verifier.saltHex, verifier.hashHex))
        assertFalse(PinCode.verify("42", verifier.saltHex, verifier.hashHex))
    }

    @Test fun samePinGetsDifferentSaltedVerifiers() {
        val first = PinCode.create("123456")
        val second = PinCode.create("123456")
        assertFalse(first.saltHex == second.saltHex)
        assertFalse(first.hashHex == second.hashHex)
    }
    @Test fun secretVaultIsExcludedFromMainStoragePinPolicy() {
        assertFalse(requiresMainStoragePin(HiddenVault.DIRECTORY_NAME))
        assertTrue(requiresMainStoragePin("file_vault"))
        assertTrue(requiresMainStoragePin(ContactRepository.DIRECTORY_NAME))
    }

    @Test fun partiallyStoredNotePinStillRequiresPinInsteadOfFailingOpen() {
        assertTrue(isNotePinProtected(Note(pinSalt = "salt")))
        assertTrue(isNotePinProtected(Note(pinHash = "hash")))
        assertFalse(isNotePinProtected(Note()))
    }

    @Test fun partiallyStoredStorageVerifierFailsClosed() {
        assertTrue(pinVerifierFromStoredValues(null, null) == null)
        val missingHash = pinVerifierFromStoredValues("0011", null)!!
        val missingSalt = pinVerifierFromStoredValues(null, "deadbeef")!!
        assertFalse(PinCode.verify("1234", missingHash.saltHex, missingHash.hashHex))
        assertFalse(PinCode.verify("1234", missingSalt.saltHex, missingSalt.hashHex))
    }

}

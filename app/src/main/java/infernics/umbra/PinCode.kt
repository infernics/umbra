package infernics.umbra

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** PIN verifier only. PINs never encrypt note or vault content. */
internal object PinCode {
    private const val ITERATIONS = 160_000
    private const val KEY_BITS = 256
    private val random = SecureRandom()

    data class Verifier(val saltHex: String, val hashHex: String)

    fun validate(pin: String): Boolean = pin.length in 4..10 && pin.all { it in '0'..'9' }

    fun create(pin: String): Verifier {
        require(validate(pin)) { "PIN должен содержать от 4 до 10 цифр." }
        val salt = ByteArray(16).also(random::nextBytes)
        val hash = derive(pin, salt)
        return try { Verifier(salt.toHex(), hash.toHex()) }
        finally { salt.fill(0); hash.fill(0) }
    }

    fun verify(pin: String, saltHex: String, hashHex: String): Boolean {
        if (!validate(pin)) return false
        val salt = runCatching { saltHex.hexToBytes() }.getOrNull() ?: return false
        val expected = runCatching { hashHex.hexToBytes() }.getOrNull() ?: run { salt.fill(0); return false }
        val actual = derive(pin, salt)
        return try { MessageDigest.isEqual(expected, actual) }
        finally { salt.fill(0); expected.fill(0); actual.fill(0) }
    }

    private fun derive(pin: String, salt: ByteArray): ByteArray {
        val chars = pin.toCharArray()
        val spec = PBEKeySpec(chars, salt, ITERATIONS, KEY_BITS)
        return try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded }
        finally { spec.clearPassword(); chars.fill('\u0000') }
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
    private fun String.hexToBytes(): ByteArray {
        require(length % 2 == 0 && isNotEmpty())
        return ByteArray(length / 2) { substring(it * 2, it * 2 + 2).toInt(16).toByte() }
    }
}

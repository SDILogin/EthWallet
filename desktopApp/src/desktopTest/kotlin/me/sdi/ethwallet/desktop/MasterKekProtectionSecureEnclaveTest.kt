package me.sdi.ethwallet.desktop

import kotlinx.coroutines.runBlocking
import me.sdi.ethwallet.core.security.MasterKekProtectionSecureEnclave
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import kotlin.experimental.xor

private const val PASSWORD_WRAPPED_KEK_BYTES = 60
private const val WRAPPING_OVERHEAD_BYTES = 1181
private const val EPHEMERAL_PUBLIC_KEY_BYTES = 65

class MasterKekProtectionSecureEnclaveTest {
    private val protection = MasterKekProtectionSecureEnclave()
    private val payload = ByteArray(PASSWORD_WRAPPED_KEK_BYTES) { index -> index.toByte() }

    @Test
    fun wrapped_kek_unwraps_to_the_same_bytes() = runBlocking {
        val wrappingKey = protection.createWrappingKey()

        val wrapped = protection.wrap(wrappingKey = wrappingKey, payload = payload)
        val unwrapped = protection.unwrap(wrappingKey = wrappingKey, wrapped = wrapped)

        assertEquals(
            "The stored KEK blob must contain the P-256 key, the ML-KEM ciphertext and the GCM fields",
            payload.size + WRAPPING_OVERHEAD_BYTES,
            wrapped.size,
        )
        assertArrayEquals("Unlock must recover the password-protected KEK unchanged", payload, unwrapped)
    }

    @Test
    fun kek_wrapped_by_another_secure_enclave_key_does_not_unwrap() = runBlocking {
        val wrapped = protection.wrap(wrappingKey = protection.createWrappingKey(), payload = payload)
        val otherWrappingKey = protection.createWrappingKey()

        assertUnwrapFails(wrappingKey = otherWrappingKey, wrapped = wrapped)
    }

    @Test
    fun changed_ephemeral_p256_key_does_not_unwrap() = runBlocking {
        val wrappingKey = protection.createWrappingKey()
        val wrapped = protection.wrap(wrappingKey = wrappingKey, payload = payload)

        assertUnwrapFails(wrappingKey = wrappingKey, wrapped = wrapped.withChangedByte(index = 1))
    }

    @Test
    fun changed_ml_kem_ciphertext_does_not_unwrap() = runBlocking {
        val wrappingKey = protection.createWrappingKey()
        val wrapped = protection.wrap(wrappingKey = wrappingKey, payload = payload)

        assertUnwrapFails(
            wrappingKey = wrappingKey,
            wrapped = wrapped.withChangedByte(index = EPHEMERAL_PUBLIC_KEY_BYTES),
        )
    }

    private fun assertUnwrapFails(wrappingKey: ByteArray, wrapped: ByteArray) {
        assertThrows("A changed or foreign KEK blob must not unlock the wallet", IllegalStateException::class.java) {
            runBlocking { protection.unwrap(wrappingKey = wrappingKey, wrapped = wrapped) }
        }
    }

    private fun ByteArray.withChangedByte(index: Int): ByteArray = copyOf().also { it[index] = it[index] xor 1 }
}

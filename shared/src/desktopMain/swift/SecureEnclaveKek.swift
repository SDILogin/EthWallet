import CryptoKit
import Foundation
import Security

// C ABI called only by MasterKekProtectionSecureEnclave through JNA. Kotlin validates the buffer sizes.

private let statusOk: Int32 = 0
private let statusSecureEnclaveUnavailable: Int32 = 1
private let statusFailure: Int32 = 2
private let statusOutputTooSmall: Int32 = 3

private let symmetricKeyLength = 32
private let ephemeralPublicKeyLength = 65
private let kemCiphertextLength = 1088
private let handleLengthPrefixLength = 2
private let kdfSharedInfo = Data("EthWallet master KEK v3".utf8)

private enum WrappingKeyError: Error {
    case malformedHandle
}

private struct WrappingKeys {
    let keyAgreement: SecureEnclave.P256.KeyAgreement.PrivateKey
    let kem: SecureEnclave.MLKEM768.PrivateKey
}

/// Writes `keyAgreementHandleLength (2, big-endian) || keyAgreementHandle || kemHandle` to `output`.
@_cdecl("ethwalletSecureEnclaveCreateKey")
public func ethwalletSecureEnclaveCreateKey(
    _ output: UnsafeMutablePointer<UInt8>,
    _ outputCapacity: Int32,
    _ outputLength: UnsafeMutablePointer<Int32>
) -> Int32 {
    guard SecureEnclave.isAvailable else { return statusSecureEnclaveUnavailable }
    return autoreleasepool { () -> Int32 in
        var error: Unmanaged<CFError>?
        guard
            let accessControl = SecAccessControlCreateWithFlags(
                kCFAllocatorDefault,
                kSecAttrAccessibleWhenUnlockedThisDeviceOnly,
                [.privateKeyUsage],
                &error
            )
        else {
            return failure(error!.takeRetainedValue())
        }
        do {
            let keyAgreementHandle = try SecureEnclave.P256.KeyAgreement.PrivateKey(accessControl: accessControl)
                .dataRepresentation
            let kemHandle = try SecureEnclave.MLKEM768.PrivateKey(accessControl: accessControl).dataRepresentation
            let keyAgreementHandleLength = UInt16(keyAgreementHandle.count)
            let keyData = Data([UInt8(keyAgreementHandleLength >> 8), UInt8(keyAgreementHandleLength & 0xFF)])
                + keyAgreementHandle
                + kemHandle
            guard keyData.count <= Int(outputCapacity) else { return statusOutputTooSmall }
            keyData.copyBytes(to: output, count: keyData.count)
            outputLength.pointee = Int32(keyData.count)
            return statusOk
        } catch {
            return failure(error)
        }
    }
}

/// Writes `ephemeralPublicKey (65) || kemCiphertext (1088) || nonce (12) || ciphertext (payloadLength) || tag (16)`
/// to `output`.
@_cdecl("ethwalletSecureEnclaveWrap")
public func ethwalletSecureEnclaveWrap(
    _ key: UnsafePointer<UInt8>,
    _ keyLength: Int32,
    _ payload: UnsafePointer<UInt8>,
    _ payloadLength: Int32,
    _ output: UnsafeMutablePointer<UInt8>
) -> Int32 {
    autoreleasepool { () -> Int32 in
        do {
            let keys = try loadWrappingKeys(Data(bytes: key, count: Int(keyLength)))
            let ephemeralKey = P256.KeyAgreement.PrivateKey()
            let keyAgreementSecret = try ephemeralKey.sharedSecretFromKeyAgreement(with: keys.keyAgreement.publicKey)
            let encapsulation = try keys.kem.publicKey.encapsulate()
            let symmetricKey = deriveSymmetricKey(
                keys: keys,
                ephemeralPublicKey: ephemeralKey.publicKey,
                keyAgreementSecret: keyAgreementSecret,
                kemSecret: encapsulation.sharedSecret,
                kemCiphertext: encapsulation.encapsulated
            )
            let sealedBox = try AES.GCM.seal(Data(bytes: payload, count: Int(payloadLength)), using: symmetricKey)
            let wrapped = ephemeralKey.publicKey.x963Representation + encapsulation.encapsulated + sealedBox.combined!
            wrapped.copyBytes(to: output, count: wrapped.count)
            return statusOk
        } catch {
            return failure(error)
        }
    }
}

/// Reverses `ethwalletSecureEnclaveWrap`; writes `wrappedLength - 1181` bytes to `output`.
@_cdecl("ethwalletSecureEnclaveUnwrap")
public func ethwalletSecureEnclaveUnwrap(
    _ key: UnsafePointer<UInt8>,
    _ keyLength: Int32,
    _ wrapped: UnsafePointer<UInt8>,
    _ wrappedLength: Int32,
    _ output: UnsafeMutablePointer<UInt8>
) -> Int32 {
    autoreleasepool { () -> Int32 in
        do {
            let keys = try loadWrappingKeys(Data(bytes: key, count: Int(keyLength)))
            let wrappedData = Data(bytes: wrapped, count: Int(wrappedLength))
            let kemCiphertextEnd = ephemeralPublicKeyLength + kemCiphertextLength
            let ephemeralPublicKey = try P256.KeyAgreement.PublicKey(
                x963Representation: wrappedData.subdata(in: 0..<ephemeralPublicKeyLength)
            )
            let kemCiphertext = wrappedData.subdata(in: ephemeralPublicKeyLength..<kemCiphertextEnd)
            let keyAgreementSecret = try keys.keyAgreement.sharedSecretFromKeyAgreement(with: ephemeralPublicKey)
            let kemSecret = try keys.kem.decapsulate(kemCiphertext)
            let symmetricKey = deriveSymmetricKey(
                keys: keys,
                ephemeralPublicKey: ephemeralPublicKey,
                keyAgreementSecret: keyAgreementSecret,
                kemSecret: kemSecret,
                kemCiphertext: kemCiphertext
            )
            let sealedBox = try AES.GCM.SealedBox(combined: wrappedData.subdata(in: kemCiphertextEnd..<wrappedData.count))
            let payload = try AES.GCM.open(sealedBox, using: symmetricKey)
            payload.copyBytes(to: output, count: payload.count)
            return statusOk
        } catch {
            return failure(error)
        }
    }
}

private func loadWrappingKeys(_ handle: Data) throws -> WrappingKeys {
    guard handle.count > handleLengthPrefixLength else { throw WrappingKeyError.malformedHandle }
    let kemHandleStart = handleLengthPrefixLength + (Int(handle[0]) << 8 | Int(handle[1]))
    guard kemHandleStart < handle.count else { throw WrappingKeyError.malformedHandle }
    return WrappingKeys(
        keyAgreement: try SecureEnclave.P256.KeyAgreement.PrivateKey(
            dataRepresentation: handle.subdata(in: handleLengthPrefixLength..<kemHandleStart)
        ),
        kem: try SecureEnclave.MLKEM768.PrivateKey(dataRepresentation: handle.subdata(in: kemHandleStart..<handle.count))
    )
}

/// The key depends on both shared secrets, so an attacker must break both P-256 and ML-KEM-768.
private func deriveSymmetricKey(
    keys: WrappingKeys,
    ephemeralPublicKey: P256.KeyAgreement.PublicKey,
    keyAgreementSecret: SharedSecret,
    kemSecret: SymmetricKey,
    kemCiphertext: Data
) -> SymmetricKey {
    let inputKeyMaterial = kemSecret.withUnsafeBytes { Data($0) } + keyAgreementSecret.withUnsafeBytes { Data($0) }
    let salt = ephemeralPublicKey.x963Representation
        + keys.keyAgreement.publicKey.x963Representation
        + kemCiphertext
        + keys.kem.publicKey.rawRepresentation
    return HKDF<SHA256>.deriveKey(
        inputKeyMaterial: SymmetricKey(data: inputKeyMaterial),
        salt: salt,
        info: kdfSharedInfo,
        outputByteCount: symmetricKeyLength
    )
}

private func failure(_ error: Error) -> Int32 {
    NSLog("EthWallet Secure Enclave operation failed: %@", error as NSError)
    return statusFailure
}

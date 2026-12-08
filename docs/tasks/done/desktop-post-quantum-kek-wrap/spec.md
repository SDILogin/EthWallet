# Task

Protect Desktop master KEK with a hybrid post-quantum Secure Enclave wrap. The Desktop Secure Enclave layer
must stay secure against a quantum computer.

## Background

- Desktop stores the master KEK as follows (see docs/tasks/done/desktop-secure-key-storage/spec.md):
  KEK -> AES-256-GCM under Argon2id(password) -> Secure Enclave P-256 ECDH wrap.
- The Secure Enclave layer makes a copy of `~/.ethwallet` useless on another Mac. Without it, the copy can be
  tested against password guesses offline.
- A quantum computer breaks P-256. A probe on macOS 27 showed that the stored Secure Enclave key handle contains the
  P-256 public key as plain bytes. The wrapped KEK starts with the ephemeral P-256 public key. With both public
  keys, a quantum computer calculates the shared secret and removes the Secure Enclave layer off the Mac.
- NIST IR 8547 (final, October 2026) deprecates ECDH and ECDSA after 2030 and disallows them after 2035. On
  December 3, 2026, NIST announced a revised and more aggressive deprecation timeline.
- Android encrypts keys only with AES-256-GCM. NIST IR 8547 puts AES-256 in the highest security category. Android
  does not change.

## Scope

- Replace the P-256 wrap of the Secure Enclave layer with a hybrid wrap: Secure Enclave P-256 ECDH and Secure Enclave
  ML-KEM-768. One HKDF-SHA256 step combines both shared secrets into the AES-256-GCM key.
- Desktop minimum becomes macOS 26 (CryptoKit `SecureEnclave.MLKEM768`). The Swift library targets
  `arm64-apple-macos26`. The DMG sets `minimumSystemVersion = "26.0"`.
- The Rust toolchain changes from 1.97.1 to 1.99.1 in `rust-toolchain.toml`, `Cargo.toml` and the Docker agent
  `Dockerfile`. See the build decision.
- Out of scope: transaction signing, Android, the password layer, data migration.

## Design

Create:

1. The Secure Enclave makes a P-256 key-agreement key `E` and an ML-KEM-768 key `K`. Both keys use
   `kSecAttrAccessibleWhenUnlockedThisDeviceOnly` and `.privateKeyUsage`, with no user presence.
2. Handle = length of the `E` handle (2 bytes, big-endian) ‖ `E` handle ‖ `K` handle. The handle sizes depend on the
   access flags, so the handle stores the length.

Wrap:

1. `e` = a new software P-256 key. `ssEc` = ECDH(`e`, `E.publicKey`).
2. (`ct`, `ssKem`) = ML-KEM-768 encapsulate to `K.publicKey`.
3. `key` = HKDF-SHA256(
   - input key material = `ssKem` ‖ `ssEc`,
   - salt = `e.publicKey` (X9.63) ‖ `E.publicKey` (X9.63) ‖ `ct` ‖ `K.publicKey` (raw),
   - info = `EthWallet master KEK v3`,
   - output = 32 bytes).
4. Output = `e.publicKey` (65 bytes) ‖ `ct` (1088 bytes) ‖ AES-256-GCM sealed box (12-byte nonce ‖ ciphertext ‖
   16-byte tag). The output is 1181 bytes longer than the payload.

Unwrap does the reverse with the Secure Enclave keys from the handle. A handle or a wrapped blob that cannot be
parsed returns the failure status. It does not stop the JVM.

## Decisions

- ML-DSA is not used. ML-DSA signs data. It cannot encrypt a key. ML-KEM (FIPS 203) is the post-quantum algorithm
  for key encapsulation.
- Signing stays secp256k1 EIP-1559. Ethereum nodes accept only secp256k1 signatures from normal accounts. ML-DSA
  precompiles are draft EIPs only. The Ethereum Foundation advocates hash-based signatures and has no approved fork
  date.
- Hybrid, not ML-KEM-768 only. The app accepts a weak password after a warning. Case:
  1. A user sets the password "summer24". The app shows the weak-password warning and accepts it.
  2. An attacker copies `~/.ethwallet`.
  3. Later, someone finds a weakness in ML-KEM-768 or in the new Apple Secure Enclave ML-KEM code.
  4. ML-KEM only: the attacker removes the Secure Enclave layer. The weak password then falls fast to Argon2id
     guesses.
  5. Hybrid: the attacker also needs the P-256 secret. Without a quantum computer, the attacker cannot test one
     password.
- Apple (WWDC25 "Get ahead with quantum-secure cryptography") and BSI recommend hybrid. NIST IR 8547 allows hybrid
  and calls it temporary. Reports from December 2026 of a classical attack on elliptic curves are not confirmed. If
  such an attack exists, ML-KEM still protects the layer.
- ML-KEM-768, not ML-KEM-1024. NIST IR 8547 names ML-KEM-768 as the default parameter set.
- The salt contains both public keys and both ciphertexts, so the key depends on the full wrapped blob.
- New HKDF info label `EthWallet master KEK v3`. The old label was `v2`.
- No migration: the app is not released. Old local data fails to unlock with "Unlock failed". "Forgot password?"
  resets it.
- Build: the macOS 26 SDK is necessary. Xcode 16.1 does not contain `SecureEnclave.MLKEM768`. Xcode 26 or later
  contains the macOS 26 SDK. The builds were tested with Xcode 27.2.
- Rust 1.99.1. With Xcode 27.2, Rust 1.97.1 makes a `libethwallet_crypto.dylib` that macOS 27 does not load
  ("mis-aligned LINKEDIT string pool"). The cause is the `rust-objcopy` strip step of Rust 1.97.1:
  - the same library without the strip step loads;
  - the same library after Apple `strip -x` loads;
  - the same library after `rust-objcopy --discard-all` does not load.

  Rust 1.98.0 contains the fix (rust-lang/rust#158410 "Update LLVM for Mach-O __LINKEDIT alignment fix"). The
  Rust 1.99.1 library loads with the release profile `strip = "symbols"`.

## Definition of done

- Desktop test with the real Secure Enclave (`MasterKekProtectionSecureEnclaveTest`): round trip, 1181 bytes of
  overhead, a wrong handle fails, a changed ephemeral key fails, a changed ML-KEM ciphertext fails.
- Desktop compiles. Desktop tests and shared tests pass. `spotlessCheck` passes.
- With Xcode 27.2 and Rust 1.99.1: the Rust library builds for all five targets. `cargo fmt`, `cargo test` and
  `cargo clippy` pass. The `ethwallet-kotlin` JVM, Android host and iOS simulator tests pass.
  `:desktopApp:createDistributable` makes an app with `LSMinimumSystemVersion` 26.0.
- `DesktopAppTest` ran once locally on macOS 27 with the real Secure Enclave in place of the fake: set a password,
  lock, unlock with the wrong and the right password. The committed test uses the fake.

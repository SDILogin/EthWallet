# EthWallet

Kotlin Multiplatform Ethereum wallet for Android, Desktop, and iOS.

## Production Status

The app is not in production. Do not keep old code or old data formats for compatibility. Existing code is not a reason for a design choice.

## Agent Board

- Never reference an Agent Board task by ID alone.
- Always include the exact task title after the ID, using the format `#20 Implement transfer submission orchestration`.
- Read the task through the Agent Board MCP before referencing it; do not guess, shorten, or paraphrase its title.
- Always use the Agent Board MCP for every board operation, including reading, creating, claiming, noting, updating, releasing, and completing tasks. Never use a browser, screen capture or recording, UI automation, direct HTTP, or the board database.

## Task Specs

- Each task spec is `docs/tasks/<state>/<task-name>/spec.md`. Extra task files stay in the same folder.
- `docs/tasks/backlog/` contains only specs of tasks that are not done.
- `docs/tasks/done/` contains specs of completed tasks.
- Write a new spec in `backlog/`.
- Move the task folder from `backlog/` to `done/` with `git mv` in the commit that completes the task.
- When the done scope differs from the spec, update the spec in the same commit.
- Link other specs by their full path. Update the links when a folder moves.

## Stack

- Jetpack Compose Multiplatform
- Koin for DI
- Kotlin Coroutines

## Review Rules

Follow these rules when writing code. Check every diff against them during review.

@REVIEW.md

## StrictMode

Android debug builds enable StrictMode. It is forbidden to write code that violates StrictMode.

## ethwallet-kotlin Rust Interop

- `:ethwallet-kotlin` is the Kotlin Multiplatform Ethereum crypto library backed by Rust.
- The public Kotlin API hides Rust, JNI, and C interop details.
- Ethereum transaction signing supports EIP-1559 only. Do not add legacy transaction support.
- Web3j may be used as a test-only compatibility oracle but must not be required by production signing.
- The Rust C ABI is private and is called only by the module's Kotlin bindings.
- Kotlin owns non-null guarantees, fixed input-buffer validation, and output-buffer allocation.
- Treat valid pointers, lengths, and output capacity as preconditions of unsafe Rust ABI functions. Do not add redundant native runtime checks for states excluded by the Kotlin bindings.
- Preserve semantic validation for externally sourced values, including mnemonics, private keys, and transaction fields.
- Keep raw-pointer unsafe operations explicit and localized at the FFI boundary.
- Copy private keys into fixed-size arrays and wrap owned secret copies in `Zeroizing`.
- The signing function writes output and output length only on success. Kotlin owns temporary-buffer cleanup.
- Keep the Rust function, C header, JNI bridge, iOS cinterop call, and tests synchronized when changing the ABI.
- Signing changes must retain byte-for-byte Web3j compatibility tests for both empty and non-empty calldata.

## Comments

No inline comments in code. Only the project owner adds inline comments. Use KDoc sparingly when a declaration's contract is not clear from its signature. Rust `// SAFETY:` comments are allowed for unsafe operations and should state the binding or memory invariant being relied upon.

Write KDoc and `// SAFETY:` comments in simplified English (ASD-STE100): short sentences, common words, one idea per sentence. State the exact fact and stop. The reader is not a native English speaker and does not read long comments.

## Formatting

Run `./gradlew spotlessApply` before committing. Pre-push hook runs checks automatically.

For Rust changes, run these commands from `ethwallet-kotlin/rust`:

```bash
cargo fmt -- --check
cargo test
cargo clippy --all-targets -- -D warnings
cargo audit
```

The pre-push hook runs `cargo audit` on every push. It fails when a Rust dependency has a known RustSec
vulnerability. Install cargo-audit with `cargo install cargo-audit --locked`.

Tests should let unexpected exceptions fail normally. Do not catch or translate failures unless the behavior under test specifically requires it.

## Live Sepolia UI E2E

The `SepoliaE2e` JUnit category is excluded from normal test tasks. Run it explicitly with:

```bash
./gradlew --no-daemon --no-build-cache -PsepoliaE2e=true \
  :app:sepoliaE2eTest \
  --console=plain
```

The ignored and untracked root `local.properties` must contain non-empty `seed_1` and `seed_2`
entries. This performs a real Sepolia transfer and spends test ETH. It requires Apple Silicon
macOS and the host Rust JNI library; normal unit tests exclude this category. Never print these
properties or copy them into source code, BuildConfig, Gradle inputs, command-line arguments,
generated assets, test APKs, or logs. The test must interact only through the UI; its hardware-only
Koin fakes must not replace the real Ethereum, Room, ViewModel, repository, or UI components.

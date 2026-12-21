# Neolock

A modern, fully offline password vault for Android with a dark "glass" interface.
Neolock is a ground-up rewrite of the functionality found in the *Wallet* app (`com.citc.wallet` v2.7) —
new code, new UI, current Android APIs.

* **Target:** Android 16 (API 36) · **Min:** Android 8.0 (API 26)
* **Stack:** Kotlin 2.1 · Jetpack Compose (Material 3) · AGP 8.11 · Gradle 8.14 · JDK 17
* **Permissions:** `USE_BIOMETRIC` only — there is **no** internet permission.

## Build on GitHub (no local setup)

1. Create a new GitHub repository and push the contents of this folder to it (`main` branch).
2. Open the **Actions** tab → *Build Neolock APK* runs automatically (or press **Run workflow**).
3. When it finishes, download **Neolock-release** (or **Neolock-debug**) from the run's *Artifacts*, unzip, install the `.apk`.

The release APK is signed with the debug key unless you provide your own keystore (see below), which is fine for sideloading.

### Signing with your own key (optional)
Add these as repository **secrets / env** and decode a keystore into the workspace before the build step:
`NEOLOCK_KEYSTORE` (path), `NEOLOCK_KEYSTORE_PASSWORD`, `NEOLOCK_KEY_ALIAS`, `NEOLOCK_KEY_PASSWORD`.
`app/build.gradle.kts` picks them up automatically.

## Build locally

Android Studio (Ladybug or newer): *Open* this folder and press Run.
Command line: `./gradlew assembleRelease` (needs JDK 17 and the Android SDK, platform 36).

## Project layout

```
app/src/main/java/com/neolock/app/
  MainActivity.kt          single-activity host, auto-lock hooks
  AppViewModel.kt          session state, navigation, auto-lock, CRUD, backup/import
  data/                    Models, Crypto, VaultStore, Settings, PasswordTools, WalletXml, Clip, BiometricHelper
  ui/                      Glass.kt (glass design system), NeolockRoot.kt, theme/
  ui/screens/              Onboarding+Unlock, Home, Group, Entry, Search, Generator, Settings, Help
docs/ANALYSIS.md           what the original APK does and how each feature maps to Neolock
```

## Security design

| Piece | Choice |
|---|---|
| Key derivation | PBKDF2-HMAC-SHA256, 600 000 iterations, 16-byte random salt |
| Encryption | AES-256-GCM, fresh 96-bit IV on every save, authenticated |
| Storage | single file `filesDir/vault.nlk` (JSON envelope + one encrypted blob, no plaintext metadata) |
| Backups | the same `.nlk` file — useless without the master password |
| Biometrics | vault key wrapped by an Android Keystore AES key bound to a biometric `CryptoObject` |
| Hardening | `FLAG_SECURE`, sensitive clipboard flag + auto-clear, auto-lock, key zeroed on lock, no cloud backup (`allowBackup=false`), attempt back-off |

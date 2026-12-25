# Neolock

A modern, offline-first password vault for Android with a dark "glass" interface.
Neolock is a ground-up rewrite of the functionality found in the *Wallet* app (`com.citc.wallet` v2.7) —
new code, new UI, current Android APIs.

* **Target:** Android 16 (API 36) · **Min:** Android 8.0 (API 26)
* **Stack:** Kotlin 2.1 · Jetpack Compose (Material 3) · AGP 8.11 · Gradle 8.14 · JDK 17
* **Permissions:** `USE_BIOMETRIC` and `INTERNET` (optional Google Drive backup only).

## Build on GitHub (no local setup)

1. Create a new GitHub repository and push the contents of this folder to it (`main` branch).
2. Open the **Actions** tab → *Build Neolock APK* runs automatically (or press **Run workflow**).
3. When it finishes, download **Neolock-release** (or **Neolock-debug**) from the run's *Artifacts*, unzip, install the `.apk`.

## Signing and updates (required)
Add the repository secrets `NEOLOCK_KEYSTORE_BASE64` and `NEOLOCK_KEYSTORE_PASSWORD`. Every build is then signed with the same key and installs over the previous one. Never change or lose the key.

## Google Drive backup setup (once)
1. In Google Cloud Console create a project and enable the **Google Drive API**.
2. Configure the OAuth consent screen with scope `drive.file`, then publish it to production.
3. Create an OAuth client of type **Android**: package `com.neolock.app`, SHA-1 of your signing key.

To restore, use *Restore encrypted backup* and pick the file from Google Drive.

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

## Google Drive folder
Drive keeps ONE backup file in a folder named `Neolock_Backup`: it is overwritten after every vault change (and checked daily around 3:00 AM), and only the date in its name changes. If Drive is full, the app shows a popup. On a new install, "Restore backup -> From Google Drive" downloads the newest file from it.

## Recovery key
Every vault has a 24-character recovery key, shown once when the password is set or changed. It unlocks the vault and any backup of it if the master password is forgotten (lock screen -> "Use recovery key", or in the restore dialog). It is never uploaded. Setting or changing the password creates a new key; an older backup keeps the key it was made with. Biometric unlock asks for the master password again every 14 days.

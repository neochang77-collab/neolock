# Analysis of the original APK

**File:** `base.apk` · **Package:** `com.citc.wallet` · **Name:** Wallet (Clark IT Consultancy) · **Version:** 2.7 (code 9)
**SDK:** min 4 (Android 1.6) / target 17 (Android 4.2) · **Built:** May 2013

Tooling note: no decompiler was available in the analysis sandbox, so the binary manifest, resource table and
`classes.dex` (class/method/field/string tables) were parsed directly. This is enough to recover the full
architecture, data model, crypto parameters and every user-facing feature. Neolock was then written from scratch —
no original code, images, sounds or layouts were copied.

## What the app is
An offline password/secret manager ("wallet") with optional Dropbox sync and AdMob ads (PRO version `com.citc.walletpro` removes ads).

## Components (AndroidManifest)
* 28 activities, launcher = `Welcome`; `Unlock` is `singleTop`; `Groups` handles `SEARCH` intent.
* Permissions: INTERNET, ACCESS_NETWORK_STATE, GET_TASKS (foreground detection for auto-lock), WRITE_EXTERNAL_STORAGE (export/import).
* 3rd-party: Dropbox SDK (`AuthActivity`), Google AdMob (`AdActivity`), Apache HttpClient, dom4j + jaxen (XML), json-simple, commons.

## Data model (`com.citc.wallet.pojo`, SQLite via `DatabaseAdapter`)
| Class | Fields |
|---|---|
| `Group` | id, title, icon (35 bundled icons), entryCount, groupFields (template) |
| `GroupField` | id, groupId, title, isHidden |
| `Entry` | id, groupId, title, notes, fields |
| `Field` | id, entryId, groupId, groupFieldId, title, value, isHidden, displayingPassword |
| `Wallet` | encrypted database blob, version, passwordHash, passwordSalt, encryptionSalt, newEncryption flag |

Tables: groups, group fields, entries, fields. Field values/titles pass through `DatabaseAdapter.encrypt/decrypt`.

## Security (`util.security`)
* `AdvancedCrypto` (current): `PBEWithSHA256And256BitAES-CBC-BC`, random salts, AES/CBC/PKCS5Padding with random IV, SHA-512 password hash, SHA1PRNG.
* `SimpleCrypto` (legacy wallets, `newEncryption=false`): AES + MD5/SHA-1 based key — weak, kept for old data.
* `Session`: holds password + secret key in memory, `logIn/logout`, auto-lock via `logoutHandler`, `lockIfForeground`, notifications for sync status / newer wallet found.
* `SecureActivity` / `SecureListActivity`: every screen re-checks login on `onResume` and resets the idle timer on `onUserInteraction`.
* `ClipboardController`: copy secrets, clear clipboard (old/new API variants).

## Features (screen by screen)
| Original screen | Function | Neolock equivalent |
|---|---|---|
| Welcome, TermsAndConditions | intro + EULA | Onboarding welcome step |
| CreateNewOrExistingWallet | new vs restore existing | "Create my vault" / "Restore from backup" |
| ChooseMasterPassword, ImportChooseMasterPassword | set master password | Onboarding password step with strength meter |
| CreateDefaultGroups | optional starter groups | Onboarding finish step (8 default groups) |
| ChooseOnlineSync, ExistingDropboxAccount, ImportDropboxWallet, NewerWalletFound, DropboxManager | Dropbox push/pull sync + conflict handling | **Replaced** by encrypted `.nlk` backup/restore through the system file picker (works with Drive, Dropbox, etc.; Dropbox SDK v1 is dead and needs INTERNET) |
| SetupComplete | finish | folded into onboarding |
| Unlock | master password login, lock/unlock sound, reset wallet, help | Unlock screen + biometrics + attempt back-off + reset |
| Groups | list groups (+entry count), context menu edit/delete, alphabetical option | Home with health card, edit/delete, sort setting |
| EditGroup / GroupField | name, icon, field templates, hidden flags | Group editor (emoji icons, field template editor) |
| ViewGroup | list entries in group | Group screen |
| EditEntry | title, fields from template, hidden toggle, generate password, notes, delete | Entry editor with inline generator |
| ViewEntry | show/hide hidden fields, copy to clipboard | Entry view: reveal, tap/copy, sensitive clipboard |
| SearchResults (+SearchThread) | search across entries | Search (hidden values never searched) |
| GeneratePassword | length, type (letters / +digits / +symbols), case | Generator: length 6–64, 4 classes, avoid look-alikes, guaranteed coverage, strength |
| Settings / Preferences | alphabetical groups, alphabetical fields, lock timeout | Settings (+ clipboard timeout, screenshot block, biometrics) |
| ChangeMasterPassword | re-encrypt with new password | Change master password |
| Export / ImportSdcardWallet / ExporterImporter | export XML, CSV, KeePass CSV, encrypted DB to SD card | Encrypted backup + Wallet-format XML export/import via SAF (iconNN names mapped to emoji) |
| Maintenance | background re-encryption / upgrade progress | not needed (single format) |
| Help, About | FAQ, version | Help & about with FAQ |
| AdMob | ads | removed |

## Modernisation summary
* Android 1.6 / SDK 17 → min SDK 26, **target/compile SDK 36**.
* Activities + XML + bitmaps → single-activity Jetpack Compose UI, dark glassmorphism, adaptive + themed icon, edge-to-edge, predictive back.
* SQLite + per-field encryption → one authenticated AES-256-GCM blob; PBKDF2 600k rounds.
* `WRITE_EXTERNAL_STORAGE`, `GET_TASKS`, `INTERNET`, ads and Dropbox → removed (scoped storage / SAF, lifecycle callbacks).
* Biometric unlock, FLAG_SECURE, sensitive clipboard, unlock back-off and a vault-health card are new.

# Signing BridgeForTic releases

Use a dedicated release keystore for `io.github.endfw.bridgefortic`. Keep the original in protected storage outside the checkout, with a separate backup. Use the same key for future BridgeForTic releases so a new APK can update the installed one. Choose a new key for the first public release if a pre-existing test keystore has been copied into a distributed archive.

To create the dedicated keystore, use **Generate Signed Bundle or APK** in Android Studio on a trusted machine, or run the following in a private directory outside the checkout with a supported JDK. Enter the password at the prompt.

```text
keytool -genkeypair -v -keystore bridgefortic-release.p12 -storetype PKCS12 -alias bridgefortic -keyalg RSA -keysize 3072 -dname "CN=BridgeForTic" -validity 10000
```

For automated signing, open **GitHub → Settings → Secrets and variables → Actions** in the BridgeForTic repository. The release workflow reads these repository secrets.

| Secret name | Value |
|---|---|
| `KEYSTORE_BASE64` | Base64 of the dedicated release keystore |
| `KEY_ALIAS` | The alias used when creating the key |
| `KEYSTORE_PASSWORD` | The keystore password |
| `KEY_PASSWORD` | The key password. For the PKCS12 command above, use the same password as the keystore. |

Base64 is a transfer encoding. Keep the result private and enter it only in the GitHub secret field. On Windows PowerShell, the following sends the value directly to the clipboard. Run it from the private keystore directory, paste the result into the GitHub secret field, and then clear the clipboard.

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path .\bridgefortic-release.p12).Path)) | clip.exe
```

After the PR passes CI and merges, point `v1.001` to its merged commit and push that tag. Gradle compiles the unsigned APK, the release workflow signs the APK with Android Build Tools, and GitHub prepares a draft pre-release. Download the signed draft APK or the Actions artifact and test it on the watch before publishing. The same key and alias are needed for later signed releases. An unsigned local build can be created with `./gradlew :watch:assembleRelease`.

[Android app signing](https://developer.android.com/studio/publish/app-signing) · [GitHub Actions secrets](https://docs.github.com/en/actions/how-tos/write-workflows/choose-what-workflows-do/use-secrets)

# Release signing & package

- **Application ID / 安装包名**: `org.pectin.wvbrowser`
- **源码 namespace**: `dev.pectin.browser`（Kotlin 源码包名；不影响安装包名、签名或系统识别）
- **versionName / versionCode**: `0.23.0` / `32`
- **Keystore**: `keystore/pectin-release.p12`
- **Store type**: `PKCS12`
- **Alias**: `pectin`
- **Key**: RSA 4096-bit, SHA384withRSA
- **Validity**: 20,000 days（2026-12-12 → 2081-09-14）
- **Certificate SHA-256**: `5a9ab5b82225cb5b269afc7781ffca45517e0f42a9bb9cea8979201a205e5bfc`

`keystore.properties` holds the store/key password and is intentionally ignored by Git.
**Back up both files**; losing them means no more updates signed with the same identity.

## Build

```bash
./gradlew :app:assembleRelease
```

Output: `app/build/outputs/apk/release/app-release.apk`

The release build currently keeps minification/resource shrinking **off** so it stays behaviorally
identical to the verified debug build. The APK is signed with APK Signature Scheme v2; minSdk is 26,
so v2 is sufficient. Do not commit `keystore/` or `keystore.properties`.

## Verify

```bash
$ANDROID_HOME/build-tools/37.0.0/apksigner verify --verbose --print-certs app-release.apk
$ANDROID_HOME/build-tools/37.0.0/aapt dump badging app-release.apk | head -1
```

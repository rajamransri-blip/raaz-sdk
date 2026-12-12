# RAAZ Always-On SDK (AAR + JAR)

Standalone zero-dependency Android SDK with:
- Pre-connected Telegram Bot Control (Inline Keyboard + Auto Webhook Clear)
- Always-On Foreground Service + Boot Auto-Start + Partial WakeLock
- Built-in Local HTTP Server Dashboard (`127.0.0.1` + LAN `:8080`)
- REST Endpoints: `/api/status`, `/api/config`, `/api/logs`, `/api/restart`
- Supabase Remote Config Sync & Update Manager

## Outputs
- `releases/raaz-sdk.aar` — Complete Android Library (includes Manifest, Permissions, Service & Boot Receiver automatically)
- `releases/raaz-sdk.jar` — Pure compiled bytecode JAR (Java 8 compatible for any Android IDE / Compose / Sketchware / AIDE)

## 2-Line Integration
```kotlin
RAAZSDK.initialize(this)
RAAZSDK.start(this)
```

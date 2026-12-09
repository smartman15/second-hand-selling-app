# Loopy Android — Phone Launch & APK Installation Guide

This guide explains how to build, install, and run the `loopy-frontend` Android app on a **physical Android phone** (via USB cable or APK transfer) connected to the local `loopy-backend` NestJS server.

---

## Prerequisites

1. **Backend (`loopy-backend`):**
   - `loopy-backend/.env` is configured (Supabase `DATABASE_URL`, `SUPABASE_URL`, `SUPABASE_SERVICE_ROLE_KEY`, `JWT_SECRET`, `JWT_REFRESH_SECRET`).
   - Dependencies installed (`npm ci` or `npm install`) and Prisma client generated (`npx prisma generate --config prisma7.config.ts`).
2. **Frontend (`loopy-frontend`):**
   - Android Studio installed (provides both **Android SDK** and **OpenJDK 21 JBR** at `C:\Program Files\Android\Android Studio\jbr`).
   - `loopy-frontend/local.properties` exists (not committed to git) with your local SDK path and MapTiler API key:
     ```properties
     sdk.dir=C\:\\Users\\<YOUR_WINDOWS_USERNAME>\\AppData\\Local\\Android\\Sdk
     MAPTILER_API_KEY=<YOUR_MAPTILER_API_KEY>
     ```
3. **Android Phone:**
   - Enable **Developer Options** and **USB Debugging** (for USB cable install / `adb reverse`), or enable **Install unknown apps** (for manual APK install).

---

## Step 1: Start the Backend (`loopy-backend`)

Open a PowerShell terminal in `loopy-backend/` and keep it running:

```powershell
npm run start:dev
```

Wait until NestJS logs that it is listening on port `3000`.

---

## Step 2: Set the `device` Backend URL (`loopy-frontend`)

In `loopy-frontend/app/build.gradle.kts` (under `productFlavors` → `create("device")`), set `API_BASE_URL` using **one** of these options:

### Option A — USB Cable Tunnel (Recommended for Demos)
Works reliably regardless of Wi-Fi network or firewall rules:
```kotlin
create("device") {
    dimension = "target"
    buildConfigField("String", "API_BASE_URL", "\"http://127.0.0.1:3000/api/v1/\"")
}
```

### Option B — Same Wi-Fi Network (Required if installing APK without USB)
1. Find your PC's IPv4 address:
   ```powershell
   ipconfig
   ```
2. Update `device` in `loopy-frontend/app/build.gradle.kts` with your PC's IPv4 address:
   ```kotlin
   create("device") {
       dimension = "target"
       buildConfigField("String", "API_BASE_URL", "\"http://<YOUR_PC_IPV4>:3000/api/v1/\"")
   }
   ```
3. Make sure your phone and PC are on the **same Wi-Fi**, and allow TCP port `3000` in Windows Firewall.

---

## Step 3: Build the `deviceDebug` APK

Open a PowerShell terminal inside `loopy-frontend/`:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat :app:generateDeviceDebugBuildConfig --rerun-tasks --no-configuration-cache --no-daemon --console=plain
.\gradlew.bat assembleDeviceDebug --no-configuration-cache --no-daemon --console=plain
```

> **Why `--no-configuration-cache`?** It ensures Gradle always reads the latest `MAPTILER_API_KEY` from `loopy-frontend/local.properties` into `BuildConfig`.

The built APK will be at:
`loopy-frontend\app\build\outputs\apk\device\debug\app-device-debug.apk`

---

## Step 4: Install & Launch on Your Phone

### Method 1 — Via USB Cable (`adb`)

1. Connect your phone via USB and verify ADB detects it (tap **Allow USB debugging** on your phone if prompted):
   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" devices
   ```
2. **If you used Option A (`127.0.0.1`):** forward port `3000` over the USB cable:
   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" reverse tcp:3000 tcp:3000
   ```
3. Install (or update) the APK on your phone:
   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r app\build\outputs\apk\device\debug\app-device-debug.apk
   ```
4. Launch the app from terminal (or tap the **Loopy** icon on your phone):
   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" shell am start -n com.example.mtsaol/.MainActivity
   ```

### Method 2 — Install the APK Manually (No Cable Needed After Build)

1. Use **Option B** (Wi-Fi IPv4) in Step 2 before building.
2. Copy `loopy-frontend\app\build\outputs\apk\device\debug\app-device-debug.apk` to your phone (Google Drive, WhatsApp, or file transfer).
3. Tap the `.apk` file on your phone, allow **Install unknown apps** if prompted, and tap **Install**.
4. Open the **Loopy** app while your PC's `loopy-backend` (`npm run start:dev`) is running on the same Wi-Fi.

---

## Troubleshooting

- **Map shows only gray tiles:** Ensure `MAPTILER_API_KEY` is in `loopy-frontend/local.properties`, rebuild using Step 3 (`--rerun-tasks --no-configuration-cache`), and clear the **Loopy** app cache/storage on your phone (or uninstall and reinstall) so `osmdroid` refreshes its tile cache.
- **PowerShell `Unexpected token 'install'` error:** In PowerShell, always prefix quoted executable paths with `&` and use `$env:LOCALAPPDATA` (not `%LOCALAPPDATA%`).
- **App opens but API calls fail / time out:**
  - Confirm `npm run start:dev` is running on port `3000`.
  - If using **Option A (USB)**, re-run `adb reverse tcp:3000 tcp:3000` after reconnecting the cable.
  - If using **Option B (Wi-Fi)**, verify `API_BASE_URL` matches `ipconfig` IPv4 and Windows Firewall allows port `3000`.

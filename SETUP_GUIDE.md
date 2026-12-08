# Panduan Setup Project Loopy (Developer Baru)

Panduan ini disusun berdasarkan konfigurasi aktual repository `loopy-latest` (`loopy-backend` & `loopy-frontend`) agar developer baru dapat melakukan clone, konfigurasi, dan menjalankan aplikasi di **Android Emulator** maupun **HP Android fisik**.

---

## 1. Persyaratan Software & Versi Aktual
- **Git**
- **Node.js (LTS)** & **npm**
- **Android Studio**
- **JDK 17+** *(dibutuhkan oleh Gradle `9.4.1`; target bytecode `JavaVersion.VERSION_11`)*
- **Gradle `9.4.1`** *(otomatis via `gradlew.bat`)*
- **Android Gradle Plugin (AGP) `9.2.1`**
- **Kotlin `2.0.21`**
- **Android SDK**: `compileSdk = 37`, `targetSdk = 35`, `minSdk = 26`
- **Akun Supabase** (PostgreSQL & Storage) dan **MapTiler API Key**

---

## 2. Setup Backend (`loopy-backend`)

### A. Clone & Install Dependencies
```powershell
git clone <URL_REPOSITORY_GITHUB>
cd loopy-latest/loopy-backend
npm ci
```
> **Catatan `package-lock.json`**: Repository menyediakan `package-lock.json` untuk mengunci versi dependency. Gunakan `npm ci` agar instalasi mengikuti lockfile yang sudah disediakan. Jika Anda mengubah dependency melalui `npm install`, pastikan `package.json` dan `package-lock.json` tetap konsisten dan sertakan keduanya dalam commit yang sama. **Jangan mengedit `package-lock.json` secara manual.**

### B. Konfigurasi `.env`
Salin template `.env.example` menjadi `.env` *(jangan pernah commit `.env` ke GitHub)*:
```powershell
Copy-Item .env.example .env
```
Isi variabel wajib di `loopy-backend/.env`:
- `DATABASE_URL`: PostgreSQL connection string dari Supabase (*Project Settings → Database*).
- `JWT_SECRET` & `JWT_REFRESH_SECRET`: String acak minimal 32 karakter.
- `SUPABASE_URL` & `SUPABASE_SERVICE_ROLE_KEY`: Dari Supabase (*Project Settings → API*).
- *(Opsional)* `PORT=3000`, `JWT_EXPIRES_IN=15m`, `JWT_REFRESH_EXPIRES_IN=7d`.

### C. Setup Supabase Storage Buckets
Di Supabase Dashboard → **Storage**, buat 2 bucket:
1. `item-images` → **Public**
2. `payment-proofs` → **Private**

### D. Migrasi Database & Seed Demo (Prisma 7)
Project menggunakan file konfigurasi **`prisma7.config.ts`**, sehingga flag `--config prisma7.config.ts` wajib disertakan:
```powershell
npx prisma migrate status --config prisma7.config.ts
npx prisma migrate deploy --config prisma7.config.ts
```
*(Opsional)* Jalankan seed data demo (idempotent):
```powershell
node scripts/seed-demo.mjs
```

### E. Menjalankan Backend
```powershell
npm run start:dev
```
Backend berjalan pada `http://localhost:3000/api/v1` dan mendengarkan seluruh interface jaringan (`app.listen(process.env.PORT ?? 3000)`).

---

## 3. Setup Frontend Android (`loopy-frontend`)

1. Buka folder `loopy-frontend` di **Android Studio** dan tunggu Gradle Sync selesai.
2. Pastikan `loopy-frontend/local.properties` *(tidak di-commit ke GitHub)* berisi:
   ```properties
   sdk.dir=C\:\\Users\\<USER>\\AppData\\Local\\Android\\Sdk
   MAPTILER_API_KEY=<MAPTILER_API_KEY_ANDA>
   ```
3. Pilih **Build Variant** di Android Studio:
   - **`emulatorDebug`**: Menggunakan `http://10.0.2.2:3000/api/v1/` (untuk Android Emulator).
   - **`deviceDebug`**: Untuk HP Android fisik (menggunakan IPv4 lokal komputer; lihat bagian 4).
   *(Catatan: Izin HTTP cleartext aktif khusus pada build `debug` melalui `app/src/debug/AndroidManifest.xml`.)*

---

## 4. Setup Koneksi HP Android Fisik (Wi-Fi)

1. Cek IPv4 lokal laptop melalui CMD/PowerShell:
   ```powershell
   ipconfig
   ```
2. Pastikan **laptop dan HP berada di jaringan Wi-Fi yang sama**.
3. Pastikan **Windows Firewall** mengizinkan koneksi masuk pada port **`3000`**.
4. Ubah alamat API pada flavor `device` di `loopy-frontend/app/build.gradle.kts` menjadi `http://<IPV4_LAPTOP>:3000/api/v1/`:
   - Saat ini flavor `device` masih menggunakan alamat IP laptop pengembang (`192.168.1.8`), yang **bukan** alamat universal. Jika Anda menggunakan laptop atau jaringan Wi-Fi berbeda, sesuaikan IP tersebut dengan IPv4 laptop Anda masing-masing.
   - Emulator tetap menggunakan `http://10.0.2.2:3000/api/v1/`.
   - *(Catatan: `DEVICE_API_BASE_URL` dari `local.properties` belum diimplementasikan di `build.gradle.kts`, sehingga perubahan IP dilakukan langsung pada flavor `device` di `app/build.gradle.kts`.)*
5. Pilih Build Variant **`deviceDebug`** dan jalankan aplikasi.

---

## 5. Troubleshooting

- **Backend gagal terhubung ke Supabase**: Periksa `DATABASE_URL` di `loopy-backend/.env` dan pastikan project Supabase aktif.
- **Emulator tidak dapat mengakses backend**: Pastikan `npm run start:dev` sedang berjalan di port `3000` dan Build Variant yang dipilih adalah **`emulatorDebug`** (`10.0.2.2:3000`).
- **HP fisik tidak dapat mengakses backend**: Pastikan Wi-Fi sama, IPv4 laptop sesuai, port `3000` diizinkan Windows Firewall, dan Build Variant adalah **`deviceDebug`**.
- **Peta tidak muncul**: Periksa `MAPTILER_API_KEY` di `loopy-frontend/local.properties`.
- **Masalah Gradle / JDK**: Pastikan Android Studio / Gradle menggunakan **JDK 17+** (sesuai kebutuhan Gradle `9.4.1`).

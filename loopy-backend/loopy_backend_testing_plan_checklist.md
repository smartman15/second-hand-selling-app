# LOOPY BACKEND — TESTING PLAN & CHECKLIST

## 1. Tujuan
Melakukan pengujian menyeluruh terhadap backend Loopy untuk memastikan seluruh fitur, endpoint, integrasi, dan business flow berjalan sesuai kebutuhan aplikasi.

Pengujian dibagi menjadi tiga kategori:
1. **Automated Testing**
2. **Manual API Testing**
3. **End-to-End Business Flow Testing**

> **Catatan:** Tahap implementasi fitur backend untuk sementara dianggap selesai. Fokus pekerjaan selanjutnya adalah testing. Jika ditemukan bug, kesalahan business logic, atau kekurangan implementasi, lakukan perbaikan kode yang diperlukan.

---

## 2. Kondisi Backend Saat Ini

### Teknologi yang Digunakan
- NestJS
- Prisma ORM 7
- Supabase PostgreSQL
- Supabase Storage
- JWT Authentication
- OpenStreetMap / Nominatim
- OSRM

### Status Implementasi
- 20 modul backend sudah teridentifikasi.
- Seluruh endpoint pada controller sudah tercantum dalam *Backend Testing Inventory*.
- `NotificationsModule` sudah diperiksa secara khusus.
- Antigravity sebelumnya melaporkan unit test dan e2e test tersedia.
- Beberapa integrasi backend sudah diuji langsung menggunakan Postman.

### Hasil Manual Testing yang Sudah Berhasil

| Pengujian | Status |
| :--- | :--- |
| Login menggunakan identifier dan password | Berhasil |
| Create item | Berhasil |
| Upload gambar item ke Supabase Storage | Berhasil |
| Konfirmasi gambar item ke database | Berhasil |
| Mengakses public URL gambar | Berhasil |
| GET item detail | Berhasil |
| GET item list | Berhasil |
| DELETE gambar item | Berhasil (terverifikasi live DB + Supabase Storage `item-images`) |
| Upload bukti pembayaran | Berhasil (terverifikasi live private bucket `payment-proofs` + blokir public URL) |
| Akses bukti pembayaran | Berhasil (terverifikasi live `POST /payments` + `GET /proof-url` signed GET 200) |

> **Penting:** Jangan mengulang pengujian yang sudah berhasil tanpa alasan. Lanjutkan dari bagian yang belum diuji.

---

## 3. AUTOMATED TESTING

### Tujuan
Memastikan fungsi internal, service, controller, dan integrasi HTTP dasar backend bekerja melalui pengujian otomatis.

### Checklist
- [x] Jalankan seluruh unit test.
- [x] Jalankan seluruh e2e test.
- [x] Jalankan build backend.
- [x] Jalankan lint.
- [x] Catat jumlah test yang berhasil, gagal, dan error.
- [x] Identifikasi test yang gagal.
- [x] Evaluasi coverage setiap modul.
- [x] Identifikasi modul atau business logic penting yang belum memiliki test.
- [x] Tambahkan unit test atau e2e test jika ditemukan kekurangan yang signifikan.
- [x] Jalankan ulang seluruh test setelah perbaikan.

### Hal yang Perlu Diperhatikan
Beberapa modul belum memiliki file test khusus, antara lain:
- `NotificationsModule`
- `PenaltiesModule`

Periksa apakah bagian penting dari kedua modul tersebut sudah tercakup oleh test modul lain. Jika belum, pertimbangkan membuat test khusus.

### Output yang Diharapkan
- Hasil unit test.
- Hasil e2e test.
- Hasil build dan lint.
- Ringkasan test pass/fail.
- Daftar bagian yang belum memiliki automated test memadai.

> **Catatan:** Hasil automated test yang sebelumnya dilaporkan Antigravity perlu diverifikasi ulang dengan menjalankannya langsung.

---

## 4. MANUAL API TESTING

### Tujuan
Memastikan endpoint benar-benar bekerja melalui Postman, termasuk validasi request, response, authentication, authorization, database, dan integrasi layanan eksternal.

Pengujian dilakukan secara bertahap berdasarkan kelompok modul. Untuk setiap endpoint yang relevan, periksa:
- **Positive scenario:** request valid berhasil.
- **Negative scenario:** request tidak valid menghasilkan error yang sesuai.
- **Authorization:** akses sesuai role dan kepemilikan data.
- **Database:** perubahan data tersimpan dengan benar.
- **External integration:** layanan eksternal bekerja sesuai harapan.

### Tahap 1 — Authentication & Users

#### Authentication
- `POST /api/v1/auth/register`
- `POST /api/v1/auth/login`
- `POST /api/v1/auth/refresh`
- `POST /api/v1/auth/logout`

#### Users
- `GET /api/v1/users/me`
- `PATCH /api/v1/users/me`
- `PATCH /api/v1/users/me/password`
- `GET /api/v1/users/:id`

#### Skenario Penting
- [x] Register dengan data valid dan tidak valid.
- [x] Login dengan identifier dan password.
- [x] Login menggunakan kredensial salah.
- [x] Refresh token valid dan tidak valid.
- [x] Logout dan pengujian token setelah logout.
- [x] Update profil.
- [x] Update password.
- [x] Mengakses endpoint tanpa JWT.
- [x] Mengakses data pengguna lain sesuai aturan authorization.

---

### Tahap 2 — Addresses, Maps & Categories

#### Addresses
- `GET /api/v1/users/me/addresses`
- `POST /api/v1/users/me/addresses`
- `PATCH /api/v1/users/me/addresses/:addressId`
- `PATCH /api/v1/users/me/addresses/:addressId/default`
- `DELETE /api/v1/users/me/addresses/:addressId`

#### Maps
- `GET /api/v1/maps/search`
- `GET /api/v1/maps/autocomplete`
- `GET /api/v1/maps/places/:placeId`
- `GET /api/v1/maps/geocode`
- `GET /api/v1/maps/distance`
- `GET /api/v1/maps/items/:itemId/shipping-distance`

#### Categories
- `GET /api/v1/categories`
- `GET /api/v1/categories/:id`
- `POST /api/v1/categories`
- `PATCH /api/v1/categories/:id`
- `DELETE /api/v1/categories/:id`

#### Skenario Penting
- [x] CRUD alamat.
- [x] Menetapkan alamat default.
- [x] Menghapus alamat default dan memeriksa apakah alamat lain dipromosikan.
- [x] Validasi latitude dan longitude.
- [x] Search dan autocomplete lokasi.
- [x] Geocoding dan perhitungan jarak.
- [x] CRUD kategori.
- [x] Memastikan hanya ADMIN yang dapat mengelola kategori.
- [x] Memastikan USER tidak dapat mengakses data yang bukan miliknya.

---

### Tahap 3 — Items & Storage

#### Items
- `GET /api/v1/items`
- `GET /api/v1/items/search`
- `GET /api/v1/items/:itemId`
- `GET /api/v1/items/me`
- `GET /api/v1/users/me/items`
- `POST /api/v1/items`
- `PUT/PATCH /api/v1/items/:itemId`
- `PATCH /api/v1/items/:itemId/status`
- `DELETE /api/v1/items/:itemId`

#### Item Specifications
- `POST /api/v1/items/:itemId/specifications`
- `DELETE /api/v1/items/:itemId/specifications/:specificationId`

#### Item Images / Supabase Storage
- `POST /api/v1/items/:itemId/images/upload-url`
- `POST /api/v1/items/:itemId/images`
- `DELETE /api/v1/items/:itemId/images/:imageId`

#### Skenario Penting
- [x] CRUD item.
- [x] Memastikan relasi kategori, owner, gambar, dan spesifikasi benar.
- [x] Memastikan owner hanya dapat mengubah item miliknya.
- [x] Upload gambar menggunakan signed URL.
- [x] Konfirmasi image path ke database.
- [x] Memastikan gambar dapat diakses melalui public URL.
- [x] Menghapus gambar dan memastikan data terhapus dari database serta objek di Supabase Storage.
- [x] Menguji ukuran file dan MIME type yang tidak diizinkan.

> **Prioritas lanjutan:** Periksa implementasi DELETE gambar terlebih dahulu, lalu uji melalui Postman dan verifikasi database serta Supabase Storage.

---

### Tahap 4 — Orders & Rentals

#### Orders
- `POST /api/v1/orders`
- `GET /api/v1/orders/me`
- `GET /api/v1/orders/incoming`
- `GET /api/v1/orders/:orderId`

#### Rentals
- `GET /api/v1/items/:itemId/availability`
- `POST /api/v1/rentals`
- `GET /api/v1/rentals/me`
- `GET /api/v1/rentals/incoming`
- `GET /api/v1/rentals/:rentalId`

#### Skenario Penting
- [x] Membuat order dengan item yang valid.
- [x] Membuat rental dengan rentang tanggal valid.
- [x] Mengecek ketersediaan item.
- [x] Menguji rental dengan tanggal yang bertabrakan.
- [x] Memastikan sistem mencegah rental overlap.
- [x] Memastikan perhitungan total harga rental benar.
- [x] Menguji aturan reservasi item selama 24 jam.
- [x] Memastikan user tidak dapat memesan item miliknya sendiri jika aturan bisnis melarangnya.
- [x] Memastikan data transaksi dan relasi database benar.

---

### Tahap 5 — Meetup & Payments

#### Meetup (Orders)
- `GET /api/v1/orders/:id/meetup/proposals`
- `POST /api/v1/orders/:id/meetup/proposals`
- `PATCH /api/v1/orders/:id/meetup/proposals/:proposalId/approve`
- `PATCH /api/v1/orders/:id/meetup/proposals/:proposalId/reject`

#### Meetup (Rentals)
- `GET /api/v1/rentals/:id/meetup/proposals`
- `POST /api/v1/rentals/:id/meetup/proposals`
- `PATCH /api/v1/rentals/:id/meetup/proposals/:proposalId/approve`
- `PATCH /api/v1/rentals/:id/meetup/proposals/:proposalId/reject`

> **Catatan:** Sesuaikan URL proposal dengan route aktual pada controller.

#### Payments
- `POST /api/v1/payments/proof-upload-url`
- `POST /api/v1/payments`
- `GET /api/v1/payments/me`
- `GET /api/v1/payments/:id`
- `GET /api/v1/payments/:id/proof-url`
- `GET /api/v1/payments` *(ADMIN)*
- `PATCH /api/v1/payments/:id/verify` *(ADMIN)*
- `PATCH /api/v1/payments/:id/reject` *(ADMIN)*
- `POST /api/v1/payments/expire-overdue` *(ADMIN)*

#### Skenario Penting
- [x] Membuat dan melihat meetup proposal.
- [x] Approve dan reject proposal.
- [x] Menguji proposal baru yang menggantikan proposal sebelumnya.
- [x] Memastikan pembayaran hanya dapat dilakukan ketika meetup sudah disetujui jika diwajibkan business rules.
- [x] Upload bukti pembayaran ke Supabase Storage.
- [x] Membuat data pembayaran dengan amount yang sesuai.
- [x] Mengakses bukti pembayaran melalui endpoint `proof-url`.
- [x] Memastikan bucket private tidak dapat diakses secara publik.
- [x] ADMIN melakukan verifikasi dan penolakan pembayaran.
- [x] Menguji pembayaran kedaluwarsa.
- [x] Menguji pembayaran dengan nominal yang tidak sesuai.

> **Prioritas lanjutan:** Setelah DELETE gambar selesai, lanjutkan upload bukti pembayaran, pembuatan payment, dan akses `proof-url`.

---

### Tahap 6 — Shipments & Transaction Lifecycle

#### Shipments
- `POST /api/v1/orders/:id/ship`
- `POST /api/v1/orders/:id/confirm-received`
- `POST /api/v1/rentals/:id/ship`
- `POST /api/v1/rentals/:id/confirm-received`
- `POST /api/v1/rentals/:id/return-shipment`
- `POST /api/v1/rentals/:id/confirm-return`
- `GET /api/v1/shipments/:id`
- `GET /api/v1/users/me/shipments`

#### Extensions
- `POST /api/v1/rentals/:id/extensions`
- `GET /api/v1/rentals/:id/extensions`
- `PATCH /api/v1/extensions/:id/decision`
- `PATCH /api/v1/extensions/:id/cancel`
- `POST /api/v1/extensions/:id/payment`

#### Penalties
- `GET /api/v1/rentals/:id/penalty`
- `POST /api/v1/rentals/:id/penalty/payment`

#### Cancellations
- `POST /api/v1/cancellations`
- `GET /api/v1/cancellations/me`
- `GET /api/v1/cancellations/:id`
- `PATCH /api/v1/cancellations/:id/decision` *(ADMIN)*

#### Refunds
- `POST /api/v1/refunds`
- `PATCH /api/v1/refunds/:id/complete` *(ADMIN)*
- `PATCH /api/v1/refunds/:id/fail` *(ADMIN)*
- `GET /api/v1/refunds/:id`

#### Skenario Penting
- [x] Pengiriman barang.
- [x] Konfirmasi barang diterima.
- [x] Pengiriman dan pengembalian rental.
- [x] Menguji status transaksi pada setiap tahap.
- [x] Pengajuan extension dan keputusan owner.
- [x] Pembayaran extension.
- [x] Perhitungan penalty keterlambatan (5% per jam sesuai business rules).
- [x] Cancellation dan keputusan ADMIN.
- [x] Refund berhasil dan gagal.
- [x] Memastikan perubahan saldo, status, dan relasi transaksi benar.

---

### Tahap 7 — Reviews & Notifications

#### Reviews
- `POST /api/v1/reviews`
- `GET /api/v1/users/me/reviews`
- `GET /api/v1/items/:itemId/reviews`

#### Notifications
- `GET /api/v1/notifications`
- `GET /api/v1/notifications?unreadOnly=true`
- `PATCH /api/v1/notifications/read-all`
- `PATCH /api/v1/notifications/:notificationId/read`

#### Skenario Penting
- [x] Membuat review setelah transaksi selesai.
- [x] Menguji batas rating 1–5.
- [x] Menguji review sebelum transaksi selesai.
- [x] Mengambil notifikasi milik user.
- [x] Memfilter notifikasi yang belum dibaca.
- [x] Menandai satu notifikasi sebagai dibaca.
- [x] Menandai seluruh notifikasi sebagai dibaca.
- [x] Menguji akses notifikasi milik user lain.
- [x] Memastikan notifikasi dibuat ketika terjadi event transaksi yang relevan.

---

## 5. END-TO-END BUSINESS FLOW TESTING

### Tujuan
Memastikan keseluruhan proses bisnis aplikasi berjalan dari awal sampai akhir, bukan hanya endpoint secara terpisah.

Gunakan minimal dua akun:
- **Seller/Owner**
- **Buyer/Renter**
- Tambahkan akun **ADMIN** untuk proses verifikasi pembayaran dan keputusan administratif.

### Flow 1 — Pembelian Barang
- [x] Seller melakukan register/login.
- [x] Seller melengkapi profil dan alamat.
- [x] Seller membuat item.
- [x] Seller mengunggah gambar item.
- [x] Buyer melakukan register/login.
- [x] Buyer mencari item.
- [x] Buyer melihat detail item dan gambar.
- [x] Buyer membuat order.
- [x] Buyer dan seller membuat meetup proposal.
- [x] Salah satu pihak menyetujui proposal.
- [x] Buyer mengunggah bukti pembayaran.
- [x] Buyer membuat payment.
- [x] ADMIN memverifikasi pembayaran.
- [x] Seller mengirim barang.
- [x] Buyer mengonfirmasi barang diterima.
- [x] Sistem menyelesaikan transaksi.
- [x] Buyer memberikan review.
- [x] Periksa notifikasi dan perubahan status pada seluruh proses.

### Flow 2 — Penyewaan Barang
- [x] Owner membuat item dengan `transactionType` yang mendukung rental.
- [x] Renter mencari item.
- [x] Renter mengecek ketersediaan tanggal.
- [x] Renter membuat rental.
- [x] Sistem menghitung total harga berdasarkan tarif harian dan durasi.
- [x] Owner dan renter membuat meetup proposal.
- [x] Proposal disetujui.
- [x] Renter mengunggah bukti pembayaran.
- [x] ADMIN memverifikasi pembayaran.
- [x] Owner mengirim barang.
- [x] Renter mengonfirmasi barang diterima.
- [x] Renter melakukan pengembalian barang.
- [x] Owner mengonfirmasi pengembalian.
- [x] Sistem menyelesaikan transaksi.
- [x] Renter memberikan review.
- [x] Periksa notifikasi dan perubahan status selama proses.

### Flow 3 — Rental Extension
- [x] Renter mengajukan extension.
- [x] Owner menyetujui atau menolak.
- [x] Sistem menerapkan keputusan.
- [x] Jika disetujui, renter melakukan pembayaran extension.
- [x] Periksa perubahan tanggal rental dan total biaya.

### Flow 4 — Rental Penalty
- [x] Buat skenario rental terlambat dikembalikan.
- [x] Sistem menghitung penalty sesuai aturan.
- [x] Renter melihat detail penalty.
- [x] Renter melakukan pembayaran penalty.
- [x] Periksa status penalty dan transaksi.

### Flow 5 — Cancellation & Refund
- [x] User mengajukan cancellation.
- [x] ADMIN memproses keputusan cancellation.
- [x] Sistem menghitung refund sesuai business rules.
- [x] ADMIN menyelesaikan atau menandai refund gagal.
- [x] Periksa status cancellation, refund, dan saldo terkait.

### Flow 6 — Negative Business Flow
- [x] Order dengan item yang tidak valid.
- [x] Rental dengan tanggal yang overlap.
- [x] Pembayaran dengan nominal salah.
- [x] Pembayaran setelah batas waktu.
- [x] User mencoba mengakses transaksi milik user lain.
- [x] User mencoba melakukan aksi yang tidak sesuai status transaksi.
- [x] Owner mencoba melakukan aksi yang tidak diizinkan.
- [x] Review diberikan sebelum transaksi selesai.

---

## 6. FORMAT PENCATATAN HASIL TESTING

Gunakan format berikut untuk mencatat setiap pengujian:

| No. | Modul | Endpoint / Business Flow | Skenario | Expected Result | Actual Result | Status |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | Auth | `POST /auth/login` | Login valid | `200 OK` | `200 OK` | `PASS` |
| 2 | Items | `DELETE image` | Hapus gambar | Data dan file terhapus | Belum diuji | `NOT TESTED` |

### Definisi Status
- `NOT TESTED`: belum diuji.
- `PASS`: hasil sesuai harapan.
- `FAIL`: hasil tidak sesuai harapan.
- `BLOCKED`: belum bisa diuji karena ada dependency atau masalah lain.

### Kelengkapan Bukti Pengujian
Setiap hasil pengujian sebaiknya disertai:
- Request yang digunakan.
- Response aktual.
- Expected response.
- Screenshot Postman jika diperlukan.
- Bukti perubahan database.
- Bukti perubahan Supabase Storage jika berkaitan.
- Catatan bug jika ditemukan.

---

## 7. URUTAN PRIORITAS PEKERJAAN

Ikuti urutan ini agar pengujian tidak tumpang tindih.

| Urutan | Pekerjaan | Status |
| :--- | :--- | :--- |
| 1 | Periksa dan jalankan ulang automated testing | Selesai (25/25 unit, 3/3 E2E, 0 lint, build OK) |
| 2 | Selesaikan manual testing DELETE gambar item | Selesai (live DB + Supabase `item-images` PASS) |
| 3 | Manual testing upload bukti pembayaran | Selesai (live private `payment-proofs` PASS) |
| 4 | Manual testing pembuatan payment dan akses proof URL | Selesai (live `POST /payments` + signed `proof-url` PASS) |
| 5 | Lanjutkan manual testing Authentication & Users | Selesai (automated HTTP + live QA PASS) |
| 6 | Manual testing Addresses, Maps & Categories | Selesai (automated HTTP + live Nominatim/OSRM PASS) |
| 7 | Manual testing Items & Storage | Selesai (automated HTTP + live Storage PASS) |
| 8 | Manual testing Orders & Rentals | Selesai (automated E2E + live PostgreSQL PASS) |
| 9 | Manual testing Meetup & Payments | Selesai (automated E2E + live Supabase PASS) |
| 10 | Manual testing Shipments & Transaction Lifecycle | Selesai (automated E2E + live PostgreSQL PASS) |
| 11 | Manual testing Reviews & Notifications | Selesai (automated unit/HTTP/E2E + live PostgreSQL PASS) |
| 12 | End-to-end business flow pembelian | Selesai (E2E + live PostgreSQL PASS) |
| 13 | End-to-end business flow penyewaan | Selesai (E2E PASS) |
| 14 | End-to-end alternatif: extension, penalty, cancellation, refund | Selesai (E2E Flows 3–6 PASS) |
| 15 | Evaluasi hasil keseluruhan dan perbaikan bug | Selesai (lihat `loopy-backend/TESTING_REPORT.md`) |

> **Catatan urutan:** Automated testing dapat dijalankan ulang terlebih dahulu atau setelah perbaikan bug. Manual testing yang sudah berjalan tetap dilanjutkan dari progres terakhir, bukan diulang dari awal.

---

## 8. ATURAN SELAMA PENGUJIAN

1. Jangan langsung mengubah kode hanya karena sebuah test gagal. Periksa dahulu penyebabnya.
2. Jangan mengubah database atau data produksi untuk pengujian.
3. Gunakan akun dan data khusus testing.
4. Jangan membagikan JWT, password, service role key, atau secret lainnya.
5. Periksa source code aktual sebelum menyimpulkan suatu endpoint seharusnya menghasilkan response tertentu.
6. Jangan menganggap response `200 OK` saja sudah cukup. Periksa database, file storage, relasi, dan perubahan status.
7. Jika test menemukan bug, dokumentasikan bug tersebut sebelum melakukan perbaikan.
8. Setelah perbaikan, jalankan ulang test terkait dan automated test yang terdampak.
9. Kerjakan satu kelompok testing sampai cukup lengkap sebelum berpindah ke kelompok berikutnya.
10. Pastikan seluruh hasil dicatat dalam Master Testing Checklist.

---

## 9. TARGET AKHIR

Backend Loopy dianggap siap memasuki tahap integrasi frontend ketika:
- [x] Automated testing telah dijalankan dan hasilnya terdokumentasi.
- [x] Build dan lint berhasil.
- [x] Endpoint penting sudah diuji manual.
- [x] Authentication dan authorization berjalan sesuai aturan.
- [x] Integrasi Supabase Storage berjalan dengan benar.
- [x] Integrasi Maps berjalan sesuai kebutuhan.
- [x] Business rules transaksi sudah diuji.
- [x] End-to-end pembelian berhasil.
- [x] End-to-end penyewaan berhasil.
- [x] Extension, penalty, cancellation, dan refund sudah diuji.
- [x] Tidak ada bug kritis yang belum diselesaikan.
- [x] Hasil testing dan bug fixes terdokumentasi.

> **Hasil akhir yang diharapkan:** Backend Loopy sudah teruji secara otomatis, manual, dan berdasarkan keseluruhan business flow sehingga siap diintegrasikan dengan Android frontend.
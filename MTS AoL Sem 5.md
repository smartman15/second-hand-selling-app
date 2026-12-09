**Kelompok 5 :** 

1. Irene Nathania Rimawanti- 2802536801  
2. Michelle Juvencia Thanggestyo \- 2802545932  
3. Keira Najmi Nazeeya \- 2802545623  
4. Khayri Ramzy Rudiyana \- 2802568091  
5. Syakira Putri Zahara \- 2802493374

---

1. **Target User**  
   1. Owner Barang / Seller  
      1. Pemilik barang yang masih layak pakai tetapi jarang digunakan  
      2. Orang yang ingin mendapatkan penghasilan tambahan dari barang yang dimiliki  
   2.  Buyer / Renter  
      1. Orang yang membutuhkan barang dengan harga lebih terjangkau  
      2. Orang yang hanya membutuhkan barang untuk jangka waktu tertentu  
      3. Mahasiswa atau anak kos dengan kebutuhan barang yang terbatas dan budget terbatas

2. **User persona**

**Link canva** : [https\://canva.link/xt5y1olopbet7dl](https://canva.link/xt5y1olopbet7dl)

3. **Wireframe**

   

Tab 2 : 

1. Tech Stack  
2. Business Flow  
3. Business Process

---

**Tech Stack** 

* Frontend : Kotlin   
* Backend : Nest JS  
* Database : Supabase

**Alur Aplikasi**  
***Business Flow*** menjelaskan alur besar aktivitas pengguna dari awal sampai akhir.  
4 business flow utama : 

1. **Flow 1 — Menjelajahi dan Mencari Barang**  
   Pengguna membuka aplikasi → mencari atau memfilter barang → memilih barang → melihat detail barang → memutuskan untuk membeli atau menyewa.  
2. **Flow 2 — Membeli Barang**  
   Memilih barang → mengisi informasi pesanan → checkout → pembayaran → penjual menyiapkan dan menyerahkan barang → pembeli menerima barang → transaksi selesai → memberikan review.  
3. **Flow 3 — Menyewa Barang**  
   Memilih barang → menentukan periode sewa → sistem memeriksa ketersediaan → checkout → pembayaran → barang diserahkan → masa sewa berjalan → barang dikembalikan → transaksi selesai → memberikan review.  
4. **Flow 4 — Menjual atau Menyewakan Barang**  
   Pemilik menambahkan barang → mengisi informasi dan harga → menentukan jenis transaksi → memublikasikan barang → mengelola pesanan masuk → menyiapkan dan menyerahkan barang → menyelesaikan transaksi atau menangani pengembalian barang sewaan.  
   

***Business Process*** menjelaskan proses spesifik di dalam alur tersebut, termasuk langkah-langkah dan aturan yang berlaku.  
9 business process : 

1. ## **Proses Akun dan Pencarian Barang**

   1. ## **Registrasi dan Login**

      1. ## **Alur utama**

         1. ## Pengguna membuka aplikasi.

         2. ## Pengguna memilih registrasi atau login.

         3. ## Pengguna memasukkan data yang diperlukan.

         4. ## Sistem memvalidasi data.

         5. ## Jika data valid, sistem mengautentikasi pengguna dan memberikan akses ke akun.

      2. ## **Validasi dan kondisi alternatif**

         1. ## Jika pengguna melakukan registrasi, sistem memeriksa apakah username dan email belum digunakan.

         2. ## Jika pengguna melakukan login, sistem memeriksa kecocokan email/username dan password.

      3. ##  **Kondisi gagal dan pembatalan**

         1. ## Jika data registrasi tidak lengkap atau tidak valid, sistem menampilkan pesan kesalahan.

         2. ## Jika username atau email sudah digunakan, sistem meminta pengguna menggunakan data lain.

         3. ## Jika login gagal, sistem menampilkan pesan kesalahan dan meminta pengguna memasukkan kembali data.

         4. ## Pengguna dapat membatalkan proses registrasi atau login.

      4. ## **Hasil akhir**

         1. ## Pengguna berhasil masuk dan memperoleh akses ke fitur aplikasi.

         2. ## Jika proses gagal atau dibatalkan, pengguna tetap berada di halaman registrasi atau login.

            

   2. ## **Search dan Filter**

      1. ## **Alur utama**

         1. ## Pengguna membuka halaman marketplace.

         2. ## Pengguna memasukkan kata kunci pencarian.

         3. ## Sistem mencari barang yang sesuai.

         4. ## Sistem menampilkan hasil pencarian.

      2. ## **Validasi dan kondisi alternatif**

         1. ## Pengguna dapat menerapkan filter berdasarkan nama, kategori, harga, dan jenis transaksi (pembelian atau penyewaan).

         2. ## Sistem menampilkan barang berdasarkan kombinasi filter yang dipilih.

      3. ## **Kondisi gagal dan pembatalan**

         1. ## Jika tidak ditemukan barang yang sesuai, sistem menampilkan informasi bahwa barang tidak ditemukan.

         2. ## Jika pengguna menghapus filter, sistem menampilkan kembali barang berdasarkan pencarian tanpa filter.

      4. ##  **Hasil akhir**

         1. ## Sistem menampilkan daftar barang yang sesuai dengan kata kunci dan filter pengguna.

            

   3. ## **Melihat Detail Barang**

      1. ## **Alur utama**

         1. ## Pengguna memilih salah satu barang dari hasil pencarian.

         2. ## Sistem menampilkan halaman detail barang.

         3. ## Sistem menampilkan foto, nama, deskripsi, kondisi, harga jual, harga original, harga sewa, informasi pemilik, dan ketersediaan barang.

         4. ## Pengguna dapat memilih opsi pembelian atau penyewaan.

      2. ## **Validasi dan kondisi alternatif**

         1. ## Sistem menampilkan opsi transaksi berdasarkan jenis transaksi yang disediakan pemilik.

         2. ## Jika barang hanya tersedia untuk dijual, sistem hanya menampilkan opsi pembelian.

         3. ## Jika barang hanya tersedia untuk disewa, sistem hanya menampilkan opsi penyewaan.

      3. ## **Kondisi gagal dan pembatalan**

         1. ## Jika barang sudah tidak tersedia, sistem menampilkan informasi bahwa barang tidak dapat dipesan.

         2. ## Pengguna dapat kembali ke halaman marketplace.

      4. ## **Hasil akhir**

         1. ## Pengguna memperoleh informasi lengkap mengenai barang dan dapat melanjutkan ke proses pembelian atau penyewaan.

            

2. ## **Proses Penambahan dan Pengelolaan Barang**

   1. ##  **Menambahkan Barang**

      1. ## **Alur utama**

         1. ## Pemilik membuka fitur tambah barang.

         2. ## Pemilik memasukkan informasi barang, seperti foto, nama, deskripsi, kategori, dan kondisi barang.

         3. ## Pemilik memasukkan harga original barang.

         4. ## Sistem menghitung harga sewa berdasarkan persentase yang telah ditentukan.

         5. ## Pemilik menentukan harga jual jika barang juga ingin dijual.

         6. ## Sistem menampilkan informasi barang beserta harga yang telah ditentukan.

         7. ## Pemilik mengonfirmasi penambahan barang.

         8. ## Sistem menyimpan informasi dan menampilkan barang di marketplace.

      2. ## **Validasi dan kondisi alternatif**

         1. ## Pemilik dapat memilih jenis transaksi, yaitu pembelian, penyewaan, atau keduanya.

         2. ## Jika barang hanya dijual, pemilik perlu menentukan harga jual.

         3. ## Jika barang disewakan, sistem menghitung harga sewa berdasarkan harga original

         4. ## Jika barang dijual dan disewakan, sistem menyimpan kedua informasi harga.

      3. ## **Kondisi gagal dan pembatalan**

         1. ## Jika terdapat informasi wajib yang belum diisi, sistem meminta pemilik melengkapi data.

         2. ## Jika harga original tidak valid, sistem meminta pemilik memperbaiki nilai tersebut.

         3. ## Jika pemilik membatalkan proses, barang tidak disimpan atau ditampilkan di marketplace.

      4. ## **Hasil akhir**

         1. ## Barang berhasil ditambahkan dan ditampilkan di marketplace sesuai jenis transaksi yang dipilih.

   2. ## **Mengelola Barang**

      1. ## **Alur utama**

         1. ## Pemilik membuka daftar barang miliknya.

         2. ## Sistem menampilkan barang yang telah ditambahkan.

         3. ## Pemilik memilih barang yang ingin dikelola.

         4. ## Pemilik dapat memperbarui informasi barang atau mengubah status ketersediaannya.

         5. ## Sistem menyimpan perubahan.

      2. ## **Validasi dan kondisi alternatif**

         1. ## Sistem memeriksa apakah perubahan informasi diperbolehkan berdasarkan status transaksi barang.

         2. ## Barang yang sedang dalam proses penyewaan tidak boleh ditawarkan kepada penyewa lain pada periode yang bertabrakan.

      3. ## **Kondisi gagal dan pembatalan**

         1. ## Jika perubahan tidak valid, sistem menampilkan pesan kesalahan.

         2. ## Jika barang sedang terikat transaksi aktif, sistem membatasi perubahan tertentu yang dapat mengganggu transaksi.

         3. ## Pemilik dapat membatalkan perubahan sebelum menyimpan.

      4. ## **Hasil akhir**

         1. ## Informasi dan status barang berhasil diperbarui atau tetap menggunakan informasi sebelumnya jika perubahan dibatalkan.

            

3. ## **Proses Pembelian Barang**

   1. ## **Melakukan Pembelian**

      1. ## **Alur utama**

         1. ## Pengguna memilih barang yang ingin dibeli.

         2. ## Pengguna memilih opsi pembelian.

         3. ## Pengguna memasukkan informasi pengiriman.

         4. ## Sistem memeriksa ketersediaan barang.

         5. ## Sistem menghitung total pembayaran.

         6. ## Sistem membuat pesanan dengan status Menunggu Pembayaran.

         7. ## Sistem menahan barang selama 24 jam.

         8. ## Pengguna melakukan pembayaran.

         9. ## Setelah pembayaran berhasil, sistem mengubah status pesanan menjadi Diproses.

         10. ## Sistem mengirimkan notifikasi pesanan baru kepada pemilik.

         11. ## Pemilik mempersiapkan barang untuk dikirim.

      2. ## **Validasi dan kondisi alternatif**

         1. ## Sistem memastikan barang masih tersedia.

         2. ## Sistem memastikan informasi pengiriman lengkap.

         3. ## Jika barang tersedia, pengguna dapat melanjutkan checkout.

      3. ## **Kondisi gagal dan pembatalan**

         1. ## Jika barang tidak tersedia, sistem menolak pembuatan pesanan.

         2. ## Jika pembayaran tidak diselesaikan dalam 24 jam, sistem membatalkan pesanan dan melepaskan penahanan barang.

         3. ## Jika pembayaran gagal, pengguna dapat mencoba kembali selama batas waktu belum berakhir.

      4. ## **Hasil akhir**

         1. ## Pesanan berhasil dibayar dan diteruskan ke proses pengiriman tanpa memerlukan persetujuan pemilik.

            

4. ## **Proses Penyewaan Barang**

   1. ## **Melakukan Penyewaan**

      1. ## **Alur utama**

         1. ## Pengguna memilih barang yang ingin disewa.

         2. ## Pengguna menentukan tanggal mulai dan selesai penyewaan.

         3. ## Sistem memeriksa ketersediaan barang berdasarkan periode yang dipilih.

         4. ## Sistem menghitung total biaya penyewaan.

         5. ## Pengguna memasukkan informasi pengiriman.

         6. ## Sistem membuat pesanan dengan status Menunggu Pembayaran.

         7. ## Sistem menahan barang dan jadwal penyewaan selama 24 jam.

         8. ## Pengguna melakukan pembayaran.

         9. ## Setelah pembayaran berhasil, sistem mengubah status pesanan menjadi Diproses.

         10. ## Sistem mengirimkan notifikasi kepada pemilik.

         11. ## Pemilik mempersiapkan barang untuk dikirim.

      2. ## **Validasi dan kondisi alternatif**

         1. ## Sistem memeriksa apakah tanggal penyewaan valid.

         2. ## Sistem memeriksa apakah terdapat jadwal penyewaan lain yang bertabrakan.

         3. ## Jika jadwal tersedia, pengguna dapat melanjutkan checkout.

      3. ## **Kondisi gagal dan pembatalan**

         1. ## Jika jadwal bertabrakan, sistem meminta pengguna memilih tanggal lain.

         2. ## Jika pembayaran tidak diselesaikan dalam 24 jam, sistem membatalkan pesanan dan melepaskan jadwal penyewaan.

         3. ## Jika pembayaran gagal, pengguna dapat mencoba kembali selama batas waktu belum berakhir.

      4. ## **Hasil akhir**

         1. ## Pesanan penyewaan berhasil dibayar dan diteruskan ke proses pengiriman tanpa memerlukan persetujuan pemilik.

            

5. ## **Proses Pembayaran**

   1. ## **Melakukan Pembayaran**

      1. ## **Alur utama**

         1. ## Sistem menampilkan tagihan berdasarkan total transaksi.

         2. ## Pengguna memilih metode pembayaran.

         3. ## Pengguna melakukan pembayaran.

         4. ## Sistem menerima informasi status pembayaran.

         5. ## Jika pembayaran berhasil, sistem mengubah status pesanan menjadi Dibayar.

         6. ## Sistem mengirimkan notifikasi kepada pengguna dan pemilik barang.

      2. ## **Validasi dan kondisi alternatif**

         1. ## Sistem memvalidasi nominal pembayaran.

         2. ## Jika pembayaran belum berhasil tetapi batas waktu 24 jam belum berakhir, pengguna dapat mencoba kembali.

         3. ## Sistem memeriksa apakah pembayaran diterima sebelum batas waktu berakhir.

      3. ## **Kondisi gagal dan pembatalan**

         1. ## Jika pembayaran gagal, sistem menampilkan informasi kegagalan.

         2. ## Jika pembayaran tidak diselesaikan hingga 24 jam, sistem membatalkan pesanan secara otomatis.

         3. ## Jika pembayaran diterima setelah pesanan kedaluwarsa, sistem harus menangani pembayaran tersebut sesuai mekanisme pengembalian dana dan tidak mengaktifkan kembali pesanan secara otomatis.

      4. ## **Hasil akhir**

         1. ## Jika pembayaran berhasil, pesanan berubah menjadi Dibayar dan dilanjutkan ke proses pengiriman.

         2. ## Jika pembayaran kadaluarsa, pesanan berubah menjadi Dibatalkan dan barang kembali tersedia.

            

6. ## **Proses Pengelolaan Pesanan dan Pengiriman**

   1. ## **Pemilik Menerima Informasi Pesanan**

      1. ## **Alur utama**

         1. ## Setelah pembayaran berhasil, sistem mengirimkan notifikasi kepada pemilik.

         2. ## Pemilik membuka notifikasi pesanan.

         3. ## Sistem menampilkan informasi pembeli atau penyewa, username, barang yang dipesan, jenis transaksi, dan alamat pengiriman.

         4. ## Pemilik mempersiapkan barang untuk dikirim. 

      2. ## **Validasi dan kondisi alternatif**

         1. ## Jika transaksi berupa pembelian, pemilik memproses pengiriman barang kepada pembeli.

         2. ## Jika transaksi berupa penyewaan, pemilik memproses pengiriman barang kepada penyewa.

      3. ## **Kondisi gagal dan pembatalan**

         1. ## Pemilik tidak memiliki opsi untuk menolak pesanan yang telah dibayar.

         2. ## Jika terdapat kendala pengiriman, sistem memperbarui status pengiriman berdasarkan informasi yang diterima.

      4. ## **Hasil akhir**

         1. ## Pemilik menerima informasi pesanan dan melanjutkan proses pengiriman.

            

   2. ## **Konfirmasi Penerimaan Barang**

      1. ## **Alur utama**

         1. ## Jasa pengiriman mengantarkan barang kepada pengguna.

         2. ## Pengguna menerima barang.

         3. ## Pengguna membuka detail pesanan.

         4. ## Pengguna menekan tombol Konfirmasi Penerimaan.

         5. ## Sistem memperbarui status pengiriman menjadi Diterima.

         6. ## Sistem melanjutkan transaksi sesuai jenisnya.

      2. ## **Validasi dan kondisi alternatif**

         1. ## Tombol konfirmasi hanya tersedia untuk pesanan yang sudah berstatus Dalam Pengiriman.

         2. ## Jika barang belum diterima, pengguna tidak melakukan konfirmasi.

      3. ## **Kondisi gagal dan pembatalan**

         1. ## Jika barang belum sampai, status pesanan tetap Dalam Pengiriman.

         2. ## Jika barang diterima tetapi tidak sesuai deskripsi, pengguna dapat mengajukan pembatalan atau refund sesuai ketentuan.

      4. ## **Hasil akhir**

         1. ## Status pengiriman berubah menjadi Diterima.

         2. ## Transaksi pembelian dilanjutkan ke penyelesaian transaksi.

         3. ## Transaksi penyewaan dilanjutkan ke masa penyewaan.

            

7. ## **Proses Pembatalan dan Pengembalian Dana**

   1. ## **Pengajuan Pembatalan**

      1. ## **Alur utama**

         1. ## Pengguna membuka detail pesanan.

         2. ## Pengguna memilih fitur pengajuan pembatalan.

         3. ## Sistem menampilkan daftar alasan pembatalan yang tersedia.

         4. ## Pengguna memilih alasan yang sesuai.

         5. ## Sistem memeriksa status pesanan dan alasan pembatalan.

         6. ## Sistem menentukan apakah pengajuan memenuhi ketentuan pembatalan.

         7. ## Jika disetujui, sistem membatalkan pesanan dan memproses refund apabila pengguna telah melakukan pembayaran.

      2. ## **Validasi dan kondisi alternatif**

         1. ## Jika pesanan belum dibayar, sistem membatalkan pesanan tanpa proses refund.

         2. ## Jika pesanan sudah dibayar, sistem memeriksa apakah alasan pembatalan memenuhi ketentuan refund.

         3. ## Jika alasan pembatalan memenuhi ketentuan, sistem melanjutkan proses refund.

         4. ## Jika alasan pembatalan tidak memenuhi ketentuan, pengajuan tidak dapat disetujui.

      3. ## **Kondisi gagal dan pembatalan**

         1. ## Jika pesanan tidak memenuhi syarat pembatalan, sistem menolak pengajuan dan menampilkan alasannya.

         2. ## Jika proses refund mengalami kendala, sistem mencatat status refund sebagai belum berhasil dan melakukan penanganan sesuai mekanisme aplikasi.

      4. ## **Hasil akhir**

         1. ## Pesanan berhasil dibatalkan jika pengajuan memenuhi ketentuan.

         2. ## Dana dikembalikan kepada pengguna jika transaksi telah dibayar dan memenuhi ketentuan refund.

   2. ## **Pemrosesan Refund**

      1. ## **Alur utama**

         1. ## Sistem menyetujui pengajuan refund.

         2. ## Sistem memeriksa lokasi penyimpanan dana transaksi.

         3. ## Sistem memproses pengembalian dana kepada pengguna.

         4. ## Sistem memperbarui status refund.

      2. ## **Validasi dan kondisi alternatif**

         1. ## Jika dana masih berada di sistem, sistem mengambil dana dari dana transaksi.

         2. ## Jika dana sudah diteruskan kepada pemilik, sistem memotong saldo pemilik yang tersimpan di aplikasi.

         3. ## Jika saldo pemilik mencukupi, sistem memproses refund secara otomatis.

      3. ## **Kondisi gagal dan pembatalan**

         1. ## Jika saldo pemilik tidak mencukupi, sistem mencatat kekurangan dana sebagai kewajiban pemilik.

         2. ## Jika proses transfer refund gagal, sistem mencatat kegagalan dan melakukan pemrosesan ulang sesuai mekanisme aplikasi.

      4. ## **Hasil akhir**

         1. ## Pengguna menerima pengembalian dana.

         2. ## Status refund berubah menjadi Berhasil setelah dana benar-benar berhasil dikembalikan.

            

8. ## **Proses Perpanjangan Masa Sewa**

   1. ## **Mengajukan Perpanjangan Sewa**

      1. ## **Alur utama**

         1. ## Penyewa membuka detail pesanan penyewaan.

         2. ## Penyewa memilih fitur perpanjangan masa sewa.

         3. ## Penyewa menentukan tambahan durasi atau tanggal pengembalian baru.

         4. ## Sistem memeriksa ketersediaan barang pada periode tambahan.

         5. ## Sistem mengirimkan permintaan perpanjangan kepada pemilik.

         6. ## Pemilik menerima notifikasi dan memeriksa permintaan.

         7. ## Pemilik menyetujui atau menolak permintaan.

         8. ## Sistem memproses keputusan pemilik.

      2. ## **Validasi dan kondisi alternatif**

         1. ## Jika pemilik menyetujui, sistem memperbarui masa sewa dan menghitung biaya tambahan.

         2. ## Jika pemilik menolak, masa sewa tetap menggunakan jadwal awal.

         3. ## Jika terdapat beberapa permintaan perpanjangan yang bertabrakan, pemilik menentukan permintaan yang dapat disetujui.

         4. ## Pemilik dapat menolak seluruh permintaan.

      3. ## **Kondisi gagal dan pembatalan**

         1. ## Jika tanggal tambahan bertabrakan dengan jadwal penyewaan lain, sistem tidak dapat memproses perpanjangan pada periode tersebut.

         2. ## Jika pemilik telah mengonfirmasi keputusan, keputusan tersebut tidak dapat diubah atau dibatalkan.

         3. ## Jika penyewa membatalkan permintaan sebelum keputusan pemilik diberikan, permintaan dapat dihentikan sesuai ketentuan aplikasi.

      4. ## **Hasil akhir**

         1. ## Jika disetujui, masa sewa diperpanjang dan penyewa wajib menyelesaikan pembayaran tambahan.

         2. ## Jika ditolak, masa sewa tetap mengikuti jadwal awal.

9. ## **Proses Pengembalian Barang, Denda, dan Kerusakan**

   1. ## **Pengembalian Barang**

      1. ## **Alur utama**

         1. ## Penyewa mengemas barang untuk dikembalikan.

         2. ## Penyewa mengirimkan barang kepada pemilik melalui jasa pengiriman.

         3. ## Sistem menerima informasi pengiriman pengembalian.

         4. ## Jasa pengiriman mengantarkan barang kepada pemilik.

         5. ## Pemilik menerima barang.

         6. ## Pemilik membuka detail transaksi.

         7. ## Pemilik menekan tombol Konfirmasi Pengembalian.

         8. ## Sistem memperbarui status pengembalian barang.

      2. ##  **Validasi dan kondisi alternatif**

         1. ## Tombol konfirmasi tersedia ketika status pengiriman menunjukkan barang telah sampai kepada pemilik.

         2. ## Jika barang masih dalam pengiriman, proses pengembalian belum dapat dikonfirmasi.

      3. ## **Kondisi gagal dan pembatalan**

         1. ## Jika barang belum diterima pemilik, status pengembalian tetap menunggu konfirmasi.

         2. ## Jika barang hilang selama pengiriman, sistem menangani kasus berdasarkan ketentuan tanggung jawab pengiriman.

      4. ## **Hasil akhir**

         1. ## Pengembalian barang dinyatakan selesai setelah pemilik melakukan konfirmasi dan seluruh kewajiban penyewaan telah dipenuhi.

   2. ## **Keterlambatan Pengembalian**

      1. ## **Alur utama**

         1. ## Sistem memeriksa batas waktu pengembalian barang.

         2. ## Sistem membandingkan waktu pengembalian dengan jadwal penyewaan.

         3. ## Jika terlambat, sistem menghitung jumlah jam keterlambatan.

         4. ## Sistem menghitung denda sebesar 5–10% dari harga sewa per jam sesuai ketentuan.

         5. ## Sistem menampilkan total denda kepada penyewa.

         6. ## Penyewa melakukan pembayaran denda.

         7. ## Setelah pembayaran berhasil, sistem memperbarui status kewajiban denda menjadi Lunas.

         8. ## Pemilik melakukan konfirmasi pengembalian barang setelah barang diterima.

      2. ## **Validasi dan kondisi alternatif**

         1. ## Jika barang dikembalikan tepat waktu, sistem tidak mengenakan denda.

         2. ## Jika terlambat, sistem menghitung denda berdasarkan jumlah jam keterlambatan.

         3. ## Jika penyewa terlambat lebih dari satu jam, sistem mengakumulasikan denda sesuai jumlah jam keterlambatan.

      3. ## **Kondisi gagal dan pembatalan**

         1. ## Jika pembayaran denda gagal, sistem mencatat kewajiban denda sebagai Belum Dibayar.

         2. ## Jika denda belum dibayar, proses penyelesaian pengembalian belum dapat dinyatakan selesai.

      4. ## **Hasil akhir**

         1. ## Pengembalian barang selesai setelah barang diterima, dikonfirmasi pemilik, dan kewajiban denda (jika ada) dilunasi.

10. ## **Proses Pemberian Rating dan Ulasan**

    1. ## **Memberikan Rating dan Ulasan**

       1. ## **Alur utama**

          1. ## Pengguna membuka riwayat transaksi.

          2. ## Pengguna memilih transaksi yang telah selesai.

          3. ## Pengguna memberikan rating dan menuliskan ulasan.

          4. ## Sistem menyimpan rating dan ulasan.

          5. ## Sistem menampilkan rating dan ulasan pada marketplace.

       2. ## **Validasi dan kondisi alternatif**

          1. ## Sistem memastikan transaksi telah memenuhi syarat untuk diberikan rating.

          2. ## Pengguna hanya dapat memberikan rating pada transaksi yang memenuhi ketentuan aplikasi.

       3. ## **Kondisi gagal dan pembatalan**

          1. ## Jika transaksi belum selesai, sistem tidak mengizinkan pemberian rating.

          2. ## Jika pengguna belum mengisi informasi wajib, sistem meminta pengguna melengkapinya.

          3. ## Pengguna dapat membatalkan pemberian rating sebelum mengirimkan ulasan.

       4. ## **Hasil akhir**

          1. ## Rating dan ulasan berhasil disimpan dan ditampilkan pada aplikasi.

    

Tab 2 : 

1. Architecture  
2. Database

---

**Architecture**  
backend : modular layered architecture in monolith  
frontend (supposed to) : mvvm krn cocok dengan monolith

**Database**

### **Users**

Stores user account information for registration and authentication.

| Attribute | Data Type | Description |
| :---: | :---: | :---: |
| user\_id | UUID (PK) | Unique user identifier |
| username | VARCHAR | User's username |
| email | VARCHAR | User's email address |
| password\_hash | VARCHAR | Hashed user password |
| name | VARCHAR | User's full name |
| date\_of\_birth | DATE | User's date of birth |
| created\_at | TIMESTAMP | Account creation date |

### **Addresses**

Stores user addresses used for delivery purposes.

| Attribute | Data Type | Description |
| :---: | :---: | :---: |
| address\_id | UUID (PK) | Unique address identifier |
| user\_id | UUID (FK) | References Users |
| address\_value | TEXT | Complete address in text format |
| latitude | DECIMAL | Location latitude |
| longitude | DECIMAL | Location longitude |
| place\_id | VARCHAR (nullable) | Google Maps Place ID |
| is\_default | BOOLEAN | Indicates the default address |

### **Categories**

Stores item categories used for marketplace classification and filtering.

| Attribute | Data Type | Description |
| :---: | :---: | :---: |
| category\_id | UUID (PK) | Unique category identifier |
| category\_name | VARCHAR | Category name |

### **Items**

Stores information about items listed by owners for sale, rental, or both.

| Attribute | Data Type | Description |
| :---: | :---: | :---: |
| item\_id | UUID (PK) | Unique item identifier |
| owner\_id | UUID (FK) | References Users |
| category\_id | UUID (FK) | References Categories |
| item\_name | VARCHAR | Item name |
| description | TEXT | Item description |
| condition | VARCHAR | Item condition |
| original\_price | DECIMAL | Original item price |
| selling\_price | DECIMAL | Selling price |
| rental\_price | DECIMAL | Rental price |
| transaction\_type | VARCHAR | SALE, RENT, or BOTH |
| item\_status | VARCHAR | Listing availability status |
| created\_at | TIMESTAMP | Item creation date |
| updated\_at | TIMESTAMP | Last update date |

### **Item\_Images**

Stores images associated with each item.

| Attribute | Data Type | Description |
| :---: | :---: | :---: |
| image\_id | UUID (PK) | Unique image identifier |
| item\_id | UUID (FK) | References Items |
| image\_url | TEXT | Item image location |

### **Specifications**

Stores additional specifications of each item.

| Attribute | Data Type | Description |
| :---: | :---: | :---: |
| spec\_id | UUID (PK) | Unique specification identifier |
| item\_id | UUID (FK) | References Items |
| spec\_name | VARCHAR | Specification name |
| spec\_value | TEXT | Specification value |

### **Orders**

Stores purchase transactions made by buyers.

| Attribute | Data Type | Description |
| :---: | :---: | :---: |
| order\_id | UUID (PK) | Unique order identifier |
| item\_id | UUID (FK) | References Items |
| buyer\_id | UUID (FK) | References Users |
| owner\_id | UUID (FK) | References Users |
| shipping\_address | TEXT | Delivery address snapshot |
| order\_price | DECIMAL | Item selling price |
| total\_payment | DECIMAL | Total purchase payment |
| order\_status | VARCHAR | Current order status |
| payment\_deadline | TIMESTAMP | Payment deadline (24 hours) |
| created\_at | TIMESTAMP | Order creation date |

### 

### **Rentals**

Stores rental transactions and rental period information.

| Attribute | Data Type | Description |
| :---: | :---: | :---: |
| rental\_id | UUID (PK) | Unique rental identifier |
| item\_id | UUID (FK) | References Items |
| renter\_id | UUID (FK) | References Users |
| owner\_id | UUID (FK) | References Users |
| start\_date | DATE | Rental start date |
| end\_date | DATE | Rental end date |
| rental\_price | DECIMAL | Rental price |
| total\_payment | DECIMAL | Total rental payment |
| shipping\_address | TEXT | Delivery address snapshot |
| rental\_status | VARCHAR | Current rental status |
| payment\_deadline | TIMESTAMP | Payment deadline (24 hours) |
| created\_at | TIMESTAMP | Rental creation date |

### 

### **Payments**

Stores payment information for purchases, rentals, rental extensions, and penalties.

| Attribute | Data Type | Description |
| :---: | :---: | :---: |
| `payment_id` (PK) | UUID | Unique identifier for each payment record. |
| `order_id` (FK) | UUID | Reference to the order associated with the payment, if it is for an item purchase. Can be NULL if not applicable. |
| `rental_id` (FK) | UUID | Reference to the rental transaction associated with the payment, if it is for an item rental. Can be NULL if not applicable. |
| `rental_extension_id` (FK) | UUID | Reference to the rental extension associated with the payment. Can be NULL if not applicable. |
| `penalty_id` (FK) | UUID | Reference to the penalty associated with the payment, if it is for a late return penalty. Can be NULL if not applicable. |
| `user_id` (FK) | UUID | Reference to the user who makes the payment. |
| `payment_method` | VARCHAR | Payment method used by the user, such as bank transfer or e-wallet. |
| `payment_amount` | DECIMAL | Total amount of money paid by the user. |
| `proof_url` | TEXT | URL or file path of the uploaded payment proof. Can be NULL if not required. |
| `payment_status` | VARCHAR | Current status of the payment, such as pending, verified, rejected, or failed. |
| `verified_by` (FK) | UUID | Reference to the admin or user who verifies the payment. Can be NULL if the payment has not been verified. |
| `verified_at` | TIMESTAMP | Date and time when the payment was verified. Can be NULL if the payment has not been verified. |
| `created_at` | TIMESTAMP | Date and time when the payment record was created. |

Each payment must be associated with exactly one transaction or payment obligation.

### 

### **Shipments**

Stores outgoing and return shipment information.

| Attribute | Data Type | Description |
| :---: | :---: | :---: |
| shipment\_id | UUID (PK) | Unique shipment identifier |
| order\_id | UUID (FK, nullable) | References Orders |
| rental\_id | UUID (FK, nullable) | References Rentals |
| shipment\_type | VARCHAR | OUTGOING or RETURN |
| tracking\_number | VARCHAR | Shipment tracking number |
| shipment\_status | VARCHAR | Current shipment status |
| shipped\_at | TIMESTAMP | Shipment date |
| delivered\_at | TIMESTAMP | Delivery date |

### 

### **Cancellation\_Requests**

Stores cancellation requests submitted by users.

| Attribute | Data Type | Description |
| :---: | :---: | :---: |
| cancellation\_id | UUID (PK) | Unique cancellation identifier |
| order\_id | UUID (FK, nullable) | References Orders |
| rental\_id | UUID (FK, nullable) | References Rentals |
| user\_id | UUID (FK) | References Users |
| cancellation\_reason | TEXT | Cancellation reason |
| request\_status | VARCHAR | Request status |
| created\_at | TIMESTAMP | Request creation date |

### 

### **Refunds**

Stores refund information and refund processing status.

| Attribute | Data Type | Description |
| :---: | :---: | :---: |
| refund\_id | UUID (PK) | Unique refund identifier |
| payment\_id | UUID (FK) | References Payments |
| cancellation\_id | UUID (FK) | References Cancellation\_Requests |
| refund\_amount | DECIMAL | Refund amount |
| refund\_status | VARCHAR | Refund status |
| refund\_details | JSONB | Refund processing details |
| processed\_at | TIMESTAMP | Refund processing date |

### 

### **Rental\_Extensions**

Stores rental extension requests submitted by renters.

| Attribute | Data Type | Description |
| :---: | :---: | :---: |
| extension\_id | UUID (PK) | Unique extension identifier |
| rental\_id | UUID (FK) | References Rentals |
| renter\_id | UUID (FK) | References Users |
| requested\_end\_date | DATE | Requested new rental end date |
| additional\_cost | DECIMAL | Additional rental cost |
| extension\_status | VARCHAR | PENDING, APPROVED, REJECTED, or CANCELLED |
| created\_at | TIMESTAMP | Request creation date |

### 

### **Penalties**

Stores late return penalties and their payment status.

| Attribute | Data Type | Description |
| :---: | :---: | :---: |
| penalty\_id | UUID (PK) | Unique penalty identifier |
| rental\_id | UUID (FK) | References Rentals |
| late\_hours | INTEGER | Number of late hours |
| penalty\_percentage | DECIMAL | Penalty percentage |
| penalty\_amount | DECIMAL | Total penalty amount |
| payment\_status | VARCHAR | PAID or UNPAID |
| paid\_at | TIMESTAMP | Penalty payment date |

### 

### **Reviews**

Stores ratings and reviews submitted by users after completed transactions.

| Attribute | Data Type | Description |
| :---: | :---: | :---: |
| review\_id | UUID (PK) | Unique review identifier |
| user\_id | UUID (FK) | References Users |
| order\_id | UUID (FK, nullable) | References Orders |
| rental\_id | UUID (FK, nullable) | References Rentals |
| rating | INTEGER | Rating value |
| review\_desc | TEXT | Review description |
| created\_at | TIMESTAMP | Review creation date |

### 

### **Notifications**

Stores notifications sent to users regarding transactions and application activities.

| Attribute | Data Type | Description |
| :---: | :---: | :---: |
| notification\_id | UUID (PK) | Unique notification identifier |
| user\_id | UUID (FK) | References Users |
| title | VARCHAR | Notification title |
| message | TEXT | Notification message |
| related\_transaction\_id | UUID | Related transaction identifier |
| is\_read | BOOLEAN | Notification read status |
| created\_at | TIMESTAMP | Notification creation date |

### 

### **Database Business Rules**

The database and backend must support the following business rules:

1. Each user can own multiple items and have multiple addresses.  
2. Each item belongs to one owner and one category.  
3. An item can be offered for sale, rental, or both.  
4. A rental transaction must contain a valid start date and end date.  
5. Rental periods must not overlap with other active or reserved rental periods for the same item.  
6. A purchase or rental order must be paid within 24 hours.  
7. Unpaid transactions must be cancelled automatically after the payment deadline.  
8. A review can only be submitted for an eligible completed transaction.  
9. A rental transaction can only be completed after the item is returned and any applicable penalty has been paid.

Note: The rental availability check and payment deadline must be implemented in the backend. Database constraints and transactions should be used where appropriate to maintain data consistency.

## **Module Design**

Modules are divided based on application features and business processes. Each module is responsible for handling specific business logic.

| No. | Module | Responsibilities | Business Process |
| :---: | :---: | :---: | :---: |
| 1 | Authentication Module | Handles user registration, login, and account validation | Process 1 |
| 2 | Marketplace Module | Handles item search, filtering, and item details | Process 1 |
| 3 | Item Management Module | Handles adding, updating, and managing listed items | Process 2 |
| 4 | Order Module | Handles purchase checkout and order management | Process 3 |
| 5 | Rental Module | Handles rental checkout, rental period validation, and availability checking | Process 4 |
| 6 | Payment Module | Handles payment processing, payment validation, and payment deadlines | Process 5 |
| 7 | Shipment Module | Handles outgoing shipments, delivery confirmation, and item returns | Processes 6 and 9 |
| 8 | Cancellation Module | Handles cancellation requests and cancellation eligibility validation | Process 7 |
| 9 | Refund Module | Handles refund processing and refund status updates | Process 7 |
| 10 | Rental Extension Module | Handles rental extension requests and owner decisions | Process 8 |
| 11 | Penalty Module | Handles late return calculations and penalty payments | Process 9 |
| 12 | Review Module | Handles user ratings and reviews | Process 10 |
| 13 | Notification Module | Handles notifications related to orders, payments, shipments, and rental extensions | Processes 3–9 |

### **Module Responsibilities**

**1\. Authentication Module**

* Register new users.  
* Validate username and email uniqueness.  
* Authenticate users during login.  
* Provide access to authenticated application features.

**2\. Marketplace Module**

* Display available items.  
* Search items using keywords.  
* Filter items by name, category, price, and transaction type.  
* Display item details, including images, descriptions, prices, owner information, and availability.

**3\. Item Management Module**

* Add new items.  
* Calculate rental prices based on the configured percentage.  
* Support SALE, RENT, and BOTH transaction types.  
* Update item information and availability status.  
* Prevent invalid modifications to items involved in active transactions.

**4\. Order Module**

* Create purchase orders.  
* Validate item availability.  
* Validate shipping information.  
* Calculate purchase totals.  
* Reserve items for 24 hours while awaiting payment.

**5\. Rental Module**

* Create rental transactions.  
* Validate rental start and end dates.  
* Check overlapping rental schedules.  
* Calculate rental costs.  
* Reserve rental schedules for 24 hours while awaiting payment.

**6\. Payment Module**

* Create payment records.  
* Validate payment amounts and statuses.  
* Process payment notifications from the payment provider.  
* Allow payment retries before the deadline.  
* Cancel unpaid transactions after 24 hours.

**7\. Shipment Module**

* Display order and shipment information.  
* Handle outgoing shipment information.  
* Confirm item receipt.  
* Handle return shipment information.  
* Confirm returned items.

**8\. Cancellation Module**

* Receive cancellation requests.  
* Validate cancellation reasons and transaction statuses.  
* Determine cancellation eligibility.  
* Cancel eligible unpaid or paid transactions.

**9\. Refund Module**

* Process approved refund requests.  
* Check the location of transaction funds.  
* Handle refunds from system-held funds or owner balances.  
* Update refund status after successful processing.

**10\. Rental Extension Module**

* Receive rental extension requests.  
* Check availability of the requested additional period.  
* Allow owners to approve or reject extension requests.  
* Calculate additional rental costs.  
* Update rental periods after approval.

**11\. Penalty Module**

* Calculate late return duration.  
* Calculate penalties based on the configured percentage of rental price per hour.  
* Display penalty amounts.  
* Record penalty payment status.  
* Prevent rental completion while penalties remain unpaid.

**12\. Review Module**

* Allow users to rate completed transactions.  
* Validate transaction eligibility.  
* Store ratings and written reviews.  
* Display reviews in the marketplace.

**13\. Notification Module**

* Notify owners about new paid orders and rentals.  
* Notify users about payment status changes.  
* Notify owners about rental extension requests.  
* Notify users about important transaction updates.

---

## **API Endpoint Design**

The application uses REST API endpoints with the `/api/v1` prefix. The Android frontend communicates with the Spring Boot backend using HTTP requests and JSON responses.

### **4.1 Authentication Module**

| Method | Endpoint | Function |
| :---: | :---: | :---: |
| POST | /api/v1/auth/register | Registers a new user |
| POST | /api/v1/auth/login | Authenticates a user |
| GET | /api/v1/users/me | Retrieves the authenticated user's profile |

### 

### **Marketplace Module**

| Method | Endpoint | Function |
| :---: | :---: | :---: |
| GET | /api/v1/items | Retrieves marketplace items |
| GET | /api/v1/items/search | Searches and filters items |
| GET | /api/v1/items/{itemId} | Retrieves item details |
| GET | /api/v1/categories | Retrieves available item categories |
| GET | /api/v1/items/{itemId}/reviews | Retrieves reviews for an item |

Search and filtering can use the following query parameters:

* name  
* category  
* minPrice  
* maxPrice  
* transactionType

### 

### **Item Management Module**

| Method | Endpoint | Function |
| :---: | :---: | :---: |
| POST | /api/v1/items | Adds a new item |
| GET | /api/v1/users/me/items | Retrieves items owned by the authenticated user |
| PUT | /api/v1/items/{itemId} | Updates item information |
| PATCH | /api/v1/items/{itemId}/status | Updates item availability status |
| DELETE | /api/v1/items/{itemId} | Deactivates or removes an item listing when permitted |

### 

### **Order Module**

| Method | Endpoint | Function |
| :---: | :---: | :---: |
| POST | /api/v1/orders | Creates a purchase order |
| GET | /api/v1/orders/{orderId} | Retrieves purchase order details |
| GET | /api/v1/orders/me | Retrieves the authenticated user's purchase history |

### 

### **Rental Module**

| Method | Endpoint | Function |
| :---: | :---: | :---: |
| GET | /api/v1/items/{itemId}/availability | Checks item availability for a selected rental period |
| POST | /api/v1/rentals | Creates a rental transaction |
| GET | /api/v1/rentals/{rentalId} | Retrieves rental details |
| GET | /api/v1/rentals/me | Retrieves the authenticated user's rental history |

### 

### **Payment Module**

| Method | Endpoint | Fungsi |
| :---: | :---: | :---: |
| POST | `/payments` | Mengirim bukti pembayaran |
| GET | `/payments/{paymentId}` | Melihat detail pembayaran |
| PATCH | `/payments/{paymentId}/verify` | Admin memverifikasi pembayaran |
| PATCH | `/payments/{paymentId}/reject` | Admin menolak bukti pembayaran |

### 

### **Shipment Module**

| Method | Endpoint | Function |
| :---: | :---: | :---: |
| GET | /api/v1/shipments/{shipmentId} | Retrieves shipment details |
| GET | /api/v1/users/me/shipments | Retrieves the authenticated user's shipment history |
| POST | /api/v1/orders/{orderId}/confirm-received | Confirms receipt of a purchased item |
| POST | /api/v1/rentals/{rentalId}/confirm-received | Confirms receipt of a rented item |
| POST | /api/v1/rentals/{rentalId}/return-shipment | Records return shipment information |
| POST | /api/v1/rentals/{rentalId}/confirm-return | Allows the owner to confirm the returned item |

### 

### **Cancellation Module**

| Method | Endpoint | Function |
| :---: | :---: | :---: |
| POST | /api/v1/cancellations | Submits a cancellation request |
| GET | /api/v1/cancellations/{cancellationId} | Retrieves cancellation request details |

### 

### **Refund Module**

| Method | Endpoint | Function |
| :---: | :---: | :---: |
| POST | /api/v1/refunds | Initiates an approved refund process |
| GET | /api/v1/refunds/{refundId} | Retrieves refund details and status |

### 

### **Rental Extension Module**

| Method | Endpoint | Function |
| :---: | :---: | :---: |
| POST | /api/v1/rentals/{rentalId}/extensions | Submits a rental extension request |
| GET | /api/v1/rentals/{rentalId}/extensions | Retrieves rental extension requests |
| PATCH | /api/v1/extensions/{extensionId}/decision | Allows the owner to approve or reject an extension request |
| POST | /api/v1/extensions/{extensionId}/payment | Processes additional rental extension payment |

### 

### **Penalty Module**

| Method | Endpoint | Function |
| :---: | :---: | :---: |
| GET | /api/v1/rentals/{rentalId}/penalty | Retrieves late return penalty information |
| POST | /api/v1/rentals/{rentalId}/penalty/payment | Processes penalty payment |

### 

### **Review Module**

| Method | Endpoint | Function |
| :---: | :---: | :---: |
| POST | /api/v1/reviews | Submits a rating and review |
| GET | /api/v1/users/me/reviews | Retrieves reviews submitted by the authenticated user |

### 

### **Notification Module**

| Method | Endpoint | Function |
| :---: | :---: | :---: |
| GET | /api/v1/notifications | Retrieves user notifications |
| PATCH | /api/v1/notifications/{notificationId}/read | Marks a notification as read |

## **Business Process Mapping**

The following table shows how each business process is supported by its corresponding backend module, database tables, and API endpoints.

| No. | Business Process | Module | Main Database Tables | Main API Endpoints |
| :---: | :---: | :---: | :---: | :---: |
| 1 | Account and Item Search | Authentication, Marketplace | Users, Items, Categories | /auth/register, /auth/login, /items/search |
| 2 | Item Addition and Management | Item Management | Items, Item\_Images, Specifications, Categories | POST /items, PUT /items/{itemId} |
| 3 | Item Purchase | Order | Orders, Items, Addresses | POST /orders, GET /orders/{orderId} |
| 4 | Item Rental | Rental | Rentals, Items, Addresses | GET /items/{itemId}/availability, POST /rentals |
| 5 | Payment | Payment | Payments, Orders, Rentals | POST /payments, GET /payments/{paymentId}, PATCH /payments/{paymentId}/verify, PATCH /payments/{paymentId}/reject |
| 6 | Order Management and Shipment | Shipment, Notification | Orders, Rentals, Shipments, Notifications | GET /shipments/{shipmentId}, POST /orders/{orderId}/confirm-received |
| 7 | Cancellation and Refund | Cancellation, Refund | Cancellation\_Requests, Refunds, Payments | POST /cancellations, POST /refunds |
| 8 | Rental Extension | Rental Extension | Rental\_Extensions, Rentals, Payments | POST /rentals/{rentalId}/extensions, PATCH /extensions/{extensionId}/decision |
| 9 | Item Return, Penalty, and Damage | Shipment, Penalty | Rentals, Shipments, Penalties, Payments | POST /rentals/{rentalId}/return-shipment, POST /rentals/{rentalId}/penalty/payment |
| 10 | Rating and Review | Review | Reviews, Orders, Rentals | POST /reviews, GET /items/{itemId}/reviews |

---

**Important Business Logic and Validation**

The backend must implement the following business rules to ensure that the application operates according to its Business Flow and Business Process.

1. **Rental Availability Validation**  
* The system must validate the selected rental start and end dates.  
* The system must check whether the requested rental period overlaps with another reserved or active rental period for the same item.  
* If a conflict exists, the rental request must be rejected.  
* Pending payment reservations must be released after the 24-hour payment deadline if payment is not completed.

2. ### **Payment Deadline**

* Each purchase and rental transaction has a 24-hour payment deadline.  
* If payment is not completed within 24 hours, the system automatically cancels the transaction.  
* The item or rental schedule must become available again after cancellation.  
* A late payment must not automatically reactivate an expired transaction.

3. **Payment Verification**  
* The application uses manual payment through bank transfer or other available payment methods without integrating an external payment gateway.  
* Buyers must upload their payment proof through the application.  
* The admin must verify the uploaded payment proof by checking the payment amount and transaction details.  
* If the payment proof is valid, the payment status is updated to `PAID`.  
* If the payment proof is invalid, the admin can reject it and provide a rejection reason.  
* Buyers can resubmit their payment proof as long as the payment deadline has not expired.  
* Payment status changes and verification must be handled by the Spring Boot backend.

### 

### **4\. Shipment and Item Receipt**

* Users can confirm item receipt only when the shipment has reached the appropriate delivery status.  
* Purchase transactions proceed toward completion after receipt confirmation.  
* Rental transactions proceed to the active rental period after receipt confirmation.

### **5\. Cancellation and Refund**

* Cancellation requests must be validated according to transaction status and cancellation reason.  
* Unpaid eligible transactions can be cancelled without a refund.  
* Paid eligible transactions proceed to refund processing.  
* Refund status must only become successful after the money has actually been returned.

### **6\. Rental Extension**

* Rental extension requests must be checked against existing rental schedules.  
* Owners can approve or reject extension requests.  
* Approved extensions update the rental end date and generate additional payment obligations.  
* Rejected requests leave the original rental period unchanged.

### **7\. Late Return Penalty**

* The system compares the actual return time with the scheduled rental end time.  
* If the item is returned late, the system calculates the number of late hours.  
* The penalty is calculated based on the configured 5–10% of rental price per hour.  
* Rental completion is only allowed after the item has been confirmed as returned and all applicable penalties have been paid.

### **8\. Rating and Review**

* Users can submit ratings and reviews only for eligible completed transactions.  
* The system validates the transaction before accepting a review.  
* The review is displayed in the marketplace after successful submission.

## **Backend Architecture and API Integration**

## The backend follows a Modular Layered Architecture (Monolith) using Spring Boot with Kotlin.

## The backend consists of the following layers:

1. ## **Controller Layer:** Receives HTTP requests from the Android application and returns API responses.

2. ## **Service Layer:** Handles business logic, validations, and transaction processing.

3. ## **Repository Layer:** Handles database operations and communication with PostgreSQL.

4. ## **Database Layer:** Stores application data in Supabase PostgreSQL.

## The overall communication flow is:

## Android Application (Kotlin) → REST API (Spring Boot) → Service Layer → Repository Layer → Supabase PostgreSQL.

## The Android application must consume the REST API provided by Spring Boot. Supabase is used as the cloud database and does not replace the required backend API.

## ---

## **Implementation Notes**

1. UUID is used as the primary identifier for database records.  
2. Foreign keys are used to maintain relationships between tables.  
3. Monetary values use DECIMAL to avoid floating-point precision problems.  
4. Passwords must be stored as securely hashed values, never as plain text.  
5. Transaction statuses must be validated by the backend.  
6. Rental availability checks must be protected against simultaneous booking conflicts.  
7. Payment callbacks must be authenticated and verified before updating payment statuses.  
8. Scheduled backend jobs are required to cancel unpaid transactions after 24 hours.  
9. The payment provider, shipping provider, rental price percentage, and final cancellation/refund policies must be determined before implementation because they are not fully specified in the current Business Process document.  
10. The DELETE item endpoint should only deactivate a listing when permitted; it must not remove transaction records or items that are still involved in active transactions.

---

questions

1. **Persentase harga sewa:** PDF menyebut dihitung berdasarkan persentase harga original, tetapi belum menentukan angka pastinya.  
2. **Denda:** PDF menyebut 5–10% per jam. Kalian perlu menentukan persentase final.  
3. **Payment provider:** Belum ada nama penyedia pembayaran yang ditentukan. Endpoint callback dan retry di atas adalah rancangan API backend, bukan integrasi provider yang sudah dipastikan.  
4. **Status transaksi:** Nama status pada rancangan merupakan standar penamaan teknis dari proses yang tertulis. Kalian masih perlu menyamakan status final dengan dosen/kelompok.

jawaban

| Rental Price Percentage | Harga sewa ditentukan sebesar 10% dari harga original barang per hari. Persentase ini digunakan sebagai dasar perhitungan biaya penyewaan. |
| :---: | :---: |
| **Late Return Penalty** | Denda keterlambatan ditentukan sebesar 5% dari harga sewa per jam keterlambatan. |
| **Payment Provider** | Tidak menggunakan payment gateway eksternal. Sistem menerapkan pembayaran manual melalui transfer bank atau metode pembayaran lainnya. Pembeli wajib mengunggah bukti pembayaran untuk diverifikasi oleh admin. |
| **Transaction Status** | Status transaksi menggunakan penamaan teknis yang merepresentasikan setiap tahapan proses, seperti `PENDING_PAYMENT`, `PENDING_VERIFICATION`, `PAID`, `PROCESSING`, `SHIPPED`, `COMPLETED`, dan `CANCELLED`. Status khusus rental juga mencakup `ACTIVE`, `RETURNED`, dan `OVERDUE`. |

## **1\. Persentase harga sewa**

**Rekomendasi: 10% dari harga original barang per hari.**

Contoh:

* Harga original barang: Rp1.000.000  
* Persentase sewa: 10%  
* Harga sewa per hari: Rp100.000  
* Jika menyewa 3 hari: Rp300.000

Alasannya: perhitungan sederhana, mudah dipahami, dan harga sewa tetap menyesuaikan nilai barang.

## **2\. Denda keterlambatan**

**Rekomendasi: 5% dari harga sewa per jam keterlambatan.**

Alasannya, 5% merupakan batas bawah dari rentang yang disebutkan dalam PDF sehingga lebih moderat bagi penyewa.

Contoh:

* Total harga sewa: Rp100.000  
* Denda per jam: Rp5.000  
* Terlambat 3 jam: Rp15.000

Kalian juga sebaiknya menentukan apakah denda memiliki batas maksimal agar nominalnya tidak terus membesar.

## **4\. Status Transaksi**

Menurutku, kalian tidak perlu membuat status terlalu banyak. Gunakan status yang menggambarkan tahapan transaksi.

Contoh rancangan:

| Proses | Status |
| ----- | ----- |
| Menunggu pembayaran | `PENDING_PAYMENT` |
| Pembayaran berhasil | `PAID` |
| Pembayaran gagal | `PAYMENT_FAILED` |
| Pesanan diproses | `PROCESSING` |
| Barang dikirim | `SHIPPED` |
| Barang diterima | `DELIVERED` |
| Transaksi selesai | `COMPLETED` |
| Transaksi dibatalkan | `CANCELLED` |
| Pengembalian dana | `REFUNDED` |

Untuk rental, bisa ditambahkan status seperti `ACTIVE`, `RETURNED`, dan `OVERDUE`.


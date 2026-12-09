# backend mts lec

- langkah yang benar dalam membuat app
    1. Menentukan Business Flow
        - penjelasan
            - Mengidentifikasi dan menggambarkan alur aktivitas pengguna dari awal hingga akhir secara umum.
            - Menentukan tujuan utama pengguna serta interaksi yang dilakukan untuk mencapai tujuan tersebut.
            - Fokus pada gambaran besar alur bisnis tanpa membahas detail teknis pelaksanaannya.
            
            **Contoh:** Pengguna mencari barang → melihat detail barang → memilih untuk membeli atau menyewa → melakukan transaksi.
            
    2. Menentukan Page List dan Navigasi
        - penjelasan
            - Mengidentifikasi halaman (*page/screen*) yang dibutuhkan berdasarkan Business Flow.
            - Menentukan fungsi setiap halaman dan bagaimana pengguna berpindah dari satu halaman ke halaman lainnya.
            - Pada tahap ini, cukup menentukan daftar halaman dan alur navigasinya secara umum. Detail tampilan dapat dikembangkan melalui wireframe atau prototype.
            
            **Contoh:** Home, Item Detail, Checkout, My Orders, dan Add Item.
            
    3. Menentukan Business Rules
        - penjelasan
            - Menentukan aturan, batasan, dan ketentuan yang berlaku dalam setiap proses bisnis.
            - Menentukan kondisi yang harus dipenuhi agar suatu proses dapat dilakukan.
            - Business Rules menjadi acuan dalam menentukan validasi dan pengambilan keputusan pada Business Process.
            
            **Contoh:**
            
            - Barang yang sudah disewa pada periode tertentu tidak boleh disewakan kepada pengguna lain pada periode yang bertabrakan.
            - Pengguna hanya dapat memberikan review jika transaksi telah selesai.
            - Pesanan yang belum dibayar dalam batas waktu tertentu akan dibatalkan secara otomatis.
    4. Menentukan Business Process
        - penjelasan
            - Merinci langkah-langkah pelaksanaan setiap proses bisnis berdasarkan Business Flow dan Business Rules.
            - Menentukan urutan aktivitas, pihak yang terlibat, validasi, keputusan, serta kondisi berhasil maupun gagal.
            - Memeriksa kembali apakah Page List dan Navigasi sudah mencakup halaman yang dibutuhkan untuk menjalankan seluruh proses.
            
            **Hal-hal yang perlu diperhatikan dalam setiap proses:**
            
            1. **Alur utama:** Apa yang terjadi jika seluruh proses berjalan normal?
            2. **Validasi dan kondisi alternatif:** Apa yang terjadi jika suatu persyaratan tidak terpenuhi atau terdapat pilihan lain?
            3. **Kondisi gagal dan pembatalan:** Apa yang terjadi jika proses gagal, mengalami kendala, atau dibatalkan?
            4. **Hasil akhir:** Bagaimana status proses setelah selesai?
            
            **Contoh proses penyewaan:**
            
            Pengguna memilih barang dan periode sewa → sistem memeriksa ketersediaan → sistem menghitung harga → pengguna melakukan checkout → pembayaran diverifikasi → pesanan dikonfirmasi.
            
            Jika periode sewa tidak tersedia, sistem menampilkan informasi bahwa barang tidak dapat disewa pada periode tersebut.
            
    5. Menyempurnakan Figma Berdasarkan Business Rules dan Business Process
        - penjelasan
            - Mengembangkan wireframe atau prototype menjadi rancangan UI yang lebih lengkap berdasarkan kebutuhan proses bisnis.
            - Memastikan setiap halaman mendukung aktivitas, aturan, dan kondisi yang telah ditentukan.
            - Menambahkan tampilan untuk kondisi alternatif dan kondisi gagal, bukan hanya alur utama.
            
            **Contoh kondisi yang perlu dirancang:**
            
            - Pembayaran berhasil dan gagal.
            - Pembatalan pesanan.
            - Barang tidak tersedia.
            - Keterlambatan pengembalian barang.
            - Loading state.
            - Error state.
            - Empty state.
    6. Menentukan Software Architecture
        - penjelasan
            - Menentukan struktur dan pendekatan arsitektur perangkat lunak berdasarkan kebutuhan serta karakteristik sistem.
            - Mempertimbangkan scalability, performance, maintainability, security, kompleksitas sistem, dan sumber daya pengembangan.
            - Menentukan bagaimana komponen sistem dibagi, bagaimana tanggung jawabnya diatur, serta bagaimana komponen tersebut saling berkomunikasi.
            
            **Contoh pendekatan arsitektur:**
            
            - Monolithic Architecture.
            - Microservices Architecture.
            - Layered Architecture.
            
            *Catatan: Ketiga contoh tersebut tidak sepenuhnya berada pada kategori yang sama. Monolithic dan Microservices menggambarkan pendekatan struktur dan deployment sistem, sedangkan Layered menggambarkan pengorganisasian komponen berdasarkan lapisan. Pendekatan tersebut juga dapat dikombinasikan.*
            
    7. Merancang Model Data dan Database
        - penjelasan
            - Mengidentifikasi data yang dibutuhkan berdasarkan Business Process dan kebutuhan sistem.
            - Menentukan entitas atau koleksi, atribut, identifier, serta hubungan antar-data.
            - Menentukan bagaimana data akan disimpan dan diorganisasikan sesuai jenis database yang digunakan.
            - Memastikan struktur data mendukung kebutuhan fitur dan proses bisnis.
            
            **Contoh data utama:** User, Item, Order, Rental, Payment, dan Review.
            
            *Catatan: Pada database relasional, perancangan dapat mencakup Primary Key, Foreign Key, dan ERD. Pada database dokumen seperti MongoDB, perancangan perlu mempertimbangkan struktur dokumen, embedding, dan references.*
            
    8. Menentukan Modul dan Service
        - penjelasan
            - Mengelompokkan fitur dan proses bisnis berdasarkan tanggung jawab yang saling berkaitan agar fungsi aplikasi terorganisasi dengan jelas.
            - Menentukan batas tanggung jawab setiap modul, termasuk fungsi yang menjadi tanggung jawabnya dan hubungannya dengan modul lain.
            - Menggunakan Business Process dan Model Data sebagai acuan untuk mengidentifikasi tanggung jawab masing-masing modul.
            - Menentukan apakah modul akan diimplementasikan sebagai bagian internal dari satu aplikasi atau dipisahkan menjadi service independen sesuai Software Architecture yang dipilih.
            - Menyesuaikan pembagian modul dengan kebutuhan dan skala aplikasi agar tidak terjadi pemisahan yang berlebihan.
            
            **Perbedaan istilah:**
            
            - **Modul:** Bagian sistem yang dikelompokkan berdasarkan tanggung jawab atau fungsi tertentu → wajib ditentuin
            - **Service:** Istilah yang dapat merujuk pada komponen internal yang menangani business logic atau unit aplikasi independen yang menyediakan fungsi tertentu. Maknanya bergantung pada konteks arsitektur → ga wajib, tergantung arsitektur
            
            **Contoh pembagian modul:**
            
            - Authentication
            - User
            - Item
            - Order
            - Rental
            - Payment
            - Review
    9. Menentukan Endpoint List dan Kontrak API
        - penjelasan
            - Menentukan endpoint yang dibutuhkan untuk setiap operasi yang disediakan oleh backend kepada frontend atau sistem lain.
            - Menentukan HTTP method, URL, parameter, request body, response body, autentikasi, otorisasi, serta format error.
            - Memastikan setiap endpoint mendukung kebutuhan Business Process dan berada pada tanggung jawab modul yang sesuai.
            - Menentukan aturan komunikasi antara frontend dan backend melalui API.
            
            **Contoh:**
            
            | Modul | HTTP Method | Endpoint | Fungsi |
            | --- | --- | --- | --- |
            | Items | GET | `/api/items` | Mengambil daftar barang |
            | Items | GET | `/api/items/{id}` | Mengambil detail barang |
            | Items | POST | `/api/items` | Menambahkan barang |
            | Orders | POST | `/api/orders` | Membuat pesanan pembelian |
            | Orders | GET | `/api/orders/{id}` | Mengambil detail pesanan |
            | Rentals | POST | `/api/rental-transactions` | Membuat transaksi penyewaan |
    10. Menyepakati Integrasi Frontend dan Backend
        - penjelasan
            - Menyamakan pemahaman mengenai tanggung jawab frontend dan backend dalam setiap fitur.
            - Menyepakati format pertukaran data, autentikasi, otorisasi, URL server, penanganan error, serta mekanisme komunikasi.
            - Memastikan frontend dan backend menggunakan kontrak API yang sama agar proses integrasi berjalan konsisten.
            - Menentukan cara pengujian integrasi antara frontend dan backend.
            
            *Catatan: Kesepakatan integrasi dapat mulai dibicarakan sejak perancangan API pada langkah sebelumnya. Langkah ini memastikan seluruh pihak memahami dan siap menggunakan kontrak yang telah disepakati.*
            
    11. Implementasi dan Pengujian
        - penjelasan
            - Mengembangkan database, backend, dan frontend berdasarkan rancangan serta kesepakatan yang telah dibuat.
            - Melakukan implementasi secara paralel apabila memungkinkan, dengan tetap mengikuti pembagian tanggung jawab dan kontrak yang telah disepakati.
            - Melakukan pengujian pada masing-masing bagian serta pengujian integrasi untuk memastikan seluruh komponen dapat bekerja bersama.
            - Memastikan fitur berjalan sesuai Business Flow, Business Rules, dan Business Process.
            
            **Contoh pembagian pekerjaan:**
            
            - **Frontend:** Mengembangkan UI berdasarkan Page List dan Wireframe, serta dapat menggunakan dummy data sebelum backend siap.
            - **Backend:** Mengembangkan business logic dan endpoint sesuai kontrak API.
            - **Database:** Mengimplementasikan struktur penyimpanan data sesuai Model Data.
            - **Testing:** Menguji fungsi, validasi, kondisi alternatif, dan integrasi sistem.
    
    ---
    
    **Catatan penting:**
    
    <aside>
    💡
    
    - Langkah 1–10 merupakan tahapan perencanaan dan perancangan sebelum implementasi utama. Namun, beberapa aktivitas dapat berjalan secara paralel.
    - Page List dan Navigasi ditentukan sejak awal berdasarkan Business Flow, kemudian diperiksa dan disempurnakan setelah Business Rules dan Business Process dirinci.
    - Figma dapat mulai dikembangkan setelah Page List tersedia, kemudian disempurnakan berdasarkan Business Rules dan Business Process.
    - Software Architecture ditentukan berdasarkan kebutuhan sistem. Keputusan ini memengaruhi cara modul diorganisasikan, data dikelola, dan komponen berkomunikasi.
    - Modul ditentukan setelah kebutuhan bisnis mulai jelas. Pembagian modul dapat disempurnakan bersamaan dengan perancangan Model Data dan Database.
    - Endpoint dan kontrak API dirancang berdasarkan tanggung jawab modul serta kebutuhan komunikasi frontend dan backend.
    - Tahapan perancangan tidak selalu berjalan secara linear. Perubahan pada satu bagian dapat memengaruhi bagian lainnya, sehingga evaluasi dan penyesuaian tetap diperlukan selama pengembangan.
    - Tujuan perencanaan adalah mengurangi perubahan besar saat implementasi, bukan menghilangkan seluruh kemungkinan perubahan.
    </aside>
    
- *notes : langkah diatas udah melalui banyak revisi and not just copy-pasted from AI from scratch*

---

yang harus dibahas di dc :

1. kesepakatan tentang aturan yang ada di link itu (bagian paling bawah yang to decide) ✅
2. database 
3. modul & service 
4. endpoint 
5. pembagian tugas

---

progress : 

- business process → [https://chatgpt.com/s/t_6af46d410b2081919f7fbcf19d8b275b](https://chatgpt.com/s/t_6af46d410b2081919f7fbcf19d8b275b)

---

- notes
    
    Bagaimana menentukan besaran denda keterlambatan pengembalian? Per jam atau per hari?
    
    ini dlm kasus penyewaan (kalo beli berarti gk akan menghadapi situasi ini), per jam krn belum tentu penyewa bakal kembaliin dlm sehari. denda per jam 5% - 10% harga sewa.
    
    Bagaimana menangani kerusakan atau kehilangan barang?
    
    rusak/hilang = beli. penyewa harus bayar harga original sepatu (bukan harga sewa, harga beli). contoh: harga sewa 100rb per hari. harga original 300rb. krn rusak atau hilang, penyewa harus bayar 300rb. contoh lain: penyewa udah sewa selama 5 hari terus tiba2 hilang, penyewa tetep harus bayar 300rb.
    
    Apakah pemilik wajib menerima semua pesanan atau boleh menolaknya?
    
    kasih tau pemiliknya siapa (kasih tau usernamenya, bakal dikirim kemana, dll). anggep kirimnya paket.
    
    Bagaimana jika pemilik atau penyewa tidak merespons konfirmasi pengembalian?
    
    ini gk jadi soalnya sistemnya yg ngurus biar pemilik dan pembeli gk harus mikirin
    
    pemilik kalo mau masukin sepatu ke marketplace harus masukin harga original dulu. nanti harga sewa bakal berdasarkan harga original itu dalam persen. contoh: harga sewa per hari = 10% harga original. krn ini sepatu secondhand, harganya bakal lebih rendah.
    

[Tasks Tracker](Tasks%20Tracker%204159cc4339f98032963ccd3a533b417b.csv)
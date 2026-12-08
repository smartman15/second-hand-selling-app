import 'dotenv/config';
import pg from 'pg';

const pool = new pg.Pool({ connectionString: process.env.DATABASE_URL });

const DUMMY_OWNERS = [
  {
    userId: '11111111-1111-4111-8111-111111111101',
    username: 'demo_owner_rina',
    email: 'rina@demo.loopy.id',
    name: 'Rina Wijaya',
  },
  {
    userId: '11111111-1111-4111-8111-111111111102',
    username: 'demo_owner_budi',
    email: 'budi@demo.loopy.id',
    name: 'Budi Santoso',
  },
  {
    userId: '11111111-1111-4111-8111-111111111103',
    username: 'demo_owner_sari',
    email: 'sari@demo.loopy.id',
    name: 'Sari Lestari',
  },
];

// Hash placeholder (akun demo tidak dipakai untuk login)
const DEMO_PASSWORD_HASH = '$2b$12$demoPlaceholderHashNotForLogin0000000000000000000000000';

const DUMMY_LISTINGS = [
  {
    itemId: '22222222-2222-4222-8222-222222222201',
    ownerId: '11111111-1111-4111-8111-111111111101',
    categoryName: 'Camera',
    itemName: 'Fujifilm X-T30 II Mirrorless',
    description: 'Kamera mirrorless ringkas dengan sensor X-Trans CMOS 4, cocok untuk travel dan konten harian.',
    condition: 'Like New',
    originalPrice: 14500000,
    sellingPrice: null,
    rentalPrice: 150000,
    transactionType: 'RENT',
    imageUrl: 'https://images.unsplash.com/photo-1516035069371-29a1b244cc32?auto=format&fit=crop&w=800&q=80',
    pickupAddress: 'Jl. Kebon Jeruk Raya No. 27, Kemanggisan, Jakarta Barat',
    pickupLat: '-6.20162',
    pickupLon: '106.78225',
    specs: [
      ['Camera Type', 'Mirrorless'],
      ['Sensor', '26.1 MP APS-C'],
    ],
  },
  {
    itemId: '22222222-2222-4222-8222-222222222202',
    ownerId: '11111111-1111-4111-8111-111111111101',
    categoryName: 'Camera',
    itemName: 'Instax Mini 12 Instant Camera',
    description: 'Kamera instan warna pastel dengan exposure otomatis, kondisi mulus lengkap dengan box.',
    condition: 'Like New',
    originalPrice: 1350000,
    sellingPrice: 1150000,
    rentalPrice: null,
    transactionType: 'SALE',
    imageUrl: 'https://images.unsplash.com/photo-1526170375885-4d8ecf77b99f?auto=format&fit=crop&w=800&q=80',
    pickupAddress: 'Jl. Senopati No. 45, Kebayoran Baru, Jakarta Selatan',
    pickupLat: '-6.23050',
    pickupLon: '106.80910',
    specs: [
      ['Camera Type', 'Instant Camera'],
      ['Film Format', 'Instax Mini'],
    ],
  },
  {
    itemId: '22222222-2222-4222-8222-222222222203',
    ownerId: '11111111-1111-4111-8111-111111111102',
    categoryName: 'Outdoor',
    itemName: 'Polygon Premier 5 Mountain Bike',
    description: 'Sepeda gunung ukuran frame M dengan suspensi depan dan rem cakram hidrolik.',
    condition: 'Good',
    originalPrice: 4800000,
    sellingPrice: null,
    rentalPrice: 85000,
    transactionType: 'RENT',
    imageUrl: 'https://images.unsplash.com/photo-1532298229144-0ec0c57515c7?auto=format&fit=crop&w=800&q=80',
    pickupAddress: 'Jl. Teuku Umar No. 12, Menteng, Jakarta Pusat',
    pickupLat: '-6.19440',
    pickupLon: '106.83500',
    specs: [
      ['Gear Type', 'Mountain Bike'],
      ['Frame Size', 'M (27.5 inch)'],
    ],
  },
  {
    itemId: '22222222-2222-4222-8222-222222222204',
    ownerId: '11111111-1111-4111-8111-111111111102',
    categoryName: 'Electronics',
    itemName: 'DualSense Wireless Controller',
    description: 'Controller PS5 original dengan haptic feedback dan adaptive triggers, baterai awet.',
    condition: 'Like New',
    originalPrice: 1250000,
    sellingPrice: 950000,
    rentalPrice: 50000,
    transactionType: 'BOTH',
    imageUrl: 'https://images.unsplash.com/photo-1606144042614-b2417e99c4e3?auto=format&fit=crop&w=800&q=80',
    pickupAddress: 'Jl. Boulevard Raya Blok QA1, Kelapa Gading, Jakarta Utara',
    pickupLat: '-6.15850',
    pickupLon: '106.90650',
    specs: [
      ['Device Type', 'Gaming Controller'],
      ['Connectivity', 'Bluetooth / USB-C'],
    ],
  },
  {
    itemId: '22222222-2222-4222-8222-222222222205',
    ownerId: '11111111-1111-4111-8111-111111111103',
    categoryName: 'Audio & Visual',
    itemName: 'Epson EB-E01 Portable Projector',
    description: 'Proyektor 3300 lumens terang untuk presentasi atau nonton bareng.',
    condition: 'Good',
    originalPrice: 5900000,
    sellingPrice: null,
    rentalPrice: 120000,
    transactionType: 'RENT',
    imageUrl: 'https://images.unsplash.com/photo-1517604931442-7e0c8ed2963c?auto=format&fit=crop&w=800&q=80',
    pickupAddress: 'Jl. HR Rasuna Said Kav. C-22, Kuningan, Jakarta Selatan',
    pickupLat: '-6.22480',
    pickupLon: '106.82950',
    specs: [
      ['Equipment Type', 'Projector'],
      ['Brightness', '3300 Lumens'],
    ],
  },
  {
    itemId: '22222222-2222-4222-8222-222222222206',
    ownerId: '11111111-1111-4111-8111-111111111103',
    categoryName: 'Outdoor',
    itemName: 'Naturehike Cloud Up 2 Tent',
    description: 'Tenda ultralight kapasitas 2 orang, waterproof PU 4000mm, lengkap dengan footprint.',
    condition: 'Like New',
    originalPrice: 1850000,
    sellingPrice: 1450000,
    rentalPrice: 65000,
    transactionType: 'BOTH',
    imageUrl: 'https://images.unsplash.com/photo-1504280390367-361c6d9f38f4?auto=format&fit=crop&w=800&q=80',
    pickupAddress: 'Jl. Metro Pondok Indah No. 8, Kebayoran Lama, Jakarta Selatan',
    pickupLat: '-6.26550',
    pickupLon: '106.78420',
    specs: [
      ['Capacity', '2 Persons'],
      ['Waterproof', 'PU 4000mm'],
    ],
  },
];

async function run() {
  for (const owner of DUMMY_OWNERS) {
    await pool.query(
      `INSERT INTO "Users" (user_id, username, email, password_hash, name, role)
       VALUES ($1, $2, $3, $4, $5, 'USER')
       ON CONFLICT (user_id) DO NOTHING`,
      [owner.userId, owner.username, owner.email, DEMO_PASSWORD_HASH, owner.name],
    );
  }

  const catRes = await pool.query('SELECT category_id, category_name FROM "Categories"');
  const catMap = new Map(catRes.rows.map((r) => [r.category_name, r.category_id]));

  for (const item of DUMMY_LISTINGS) {
    const categoryId = catMap.get(item.categoryName);
    if (!categoryId) {
      throw new Error(`Category not found: ${item.categoryName}`);
    }

    await pool.query(
      `INSERT INTO "Items" (
        item_id, owner_id, category_id, item_name, description, condition,
        original_price, selling_price, rental_price, transaction_type, item_status, updated_at
      ) VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, 'AVAILABLE', NOW())
      ON CONFLICT (item_id) DO NOTHING`,
      [
        item.itemId,
        item.ownerId,
        categoryId,
        item.itemName,
        item.description,
        item.condition,
        item.originalPrice,
        item.sellingPrice,
        item.rentalPrice,
        item.transactionType,
      ],
    );

    const existingImg = await pool.query('SELECT 1 FROM "Item_Images" WHERE item_id = $1 LIMIT 1', [item.itemId]);
    if (existingImg.rowCount === 0) {
      await pool.query(
        'INSERT INTO "Item_Images" (image_id, item_id, image_url) VALUES (gen_random_uuid(), $1, $2)',
        [item.itemId, item.imageUrl],
      );
    }

    const existingSpec = await pool.query('SELECT 1 FROM "Specifications" WHERE item_id = $1 LIMIT 1', [item.itemId]);
    if (existingSpec.rowCount === 0) {
      const allSpecs = [
        ...item.specs,
        ['Pickup Address', item.pickupAddress],
        ['Pickup Latitude', item.pickupLat],
        ['Pickup Longitude', item.pickupLon],
      ];
      for (const [specName, specValue] of allSpecs) {
        await pool.query(
          'INSERT INTO "Specifications" (spec_id, item_id, spec_name, spec_value) VALUES (gen_random_uuid(), $1, $2, $3)',
          [item.itemId, specName, specValue],
        );
      }
    }
  }

  console.log(`SEED_OK: ${DUMMY_OWNERS.length} owners, ${DUMMY_LISTINGS.length} listings.`);

  // =========================================================================
  // OWNER DEMO DATA FOR MAIN ACCOUNT (najmi)
  // =========================================================================
  const NAJMI_ID = '332171fb-3803-410b-8719-2a73a09b7dbc';
  const BUYER_1_ID = '3ee53eb4-cd29-4fda-88c7-fe4cbf2b60f4'; // loopy_buyer1
  const BUYER_2_ID = 'dd262af6-4c32-4508-9985-b88a2a46083e'; // qa_buyer_1
  const ADMIN_ID = '220da2e8-0133-4d90-894e-40451d562555';   // qa_admin_1

  const NAJMI_LISTINGS = [
    {
      itemId: '33333333-3333-4333-8333-333333333301',
      categoryName: 'Audio & Visual',
      itemName: 'Sony WH-1000XM5 Headphones',
      description: 'Headphone wireless noise-cancelling premium, baterai tahan hingga 30 jam.',
      condition: 'Like New',
      originalPrice: 4999000,
      sellingPrice: null,
      rentalPrice: 90000,
      transactionType: 'RENT',
      imageUrl: 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=800&q=80',
      pickupAddress: 'Jl. Kemanggisan Raya No. 10, Palmerah, Jakarta Barat',
      pickupLat: '-6.20010',
      pickupLon: '106.78520',
    },
    {
      itemId: '33333333-3333-4333-8333-333333333302',
      categoryName: 'Electronics',
      itemName: 'Keychron K2 Mechanical Keyboard',
      description: 'Keyboard mechanical wireless 75% layout dengan switch tactile, kondisi mulus.',
      condition: 'Like New',
      originalPrice: 1450000,
      sellingPrice: 1200000,
      rentalPrice: null,
      transactionType: 'SALE',
      imageUrl: 'https://images.unsplash.com/photo-1587829741301-dc798b83add3?auto=format&fit=crop&w=800&q=80',
      pickupAddress: 'Jl. Palmerah Barat No. 22, Jakarta Barat',
      pickupLat: '-6.20450',
      pickupLon: '106.79110',
    },
    {
      itemId: '33333333-3333-4333-8333-333333333303',
      categoryName: 'Fashion',
      itemName: 'Peak Design Everyday Backpack',
      description: 'Tas kamera dan laptop 20L tahan air dengan divider fleksibel.',
      condition: 'Good',
      originalPrice: 3500000,
      sellingPrice: 2500000,
      rentalPrice: 75000,
      transactionType: 'BOTH',
      imageUrl: 'https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=800&q=80',
      pickupAddress: 'Jl. Panjang No. 18, Kebon Jeruk, Jakarta Barat',
      pickupLat: '-6.19220',
      pickupLon: '106.76850',
    },
    {
      itemId: '33333333-3333-4333-8333-333333333304',
      categoryName: 'Outdoor',
      itemName: 'Coleman 4P Camping Tent',
      description: 'Tenda dome kapasitas 4 orang, mudah dipasang dan tahan hujan.',
      condition: 'Good',
      originalPrice: 2200000,
      sellingPrice: null,
      rentalPrice: 110000,
      transactionType: 'RENT',
      imageUrl: 'https://images.unsplash.com/photo-1478131143081-80f7f84ca84d?auto=format&fit=crop&w=800&q=80',
      pickupAddress: 'Jl. Tanjung Duren Raya No. 5, Jakarta Barat',
      pickupLat: '-6.17650',
      pickupLon: '106.78390',
    },
  ];

  const client = await pool.connect();
  try {
    await client.query('BEGIN');

    for (const item of NAJMI_LISTINGS) {
      const categoryId = catMap.get(item.categoryName);
      if (!categoryId) throw new Error(`Category not found: ${item.categoryName}`);

      await client.query(
        `INSERT INTO "Items" (
          item_id, owner_id, category_id, item_name, description, condition,
          original_price, selling_price, rental_price, transaction_type, item_status, updated_at
        ) VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, 'AVAILABLE', NOW())
        ON CONFLICT (item_id) DO NOTHING`,
        [
          item.itemId, NAJMI_ID, categoryId, item.itemName, item.description, item.condition,
          item.originalPrice, item.sellingPrice, item.rentalPrice, item.transactionType,
        ],
      );

      const imgCheck = await client.query('SELECT 1 FROM "Item_Images" WHERE item_id = $1 LIMIT 1', [item.itemId]);
      if (imgCheck.rowCount === 0) {
        await client.query(
          'INSERT INTO "Item_Images" (image_id, item_id, image_url) VALUES (gen_random_uuid(), $1, $2)',
          [item.itemId, item.imageUrl],
        );
      }

      const specCheck = await client.query('SELECT 1 FROM "Specifications" WHERE item_id = $1 LIMIT 1', [item.itemId]);
      if (specCheck.rowCount === 0) {
        for (const [k, v] of [
          ['Pickup Address', item.pickupAddress],
          ['Pickup Latitude', item.pickupLat],
          ['Pickup Longitude', item.pickupLon],
        ]) {
          await client.query(
            'INSERT INTO "Specifications" (spec_id, item_id, spec_name, spec_value) VALUES (gen_random_uuid(), $1, $2, $3)',
            [item.itemId, k, v],
          );
        }
      }
    }

    // Incoming Orders to najmi (3)
    const ORDERS = [
      {
        orderId: '44444444-4444-4444-8444-444444444401',
        itemId: '33333333-3333-4333-8333-333333333302',
        buyerId: BUYER_1_ID,
        total: 1200000,
        status: 'PENDING_PAYMENT',
        addr: 'Self-pickup di Jl. Palmerah Barat No. 22',
      },
      {
        orderId: '44444444-4444-4444-8444-444444444402',
        itemId: '33333333-3333-4333-8333-333333333303',
        buyerId: BUYER_2_ID,
        total: 2500000,
        status: 'PAID',
        addr: 'Self-pickup di Jl. Panjang No. 18',
      },
      {
        orderId: '44444444-4444-4444-8444-444444444403',
        itemId: '33333333-3333-4333-8333-333333333303',
        buyerId: BUYER_1_ID,
        total: 2500000,
        status: 'REFUNDED',
        addr: 'Self-pickup di Jl. Panjang No. 18',
      },
    ];

    for (const o of ORDERS) {
      await client.query(
        `INSERT INTO "Orders" (
          order_id, item_id, buyer_id, owner_id, shipping_address, order_price, total_payment, order_status, payment_deadline
        ) VALUES ($1, $2, $3, $4, $5, $6, $6, $7, NOW() + INTERVAL '24 hours')
        ON CONFLICT (order_id) DO NOTHING`,
        [o.orderId, o.itemId, o.buyerId, NAJMI_ID, o.addr, o.total, o.status],
      );
    }

    // Incoming Rentals to najmi (3)
    const RENTALS = [
      {
        rentalId: '55555555-5555-4555-8555-555555555501',
        itemId: '33333333-3333-4333-8333-333333333301',
        renterId: BUYER_1_ID,
        startOffset: '+2 days',
        endOffset: '+5 days',
        total: 270000,
        status: 'PAID',
        addr: 'Self-pickup di Jl. Kemanggisan Raya No. 10',
      },
      {
        rentalId: '55555555-5555-4555-8555-555555555502',
        itemId: '33333333-3333-4333-8333-333333333304',
        renterId: BUYER_2_ID,
        startOffset: '+3 days',
        endOffset: '+6 days',
        total: 330000,
        status: 'PAID',
        addr: 'Self-pickup di Jl. Tanjung Duren Raya No. 5',
      },
      {
        rentalId: '55555555-5555-4555-8555-555555555503',
        itemId: '6334962b-f0f8-450f-81ac-87b838c1e77d', // batik
        renterId: BUYER_1_ID,
        startOffset: '-1 days',
        endOffset: '+2 days',
        total: 210000,
        status: 'ACTIVE',
        addr: 'Self-pickup',
      },
    ];

    for (const r of RENTALS) {
      await client.query(
        `INSERT INTO "Rentals" (
          rental_id, item_id, renter_id, owner_id, start_date, end_date,
          rental_price, total_payment, shipping_address, rental_status, payment_deadline
        ) VALUES ($1, $2, $3, $4, NOW() + $5::interval, NOW() + $6::interval, $7, $7, $8, $9, NOW() + INTERVAL '24 hours')
        ON CONFLICT (rental_id) DO NOTHING`,
        [r.rentalId, r.itemId, r.renterId, NAJMI_ID, r.startOffset, r.endOffset, r.total, r.addr, r.status],
      );
    }

    // Payments (VERIFIED)
    const PAYMENTS = [
      ['66666666-6666-4666-8666-666666666601', '44444444-4444-4444-8444-444444444402', null, BUYER_2_ID, 2500000],
      ['66666666-6666-4666-8666-666666666602', '44444444-4444-4444-8444-444444444403', null, BUYER_1_ID, 2500000],
      ['66666666-6666-4666-8666-666666666603', null, '55555555-5555-4555-8555-555555555501', BUYER_1_ID, 270000],
      ['66666666-6666-4666-8666-666666666604', null, '55555555-5555-4555-8555-555555555502', BUYER_2_ID, 330000],
      ['66666666-6666-4666-8666-666666666605', null, '55555555-5555-4555-8555-555555555503', BUYER_1_ID, 210000],
    ];
    for (const [pid, oid, rid, uid, amt] of PAYMENTS) {
      await client.query(
        `INSERT INTO "Payments" (
          payment_id, order_id, rental_id, user_id, verified_by, payment_method, payment_amount, payment_status, verified_at
        ) VALUES ($1, $2, $3, $4, $5, 'BANK_TRANSFER', $6, 'VERIFIED', NOW())
        ON CONFLICT (payment_id) DO NOTHING`,
        [pid, oid, rid, uid, ADMIN_ID, amt],
      );
    }

    // Cancellations (APPROVED, PENDING, REJECTED)
    const CANCELS = [
      ['77777777-7777-4777-8777-777777777701', '44444444-4444-4444-8444-444444444403', null, BUYER_1_ID, 'Salah pilih ukuran tas', 'APPROVED'],
      ['77777777-7777-4777-8777-777777777702', null, '55555555-5555-4555-8555-555555555501', BUYER_1_ID, 'Jadwal acara diundur minggu depan', 'PENDING'],
      ['77777777-7777-4777-8777-777777777703', null, '55555555-5555-4555-8555-555555555502', BUYER_2_ID, 'Berubah pikiran', 'REJECTED'],
    ];
    for (const [cid, oid, rid, uid, reason, status] of CANCELS) {
      await client.query(
        `INSERT INTO "Cancellation_Requests" (
          cancellation_id, order_id, rental_id, user_id, cancellation_reason, request_status
        ) VALUES ($1, $2, $3, $4, $5, $6)
        ON CONFLICT (cancellation_id) DO NOTHING`,
        [cid, oid, rid, uid, reason, status],
      );
    }

    // Refund for APPROVED Cancellation
    await client.query(
      `INSERT INTO "Refunds" (
        refund_id, payment_id, cancellation_id, refund_amount, refund_status, processed_at
      ) VALUES (
        '88888888-8888-4888-8888-888888888801',
        '66666666-6666-4666-8666-666666666602',
        '77777777-7777-4777-8777-777777777701',
        2500000,
        'COMPLETED',
        NOW()
      ) ON CONFLICT (refund_id) DO NOTHING`,
    );

    // 7. COMPLETED Order & Rental + Demo Reviews (idempotent)
    await client.query(
      `INSERT INTO "Orders" (
        order_id, item_id, buyer_id, owner_id, shipping_address,
        order_price, total_payment, order_status, payment_deadline
      ) VALUES (
        $1, $2, $3, $4, $5, $6, $7, 'COMPLETED', NOW() - INTERVAL '3 days'
      ) ON CONFLICT (order_id) DO NOTHING`,
      [
        '44444444-4444-4444-8444-444444444404',
        '33333333-3333-4333-8333-333333333302',
        BUYER_1_ID,
        NAJMI_ID,
        'Jl. Kemang Raya No. 10, Jakarta Selatan',
        1200000,
        1200000,
      ],
    );

    await client.query(
      `INSERT INTO "Rentals" (
        rental_id, item_id, renter_id, owner_id, start_date, end_date,
        rental_price, total_payment, shipping_address, rental_status, payment_deadline
      ) VALUES (
        $1, $2, $3, $4, NOW() - INTERVAL '7 days', NOW() - INTERVAL '4 days',
        $5, $6, $7, 'COMPLETED', NOW() - INTERVAL '6 days'
      ) ON CONFLICT (rental_id) DO NOTHING`,
      [
        '55555555-5555-4555-8555-555555555504',
        '33333333-3333-4333-8333-333333333304',
        BUYER_2_ID,
        NAJMI_ID,
        110000,
        330000,
        'Jl. Sudirman No. 25, Jakarta Pusat',
      ],
    );

    const demoReviews = [
      [
        '99999999-9999-4999-8999-999999999901',
        BUYER_1_ID,
        '44444444-4444-4444-8444-444444444404',
        null,
        5,
        'Keyboard mulus, switch responsif, dan pengiriman cepat.',
      ],
      [
        '99999999-9999-4999-8999-999999999902',
        BUYER_2_ID,
        null,
        '55555555-5555-4555-8555-555555555504',
        5,
        'Tenda bersih, lengkap, dan owner sangat komunikatif.',
      ],
    ];
    for (const r of demoReviews) {
      await client.query(
        `INSERT INTO "Reviews" (
          review_id, user_id, order_id, rental_id, rating, review_desc
        ) VALUES ($1, $2, $3, $4, $5, $6)
        ON CONFLICT (review_id) DO NOTHING`,
        r,
      );
    }

    // 8. Expanded Realistic Demo Reviewers, COMPLETED Transactions & Reviews (idempotent)
    const demoReviewers = [
      ['11111111-1111-4111-8111-111111111104', 'andi_pratama', 'andi.pratama@demo.loopy.id', 'Andi Pratama'],
      ['11111111-1111-4111-8111-111111111105', 'nadia_putri', 'nadia.putri@demo.loopy.id', 'Nadia Putri'],
      ['11111111-1111-4111-8111-111111111106', 'rizky_ramadhan', 'rizky.ramadhan@demo.loopy.id', 'Rizky Ramadhan'],
      ['11111111-1111-4111-8111-111111111107', 'siti_aisyah', 'siti.aisyah@demo.loopy.id', 'Siti Aisyah'],
    ];
    for (const [uid, uname, email, fullName] of demoReviewers) {
      await client.query(
        `INSERT INTO "Users" (user_id, username, email, password_hash, name, role)
         VALUES ($1, $2, $3, $4, $5, 'USER')
         ON CONFLICT (user_id) DO NOTHING`,
        [uid, uname, email, '$2b$10$DemoHashPlaceholderOnlyForSeededReviewers000000000000', fullName],
      );
    }

    const expandedReviews = [
      // [idx, kind ('ORDER'|'RENTAL'), itemId, ownerId, buyerId, price, rating, desc]
      ['11', 'RENTAL', '22222222-2222-4222-8222-222222222201', '11111111-1111-4111-8111-111111111101', '11111111-1111-4111-8111-111111111104', 150000, 5, 'Kamera Fujifilm X-T30 II sangat terawat, hasil foto tajam dan baterai awet.'],
      ['12', 'RENTAL', '22222222-2222-4222-8222-222222222201', '11111111-1111-4111-8111-111111111101', '11111111-1111-4111-8111-111111111105', 150000, 4, 'Pengambilan barang mudah dan owner ramah.'],
      ['13', 'RENTAL', '22222222-2222-4222-8222-222222222201', '11111111-1111-4111-8111-111111111101', '11111111-1111-4111-8111-111111111106', 150000, 5, 'Cocok untuk liputan acara kampus, kondisi mulus seperti baru.'],

      ['14', 'ORDER', '22222222-2222-4222-8222-222222222202', '11111111-1111-4111-8111-111111111101', '11111111-1111-4111-8111-111111111105', 1150000, 5, 'Instax Mini 12 berfungsi normal, warna bagus dan packing aman.'],
      ['15', 'ORDER', '22222222-2222-4222-8222-222222222202', '11111111-1111-4111-8111-111111111101', '11111111-1111-4111-8111-111111111107', 1150000, 4, 'Barang original sesuai deskripsi, proses cepat.'],
      ['16', 'ORDER', '22222222-2222-4222-8222-222222222202', '11111111-1111-4111-8111-111111111101', '11111111-1111-4111-8111-111111111104', 1150000, 5, 'Sangat puas, langsung dicoba dan hasilnya mantap.'],

      ['17', 'RENTAL', '22222222-2222-4222-8222-222222222203', '11111111-1111-4111-8111-111111111102', '11111111-1111-4111-8111-111111111104', 85000, 5, 'Sepeda Polygon nyaman dipakai gowes akhir pekan, rem pakem.'],
      ['18', 'RENTAL', '22222222-2222-4222-8222-222222222203', '11111111-1111-4111-8111-111111111102', '11111111-1111-4111-8111-111111111106', 85000, 4, 'Suspensi empuk dan bersih saat diambil.'],
      ['19', 'RENTAL', '22222222-2222-4222-8222-222222222203', '11111111-1111-4111-8111-111111111102', '11111111-1111-4111-8111-111111111107', 85000, 5, 'Harga sewa terjangkau dan pemilik sangat membantu.'],

      ['20', 'ORDER', '22222222-2222-4222-8222-222222222204', '11111111-1111-4111-8111-111111111102', '11111111-1111-4111-8111-111111111106', 950000, 5, 'DualSense responsif, haptic feedback terasa mantap.'],
      ['21', 'RENTAL', '22222222-2222-4222-8222-222222222204', '11111111-1111-4111-8111-111111111102', '11111111-1111-4111-8111-111111111104', 50000, 4, 'Enak buat main bareng teman, tombol tidak ada yang macet.'],
      ['22', 'RENTAL', '22222222-2222-4222-8222-222222222204', '11111111-1111-4111-8111-111111111102', '11111111-1111-4111-8111-111111111105', 50000, 5, 'Koneksi stabil dan baterai tahan lama.'],

      ['23', 'RENTAL', '22222222-2222-4222-8222-222222222205', '11111111-1111-4111-8111-111111111103', '11111111-1111-4111-8111-111111111105', 120000, 5, 'Proyektor Epson terang dan jelas untuk presentasi kelas.'],
      ['24', 'RENTAL', '22222222-2222-4222-8222-222222222205', '11111111-1111-4111-8111-111111111103', '11111111-1111-4111-8111-111111111107', 120000, 4, 'Kabel HDMI lengkap dan mudah dipasang.'],
      ['25', 'RENTAL', '22222222-2222-4222-8222-222222222205', '11111111-1111-4111-8111-111111111103', '11111111-1111-4111-8111-111111111104', 120000, 5, 'Sangat membantu acara nobar, gambar tajam.'],

      ['26', 'ORDER', '22222222-2222-4222-8222-222222222206', '11111111-1111-4111-8111-111111111103', '11111111-1111-4111-8111-111111111107', 1450000, 5, 'Tenda Naturehike ringan dan tahan hujan, puas banget.'],
      ['27', 'RENTAL', '22222222-2222-4222-8222-222222222206', '11111111-1111-4111-8111-111111111103', '11111111-1111-4111-8111-111111111104', 65000, 4, 'Pemasangan praktis untuk camping 2 orang.'],
      ['28', 'RENTAL', '22222222-2222-4222-8222-222222222206', '11111111-1111-4111-8111-111111111103', '11111111-1111-4111-8111-111111111106', 65000, 5, 'Kondisi bersih, tidak ada sobek sama sekali.'],

      ['29', 'RENTAL', '33333333-3333-4333-8333-333333333301', NAJMI_ID, '11111111-1111-4111-8111-111111111104', 90000, 5, 'Noise cancelling Sony WH-1000XM5 juara, nyaman dipakai kerja.'],
      ['30', 'RENTAL', '33333333-3333-4333-8333-333333333301', NAJMI_ID, '11111111-1111-4111-8111-111111111105', 90000, 4, 'Suara jernih dan earpad bersih.'],
      ['31', 'RENTAL', '33333333-3333-4333-8333-333333333301', NAJMI_ID, '11111111-1111-4111-8111-111111111107', 90000, 5, 'Baterai awet seharian, sangat recommended.'],

      ['32', 'ORDER', '33333333-3333-4333-8333-333333333302', NAJMI_ID, '11111111-1111-4111-8111-111111111105', 1200000, 4, 'Keychron K2 enak buat mengetik, backlight berfungsi baik.'],
      ['33', 'ORDER', '33333333-3333-4333-8333-333333333302', NAJMI_ID, '11111111-1111-4111-8111-111111111106', 1200000, 5, 'Barang mulus lengkap dengan kabel dan keycap puller.'],

      ['34', 'ORDER', '33333333-3333-4333-8333-333333333303', NAJMI_ID, '11111111-1111-4111-8111-111111111104', 2500000, 5, 'Tas Peak Design muat banyak perlengkapan kamera, bahan kokoh.'],
      ['35', 'RENTAL', '33333333-3333-4333-8333-333333333303', NAJMI_ID, '11111111-1111-4111-8111-111111111105', 75000, 5, 'Kompartemen rapi dan nyaman dibawa traveling.'],
      ['36', 'RENTAL', '33333333-3333-4333-8333-333333333303', NAJMI_ID, '11111111-1111-4111-8111-111111111107', 75000, 4, 'Resleting lancar dan kondisi sangat bersih.'],

      ['37', 'RENTAL', '33333333-3333-4333-8333-333333333304', NAJMI_ID, '11111111-1111-4111-8111-111111111104', 110000, 4, 'Tenda Coleman luas untuk 4 orang, pas buat camping keluarga.'],
      ['38', 'RENTAL', '33333333-3333-4333-8333-333333333304', NAJMI_ID, '11111111-1111-4111-8111-111111111106', 110000, 5, 'Frame kuat dan tidak bocor saat gerimis.'],
    ];

    for (const [idx, kind, itemId, ownerId, buyerId, price, rating, desc] of expandedReviews) {
      const txId =
        kind === 'ORDER'
          ? `44444444-4444-4444-8444-4444444444${idx}`
          : `55555555-5555-4555-8555-5555555555${idx}`;
      const revId = `99999999-9999-4999-8999-9999999999${idx}`;

      if (kind === 'ORDER') {
        await client.query(
          `INSERT INTO "Orders" (
            order_id, item_id, buyer_id, owner_id, shipping_address,
            order_price, total_payment, order_status, payment_deadline
          ) VALUES ($1, $2, $3, $4, 'Jakarta Selatan', $5, $5, 'COMPLETED', NOW() - INTERVAL '3 days')
          ON CONFLICT (order_id) DO NOTHING`,
          [txId, itemId, buyerId, ownerId, price],
        );
        await client.query(
          `INSERT INTO "Reviews" (review_id, user_id, order_id, rental_id, rating, review_desc)
           VALUES ($1, $2, $3, NULL, $4, $5)
           ON CONFLICT (review_id) DO NOTHING`,
          [revId, buyerId, txId, rating, desc],
        );
      } else {
        await client.query(
          `INSERT INTO "Rentals" (
            rental_id, item_id, renter_id, owner_id, start_date, end_date,
            rental_price, total_payment, shipping_address, rental_status, payment_deadline
          ) VALUES (
            $1, $2, $3, $4, NOW() - INTERVAL '8 days', NOW() - INTERVAL '5 days',
            $5, $5, 'Jakarta Selatan', 'COMPLETED', NOW() - INTERVAL '7 days'
          ) ON CONFLICT (rental_id) DO NOTHING`,
          [txId, itemId, buyerId, ownerId, price],
        );
        await client.query(
          `INSERT INTO "Reviews" (review_id, user_id, order_id, rental_id, rating, review_desc)
           VALUES ($1, $2, NULL, $3, $4, $5)
           ON CONFLICT (review_id) DO NOTHING`,
          [revId, buyerId, txId, rating, desc],
        );
      }
    }

    await client.query('COMMIT');
  } catch (err) {
    await client.query('ROLLBACK');
    throw err;
  } finally {
    client.release();
  }

  console.log('SEED_NAJMI_OWNER_OK');
  await pool.end();
}

run().catch((err) => {
  console.error('SEED_ERR:', err.message);
  process.exit(1);
});

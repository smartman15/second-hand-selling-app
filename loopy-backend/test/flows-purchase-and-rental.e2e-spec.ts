import request from 'supertest';
import {
  ItemStatus,
  MeetupStatus,
  OrderStatus,
  RentalStatus,
} from '../src/common/enums/domain.enum.js';
import {
  BackendTestHarness,
  createInMemoryBackendHarness,
} from './helpers/in-memory-backend.harness.js';

interface Actor {
  userId: string;
  token: string;
}

async function registerActor(
  harness: BackendTestHarness,
  username: string,
  email: string,
  name: string,
  asAdmin = false,
): Promise<Actor> {
  const reg = await request(harness.app.getHttpServer())
    .post('/api/v1/auth/register')
    .send({ username, email, password: 'Password1!', name })
    .expect(201);

  const userId = reg.body.user.userId as string;
  if (!asAdmin) {
    return { userId, token: reg.body.accessToken as string };
  }

  harness.promoteToAdmin(userId);
  const login = await request(harness.app.getHttpServer())
    .post('/api/v1/auth/login')
    .send({ identifier: email, password: 'Password1!' })
    .expect(200);

  return { userId, token: login.body.accessToken as string };
}

function futureIsoDate(daysFromNow: number): string {
  const d = new Date();
  d.setUTCDate(d.getUTCDate() + daysFromNow);
  return d.toISOString().slice(0, 10);
}

describe('E2E Stage 2–3 (Maps/Storage/Items) & Flows 1–2 (Purchase & Rental)', () => {
  let harness: BackendTestHarness;

  beforeEach(async () => {
    harness = await createInMemoryBackendHarness();
  });

  afterEach(async () => {
    await harness.close();
  });

  it('Stage 2 & 3: exercises Maps, Item creation (BOTH 10% auto-calc), Specifications, and Storage Image upload + delete', async () => {
    const admin = await registerActor(
      harness,
      'admin_s2',
      'admin.s2@example.com',
      'Admin User',
      true,
    );
    const seller = await registerActor(
      harness,
      'seller_s2',
      'seller.s2@example.com',
      'Seller User',
    );

    const catRes = await request(harness.app.getHttpServer())
      .post('/api/v1/categories')
      .set('Authorization', `Bearer ${admin.token}`)
      .send({ categoryName: 'Cameras' })
      .expect(201);
    const categoryId = catRes.body.categoryId as string;

    const addrRes = await request(harness.app.getHttpServer())
      .post('/api/v1/users/me/addresses')
      .set('Authorization', `Bearer ${seller.token}`)
      .send({
        addressValue: 'Jl. Sudirman No. 1, Jakarta',
        latitude: -6.2088,
        longitude: 106.8456,
        placeId: 'N100001',
        isDefault: true,
      })
      .expect(201);
    const sellerAddressId = addrRes.body.addressId as string;

    // Maps endpoints
    const searchRes = await request(harness.app.getHttpServer())
      .get('/api/v1/maps/search?input=Sudirman')
      .set('Authorization', `Bearer ${seller.token}`)
      .expect(200);
    expect(searchRes.body[0].placeId).toBe('N100001');

    await request(harness.app.getHttpServer())
      .get('/api/v1/maps/autocomplete?input=Sudirman')
      .set('Authorization', `Bearer ${seller.token}`)
      .expect(200);

    const geocodeRes = await request(harness.app.getHttpServer())
      .get('/api/v1/maps/geocode?address=Sudirman')
      .set('Authorization', `Bearer ${seller.token}`)
      .expect(200);
    expect(geocodeRes.body.latitude).toBeCloseTo(-6.2088, 3);

    const distRes = await request(harness.app.getHttpServer())
      .get(
        `/api/v1/maps/distance?originAddressId=${sellerAddressId}&destLat=-6.1754&destLng=106.8272`,
      )
      .set('Authorization', `Bearer ${seller.token}`)
      .expect(200);
    expect(distRes.body.distanceMeters).toBe(5200);

    // Create BOTH item -> rentalPrice auto-calculated as 10% of originalPrice
    const itemRes = await request(harness.app.getHttpServer())
      .post('/api/v1/items')
      .set('Authorization', `Bearer ${seller.token}`)
      .send({
        categoryId,
        itemName: 'Sony A7 III Mirrorless',
        description: 'Well maintained camera body',
        condition: 'LIKE_NEW',
        originalPrice: 1500000,
        sellingPrice: 1200000,
        transactionType: 'BOTH',
      })
      .expect(201);
    const itemId = itemRes.body.itemId as string;
    expect(itemRes.body.rentalPrice).toBe(150000);

    // Shipping distance for item
    const shipDistRes = await request(harness.app.getHttpServer())
      .get(
        `/api/v1/maps/items/${itemId}/shipping-distance?addressId=${sellerAddressId}`,
      )
      .set('Authorization', `Bearer ${seller.token}`)
      .expect(200);
    expect(shipDistRes.body.distanceText).toBe('5.2 km');

    // Add & remove specification
    const specRes = await request(harness.app.getHttpServer())
      .post(`/api/v1/items/${itemId}/specifications`)
      .set('Authorization', `Bearer ${seller.token}`)
      .send({ specName: 'Sensor', specValue: '24.2MP Full-Frame' })
      .expect(201);
    const specId = specRes.body.specId as string;

    await request(harness.app.getHttpServer())
      .delete(`/api/v1/items/${itemId}/specifications/${specId}`)
      .set('Authorization', `Bearer ${seller.token}`)
      .expect(204);
    expect(harness.stores.specifications.size).toBe(0);

    // Upload 2 images & delete 1 -> verify DB row AND bucket object removal
    const up1 = await request(harness.app.getHttpServer())
      .post(`/api/v1/items/${itemId}/images/upload-url`)
      .set('Authorization', `Bearer ${seller.token}`)
      .send({
        mimeType: 'image/jpeg',
        fileSize: 120000,
      })
      .expect(201);
    const up2 = await request(harness.app.getHttpServer())
      .post(`/api/v1/items/${itemId}/images/upload-url`)
      .set('Authorization', `Bearer ${seller.token}`)
      .send({
        mimeType: 'image/png',
        fileSize: 140000,
      })
      .expect(201);

    const img1 = await request(harness.app.getHttpServer())
      .post(`/api/v1/items/${itemId}/images`)
      .set('Authorization', `Bearer ${seller.token}`)
      .send({ imageUrl: up1.body.publicUrl })
      .expect(201);
    await request(harness.app.getHttpServer())
      .post(`/api/v1/items/${itemId}/images`)
      .set('Authorization', `Bearer ${seller.token}`)
      .send({ imageUrl: up2.body.path })
      .expect(201);

    expect(harness.stores.itemImages.size).toBe(2);
    expect(harness.buckets.itemImages.size).toBe(2);

    await request(harness.app.getHttpServer())
      .delete(`/api/v1/items/${itemId}/images/${img1.body.imageId}`)
      .set('Authorization', `Bearer ${seller.token}`)
      .expect(204);

    expect(harness.stores.itemImages.size).toBe(1);
    expect(harness.buckets.itemImages.has(up1.body.path)).toBe(false);
    expect(harness.buckets.itemImages.has(up2.body.path)).toBe(true);
  });

  it('Flow 1: completes full item purchase lifecycle with meetup negotiation, private proof, verification, shipment, review, and notifications', async () => {
    const admin = await registerActor(
      harness,
      'admin_f1',
      'admin.f1@example.com',
      'Admin F1',
      true,
    );
    const seller = await registerActor(
      harness,
      'seller_f1',
      'seller.f1@example.com',
      'Seller F1',
    );
    const buyer = await registerActor(
      harness,
      'buyer_f1',
      'buyer.f1@example.com',
      'Buyer F1',
    );

    const catRes = await request(harness.app.getHttpServer())
      .post('/api/v1/categories')
      .set('Authorization', `Bearer ${admin.token}`)
      .send({ categoryName: 'Electronics' })
      .expect(201);

    const itemRes = await request(harness.app.getHttpServer())
      .post('/api/v1/items')
      .set('Authorization', `Bearer ${seller.token}`)
      .send({
        categoryId: catRes.body.categoryId,
        itemName: 'Mechanical Keyboard',
        description: 'Tactile switches',
        condition: 'GOOD',
        originalPrice: 1000000,
        sellingPrice: 750000,
        transactionType: 'SALE',
      })
      .expect(201);
    const itemId = itemRes.body.itemId as string;

    // Buyer searches and views detail
    const listRes = await request(harness.app.getHttpServer())
      .get('/api/v1/items?name=Keyboard')
      .expect(200);
    expect(listRes.body.items).toHaveLength(1);

    await request(harness.app.getHttpServer())
      .get(`/api/v1/items/${itemId}`)
      .expect(200);

    // Buyer creates order -> item RESERVED
    const orderRes = await request(harness.app.getHttpServer())
      .post('/api/v1/orders')
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({
        itemId,
        shippingAddress: 'Jl. Thamrin No. 10, Jakarta',
      })
      .expect(201);
    const orderId = orderRes.body.orderId as string;
    expect(orderRes.body.orderStatus).toBe(OrderStatus.PENDING_PAYMENT);
    expect(harness.stores.items.get(itemId)?.itemStatus).toBe(
      ItemStatus.RESERVED,
    );

    // Meetup negotiation: buyer proposes -> seller rejects -> seller counter-proposes -> buyer approves
    const prop1 = await request(harness.app.getHttpServer())
      .post(`/api/v1/orders/${orderId}/meetup/proposals`)
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({
        addressValue: 'Grand Indonesia Lobby',
        latitude: -6.195,
        longitude: 106.82,
      })
      .expect(201);

    await request(harness.app.getHttpServer())
      .patch(
        `/api/v1/orders/${orderId}/meetup/proposals/${prop1.body.proposalId}/reject`,
      )
      .set('Authorization', `Bearer ${seller.token}`)
      .expect(200);

    const prop2 = await request(harness.app.getHttpServer())
      .post(`/api/v1/orders/${orderId}/meetup/proposals`)
      .set('Authorization', `Bearer ${seller.token}`)
      .send({
        addressValue: 'FX Sudirman Atrium',
        latitude: -6.2246,
        longitude: 106.8038,
      })
      .expect(201);

    const approvedProp = await request(harness.app.getHttpServer())
      .patch(
        `/api/v1/orders/${orderId}/meetup/proposals/${prop2.body.proposalId}/approve`,
      )
      .set('Authorization', `Bearer ${buyer.token}`)
      .expect(200);
    expect(approvedProp.body.proposalStatus).toBe('APPROVED');
    expect(harness.stores.orders.get(orderId)?.meetupStatus).toBe(
      MeetupStatus.AGREED,
    );

    // Payment proof upload, submit, signed download URL, admin verify
    const proofUp = await request(harness.app.getHttpServer())
      .post('/api/v1/payments/proof-upload-url')
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({
        orderId,
        mimeType: 'image/png',
        fileSize: 80000,
      })
      .expect(201);

    const payRes = await request(harness.app.getHttpServer())
      .post('/api/v1/payments')
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({
        orderId,
        paymentMethod: 'BANK_TRANSFER',
        paymentAmount: 750000,
        proofUrl: proofUp.body.path,
      })
      .expect(201);
    const paymentId = payRes.body.paymentId as string;

    const dlRes = await request(harness.app.getHttpServer())
      .get(`/api/v1/payments/${paymentId}/proof-url`)
      .set('Authorization', `Bearer ${buyer.token}`)
      .expect(200);
    expect(dlRes.body.isLegacyUrl).toBe(false);
    expect(dlRes.body.signedUrl).toContain('payment-proofs');

    // Seller (owner) can also inspect the payment
    await request(harness.app.getHttpServer())
      .get(`/api/v1/payments/${paymentId}`)
      .set('Authorization', `Bearer ${seller.token}`)
      .expect(200);

    await request(harness.app.getHttpServer())
      .patch(`/api/v1/payments/${paymentId}/verify`)
      .set('Authorization', `Bearer ${admin.token}`)
      .expect(200);
    expect(harness.stores.orders.get(orderId)?.orderStatus).toBe(
      OrderStatus.PROCESSING,
    );
    expect(harness.stores.items.get(itemId)?.itemStatus).toBe(ItemStatus.SOLD);

    // Seller ships -> Buyer confirms receipt
    await request(harness.app.getHttpServer())
      .post(`/api/v1/orders/${orderId}/ship`)
      .set('Authorization', `Bearer ${seller.token}`)
      .send({ trackingNumber: 'JNE-001' })
      .expect(201);
    expect(harness.stores.orders.get(orderId)?.orderStatus).toBe(
      OrderStatus.SHIPPED,
    );

    await request(harness.app.getHttpServer())
      .post(`/api/v1/orders/${orderId}/confirm-received`)
      .set('Authorization', `Bearer ${buyer.token}`)
      .expect(201);
    expect(harness.stores.orders.get(orderId)?.orderStatus).toBe(
      OrderStatus.COMPLETED,
    );

    // Buyer reviews -> visible on item reviews
    await request(harness.app.getHttpServer())
      .post('/api/v1/reviews')
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({ orderId, rating: 5, reviewDesc: 'Great condition!' })
      .expect(201);

    const itemReviews = await request(harness.app.getHttpServer())
      .get(`/api/v1/items/${itemId}/reviews`)
      .expect(200);
    expect(itemReviews.body.totalReviews).toBe(1);
    expect(itemReviews.body.averageRating).toBe(5);

    // Notifications: verify unread exist, mark single read, then mark all read
    const buyerNotifs = await request(harness.app.getHttpServer())
      .get('/api/v1/notifications?unreadOnly=true')
      .set('Authorization', `Bearer ${buyer.token}`)
      .expect(200);
    expect(buyerNotifs.body.length).toBeGreaterThan(0);

    await request(harness.app.getHttpServer())
      .patch(`/api/v1/notifications/${buyerNotifs.body[0].notificationId}/read`)
      .set('Authorization', `Bearer ${buyer.token}`)
      .expect(200);

    const sellerNotifs = await request(harness.app.getHttpServer())
      .get('/api/v1/notifications?unreadOnly=true')
      .set('Authorization', `Bearer ${seller.token}`)
      .expect(200);
    expect(sellerNotifs.body.length).toBeGreaterThan(0);

    const readAllRes = await request(harness.app.getHttpServer())
      .patch('/api/v1/notifications/read-all')
      .set('Authorization', `Bearer ${seller.token}`)
      .expect(200);
    expect(readAllRes.body.updatedCount).toBe(sellerNotifs.body.length);
  });

  it('Flow 2: completes on-time 3-day item rental lifecycle with 0 penalties and review', async () => {
    const admin = await registerActor(
      harness,
      'admin_f2',
      'admin.f2@example.com',
      'Admin F2',
      true,
    );
    const owner = await registerActor(
      harness,
      'owner_f2',
      'owner.f2@example.com',
      'Owner F2',
    );
    const renter = await registerActor(
      harness,
      'renter_f2',
      'renter.f2@example.com',
      'Renter F2',
    );

    const catRes = await request(harness.app.getHttpServer())
      .post('/api/v1/categories')
      .set('Authorization', `Bearer ${admin.token}`)
      .send({ categoryName: 'Outdoor' })
      .expect(201);

    const itemRes = await request(harness.app.getHttpServer())
      .post('/api/v1/items')
      .set('Authorization', `Bearer ${owner.token}`)
      .send({
        categoryId: catRes.body.categoryId,
        itemName: 'Camping Tent 4P',
        description: 'Waterproof tent',
        condition: 'LIKE_NEW',
        originalPrice: 1000000,
        transactionType: 'RENT',
      })
      .expect(201);
    const itemId = itemRes.body.itemId as string;
    expect(itemRes.body.rentalPrice).toBe(100000);

    const startDate = futureIsoDate(2);
    const endDate = futureIsoDate(5); // 3 days

    const availRes = await request(harness.app.getHttpServer())
      .get(
        `/api/v1/items/${itemId}/availability?startDate=${startDate}&endDate=${endDate}`,
      )
      .expect(200);
    expect(availRes.body.available).toBe(true);

    // Create 3-day rental -> totalPayment = 3 * 100000 = 300000
    const rentalRes = await request(harness.app.getHttpServer())
      .post('/api/v1/rentals')
      .set('Authorization', `Bearer ${renter.token}`)
      .send({
        itemId,
        startDate,
        endDate,
        shippingAddress: 'Jl. Kemang Raya No. 5, Jakarta',
      })
      .expect(201);
    const rentalId = rentalRes.body.rentalId as string;
    expect(rentalRes.body.totalPayment).toBe(300000);

    // Meetup proposal + approve
    const prop = await request(harness.app.getHttpServer())
      .post(`/api/v1/rentals/${rentalId}/meetup/proposals`)
      .set('Authorization', `Bearer ${renter.token}`)
      .send({
        addressValue: 'Kemang Village Mall',
        latitude: -6.2607,
        longitude: 106.8132,
      })
      .expect(201);

    await request(harness.app.getHttpServer())
      .patch(
        `/api/v1/rentals/${rentalId}/meetup/proposals/${prop.body.proposalId}/approve`,
      )
      .set('Authorization', `Bearer ${owner.token}`)
      .expect(200);

    // Payment upload, submit, verify
    const proofUp = await request(harness.app.getHttpServer())
      .post('/api/v1/payments/proof-upload-url')
      .set('Authorization', `Bearer ${renter.token}`)
      .send({
        rentalId,
        mimeType: 'image/jpeg',
        fileSize: 50000,
      })
      .expect(201);

    const payRes = await request(harness.app.getHttpServer())
      .post('/api/v1/payments')
      .set('Authorization', `Bearer ${renter.token}`)
      .send({
        rentalId,
        paymentMethod: 'QRIS',
        paymentAmount: 300000,
        proofUrl: proofUp.body.path,
      })
      .expect(201);

    await request(harness.app.getHttpServer())
      .patch(`/api/v1/payments/${payRes.body.paymentId}/verify`)
      .set('Authorization', `Bearer ${admin.token}`)
      .expect(200);
    expect(harness.stores.rentals.get(rentalId)?.rentalStatus).toBe(
      RentalStatus.PROCESSING,
    );

    // Owner ships -> Renter confirms receipt (ACTIVE, item RENTED)
    await request(harness.app.getHttpServer())
      .post(`/api/v1/rentals/${rentalId}/ship`)
      .set('Authorization', `Bearer ${owner.token}`)
      .send({ trackingNumber: 'SICEPAT-100' })
      .expect(201);

    await request(harness.app.getHttpServer())
      .post(`/api/v1/rentals/${rentalId}/confirm-received`)
      .set('Authorization', `Bearer ${renter.token}`)
      .expect(201);
    expect(harness.stores.rentals.get(rentalId)?.rentalStatus).toBe(
      RentalStatus.ACTIVE,
    );
    expect(harness.stores.items.get(itemId)?.itemStatus).toBe(
      ItemStatus.RENTED,
    );

    // Renter submits return shipment -> Owner confirms return before endDate
    await request(harness.app.getHttpServer())
      .post(`/api/v1/rentals/${rentalId}/return-shipment`)
      .set('Authorization', `Bearer ${renter.token}`)
      .send({ trackingNumber: 'SICEPAT-RET-100' })
      .expect(201);

    await request(harness.app.getHttpServer())
      .post(`/api/v1/rentals/${rentalId}/confirm-return`)
      .set('Authorization', `Bearer ${owner.token}`)
      .expect(201);

    expect(harness.stores.penalties.size).toBe(0);
    expect(harness.stores.rentals.get(rentalId)?.rentalStatus).toBe(
      RentalStatus.COMPLETED,
    );
    expect(harness.stores.items.get(itemId)?.itemStatus).toBe(
      ItemStatus.AVAILABLE,
    );

    // Renter reviews
    await request(harness.app.getHttpServer())
      .post('/api/v1/reviews')
      .set('Authorization', `Bearer ${renter.token}`)
      .send({ rentalId, rating: 5, reviewDesc: 'Clean tent!' })
      .expect(201);
  });
});

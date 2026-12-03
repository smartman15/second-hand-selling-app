import request from 'supertest';
import {
  CancellationRequestStatus,
  ExtensionStatus,
  ItemStatus,
  MeetupStatus,
  OrderStatus,
  PenaltyPaymentStatus,
  RefundStatus,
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

function isoDateOffset(daysFromNow: number): string {
  const d = new Date();
  d.setUTCDate(d.getUTCDate() + daysFromNow);
  return d.toISOString().slice(0, 10);
}

async function createActiveRental(
  harness: BackendTestHarness,
  admin: Actor,
  owner: Actor,
  renter: Actor,
  categoryId: string,
  startOffsetDays: number,
  endOffsetDays: number,
): Promise<{ itemId: string; rentalId: string; paymentId: string }> {
  const itemRes = await request(harness.app.getHttpServer())
    .post('/api/v1/items')
    .set('Authorization', `Bearer ${owner.token}`)
    .send({
      categoryId,
      itemName: 'Projector HD',
      description: 'Portable projector',
      condition: 'LIKE_NEW',
      originalPrice: 1000000,
      transactionType: 'RENT',
    })
    .expect(201);
  const itemId = itemRes.body.itemId as string;

  const rentalRes = await request(harness.app.getHttpServer())
    .post('/api/v1/rentals')
    .set('Authorization', `Bearer ${renter.token}`)
    .send({
      itemId,
      startDate: isoDateOffset(startOffsetDays),
      endDate: isoDateOffset(endOffsetDays),
      shippingAddress: 'Jl. Senopati No. 8, Jakarta',
    })
    .expect(201);
  const rentalId = rentalRes.body.rentalId as string;
  const totalPayment = rentalRes.body.totalPayment as number;

  const prop = await request(harness.app.getHttpServer())
    .post(`/api/v1/rentals/${rentalId}/meetup/proposals`)
    .set('Authorization', `Bearer ${renter.token}`)
    .send({
      addressValue: 'Senopati Coffee Hub',
      latitude: -6.23,
      longitude: 106.81,
    })
    .expect(201);

  await request(harness.app.getHttpServer())
    .patch(
      `/api/v1/rentals/${rentalId}/meetup/proposals/${prop.body.proposalId}/approve`,
    )
    .set('Authorization', `Bearer ${owner.token}`)
    .expect(200);

  const proofUp = await request(harness.app.getHttpServer())
    .post('/api/v1/payments/proof-upload-url')
    .set('Authorization', `Bearer ${renter.token}`)
    .send({ rentalId, mimeType: 'image/png', fileSize: 60000 })
    .expect(201);

  const payRes = await request(harness.app.getHttpServer())
    .post('/api/v1/payments')
    .set('Authorization', `Bearer ${renter.token}`)
    .send({
      rentalId,
      paymentMethod: 'QRIS',
      paymentAmount: totalPayment,
      proofUrl: proofUp.body.path,
    })
    .expect(201);
  const paymentId = payRes.body.paymentId as string;

  await request(harness.app.getHttpServer())
    .patch(`/api/v1/payments/${paymentId}/verify`)
    .set('Authorization', `Bearer ${admin.token}`)
    .expect(200);

  await request(harness.app.getHttpServer())
    .post(`/api/v1/rentals/${rentalId}/ship`)
    .set('Authorization', `Bearer ${owner.token}`)
    .send({ trackingNumber: 'ANTERAJA-11' })
    .expect(201);

  await request(harness.app.getHttpServer())
    .post(`/api/v1/rentals/${rentalId}/confirm-received`)
    .set('Authorization', `Bearer ${renter.token}`)
    .expect(201);

  return { itemId, rentalId, paymentId };
}

describe('E2E Flows 3–6 (Extensions, Late Penalties, Cancellations/Refunds, Negative & Authz)', () => {
  let harness: BackendTestHarness;

  beforeEach(async () => {
    harness = await createInMemoryBackendHarness();
  });

  afterEach(async () => {
    await harness.close();
  });

  it('Flow 3: handles rental extension cancellation, approval, payment, and rental endDate/totalPayment update', async () => {
    const admin = await registerActor(
      harness,
      'admin_f3',
      'admin.f3@example.com',
      'Admin F3',
      true,
    );
    const owner = await registerActor(
      harness,
      'owner_f3',
      'owner.f3@example.com',
      'Owner F3',
    );
    const renter = await registerActor(
      harness,
      'renter_f3',
      'renter.f3@example.com',
      'Renter F3',
    );

    const cat = await request(harness.app.getHttpServer())
      .post('/api/v1/categories')
      .set('Authorization', `Bearer ${admin.token}`)
      .send({ categoryName: 'AudioVisual' })
      .expect(201);

    const { rentalId } = await createActiveRental(
      harness,
      admin,
      owner,
      renter,
      cat.body.categoryId,
      1,
      3, // 2 days -> totalPayment 200,000
    );

    // Request first extension and cancel it
    const ext1 = await request(harness.app.getHttpServer())
      .post(`/api/v1/rentals/${rentalId}/extensions`)
      .set('Authorization', `Bearer ${renter.token}`)
      .send({ requestedEndDate: isoDateOffset(4) })
      .expect(201);

    const cancelledExt = await request(harness.app.getHttpServer())
      .patch(`/api/v1/extensions/${ext1.body.extensionId}/cancel`)
      .set('Authorization', `Bearer ${renter.token}`)
      .expect(200);
    expect(cancelledExt.body.extensionStatus).toBe(ExtensionStatus.CANCELLED);

    // Request 2-day extension -> owner approves -> renter pays -> admin verifies
    const newEndDate = isoDateOffset(5);
    const ext2 = await request(harness.app.getHttpServer())
      .post(`/api/v1/rentals/${rentalId}/extensions`)
      .set('Authorization', `Bearer ${renter.token}`)
      .send({ requestedEndDate: newEndDate })
      .expect(201);
    expect(ext2.body.additionalCost).toBe(200000);

    const approvedExt = await request(harness.app.getHttpServer())
      .patch(`/api/v1/extensions/${ext2.body.extensionId}/decision`)
      .set('Authorization', `Bearer ${owner.token}`)
      .send({ decision: ExtensionStatus.APPROVED })
      .expect(200);
    expect(approvedExt.body.extensionStatus).toBe(ExtensionStatus.APPROVED);

    const extProof = await request(harness.app.getHttpServer())
      .post('/api/v1/payments/proof-upload-url')
      .set('Authorization', `Bearer ${renter.token}`)
      .send({
        rentalExtensionId: ext2.body.extensionId,
        mimeType: 'image/png',
        fileSize: 40000,
      })
      .expect(201);

    const extPay = await request(harness.app.getHttpServer())
      .post(`/api/v1/extensions/${ext2.body.extensionId}/payment`)
      .set('Authorization', `Bearer ${renter.token}`)
      .send({
        paymentMethod: 'BANK_TRANSFER',
        proofUrl: extProof.body.path,
      })
      .expect(201);

    // Owner can also view extension payment proof details (Plan 1 Task 2 fix)
    await request(harness.app.getHttpServer())
      .get(`/api/v1/payments/${extPay.body.paymentId}`)
      .set('Authorization', `Bearer ${owner.token}`)
      .expect(200);

    await request(harness.app.getHttpServer())
      .patch(`/api/v1/payments/${extPay.body.paymentId}/verify`)
      .set('Authorization', `Bearer ${admin.token}`)
      .expect(200);

    const updatedRental = await request(harness.app.getHttpServer())
      .get(`/api/v1/rentals/${rentalId}`)
      .set('Authorization', `Bearer ${renter.token}`)
      .expect(200);
    expect(String(updatedRental.body.endDate).slice(0, 10)).toBe(newEndDate);
    expect(updatedRental.body.totalPayment).toBe(400000);
  });

  it('Flow 4: enforces late return 5%/hr penalty gate, blocks premature review, and completes rental after penalty verification', async () => {
    const admin = await registerActor(
      harness,
      'admin_f4',
      'admin.f4@example.com',
      'Admin F4',
      true,
    );
    const owner = await registerActor(
      harness,
      'owner_f4',
      'owner.f4@example.com',
      'Owner F4',
    );
    const renter = await registerActor(
      harness,
      'renter_f4',
      'renter.f4@example.com',
      'Renter F4',
    );

    const cat = await request(harness.app.getHttpServer())
      .post('/api/v1/categories')
      .set('Authorization', `Bearer ${admin.token}`)
      .send({ categoryName: 'Tools' })
      .expect(201);

    const { itemId, rentalId } = await createActiveRental(
      harness,
      admin,
      owner,
      renter,
      cat.body.categoryId,
      1,
      3,
    );

    // Move rental endDate 2 days into the past to simulate overdue active rental
    const rentalRow = harness.stores.rentals.get(rentalId)!;
    const pastEnd = new Date();
    pastEnd.setUTCDate(pastEnd.getUTCDate() - 2);
    pastEnd.setUTCHours(0, 0, 0, 0);
    rentalRow.endDate = pastEnd;

    const penSummary = await request(harness.app.getHttpServer())
      .get(`/api/v1/rentals/${rentalId}/penalty`)
      .set('Authorization', `Bearer ${renter.token}`)
      .expect(200);
    expect(penSummary.body.isCurrentlyOverdue).toBe(true);
    expect(penSummary.body.estimatedLateHours).toBeGreaterThan(0);
    expect(penSummary.body.estimatedPenaltyAmount).toBe(
      penSummary.body.estimatedLateHours * (Number(rentalRow.rentalPrice) * 0.05),
    );

    // Renter submits return shipment -> Owner confirms return
    await request(harness.app.getHttpServer())
      .post(`/api/v1/rentals/${rentalId}/return-shipment`)
      .set('Authorization', `Bearer ${renter.token}`)
      .send({ trackingNumber: 'RET-LATE-1' })
      .expect(201);

    await request(harness.app.getHttpServer())
      .post(`/api/v1/rentals/${rentalId}/confirm-return`)
      .set('Authorization', `Bearer ${owner.token}`)
      .expect(201);

    // Rental stays RETURNED, item stays RENTED, UNPAID penalty created, review blocked (409)
    expect(harness.stores.rentals.get(rentalId)?.rentalStatus).toBe(
      RentalStatus.RETURNED,
    );
    expect(harness.stores.items.get(itemId)?.itemStatus).toBe(
      ItemStatus.RENTED,
    );
    const createdPenalties = [...harness.stores.penalties.values()].filter(
      (p) => p.rentalId === rentalId,
    );
    expect(createdPenalties).toHaveLength(1);
    expect(createdPenalties[0].paymentStatus).toBe(PenaltyPaymentStatus.UNPAID);

    await request(harness.app.getHttpServer())
      .post('/api/v1/reviews')
      .set('Authorization', `Bearer ${renter.token}`)
      .send({ rentalId, rating: 4, reviewDesc: 'Premature review' })
      .expect(409);

    // Renter pays penalty -> Admin verifies -> penalty PAID, rental COMPLETED, item AVAILABLE
    const penProof = await request(harness.app.getHttpServer())
      .post('/api/v1/payments/proof-upload-url')
      .set('Authorization', `Bearer ${renter.token}`)
      .send({
        penaltyId: createdPenalties[0].penaltyId,
        mimeType: 'image/jpeg',
        fileSize: 45000,
      })
      .expect(201);

    const penPay = await request(harness.app.getHttpServer())
      .post(`/api/v1/rentals/${rentalId}/penalty/payment`)
      .set('Authorization', `Bearer ${renter.token}`)
      .send({
        paymentMethod: 'QRIS',
        proofUrl: penProof.body.path,
      })
      .expect(201);

    // Owner can view penalty payment (Plan 1 Task 2 fix)
    await request(harness.app.getHttpServer())
      .get(`/api/v1/payments/${penPay.body.paymentId}`)
      .set('Authorization', `Bearer ${owner.token}`)
      .expect(200);

    await request(harness.app.getHttpServer())
      .patch(`/api/v1/payments/${penPay.body.paymentId}/verify`)
      .set('Authorization', `Bearer ${admin.token}`)
      .expect(200);

    expect(
      harness.stores.penalties.get(createdPenalties[0].penaltyId)?.paymentStatus,
    ).toBe(PenaltyPaymentStatus.PAID);
    expect(harness.stores.rentals.get(rentalId)?.rentalStatus).toBe(
      RentalStatus.COMPLETED,
    );
    expect(harness.stores.items.get(itemId)?.itemStatus).toBe(
      ItemStatus.AVAILABLE,
    );

    // Review now succeeds
    await request(harness.app.getHttpServer())
      .post('/api/v1/reviews')
      .set('Authorization', `Bearer ${renter.token}`)
      .send({ rentalId, rating: 5, reviewDesc: 'Fair penalty process' })
      .expect(201);
  });

  it('Flow 5: handles unpaid auto-cancel, paid refund fail (stays CANCELLED), and paid refund complete (REFUNDED)', async () => {
    const admin = await registerActor(
      harness,
      'admin_f5',
      'admin.f5@example.com',
      'Admin F5',
      true,
    );
    const seller = await registerActor(
      harness,
      'seller_f5',
      'seller.f5@example.com',
      'Seller F5',
    );
    const buyer = await registerActor(
      harness,
      'buyer_f5',
      'buyer.f5@example.com',
      'Buyer F5',
    );

    const cat = await request(harness.app.getHttpServer())
      .post('/api/v1/categories')
      .set('Authorization', `Bearer ${admin.token}`)
      .send({ categoryName: 'Fashion' })
      .expect(201);

    const saleItem = await request(harness.app.getHttpServer())
      .post('/api/v1/items')
      .set('Authorization', `Bearer ${seller.token}`)
      .send({
        categoryId: cat.body.categoryId,
        itemName: 'Denim Jacket',
        description: 'Vintage jacket',
        condition: 'GOOD',
        originalPrice: 500000,
        sellingPrice: 350000,
        transactionType: 'SALE',
      })
      .expect(201);
    const saleItemId = saleItem.body.itemId as string;

    // 5a) Unpaid order cancellation -> auto-APPROVED, order CANCELLED, item AVAILABLE, refund rejected (400)
    const unpaidOrder = await request(harness.app.getHttpServer())
      .post('/api/v1/orders')
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({
        itemId: saleItemId,
        shippingAddress: 'Jl. Menteng No. 3, Jakarta',
      })
      .expect(201);

    const unpaidCancel = await request(harness.app.getHttpServer())
      .post('/api/v1/cancellations')
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({
        orderId: unpaidOrder.body.orderId,
        cancellationReason: 'Changed my mind before paying',
      })
      .expect(201);
    expect(unpaidCancel.body.requestStatus).toBe(
      CancellationRequestStatus.APPROVED,
    );
    expect(
      harness.stores.orders.get(unpaidOrder.body.orderId)?.orderStatus,
    ).toBe(OrderStatus.CANCELLED);
    expect(harness.stores.items.get(saleItemId)?.itemStatus).toBe(
      ItemStatus.AVAILABLE,
    );

    await request(harness.app.getHttpServer())
      .post('/api/v1/refunds')
      .set('Authorization', `Bearer ${admin.token}`)
      .send({ cancellationId: unpaidCancel.body.cancellationId })
      .expect(400);

    // 5b) Paid PROCESSING order -> cancellation PENDING -> Admin approves -> Refund created & FAILED (order stays CANCELLED)
    const paidOrder = await request(harness.app.getHttpServer())
      .post('/api/v1/orders')
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({
        itemId: saleItemId,
        shippingAddress: 'Jl. Menteng No. 3, Jakarta',
      })
      .expect(201);
    const paidOrderId = paidOrder.body.orderId as string;

    const op = await request(harness.app.getHttpServer())
      .post(`/api/v1/orders/${paidOrderId}/meetup/proposals`)
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({
        addressValue: 'Plaza Indonesia',
        latitude: -6.193,
        longitude: 106.822,
      })
      .expect(201);
    await request(harness.app.getHttpServer())
      .patch(
        `/api/v1/orders/${paidOrderId}/meetup/proposals/${op.body.proposalId}/approve`,
      )
      .set('Authorization', `Bearer ${seller.token}`)
      .expect(200);

    const orderProof = await request(harness.app.getHttpServer())
      .post('/api/v1/payments/proof-upload-url')
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({ orderId: paidOrderId, mimeType: 'image/png', fileSize: 50000 })
      .expect(201);

    const orderPay = await request(harness.app.getHttpServer())
      .post('/api/v1/payments')
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({
        orderId: paidOrderId,
        paymentMethod: 'BANK_TRANSFER',
        paymentAmount: 350000,
        proofUrl: orderProof.body.path,
      })
      .expect(201);

    await request(harness.app.getHttpServer())
      .patch(`/api/v1/payments/${orderPay.body.paymentId}/verify`)
      .set('Authorization', `Bearer ${admin.token}`)
      .expect(200);

    const paidCancel = await request(harness.app.getHttpServer())
      .post('/api/v1/cancellations')
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({
        orderId: paidOrderId,
        cancellationReason: 'Need to cancel before shipment',
      })
      .expect(201);
    expect(paidCancel.body.requestStatus).toBe(
      CancellationRequestStatus.PENDING,
    );

    await request(harness.app.getHttpServer())
      .patch(`/api/v1/cancellations/${paidCancel.body.cancellationId}/decision`)
      .set('Authorization', `Bearer ${admin.token}`)
      .send({ decision: CancellationRequestStatus.APPROVED })
      .expect(200);
    expect(harness.stores.orders.get(paidOrderId)?.orderStatus).toBe(
      OrderStatus.CANCELLED,
    );
    expect(harness.stores.items.get(saleItemId)?.itemStatus).toBe(
      ItemStatus.AVAILABLE,
    );

    const refund1 = await request(harness.app.getHttpServer())
      .post('/api/v1/refunds')
      .set('Authorization', `Bearer ${admin.token}`)
      .send({
        cancellationId: paidCancel.body.cancellationId,
        refundDetails: { bank: 'BCA', account: '123456' },
      })
      .expect(201);
    expect(refund1.body.refundStatus).toBe(RefundStatus.PROCESSING);

    const failedRefund = await request(harness.app.getHttpServer())
      .patch(`/api/v1/refunds/${refund1.body.refundId}/fail`)
      .set('Authorization', `Bearer ${admin.token}`)
      .expect(200);
    expect(failedRefund.body.refundStatus).toBe(RefundStatus.FAILED);
    expect(harness.stores.orders.get(paidOrderId)?.orderStatus).toBe(
      OrderStatus.CANCELLED,
    );

    // 5c) Paid PROCESSING rental -> cancel -> approve -> complete refund -> rental REFUNDED
    const rentItem = await request(harness.app.getHttpServer())
      .post('/api/v1/items')
      .set('Authorization', `Bearer ${seller.token}`)
      .send({
        categoryId: cat.body.categoryId,
        itemName: 'Evening Gown',
        description: 'Formal rental',
        condition: 'LIKE_NEW',
        originalPrice: 1000000,
        transactionType: 'RENT',
      })
      .expect(201);

    const rentalRes = await request(harness.app.getHttpServer())
      .post('/api/v1/rentals')
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({
        itemId: rentItem.body.itemId,
        startDate: isoDateOffset(2),
        endDate: isoDateOffset(4),
        shippingAddress: 'Jl. Menteng No. 3, Jakarta',
      })
      .expect(201);
    const rentalId = rentalRes.body.rentalId as string;

    const rp = await request(harness.app.getHttpServer())
      .post(`/api/v1/rentals/${rentalId}/meetup/proposals`)
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({
        addressValue: 'Plaza Senayan',
        latitude: -6.225,
        longitude: 106.799,
      })
      .expect(201);
    await request(harness.app.getHttpServer())
      .patch(
        `/api/v1/rentals/${rentalId}/meetup/proposals/${rp.body.proposalId}/approve`,
      )
      .set('Authorization', `Bearer ${seller.token}`)
      .expect(200);

    const rProof = await request(harness.app.getHttpServer())
      .post('/api/v1/payments/proof-upload-url')
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({ rentalId, mimeType: 'image/png', fileSize: 50000 })
      .expect(201);

    const rPay = await request(harness.app.getHttpServer())
      .post('/api/v1/payments')
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({
        rentalId,
        paymentMethod: 'QRIS',
        paymentAmount: 200000,
        proofUrl: rProof.body.path,
      })
      .expect(201);

    await request(harness.app.getHttpServer())
      .patch(`/api/v1/payments/${rPay.body.paymentId}/verify`)
      .set('Authorization', `Bearer ${admin.token}`)
      .expect(200);

    const rCancel = await request(harness.app.getHttpServer())
      .post('/api/v1/cancellations')
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({
        rentalId,
        cancellationReason: 'Event was postponed',
      })
      .expect(201);

    await request(harness.app.getHttpServer())
      .patch(`/api/v1/cancellations/${rCancel.body.cancellationId}/decision`)
      .set('Authorization', `Bearer ${admin.token}`)
      .send({ decision: CancellationRequestStatus.APPROVED })
      .expect(200);

    const refund2 = await request(harness.app.getHttpServer())
      .post('/api/v1/refunds')
      .set('Authorization', `Bearer ${admin.token}`)
      .send({ cancellationId: rCancel.body.cancellationId })
      .expect(201);

    const completedRefund = await request(harness.app.getHttpServer())
      .patch(`/api/v1/refunds/${refund2.body.refundId}/complete`)
      .set('Authorization', `Bearer ${admin.token}`)
      .expect(200);
    expect(completedRefund.body.refundStatus).toBe(RefundStatus.COMPLETED);
    expect(harness.stores.rentals.get(rentalId)?.rentalStatus).toBe(
      RentalStatus.REFUNDED,
    );
  });

  it('Flow 6: enforces negative business rules, meetup superseding, deadlines, upload limits, and authorization matrix', async () => {
    const admin = await registerActor(
      harness,
      'admin_f6',
      'admin.f6@example.com',
      'Admin F6',
      true,
    );
    const owner = await registerActor(
      harness,
      'owner_f6',
      'owner.f6@example.com',
      'Owner F6',
    );
    const buyer = await registerActor(
      harness,
      'buyer_f6',
      'buyer.f6@example.com',
      'Buyer F6',
    );
    const outsider = await registerActor(
      harness,
      'outsider_f6',
      'outsider.f6@example.com',
      'Outsider F6',
    );

    const cat = await request(harness.app.getHttpServer())
      .post('/api/v1/categories')
      .set('Authorization', `Bearer ${admin.token}`)
      .send({ categoryName: 'Gadgets' })
      .expect(201);

    const missingItemId = '99999999-9999-4999-8999-999999999999';

    // Non-existent item -> 404
    await request(harness.app.getHttpServer())
      .post('/api/v1/orders')
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({
        itemId: missingItemId,
        shippingAddress: 'Jl. Kebon Jeruk No. 1, Jakarta',
      })
      .expect(404);

    const itemRes = await request(harness.app.getHttpServer())
      .post('/api/v1/items')
      .set('Authorization', `Bearer ${owner.token}`)
      .send({
        categoryId: cat.body.categoryId,
        itemName: 'Drone Mini',
        description: '4K foldable drone',
        condition: 'LIKE_NEW',
        originalPrice: 2000000,
        sellingPrice: 1600000,
        transactionType: 'BOTH',
      })
      .expect(201);
    const itemId = itemRes.body.itemId as string;

    // Owner buying or renting own item -> 400
    await request(harness.app.getHttpServer())
      .post('/api/v1/orders')
      .set('Authorization', `Bearer ${owner.token}`)
      .send({
        itemId,
        shippingAddress: 'Jl. Kebon Jeruk No. 1, Jakarta',
      })
      .expect(400);

    await request(harness.app.getHttpServer())
      .post('/api/v1/rentals')
      .set('Authorization', `Bearer ${owner.token}`)
      .send({
        itemId,
        startDate: isoDateOffset(2),
        endDate: isoDateOffset(4),
        shippingAddress: 'Jl. Kebon Jeruk No. 1, Jakarta',
      })
      .expect(400);

    // Upload validation: disallowed MIME (application/pdf) and >5MB -> 400
    await request(harness.app.getHttpServer())
      .post(`/api/v1/items/${itemId}/images/upload-url`)
      .set('Authorization', `Bearer ${owner.token}`)
      .send({ mimeType: 'application/pdf', fileSize: 10000 })
      .expect(400);

    await request(harness.app.getHttpServer())
      .post(`/api/v1/items/${itemId}/images/upload-url`)
      .set('Authorization', `Bearer ${owner.token}`)
      .send({ mimeType: 'image/png', fileSize: 6 * 1024 * 1024 })
      .expect(400);

    // Overlapping rental dates -> 409
    const r1 = await request(harness.app.getHttpServer())
      .post('/api/v1/rentals')
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({
        itemId,
        startDate: isoDateOffset(3),
        endDate: isoDateOffset(6),
        shippingAddress: 'Jl. Kebon Jeruk No. 1, Jakarta',
      })
      .expect(201);
    const rentalId = r1.body.rentalId as string;

    await request(harness.app.getHttpServer())
      .post('/api/v1/rentals')
      .set('Authorization', `Bearer ${outsider.token}`)
      .send({
        itemId,
        startDate: isoDateOffset(5),
        endDate: isoDateOffset(8),
        shippingAddress: 'Jl. Kebon Jeruk No. 2, Jakarta',
      })
      .expect(409);

    // Active rental blocks owner from mutating pricing/transactionType or deactivating item -> 409
    await request(harness.app.getHttpServer())
      .patch(`/api/v1/items/${itemId}`)
      .set('Authorization', `Bearer ${owner.token}`)
      .send({ sellingPrice: 1500000 })
      .expect(409);

    await request(harness.app.getHttpServer())
      .delete(`/api/v1/items/${itemId}`)
      .set('Authorization', `Bearer ${owner.token}`)
      .expect(409);

    // Paying before meet-up agreed -> 409 on both upload-url and POST /payments
    await request(harness.app.getHttpServer())
      .post('/api/v1/payments/proof-upload-url')
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({ rentalId, mimeType: 'image/png', fileSize: 50000 })
      .expect(409);

    await request(harness.app.getHttpServer())
      .post('/api/v1/payments')
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({
        rentalId,
        paymentMethod: 'QRIS',
        paymentAmount: 600000,
        proofUrl: `payments/${buyer.userId}/proof.png`,
      })
      .expect(409);

    // Proposer self-approving meetup -> 403
    const p1 = await request(harness.app.getHttpServer())
      .post(`/api/v1/rentals/${rentalId}/meetup/proposals`)
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({
        addressValue: 'Central Park Mall',
        latitude: -6.177,
        longitude: 106.79,
      })
      .expect(201);

    await request(harness.app.getHttpServer())
      .patch(
        `/api/v1/rentals/${rentalId}/meetup/proposals/${p1.body.proposalId}/approve`,
      )
      .set('Authorization', `Bearer ${buyer.token}`)
      .expect(403);

    // Approve p1, then replace with p2 -> p1 SUPERSEDED and meetupStatus reset to PROPOSED
    await request(harness.app.getHttpServer())
      .patch(
        `/api/v1/rentals/${rentalId}/meetup/proposals/${p1.body.proposalId}/approve`,
      )
      .set('Authorization', `Bearer ${owner.token}`)
      .expect(200);
    expect(harness.stores.rentals.get(rentalId)?.meetupStatus).toBe(
      MeetupStatus.AGREED,
    );

    const p2 = await request(harness.app.getHttpServer())
      .post(`/api/v1/rentals/${rentalId}/meetup/proposals`)
      .set('Authorization', `Bearer ${owner.token}`)
      .send({
        addressValue: 'Taman Anggrek Lobby',
        latitude: -6.178,
        longitude: 106.792,
      })
      .expect(201);
    expect(
      harness.stores.meetupProposals.get(p1.body.proposalId)?.proposalStatus,
    ).toBe('SUPERSEDED');
    expect(harness.stores.rentals.get(rentalId)?.meetupStatus).toBe(
      MeetupStatus.PROPOSED,
    );

    // Re-approve p2 so meetup is AGREED again
    await request(harness.app.getHttpServer())
      .patch(
        `/api/v1/rentals/${rentalId}/meetup/proposals/${p2.body.proposalId}/approve`,
      )
      .set('Authorization', `Bearer ${buyer.token}`)
      .expect(200);

    // Wrong paymentAmount -> 400
    await request(harness.app.getHttpServer())
      .post('/api/v1/payments')
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({
        rentalId,
        paymentMethod: 'QRIS',
        paymentAmount: 999,
        proofUrl: `payments/${buyer.userId}/proof.png`,
      })
      .expect(400);

    // Shipping an unpaid rental -> 409
    await request(harness.app.getHttpServer())
      .post(`/api/v1/rentals/${rentalId}/ship`)
      .set('Authorization', `Bearer ${owner.token}`)
      .send({ trackingNumber: 'TOO-EARLY' })
      .expect(409);

    // Reviewing before COMPLETED -> 409
    await request(harness.app.getHttpServer())
      .post('/api/v1/reviews')
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({ rentalId, rating: 5, reviewDesc: 'Too early' })
      .expect(409);

    // Outsider authorization isolation -> 403/404
    await request(harness.app.getHttpServer())
      .get(`/api/v1/rentals/${rentalId}`)
      .set('Authorization', `Bearer ${outsider.token}`)
      .expect(403);

    const buyerNotif = [...harness.stores.notifications.values()].find(
      (n) => n.userId === buyer.userId,
    );
    expect(buyerNotif).toBeDefined();
    await request(harness.app.getHttpServer())
      .patch(`/api/v1/notifications/${buyerNotif!.notificationId}/read`)
      .set('Authorization', `Bearer ${outsider.token}`)
      .expect(404);

    // Paying after 24h paymentDeadline -> 400 + auto-cancels rental
    const rentalRow = harness.stores.rentals.get(rentalId)!;
    rentalRow.paymentDeadline = new Date(Date.now() - 60_000);

    await request(harness.app.getHttpServer())
      .post('/api/v1/payments')
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({
        rentalId,
        paymentMethod: 'QRIS',
        paymentAmount: 600000,
        proofUrl: `payments/${buyer.userId}/proof.png`,
      })
      .expect(400);
    expect(harness.stores.rentals.get(rentalId)?.rentalStatus).toBe(
      RentalStatus.CANCELLED,
    );

    // Create an expired order and run Admin POST /api/v1/payments/expire-overdue
    const expOrder = await request(harness.app.getHttpServer())
      .post('/api/v1/orders')
      .set('Authorization', `Bearer ${buyer.token}`)
      .send({
        itemId,
        shippingAddress: 'Jl. Kebon Jeruk No. 1, Jakarta',
      })
      .expect(201);
    const expOrderId = expOrder.body.orderId as string;

    // Outsider cannot view order -> 403
    await request(harness.app.getHttpServer())
      .get(`/api/v1/orders/${expOrderId}`)
      .set('Authorization', `Bearer ${outsider.token}`)
      .expect(403);

    harness.stores.orders.get(expOrderId)!.paymentDeadline = new Date(
      Date.now() - 60_000,
    );

    const sweep = await request(harness.app.getHttpServer())
      .post('/api/v1/payments/expire-overdue')
      .set('Authorization', `Bearer ${admin.token}`)
      .expect(201);
    expect(sweep.body.cancelledOrders).toBe(1);
    expect(harness.stores.orders.get(expOrderId)?.orderStatus).toBe(
      OrderStatus.CANCELLED,
    );
    expect(harness.stores.items.get(itemId)?.itemStatus).toBe(
      ItemStatus.AVAILABLE,
    );
  });
});

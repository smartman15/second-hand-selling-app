import 'dotenv/config';
import { randomUUID } from 'node:crypto';
import { mkdir, writeFile } from 'node:fs/promises';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { NestFactory } from '@nestjs/core';
import { createClient } from '@supabase/supabase-js';
import { AppModule } from '../dist/app.module.js';
import { setupApp } from '../dist/common/setup-app.js';
import { PrismaService } from '../dist/prisma/prisma.service.js';

const REQUIRED_ENV_KEYS = [
  'DATABASE_URL',
  'SUPABASE_URL',
  'SUPABASE_SERVICE_ROLE_KEY',
  'JWT_SECRET',
  'JWT_REFRESH_SECRET',
];

const missingEnv = REQUIRED_ENV_KEYS.filter((k) => !process.env[k]?.trim());
if (missingEnv.length > 0) {
  console.error(`BLOCKED: missing required .env keys: ${missingEnv.join(', ')}`);
  process.exit(2);
}

// Valid 1x1 transparent PNG (67 bytes)
const TINY_PNG_BUFFER = Buffer.from(
  'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNkYAAAAAYAAjCB0C8AAAAASUVORK5CYII=',
  'base64',
);

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

function redactUrl(url) {
  if (!url || typeof url !== 'string') return url;
  return url.replace(/([?&](?:token|apikey|signature)=)[^&]+/gi, '$1<REDACTED>');
}

async function apiJson(baseUrl, path, { method = 'GET', token, body } = {}) {
  const headers = {};
  if (token) headers.Authorization = `Bearer ${token}`;
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  const res = await fetch(`${baseUrl}${path}`, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });
  const text = await res.text();
  let json = null;
  try {
    json = text ? JSON.parse(text) : null;
  } catch {
    json = text;
  }
  return { status: res.status, body: json };
}

async function main() {
  const runId = randomUUID().slice(0, 8);
  const itemImagesBucket =
    process.env.SUPABASE_BUCKET_ITEM_IMAGES?.trim() || 'item-images';
  const paymentProofsBucket =
    process.env.SUPABASE_BUCKET_PAYMENT_PROOFS?.trim() || 'payment-proofs';
  const supabaseUrl = process.env.SUPABASE_URL.trim().replace(/\/+$/, '');
  const supabase = createClient(
    supabaseUrl,
    process.env.SUPABASE_SERVICE_ROLE_KEY.trim(),
    { auth: { persistSession: false, autoRefreshToken: false } },
  );

  const results = [];
  const record = (name, status, details) => {
    results.push({ name, status, details });
    console.log(`[${status}] ${name} — ${details}`);
  };

  const created = {
    userIds: [],
    categoryIds: [],
    itemIds: [],
    orderIds: [],
    paymentIds: [],
    itemImagePaths: [],
    paymentProofPaths: [],
  };

  const app = await NestFactory.create(AppModule, {
    logger: ['error', 'warn'],
  });
  setupApp(app);
  await app.listen(0, '127.0.0.1');
  const address = app.getHttpServer().address();
  const baseUrl = `http://127.0.0.1:${address.port}/api/v1`;
  const prisma = app.get(PrismaService);

  try {
    // 1. Create isolated loopy_qa_* users
    const registerUser = async (roleLabel) => {
      const username = `loopy_qa_${roleLabel}_${runId}`;
      const email = `loopy_qa_${roleLabel}_${runId}@example.com`;
      const res = await apiJson(baseUrl, '/auth/register', {
        method: 'POST',
        body: {
          username,
          email,
          password: `QaPass!${runId}9`,
          name: `Loopy QA ${roleLabel} ${runId}`,
        },
      });
      if (res.status !== 201) {
        throw new Error(`Register ${roleLabel} failed: HTTP ${res.status}`);
      }
      created.userIds.push(res.body.user.userId);
      return {
        userId: res.body.user.userId,
        email,
        password: `QaPass!${runId}9`,
        token: res.body.accessToken,
      };
    };

    const seller = await registerUser('seller');
    const buyer = await registerUser('buyer');
    const admin = await registerUser('admin');

    await prisma.user.update({
      where: { userId: admin.userId },
      data: { role: 'ADMIN' },
    });
    const adminLogin = await apiJson(baseUrl, '/auth/login', {
      method: 'POST',
      body: { identifier: admin.email, password: admin.password },
    });
    if (adminLogin.status !== 200) {
      throw new Error(`Admin re-login failed: HTTP ${adminLogin.status}`);
    }
    admin.token = adminLogin.body.accessToken;
    record(
      'DB Connectivity & Isolated QA Users',
      'PASS',
      `Created 3 isolated loopy_qa_*_${runId} users in live PostgreSQL`,
    );

    // Create category & SALE item
    const catRes = await apiJson(baseUrl, '/categories', {
      method: 'POST',
      token: admin.token,
      body: { categoryName: `Loopy QA Cat ${runId}` },
    });
    if (catRes.status !== 201) {
      throw new Error(`Create category failed: HTTP ${catRes.status}`);
    }
    const categoryId = catRes.body.categoryId;
    created.categoryIds.push(categoryId);

    const itemRes = await apiJson(baseUrl, '/items', {
      method: 'POST',
      token: seller.token,
      body: {
        categoryId,
        itemName: `Loopy QA Item ${runId}`,
        description: 'Temporary live integration QA item',
        condition: 'LIKE_NEW',
        originalPrice: 500000,
        sellingPrice: 350000,
        transactionType: 'SALE',
      },
    });
    if (itemRes.status !== 201) {
      throw new Error(`Create item failed: HTTP ${itemRes.status}`);
    }
    const itemId = itemRes.body.itemId;
    created.itemIds.push(itemId);

    // 2. Priority 2 — Live Item Image Upload + DELETE (DB + Supabase Storage)
    const imgUpRes = await apiJson(baseUrl, `/items/${itemId}/images/upload-url`, {
      method: 'POST',
      token: seller.token,
      body: { mimeType: 'image/png', fileSize: TINY_PNG_BUFFER.length },
    });
    if (imgUpRes.status !== 201) {
      throw new Error(`Item image upload-url failed: HTTP ${imgUpRes.status}`);
    }
    const itemImagePath = imgUpRes.body.path;
    created.itemImagePaths.push(itemImagePath);

    const putImgRes = await fetch(imgUpRes.body.signedUrl, {
      method: 'PUT',
      headers: { 'Content-Type': 'image/png' },
      body: TINY_PNG_BUFFER,
    });
    if (!putImgRes.ok) {
      throw new Error(`PUT item image to Supabase failed: HTTP ${putImgRes.status}`);
    }

    const saveImgRes = await apiJson(baseUrl, `/items/${itemId}/images`, {
      method: 'POST',
      token: seller.token,
      body: { imageUrl: imgUpRes.body.publicUrl },
    });
    if (saveImgRes.status !== 201) {
      throw new Error(`Save item image metadata failed: HTTP ${saveImgRes.status}`);
    }
    const imageId = saveImgRes.body.imageId;

    const delImgRes = await apiJson(
      baseUrl,
      `/items/${itemId}/images/${imageId}`,
      { method: 'DELETE', token: seller.token },
    );
    const dbImgCount = await prisma.itemImage.count({ where: { itemId } });
    const listAfterDel = await supabase.storage
      .from(itemImagesBucket)
      .list(`items/${itemId}`);
    const fileName = itemImagePath.split('/').pop();
    const stillInBucket = (listAfterDel.data ?? []).some(
      (obj) => obj.name === fileName,
    );

    if (
      delImgRes.status === 204 &&
      dbImgCount === 0 &&
      !listAfterDel.error &&
      !stillInBucket
    ) {
      record(
        'Priority 2: DELETE Item Image (DB + Supabase item-images bucket)',
        'PASS',
        `HTTP 204, Item_Images count=0, Storage object removed from ${itemImagesBucket}`,
      );
    } else {
      record(
        'Priority 2: DELETE Item Image (DB + Supabase item-images bucket)',
        'FAIL',
        `HTTP ${delImgRes.status}, dbCount=${dbImgCount}, listError=${listAfterDel.error?.message ?? 'none'}, stillInBucket=${stillInBucket}`,
      );
    }

    // 3. Priorities 3 & 4 — Private Payment Proof Upload, Privacy Check, Submit, Signed Download, Admin Verify
    const orderRes = await apiJson(baseUrl, '/orders', {
      method: 'POST',
      token: buyer.token,
      body: {
        itemId,
        shippingAddress: 'Jl. Kemanggisan Raya No. 1, Jakarta Barat',
      },
    });
    if (orderRes.status !== 201) {
      throw new Error(`Create order failed: HTTP ${orderRes.status}`);
    }
    const orderId = orderRes.body.orderId;
    created.orderIds.push(orderId);

    const propRes = await apiJson(baseUrl, `/orders/${orderId}/meetup/proposals`, {
      method: 'POST',
      token: buyer.token,
      body: {
        addressValue: 'Binus Anggrek Campus Lobby',
        latitude: -6.2019,
        longitude: 106.7815,
      },
    });
    if (propRes.status !== 201) {
      throw new Error(`Create meetup proposal failed: HTTP ${propRes.status}`);
    }

    const appPropRes = await apiJson(
      baseUrl,
      `/orders/${orderId}/meetup/proposals/${propRes.body.proposalId}/approve`,
      { method: 'PATCH', token: seller.token },
    );
    if (appPropRes.status !== 200) {
      throw new Error(`Approve meetup proposal failed: HTTP ${appPropRes.status}`);
    }

    const proofUpRes = await apiJson(baseUrl, '/payments/proof-upload-url', {
      method: 'POST',
      token: buyer.token,
      body: {
        orderId,
        mimeType: 'image/png',
        fileSize: TINY_PNG_BUFFER.length,
      },
    });
    if (proofUpRes.status !== 201) {
      throw new Error(`Payment proof upload-url failed: HTTP ${proofUpRes.status}`);
    }
    const proofPath = proofUpRes.body.path;
    created.paymentProofPaths.push(proofPath);

    const putProofRes = await fetch(proofUpRes.body.signedUrl, {
      method: 'PUT',
      headers: { 'Content-Type': 'image/png' },
      body: TINY_PNG_BUFFER,
    });
    if (!putProofRes.ok) {
      throw new Error(`PUT payment proof to Supabase failed: HTTP ${putProofRes.status}`);
    }

    // Verify private bucket blocks unauthenticated public URL access
    const publicProofProbe = await fetch(
      `${supabaseUrl}/storage/v1/object/public/${paymentProofsBucket}/${proofPath}`,
    );
    if (publicProofProbe.status !== 200) {
      record(
        'Priority 3: Private payment-proofs Upload & Public Access Blocked',
        'PASS',
        `Signed PUT HTTP ${putProofRes.status}; unauthenticated public URL blocked with HTTP ${publicProofProbe.status}`,
      );
    } else {
      record(
        'Priority 3: Private payment-proofs Upload & Public Access Blocked',
        'FAIL',
        'Public URL unexpectedly returned HTTP 200 — bucket is not private!',
      );
    }

    const payRes = await apiJson(baseUrl, '/payments', {
      method: 'POST',
      token: buyer.token,
      body: {
        orderId,
        paymentMethod: 'QRIS',
        paymentAmount: 350000,
        proofUrl: proofPath,
      },
    });
    if (payRes.status !== 201) {
      throw new Error(`Submit payment failed: HTTP ${payRes.status}`);
    }
    const paymentId = payRes.body.paymentId;
    created.paymentIds.push(paymentId);

    const dlUrlRes = await apiJson(baseUrl, `/payments/${paymentId}/proof-url`, {
      method: 'GET',
      token: buyer.token,
    });
    const dlFetchRes =
      dlUrlRes.status === 200 && dlUrlRes.body?.signedUrl
        ? await fetch(dlUrlRes.body.signedUrl)
        : null;
    const dlContentType = dlFetchRes?.headers.get('content-type') ?? '';

    if (
      dlUrlRes.status === 200 &&
      dlUrlRes.body.isLegacyUrl === false &&
      dlFetchRes?.status === 200 &&
      dlContentType.includes('image/png')
    ) {
      record(
        'Priority 4: Payment Submission & Signed proof-url Download',
        'PASS',
        `POST /payments 201; GET /proof-url 200 (isLegacyUrl=false, url=${redactUrl(dlUrlRes.body.signedUrl)}); signed GET HTTP 200 (${dlContentType})`,
      );
    } else {
      record(
        'Priority 4: Payment Submission & Signed proof-url Download',
        'FAIL',
        `proof-url HTTP ${dlUrlRes.status}, signed GET HTTP ${dlFetchRes?.status ?? 'N/A'} (${dlContentType})`,
      );
    }

    const verifyRes = await apiJson(baseUrl, `/payments/${paymentId}/verify`, {
      method: 'PATCH',
      token: admin.token,
    });
    const shipRes = await apiJson(baseUrl, `/orders/${orderId}/ship`, {
      method: 'POST',
      token: seller.token,
      body: { trackingNumber: `QA-${runId}` },
    });
    const recvRes = await apiJson(baseUrl, `/orders/${orderId}/confirm-received`, {
      method: 'POST',
      token: buyer.token,
    });
    const revRes = await apiJson(baseUrl, '/reviews', {
      method: 'POST',
      token: buyer.token,
      body: { orderId, rating: 5, reviewDesc: 'Live PostgreSQL verification review' },
    });
    const finalOrder = await prisma.order.findUnique({ where: { orderId } });
    const finalItem = await prisma.item.findUnique({ where: { itemId } });
    const notifCount = await prisma.notification.count({
      where: { relatedTransactionId: orderId },
    });

    if (
      verifyRes.status === 200 &&
      shipRes.status === 201 &&
      recvRes.status === 201 &&
      revRes.status === 201 &&
      finalOrder?.orderStatus === 'COMPLETED' &&
      finalItem?.itemStatus === 'SOLD' &&
      notifCount > 0
    ) {
      record(
        'Live PostgreSQL Order Lifecycle Persistence',
        'PASS',
        `verify=200, ship=201, confirm-received=201, review=201, DB order=COMPLETED, item=SOLD, notifications=${notifCount}`,
      );
    } else {
      record(
        'Live PostgreSQL Order Lifecycle Persistence',
        'FAIL',
        `verify=${verifyRes.status}, ship=${shipRes.status}, recv=${recvRes.status}, rev=${revRes.status}, dbOrder=${finalOrder?.orderStatus}, dbItem=${finalItem?.itemStatus}`,
      );
    }

    // 4. Live Maps (Nominatim & OSRM)
    const mapsSearch = await apiJson(
      baseUrl,
      '/maps/search?input=Kemanggisan%20Jakarta',
      { token: buyer.token },
    );
    await sleep(1100);
    const mapsAutocomplete = await apiJson(
      baseUrl,
      '/maps/autocomplete?input=Monas%20Jakarta',
      { token: buyer.token },
    );
    await sleep(1100);
    const mapsGeocode = await apiJson(
      baseUrl,
      '/maps/geocode?address=Monas,%20Jakarta',
      { token: buyer.token },
    );
    const mapsDistance = await apiJson(
      baseUrl,
      '/maps/distance?originLat=-6.2019&originLng=106.7815&destLat=-6.1754&destLng=106.8272',
      { token: buyer.token },
    );

    if (
      mapsSearch.status === 200 &&
      Array.isArray(mapsSearch.body) &&
      mapsSearch.body.length > 0 &&
      mapsAutocomplete.status === 200 &&
      Array.isArray(mapsAutocomplete.body) &&
      mapsAutocomplete.body.length > 0 &&
      mapsGeocode.status === 200 &&
      typeof mapsGeocode.body?.latitude === 'number' &&
      mapsDistance.status === 200 &&
      mapsDistance.body?.distanceMeters > 0
    ) {
      record(
        'Live Maps (Nominatim Search/Autocomplete/Geocode & OSRM Distance)',
        'PASS',
        `search=${mapsSearch.body.length} results, autocomplete=${mapsAutocomplete.body.length} results, geocode=(${mapsGeocode.body.latitude.toFixed(4)}, ${mapsGeocode.body.longitude.toFixed(4)}), distance=${mapsDistance.body.distanceText} (${mapsDistance.body.durationText})`,
      );
    } else {
      record(
        'Live Maps (Nominatim Search/Autocomplete/Geocode & OSRM Distance)',
        'FAIL',
        `search=${mapsSearch.status}, autocomplete=${mapsAutocomplete.status}, geocode=${mapsGeocode.status}, distance=${mapsDistance.status}`,
      );
    }
  } finally {
    // Clean up Supabase Storage objects created during this run
    if (created.itemImagePaths.length > 0) {
      await supabase.storage
        .from(itemImagesBucket)
        .remove(created.itemImagePaths);
    }
    if (created.paymentProofPaths.length > 0) {
      await supabase.storage
        .from(paymentProofsBucket)
        .remove(created.paymentProofPaths);
    }

    // Clean up PostgreSQL rows created during this run in FK-safe order
    if (created.orderIds.length > 0) {
      await prisma.review.deleteMany({
        where: { orderId: { in: created.orderIds } },
      });
      await prisma.shipment.deleteMany({
        where: { orderId: { in: created.orderIds } },
      });
      await prisma.payment.deleteMany({
        where: { orderId: { in: created.orderIds } },
      });
      await prisma.meetupProposal.deleteMany({
        where: { orderId: { in: created.orderIds } },
      });
      await prisma.cancellationRequest.deleteMany({
        where: { orderId: { in: created.orderIds } },
      });
      await prisma.order.deleteMany({
        where: { orderId: { in: created.orderIds } },
      });
    }
    if (created.userIds.length > 0) {
      await prisma.notification.deleteMany({
        where: { userId: { in: created.userIds } },
      });
    }
    if (created.itemIds.length > 0) {
      await prisma.itemImage.deleteMany({
        where: { itemId: { in: created.itemIds } },
      });
      await prisma.specification.deleteMany({
        where: { itemId: { in: created.itemIds } },
      });
      await prisma.item.deleteMany({
        where: { itemId: { in: created.itemIds } },
      });
    }
    if (created.categoryIds.length > 0) {
      await prisma.category.deleteMany({
        where: { categoryId: { in: created.categoryIds } },
      });
    }
    if (created.userIds.length > 0) {
      await prisma.address.deleteMany({
        where: { userId: { in: created.userIds } },
      });
      await prisma.user.deleteMany({
        where: { userId: { in: created.userIds } },
      });
    }

    const leftoverUsers = await prisma.user.count({
      where: { userId: { in: created.userIds } },
    });
    const leftoverItems = await prisma.item.count({
      where: { itemId: { in: created.itemIds } },
    });
    record(
      'Cleanup Verification',
      leftoverUsers === 0 && leftoverItems === 0 ? 'PASS' : 'FAIL',
      `leftoverUsers=${leftoverUsers}, leftoverItems=${leftoverItems}, storageCleaned=${created.itemImagePaths.length + created.paymentProofPaths.length}`,
    );

    await app.close();
  }

  const __dirname = dirname(fileURLToPath(import.meta.url));
  const outPath = resolve(__dirname, '../../.superpowers/live-verification-results.json');
  await mkdir(dirname(outPath), { recursive: true });
  await writeFile(
    outPath,
    JSON.stringify(
      {
        runId,
        executedAt: new Date().toISOString(),
        results,
      },
      null,
      2,
    ),
    'utf8',
  );

  const failed = results.filter((r) => r.status !== 'PASS');
  if (failed.length > 0) {
    console.error(`Live verification finished with ${failed.length} failure(s).`);
    process.exit(1);
  }
  console.log(`Live verification PASSED (${results.length}/${results.length} checks).`);
}

main().catch((err) => {
  console.error('Live verification error:', err instanceof Error ? err.message : err);
  process.exit(1);
});

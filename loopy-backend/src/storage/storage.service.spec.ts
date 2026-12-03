import { BadRequestException, ForbiddenException } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { Test, TestingModule } from '@nestjs/testing';
import { Role } from '../common/enums/role.enum.js';
import { ItemsService } from '../items/items.service.js';
import { NotificationsService } from '../notifications/notifications.service.js';
import { PaymentsService } from '../payments/payments.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { MAX_IMAGE_FILE_SIZE_BYTES } from './dto/storage.dto.js';
import { StorageService } from './storage.service.js';

describe('StorageService & Storage Integration', () => {
  let storageService: StorageService;
  let itemsService: ItemsService;
  let paymentsService: PaymentsService;

  const ownerId = '11111111-1111-4111-8111-111111111111';
  const otherUserId = '22222222-2222-4222-8222-222222222222';
  const itemId = '33333333-3333-4333-8333-333333333333';
  const orderId = '44444444-4444-4444-8444-444444444444';
  const paymentId = '55555555-5555-4555-8555-555555555555';
  const imageId = '66666666-6666-4666-8666-666666666666';

  let bucketMock: {
    createSignedUploadUrl: ReturnType<typeof vi.fn>;
    getPublicUrl: ReturnType<typeof vi.fn>;
    createSignedUrl: ReturnType<typeof vi.fn>;
    remove: ReturnType<typeof vi.fn>;
  };

  let prismaMock: {
    item: { findUnique: ReturnType<typeof vi.fn> };
    itemImage: {
      findFirst: ReturnType<typeof vi.fn>;
      delete: ReturnType<typeof vi.fn>;
    };
    order: { findUnique: ReturnType<typeof vi.fn> };
    payment: { findUnique: ReturnType<typeof vi.fn> };
  };

  beforeEach(async () => {
    bucketMock = {
      createSignedUploadUrl: vi.fn(async (path: string) => ({
        data: {
          signedUrl: `https://example.supabase.co/storage/v1/upload/sign/bucket/${path}?token=abc`,
          token: 'abc',
          path,
        },
        error: null,
      })),
      getPublicUrl: vi.fn((path: string) => ({
        data: {
          publicUrl: `https://example.supabase.co/storage/v1/object/public/item-images/${path}`,
        },
      })),
      createSignedUrl: vi.fn(async (path: string) => ({
        data: {
          signedUrl: `https://example.supabase.co/storage/v1/object/sign/payment-proofs/${path}?token=xyz`,
        },
        error: null,
      })),
      remove: vi.fn().mockResolvedValue({ data: [], error: null }),
    };

    prismaMock = {
      item: { findUnique: vi.fn() },
      itemImage: { findFirst: vi.fn(), delete: vi.fn() },
      order: { findUnique: vi.fn() },
      payment: { findUnique: vi.fn() },
    };

    const module: TestingModule = await Test.createTestingModule({
      providers: [
        StorageService,
        ItemsService,
        PaymentsService,
        {
          provide: ConfigService,
          useValue: {
            get: vi.fn((key: string) => {
              if (key === 'SUPABASE_URL') return 'https://example.supabase.co';
              if (key === 'SUPABASE_SERVICE_ROLE_KEY') return 'test-key';
              if (key === 'SUPABASE_BUCKET_ITEM_IMAGES') return 'item-images';
              if (key === 'SUPABASE_BUCKET_PAYMENT_PROOFS')
                return 'payment-proofs';
              return undefined;
            }),
          },
        },
        { provide: PrismaService, useValue: prismaMock },
        {
          provide: NotificationsService,
          useValue: { createForUser: vi.fn() },
        },
      ],
    }).compile();

    storageService = module.get<StorageService>(StorageService);
    itemsService = module.get<ItemsService>(ItemsService);
    paymentsService = module.get<PaymentsService>(PaymentsService);

    // Inject mocked Supabase storage client
    (
      storageService as unknown as {
        client: { storage: { from: ReturnType<typeof vi.fn> } };
      }
    ).client = {
      storage: { from: vi.fn(() => bucketMock) },
    };
  });

  it('rejects unsupported MIME type and file size exceeding 5 MB', () => {
    expect(() =>
      storageService.validateImageUpload('application/pdf', 1024),
    ).toThrow(BadRequestException);

    expect(() =>
      storageService.validateImageUpload(
        'image/jpeg',
        MAX_IMAGE_FILE_SIZE_BYTES + 1,
      ),
    ).toThrow(BadRequestException);
  });

  it('creates signed upload URL with UUID path and 120s expiry for item owner', async () => {
    prismaMock.item.findUnique.mockResolvedValue({ itemId, ownerId });

    const res = await itemsService.requestImageUploadUrl(ownerId, itemId, {
      mimeType: 'image/png',
      fileSize: 2048,
    });

    expect(res.path).toMatch(new RegExp(`^items/${itemId}/.+\\.png$`));
    expect(res.publicUrl).toContain(res.path);
    expect(res.expiresInSeconds).toBe(120);
    expect(bucketMock.createSignedUploadUrl).toHaveBeenCalledWith(res.path, {
      upsert: false,
    });
  });

  it('rejects item image upload-url request from non-owner', async () => {
    prismaMock.item.findUnique.mockResolvedValue({ itemId, ownerId });

    await expect(
      itemsService.requestImageUploadUrl(otherUserId, itemId, {
        mimeType: 'image/jpeg',
        fileSize: 1024,
      }),
    ).rejects.toThrow(ForbiddenException);
  });

  it('rejects payment proof upload-url request from non-payer', async () => {
    prismaMock.order.findUnique.mockResolvedValue({
      orderId,
      buyerId: ownerId,
      ownerId: otherUserId,
    });

    await expect(
      paymentsService.requestProofUploadUrl(otherUserId, {
        orderId,
        mimeType: 'image/webp',
        fileSize: 1024,
      }),
    ).rejects.toThrow(ForbiddenException);
  });

  it('blocks cross-user access to payment proof download URL', async () => {
    prismaMock.payment.findUnique.mockResolvedValue({
      paymentId,
      userId: ownerId,
      proofUrl: 'payments/111/abc.jpg',
      order: { ownerId },
      rental: null,
    });

    await expect(
      paymentsService.getProofDownloadUrl(paymentId, {
        userId: otherUserId,
        username: 'other',
        email: 'other@example.com',
        role: Role.USER,
      }),
    ).rejects.toThrow(ForbiddenException);
  });

  it('returns legacy HTTP(S) proofUrl directly and creates 300s signed download URL for object path', async () => {
    const caller = {
      userId: ownerId,
      username: 'owner',
      email: 'owner@example.com',
      role: Role.USER,
    };

    prismaMock.payment.findUnique.mockResolvedValueOnce({
      paymentId,
      userId: ownerId,
      proofUrl: 'https://legacy.example.com/proof.jpg',
      order: { ownerId },
      rental: null,
    });
    const legacy = await paymentsService.getProofDownloadUrl(paymentId, caller);
    expect(legacy).toEqual({
      signedUrl: 'https://legacy.example.com/proof.jpg',
      expiresInSeconds: null,
      isLegacyUrl: true,
    });

    prismaMock.payment.findUnique.mockResolvedValueOnce({
      paymentId,
      userId: ownerId,
      proofUrl: `payments/${ownerId}/proof-1.png`,
      order: { ownerId },
      rental: null,
    });
    const signed = await paymentsService.getProofDownloadUrl(paymentId, caller);
    expect(signed.isLegacyUrl).toBe(false);
    expect(signed.expiresInSeconds).toBe(300);
    expect(bucketMock.createSignedUrl).toHaveBeenCalledWith(
      `payments/${ownerId}/proof-1.png`,
      300,
    );
  });

  it('deletes item image from DB and removes corresponding object from Supabase Storage', async () => {
    const objectPath = `items/${itemId}/abc.jpg`;
    prismaMock.item.findUnique.mockResolvedValue({ itemId, ownerId });
    prismaMock.itemImage.findFirst.mockResolvedValue({
      imageId,
      itemId,
      imageUrl: `https://example.supabase.co/storage/v1/object/public/item-images/${objectPath}`,
    });

    await itemsService.removeImage(ownerId, itemId, imageId);

    expect(prismaMock.itemImage.delete).toHaveBeenCalledWith({
      where: { imageId },
    });
    expect(bucketMock.remove).toHaveBeenCalledWith([objectPath]);
  });

  it('strips query/hash and decodes URI segments in deleteItemImageByUrl and ignores traversal paths', async () => {
    await storageService.deleteItemImageByUrl(
      `https://example.supabase.co/storage/v1/object/public/item-images/items/${itemId}/my%20shoe.jpg?t=123#view`,
    );
    expect(bucketMock.remove).toHaveBeenCalledWith([
      `items/${itemId}/my shoe.jpg`,
    ]);

    bucketMock.remove.mockClear();
    await storageService.deleteItemImageByUrl(
      `items/${itemId}/../secret.jpg`,
    );
    expect(bucketMock.remove).not.toHaveBeenCalled();
  });

  it('normalizes valid relative item image path to public URL and rejects cross-item or traversal paths in addImage', async () => {
    prismaMock.item.findUnique.mockResolvedValue({ itemId, ownerId });

    await expect(
      itemsService.addImage(ownerId, itemId, {
        imageUrl: `items/${otherUserId}/pic.jpg`,
      }),
    ).rejects.toThrow(BadRequestException);

    await expect(
      itemsService.addImage(ownerId, itemId, {
        imageUrl: `items/${itemId}/../evil.jpg`,
      }),
    ).rejects.toThrow(BadRequestException);

    prismaMock.itemImage.create = vi.fn().mockImplementation(
      async ({ data }: { data: { itemId: string; imageUrl: string } }) => ({
        imageId,
        ...data,
      }),
    );

    const added = await itemsService.addImage(ownerId, itemId, {
      imageUrl: `items/${itemId}/photo.jpg`,
    });

    expect(added.imageUrl).toBe(
      `https://example.supabase.co/storage/v1/object/public/item-images/items/${itemId}/photo.jpg`,
    );
  });

  it('allows item owner to access proof download URL for extension and penalty payments', async () => {
    const ownerCaller = {
      userId: ownerId,
      username: 'owner',
      email: 'owner@example.com',
      role: Role.USER,
    };

    prismaMock.payment.findUnique.mockResolvedValueOnce({
      paymentId,
      userId: otherUserId,
      proofUrl: `payments/${otherUserId}/ext.jpg`,
      order: null,
      rental: null,
      rentalExtension: { rental: { ownerId } },
      penalty: null,
    });
    const extUrl = await paymentsService.getProofDownloadUrl(
      paymentId,
      ownerCaller,
    );
    expect(extUrl.isLegacyUrl).toBe(false);

    prismaMock.payment.findUnique.mockResolvedValueOnce({
      paymentId,
      userId: otherUserId,
      proofUrl: `payments/${otherUserId}/pen.jpg`,
      order: null,
      rental: null,
      rentalExtension: null,
      penalty: { rental: { ownerId } },
    });
    const penUrl = await paymentsService.getProofDownloadUrl(
      paymentId,
      ownerCaller,
    );
    expect(penUrl.isLegacyUrl).toBe(false);
  });

  it('refuses cross-item Supabase Storage deletion via full public URL and rejects percent-encoded traversal in addImage', async () => {
    // Cross-item deletion via full public URL must NOT remove another item's object
    const otherItemId = '99999999-9999-4999-8999-999999999999';
    prismaMock.item.findUnique.mockResolvedValue({ itemId, ownerId });
    prismaMock.itemImage.findFirst.mockResolvedValue({
      imageId,
      itemId,
      imageUrl: `https://example.supabase.co/storage/v1/object/public/item-images/items/${otherItemId}/victim.jpg`,
    });

    bucketMock.remove.mockClear();
    await itemsService.removeImage(ownerId, itemId, imageId);
    expect(bucketMock.remove).not.toHaveBeenCalled();

    // Percent-encoded traversal and empty filename suffix must be rejected in addImage
    await expect(
      itemsService.addImage(ownerId, itemId, {
        imageUrl: `items/${itemId}/%2e%2e/${otherItemId}/evil.jpg`,
      }),
    ).rejects.toThrow(BadRequestException);

    await expect(
      itemsService.addImage(ownerId, itemId, {
        imageUrl: `items/${itemId}/`,
      }),
    ).rejects.toThrow(BadRequestException);
  });
});

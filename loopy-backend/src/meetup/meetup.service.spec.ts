import { ConflictException, ForbiddenException } from '@nestjs/common';
import { Test, TestingModule } from '@nestjs/testing';
import {
  MeetupProposalStatus,
  MeetupStatus,
  OrderStatus,
} from '../common/enums/domain.enum.js';
import { NotificationsService } from '../notifications/notifications.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { MeetupService } from './meetup.service.js';

describe('MeetupService', () => {
  const buyerId = '11111111-1111-4111-8111-111111111111';
  const ownerId = '22222222-2222-4222-8222-222222222222';
  const orderId = '33333333-3333-4333-8333-333333333333';
  const proposalId = '44444444-4444-4444-8444-444444444444';

  let service: MeetupService;
  let txMock: {
    $executeRaw: ReturnType<typeof vi.fn>;
    order: { findUnique: ReturnType<typeof vi.fn>; update: ReturnType<typeof vi.fn> };
    rental: { findUnique: ReturnType<typeof vi.fn>; update: ReturnType<typeof vi.fn> };
    meetupProposal: {
      updateMany: ReturnType<typeof vi.fn>;
      create: ReturnType<typeof vi.fn>;
      findFirst: ReturnType<typeof vi.fn>;
      update: ReturnType<typeof vi.fn>;
    };
  };
  let prismaMock: {
    $transaction: ReturnType<typeof vi.fn>;
    order: { findUnique: ReturnType<typeof vi.fn> };
    rental: { findUnique: ReturnType<typeof vi.fn> };
    meetupProposal: { findMany: ReturnType<typeof vi.fn> };
  };
  let notificationsMock: { createForUser: ReturnType<typeof vi.fn> };

  beforeEach(async () => {
    txMock = {
      $executeRaw: vi.fn(),
      order: {
        findUnique: vi.fn().mockResolvedValue({
          buyerId,
          ownerId,
          orderStatus: OrderStatus.PENDING_PAYMENT,
          meetupStatus: MeetupStatus.PENDING,
          meetupDeadline: new Date(Date.now() + 3600_000),
        }),
        update: vi.fn(),
      },
      rental: { findUnique: vi.fn(), update: vi.fn() },
      meetupProposal: {
        updateMany: vi.fn(),
        create: vi.fn(),
        findFirst: vi.fn(),
        update: vi.fn(),
      },
    };

    prismaMock = {
      $transaction: vi.fn(async (cb: (tx: typeof txMock) => unknown) => cb(txMock)),
      order: {
        findUnique: vi.fn().mockResolvedValue({
          buyerId,
          ownerId,
          orderStatus: OrderStatus.PENDING_PAYMENT,
        }),
      },
      rental: { findUnique: vi.fn() },
      meetupProposal: { findMany: vi.fn() },
    };

    notificationsMock = { createForUser: vi.fn().mockResolvedValue({}) };

    const module: TestingModule = await Test.createTestingModule({
      providers: [
        MeetupService,
        { provide: PrismaService, useValue: prismaMock },
        { provide: NotificationsService, useValue: notificationsMock },
      ],
    }).compile();

    service = module.get<MeetupService>(MeetupService);
  });

  it('supersedes previous proposals and resets meetupAgreedAt when proposing new location', async () => {
    txMock.meetupProposal.create.mockImplementation(
      async ({ data }: { data: Record<string, unknown> }) => ({
        proposalId,
        rentalId: null,
        respondedBy: null,
        respondedAt: null,
        createdAt: new Date(),
        ...data,
      }),
    );

    const res = await service.propose('order', orderId, buyerId, {
      addressValue: 'Lobby Mall Central Park',
      latitude: -6.1774,
      longitude: 106.7907,
      placeId: 'N12345',
    });

    expect(txMock.meetupProposal.updateMany).toHaveBeenCalledWith({
      where: {
        orderId,
        proposalStatus: {
          in: [MeetupProposalStatus.PENDING, MeetupProposalStatus.APPROVED],
        },
      },
      data: { proposalStatus: MeetupProposalStatus.SUPERSEDED },
    });
    expect(txMock.order.update).toHaveBeenCalledWith({
      where: { orderId },
      data: {
        meetupStatus: MeetupStatus.PROPOSED,
        meetupAgreedAt: null,
      },
    });
    expect(res.proposalStatus).toBe(MeetupProposalStatus.PENDING);
  });

  it('prevents proposer from approving their own meet-up proposal', async () => {
    txMock.meetupProposal.findFirst.mockResolvedValue({
      proposalId,
      orderId,
      proposedBy: buyerId,
      proposalStatus: MeetupProposalStatus.PENDING,
    });

    await expect(
      service.approve('order', orderId, proposalId, buyerId),
    ).rejects.toThrow(ForbiddenException);
  });

  it('allows the other party to approve proposal, snapshots meetup on order, and sets paymentDeadline', async () => {
    txMock.meetupProposal.findFirst.mockResolvedValue({
      proposalId,
      orderId,
      proposedBy: buyerId,
      addressValue: 'Lobby Mall Central Park',
      latitude: '-6.1774000',
      longitude: '106.7907000',
      placeId: 'N12345',
      notes: null,
      proposalStatus: MeetupProposalStatus.PENDING,
    });
    txMock.meetupProposal.update.mockImplementation(
      async ({ data }: { data: Record<string, unknown> }) => ({
        proposalId,
        orderId,
        rentalId: null,
        proposedBy: buyerId,
        addressValue: 'Lobby Mall Central Park',
        latitude: '-6.1774000',
        longitude: '106.7907000',
        placeId: 'N12345',
        notes: null,
        createdAt: new Date(),
        ...data,
      }),
    );

    const res = await service.approve('order', orderId, proposalId, ownerId);

    expect(res.proposalStatus).toBe(MeetupProposalStatus.APPROVED);
    expect(txMock.order.update).toHaveBeenCalledWith({
      where: { orderId },
      data: expect.objectContaining({
        meetupAddress: 'Lobby Mall Central Park',
        meetupStatus: MeetupStatus.AGREED,
        meetupAgreedAt: expect.any(Date),
        paymentDeadline: expect.any(Date),
      }),
    });
  });

  it('rejects approving an already superseded proposal', async () => {
    txMock.meetupProposal.findFirst.mockResolvedValue({
      proposalId,
      orderId,
      proposedBy: buyerId,
      proposalStatus: MeetupProposalStatus.SUPERSEDED,
    });

    await expect(
      service.approve('order', orderId, proposalId, ownerId),
    ).rejects.toThrow(ConflictException);
  });

  it('rejects approving when order is cancelled or meetupDeadline expired', async () => {
    txMock.order.findUnique.mockResolvedValueOnce({
      buyerId,
      ownerId,
      orderStatus: OrderStatus.CANCELLED,
      meetupStatus: MeetupStatus.PROPOSED,
      meetupDeadline: new Date(Date.now() + 3600_000),
    });

    await expect(
      service.approve('order', orderId, proposalId, ownerId),
    ).rejects.toThrow(ConflictException);

    txMock.order.findUnique.mockResolvedValueOnce({
      buyerId,
      ownerId,
      orderStatus: OrderStatus.PENDING_PAYMENT,
      meetupStatus: MeetupStatus.PROPOSED,
      meetupDeadline: new Date(Date.now() - 1000),
    });

    await expect(
      service.approve('order', orderId, proposalId, ownerId),
    ).rejects.toThrow(ConflictException);
  });
});

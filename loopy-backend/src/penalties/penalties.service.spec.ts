import { ForbiddenException, NotFoundException } from '@nestjs/common';
import {
  PenaltyPaymentStatus,
  RentalStatus,
} from '../common/enums/domain.enum.js';
import { Role } from '../common/enums/role.enum.js';
import { PaymentResponseDto } from '../payments/dto/payment-response.dto.js';
import { PaymentsService } from '../payments/payments.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { PenaltiesService } from './penalties.service.js';

describe('PenaltiesService', () => {
  const rentalId = '11111111-1111-4111-8111-111111111111';
  const renterId = '22222222-2222-4222-8222-222222222222';
  const ownerId = '33333333-3333-4333-8333-333333333333';
  const outsiderId = '44444444-4444-4444-8444-444444444444';
  const adminId = '55555555-5555-4555-8555-555555555555';
  const penaltyId = '66666666-6666-4666-8666-666666666666';

  let prisma: {
    rental: { findUnique: ReturnType<typeof vi.fn> };
    penalty: { findFirst: ReturnType<typeof vi.fn> };
  };
  let paymentsService: {
    submitPayment: ReturnType<typeof vi.fn>;
  };
  let service: PenaltiesService;

  beforeEach(() => {
    vi.useFakeTimers();
    vi.setSystemTime(new Date('2026-12-03T12:00:00.000Z'));

    prisma = {
      rental: { findUnique: vi.fn() },
      penalty: { findFirst: vi.fn() },
    };
    paymentsService = {
      submitPayment: vi.fn(),
    };

    service = new PenaltiesService(
      prisma as unknown as PrismaService,
      paymentsService as unknown as PaymentsService,
    );
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it('getForRental estimates 5% per late hour on ACTIVE/OVERDUE rentals and aggregates totalUnpaidAmount', async () => {
    prisma.rental.findUnique.mockResolvedValue({
      rentalId,
      renterId,
      ownerId,
      rentalStatus: RentalStatus.OVERDUE,
      rentalPrice: 100000,
      endDate: new Date('2026-12-02T00:00:00.000Z'), // end of day is 2026-12-02T23:59:59.999Z -> ~12h01m late = 13h
      penalties: [
        {
          penaltyId,
          rentalId,
          lateHours: 2,
          penaltyPercentage: 5,
          penaltyAmount: 10000,
          paymentStatus: PenaltyPaymentStatus.UNPAID,
          paidAt: null,
        },
        {
          penaltyId: '77777777-7777-4777-8777-777777777777',
          rentalId,
          lateHours: 1,
          penaltyPercentage: 5,
          penaltyAmount: 5000,
          paymentStatus: PenaltyPaymentStatus.PAID,
          paidAt: new Date('2026-12-03T08:00:00.000Z'),
        },
      ],
    });

    const summary = await service.getForRental(rentalId, {
      userId: renterId,
      email: 'renter@example.com',
      role: Role.USER,
    });

    expect(summary.isCurrentlyOverdue).toBe(true);
    expect(summary.estimatedLateHours).toBe(13);
    expect(summary.estimatedPenaltyAmount).toBe(65000);
    expect(summary.totalUnpaidAmount).toBe(10000);
    expect(summary.penalties).toHaveLength(2);
  });

  it('getForRental returns 0 estimatedLateHours for COMPLETED or on-time rentals', async () => {
    prisma.rental.findUnique.mockResolvedValue({
      rentalId,
      renterId,
      ownerId,
      rentalStatus: RentalStatus.COMPLETED,
      rentalPrice: 100000,
      endDate: new Date('2026-12-01T00:00:00.000Z'),
      penalties: [],
    });

    const completed = await service.getForRental(rentalId, {
      userId: ownerId,
      email: 'owner@example.com',
      role: Role.USER,
    });
    expect(completed.estimatedLateHours).toBe(0);
    expect(completed.estimatedPenaltyAmount).toBe(0);
    expect(completed.isCurrentlyOverdue).toBe(false);

    prisma.rental.findUnique.mockResolvedValue({
      rentalId,
      renterId,
      ownerId,
      rentalStatus: RentalStatus.ACTIVE,
      rentalPrice: 100000,
      endDate: new Date('2026-12-05T00:00:00.000Z'),
      penalties: [],
    });

    const onTime = await service.getForRental(rentalId, {
      userId: adminId,
      email: 'admin@example.com',
      role: Role.ADMIN,
    });
    expect(onTime.estimatedLateHours).toBe(0);
    expect(onTime.estimatedPenaltyAmount).toBe(0);
    expect(onTime.isCurrentlyOverdue).toBe(false);
  });

  it('getForRental rejects non-participants with ForbiddenException', async () => {
    prisma.rental.findUnique.mockResolvedValue({
      rentalId,
      renterId,
      ownerId,
      rentalStatus: RentalStatus.ACTIVE,
      rentalPrice: 100000,
      endDate: new Date('2026-12-05T00:00:00.000Z'),
      penalties: [],
    });

    await expect(
      service.getForRental(rentalId, {
        userId: outsiderId,
        email: 'outsider@example.com',
        role: Role.USER,
      }),
    ).rejects.toThrow(ForbiddenException);
  });

  it('payPenalty selects explicit penaltyId or first UNPAID penalty and delegates exact amount to PaymentsService', async () => {
    const paymentDto = new PaymentResponseDto({
      paymentId: '88888888-8888-4888-8888-888888888888',
      penaltyId,
      paymentMethod: 'QRIS',
      paymentAmount: 15000,
      paymentStatus: 'PENDING_VERIFICATION',
    });
    paymentsService.submitPayment.mockResolvedValue(paymentDto);

    prisma.penalty.findFirst.mockResolvedValue({
      penaltyId,
      rentalId,
      penaltyAmount: 15000,
      paymentStatus: PenaltyPaymentStatus.UNPAID,
    });

    const firstResult = await service.payPenalty(rentalId, renterId, {
      paymentMethod: 'QRIS',
      proofUrl: `payments/${renterId}/proof.png`,
    });

    expect(prisma.penalty.findFirst).toHaveBeenLastCalledWith({
      where: { rentalId, paymentStatus: PenaltyPaymentStatus.UNPAID },
    });
    expect(paymentsService.submitPayment).toHaveBeenLastCalledWith(renterId, {
      penaltyId,
      paymentMethod: 'QRIS',
      paymentAmount: 15000,
      proofUrl: `payments/${renterId}/proof.png`,
    });
    expect(firstResult.paymentAmount).toBe(15000);

    await service.payPenalty(rentalId, renterId, {
      penaltyId,
      paymentMethod: 'BANK_TRANSFER',
      proofUrl: `payments/${renterId}/proof-2.png`,
    });

    expect(prisma.penalty.findFirst).toHaveBeenLastCalledWith({
      where: { penaltyId, rentalId },
    });
  });

  it('payPenalty throws NotFoundException when no unpaid penalty exists', async () => {
    prisma.penalty.findFirst.mockResolvedValue(null);

    await expect(
      service.payPenalty(rentalId, renterId, {
        paymentMethod: 'QRIS',
        proofUrl: `payments/${renterId}/proof.png`,
      }),
    ).rejects.toThrow(NotFoundException);
    expect(paymentsService.submitPayment).not.toHaveBeenCalled();
  });
});

import {
  ForbiddenException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import {
  PenaltyPaymentStatus,
  RentalStatus,
} from '../common/enums/domain.enum.js';
import { Role } from '../common/enums/role.enum.js';
import type { AuthenticatedUser } from '../common/interfaces/authenticated-user.interface.js';
import { calculateLateHours } from '../common/utils/date.util.js';
import { roundCurrency, toNumber } from '../common/utils/decimal.util.js';
import { PaymentResponseDto } from '../payments/dto/payment-response.dto.js';
import { PaymentsService } from '../payments/payments.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import {
  PayPenaltyDto,
  PenaltyResponseDto,
  RentalPenaltySummaryDto,
} from './dto/penalty.dto.js';

const LATE_PENALTY_PERCENTAGE = 5;

@Injectable()
export class PenaltiesService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly paymentsService: PaymentsService,
  ) {}

  async getForRental(
    rentalId: string,
    user: AuthenticatedUser,
  ): Promise<RentalPenaltySummaryDto> {
    const rental = await this.prisma.rental.findUnique({
      where: { rentalId },
      include: { penalties: true },
    });
    if (!rental) {
      throw new NotFoundException('Rental not found');
    }
    if (
      user.role !== Role.ADMIN &&
      rental.renterId !== user.userId &&
      rental.ownerId !== user.userId
    ) {
      throw new ForbiddenException(
        'You do not have access to this rental penalty info',
      );
    }

    const now = new Date();
    const isActiveOrOverdue =
      rental.rentalStatus === RentalStatus.ACTIVE ||
      rental.rentalStatus === RentalStatus.OVERDUE;
    const estimatedLateHours = isActiveOrOverdue
      ? calculateLateHours(rental.endDate, now)
      : 0;
    const estimatedPenaltyAmount =
      estimatedLateHours > 0
        ? roundCurrency(
            toNumber(rental.rentalPrice) *
              (LATE_PENALTY_PERCENTAGE / 100) *
              estimatedLateHours,
          )
        : 0;

    const penalties = rental.penalties.map((p) =>
      PenaltyResponseDto.fromEntity(p),
    );
    const totalUnpaidAmount = roundCurrency(
      penalties
        .filter((p) => p.paymentStatus === PenaltyPaymentStatus.UNPAID)
        .reduce((sum, p) => sum + p.penaltyAmount, 0),
    );

    return new RentalPenaltySummaryDto({
      rentalId,
      rentalStatus: rental.rentalStatus,
      isCurrentlyOverdue: estimatedLateHours > 0,
      estimatedLateHours,
      estimatedPenaltyAmount,
      totalUnpaidAmount,
      penalties,
    });
  }

  async payPenalty(
    rentalId: string,
    renterId: string,
    dto: PayPenaltyDto,
  ): Promise<PaymentResponseDto> {
    const penalty = dto.penaltyId
      ? await this.prisma.penalty.findFirst({
          where: { penaltyId: dto.penaltyId, rentalId },
        })
      : await this.prisma.penalty.findFirst({
          where: { rentalId, paymentStatus: PenaltyPaymentStatus.UNPAID },
        });

    if (!penalty) {
      throw new NotFoundException('Unpaid penalty not found for this rental');
    }

    return this.paymentsService.submitPayment(renterId, {
      penaltyId: penalty.penaltyId,
      paymentMethod: dto.paymentMethod,
      paymentAmount: toNumber(penalty.penaltyAmount),
      proofUrl: dto.proofUrl,
    });
  }
}

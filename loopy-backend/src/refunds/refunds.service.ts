import {
  BadRequestException,
  ConflictException,
  ForbiddenException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import {
  CancellationRequestStatus,
  OrderStatus,
  PaymentStatus,
  RefundStatus,
  RentalStatus,
} from '../common/enums/domain.enum.js';
import { Role } from '../common/enums/role.enum.js';
import type { AuthenticatedUser } from '../common/interfaces/authenticated-user.interface.js';
import { roundCurrency, toNumber } from '../common/utils/decimal.util.js';
import { Prisma } from '../generated/prisma/client.js';
import { NotificationsService } from '../notifications/notifications.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { CreateRefundDto, RefundResponseDto } from './dto/refund.dto.js';

@Injectable()
export class RefundsService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly notificationsService: NotificationsService,
  ) {}

  async create(dto: CreateRefundDto): Promise<RefundResponseDto> {
    const now = new Date();
    const created = await this.prisma.$transaction(async (tx) => {
      const cancellation = await tx.cancellationRequest.findUnique({
        where: { cancellationId: dto.cancellationId },
      });
      if (!cancellation) {
        throw new NotFoundException('Cancellation request not found');
      }
      if (cancellation.requestStatus !== CancellationRequestStatus.APPROVED) {
        throw new ConflictException(
          'Cancellation request must be APPROVED before initiating a refund',
        );
      }

      const existingRefund = await tx.refund.findFirst({
        where: { cancellationId: dto.cancellationId },
      });
      if (existingRefund) {
        throw new ConflictException(
          'A refund already exists for this cancellation request',
        );
      }

      const verifiedPayment = await tx.payment.findFirst({
        where: {
          ...(cancellation.orderId
            ? { orderId: cancellation.orderId }
            : { rentalId: cancellation.rentalId! }),
          paymentStatus: PaymentStatus.VERIFIED,
        },
        orderBy: { createdAt: 'desc' },
      });
      if (!verifiedPayment) {
        throw new BadRequestException(
          'No verified payment found for this cancelled transaction',
        );
      }

      const paidAmount = toNumber(verifiedPayment.paymentAmount);
      const refundAmount = roundCurrency(dto.refundAmount ?? paidAmount);
      if (refundAmount > paidAmount) {
        throw new BadRequestException(
          'refundAmount cannot exceed verified payment amount',
        );
      }

      const completeNow = Boolean(dto.markCompleted);
      const refund = await tx.refund.create({
        data: {
          paymentId: verifiedPayment.paymentId,
          cancellationId: cancellation.cancellationId,
          refundAmount,
          refundStatus: completeNow
            ? RefundStatus.COMPLETED
            : RefundStatus.PROCESSING,
          ...(dto.refundDetails !== undefined
            ? {
                refundDetails:
                  dto.refundDetails === null
                    ? Prisma.JsonNull
                    : (dto.refundDetails as Prisma.InputJsonValue),
              }
            : {}),
          ...(completeNow ? { processedAt: now } : {}),
        },
      });

      if (completeNow) {
        if (cancellation.orderId) {
          await tx.order.update({
            where: { orderId: cancellation.orderId },
            data: { orderStatus: OrderStatus.REFUNDED },
          });
        } else if (cancellation.rentalId) {
          await tx.rental.update({
            where: { rentalId: cancellation.rentalId },
            data: { rentalStatus: RentalStatus.REFUNDED },
          });
        }
      }

      const relatedId =
        cancellation.orderId ??
        cancellation.rentalId ??
        cancellation.cancellationId;
      await this.notificationsService.createForUser(
        {
          userId: verifiedPayment.userId,
          title: completeNow ? 'Refund Completed' : 'Refund Processing',
          message: completeNow
            ? `Your refund of ${refundAmount.toFixed(2)} has been completed.`
            : `Your refund of ${refundAmount.toFixed(2)} is being processed.`,
          relatedTransactionId: relatedId,
        },
        tx,
      );

      return refund;
    });

    return RefundResponseDto.fromEntity(created);
  }

  async complete(refundId: string): Promise<RefundResponseDto> {
    const now = new Date();
    const updated = await this.prisma.$transaction(async (tx) => {
      const refund = await tx.refund.findUnique({
        where: { refundId },
        include: {
          cancellationRequest: true,
          payment: true,
        },
      });
      if (!refund) {
        throw new NotFoundException('Refund not found');
      }
      if (refund.refundStatus === RefundStatus.COMPLETED) {
        throw new ConflictException('Refund is already completed');
      }

      const saved = await tx.refund.update({
        where: { refundId },
        data: {
          refundStatus: RefundStatus.COMPLETED,
          processedAt: now,
        },
      });

      if (refund.cancellationRequest.orderId) {
        await tx.order.update({
          where: { orderId: refund.cancellationRequest.orderId },
          data: { orderStatus: OrderStatus.REFUNDED },
        });
      } else if (refund.cancellationRequest.rentalId) {
        await tx.rental.update({
          where: { rentalId: refund.cancellationRequest.rentalId },
          data: { rentalStatus: RentalStatus.REFUNDED },
        });
      }

      const relatedId =
        refund.cancellationRequest.orderId ??
        refund.cancellationRequest.rentalId ??
        refund.refundId;
      await this.notificationsService.createForUser(
        {
          userId: refund.payment.userId,
          title: 'Refund Completed',
          message: `Your refund of ${toNumber(refund.refundAmount).toFixed(2)} has been completed.`,
          relatedTransactionId: relatedId,
        },
        tx,
      );

      return saved;
    });

    return RefundResponseDto.fromEntity(updated);
  }

  async markFailed(
    refundId: string,
    refundDetails?: Record<string, unknown>,
  ): Promise<RefundResponseDto> {
    const updated = await this.prisma.$transaction(async (tx) => {
      const refund = await tx.refund.findUnique({
        where: { refundId },
        include: {
          cancellationRequest: true,
          payment: true,
        },
      });
      if (!refund) {
        throw new NotFoundException('Refund not found');
      }
      if (refund.refundStatus === RefundStatus.COMPLETED) {
        throw new ConflictException('Completed refund cannot be marked failed');
      }

      const saved = await tx.refund.update({
        where: { refundId },
        data: {
          refundStatus: RefundStatus.FAILED,
          ...(refundDetails !== undefined
            ? { refundDetails: refundDetails as Prisma.InputJsonValue }
            : {}),
        },
      });

      const relatedId =
        refund.cancellationRequest.orderId ??
        refund.cancellationRequest.rentalId ??
        refund.refundId;
      await this.notificationsService.createForUser(
        {
          userId: refund.payment.userId,
          title: 'Refund Transfer Failed',
          message:
            'Your refund transfer encountered an issue and will be retried by admin.',
          relatedTransactionId: relatedId,
        },
        tx,
      );

      return saved;
    });

    return RefundResponseDto.fromEntity(updated);
  }

  async findOneForUser(
    refundId: string,
    user: AuthenticatedUser,
  ): Promise<RefundResponseDto> {
    const refund = await this.prisma.refund.findUnique({
      where: { refundId },
      include: {
        payment: { select: { userId: true } },
        cancellationRequest: {
          include: {
            order: { select: { buyerId: true, ownerId: true } },
            rental: { select: { renterId: true, ownerId: true } },
          },
        },
      },
    });
    if (!refund) {
      throw new NotFoundException('Refund not found');
    }

    const participants = [
      refund.payment.userId,
      refund.cancellationRequest.userId,
      refund.cancellationRequest.order?.buyerId,
      refund.cancellationRequest.order?.ownerId,
      refund.cancellationRequest.rental?.renterId,
      refund.cancellationRequest.rental?.ownerId,
    ].filter((id): id is string => Boolean(id));

    if (user.role !== Role.ADMIN && !participants.includes(user.userId)) {
      throw new ForbiddenException('You do not have access to this refund');
    }

    return RefundResponseDto.fromEntity(refund);
  }
}

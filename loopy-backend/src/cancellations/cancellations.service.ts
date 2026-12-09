import {
  BadRequestException,
  ConflictException,
  ForbiddenException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import {
  CancellationRequestStatus,
  ItemStatus,
  OrderStatus,
  PaymentStatus,
  RefundStatus,
  RentalStatus,
} from '../common/enums/domain.enum.js';
import { Role } from '../common/enums/role.enum.js';
import type { AuthenticatedUser } from '../common/interfaces/authenticated-user.interface.js';
import { NotificationsService } from '../notifications/notifications.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import {
  CancellationResponseDto,
  CreateCancellationDto,
  DecideCancellationDto,
} from './dto/cancellation.dto.js';

const UNPAID_STATUSES: string[] = [
  OrderStatus.PENDING_PAYMENT,
  OrderStatus.PAYMENT_FAILED,
];

const CANCELLABLE_PAID_STATUSES: string[] = [
  OrderStatus.PENDING_VERIFICATION,
  OrderStatus.PAID,
  OrderStatus.PROCESSING,
  OrderStatus.ACTIVE,
];

@Injectable()
export class CancellationsService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly notificationsService: NotificationsService,
  ) {}

  async create(
    userId: string,
    dto: CreateCancellationDto,
  ): Promise<CancellationResponseDto> {
    if (Boolean(dto.orderId) === Boolean(dto.rentalId)) {
      throw new BadRequestException(
        'Exactly one of orderId or rentalId must be provided',
      );
    }

    const created = await this.prisma.$transaction(async (tx) => {
      if (dto.orderId) {
        const order = await tx.order.findUnique({
          where: { orderId: dto.orderId },
        });
        if (!order) {
          throw new NotFoundException('Order not found');
        }
        if (order.buyerId !== userId && order.ownerId !== userId) {
          throw new ForbiddenException(
            'Only order participants can request cancellation',
          );
        }

        const isUnpaid = UNPAID_STATUSES.includes(order.orderStatus);
        const isPaidPreShip = CANCELLABLE_PAID_STATUSES.includes(
          order.orderStatus,
        );
        if (!isUnpaid && !isPaidPreShip) {
          throw new ConflictException(
            `Order in status ${order.orderStatus} cannot be cancelled`,
          );
        }

        const existingPending = await tx.cancellationRequest.findFirst({
          where: {
            orderId: order.orderId,
            requestStatus: CancellationRequestStatus.PENDING,
          },
        });
        if (existingPending) {
          throw new ConflictException(
            'A cancellation request for this order is already pending',
          );
        }

        const cancellation = await tx.cancellationRequest.create({
          data: {
            orderId: order.orderId,
            userId,
            cancellationReason: dto.cancellationReason,
            requestStatus: CancellationRequestStatus.APPROVED,
          },
        });

        let finalOrderStatus = OrderStatus.CANCELLED;
        if (isPaidPreShip) {
          const verifiedPayment = await tx.payment.findFirst({
            where: {
              orderId: order.orderId,
              paymentStatus: PaymentStatus.VERIFIED,
            },
            orderBy: { createdAt: 'desc' },
          });
          if (verifiedPayment) {
            const now = new Date();
            await tx.refund.create({
              data: {
                paymentId: verifiedPayment.paymentId,
                cancellationId: cancellation.cancellationId,
                refundAmount: verifiedPayment.paymentAmount,
                refundStatus: RefundStatus.COMPLETED,
                processedAt: now,
              },
            });
            finalOrderStatus = OrderStatus.REFUNDED;
            await this.notificationsService.createForUser(
              {
                userId: verifiedPayment.userId,
                title: 'Refund Completed',
                message: 'Your cancellation was approved and your refund has been completed.',
                relatedTransactionId: order.orderId,
              },
              tx,
            );
          }
        }

        await tx.order.update({
          where: { orderId: order.orderId },
          data: { orderStatus: finalOrderStatus },
        });
        await tx.item.updateMany({
          where: {
            itemId: order.itemId,
            itemStatus: isUnpaid
              ? ItemStatus.RESERVED
              : { in: [ItemStatus.RESERVED, ItemStatus.SOLD] },
          },
          data: { itemStatus: ItemStatus.AVAILABLE },
        });

        const notifyUserId =
          userId === order.buyerId ? order.ownerId : order.buyerId;
        await this.notificationsService.createForUser(
          {
            userId: notifyUserId,
            title: 'Order Cancelled',
            message: isUnpaid
              ? 'An unpaid order was cancelled and the item is available again.'
              : 'The order was cancelled, refunded, and the item is available again.',
            relatedTransactionId: order.orderId,
          },
          tx,
        );

        return cancellation;
      }

      const rental = await tx.rental.findUnique({
        where: { rentalId: dto.rentalId! },
      });
      if (!rental) {
        throw new NotFoundException('Rental not found');
      }
      if (rental.renterId !== userId && rental.ownerId !== userId) {
        throw new ForbiddenException(
          'Only rental participants can request cancellation',
        );
      }

      const isUnpaid = UNPAID_STATUSES.includes(rental.rentalStatus);
      const isPaidPreShip = CANCELLABLE_PAID_STATUSES.includes(
        rental.rentalStatus,
      );
      if (!isUnpaid && !isPaidPreShip) {
        throw new ConflictException(
          `Rental in status ${rental.rentalStatus} cannot be cancelled`,
        );
      }

      const existingPending = await tx.cancellationRequest.findFirst({
        where: {
          rentalId: rental.rentalId,
          requestStatus: CancellationRequestStatus.PENDING,
        },
      });
      if (existingPending) {
        throw new ConflictException(
          'A cancellation request for this rental is already pending',
        );
      }

      const cancellation = await tx.cancellationRequest.create({
        data: {
          rentalId: rental.rentalId,
          userId,
          cancellationReason: dto.cancellationReason,
          requestStatus: CancellationRequestStatus.APPROVED,
        },
      });

      let finalRentalStatus = RentalStatus.CANCELLED;
      if (isPaidPreShip) {
        const verifiedPayment = await tx.payment.findFirst({
          where: {
            rentalId: rental.rentalId,
            paymentStatus: PaymentStatus.VERIFIED,
          },
          orderBy: { createdAt: 'desc' },
        });
        if (verifiedPayment) {
          const now = new Date();
          await tx.refund.create({
            data: {
              paymentId: verifiedPayment.paymentId,
              cancellationId: cancellation.cancellationId,
              refundAmount: verifiedPayment.paymentAmount,
              refundStatus: RefundStatus.COMPLETED,
              processedAt: now,
            },
          });
          finalRentalStatus = RentalStatus.REFUNDED;
          await this.notificationsService.createForUser(
            {
              userId: verifiedPayment.userId,
              title: 'Refund Completed',
              message:
                'Your rental cancellation was approved and your refund has been completed.',
              relatedTransactionId: rental.rentalId,
            },
            tx,
          );
        }
      }

      await tx.rental.update({
        where: { rentalId: rental.rentalId },
        data: { rentalStatus: finalRentalStatus },
      });

      const notifyUserId =
        userId === rental.renterId ? rental.ownerId : rental.renterId;
      await this.notificationsService.createForUser(
        {
          userId: notifyUserId,
          title: 'Rental Cancelled',
          message: isUnpaid
            ? 'An unpaid rental booking was cancelled.'
            : 'The rental booking was cancelled and refunded.',
          relatedTransactionId: rental.rentalId,
        },
        tx,
      );

      return cancellation;
    });

    return CancellationResponseDto.fromEntity(created);
  }

  async findForUser(userId: string): Promise<CancellationResponseDto[]> {
    const requests = await this.prisma.cancellationRequest.findMany({
      where: {
        OR: [
          { userId },
          { order: { buyerId: userId } },
          { order: { ownerId: userId } },
          { rental: { renterId: userId } },
          { rental: { ownerId: userId } },
        ],
      },
      orderBy: { createdAt: 'desc' },
    });
    return requests.map((r) => CancellationResponseDto.fromEntity(r));
  }

  async findOneForUser(
    cancellationId: string,
    user: AuthenticatedUser,
  ): Promise<CancellationResponseDto> {
    const request = await this.prisma.cancellationRequest.findUnique({
      where: { cancellationId },
      include: {
        order: { select: { buyerId: true, ownerId: true } },
        rental: { select: { renterId: true, ownerId: true } },
      },
    });
    if (!request) {
      throw new NotFoundException('Cancellation request not found');
    }

    const participants = [
      request.userId,
      request.order?.buyerId,
      request.order?.ownerId,
      request.rental?.renterId,
      request.rental?.ownerId,
    ].filter((id): id is string => Boolean(id));

    if (user.role !== Role.ADMIN && !participants.includes(user.userId)) {
      throw new ForbiddenException(
        'You do not have access to this cancellation request',
      );
    }

    return CancellationResponseDto.fromEntity(request);
  }

  async decide(
    cancellationId: string,
    dto: DecideCancellationDto,
  ): Promise<CancellationResponseDto> {
    const updated = await this.prisma.$transaction(async (tx) => {
      const request = await tx.cancellationRequest.findUnique({
        where: { cancellationId },
      });
      if (!request) {
        throw new NotFoundException('Cancellation request not found');
      }
      if (request.requestStatus !== CancellationRequestStatus.PENDING) {
        throw new ConflictException('Cancellation request already decided');
      }

      const saved = await tx.cancellationRequest.update({
        where: { cancellationId },
        data: { requestStatus: dto.decision },
      });

      if (dto.decision === CancellationRequestStatus.APPROVED) {
        if (request.orderId) {
          const order = await tx.order.update({
            where: { orderId: request.orderId },
            data: { orderStatus: OrderStatus.CANCELLED },
          });
          await tx.item.updateMany({
            where: {
              itemId: order.itemId,
              itemStatus: { in: [ItemStatus.RESERVED, ItemStatus.SOLD] },
            },
            data: { itemStatus: ItemStatus.AVAILABLE },
          });
        } else if (request.rentalId) {
          await tx.rental.update({
            where: { rentalId: request.rentalId },
            data: { rentalStatus: RentalStatus.CANCELLED },
          });
        }
      }

      const relatedId =
        request.orderId ?? request.rentalId ?? request.cancellationId;
      await this.notificationsService.createForUser(
        {
          userId: request.userId,
          title:
            dto.decision === CancellationRequestStatus.APPROVED
              ? 'Cancellation Approved'
              : 'Cancellation Rejected',
          message:
            dto.decision === CancellationRequestStatus.APPROVED
              ? 'Your cancellation request has been approved.'
              : 'Your cancellation request was rejected.',
          relatedTransactionId: relatedId,
        },
        tx,
      );

      return saved;
    });

    return CancellationResponseDto.fromEntity(updated);
  }
}

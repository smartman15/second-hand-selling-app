import {
  BadRequestException,
  ConflictException,
  ForbiddenException,
  Injectable,
  NotFoundException,
  Optional,
} from '@nestjs/common';
import {
  ExtensionStatus,
  ItemStatus,
  MeetupStatus,
  OrderStatus,
  PaymentStatus,
  PenaltyPaymentStatus,
  RentalStatus,
} from '../common/enums/domain.enum.js';
import { Role } from '../common/enums/role.enum.js';
import type { AuthenticatedUser } from '../common/interfaces/authenticated-user.interface.js';
import { roundCurrency, toNumber } from '../common/utils/decimal.util.js';
import type { Prisma } from '../generated/prisma/client.js';
import { NotificationsService } from '../notifications/notifications.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import {
  RequestPaymentProofUploadUrlDto,
  SignedDownloadUrlResponseDto,
  SignedUploadUrlResponseDto,
} from '../storage/dto/storage.dto.js';
import { StorageService } from '../storage/storage.service.js';
import { CreatePaymentDto, RejectPaymentDto } from './dto/create-payment.dto.js';
import { PaymentResponseDto, QueryPaymentsDto } from './dto/payment-response.dto.js';

const RETRYABLE_STATUSES: string[] = [
  OrderStatus.PENDING_PAYMENT,
  OrderStatus.PAYMENT_FAILED,
];

@Injectable()
export class PaymentsService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly notificationsService: NotificationsService,
    @Optional() private readonly storageService?: StorageService,
  ) {}

  private assertSingleTarget(dto: CreatePaymentDto): void {
    const targets = [
      dto.orderId,
      dto.rentalId,
      dto.rentalExtensionId,
      dto.penaltyId,
    ].filter((v) => v !== undefined);

    if (targets.length !== 1) {
      throw new BadRequestException(
        'Exactly one of orderId, rentalId, rentalExtensionId, or penaltyId must be provided',
      );
    }
  }

  private assertMatchingAmount(expected: number, actual: number): void {
    if (roundCurrency(actual) !== roundCurrency(expected)) {
      throw new BadRequestException(
        `paymentAmount must equal ${roundCurrency(expected).toFixed(2)}`,
      );
    }
  }

  async requestProofUploadUrl(
    userId: string,
    dto: RequestPaymentProofUploadUrlDto,
  ): Promise<SignedUploadUrlResponseDto> {
    const targets = [
      dto.orderId,
      dto.rentalId,
      dto.rentalExtensionId,
      dto.penaltyId,
    ].filter((v) => v !== undefined);
    if (targets.length !== 1) {
      throw new BadRequestException(
        'Exactly one of orderId, rentalId, rentalExtensionId, or penaltyId must be provided',
      );
    }
    if (!this.storageService) {
      throw new BadRequestException('Storage service is not available');
    }

    const now = new Date();
    if (dto.orderId) {
      const order = await this.prisma.order.findUnique({
        where: { orderId: dto.orderId },
      });
      if (!order) throw new NotFoundException('Order not found');
      if (order.buyerId !== userId) {
        throw new ForbiddenException('You can only pay for your own order');
      }
      if (!RETRYABLE_STATUSES.includes(order.orderStatus)) {
        throw new ConflictException('Order is not awaiting payment submission');
      }
      if (
        order.meetupDeadline !== null &&
        order.meetupStatus !== MeetupStatus.AGREED
      ) {
        throw new ConflictException(
          'Meet-up location must be agreed by both parties before payment',
        );
      }
      if (order.paymentDeadline.getTime() < now.getTime()) {
        throw new BadRequestException('Order payment deadline has expired');
      }
    } else if (dto.rentalId) {
      const rental = await this.prisma.rental.findUnique({
        where: { rentalId: dto.rentalId },
      });
      if (!rental) throw new NotFoundException('Rental not found');
      if (rental.renterId !== userId) {
        throw new ForbiddenException('You can only pay for your own rental');
      }
      if (!RETRYABLE_STATUSES.includes(rental.rentalStatus)) {
        throw new ConflictException(
          'Rental is not awaiting payment submission',
        );
      }
      if (
        rental.meetupDeadline !== null &&
        rental.meetupStatus !== MeetupStatus.AGREED
      ) {
        throw new ConflictException(
          'Meet-up location must be agreed by both parties before payment',
        );
      }
      if (rental.paymentDeadline.getTime() < now.getTime()) {
        throw new BadRequestException('Rental payment deadline has expired');
      }
    } else if (dto.rentalExtensionId) {
      const ext = await this.prisma.rentalExtension.findUnique({
        where: { extensionId: dto.rentalExtensionId },
      });
      if (!ext) throw new NotFoundException('Rental extension not found');
      if (ext.renterId !== userId) {
        throw new ForbiddenException(
          'You can only pay for your own rental extension',
        );
      }
      if (ext.extensionStatus !== ExtensionStatus.APPROVED) {
        throw new ConflictException(
          'Rental extension must be approved before payment',
        );
      }
    } else if (dto.penaltyId) {
      const penalty = await this.prisma.penalty.findUnique({
        where: { penaltyId: dto.penaltyId },
        include: { rental: true },
      });
      if (!penalty) throw new NotFoundException('Penalty not found');
      if (penalty.rental.renterId !== userId) {
        throw new ForbiddenException('You can only pay for your own penalty');
      }
      if (penalty.paymentStatus === PenaltyPaymentStatus.PAID) {
        throw new ConflictException('Penalty has already been paid');
      }
    }

    return this.storageService.createPaymentProofUploadUrl(
      userId,
      dto.mimeType,
      dto.fileSize,
    );
  }

  async getProofDownloadUrl(
    paymentId: string,
    user: AuthenticatedUser,
  ): Promise<SignedDownloadUrlResponseDto> {
    const payment = await this.findOneForUser(paymentId, user);
    if (!payment.proofUrl) {
      throw new NotFoundException('Payment proof not found');
    }
    if (!this.storageService) {
      throw new BadRequestException('Storage service is not available');
    }
    return this.storageService.createPaymentProofDownloadUrl(payment.proofUrl);
  }

  private assertValidProofUrl(userId: string, proofUrl: string): void {
    const trimmed = proofUrl.trim();
    if (/^https?:\/\//i.test(trimmed)) {
      return;
    }
    const expectedPrefix = `payments/${userId}/`;
    let decoded: string;
    try {
      decoded = decodeURIComponent(trimmed);
    } catch {
      throw new BadRequestException('Invalid payment proof storage path');
    }
    if (
      /[?#\\]/.test(decoded) ||
      !decoded.startsWith(expectedPrefix) ||
      decoded.length <= expectedPrefix.length ||
      decoded.split(/[/\\]/).some((segment) => segment === '..')
    ) {
      throw new BadRequestException('Invalid payment proof storage path');
    }
  }

  async submitPayment(
    userId: string,
    dto: CreatePaymentDto,
  ): Promise<PaymentResponseDto> {
    this.assertSingleTarget(dto);
    this.assertValidProofUrl(userId, dto.proofUrl);
    const now = new Date();

    const created = await this.prisma.$transaction(async (tx) => {
      if (dto.orderId) {
        const order = await tx.order.findUnique({
          where: { orderId: dto.orderId },
        });
        if (!order) {
          throw new NotFoundException('Order not found');
        }
        if (order.buyerId !== userId) {
          throw new ForbiddenException('You can only pay for your own order');
        }
        if (!RETRYABLE_STATUSES.includes(order.orderStatus)) {
          throw new ConflictException(
            'Order is not awaiting payment submission',
          );
        }
        if (
          order.meetupDeadline !== null &&
          order.meetupStatus !== MeetupStatus.AGREED
        ) {
          throw new ConflictException(
            'Meet-up location must be agreed by both parties before payment',
          );
        }
        if (order.paymentDeadline.getTime() < now.getTime()) {
          await tx.order.update({
            where: { orderId: order.orderId },
            data: { orderStatus: OrderStatus.CANCELLED },
          });
          await tx.item.updateMany({
            where: { itemId: order.itemId, itemStatus: ItemStatus.RESERVED },
            data: { itemStatus: ItemStatus.AVAILABLE },
          });
          throw new BadRequestException('Order payment deadline has expired');
        }

        this.assertMatchingAmount(
          toNumber(order.totalPayment),
          dto.paymentAmount,
        );

        const payment = await tx.payment.create({
          data: {
            orderId: order.orderId,
            userId,
            paymentMethod: dto.paymentMethod,
            paymentAmount: roundCurrency(dto.paymentAmount),
            proofUrl: dto.proofUrl,
            paymentStatus: PaymentStatus.VERIFIED,
            verifiedBy: null,
            verifiedAt: now,
          },
        });

        await this.applyVerifiedPaymentEffects(tx, payment, now);
        return payment;
      }

      if (dto.rentalId) {
        const rental = await tx.rental.findUnique({
          where: { rentalId: dto.rentalId },
        });
        if (!rental) {
          throw new NotFoundException('Rental not found');
        }
        if (rental.renterId !== userId) {
          throw new ForbiddenException('You can only pay for your own rental');
        }
        if (!RETRYABLE_STATUSES.includes(rental.rentalStatus)) {
          throw new ConflictException(
            'Rental is not awaiting payment submission',
          );
        }
        if (
          rental.meetupDeadline !== null &&
          rental.meetupStatus !== MeetupStatus.AGREED
        ) {
          throw new ConflictException(
            'Meet-up location must be agreed by both parties before payment',
          );
        }
        if (rental.paymentDeadline.getTime() < now.getTime()) {
          await tx.rental.update({
            where: { rentalId: rental.rentalId },
            data: { rentalStatus: RentalStatus.CANCELLED },
          });
          throw new BadRequestException('Rental payment deadline has expired');
        }

        this.assertMatchingAmount(
          toNumber(rental.totalPayment),
          dto.paymentAmount,
        );

        const payment = await tx.payment.create({
          data: {
            rentalId: rental.rentalId,
            userId,
            paymentMethod: dto.paymentMethod,
            paymentAmount: roundCurrency(dto.paymentAmount),
            proofUrl: dto.proofUrl,
            paymentStatus: PaymentStatus.VERIFIED,
            verifiedBy: null,
            verifiedAt: now,
          },
        });

        await this.applyVerifiedPaymentEffects(tx, payment, now);
        return payment;
      }

      if (dto.rentalExtensionId) {
        const extension = await tx.rentalExtension.findUnique({
          where: { extensionId: dto.rentalExtensionId },
        });
        if (!extension) {
          throw new NotFoundException('Rental extension not found');
        }
        if (extension.renterId !== userId) {
          throw new ForbiddenException(
            'You can only pay for your own rental extension',
          );
        }
        if (extension.extensionStatus !== ExtensionStatus.APPROVED) {
          throw new ConflictException(
            'Rental extension must be approved before payment',
          );
        }

        const existingVerified = await tx.payment.findFirst({
          where: {
            rentalExtensionId: extension.extensionId,
            paymentStatus: {
              in: [PaymentStatus.PENDING_VERIFICATION, PaymentStatus.VERIFIED],
            },
          },
        });
        if (existingVerified) {
          throw new ConflictException(
            'A payment for this extension is already pending or verified',
          );
        }

        this.assertMatchingAmount(
          toNumber(extension.additionalCost),
          dto.paymentAmount,
        );

        const payment = await tx.payment.create({
          data: {
            rentalExtensionId: extension.extensionId,
            userId,
            paymentMethod: dto.paymentMethod,
            paymentAmount: roundCurrency(dto.paymentAmount),
            proofUrl: dto.proofUrl,
            paymentStatus: PaymentStatus.VERIFIED,
            verifiedBy: null,
            verifiedAt: now,
          },
        });

        await this.applyVerifiedPaymentEffects(tx, payment, now);
        return payment;
      }

      const penalty = await tx.penalty.findUnique({
        where: { penaltyId: dto.penaltyId! },
        include: { rental: true },
      });
      if (!penalty) {
        throw new NotFoundException('Penalty not found');
      }
      if (penalty.rental.renterId !== userId) {
        throw new ForbiddenException('You can only pay for your own penalty');
      }
      if (penalty.paymentStatus === PenaltyPaymentStatus.PAID) {
        throw new ConflictException('Penalty has already been paid');
      }

      const existingPending = await tx.payment.findFirst({
        where: {
          penaltyId: penalty.penaltyId,
          paymentStatus: {
            in: [PaymentStatus.PENDING_VERIFICATION, PaymentStatus.VERIFIED],
          },
        },
      });
      if (existingPending) {
        throw new ConflictException(
          'A payment for this penalty is already pending or verified',
        );
      }

      this.assertMatchingAmount(
        toNumber(penalty.penaltyAmount),
        dto.paymentAmount,
      );

      const payment = await tx.payment.create({
        data: {
          penaltyId: penalty.penaltyId,
          userId,
          paymentMethod: dto.paymentMethod,
          paymentAmount: roundCurrency(dto.paymentAmount),
          proofUrl: dto.proofUrl,
          paymentStatus: PaymentStatus.VERIFIED,
          verifiedBy: null,
          verifiedAt: now,
        },
      });

      await this.applyVerifiedPaymentEffects(tx, payment, now);
      return payment;
    });

    return PaymentResponseDto.fromEntity(created);
  }

  async findAllForAdmin(query: QueryPaymentsDto): Promise<PaymentResponseDto[]> {
    const payments = await this.prisma.payment.findMany({
      where: query.status ? { paymentStatus: query.status } : undefined,
      orderBy: { createdAt: 'desc' },
    });
    return payments.map((p) => PaymentResponseDto.fromEntity(p));
  }

  async findForUser(userId: string): Promise<PaymentResponseDto[]> {
    const payments = await this.prisma.payment.findMany({
      where: { userId },
      orderBy: { createdAt: 'desc' },
    });
    return payments.map((p) => PaymentResponseDto.fromEntity(p));
  }

  async findOneForUser(
    paymentId: string,
    user: AuthenticatedUser,
  ): Promise<PaymentResponseDto> {
    const payment = await this.prisma.payment.findUnique({
      where: { paymentId },
      include: {
        order: { select: { ownerId: true } },
        rental: { select: { ownerId: true } },
        rentalExtension: {
          select: { rental: { select: { ownerId: true } } },
        },
        penalty: {
          select: { rental: { select: { ownerId: true } } },
        },
      },
    });
    if (!payment) {
      throw new NotFoundException('Payment not found');
    }

    const relatedOwnerId =
      payment.order?.ownerId ??
      payment.rental?.ownerId ??
      payment.rentalExtension?.rental?.ownerId ??
      payment.penalty?.rental?.ownerId ??
      null;
    if (
      user.role !== Role.ADMIN &&
      payment.userId !== user.userId &&
      relatedOwnerId !== user.userId
    ) {
      throw new ForbiddenException('You do not have access to this payment');
    }

    return PaymentResponseDto.fromEntity(payment);
  }

  private async applyVerifiedPaymentEffects(
    tx: Prisma.TransactionClient,
    payment: {
      orderId: string | null;
      rentalId: string | null;
      rentalExtensionId: string | null;
      penaltyId: string | null;
    },
    now: Date,
  ): Promise<void> {
    if (payment.orderId) {
      const order = await tx.order.findUnique({
        where: { orderId: payment.orderId },
      });
      if (!order) {
        throw new NotFoundException('Order not found');
      }
      if (
        order.orderStatus === OrderStatus.CANCELLED ||
        order.paymentDeadline.getTime() < now.getTime()
      ) {
        throw new ConflictException(
          'Order has expired or been cancelled; late payment cannot reactivate it',
        );
      }

      await tx.order.update({
        where: { orderId: order.orderId },
        data: { orderStatus: OrderStatus.ACTIVE },
      });
      await tx.item.update({
        where: { itemId: order.itemId },
        data: { itemStatus: ItemStatus.SOLD },
      });

      await Promise.all([
        this.notificationsService.createForUser(
          {
            userId: order.buyerId,
            title: 'Payment Verified',
            message:
              'Your order payment has been verified and your order is now active.',
            relatedTransactionId: order.orderId,
          },
          tx,
        ),
        this.notificationsService.createForUser(
          {
            userId: order.ownerId,
            title: 'New Paid Order',
            message:
              'A buyer has completed payment for your item. Please prepare shipment.',
            relatedTransactionId: order.orderId,
          },
          tx,
        ),
      ]);
    } else if (payment.rentalId) {
      const rental = await tx.rental.findUnique({
        where: { rentalId: payment.rentalId },
      });
      if (!rental) {
        throw new NotFoundException('Rental not found');
      }
      if (
        rental.rentalStatus === RentalStatus.CANCELLED ||
        rental.paymentDeadline.getTime() < now.getTime()
      ) {
        throw new ConflictException(
          'Rental has expired or been cancelled; late payment cannot reactivate it',
        );
      }

      await tx.rental.update({
        where: { rentalId: rental.rentalId },
        data: { rentalStatus: RentalStatus.ACTIVE },
      });
      await tx.item.updateMany({
        where: {
          itemId: rental.itemId,
          itemStatus: { in: [ItemStatus.AVAILABLE, ItemStatus.RESERVED] },
        },
        data: { itemStatus: ItemStatus.RENTED },
      });

      await Promise.all([
        this.notificationsService.createForUser(
          {
            userId: rental.renterId,
            title: 'Rental Payment Verified',
            message:
              'Your rental payment has been verified and your rental is now active.',
            relatedTransactionId: rental.rentalId,
          },
          tx,
        ),
        this.notificationsService.createForUser(
          {
            userId: rental.ownerId,
            title: 'New Paid Rental',
            message:
              'A renter has completed payment and the rental is now active.',
            relatedTransactionId: rental.rentalId,
          },
          tx,
        ),
      ]);
    } else if (payment.rentalExtensionId) {
      const extension = await tx.rentalExtension.findUnique({
        where: { extensionId: payment.rentalExtensionId },
        include: { rental: true },
      });
      if (!extension) {
        throw new NotFoundException('Rental extension not found');
      }

      await tx.rental.update({
        where: { rentalId: extension.rentalId },
        data: {
          endDate: extension.requestedEndDate,
          totalPayment: roundCurrency(
            toNumber(extension.rental.totalPayment) +
              toNumber(extension.additionalCost),
          ),
          ...(extension.rental.rentalStatus === RentalStatus.OVERDUE
            ? { rentalStatus: RentalStatus.ACTIVE }
            : {}),
        },
      });

      await Promise.all([
        this.notificationsService.createForUser(
          {
            userId: extension.renterId,
            title: 'Extension Payment Verified',
            message: 'Your rental extension payment has been verified.',
            relatedTransactionId: extension.rentalId,
          },
          tx,
        ),
        this.notificationsService.createForUser(
          {
            userId: extension.rental.ownerId,
            title: 'Rental Extension Paid',
            message: 'The renter has paid for the approved rental extension.',
            relatedTransactionId: extension.rentalId,
          },
          tx,
        ),
      ]);
    } else if (payment.penaltyId) {
      const penalty = await tx.penalty.update({
        where: { penaltyId: payment.penaltyId },
        data: {
          paymentStatus: PenaltyPaymentStatus.PAID,
          paidAt: now,
        },
        include: { rental: true },
      });

      const unpaidCount = await tx.penalty.count({
        where: {
          rentalId: penalty.rentalId,
          paymentStatus: PenaltyPaymentStatus.UNPAID,
        },
      });

      if (
        unpaidCount === 0 &&
        penalty.rental.rentalStatus === RentalStatus.RETURNED
      ) {
        await tx.rental.update({
          where: { rentalId: penalty.rentalId },
          data: { rentalStatus: RentalStatus.COMPLETED },
        });
        await tx.item.updateMany({
          where: {
            itemId: penalty.rental.itemId,
            itemStatus: ItemStatus.RENTED,
          },
          data: { itemStatus: ItemStatus.AVAILABLE },
        });
      }

      await this.notificationsService.createForUser(
        {
          userId: penalty.rental.renterId,
          title: 'Penalty Payment Verified',
          message: 'Your late return penalty payment has been verified.',
          relatedTransactionId: penalty.rentalId,
        },
        tx,
      );
    }
  }

  async verifyPayment(
    paymentId: string,
    adminId: string,
  ): Promise<PaymentResponseDto> {
    const now = new Date();

    const verified = await this.prisma.$transaction(async (tx) => {
      const payment = await tx.payment.findUnique({
        where: { paymentId },
      });
      if (!payment) {
        throw new NotFoundException('Payment not found');
      }
      if (payment.paymentStatus !== PaymentStatus.PENDING_VERIFICATION) {
        throw new ConflictException('Payment is not pending verification');
      }

      await this.applyVerifiedPaymentEffects(tx, payment, now);

      return tx.payment.update({
        where: { paymentId },
        data: {
          paymentStatus: PaymentStatus.VERIFIED,
          verifiedBy: adminId,
          verifiedAt: now,
        },
      });
    });

    return PaymentResponseDto.fromEntity(verified);
  }

  async rejectPayment(
    paymentId: string,
    adminId: string,
    dto: RejectPaymentDto,
  ): Promise<PaymentResponseDto> {
    const now = new Date();

    const rejected = await this.prisma.$transaction(async (tx) => {
      const payment = await tx.payment.findUnique({ where: { paymentId } });
      if (!payment) {
        throw new NotFoundException('Payment not found');
      }
      if (payment.paymentStatus !== PaymentStatus.PENDING_VERIFICATION) {
        throw new ConflictException('Payment is not pending verification');
      }

      const reasonSuffix = dto.reason ? `: ${dto.reason}` : '';
      let relatedTxId = payment.paymentId;

      if (payment.orderId) {
        const order = await tx.order.findUnique({
          where: { orderId: payment.orderId },
        });
        if (order) {
          relatedTxId = order.orderId;
          const isExpired = order.paymentDeadline.getTime() < now.getTime();
          await tx.order.update({
            where: { orderId: order.orderId },
            data: {
              orderStatus: isExpired
                ? OrderStatus.CANCELLED
                : OrderStatus.PAYMENT_FAILED,
            },
          });
          if (isExpired) {
            await tx.item.updateMany({
              where: { itemId: order.itemId, itemStatus: ItemStatus.RESERVED },
              data: { itemStatus: ItemStatus.AVAILABLE },
            });
          }
        }
      } else if (payment.rentalId) {
        const rental = await tx.rental.findUnique({
          where: { rentalId: payment.rentalId },
        });
        if (rental) {
          relatedTxId = rental.rentalId;
          const isExpired = rental.paymentDeadline.getTime() < now.getTime();
          await tx.rental.update({
            where: { rentalId: rental.rentalId },
            data: {
              rentalStatus: isExpired
                ? RentalStatus.CANCELLED
                : RentalStatus.PAYMENT_FAILED,
            },
          });
        }
      }

      await this.notificationsService.createForUser(
        {
          userId: payment.userId,
          title: 'Payment Rejected',
          message: `Your payment proof was rejected${reasonSuffix}.`,
          relatedTransactionId: relatedTxId,
        },
        tx,
      );

      return tx.payment.update({
        where: { paymentId },
        data: {
          paymentStatus: PaymentStatus.REJECTED,
          verifiedBy: adminId,
          verifiedAt: now,
        },
      });
    });

    return PaymentResponseDto.fromEntity(rejected);
  }
}

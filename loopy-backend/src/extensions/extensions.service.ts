import {
  BadRequestException,
  ConflictException,
  ForbiddenException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import {
  ExtensionStatus,
  RentalStatus,
} from '../common/enums/domain.enum.js';
import { Role } from '../common/enums/role.enum.js';
import type { AuthenticatedUser } from '../common/interfaces/authenticated-user.interface.js';
import {
  calculateDaysBetween,
  parseUtcDateOnly,
} from '../common/utils/date.util.js';
import { roundCurrency, toNumber } from '../common/utils/decimal.util.js';
import { NotificationsService } from '../notifications/notifications.service.js';
import { PaymentResponseDto } from '../payments/dto/payment-response.dto.js';
import { PaymentsService } from '../payments/payments.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { RentalsService } from '../rentals/rentals.service.js';
import { ExtensionResponseDto } from './dto/extension-response.dto.js';
import {
  CreateExtensionDto,
  DecideExtensionDto,
  PayExtensionDto,
} from './dto/extension.dto.js';

@Injectable()
export class ExtensionsService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly rentalsService: RentalsService,
    private readonly paymentsService: PaymentsService,
    private readonly notificationsService: NotificationsService,
  ) {}

  async requestExtension(
    rentalId: string,
    renterId: string,
    dto: CreateExtensionDto,
  ): Promise<ExtensionResponseDto> {
    const requestedEndDate = parseUtcDateOnly(dto.requestedEndDate);
    if (Number.isNaN(requestedEndDate.getTime())) {
      throw new BadRequestException('Invalid requestedEndDate');
    }

    const rental = await this.prisma.rental.findUnique({
      where: { rentalId },
      include: { item: true },
    });
    if (!rental) {
      throw new NotFoundException('Rental not found');
    }
    if (rental.renterId !== renterId) {
      throw new ForbiddenException(
        'Only the renter can request a rental extension',
      );
    }
    if (
      rental.rentalStatus !== RentalStatus.ACTIVE &&
      rental.rentalStatus !== RentalStatus.OVERDUE
    ) {
      throw new ConflictException(
        'Rental must be ACTIVE or OVERDUE to request an extension',
      );
    }

    const extraDays = calculateDaysBetween(rental.endDate, requestedEndDate);
    if (extraDays <= 0) {
      throw new BadRequestException(
        'requestedEndDate must be after the current rental endDate',
      );
    }

    const conflicts = await this.rentalsService.findConflictingRentals(
      this.prisma,
      rental.itemId,
      rental.endDate,
      requestedEndDate,
      rental.rentalId,
    );
    if (conflicts.length > 0) {
      throw new ConflictException(
        'Requested extension period overlaps with another rental schedule',
      );
    }

    const dailyRate =
      rental.item.rentalPrice !== null
        ? toNumber(rental.item.rentalPrice)
        : toNumber(rental.rentalPrice);
    const additionalCost = roundCurrency(dailyRate * extraDays);

    const created = await this.prisma.$transaction(async (tx) => {
      const extension = await tx.rentalExtension.create({
        data: {
          rentalId,
          renterId,
          requestedEndDate,
          additionalCost,
          extensionStatus: ExtensionStatus.PENDING,
        },
      });

      await this.notificationsService.createForUser(
        {
          userId: rental.ownerId,
          title: 'Rental Extension Requested',
          message: `Renter requested to extend rental until ${dto.requestedEndDate.slice(0, 10)}.`,
          relatedTransactionId: rentalId,
        },
        tx,
      );

      return extension;
    });

    return ExtensionResponseDto.fromEntity(created);
  }

  async findForRental(
    rentalId: string,
    user: AuthenticatedUser,
  ): Promise<ExtensionResponseDto[]> {
    const rental = await this.prisma.rental.findUnique({ where: { rentalId } });
    if (!rental) {
      throw new NotFoundException('Rental not found');
    }
    if (
      user.role !== Role.ADMIN &&
      rental.renterId !== user.userId &&
      rental.ownerId !== user.userId
    ) {
      throw new ForbiddenException(
        'You do not have access to this rental extensions list',
      );
    }

    const extensions = await this.prisma.rentalExtension.findMany({
      where: { rentalId },
      orderBy: { createdAt: 'desc' },
    });
    return extensions.map((ext) => ExtensionResponseDto.fromEntity(ext));
  }

  async decide(
    extensionId: string,
    ownerId: string,
    dto: DecideExtensionDto,
  ): Promise<ExtensionResponseDto> {
    const updated = await this.prisma.$transaction(async (tx) => {
      const extension = await tx.rentalExtension.findUnique({
        where: { extensionId },
        include: { rental: true },
      });
      if (!extension) {
        throw new NotFoundException('Rental extension not found');
      }
      if (extension.rental.ownerId !== ownerId) {
        throw new ForbiddenException(
          'Only the item owner can decide on this extension request',
        );
      }
      if (extension.extensionStatus !== ExtensionStatus.PENDING) {
        throw new ConflictException('Extension decision has already been made');
      }

      if (dto.decision === ExtensionStatus.APPROVED) {
        const conflicts = await this.rentalsService.findConflictingRentals(
          tx,
          extension.rental.itemId,
          extension.rental.endDate,
          extension.requestedEndDate,
          extension.rentalId,
        );
        if (conflicts.length > 0) {
          throw new ConflictException(
            'Cannot approve extension because another rental overlaps the period',
          );
        }

        await tx.rentalExtension.updateMany({
          where: {
            rentalId: extension.rentalId,
            extensionStatus: ExtensionStatus.PENDING,
            NOT: { extensionId },
          },
          data: { extensionStatus: ExtensionStatus.REJECTED },
        });
      }

      const saved = await tx.rentalExtension.update({
        where: { extensionId },
        data: { extensionStatus: dto.decision },
      });

      await this.notificationsService.createForUser(
        {
          userId: extension.renterId,
          title:
            dto.decision === ExtensionStatus.APPROVED
              ? 'Rental Extension Approved'
              : 'Rental Extension Rejected',
          message:
            dto.decision === ExtensionStatus.APPROVED
              ? 'Your rental extension request was approved. Please complete the additional payment.'
              : 'Your rental extension request was rejected by the owner.',
          relatedTransactionId: extension.rentalId,
        },
        tx,
      );

      return saved;
    });

    return ExtensionResponseDto.fromEntity(updated);
  }

  async cancel(
    extensionId: string,
    renterId: string,
  ): Promise<ExtensionResponseDto> {
    const extension = await this.prisma.rentalExtension.findUnique({
      where: { extensionId },
    });
    if (!extension) {
      throw new NotFoundException('Rental extension not found');
    }
    if (extension.renterId !== renterId) {
      throw new ForbiddenException(
        'Only the renter can cancel this extension request',
      );
    }
    if (extension.extensionStatus !== ExtensionStatus.PENDING) {
      throw new ConflictException(
        'Only PENDING extension requests can be cancelled',
      );
    }

    const updated = await this.prisma.rentalExtension.update({
      where: { extensionId },
      data: { extensionStatus: ExtensionStatus.CANCELLED },
    });
    return ExtensionResponseDto.fromEntity(updated);
  }

  async payExtension(
    extensionId: string,
    renterId: string,
    dto: PayExtensionDto,
  ): Promise<PaymentResponseDto> {
    const extension = await this.prisma.rentalExtension.findUnique({
      where: { extensionId },
    });
    if (!extension) {
      throw new NotFoundException('Rental extension not found');
    }

    return this.paymentsService.submitPayment(renterId, {
      rentalExtensionId: extensionId,
      paymentMethod: dto.paymentMethod,
      paymentAmount: toNumber(extension.additionalCost),
      proofUrl: dto.proofUrl,
    });
  }
}

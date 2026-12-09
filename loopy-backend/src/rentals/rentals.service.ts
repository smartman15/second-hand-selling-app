import {
  BadRequestException,
  ConflictException,
  ForbiddenException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import { AddressesService } from '../addresses/addresses.service.js';
import {
  ItemStatus,
  MeetupProposalStatus,
  MeetupStatus,
  OrderStatus,
  RentalStatus,
  TransactionType,
} from '../common/enums/domain.enum.js';
import { Role } from '../common/enums/role.enum.js';
import type { AuthenticatedUser } from '../common/interfaces/authenticated-user.interface.js';
import {
  calculateDaysBetween,
  parseUtcDateOnly,
  todayUtcDateOnly,
} from '../common/utils/date.util.js';
import { roundCurrency, toNumber } from '../common/utils/decimal.util.js';
import { resolveShippingAddress } from '../common/utils/shipping-address.util.js';
import { NotificationsService } from '../notifications/notifications.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { CheckRentalAvailabilityDto } from './dto/check-availability.dto.js';
import { CreateRentalDto } from './dto/create-rental.dto.js';
import {
  RentalAvailabilityResponseDto,
  RentalResponseDto,
} from './dto/rental-response.dto.js';

const PAYMENT_WINDOW_MS = 24 * 60 * 60 * 1000;

const NON_BLOCKING_RENTAL_STATUSES: string[] = [
  RentalStatus.CANCELLED,
  RentalStatus.REFUNDED,
  RentalStatus.COMPLETED,
  RentalStatus.PAYMENT_FAILED,
];

const RENTAL_INCLUDE = {
  item: {
    select: {
      itemId: true,
      itemName: true,
      condition: true,
      transactionType: true,
    },
  },
} as const;

interface RentalOverlapClient {
  rental: {
    findMany: PrismaService['rental']['findMany'];
  };
}

@Injectable()
export class RentalsService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly addressesService: AddressesService,
    private readonly notificationsService: NotificationsService,
  ) {}

  private validateDateRange(
    startDateStr: string,
    endDateStr: string,
  ): { startDate: Date; endDate: Date; days: number } {
    const startDate = parseUtcDateOnly(startDateStr);
    const endDate = parseUtcDateOnly(endDateStr);
    const today = todayUtcDateOnly();

    if (
      Number.isNaN(startDate.getTime()) ||
      Number.isNaN(endDate.getTime())
    ) {
      throw new BadRequestException('Invalid rental dates');
    }
    if (startDate.getTime() < today.getTime()) {
      throw new BadRequestException('startDate cannot be in the past');
    }
    if (endDate.getTime() < startDate.getTime()) {
      throw new BadRequestException('endDate cannot be before startDate');
    }
    const days = Math.max(1, calculateDaysBetween(startDate, endDate));

    return { startDate, endDate, days };
  }

  async findConflictingRentals(
    client: RentalOverlapClient,
    itemId: string,
    startDate: Date,
    endDate: Date,
    excludeRentalId?: string,
  ) {
    const now = new Date();
    const isSameDay = startDate.getTime() === endDate.getTime();
    return client.rental.findMany({
      where: {
        itemId,
        ...(excludeRentalId ? { NOT: { rentalId: excludeRentalId } } : {}),
        rentalStatus: { notIn: NON_BLOCKING_RENTAL_STATUSES },
        ...(isSameDay
          ? { startDate: { lte: startDate }, endDate: { gte: startDate } }
          : { startDate: { lt: endDate }, endDate: { gt: startDate } }),
        NOT: {
          AND: [
            {
              rentalStatus: {
                in: [
                  RentalStatus.PENDING_PAYMENT,
                  RentalStatus.PAYMENT_FAILED,
                ],
              },
            },
            { paymentDeadline: { lt: now } },
          ],
        },
      },
      select: {
        rentalId: true,
        startDate: true,
        endDate: true,
        rentalStatus: true,
      },
      orderBy: { startDate: 'asc' },
    });
  }

  private assertRentableItem(item: {
    transactionType: string;
    itemStatus: string;
    rentalPrice: unknown;
  }): void {
    if (
      item.transactionType !== TransactionType.RENT &&
      item.transactionType !== TransactionType.BOTH
    ) {
      throw new BadRequestException('Item is not available for rental');
    }
    if (
      item.itemStatus === ItemStatus.INACTIVE ||
      item.itemStatus === ItemStatus.SOLD ||
      item.itemStatus === ItemStatus.RESERVED
    ) {
      throw new ConflictException('Item is currently not available for rental');
    }
    if (item.rentalPrice === null) {
      throw new BadRequestException('Item does not have a rental price');
    }
  }

  async checkAvailability(
    itemId: string,
    query: CheckRentalAvailabilityDto,
  ): Promise<RentalAvailabilityResponseDto> {
    const { startDate, endDate, days } = this.validateDateRange(
      query.startDate,
      query.endDate,
    );

    const item = await this.prisma.item.findUnique({ where: { itemId } });
    if (!item) {
      throw new NotFoundException('Item not found');
    }

    this.assertRentableItem(item);

    const conflicts = await this.findConflictingRentals(
      this.prisma,
      itemId,
      startDate,
      endDate,
    );

    const dailyRate = roundCurrency(toNumber(item.rentalPrice));
    const estimatedRentalPrice = roundCurrency(dailyRate * days);

    return new RentalAvailabilityResponseDto({
      itemId,
      available: conflicts.length === 0,
      startDate,
      endDate,
      days,
      dailyRate,
      estimatedRentalPrice,
      conflictingPeriods: conflicts,
    });
  }

  async create(
    renterId: string,
    dto: CreateRentalDto,
  ): Promise<RentalResponseDto> {
    const { startDate, endDate, days } = this.validateDateRange(
      dto.startDate,
      dto.endDate,
    );
    let shippingAddress = 'COD Meet-up (Pending Agreement)';
    if (dto.meetupLocation) {
      shippingAddress = dto.meetupLocation.addressValue;
    } else if (dto.addressId || dto.shippingAddress) {
      shippingAddress = await resolveShippingAddress(
        this.addressesService,
        renterId,
        dto.addressId,
        dto.shippingAddress,
      );
    }

    const created = await this.prisma.$transaction(async (tx) => {
      await tx.$executeRaw`SELECT 1 FROM "Items" WHERE "item_id" = ${dto.itemId}::uuid FOR UPDATE`;

      const item = await tx.item.findUnique({
        where: { itemId: dto.itemId },
      });
      if (!item) {
        throw new NotFoundException('Item not found');
      }
      if (item.ownerId === renterId) {
        throw new BadRequestException('Cannot rent your own item');
      }

      if (item.itemStatus === ItemStatus.RESERVED) {
        const expiredOrders = await tx.order.updateMany({
          where: {
            itemId: dto.itemId,
            orderStatus: {
              in: [OrderStatus.PENDING_PAYMENT, OrderStatus.PAYMENT_FAILED],
            },
            paymentDeadline: { lt: new Date() },
          },
          data: { orderStatus: OrderStatus.CANCELLED },
        });
        if (expiredOrders.count > 0) {
          await tx.item.update({
            where: { itemId: item.itemId },
            data: { itemStatus: ItemStatus.AVAILABLE },
          });
          item.itemStatus = ItemStatus.AVAILABLE;
        }
      }

      this.assertRentableItem(item);

      const conflicts = await this.findConflictingRentals(
        tx,
        dto.itemId,
        startDate,
        endDate,
      );
      if (conflicts.length > 0) {
        throw new ConflictException(
          'Selected rental dates overlap with an existing rental schedule',
        );
      }

      const dailyRate = toNumber(item.rentalPrice);
      const rentalPrice = roundCurrency(dailyRate * days);
      const totalPayment = rentalPrice;
      const now = new Date();
      const meetupDeadline = new Date(now.getTime() + PAYMENT_WINDOW_MS);
      const paymentDeadline = new Date(now.getTime() + PAYMENT_WINDOW_MS);
      const initialMeetupStatus = MeetupStatus.AGREED;

      const rental = await tx.rental.create({
        data: {
          itemId: item.itemId,
          renterId,
          ownerId: item.ownerId,
          startDate,
          endDate,
          rentalPrice,
          totalPayment,
          shippingAddress,
          rentalStatus: RentalStatus.PENDING_PAYMENT,
          paymentDeadline,
          meetupStatus: initialMeetupStatus,
          meetupDeadline,
        },
        include: RENTAL_INCLUDE,
      });

      if (dto.meetupLocation) {
        await tx.meetupProposal.create({
          data: {
            rentalId: rental.rentalId,
            proposedBy: renterId,
            addressValue: dto.meetupLocation.addressValue,
            latitude: dto.meetupLocation.latitude,
            longitude: dto.meetupLocation.longitude,
            placeId: dto.meetupLocation.placeId ?? null,
            notes: dto.meetupLocation.notes ?? null,
            proposalStatus: MeetupProposalStatus.PENDING,
          },
        });
        await this.notificationsService.createForUser(
          {
            userId: item.ownerId,
            title: 'Meet-up Location Proposed',
            message: `Renter proposed a COD meet-up location for "${item.itemName}": ${dto.meetupLocation.addressValue}`,
            relatedTransactionId: rental.rentalId,
          },
          tx,
        );
      }

      await this.notificationsService.createForUser(
        {
          userId: renterId,
          title: 'Rental Created',
          message: `Rental for "${item.itemName}" created. Agree on a COD meet-up location to proceed with payment.`,
          relatedTransactionId: rental.rentalId,
        },
        tx,
      );

      return rental;
    });

    return RentalResponseDto.fromEntity(created);
  }

  async findForRenter(renterId: string): Promise<RentalResponseDto[]> {
    const rentals = await this.prisma.rental.findMany({
      where: { renterId },
      include: RENTAL_INCLUDE,
      orderBy: { createdAt: 'desc' },
    });
    return rentals.map((r) => RentalResponseDto.fromEntity(r));
  }

  async findIncomingForOwner(ownerId: string): Promise<RentalResponseDto[]> {
    const rentals = await this.prisma.rental.findMany({
      where: { ownerId },
      include: RENTAL_INCLUDE,
      orderBy: { createdAt: 'desc' },
    });
    return rentals.map((r) => RentalResponseDto.fromEntity(r));
  }

  async findOneForUser(
    rentalId: string,
    user: AuthenticatedUser,
  ): Promise<RentalResponseDto> {
    const rental = await this.prisma.rental.findUnique({
      where: { rentalId },
      include: RENTAL_INCLUDE,
    });
    if (!rental) {
      throw new NotFoundException('Rental not found');
    }
    if (
      user.role !== Role.ADMIN &&
      rental.renterId !== user.userId &&
      rental.ownerId !== user.userId
    ) {
      throw new ForbiddenException('You do not have access to this rental');
    }
    return RentalResponseDto.fromEntity(rental);
  }
}

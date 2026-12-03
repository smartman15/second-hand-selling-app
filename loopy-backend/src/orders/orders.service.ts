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
import { roundCurrency, toNumber } from '../common/utils/decimal.util.js';
import { resolveShippingAddress } from '../common/utils/shipping-address.util.js';
import { NotificationsService } from '../notifications/notifications.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { CreateOrderDto } from './dto/create-order.dto.js';
import { OrderResponseDto } from './dto/order-response.dto.js';

const PAYMENT_WINDOW_MS = 24 * 60 * 60 * 1000;

const BLOCKING_RENTAL_STATUSES: string[] = [
  RentalStatus.PENDING_PAYMENT,
  RentalStatus.PENDING_VERIFICATION,
  RentalStatus.PAID,
  RentalStatus.PROCESSING,
  RentalStatus.SHIPPED,
  RentalStatus.DELIVERED,
  RentalStatus.ACTIVE,
  RentalStatus.OVERDUE,
  RentalStatus.RETURNED,
];

const ORDER_INCLUDE = {
  item: {
    select: {
      itemId: true,
      itemName: true,
      condition: true,
      transactionType: true,
    },
  },
} as const;

@Injectable()
export class OrdersService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly addressesService: AddressesService,
    private readonly notificationsService: NotificationsService,
  ) {}

  async create(
    buyerId: string,
    dto: CreateOrderDto,
  ): Promise<OrderResponseDto> {
    let shippingAddress = 'COD Meet-up (Pending Agreement)';
    if (dto.meetupLocation) {
      shippingAddress = dto.meetupLocation.addressValue;
    } else if (dto.addressId || dto.shippingAddress) {
      shippingAddress = await resolveShippingAddress(
        this.addressesService,
        buyerId,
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
      if (item.ownerId === buyerId) {
        throw new BadRequestException('Cannot purchase your own item');
      }
      if (
        item.transactionType !== TransactionType.SALE &&
        item.transactionType !== TransactionType.BOTH
      ) {
        throw new BadRequestException('Item is not available for purchase');
      }
      const now = new Date();
      if (item.itemStatus === ItemStatus.RESERVED) {
        const expiredOrders = await tx.order.updateMany({
          where: {
            itemId: dto.itemId,
            orderStatus: {
              in: [OrderStatus.PENDING_PAYMENT, OrderStatus.PAYMENT_FAILED],
            },
            paymentDeadline: { lt: now },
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

      if (item.itemStatus !== ItemStatus.AVAILABLE) {
        throw new ConflictException('Item is currently not available');
      }
      if (item.sellingPrice === null) {
        throw new BadRequestException('Item does not have a selling price');
      }

      const activeRental = await tx.rental.findFirst({
        where: {
          itemId: dto.itemId,
          rentalStatus: { in: BLOCKING_RENTAL_STATUSES },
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
        select: { rentalId: true },
      });
      if (activeRental) {
        throw new ConflictException(
          'Item has an active or pending rental and cannot be purchased right now',
        );
      }

      const orderPrice = roundCurrency(toNumber(item.sellingPrice));
      const totalPayment = orderPrice;
      const meetupDeadline = new Date(now.getTime() + PAYMENT_WINDOW_MS);
      const paymentDeadline = new Date(now.getTime() + PAYMENT_WINDOW_MS);
      const initialMeetupStatus = dto.meetupLocation
        ? MeetupStatus.PROPOSED
        : MeetupStatus.PENDING;

      await tx.item.update({
        where: { itemId: item.itemId },
        data: { itemStatus: ItemStatus.RESERVED },
      });

      const order = await tx.order.create({
        data: {
          itemId: item.itemId,
          buyerId,
          ownerId: item.ownerId,
          shippingAddress,
          orderPrice,
          totalPayment,
          orderStatus: OrderStatus.PENDING_PAYMENT,
          paymentDeadline,
          meetupStatus: initialMeetupStatus,
          meetupDeadline,
        },
        include: ORDER_INCLUDE,
      });

      if (dto.meetupLocation) {
        await tx.meetupProposal.create({
          data: {
            orderId: order.orderId,
            proposedBy: buyerId,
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
            message: `Buyer proposed a COD meet-up location for "${item.itemName}": ${dto.meetupLocation.addressValue}`,
            relatedTransactionId: order.orderId,
          },
          tx,
        );
      }

      await this.notificationsService.createForUser(
        {
          userId: buyerId,
          title: 'Order Created',
          message: `Order for "${item.itemName}" created. Agree on a COD meet-up location to proceed with payment.`,
          relatedTransactionId: order.orderId,
        },
        tx,
      );

      return order;
    });

    return OrderResponseDto.fromEntity(created);
  }

  async findForBuyer(buyerId: string): Promise<OrderResponseDto[]> {
    const orders = await this.prisma.order.findMany({
      where: { buyerId },
      include: ORDER_INCLUDE,
      orderBy: { createdAt: 'desc' },
    });
    return orders.map((order) => OrderResponseDto.fromEntity(order));
  }

  async findIncomingForOwner(ownerId: string): Promise<OrderResponseDto[]> {
    const orders = await this.prisma.order.findMany({
      where: { ownerId },
      include: ORDER_INCLUDE,
      orderBy: { createdAt: 'desc' },
    });
    return orders.map((order) => OrderResponseDto.fromEntity(order));
  }

  async findOneForUser(
    orderId: string,
    user: AuthenticatedUser,
  ): Promise<OrderResponseDto> {
    const order = await this.prisma.order.findUnique({
      where: { orderId },
      include: ORDER_INCLUDE,
    });
    if (!order) {
      throw new NotFoundException('Order not found');
    }
    if (
      user.role !== Role.ADMIN &&
      order.buyerId !== user.userId &&
      order.ownerId !== user.userId
    ) {
      throw new ForbiddenException('You do not have access to this order');
    }
    return OrderResponseDto.fromEntity(order);
  }
}

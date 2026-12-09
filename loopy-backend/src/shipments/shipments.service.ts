import {
  ConflictException,
  ForbiddenException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import {
  ItemStatus,
  OrderStatus,
  PenaltyPaymentStatus,
  RentalStatus,
  ShipmentStatus,
  ShipmentType,
} from '../common/enums/domain.enum.js';
import { Role } from '../common/enums/role.enum.js';
import type { AuthenticatedUser } from '../common/interfaces/authenticated-user.interface.js';
import { calculateLateHours } from '../common/utils/date.util.js';
import { roundCurrency, toNumber } from '../common/utils/decimal.util.js';
import { NotificationsService } from '../notifications/notifications.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { CreateShipmentDto } from './dto/create-shipment.dto.js';
import { ShipmentResponseDto } from './dto/shipment-response.dto.js';

const LATE_PENALTY_PERCENTAGE = 5;
const SHIPPABLE_STATUSES: string[] = [
  OrderStatus.PAID,
  OrderStatus.PROCESSING,
  OrderStatus.ACTIVE,
];

@Injectable()
export class ShipmentsService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly notificationsService: NotificationsService,
  ) {}

  async shipOrder(
    orderId: string,
    ownerId: string,
    dto: CreateShipmentDto,
  ): Promise<ShipmentResponseDto> {
    const now = new Date();
    const shipment = await this.prisma.$transaction(async (tx) => {
      const order = await tx.order.findUnique({ where: { orderId } });
      if (!order) {
        throw new NotFoundException('Order not found');
      }
      if (order.ownerId !== ownerId) {
        throw new ForbiddenException('Only the owner can ship this order');
      }
      if (!SHIPPABLE_STATUSES.includes(order.orderStatus)) {
        throw new ConflictException(
          'Order must be PAID or PROCESSING before shipping',
        );
      }

      const created = await tx.shipment.create({
        data: {
          orderId,
          shipmentType: ShipmentType.OUTGOING,
          trackingNumber: dto.trackingNumber ?? 'COD-MEETUP',
          shipmentStatus: ShipmentStatus.SHIPPED,
          shippedAt: now,
        },
      });

      await tx.order.update({
        where: { orderId },
        data: { orderStatus: OrderStatus.SHIPPED },
      });

      await this.notificationsService.createForUser(
        {
          userId: order.buyerId,
          title: 'Ready for COD Meet-up',
          message:
            'Owner has prepared the item for COD meet-up handover at the agreed location.',
          relatedTransactionId: orderId,
        },
        tx,
      );

      return created;
    });

    return ShipmentResponseDto.fromEntity(shipment);
  }

  async confirmOrderReceived(
    orderId: string,
    buyerId: string,
  ): Promise<ShipmentResponseDto> {
    const now = new Date();
    const updated = await this.prisma.$transaction(async (tx) => {
      const order = await tx.order.findUnique({ where: { orderId } });
      if (!order) {
        throw new NotFoundException('Order not found');
      }
      if (order.buyerId !== buyerId) {
        throw new ForbiddenException(
          'Only the buyer can confirm receipt of this order',
        );
      }
      if (order.orderStatus !== OrderStatus.SHIPPED) {
        throw new ConflictException(
          'Order must be in SHIPPED status to confirm receipt',
        );
      }

      const shipment = await tx.shipment.findFirst({
        where: { orderId, shipmentType: ShipmentType.OUTGOING },
        orderBy: { shippedAt: 'desc' },
      });
      if (!shipment) {
        throw new NotFoundException('Outgoing shipment not found');
      }

      const deliveredShipment = await tx.shipment.update({
        where: { shipmentId: shipment.shipmentId },
        data: {
          shipmentStatus: ShipmentStatus.DELIVERED,
          deliveredAt: now,
        },
      });

      await tx.order.update({
        where: { orderId },
        data: { orderStatus: OrderStatus.COMPLETED },
      });

      await this.notificationsService.createForUser(
        {
          userId: order.ownerId,
          title: 'Order Delivered',
          message: 'Buyer has confirmed receipt of the purchased item.',
          relatedTransactionId: orderId,
        },
        tx,
      );

      return deliveredShipment;
    });

    return ShipmentResponseDto.fromEntity(updated);
  }

  async shipRental(
    rentalId: string,
    ownerId: string,
    dto: CreateShipmentDto,
  ): Promise<ShipmentResponseDto> {
    const now = new Date();
    const shipment = await this.prisma.$transaction(async (tx) => {
      const rental = await tx.rental.findUnique({ where: { rentalId } });
      if (!rental) {
        throw new NotFoundException('Rental not found');
      }
      if (rental.ownerId !== ownerId) {
        throw new ForbiddenException('Only the owner can ship this rental');
      }
      if (!SHIPPABLE_STATUSES.includes(rental.rentalStatus)) {
        throw new ConflictException(
          'Rental must be PAID or PROCESSING before shipping',
        );
      }

      const created = await tx.shipment.create({
        data: {
          rentalId,
          shipmentType: ShipmentType.OUTGOING,
          trackingNumber: dto.trackingNumber ?? 'COD-MEETUP',
          shipmentStatus: ShipmentStatus.SHIPPED,
          shippedAt: now,
        },
      });

      await tx.rental.update({
        where: { rentalId },
        data: { rentalStatus: RentalStatus.SHIPPED },
      });

      await this.notificationsService.createForUser(
        {
          userId: rental.renterId,
          title: 'Ready for COD Meet-up',
          message:
            'Owner has prepared the rented item for COD meet-up handover at the agreed location.',
          relatedTransactionId: rentalId,
        },
        tx,
      );

      return created;
    });

    return ShipmentResponseDto.fromEntity(shipment);
  }

  async confirmRentalReceived(
    rentalId: string,
    renterId: string,
  ): Promise<ShipmentResponseDto> {
    const now = new Date();
    const updated = await this.prisma.$transaction(async (tx) => {
      const rental = await tx.rental.findUnique({ where: { rentalId } });
      if (!rental) {
        throw new NotFoundException('Rental not found');
      }
      if (rental.renterId !== renterId) {
        throw new ForbiddenException(
          'Only the renter can confirm receipt of this rental',
        );
      }
      if (rental.rentalStatus !== RentalStatus.SHIPPED) {
        throw new ConflictException(
          'Rental must be in SHIPPED status to confirm receipt',
        );
      }

      const shipment = await tx.shipment.findFirst({
        where: { rentalId, shipmentType: ShipmentType.OUTGOING },
        orderBy: { shippedAt: 'desc' },
      });
      if (!shipment) {
        throw new NotFoundException('Outgoing shipment not found');
      }

      const delivered = await tx.shipment.update({
        where: { shipmentId: shipment.shipmentId },
        data: {
          shipmentStatus: ShipmentStatus.DELIVERED,
          deliveredAt: now,
        },
      });

      await tx.rental.update({
        where: { rentalId },
        data: { rentalStatus: RentalStatus.ACTIVE },
      });
      await tx.item.update({
        where: { itemId: rental.itemId },
        data: { itemStatus: ItemStatus.RENTED },
      });

      await this.notificationsService.createForUser(
        {
          userId: rental.ownerId,
          title: 'Rental Active',
          message: 'Renter confirmed receipt. Rental period is now active.',
          relatedTransactionId: rentalId,
        },
        tx,
      );

      return delivered;
    });

    return ShipmentResponseDto.fromEntity(updated);
  }

  async createReturnShipment(
    rentalId: string,
    renterId: string,
    dto: CreateShipmentDto,
  ): Promise<ShipmentResponseDto> {
    const now = new Date();
    const shipment = await this.prisma.$transaction(async (tx) => {
      const rental = await tx.rental.findUnique({ where: { rentalId } });
      if (!rental) {
        throw new NotFoundException('Rental not found');
      }
      if (rental.renterId !== renterId) {
        throw new ForbiddenException(
          'Only the renter can submit a return shipment',
        );
      }
      if (
        rental.rentalStatus !== RentalStatus.ACTIVE &&
        rental.rentalStatus !== RentalStatus.OVERDUE
      ) {
        throw new ConflictException(
          'Rental must be ACTIVE or OVERDUE to submit return shipment',
        );
      }

      const created = await tx.shipment.create({
        data: {
          rentalId,
          shipmentType: ShipmentType.RETURN,
          trackingNumber: dto.trackingNumber ?? 'COD-RETURN',
          shipmentStatus: ShipmentStatus.SHIPPED,
          shippedAt: now,
        },
      });

      await this.notificationsService.createForUser(
        {
          userId: rental.ownerId,
          title: 'Return COD Meet-up Initiated',
          message:
            'Renter initiated COD return handover at the agreed meet-up location.',
          relatedTransactionId: rentalId,
        },
        tx,
      );

      return created;
    });

    return ShipmentResponseDto.fromEntity(shipment);
  }

  async confirmRentalReturn(
    rentalId: string,
    ownerId: string,
  ): Promise<ShipmentResponseDto> {
    const now = new Date();
    const updated = await this.prisma.$transaction(async (tx) => {
      const rental = await tx.rental.findUnique({ where: { rentalId } });
      if (!rental) {
        throw new NotFoundException('Rental not found');
      }
      if (rental.ownerId !== ownerId) {
        throw new ForbiddenException(
          'Only the owner can confirm return receipt',
        );
      }
      if (
        rental.rentalStatus !== RentalStatus.ACTIVE &&
        rental.rentalStatus !== RentalStatus.OVERDUE
      ) {
        throw new ConflictException(
          'Rental must be ACTIVE or OVERDUE to confirm return',
        );
      }

      const returnShipment = await tx.shipment.findFirst({
        where: { rentalId, shipmentType: ShipmentType.RETURN },
        orderBy: { shippedAt: 'desc' },
      });
      if (!returnShipment) {
        throw new ConflictException(
          'Renter must submit a return shipment before confirmation',
        );
      }

      const confirmedShipment = await tx.shipment.update({
        where: { shipmentId: returnShipment.shipmentId },
        data: {
          shipmentStatus: ShipmentStatus.RETURNED,
          deliveredAt: now,
        },
      });

      const lateHours = calculateLateHours(rental.endDate, now);
      if (lateHours > 0) {
        const penaltyAmount = roundCurrency(
          toNumber(rental.rentalPrice) *
            (LATE_PENALTY_PERCENTAGE / 100) *
            lateHours,
        );
        await tx.penalty.create({
          data: {
            rentalId,
            lateHours,
            penaltyPercentage: LATE_PENALTY_PERCENTAGE,
            penaltyAmount,
            paymentStatus: PenaltyPaymentStatus.UNPAID,
          },
        });
      }

      const unpaidPenalties = await tx.penalty.count({
        where: {
          rentalId,
          paymentStatus: PenaltyPaymentStatus.UNPAID,
        },
      });

      const nextStatus =
        unpaidPenalties > 0 ? RentalStatus.RETURNED : RentalStatus.COMPLETED;

      await tx.rental.update({
        where: { rentalId },
        data: { rentalStatus: nextStatus },
      });

      if (nextStatus === RentalStatus.COMPLETED) {
        await tx.item.updateMany({
          where: { itemId: rental.itemId, itemStatus: ItemStatus.RENTED },
          data: { itemStatus: ItemStatus.AVAILABLE },
        });
      }

      await this.notificationsService.createForUser(
        {
          userId: rental.renterId,
          title:
            unpaidPenalties > 0
              ? 'Item Returned — Penalty Due'
              : 'Rental Completed',
          message:
            unpaidPenalties > 0
              ? 'Owner confirmed return. Please settle your late return penalty to complete the rental.'
              : 'Owner confirmed return and your rental is now completed.',
          relatedTransactionId: rentalId,
        },
        tx,
      );

      return confirmedShipment;
    });

    return ShipmentResponseDto.fromEntity(updated);
  }

  async findForUser(userId: string): Promise<ShipmentResponseDto[]> {
    const shipments = await this.prisma.shipment.findMany({
      where: {
        OR: [
          { order: { buyerId: userId } },
          { order: { ownerId: userId } },
          { rental: { renterId: userId } },
          { rental: { ownerId: userId } },
        ],
      },
      orderBy: { shippedAt: 'desc' },
    });
    return shipments.map((s) => ShipmentResponseDto.fromEntity(s));
  }

  async findOneForUser(
    shipmentId: string,
    user: AuthenticatedUser,
  ): Promise<ShipmentResponseDto> {
    const shipment = await this.prisma.shipment.findUnique({
      where: { shipmentId },
      include: {
        order: { select: { buyerId: true, ownerId: true } },
        rental: { select: { renterId: true, ownerId: true } },
      },
    });
    if (!shipment) {
      throw new NotFoundException('Shipment not found');
    }

    const participants = [
      shipment.order?.buyerId,
      shipment.order?.ownerId,
      shipment.rental?.renterId,
      shipment.rental?.ownerId,
    ].filter((id): id is string => Boolean(id));

    if (user.role !== Role.ADMIN && !participants.includes(user.userId)) {
      throw new ForbiddenException('You do not have access to this shipment');
    }

    return ShipmentResponseDto.fromEntity(shipment);
  }
}

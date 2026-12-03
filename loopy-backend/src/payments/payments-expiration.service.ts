import {
  Injectable,
  Logger,
  OnModuleDestroy,
  OnModuleInit,
} from '@nestjs/common';
import {
  ItemStatus,
  MeetupStatus,
  OrderStatus,
  RentalStatus,
} from '../common/enums/domain.enum.js';
import { todayUtcDateOnly } from '../common/utils/date.util.js';
import { NotificationsService } from '../notifications/notifications.service.js';
import { PrismaService } from '../prisma/prisma.service.js';

const EXPIRATION_INTERVAL_MS = 60_000;

@Injectable()
export class PaymentsExpirationService
  implements OnModuleInit, OnModuleDestroy
{
  private readonly logger = new Logger(PaymentsExpirationService.name);
  private timer: NodeJS.Timeout | null = null;

  constructor(
    private readonly prisma: PrismaService,
    private readonly notificationsService: NotificationsService,
  ) {}

  onModuleInit(): void {
    if (process.env.VITEST || process.env.NODE_ENV === 'test') {
      return;
    }

    this.timer = setInterval(() => {
      void this.expireOverdueTransactions().catch((error: unknown) => {
        this.logger.error('Failed to expire overdue transactions', error);
      });
    }, EXPIRATION_INTERVAL_MS);
    this.timer.unref();
  }

  onModuleDestroy(): void {
    if (this.timer) {
      clearInterval(this.timer);
      this.timer = null;
    }
  }

  async expireOverdueTransactions(now = new Date()): Promise<{
    cancelledOrders: number;
    cancelledRentals: number;
    overdueRentals: number;
  }> {
    const expirableStatuses = [
      OrderStatus.PENDING_PAYMENT,
      OrderStatus.PAYMENT_FAILED,
    ];

    const [expiredOrders, expiredRentals] = await Promise.all([
      this.prisma.order.findMany({
        where: {
          orderStatus: { in: expirableStatuses },
          OR: [
            { paymentDeadline: { lt: now } },
            {
              AND: [
                { meetupStatus: { not: MeetupStatus.AGREED } },
                { meetupDeadline: { lt: now } },
              ],
            },
          ],
        },
        select: { orderId: true, itemId: true, buyerId: true },
      }),
      this.prisma.rental.findMany({
        where: {
          rentalStatus: { in: expirableStatuses },
          OR: [
            { paymentDeadline: { lt: now } },
            {
              AND: [
                { meetupStatus: { not: MeetupStatus.AGREED } },
                { meetupDeadline: { lt: now } },
              ],
            },
          ],
        },
        select: { rentalId: true, renterId: true },
      }),
    ]);

    let cancelledOrders = 0;
    for (const order of expiredOrders) {
      await this.prisma.$transaction(async (tx) => {
        await tx.$executeRaw`SELECT 1 FROM "Orders" WHERE "order_id" = ${order.orderId}::uuid FOR UPDATE`;
        const result = await tx.order.updateMany({
          where: {
            orderId: order.orderId,
            orderStatus: { in: expirableStatuses },
            OR: [
              { paymentDeadline: { lt: now } },
              {
                AND: [
                  { meetupStatus: { not: MeetupStatus.AGREED } },
                  { meetupDeadline: { lt: now } },
                ],
              },
            ],
          },
          data: { orderStatus: OrderStatus.CANCELLED },
        });
        if (result.count > 0) {
          cancelledOrders += 1;
          await tx.item.updateMany({
            where: {
              itemId: order.itemId,
              itemStatus: ItemStatus.RESERVED,
            },
            data: { itemStatus: ItemStatus.AVAILABLE },
          });
          await this.notificationsService.createForUser(
            {
              userId: order.buyerId,
              title: 'Order Expired',
              message:
                'Your order was automatically cancelled because payment was not completed within 24 hours.',
              relatedTransactionId: order.orderId,
            },
            tx,
          );
        }
      });
    }

    let cancelledRentals = 0;
    for (const rental of expiredRentals) {
      await this.prisma.$transaction(async (tx) => {
        await tx.$executeRaw`SELECT 1 FROM "Rentals" WHERE "rental_id" = ${rental.rentalId}::uuid FOR UPDATE`;
        const result = await tx.rental.updateMany({
          where: {
            rentalId: rental.rentalId,
            rentalStatus: { in: expirableStatuses },
            OR: [
              { paymentDeadline: { lt: now } },
              {
                AND: [
                  { meetupStatus: { not: MeetupStatus.AGREED } },
                  { meetupDeadline: { lt: now } },
                ],
              },
            ],
          },
          data: { rentalStatus: RentalStatus.CANCELLED },
        });
        if (result.count > 0) {
          cancelledRentals += 1;
          await this.notificationsService.createForUser(
            {
              userId: rental.renterId,
              title: 'Rental Expired',
              message:
                'Your rental booking was automatically cancelled because payment was not completed within 24 hours.',
              relatedTransactionId: rental.rentalId,
            },
            tx,
          );
        }
      });
    }

    let overdueRentals = 0;
    const todayStart = todayUtcDateOnly();
    const activeRentalsToMarkOverdue = await this.prisma.rental.findMany({
      where: {
        rentalStatus: RentalStatus.ACTIVE,
        endDate: { lt: todayStart },
      },
      select: { rentalId: true, renterId: true },
    });

    for (const rental of activeRentalsToMarkOverdue) {
      await this.prisma.$transaction(async (tx) => {
        const result = await tx.rental.updateMany({
          where: {
            rentalId: rental.rentalId,
            rentalStatus: RentalStatus.ACTIVE,
          },
          data: { rentalStatus: RentalStatus.OVERDUE },
        });
        if (result.count > 0) {
          overdueRentals += 1;
          await this.notificationsService.createForUser(
            {
              userId: rental.renterId,
              title: 'Rental Overdue',
              message:
                'Your rental period has ended. Please return the item as soon as possible to avoid additional late penalties.',
              relatedTransactionId: rental.rentalId,
            },
            tx,
          );
        }
      });
    }

    return { cancelledOrders, cancelledRentals, overdueRentals };
  }
}

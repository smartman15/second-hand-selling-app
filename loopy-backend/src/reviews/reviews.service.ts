import {
  BadRequestException,
  ConflictException,
  ForbiddenException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import { OrderStatus, RentalStatus } from '../common/enums/domain.enum.js';
import { roundCurrency } from '../common/utils/decimal.util.js';
import { PrismaService } from '../prisma/prisma.service.js';
import {
  CreateReviewDto,
  ItemReviewsSummaryDto,
  ReviewResponseDto,
} from './dto/review.dto.js';

const REVIEWABLE_ORDER_STATUSES: string[] = [
  OrderStatus.ACTIVE,
  OrderStatus.COMPLETED,
];

const REVIEWABLE_RENTAL_STATUSES: string[] = [
  RentalStatus.ACTIVE,
  RentalStatus.COMPLETED,
];

const REVIEW_USER_INCLUDE = {
  user: {
    select: {
      userId: true,
      username: true,
      name: true,
    },
  },
} as const;

@Injectable()
export class ReviewsService {
  constructor(private readonly prisma: PrismaService) {}

  async create(
    userId: string,
    dto: CreateReviewDto,
  ): Promise<ReviewResponseDto> {
    if (Boolean(dto.orderId) === Boolean(dto.rentalId)) {
      throw new BadRequestException(
        'Exactly one of orderId or rentalId must be provided',
      );
    }

    if (dto.orderId) {
      const order = await this.prisma.order.findUnique({
        where: { orderId: dto.orderId },
      });
      if (!order) {
        throw new NotFoundException('Order not found');
      }
      if (order.buyerId !== userId) {
        throw new ForbiddenException(
          'Only the buyer can review this purchase order',
        );
      }
      if (!REVIEWABLE_ORDER_STATUSES.includes(order.orderStatus)) {
        throw new ConflictException(
          'Reviews can only be submitted for ACTIVE or COMPLETED orders',
        );
      }

      const existing = await this.prisma.review.findFirst({
        where: { orderId: dto.orderId, userId },
      });
      if (existing) {
        throw new ConflictException('Review already submitted for this order');
      }

      const created = await this.prisma.review.create({
        data: {
          userId,
          orderId: dto.orderId,
          rating: dto.rating,
          reviewDesc: dto.reviewDesc ?? null,
        },
        include: REVIEW_USER_INCLUDE,
      });
      return ReviewResponseDto.fromEntity(created);
    }

    const rental = await this.prisma.rental.findUnique({
      where: { rentalId: dto.rentalId! },
    });
    if (!rental) {
      throw new NotFoundException('Rental not found');
    }
    if (rental.renterId !== userId) {
      throw new ForbiddenException('Only the renter can review this rental');
    }
    if (!REVIEWABLE_RENTAL_STATUSES.includes(rental.rentalStatus)) {
      throw new ConflictException(
        'Reviews can only be submitted for ACTIVE or COMPLETED rentals',
      );
    }

    const existing = await this.prisma.review.findFirst({
      where: { rentalId: dto.rentalId!, userId },
    });
    if (existing) {
      throw new ConflictException('Review already submitted for this rental');
    }

    const created = await this.prisma.review.create({
      data: {
        userId,
        rentalId: dto.rentalId!,
        rating: dto.rating,
        reviewDesc: dto.reviewDesc ?? null,
      },
      include: REVIEW_USER_INCLUDE,
    });
    return ReviewResponseDto.fromEntity(created);
  }

  async findForItem(itemId: string): Promise<ItemReviewsSummaryDto> {
    const item = await this.prisma.item.findUnique({
      where: { itemId },
      select: { itemId: true },
    });
    if (!item) {
      throw new NotFoundException('Item not found');
    }

    const reviews = await this.prisma.review.findMany({
      where: {
        OR: [{ order: { itemId } }, { rental: { itemId } }],
      },
      include: REVIEW_USER_INCLUDE,
      orderBy: { createdAt: 'desc' },
    });

    const totalReviews = reviews.length;
    const averageRating =
      totalReviews === 0
        ? 0
        : roundCurrency(
            reviews.reduce((sum, r) => sum + r.rating, 0) / totalReviews,
          );

    return new ItemReviewsSummaryDto({
      itemId,
      averageRating,
      totalReviews,
      reviews: reviews.map((r) => ReviewResponseDto.fromEntity(r)),
    });
  }

  async findForUser(userId: string): Promise<ReviewResponseDto[]> {
    const reviews = await this.prisma.review.findMany({
      where: { userId },
      include: REVIEW_USER_INCLUDE,
      orderBy: { createdAt: 'desc' },
    });
    return reviews.map((r) => ReviewResponseDto.fromEntity(r));
  }
}

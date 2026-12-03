import { Exclude, Expose, Transform, Type } from 'class-transformer';
import {
  IsInt,
  IsString,
  IsUUID,
  Max,
  MaxLength,
  Min,
  ValidateIf,
} from 'class-validator';

export class CreateReviewDto {
  @ValidateIf((_obj, value) => value !== undefined)
  @IsUUID('4')
  orderId?: string;

  @ValidateIf((_obj, value) => value !== undefined)
  @IsUUID('4')
  rentalId?: string;

  @Type(() => Number)
  @IsInt()
  @Min(1)
  @Max(5)
  rating: number;

  @ValidateIf((_obj, value) => value !== null && value !== undefined)
  @Transform(({ value }: { value: unknown }) =>
    typeof value === 'string' ? value.trim() : value,
  )
  @IsString()
  @MaxLength(2000)
  reviewDesc?: string | null;
}

export interface ReviewEntityShape {
  reviewId: string;
  userId: string;
  orderId: string | null;
  rentalId: string | null;
  rating: number;
  reviewDesc: string | null;
  createdAt: Date;
  user?: {
    userId: string;
    username: string;
    name: string;
  };
}

@Exclude()
export class ReviewResponseDto {
  @Expose()
  reviewId: string;

  @Expose()
  userId: string;

  @Expose()
  orderId: string | null;

  @Expose()
  rentalId: string | null;

  @Expose()
  rating: number;

  @Expose()
  reviewDesc: string | null;

  @Expose()
  createdAt: Date;

  @Expose()
  user?: {
    userId: string;
    username: string;
    name: string;
  };

  constructor(partial: Partial<ReviewResponseDto>) {
    Object.assign(this, partial);
  }

  static fromEntity(entity: ReviewEntityShape): ReviewResponseDto {
    return new ReviewResponseDto({
      reviewId: entity.reviewId,
      userId: entity.userId,
      orderId: entity.orderId,
      rentalId: entity.rentalId,
      rating: entity.rating,
      reviewDesc: entity.reviewDesc,
      createdAt: entity.createdAt,
      ...(entity.user ? { user: entity.user } : {}),
    });
  }
}

@Exclude()
export class ItemReviewsSummaryDto {
  @Expose()
  itemId: string;

  @Expose()
  averageRating: number;

  @Expose()
  totalReviews: number;

  @Expose()
  @Type(() => ReviewResponseDto)
  reviews: ReviewResponseDto[];

  constructor(partial: Partial<ItemReviewsSummaryDto>) {
    Object.assign(this, partial);
  }
}

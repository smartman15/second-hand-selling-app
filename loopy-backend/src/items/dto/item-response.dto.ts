import { Exclude, Expose, Type } from 'class-transformer';
import { CategoryResponseDto } from '../../categories/dto/category-response.dto.js';
import {
  toNullableNumber,
  toNumber,
} from '../../common/utils/decimal.util.js';
import { PublicUserResponseDto } from '../../users/dto/user-response.dto.js';

@Exclude()
export class ItemImageResponseDto {
  @Expose()
  imageId: string;

  @Expose()
  itemId: string;

  @Expose()
  imageUrl: string;

  constructor(partial: Partial<ItemImageResponseDto>) {
    Object.assign(this, partial);
  }
}

@Exclude()
export class SpecificationResponseDto {
  @Expose()
  specId: string;

  @Expose()
  itemId: string;

  @Expose()
  specName: string;

  @Expose()
  specValue: string;

  constructor(partial: Partial<SpecificationResponseDto>) {
    Object.assign(this, partial);
  }
}

export interface ItemEntityShape {
  itemId: string;
  ownerId: string;
  categoryId: string;
  itemName: string;
  description: string | null;
  condition: string;
  originalPrice: unknown;
  sellingPrice: unknown;
  rentalPrice: unknown;
  transactionType: string;
  itemStatus: string;
  createdAt: Date;
  updatedAt: Date;
  category?: { categoryId: string; categoryName: string };
  owner?: {
    userId: string;
    username: string;
    name: string;
    createdAt: Date;
  };
  images?: Array<{ imageId: string; itemId: string; imageUrl: string }>;
  specifications?: Array<{
    specId: string;
    itemId: string;
    specName: string;
    specValue: string;
  }>;
}

@Exclude()
export class ItemResponseDto {
  @Expose()
  itemId: string;

  @Expose()
  ownerId: string;

  @Expose()
  categoryId: string;

  @Expose()
  itemName: string;

  @Expose()
  description: string | null;

  @Expose()
  condition: string;

  @Expose()
  originalPrice: number;

  @Expose()
  sellingPrice: number | null;

  @Expose()
  rentalPrice: number | null;

  @Expose()
  transactionType: string;

  @Expose()
  itemStatus: string;

  @Expose()
  createdAt: Date;

  @Expose()
  updatedAt: Date;

  @Expose()
  @Type(() => CategoryResponseDto)
  category?: CategoryResponseDto;

  @Expose()
  @Type(() => PublicUserResponseDto)
  owner?: PublicUserResponseDto;

  @Expose()
  @Type(() => ItemImageResponseDto)
  images?: ItemImageResponseDto[];

  @Expose()
  @Type(() => SpecificationResponseDto)
  specifications?: SpecificationResponseDto[];

  constructor(partial: Partial<ItemResponseDto>) {
    Object.assign(this, partial);
  }

  static fromEntity(entity: ItemEntityShape): ItemResponseDto {
    return new ItemResponseDto({
      itemId: entity.itemId,
      ownerId: entity.ownerId,
      categoryId: entity.categoryId,
      itemName: entity.itemName,
      description: entity.description,
      condition: entity.condition,
      originalPrice: toNumber(entity.originalPrice),
      sellingPrice: toNullableNumber(entity.sellingPrice),
      rentalPrice: toNullableNumber(entity.rentalPrice),
      transactionType: entity.transactionType,
      itemStatus: entity.itemStatus,
      createdAt: entity.createdAt,
      updatedAt: entity.updatedAt,
      ...(entity.category
        ? { category: CategoryResponseDto.fromEntity(entity.category) }
        : {}),
      ...(entity.owner
        ? {
            owner: new PublicUserResponseDto({
              userId: entity.owner.userId,
              username: entity.owner.username,
              name: entity.owner.name,
              createdAt: entity.owner.createdAt,
            }),
          }
        : {}),
      ...(entity.images
        ? { images: entity.images.map((img) => new ItemImageResponseDto(img)) }
        : {}),
      ...(entity.specifications
        ? {
            specifications: entity.specifications.map(
              (spec) => new SpecificationResponseDto(spec),
            ),
          }
        : {}),
    });
  }
}

@Exclude()
export class PaginatedItemsResponseDto {
  @Expose()
  @Type(() => ItemResponseDto)
  items: ItemResponseDto[];

  @Expose()
  total: number;

  @Expose()
  page: number;

  @Expose()
  limit: number;

  constructor(partial: Partial<PaginatedItemsResponseDto>) {
    Object.assign(this, partial);
  }
}

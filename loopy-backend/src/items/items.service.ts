import {
  BadRequestException,
  ConflictException,
  ForbiddenException,
  Injectable,
  NotFoundException,
  Optional,
} from '@nestjs/common';
import {
  ItemStatus,
  OrderStatus,
  RentalStatus,
  TransactionType,
} from '../common/enums/domain.enum.js';
import { roundCurrency } from '../common/utils/decimal.util.js';
import { PrismaService } from '../prisma/prisma.service.js';
import {
  RequestUploadUrlDto,
  SignedUploadUrlResponseDto,
} from '../storage/dto/storage.dto.js';
import { StorageService } from '../storage/storage.service.js';
import { AddItemImageDto } from './dto/add-item-image.dto.js';
import {
  CreateItemDto,
  ItemSpecificationInputDto,
} from './dto/create-item.dto.js';
import {
  ItemImageResponseDto,
  ItemResponseDto,
  PaginatedItemsResponseDto,
  SpecificationResponseDto,
} from './dto/item-response.dto.js';
import { QueryItemsDto } from './dto/query-items.dto.js';
import { UpdateItemStatusDto } from './dto/update-item-status.dto.js';
import { UpdateItemDto } from './dto/update-item.dto.js';

const RENTAL_RATE_PERCENTAGE = 0.1;

const ACTIVE_ORDER_STATUSES: string[] = [
  OrderStatus.PENDING_PAYMENT,
  OrderStatus.PENDING_VERIFICATION,
  OrderStatus.PAID,
  OrderStatus.PROCESSING,
  OrderStatus.SHIPPED,
  OrderStatus.DELIVERED,
];

const ACTIVE_RENTAL_STATUSES: string[] = [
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

const ITEM_DETAIL_INCLUDE = {
  category: true,
  owner: {
    select: {
      userId: true,
      username: true,
      name: true,
      createdAt: true,
    },
  },
  images: true,
  specifications: true,
} as const;

const UUID_REGEX =
  /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;

@Injectable()
export class ItemsService {
  constructor(
    private readonly prisma: PrismaService,
    @Optional() private readonly storageService?: StorageService,
  ) {}

  private computePricing(
    transactionType: TransactionType,
    originalPrice: number,
    sellingPrice: number | null | undefined,
  ): { sellingPrice: number | null; rentalPrice: number | null } {
    const needsSellingPrice =
      transactionType === TransactionType.SALE ||
      transactionType === TransactionType.BOTH;
    const needsRentalPrice =
      transactionType === TransactionType.RENT ||
      transactionType === TransactionType.BOTH;

    if (needsSellingPrice && (!sellingPrice || sellingPrice <= 0)) {
      throw new BadRequestException(
        'sellingPrice is required and must be positive for SALE or BOTH items',
      );
    }

    return {
      sellingPrice: needsSellingPrice ? roundCurrency(sellingPrice!) : null,
      rentalPrice: needsRentalPrice
        ? roundCurrency(originalPrice * RENTAL_RATE_PERCENTAGE)
        : null,
    };
  }

  private async ensureCategoryExists(categoryId: string): Promise<void> {
    const category = await this.prisma.category.findUnique({
      where: { categoryId },
    });
    if (!category) {
      throw new NotFoundException('Category not found');
    }
  }

  private async ensureOwnedItem(itemId: string, ownerId: string) {
    const item = await this.prisma.item.findUnique({
      where: { itemId },
    });
    if (!item) {
      throw new NotFoundException('Item not found');
    }
    if (item.ownerId !== ownerId) {
      throw new ForbiddenException('You do not own this item');
    }
    return item;
  }

  private async hasActiveTransactions(itemId: string): Promise<boolean> {
    const [activeOrder, activeRental] = await Promise.all([
      this.prisma.order.findFirst({
        where: {
          itemId,
          orderStatus: { in: ACTIVE_ORDER_STATUSES },
        },
        select: { orderId: true },
      }),
      this.prisma.rental.findFirst({
        where: {
          itemId,
          rentalStatus: { in: ACTIVE_RENTAL_STATUSES },
        },
        select: { rentalId: true },
      }),
    ]);

    return Boolean(activeOrder || activeRental);
  }

  async create(
    ownerId: string,
    dto: CreateItemDto,
  ): Promise<ItemResponseDto> {
    await this.ensureCategoryExists(dto.categoryId);

    const pricing = this.computePricing(
      dto.transactionType,
      dto.originalPrice,
      dto.sellingPrice,
    );

    const created = await this.prisma.item.create({
      data: {
        ownerId,
        categoryId: dto.categoryId,
        itemName: dto.itemName,
        description: dto.description ?? null,
        condition: dto.condition,
        originalPrice: roundCurrency(dto.originalPrice),
        sellingPrice: pricing.sellingPrice,
        rentalPrice: pricing.rentalPrice,
        transactionType: dto.transactionType,
        itemStatus: ItemStatus.AVAILABLE,
        ...(dto.images && dto.images.length > 0
          ? {
              images: {
                create: dto.images.map((imageUrl) => ({
                  imageUrl: imageUrl.trim(),
                })),
              },
            }
          : {}),
        ...(dto.specifications && dto.specifications.length > 0
          ? {
              specifications: {
                create: dto.specifications.map((spec) => ({
                  specName: spec.specName,
                  specValue: spec.specValue,
                })),
              },
            }
          : {}),
      },
      include: ITEM_DETAIL_INCLUDE,
    });

    return ItemResponseDto.fromEntity(created);
  }

  async findMarketplace(
    query: QueryItemsDto,
  ): Promise<PaginatedItemsResponseDto> {
    if (
      query.minPrice !== undefined &&
      query.maxPrice !== undefined &&
      query.minPrice > query.maxPrice
    ) {
      throw new BadRequestException('minPrice cannot exceed maxPrice');
    }

    const page = query.page ?? 1;
    const limit = query.limit ?? 20;
    const skip = (page - 1) * limit;

    const categoryFilter = query.categoryId
      ? { categoryId: query.categoryId }
      : query.category
        ? UUID_REGEX.test(query.category)
          ? { categoryId: query.category }
          : {
              category: {
                categoryName: { equals: query.category, mode: 'insensitive' as const },
              },
            }
        : {};

    const priceBounds: Record<string, unknown> = {};
    if (query.minPrice !== undefined) {
      priceBounds.gte = query.minPrice;
    }
    if (query.maxPrice !== undefined) {
      priceBounds.lte = query.maxPrice;
    }
    const hasPriceFilter = Object.keys(priceBounds).length > 0;

    const transactionFilter = query.transactionType
      ? query.transactionType === TransactionType.SALE
        ? { in: [TransactionType.SALE, TransactionType.BOTH] }
        : query.transactionType === TransactionType.RENT
          ? { in: [TransactionType.RENT, TransactionType.BOTH] }
          : TransactionType.BOTH
      : undefined;

    const where: Record<string, unknown> = {
      itemStatus: query.itemStatus ?? ItemStatus.AVAILABLE,
      ...categoryFilter,
      ...(query.name
        ? {
            OR: [
              { itemName: { contains: query.name, mode: 'insensitive' } },
              { description: { contains: query.name, mode: 'insensitive' } },
            ],
          }
        : {}),
      ...(query.condition
        ? { condition: { equals: query.condition, mode: 'insensitive' } }
        : {}),
      ...(transactionFilter ? { transactionType: transactionFilter } : {}),
      ...(hasPriceFilter
        ? {
            AND: [
              {
                OR: [
                  { sellingPrice: priceBounds },
                  { rentalPrice: priceBounds },
                ],
              },
            ],
          }
        : {}),
    };

    const [items, total] = await Promise.all([
      this.prisma.item.findMany({
        where,
        include: ITEM_DETAIL_INCLUDE,
        orderBy: { createdAt: 'desc' },
        skip,
        take: limit,
      }),
      this.prisma.item.count({ where }),
    ]);

    return new PaginatedItemsResponseDto({
      items: items.map((item) => ItemResponseDto.fromEntity(item)),
      total,
      page,
      limit,
    });
  }

  async findOnePublic(itemId: string): Promise<ItemResponseDto> {
    const item = await this.prisma.item.findUnique({
      where: { itemId },
      include: ITEM_DETAIL_INCLUDE,
    });
    if (!item) {
      throw new NotFoundException('Item not found');
    }
    return ItemResponseDto.fromEntity(item);
  }

  async findOwnedByUser(ownerId: string): Promise<ItemResponseDto[]> {
    const items = await this.prisma.item.findMany({
      where: { ownerId },
      include: ITEM_DETAIL_INCLUDE,
      orderBy: { createdAt: 'desc' },
    });
    return items.map((item) => ItemResponseDto.fromEntity(item));
  }

  async update(
    ownerId: string,
    itemId: string,
    dto: UpdateItemDto,
  ): Promise<ItemResponseDto> {
    const existing = await this.ensureOwnedItem(itemId, ownerId);

    const hasSensitiveChanges =
      dto.categoryId !== undefined ||
      dto.condition !== undefined ||
      dto.originalPrice !== undefined ||
      dto.sellingPrice !== undefined ||
      dto.transactionType !== undefined;

    if (hasSensitiveChanges && (await this.hasActiveTransactions(itemId))) {
      throw new ConflictException(
        'Cannot change category, condition, pricing, or transaction type while item has active transactions',
      );
    }

    if (dto.categoryId !== undefined) {
      await this.ensureCategoryExists(dto.categoryId);
    }

    const nextTransactionType =
      dto.transactionType ?? (existing.transactionType as TransactionType);
    const nextOriginalPrice =
      dto.originalPrice ?? Number(existing.originalPrice);
    const nextSellingPrice =
      dto.sellingPrice !== undefined
        ? dto.sellingPrice
        : existing.sellingPrice !== null
          ? Number(existing.sellingPrice)
          : null;

    const pricing = this.computePricing(
      nextTransactionType,
      nextOriginalPrice,
      nextSellingPrice,
    );

    const updated = await this.prisma.$transaction(async (tx) => {
      if (dto.images !== undefined) {
        await tx.itemImage.deleteMany({ where: { itemId } });
      }
      if (dto.specifications !== undefined) {
        await tx.specification.deleteMany({ where: { itemId } });
      }

      return tx.item.update({
        where: { itemId },
        data: {
          ...(dto.categoryId !== undefined
            ? { categoryId: dto.categoryId }
            : {}),
          ...(dto.itemName !== undefined ? { itemName: dto.itemName } : {}),
          ...(dto.description !== undefined
            ? { description: dto.description }
            : {}),
          ...(dto.condition !== undefined ? { condition: dto.condition } : {}),
          originalPrice: roundCurrency(nextOriginalPrice),
          sellingPrice: pricing.sellingPrice,
          rentalPrice: pricing.rentalPrice,
          transactionType: nextTransactionType,
          ...(dto.images !== undefined
            ? {
                images: {
                  create: dto.images.map((imageUrl) => ({
                    imageUrl: imageUrl.trim(),
                  })),
                },
              }
            : {}),
          ...(dto.specifications !== undefined
            ? {
                specifications: {
                  create: dto.specifications.map((spec) => ({
                    specName: spec.specName,
                    specValue: spec.specValue,
                  })),
                },
              }
            : {}),
        },
        include: ITEM_DETAIL_INCLUDE,
      });
    });

    return ItemResponseDto.fromEntity(updated);
  }

  async updateStatus(
    ownerId: string,
    itemId: string,
    dto: UpdateItemStatusDto,
  ): Promise<ItemResponseDto> {
    const existing = await this.ensureOwnedItem(itemId, ownerId);

    if (existing.itemStatus === ItemStatus.SOLD) {
      throw new ConflictException('Sold items cannot change listing status');
    }

    if (await this.hasActiveTransactions(itemId)) {
      throw new ConflictException(
        'Cannot update item status while active transactions exist',
      );
    }

    const updated = await this.prisma.item.update({
      where: { itemId },
      data: { itemStatus: dto.itemStatus },
      include: ITEM_DETAIL_INCLUDE,
    });
    return ItemResponseDto.fromEntity(updated);
  }

  async deactivate(ownerId: string, itemId: string): Promise<void> {
    await this.ensureOwnedItem(itemId, ownerId);

    if (await this.hasActiveTransactions(itemId)) {
      throw new ConflictException(
        'Cannot deactivate item with active orders or rentals',
      );
    }

    await this.prisma.item.update({
      where: { itemId },
      data: { itemStatus: ItemStatus.INACTIVE },
    });
  }

  async requestImageUploadUrl(
    ownerId: string,
    itemId: string,
    dto: RequestUploadUrlDto,
  ): Promise<SignedUploadUrlResponseDto> {
    await this.ensureOwnedItem(itemId, ownerId);
    if (!this.storageService) {
      throw new BadRequestException('Storage service is not available');
    }
    return this.storageService.createItemImageUploadUrl(
      itemId,
      dto.mimeType,
      dto.fileSize,
    );
  }

  async addImage(
    ownerId: string,
    itemId: string,
    dto: AddItemImageDto,
  ): Promise<ItemImageResponseDto> {
    await this.ensureOwnedItem(itemId, ownerId);
    const trimmedUrl = dto.imageUrl.trim();
    if (!/^https?:\/\//i.test(trimmedUrl)) {
      const expectedPrefix = `items/${itemId}/`;
      let decodedUrl: string;
      try {
        decodedUrl = decodeURIComponent(trimmedUrl);
      } catch {
        throw new BadRequestException('Invalid item image storage path');
      }
      if (
        /[?#\\]/.test(decodedUrl) ||
        !decodedUrl.startsWith(expectedPrefix) ||
        decodedUrl.length <= expectedPrefix.length ||
        decodedUrl.split(/[/\\]/).some((segment) => segment === '..')
      ) {
        throw new BadRequestException('Invalid item image storage path');
      }
    }

    const normalizedUrl =
      this.storageService?.resolveItemImagePublicUrl(trimmedUrl) ?? trimmedUrl;

    const created = await this.prisma.itemImage.create({
      data: {
        itemId,
        imageUrl: normalizedUrl,
      },
    });
    return new ItemImageResponseDto(created);
  }

  async removeImage(
    ownerId: string,
    itemId: string,
    imageId: string,
  ): Promise<void> {
    await this.ensureOwnedItem(itemId, ownerId);
    const existing = await this.prisma.itemImage.findFirst({
      where: { imageId, itemId },
    });
    if (!existing) {
      throw new NotFoundException('Item image not found');
    }
    await this.prisma.itemImage.delete({ where: { imageId } });
    await this.storageService?.deleteItemImageByUrl(
      existing.imageUrl,
      `items/${itemId}/`,
    );
  }

  async addSpecification(
    ownerId: string,
    itemId: string,
    dto: ItemSpecificationInputDto,
  ): Promise<SpecificationResponseDto> {
    await this.ensureOwnedItem(itemId, ownerId);
    const created = await this.prisma.specification.create({
      data: {
        itemId,
        specName: dto.specName,
        specValue: dto.specValue,
      },
    });
    return new SpecificationResponseDto(created);
  }

  async removeSpecification(
    ownerId: string,
    itemId: string,
    specId: string,
  ): Promise<void> {
    await this.ensureOwnedItem(itemId, ownerId);
    const existing = await this.prisma.specification.findFirst({
      where: { specId, itemId },
    });
    if (!existing) {
      throw new NotFoundException('Specification not found');
    }
    await this.prisma.specification.delete({ where: { specId } });
  }
}

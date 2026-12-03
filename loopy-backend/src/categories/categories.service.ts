import {
  ConflictException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import { PrismaService } from '../prisma/prisma.service.js';
import { CategoryResponseDto } from './dto/category-response.dto.js';
import { CreateCategoryDto } from './dto/create-category.dto.js';
import { UpdateCategoryDto } from './dto/update-category.dto.js';

function isPrismaErrorCode(error: unknown, code: string): boolean {
  return (
    typeof error === 'object' &&
    error !== null &&
    'code' in error &&
    (error as { code?: unknown }).code === code
  );
}

@Injectable()
export class CategoriesService {
  constructor(private readonly prisma: PrismaService) {}

  async findAll(): Promise<CategoryResponseDto[]> {
    const categories = await this.prisma.category.findMany({
      orderBy: {
        categoryName: 'asc',
      },
    });
    return categories.map((category) => CategoryResponseDto.fromEntity(category));
  }

  async findOne(categoryId: string): Promise<CategoryResponseDto> {
    const category = await this.prisma.category.findUnique({
      where: { categoryId },
    });
    if (!category) {
      throw new NotFoundException('Category not found');
    }
    return CategoryResponseDto.fromEntity(category);
  }

  async create(dto: CreateCategoryDto): Promise<CategoryResponseDto> {
    const existing = await this.prisma.category.findFirst({
      where: {
        categoryName: {
          equals: dto.categoryName,
          mode: 'insensitive',
        },
      },
    });
    if (existing) {
      throw new ConflictException('Category already exists');
    }

    try {
      const created = await this.prisma.category.create({
        data: { categoryName: dto.categoryName },
      });
      return CategoryResponseDto.fromEntity(created);
    } catch (error) {
      if (isPrismaErrorCode(error, 'P2002')) {
        throw new ConflictException('Category already exists');
      }
      throw error;
    }
  }

  async update(
    categoryId: string,
    dto: UpdateCategoryDto,
  ): Promise<CategoryResponseDto> {
    const current = await this.prisma.category.findUnique({
      where: { categoryId },
    });
    if (!current) {
      throw new NotFoundException('Category not found');
    }

    const duplicate = await this.prisma.category.findFirst({
      where: {
        categoryName: {
          equals: dto.categoryName,
          mode: 'insensitive',
        },
        NOT: { categoryId },
      },
    });
    if (duplicate) {
      throw new ConflictException('Category already exists');
    }

    try {
      const updated = await this.prisma.category.update({
        where: { categoryId },
        data: { categoryName: dto.categoryName },
      });
      return CategoryResponseDto.fromEntity(updated);
    } catch (error) {
      if (isPrismaErrorCode(error, 'P2025')) {
        throw new NotFoundException('Category not found');
      }
      if (isPrismaErrorCode(error, 'P2002')) {
        throw new ConflictException('Category already exists');
      }
      throw error;
    }
  }

  async remove(categoryId: string): Promise<void> {
    try {
      await this.prisma.category.delete({
        where: { categoryId },
      });
    } catch (error) {
      if (isPrismaErrorCode(error, 'P2025')) {
        throw new NotFoundException('Category not found');
      }
      if (isPrismaErrorCode(error, 'P2003')) {
        throw new ConflictException(
          'Cannot delete category with associated items',
        );
      }
      throw error;
    }
  }
}

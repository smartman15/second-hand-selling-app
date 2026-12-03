import { ConflictException, NotFoundException } from '@nestjs/common';
import { Test, TestingModule } from '@nestjs/testing';
import { PrismaService } from '../prisma/prisma.service.js';
import { CategoriesService } from './categories.service.js';
import { CategoryResponseDto } from './dto/category-response.dto.js';

describe('CategoriesService', () => {
  let service: CategoriesService;
  let prisma: {
    category: {
      findMany: ReturnType<typeof vi.fn>;
      findUnique: ReturnType<typeof vi.fn>;
      findFirst: ReturnType<typeof vi.fn>;
      create: ReturnType<typeof vi.fn>;
      update: ReturnType<typeof vi.fn>;
      delete: ReturnType<typeof vi.fn>;
    };
  };

  const sampleCategory = {
    categoryId: '11111111-1111-4111-8111-111111111111',
    categoryName: 'Electronics',
  };

  beforeEach(async () => {
    prisma = {
      category: {
        findMany: vi.fn(),
        findUnique: vi.fn(),
        findFirst: vi.fn(),
        create: vi.fn(),
        update: vi.fn(),
        delete: vi.fn(),
      },
    };

    const module: TestingModule = await Test.createTestingModule({
      providers: [
        CategoriesService,
        { provide: PrismaService, useValue: prisma },
      ],
    }).compile();

    service = module.get<CategoriesService>(CategoriesService);
  });

  it('findAll returns categories sorted ascending as CategoryResponseDto instances', async () => {
    prisma.category.findMany.mockResolvedValue([sampleCategory]);

    const result = await service.findAll();

    expect(prisma.category.findMany).toHaveBeenCalledWith({
      orderBy: { categoryName: 'asc' },
    });
    expect(result).toHaveLength(1);
    expect(result[0]).toBeInstanceOf(CategoryResponseDto);
    expect(result[0]).toEqual(sampleCategory);
  });

  it('findOne returns CategoryResponseDto when found', async () => {
    prisma.category.findUnique.mockResolvedValue(sampleCategory);

    const result = await service.findOne(sampleCategory.categoryId);

    expect(prisma.category.findUnique).toHaveBeenCalledWith({
      where: { categoryId: sampleCategory.categoryId },
    });
    expect(result).toBeInstanceOf(CategoryResponseDto);
    expect(result.categoryName).toBe('Electronics');
  });

  it('findOne throws NotFoundException when category does not exist', async () => {
    prisma.category.findUnique.mockResolvedValue(null);

    await expect(service.findOne(sampleCategory.categoryId)).rejects.toThrow(
      new NotFoundException('Category not found'),
    );
  });

  it('create inserts and returns CategoryResponseDto when unique', async () => {
    prisma.category.findFirst.mockResolvedValue(null);
    prisma.category.create.mockResolvedValue(sampleCategory);

    const result = await service.create({ categoryName: 'Electronics' });

    expect(prisma.category.findFirst).toHaveBeenCalledWith({
      where: {
        categoryName: { equals: 'Electronics', mode: 'insensitive' },
      },
    });
    expect(prisma.category.create).toHaveBeenCalledWith({
      data: { categoryName: 'Electronics' },
    });
    expect(result).toBeInstanceOf(CategoryResponseDto);
    expect(result.categoryId).toBe(sampleCategory.categoryId);
  });

  it('create throws ConflictException on case-insensitive duplicate', async () => {
    prisma.category.findFirst.mockResolvedValue(sampleCategory);

    await expect(service.create({ categoryName: 'electronics' })).rejects.toThrow(
      new ConflictException('Category already exists'),
    );
    expect(prisma.category.create).not.toHaveBeenCalled();
  });

  it('create throws ConflictException when Prisma raises P2002 race condition', async () => {
    prisma.category.findFirst.mockResolvedValue(null);
    prisma.category.create.mockRejectedValue({ code: 'P2002' });

    await expect(service.create({ categoryName: 'Electronics' })).rejects.toThrow(
      new ConflictException('Category already exists'),
    );
  });

  it('update modifies and returns CategoryResponseDto', async () => {
    const updated = { ...sampleCategory, categoryName: 'Audio' };
    prisma.category.findUnique.mockResolvedValue(sampleCategory);
    prisma.category.findFirst.mockResolvedValue(null);
    prisma.category.update.mockResolvedValue(updated);

    const result = await service.update(sampleCategory.categoryId, {
      categoryName: 'Audio',
    });

    expect(prisma.category.update).toHaveBeenCalledWith({
      where: { categoryId: sampleCategory.categoryId },
      data: { categoryName: 'Audio' },
    });
    expect(result.categoryName).toBe('Audio');
  });

  it('update throws NotFoundException when category id does not exist', async () => {
    prisma.category.findUnique.mockResolvedValue(null);

    await expect(
      service.update(sampleCategory.categoryId, { categoryName: 'Audio' }),
    ).rejects.toThrow(new NotFoundException('Category not found'));
  });

  it('update throws ConflictException when another category has same name case-insensitively', async () => {
    prisma.category.findUnique.mockResolvedValue(sampleCategory);
    prisma.category.findFirst.mockResolvedValue({
      categoryId: '22222222-2222-4222-8222-222222222222',
      categoryName: 'Audio',
    });

    await expect(
      service.update(sampleCategory.categoryId, { categoryName: 'audio' }),
    ).rejects.toThrow(new ConflictException('Category already exists'));
  });

  it('remove deletes category when unused', async () => {
    prisma.category.delete.mockResolvedValue(sampleCategory);

    await expect(
      service.remove(sampleCategory.categoryId),
    ).resolves.toBeUndefined();
    expect(prisma.category.delete).toHaveBeenCalledWith({
      where: { categoryId: sampleCategory.categoryId },
    });
  });

  it('remove throws NotFoundException when Prisma raises P2025', async () => {
    prisma.category.delete.mockRejectedValue({ code: 'P2025' });

    await expect(service.remove(sampleCategory.categoryId)).rejects.toThrow(
      new NotFoundException('Category not found'),
    );
  });

  it('remove throws ConflictException when Prisma raises P2003 foreign key constraint', async () => {
    prisma.category.delete.mockRejectedValue({ code: 'P2003' });

    await expect(service.remove(sampleCategory.categoryId)).rejects.toThrow(
      new ConflictException('Cannot delete category with associated items'),
    );
  });
});

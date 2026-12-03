import { Exclude, Expose } from 'class-transformer';

@Exclude()
export class CategoryResponseDto {
  @Expose()
  categoryId: string;

  @Expose()
  categoryName: string;

  constructor(partial: Partial<CategoryResponseDto>) {
    Object.assign(this, partial);
  }

  static fromEntity(entity: {
    categoryId: string;
    categoryName: string;
  }): CategoryResponseDto {
    return new CategoryResponseDto({
      categoryId: entity.categoryId,
      categoryName: entity.categoryName,
    });
  }
}

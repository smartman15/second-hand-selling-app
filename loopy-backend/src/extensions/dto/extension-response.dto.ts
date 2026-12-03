import { Exclude, Expose } from 'class-transformer';
import { toNumber } from '../../common/utils/decimal.util.js';

export interface ExtensionEntityShape {
  extensionId: string;
  rentalId: string;
  renterId: string;
  requestedEndDate: Date;
  additionalCost: unknown;
  extensionStatus: string;
  createdAt: Date;
}

@Exclude()
export class ExtensionResponseDto {
  @Expose()
  extensionId: string;

  @Expose()
  rentalId: string;

  @Expose()
  renterId: string;

  @Expose()
  requestedEndDate: Date;

  @Expose()
  additionalCost: number;

  @Expose()
  extensionStatus: string;

  @Expose()
  createdAt: Date;

  constructor(partial: Partial<ExtensionResponseDto>) {
    Object.assign(this, partial);
  }

  static fromEntity(entity: ExtensionEntityShape): ExtensionResponseDto {
    return new ExtensionResponseDto({
      extensionId: entity.extensionId,
      rentalId: entity.rentalId,
      renterId: entity.renterId,
      requestedEndDate: entity.requestedEndDate,
      additionalCost: toNumber(entity.additionalCost),
      extensionStatus: entity.extensionStatus,
      createdAt: entity.createdAt,
    });
  }
}

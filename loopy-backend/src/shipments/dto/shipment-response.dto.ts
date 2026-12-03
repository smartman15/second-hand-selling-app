import { Exclude, Expose } from 'class-transformer';

export interface ShipmentEntityShape {
  shipmentId: string;
  orderId: string | null;
  rentalId: string | null;
  shipmentType: string;
  trackingNumber: string | null;
  shipmentStatus: string;
  shippedAt: Date | null;
  deliveredAt: Date | null;
}

@Exclude()
export class ShipmentResponseDto {
  @Expose()
  shipmentId: string;

  @Expose()
  orderId: string | null;

  @Expose()
  rentalId: string | null;

  @Expose()
  shipmentType: string;

  @Expose()
  trackingNumber: string | null;

  @Expose()
  shipmentStatus: string;

  @Expose()
  shippedAt: Date | null;

  @Expose()
  deliveredAt: Date | null;

  constructor(partial: Partial<ShipmentResponseDto>) {
    Object.assign(this, partial);
  }

  static fromEntity(entity: ShipmentEntityShape): ShipmentResponseDto {
    return new ShipmentResponseDto({
      shipmentId: entity.shipmentId,
      orderId: entity.orderId,
      rentalId: entity.rentalId,
      shipmentType: entity.shipmentType,
      trackingNumber: entity.trackingNumber,
      shipmentStatus: entity.shipmentStatus,
      shippedAt: entity.shippedAt,
      deliveredAt: entity.deliveredAt,
    });
  }
}

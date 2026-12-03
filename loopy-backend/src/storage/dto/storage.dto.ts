import { Exclude, Expose, Type } from 'class-transformer';
import {
  IsInt,
  IsNotEmpty,
  IsPositive,
  IsString,
  IsUUID,
  Max,
  ValidateIf,
} from 'class-validator';

export const MAX_IMAGE_FILE_SIZE_BYTES = 5 * 1024 * 1024; // 5 MB

export class RequestUploadUrlDto {
  @IsString()
  @IsNotEmpty()
  mimeType: string;

  @Type(() => Number)
  @IsInt()
  @IsPositive()
  @Max(MAX_IMAGE_FILE_SIZE_BYTES)
  fileSize: number;
}

export class RequestPaymentProofUploadUrlDto extends RequestUploadUrlDto {
  @ValidateIf((_obj, value) => value !== undefined)
  @IsUUID('4')
  orderId?: string;

  @ValidateIf((_obj, value) => value !== undefined)
  @IsUUID('4')
  rentalId?: string;

  @ValidateIf((_obj, value) => value !== undefined)
  @IsUUID('4')
  rentalExtensionId?: string;

  @ValidateIf((_obj, value) => value !== undefined)
  @IsUUID('4')
  penaltyId?: string;
}

@Exclude()
export class SignedUploadUrlResponseDto {
  @Expose()
  signedUrl: string;

  @Expose()
  token: string;

  @Expose()
  path: string;

  @Expose()
  publicUrl?: string;

  @Expose()
  expiresInSeconds: number;

  constructor(partial: Partial<SignedUploadUrlResponseDto>) {
    Object.assign(this, partial);
  }
}

@Exclude()
export class SignedDownloadUrlResponseDto {
  @Expose()
  signedUrl: string;

  @Expose()
  expiresInSeconds: number | null;

  @Expose()
  isLegacyUrl: boolean;

  constructor(partial: Partial<SignedDownloadUrlResponseDto>) {
    Object.assign(this, partial);
  }
}

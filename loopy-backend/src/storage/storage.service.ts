import { randomUUID } from 'node:crypto';
import {
  BadGatewayException,
  BadRequestException,
  Injectable,
  Logger,
  ServiceUnavailableException,
} from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { createClient, type SupabaseClient } from '@supabase/supabase-js';
import {
  MAX_IMAGE_FILE_SIZE_BYTES,
  SignedDownloadUrlResponseDto,
  SignedUploadUrlResponseDto,
} from './dto/storage.dto.js';

const ALLOWED_MIME_TO_EXT: Record<string, string> = {
  'image/jpeg': 'jpg',
  'image/png': 'png',
  'image/webp': 'webp',
};

const SIGNED_UPLOAD_EXPIRES_IN_SECONDS = 120;
const SIGNED_DOWNLOAD_EXPIRES_IN_SECONDS = 300;

@Injectable()
export class StorageService {
  private readonly logger = new Logger(StorageService.name);
  private client: SupabaseClient | null = null;

  constructor(private readonly configService: ConfigService) {}

  private getItemImagesBucket(): string {
    return (
      this.configService
        .get<string>('SUPABASE_BUCKET_ITEM_IMAGES')
        ?.trim() || 'item-images'
    );
  }

  private getPaymentProofsBucket(): string {
    return (
      this.configService
        .get<string>('SUPABASE_BUCKET_PAYMENT_PROOFS')
        ?.trim() || 'payment-proofs'
    );
  }

  isConfigured(): boolean {
    const url = this.configService.get<string>('SUPABASE_URL')?.trim();
    const key = this.configService
      .get<string>('SUPABASE_SERVICE_ROLE_KEY')
      ?.trim();
    return Boolean(url && key);
  }

  private getClient(): SupabaseClient {
    if (this.client) {
      return this.client;
    }

    const url = this.configService.get<string>('SUPABASE_URL')?.trim();
    const key = this.configService
      .get<string>('SUPABASE_SERVICE_ROLE_KEY')
      ?.trim();

    if (!url || !key) {
      throw new ServiceUnavailableException(
        'Supabase Storage is not configured (SUPABASE_URL / SUPABASE_SERVICE_ROLE_KEY)',
      );
    }

    this.client = createClient(url, key, {
      auth: { persistSession: false, autoRefreshToken: false },
    });
    return this.client;
  }

  validateImageUpload(mimeType: string, fileSize: number): string {
    const normalizedMime = mimeType.trim().toLowerCase();
    const ext = ALLOWED_MIME_TO_EXT[normalizedMime];
    if (!ext) {
      throw new BadRequestException(
        'Unsupported mimeType. Allowed types: image/jpeg, image/png, image/webp',
      );
    }
    if (!Number.isFinite(fileSize) || fileSize <= 0) {
      throw new BadRequestException('fileSize must be a positive number');
    }
    if (fileSize > MAX_IMAGE_FILE_SIZE_BYTES) {
      throw new BadRequestException('fileSize must not exceed 5 MB');
    }
    return ext;
  }

  async createItemImageUploadUrl(
    itemId: string,
    mimeType: string,
    fileSize: number,
  ): Promise<SignedUploadUrlResponseDto> {
    const ext = this.validateImageUpload(mimeType, fileSize);
    const bucket = this.getItemImagesBucket();
    const path = `items/${itemId}/${randomUUID()}.${ext}`;
    const supabase = this.getClient();

    const { data, error } = await supabase.storage
      .from(bucket)
      .createSignedUploadUrl(path, { upsert: false });

    if (error || !data) {
      throw new BadGatewayException(
        error?.message ?? 'Failed to create signed upload URL for item image',
      );
    }

    const { data: publicUrlData } = supabase.storage
      .from(bucket)
      .getPublicUrl(path);

    return new SignedUploadUrlResponseDto({
      signedUrl: data.signedUrl,
      token: data.token,
      path: data.path,
      publicUrl: publicUrlData.publicUrl,
      expiresInSeconds: SIGNED_UPLOAD_EXPIRES_IN_SECONDS,
    });
  }

  async createPaymentProofUploadUrl(
    userId: string,
    mimeType: string,
    fileSize: number,
  ): Promise<SignedUploadUrlResponseDto> {
    const ext = this.validateImageUpload(mimeType, fileSize);
    const bucket = this.getPaymentProofsBucket();
    const path = `payments/${userId}/${randomUUID()}.${ext}`;
    const supabase = this.getClient();

    const { data, error } = await supabase.storage
      .from(bucket)
      .createSignedUploadUrl(path, { upsert: false });

    if (error || !data) {
      throw new BadGatewayException(
        error?.message ??
          'Failed to create signed upload URL for payment proof',
      );
    }

    return new SignedUploadUrlResponseDto({
      signedUrl: data.signedUrl,
      token: data.token,
      path: data.path,
      expiresInSeconds: SIGNED_UPLOAD_EXPIRES_IN_SECONDS,
    });
  }

  async createPaymentProofDownloadUrl(
    proofUrl: string,
  ): Promise<SignedDownloadUrlResponseDto> {
    const trimmed = proofUrl.trim();
    if (/^https?:\/\//i.test(trimmed)) {
      return new SignedDownloadUrlResponseDto({
        signedUrl: trimmed,
        expiresInSeconds: null,
        isLegacyUrl: true,
      });
    }

    const bucket = this.getPaymentProofsBucket();
    const supabase = this.getClient();
    const { data, error } = await supabase.storage
      .from(bucket)
      .createSignedUrl(trimmed, SIGNED_DOWNLOAD_EXPIRES_IN_SECONDS);

    if (error || !data) {
      throw new BadGatewayException(
        error?.message ??
          'Failed to create signed download URL for payment proof',
      );
    }

    return new SignedDownloadUrlResponseDto({
      signedUrl: data.signedUrl,
      expiresInSeconds: SIGNED_DOWNLOAD_EXPIRES_IN_SECONDS,
      isLegacyUrl: false,
    });
  }

  resolveItemImagePublicUrl(imageUrlOrPath: string): string {
    const trimmed = imageUrlOrPath.trim();
    if (/^https?:\/\//i.test(trimmed) || !this.isConfigured()) {
      return trimmed;
    }

    const bucket = this.getItemImagesBucket();
    const { data } = this.getClient().storage.from(bucket).getPublicUrl(trimmed);
    return data.publicUrl;
  }

  async deleteItemImageByUrl(
    imageUrl: string,
    expectedPrefix?: string,
  ): Promise<void> {
    if (!this.isConfigured()) {
      return;
    }

    const bucket = this.getItemImagesBucket();
    const cleanUrl = imageUrl.trim().split(/[?#]/)[0] ?? '';
    const marker = `/storage/v1/object/public/${bucket}/`;
    let objectPath: string | null = null;

    const markerIdx = cleanUrl.indexOf(marker);
    if (markerIdx !== -1) {
      objectPath = cleanUrl.slice(markerIdx + marker.length);
    } else if (cleanUrl.startsWith('items/')) {
      objectPath = cleanUrl;
    }

    if (!objectPath) {
      return;
    }

    let decodedPath: string;
    try {
      decodedPath = decodeURIComponent(objectPath);
    } catch {
      return;
    }

    if (
      !decodedPath ||
      decodedPath.split(/[/\\]/).some((segment) => segment === '..') ||
      (expectedPrefix && !decodedPath.startsWith(expectedPrefix))
    ) {
      return;
    }

    const { error } = await this.getClient()
      .storage.from(bucket)
      .remove([decodedPath]);

    if (error) {
      this.logger.warn(
        `Failed to delete item image "${decodedPath}" from Supabase Storage: ${error.message}`,
      );
    }
  }
}

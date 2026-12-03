import { BadRequestException, INestApplication } from '@nestjs/common';
import { Test, TestingModule } from '@nestjs/testing';
import { randomUUID } from 'node:crypto';
import type { App } from 'supertest/types';
import { AppModule } from '../../src/app.module.js';
import { MeetupStatus } from '../../src/common/enums/domain.enum.js';
import { Role } from '../../src/common/enums/role.enum.js';
import { setupApp } from '../../src/common/setup-app.js';
import {
  DistanceEstimateDto,
  PlaceAutocompleteItemDto,
  ResolvedPlaceDto,
} from '../../src/maps/dto/maps.dto.js';
import { MapsService } from '../../src/maps/maps.service.js';
import { PrismaService } from '../../src/prisma/prisma.service.js';
import { StorageService } from '../../src/storage/storage.service.js';

type Row = Record<string, any>;

export interface InMemoryStores {
  users: Map<string, Row>;
  addresses: Map<string, Row>;
  categories: Map<string, Row>;
  items: Map<string, Row>;
  itemImages: Map<string, Row>;
  specifications: Map<string, Row>;
  orders: Map<string, Row>;
  rentals: Map<string, Row>;
  meetupProposals: Map<string, Row>;
  payments: Map<string, Row>;
  shipments: Map<string, Row>;
  rentalExtensions: Map<string, Row>;
  penalties: Map<string, Row>;
  cancellationRequests: Map<string, Row>;
  refunds: Map<string, Row>;
  reviews: Map<string, Row>;
  notifications: Map<string, Row>;
}

export interface BackendTestHarness {
  app: INestApplication<App>;
  stores: InMemoryStores;
  buckets: {
    itemImages: Set<string>;
    paymentProofs: Set<string>;
  };
  promoteToAdmin: (userId: string) => void;
  close: () => Promise<void>;
}

type ModelKey =
  | 'user'
  | 'address'
  | 'category'
  | 'item'
  | 'itemImage'
  | 'specification'
  | 'order'
  | 'rental'
  | 'meetupProposal'
  | 'payment'
  | 'shipment'
  | 'rentalExtension'
  | 'penalty'
  | 'cancellationRequest'
  | 'refund'
  | 'review'
  | 'notification';

interface RelationDef {
  target: ModelKey;
  type: 'one' | 'many';
  localKey: string;
  foreignKey: string;
}

interface ModelMeta {
  storeKey: keyof InMemoryStores;
  pk: string;
  uniqueFields?: string[];
  defaults?: () => Row;
  relations: Record<string, RelationDef>;
}

const MODEL_META: Record<ModelKey, ModelMeta> = {
  user: {
    storeKey: 'users',
    pk: 'userId',
    uniqueFields: ['email', 'username'],
    defaults: () => ({
      role: Role.USER,
      dateOfBirth: null,
      refreshTokenHash: null,
      createdAt: new Date(),
    }),
    relations: {
      addresses: {
        target: 'address',
        type: 'many',
        localKey: 'userId',
        foreignKey: 'userId',
      },
      items: {
        target: 'item',
        type: 'many',
        localKey: 'userId',
        foreignKey: 'ownerId',
      },
      notifications: {
        target: 'notification',
        type: 'many',
        localKey: 'userId',
        foreignKey: 'userId',
      },
    },
  },
  address: {
    storeKey: 'addresses',
    pk: 'addressId',
    defaults: () => ({
      latitude: null,
      longitude: null,
      placeId: null,
      isDefault: false,
    }),
    relations: {
      user: {
        target: 'user',
        type: 'one',
        localKey: 'userId',
        foreignKey: 'userId',
      },
    },
  },
  category: {
    storeKey: 'categories',
    pk: 'categoryId',
    uniqueFields: ['categoryName'],
    relations: {
      items: {
        target: 'item',
        type: 'many',
        localKey: 'categoryId',
        foreignKey: 'categoryId',
      },
    },
  },
  item: {
    storeKey: 'items',
    pk: 'itemId',
    defaults: () => ({
      description: null,
      sellingPrice: null,
      rentalPrice: null,
      createdAt: new Date(),
      updatedAt: new Date(),
    }),
    relations: {
      owner: {
        target: 'user',
        type: 'one',
        localKey: 'ownerId',
        foreignKey: 'userId',
      },
      category: {
        target: 'category',
        type: 'one',
        localKey: 'categoryId',
        foreignKey: 'categoryId',
      },
      images: {
        target: 'itemImage',
        type: 'many',
        localKey: 'itemId',
        foreignKey: 'itemId',
      },
      specifications: {
        target: 'specification',
        type: 'many',
        localKey: 'itemId',
        foreignKey: 'itemId',
      },
      orders: {
        target: 'order',
        type: 'many',
        localKey: 'itemId',
        foreignKey: 'itemId',
      },
      rentals: {
        target: 'rental',
        type: 'many',
        localKey: 'itemId',
        foreignKey: 'itemId',
      },
    },
  },
  itemImage: {
    storeKey: 'itemImages',
    pk: 'imageId',
    relations: {
      item: {
        target: 'item',
        type: 'one',
        localKey: 'itemId',
        foreignKey: 'itemId',
      },
    },
  },
  specification: {
    storeKey: 'specifications',
    pk: 'specId',
    relations: {
      item: {
        target: 'item',
        type: 'one',
        localKey: 'itemId',
        foreignKey: 'itemId',
      },
    },
  },
  order: {
    storeKey: 'orders',
    pk: 'orderId',
    defaults: () => ({
      meetupAddress: null,
      meetupLatitude: null,
      meetupLongitude: null,
      meetupPlaceId: null,
      meetupStatus: MeetupStatus.PENDING,
      meetupAgreedAt: null,
      meetupDeadline: null,
      createdAt: new Date(),
    }),
    relations: {
      item: {
        target: 'item',
        type: 'one',
        localKey: 'itemId',
        foreignKey: 'itemId',
      },
      buyer: {
        target: 'user',
        type: 'one',
        localKey: 'buyerId',
        foreignKey: 'userId',
      },
      owner: {
        target: 'user',
        type: 'one',
        localKey: 'ownerId',
        foreignKey: 'userId',
      },
      payments: {
        target: 'payment',
        type: 'many',
        localKey: 'orderId',
        foreignKey: 'orderId',
      },
      shipments: {
        target: 'shipment',
        type: 'many',
        localKey: 'orderId',
        foreignKey: 'orderId',
      },
      cancellationRequests: {
        target: 'cancellationRequest',
        type: 'many',
        localKey: 'orderId',
        foreignKey: 'orderId',
      },
      reviews: {
        target: 'review',
        type: 'many',
        localKey: 'orderId',
        foreignKey: 'orderId',
      },
      meetupProposals: {
        target: 'meetupProposal',
        type: 'many',
        localKey: 'orderId',
        foreignKey: 'orderId',
      },
    },
  },
  rental: {
    storeKey: 'rentals',
    pk: 'rentalId',
    defaults: () => ({
      meetupAddress: null,
      meetupLatitude: null,
      meetupLongitude: null,
      meetupPlaceId: null,
      meetupStatus: MeetupStatus.PENDING,
      meetupAgreedAt: null,
      meetupDeadline: null,
      createdAt: new Date(),
    }),
    relations: {
      item: {
        target: 'item',
        type: 'one',
        localKey: 'itemId',
        foreignKey: 'itemId',
      },
      renter: {
        target: 'user',
        type: 'one',
        localKey: 'renterId',
        foreignKey: 'userId',
      },
      owner: {
        target: 'user',
        type: 'one',
        localKey: 'ownerId',
        foreignKey: 'userId',
      },
      payments: {
        target: 'payment',
        type: 'many',
        localKey: 'rentalId',
        foreignKey: 'rentalId',
      },
      shipments: {
        target: 'shipment',
        type: 'many',
        localKey: 'rentalId',
        foreignKey: 'rentalId',
      },
      cancellationRequests: {
        target: 'cancellationRequest',
        type: 'many',
        localKey: 'rentalId',
        foreignKey: 'rentalId',
      },
      rentalExtensions: {
        target: 'rentalExtension',
        type: 'many',
        localKey: 'rentalId',
        foreignKey: 'rentalId',
      },
      penalties: {
        target: 'penalty',
        type: 'many',
        localKey: 'rentalId',
        foreignKey: 'rentalId',
      },
      reviews: {
        target: 'review',
        type: 'many',
        localKey: 'rentalId',
        foreignKey: 'rentalId',
      },
      meetupProposals: {
        target: 'meetupProposal',
        type: 'many',
        localKey: 'rentalId',
        foreignKey: 'rentalId',
      },
    },
  },
  meetupProposal: {
    storeKey: 'meetupProposals',
    pk: 'proposalId',
    defaults: () => ({
      orderId: null,
      rentalId: null,
      placeId: null,
      notes: null,
      proposalStatus: 'PENDING',
      respondedBy: null,
      respondedAt: null,
      createdAt: new Date(),
    }),
    relations: {
      order: {
        target: 'order',
        type: 'one',
        localKey: 'orderId',
        foreignKey: 'orderId',
      },
      rental: {
        target: 'rental',
        type: 'one',
        localKey: 'rentalId',
        foreignKey: 'rentalId',
      },
      proposer: {
        target: 'user',
        type: 'one',
        localKey: 'proposedBy',
        foreignKey: 'userId',
      },
      responder: {
        target: 'user',
        type: 'one',
        localKey: 'respondedBy',
        foreignKey: 'userId',
      },
    },
  },
  payment: {
    storeKey: 'payments',
    pk: 'paymentId',
    defaults: () => ({
      orderId: null,
      rentalId: null,
      rentalExtensionId: null,
      penaltyId: null,
      proofUrl: null,
      verifiedBy: null,
      verifiedAt: null,
      createdAt: new Date(),
    }),
    relations: {
      order: {
        target: 'order',
        type: 'one',
        localKey: 'orderId',
        foreignKey: 'orderId',
      },
      rental: {
        target: 'rental',
        type: 'one',
        localKey: 'rentalId',
        foreignKey: 'rentalId',
      },
      rentalExtension: {
        target: 'rentalExtension',
        type: 'one',
        localKey: 'rentalExtensionId',
        foreignKey: 'extensionId',
      },
      penalty: {
        target: 'penalty',
        type: 'one',
        localKey: 'penaltyId',
        foreignKey: 'penaltyId',
      },
      user: {
        target: 'user',
        type: 'one',
        localKey: 'userId',
        foreignKey: 'userId',
      },
      verifier: {
        target: 'user',
        type: 'one',
        localKey: 'verifiedBy',
        foreignKey: 'userId',
      },
      refunds: {
        target: 'refund',
        type: 'many',
        localKey: 'paymentId',
        foreignKey: 'paymentId',
      },
    },
  },
  shipment: {
    storeKey: 'shipments',
    pk: 'shipmentId',
    defaults: () => ({
      orderId: null,
      rentalId: null,
      trackingNumber: null,
      shippedAt: null,
      deliveredAt: null,
    }),
    relations: {
      order: {
        target: 'order',
        type: 'one',
        localKey: 'orderId',
        foreignKey: 'orderId',
      },
      rental: {
        target: 'rental',
        type: 'one',
        localKey: 'rentalId',
        foreignKey: 'rentalId',
      },
    },
  },
  rentalExtension: {
    storeKey: 'rentalExtensions',
    pk: 'extensionId',
    defaults: () => ({
      createdAt: new Date(),
    }),
    relations: {
      rental: {
        target: 'rental',
        type: 'one',
        localKey: 'rentalId',
        foreignKey: 'rentalId',
      },
      renter: {
        target: 'user',
        type: 'one',
        localKey: 'renterId',
        foreignKey: 'userId',
      },
      payments: {
        target: 'payment',
        type: 'many',
        localKey: 'extensionId',
        foreignKey: 'rentalExtensionId',
      },
    },
  },
  penalty: {
    storeKey: 'penalties',
    pk: 'penaltyId',
    defaults: () => ({
      paidAt: null,
    }),
    relations: {
      rental: {
        target: 'rental',
        type: 'one',
        localKey: 'rentalId',
        foreignKey: 'rentalId',
      },
      payments: {
        target: 'payment',
        type: 'many',
        localKey: 'penaltyId',
        foreignKey: 'penaltyId',
      },
    },
  },
  cancellationRequest: {
    storeKey: 'cancellationRequests',
    pk: 'cancellationId',
    defaults: () => ({
      orderId: null,
      rentalId: null,
      createdAt: new Date(),
    }),
    relations: {
      order: {
        target: 'order',
        type: 'one',
        localKey: 'orderId',
        foreignKey: 'orderId',
      },
      rental: {
        target: 'rental',
        type: 'one',
        localKey: 'rentalId',
        foreignKey: 'rentalId',
      },
      user: {
        target: 'user',
        type: 'one',
        localKey: 'userId',
        foreignKey: 'userId',
      },
      refunds: {
        target: 'refund',
        type: 'many',
        localKey: 'cancellationId',
        foreignKey: 'cancellationId',
      },
    },
  },
  refund: {
    storeKey: 'refunds',
    pk: 'refundId',
    defaults: () => ({
      refundDetails: null,
      processedAt: null,
    }),
    relations: {
      payment: {
        target: 'payment',
        type: 'one',
        localKey: 'paymentId',
        foreignKey: 'paymentId',
      },
      cancellationRequest: {
        target: 'cancellationRequest',
        type: 'one',
        localKey: 'cancellationId',
        foreignKey: 'cancellationId',
      },
    },
  },
  review: {
    storeKey: 'reviews',
    pk: 'reviewId',
    defaults: () => ({
      orderId: null,
      rentalId: null,
      reviewDesc: null,
      createdAt: new Date(),
    }),
    relations: {
      user: {
        target: 'user',
        type: 'one',
        localKey: 'userId',
        foreignKey: 'userId',
      },
      order: {
        target: 'order',
        type: 'one',
        localKey: 'orderId',
        foreignKey: 'orderId',
      },
      rental: {
        target: 'rental',
        type: 'one',
        localKey: 'rentalId',
        foreignKey: 'rentalId',
      },
    },
  },
  notification: {
    storeKey: 'notifications',
    pk: 'notificationId',
    defaults: () => ({
      isRead: false,
      createdAt: new Date(),
    }),
    relations: {
      user: {
        target: 'user',
        type: 'one',
        localKey: 'userId',
        foreignKey: 'userId',
      },
    },
  },
};

function toComparable(val: unknown): number | string | boolean | null {
  if (val instanceof Date) return val.getTime();
  if (val === null || val === undefined) return null;
  if (typeof val === 'number' || typeof val === 'boolean') return val;
  return String(val);
}

function isPlainFilterObject(val: unknown): val is Record<string, any> {
  return (
    typeof val === 'object' &&
    val !== null &&
    !(val instanceof Date) &&
    !Array.isArray(val)
  );
}

function createPrismaError(code: string, target?: string[]): Error {
  const err = new Error(`Prisma error ${code}`) as Error & {
    code: string;
    meta?: { target?: string[] };
  };
  err.code = code;
  if (target) {
    err.meta = { target };
  }
  return err;
}

const ALLOWED_IMAGE_MIME_TYPES = new Set([
  'image/jpeg',
  'image/png',
  'image/webp',
]);
const MAX_UPLOAD_BYTES = 5 * 1024 * 1024;
const FAKE_SUPABASE_URL = 'https://e2e-test.supabase.co';
const ITEM_IMAGES_BUCKET = 'item-images';
const PAYMENT_PROOFS_BUCKET = 'payment-proofs';

function sanitizeFileName(fileName: string): string {
  const base = fileName.split(/[\\/]/).pop() ?? 'file.jpg';
  const cleaned = base
    .replace(/[^a-zA-Z0-9._-]/g, '_')
    .replace(/^\.+/, '')
    .slice(0, 80);
  return cleaned.length > 0 ? cleaned : 'file.jpg';
}

export async function createInMemoryBackendHarness(): Promise<BackendTestHarness> {
  process.env.JWT_SECRET ??= 'e2e-test-access-secret-key';
  process.env.JWT_REFRESH_SECRET ??= 'e2e-test-refresh-secret-key';

  const stores: InMemoryStores = {
    users: new Map(),
    addresses: new Map(),
    categories: new Map(),
    items: new Map(),
    itemImages: new Map(),
    specifications: new Map(),
    orders: new Map(),
    rentals: new Map(),
    meetupProposals: new Map(),
    payments: new Map(),
    shipments: new Map(),
    rentalExtensions: new Map(),
    penalties: new Map(),
    cancellationRequests: new Map(),
    refunds: new Map(),
    reviews: new Map(),
    notifications: new Map(),
  };

  const buckets = {
    itemImages: new Set<string>(),
    paymentProofs: new Set<string>(),
  };

  const getStore = (model: ModelKey): Map<string, Row> =>
    stores[MODEL_META[model].storeKey];

  const matchesFieldCondition = (value: any, condition: any): boolean => {
    if (condition === undefined) return true;
    if (condition === null) return value === null || value === undefined;
    if (!isPlainFilterObject(condition)) {
      return toComparable(value) === toComparable(condition);
    }

    const insensitive = condition.mode === 'insensitive';
    const normStr = (v: unknown) =>
      insensitive ? String(v ?? '').toLowerCase() : String(v ?? '');

    if ('equals' in condition) {
      if (insensitive && typeof condition.equals === 'string') {
        if (normStr(value) !== normStr(condition.equals)) return false;
      } else if (toComparable(value) !== toComparable(condition.equals)) {
        return false;
      }
    }
    if ('not' in condition) {
      if (matchesFieldCondition(value, condition.not)) return false;
    }
    if ('in' in condition) {
      const list = (condition.in as unknown[]).map(toComparable);
      if (!list.includes(toComparable(value))) return false;
    }
    if ('notIn' in condition) {
      const list = (condition.notIn as unknown[]).map(toComparable);
      if (list.includes(toComparable(value))) return false;
    }
    if ('lt' in condition) {
      const a = toComparable(value);
      const b = toComparable(condition.lt);
      if (a === null || b === null || !(a < b)) return false;
    }
    if ('lte' in condition) {
      const a = toComparable(value);
      const b = toComparable(condition.lte);
      if (a === null || b === null || !(a <= b)) return false;
    }
    if ('gt' in condition) {
      const a = toComparable(value);
      const b = toComparable(condition.gt);
      if (a === null || b === null || !(a > b)) return false;
    }
    if ('gte' in condition) {
      const a = toComparable(value);
      const b = toComparable(condition.gte);
      if (a === null || b === null || !(a >= b)) return false;
    }
    if ('contains' in condition) {
      if (
        value === null ||
        value === undefined ||
        !normStr(value).includes(normStr(condition.contains))
      ) {
        return false;
      }
    }
    if ('startsWith' in condition) {
      if (
        value === null ||
        value === undefined ||
        !normStr(value).startsWith(normStr(condition.startsWith))
      ) {
        return false;
      }
    }
    if ('endsWith' in condition) {
      if (
        value === null ||
        value === undefined ||
        !normStr(value).endsWith(normStr(condition.endsWith))
      ) {
        return false;
      }
    }
    return true;
  };

  const matchesWhere = (
    model: ModelKey,
    row: Row,
    where?: Record<string, any>,
  ): boolean => {
    if (!where) return true;
    const meta = MODEL_META[model];
    for (const [key, cond] of Object.entries(where)) {
      if (cond === undefined) continue;
      if (key === 'AND') {
        const list = Array.isArray(cond) ? cond : [cond];
        if (!list.every((sub) => matchesWhere(model, row, sub))) return false;
        continue;
      }
      if (key === 'OR') {
        const list = Array.isArray(cond) ? cond : [cond];
        if (!list.some((sub) => matchesWhere(model, row, sub))) return false;
        continue;
      }
      if (key === 'NOT') {
        const list = Array.isArray(cond) ? cond : [cond];
        if (list.some((sub) => matchesWhere(model, row, sub))) return false;
        continue;
      }
      const rel = meta.relations[key];
      if (rel) {
        const targetRows = [...getStore(rel.target).values()];
        if (rel.type === 'one') {
          const fkVal = row[rel.localKey];
          const related =
            fkVal == null
              ? null
              : (targetRows.find((r) => r[rel.foreignKey] === fkVal) ?? null);
          if (cond === null) {
            if (related !== null) return false;
          } else if (isPlainFilterObject(cond) && 'is' in cond) {
            if (cond.is === null ? related !== null : !related || !matchesWhere(rel.target, related, cond.is)) {
              return false;
            }
          } else {
            if (!related || !matchesWhere(rel.target, related, cond)) {
              return false;
            }
          }
        } else {
          const relatedList = targetRows.filter(
            (r) => r[rel.foreignKey] === row[rel.localKey],
          );
          if (isPlainFilterObject(cond) && 'some' in cond) {
            if (!relatedList.some((r) => matchesWhere(rel.target, r, cond.some))) {
              return false;
            }
          } else if (isPlainFilterObject(cond) && 'none' in cond) {
            if (relatedList.some((r) => matchesWhere(rel.target, r, cond.none))) {
              return false;
            }
          } else if (isPlainFilterObject(cond) && 'every' in cond) {
            if (!relatedList.every((r) => matchesWhere(rel.target, r, cond.every))) {
              return false;
            }
          }
        }
        continue;
      }
      if (!matchesFieldCondition(row[key], cond)) return false;
    }
    return true;
  };

  const applyOrderBy = (rows: Row[], orderBy?: any): Row[] => {
    if (!orderBy) return rows;
    const specs = Array.isArray(orderBy) ? orderBy : [orderBy];
    return [...rows].sort((a, b) => {
      for (const spec of specs) {
        const [field, dir] = Object.entries(spec)[0] as [string, 'asc' | 'desc'];
        const av = toComparable(a[field]);
        const bv = toComparable(b[field]);
        if (av === bv) continue;
        if (av === null) return dir === 'asc' ? 1 : -1;
        if (bv === null) return dir === 'asc' ? -1 : 1;
        const cmp = av < bv ? -1 : 1;
        return dir === 'asc' ? cmp : -cmp;
      }
      return 0;
    });
  };

  const hydrate = (
    model: ModelKey,
    rawRow: Row | null,
    args?: { include?: Record<string, any>; select?: Record<string, any> },
  ): Row | null => {
    if (!rawRow) return null;
    const meta = MODEL_META[model];
    const base: Row = { ...rawRow };

    const resolveRelation = (relName: string, spec: any): any => {
      const rel = meta.relations[relName];
      if (!rel) return undefined;
      const targetRows = [...getStore(rel.target).values()];
      const nestedArgs = isPlainFilterObject(spec) ? spec : undefined;
      if (rel.type === 'one') {
        const fkVal = rawRow[rel.localKey];
        if (fkVal == null) return null;
        const found =
          targetRows.find((r) => r[rel.foreignKey] === fkVal) ?? null;
        return hydrate(rel.target, found, nestedArgs);
      }
      let related = targetRows.filter(
        (r) => r[rel.foreignKey] === rawRow[rel.localKey],
      );
      if (nestedArgs?.where) {
        related = related.filter((r) =>
          matchesWhere(rel.target, r, nestedArgs.where),
        );
      }
      if (nestedArgs?.orderBy) {
        related = applyOrderBy(related, nestedArgs.orderBy);
      }
      if (typeof nestedArgs?.take === 'number') {
        related = related.slice(0, nestedArgs.take);
      }
      return related.map((r) => hydrate(rel.target, r, nestedArgs));
    };

    if (args?.select) {
      const projected: Row = {};
      for (const [field, spec] of Object.entries(args.select)) {
        if (!spec) continue;
        if (meta.relations[field]) {
          projected[field] = resolveRelation(field, spec);
        } else {
          projected[field] = base[field];
        }
      }
      return projected;
    }

    if (args?.include) {
      for (const [relName, spec] of Object.entries(args.include)) {
        if (!spec) continue;
        base[relName] = resolveRelation(relName, spec);
      }
    }

    return base;
  };

  const makeDelegate = (model: ModelKey) => {
    const meta = MODEL_META[model];
    const store = getStore(model);

    const checkUnique = (candidate: Row, excludePk?: string) => {
      if (!meta.uniqueFields) return;
      for (const field of meta.uniqueFields) {
        if (candidate[field] === undefined || candidate[field] === null) {
          continue;
        }
        for (const existing of store.values()) {
          if (excludePk && existing[meta.pk] === excludePk) continue;
          if (existing[field] === candidate[field]) {
            throw createPrismaError('P2002', [field]);
          }
        }
      }
    };

    return {
      findUnique: vi.fn(async (args: any) => {
        const rows = [...store.values()];
        const found =
          rows.find((r) => matchesWhere(model, r, args?.where)) ?? null;
        return hydrate(model, found, args);
      }),
      findFirst: vi.fn(async (args?: any) => {
        let rows = [...store.values()].filter((r) =>
          matchesWhere(model, r, args?.where),
        );
        rows = applyOrderBy(rows, args?.orderBy);
        return hydrate(model, rows[0] ?? null, args);
      }),
      findMany: vi.fn(async (args?: any) => {
        let rows = [...store.values()].filter((r) =>
          matchesWhere(model, r, args?.where),
        );
        rows = applyOrderBy(rows, args?.orderBy);
        if (typeof args?.skip === 'number') {
          rows = rows.slice(args.skip);
        }
        if (typeof args?.take === 'number') {
          rows = rows.slice(0, args.take);
        }
        return rows.map((r) => hydrate(model, r, args));
      }),
      count: vi.fn(async (args?: any) => {
        return [...store.values()].filter((r) =>
          matchesWhere(model, r, args?.where),
        ).length;
      }),
      create: vi.fn(async (args: any) => {
        const id = args.data[meta.pk] ?? randomUUID();
        const defaults = meta.defaults ? meta.defaults() : {};
        const row: Row = { ...defaults, ...args.data, [meta.pk]: id };
        checkUnique(row);
        store.set(id, row);
        return hydrate(model, row, args);
      }),
      update: vi.fn(async (args: any) => {
        const existing =
          [...store.values()].find((r) =>
            matchesWhere(model, r, args?.where),
          ) ?? null;
        if (!existing) {
          throw createPrismaError('P2025');
        }
        const updated: Row = {
          ...existing,
          ...args.data,
          ...(model === 'item' ? { updatedAt: new Date() } : {}),
        };
        checkUnique(updated, existing[meta.pk]);
        store.set(existing[meta.pk], updated);
        return hydrate(model, updated, args);
      }),
      updateMany: vi.fn(async (args: any) => {
        let count = 0;
        for (const [id, row] of store.entries()) {
          if (matchesWhere(model, row, args?.where)) {
            store.set(id, { ...row, ...args.data });
            count += 1;
          }
        }
        return { count };
      }),
      delete: vi.fn(async (args: any) => {
        const existing =
          [...store.values()].find((r) =>
            matchesWhere(model, r, args?.where),
          ) ?? null;
        if (!existing) {
          throw createPrismaError('P2025');
        }
        store.delete(existing[meta.pk]);
        return hydrate(model, existing, args);
      }),
      deleteMany: vi.fn(async (args?: any) => {
        let count = 0;
        for (const [id, row] of [...store.entries()]) {
          if (matchesWhere(model, row, args?.where)) {
            store.delete(id);
            count += 1;
          }
        }
        return { count };
      }),
    };
  };

  const prismaMock: Record<string, any> = {
    $connect: vi.fn().mockResolvedValue(undefined),
    $disconnect: vi.fn().mockResolvedValue(undefined),
    $executeRaw: vi.fn().mockResolvedValue(1),
    user: makeDelegate('user'),
    address: makeDelegate('address'),
    category: makeDelegate('category'),
    item: makeDelegate('item'),
    itemImage: makeDelegate('itemImage'),
    specification: makeDelegate('specification'),
    order: makeDelegate('order'),
    rental: makeDelegate('rental'),
    meetupProposal: makeDelegate('meetupProposal'),
    payment: makeDelegate('payment'),
    shipment: makeDelegate('shipment'),
    rentalExtension: makeDelegate('rentalExtension'),
    penalty: makeDelegate('penalty'),
    cancellationRequest: makeDelegate('cancellationRequest'),
    refund: makeDelegate('refund'),
    review: makeDelegate('review'),
    notification: makeDelegate('notification'),
  };

  prismaMock.$transaction = vi.fn(async (input: any) => {
    if (typeof input === 'function') {
      return input(prismaMock);
    }
    return Promise.all(input);
  });

  const validateImageUpload = (contentType: string, fileSizeBytes?: number) => {
    if (!ALLOWED_IMAGE_MIME_TYPES.has(contentType)) {
      throw new BadRequestException(
        'Unsupported file type. Allowed types: image/jpeg, image/png, image/webp',
      );
    }
    if (
      fileSizeBytes !== undefined &&
      (fileSizeBytes <= 0 || fileSizeBytes > MAX_UPLOAD_BYTES)
    ) {
      throw new BadRequestException(
        'File size must be between 1 byte and 5 MB',
      );
    }
  };

  const storageMock: Partial<StorageService> = {
    isConfigured: vi.fn().mockReturnValue(true),
    createItemImageUploadUrl: vi.fn(
      async (
        itemId: string,
        fileName: string,
        contentType: string,
        fileSizeBytes?: number,
      ) => {
        validateImageUpload(contentType, fileSizeBytes);
        const path = `items/${itemId}/${randomUUID()}-${sanitizeFileName(fileName)}`;
        buckets.itemImages.add(path);
        return {
          bucket: ITEM_IMAGES_BUCKET,
          path,
          uploadUrl: `${FAKE_SUPABASE_URL}/storage/v1/upload/sign/${ITEM_IMAGES_BUCKET}/${path}?token=mock-token`,
          token: 'mock-token',
          publicUrl: `${FAKE_SUPABASE_URL}/storage/v1/object/public/${ITEM_IMAGES_BUCKET}/${path}`,
          expiresInSeconds: 7200,
        };
      },
    ),
    createPaymentProofUploadUrl: vi.fn(
      async (
        userId: string,
        fileName: string,
        contentType: string,
        fileSizeBytes?: number,
      ) => {
        validateImageUpload(contentType, fileSizeBytes);
        const path = `payments/${userId}/${randomUUID()}-${sanitizeFileName(fileName)}`;
        buckets.paymentProofs.add(path);
        return {
          bucket: PAYMENT_PROOFS_BUCKET,
          path,
          uploadUrl: `${FAKE_SUPABASE_URL}/storage/v1/upload/sign/${PAYMENT_PROOFS_BUCKET}/${path}?token=mock-token`,
          token: 'mock-token',
          publicUrl: null,
          expiresInSeconds: 7200,
        };
      },
    ),
    createPaymentProofDownloadUrl: vi.fn(
      async (proofUrlOrPath: string, expiresInSeconds = 300) => {
        if (/^https?:\/\//i.test(proofUrlOrPath)) {
          return {
            url: proofUrlOrPath,
            expiresInSeconds: null,
            isLegacyUrl: true,
          };
        }
        return {
          url: `${FAKE_SUPABASE_URL}/storage/v1/object/sign/${PAYMENT_PROOFS_BUCKET}/${proofUrlOrPath}?token=mock-download-token`,
          expiresInSeconds,
          isLegacyUrl: false,
        };
      },
    ),
    resolveItemImagePublicUrl: vi.fn((imageUrlOrPath: string) => {
      if (/^https?:\/\//i.test(imageUrlOrPath)) {
        return imageUrlOrPath;
      }
      const normalized = imageUrlOrPath.replace(/^\/+/, '');
      return `${FAKE_SUPABASE_URL}/storage/v1/object/public/${ITEM_IMAGES_BUCKET}/${normalized}`;
    }),
    deleteItemImageByUrl: vi.fn(async (imageUrl: string) => {
      const marker = `/storage/v1/object/public/${ITEM_IMAGES_BUCKET}/`;
      const idx = imageUrl.indexOf(marker);
      let rawPath =
        idx >= 0 ? imageUrl.slice(idx + marker.length) : imageUrl;
      rawPath = rawPath.split(/[?#]/)[0] ?? '';
      const decoded = decodeURIComponent(rawPath).replace(/^\/+/, '');
      if (decoded && !decoded.split('/').includes('..')) {
        buckets.itemImages.delete(decoded);
      }
    }),
  };

  const mapsMock: Partial<MapsService> = {
    isConfigured: vi.fn().mockReturnValue(true),
    autocomplete: vi.fn(async (input: string) => [
      new PlaceAutocompleteItemDto({
        placeId: 'N100001',
        description: `${input}, Jakarta, Indonesia`,
        mainText: input,
        secondaryText: 'Jakarta, Indonesia',
      }),
    ]),
    getPlaceDetails: vi.fn(
      async (placeId: string) =>
        new ResolvedPlaceDto({
          placeId,
          formattedAddress: 'Jl. Jenderal Sudirman, Jakarta, Indonesia',
          latitude: -6.2088,
          longitude: 106.8456,
        }),
    ),
    geocode: vi.fn(
      async (input: {
        address?: string;
        latitude?: number;
        longitude?: number;
      }) =>
        new ResolvedPlaceDto({
          placeId: 'N100001',
          formattedAddress:
            input.address ?? 'Jl. Jenderal Sudirman, Jakarta, Indonesia',
          latitude: input.latitude ?? -6.2088,
          longitude: input.longitude ?? 106.8456,
        }),
    ),
    getDistance: vi.fn(
      async () =>
        new DistanceEstimateDto({
          distanceMeters: 5200,
          distanceText: '5.2 km',
          durationSeconds: 900,
          durationText: '15 mins',
        }),
    ),
  };

  const moduleFixture: TestingModule = await Test.createTestingModule({
    imports: [AppModule],
  })
    .overrideProvider(PrismaService)
    .useValue(prismaMock)
    .overrideProvider(StorageService)
    .useValue(storageMock)
    .overrideProvider(MapsService)
    .useValue(mapsMock)
    .compile();

  const app = moduleFixture.createNestApplication<INestApplication<App>>();
  setupApp(app);
  await app.init();

  return {
    app,
    stores,
    buckets,
    promoteToAdmin: (userId: string) => {
      const user = stores.users.get(userId);
      if (user) {
        user.role = Role.ADMIN;
      }
    },
    close: async () => {
      await app.close();
    },
  };
}

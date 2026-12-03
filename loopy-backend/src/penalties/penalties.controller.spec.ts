import {
  CanActivate,
  ExecutionContext,
  ForbiddenException,
  INestApplication,
  UnauthorizedException,
} from '@nestjs/common';
import { APP_GUARD } from '@nestjs/core';
import { Test, TestingModule } from '@nestjs/testing';
import request from 'supertest';
import { App } from 'supertest/types';
import { RentalStatus } from '../common/enums/domain.enum.js';
import { Role } from '../common/enums/role.enum.js';
import { setupApp } from '../common/setup-app.js';
import { PaymentResponseDto } from '../payments/dto/payment-response.dto.js';
import { RentalPenaltySummaryDto } from './dto/penalty.dto.js';
import { PenaltiesController } from './penalties.controller.js';
import { PenaltiesService } from './penalties.service.js';

class TestAuthGuard implements CanActivate {
  canActivate(context: ExecutionContext): boolean {
    const req = context.switchToHttp().getRequest<{ user?: unknown }>();
    if (!req.user) {
      throw new UnauthorizedException();
    }
    return true;
  }
}

describe('PenaltiesController (HTTP)', () => {
  let app: INestApplication<App>;
  let service: {
    getForRental: ReturnType<typeof vi.fn>;
    payPenalty: ReturnType<typeof vi.fn>;
  };

  const rentalId = '11111111-1111-4111-8111-111111111111';
  const renterId = '22222222-2222-4222-8222-222222222222';
  const outsiderId = '33333333-3333-4333-8333-333333333333';
  const penaltyId = '44444444-4444-4444-8444-444444444444';

  beforeEach(async () => {
    service = {
      getForRental: vi.fn(),
      payPenalty: vi.fn(),
    };

    const module: TestingModule = await Test.createTestingModule({
      controllers: [PenaltiesController],
      providers: [
        { provide: PenaltiesService, useValue: service },
        { provide: APP_GUARD, useClass: TestAuthGuard },
      ],
    }).compile();

    app = module.createNestApplication();
    app.use(
      (
        req: {
          headers: Record<string, string | undefined>;
          user?: { userId: string; email: string; role: Role };
        },
        _res: unknown,
        next: () => void,
      ) => {
        const testUserId = req.headers['x-test-user-id'];
        if (testUserId) {
          req.user = {
            userId: testUserId,
            email: `${testUserId}@example.com`,
            role: Role.USER,
          };
        }
        next();
      },
    );
    setupApp(app);
    await app.init();
  });

  afterEach(async () => {
    await app.close();
  });

  it('GET /api/v1/rentals/:rentalId/penalty enforces 401, 400 UUID, 403 outsider, and 200 participant', async () => {
    await request(app.getHttpServer())
      .get(`/api/v1/rentals/${rentalId}/penalty`)
      .expect(401);

    await request(app.getHttpServer())
      .get('/api/v1/rentals/not-a-uuid/penalty')
      .set('x-test-user-id', renterId)
      .expect(400);

    service.getForRental.mockRejectedValueOnce(
      new ForbiddenException('Forbidden'),
    );
    await request(app.getHttpServer())
      .get(`/api/v1/rentals/${rentalId}/penalty`)
      .set('x-test-user-id', outsiderId)
      .expect(403);

    service.getForRental.mockResolvedValueOnce(
      new RentalPenaltySummaryDto({
        rentalId,
        rentalStatus: RentalStatus.OVERDUE,
        isCurrentlyOverdue: true,
        estimatedLateHours: 3,
        estimatedPenaltyAmount: 15000,
        totalUnpaidAmount: 15000,
        penalties: [],
      }),
    );

    const res = await request(app.getHttpServer())
      .get(`/api/v1/rentals/${rentalId}/penalty`)
      .set('x-test-user-id', renterId)
      .expect(200);

    expect(res.body.rentalId).toBe(rentalId);
    expect(res.body.totalUnpaidAmount).toBe(15000);
  });

  it('POST /api/v1/rentals/:rentalId/penalty/payment returns 400 on missing fields and 201 on valid proof', async () => {
    await request(app.getHttpServer())
      .post(`/api/v1/rentals/${rentalId}/penalty/payment`)
      .set('x-test-user-id', renterId)
      .send({ paymentMethod: 'QRIS' })
      .expect(400);

    await request(app.getHttpServer())
      .post(`/api/v1/rentals/${rentalId}/penalty/payment`)
      .set('x-test-user-id', renterId)
      .send({ proofUrl: `payments/${renterId}/proof.png` })
      .expect(400);

    service.payPenalty.mockResolvedValueOnce(
      new PaymentResponseDto({
        paymentId: '55555555-5555-4555-8555-555555555555',
        penaltyId,
        paymentMethod: 'QRIS',
        paymentAmount: 15000,
        paymentStatus: 'PENDING_VERIFICATION',
        proofUrl: `payments/${renterId}/proof.png`,
      }),
    );

    const res = await request(app.getHttpServer())
      .post(`/api/v1/rentals/${rentalId}/penalty/payment`)
      .set('x-test-user-id', renterId)
      .send({
        penaltyId,
        paymentMethod: 'QRIS',
        proofUrl: `payments/${renterId}/proof.png`,
      })
      .expect(201);

    expect(service.payPenalty).toHaveBeenCalledWith(rentalId, renterId, {
      penaltyId,
      paymentMethod: 'QRIS',
      proofUrl: `payments/${renterId}/proof.png`,
    });
    expect(res.body.penaltyId).toBe(penaltyId);
  });
});

import { Module } from '@nestjs/common';
import { PaymentsExpirationService } from './payments-expiration.service.js';
import { PaymentsController } from './payments.controller.js';
import { PaymentsService } from './payments.service.js';

@Module({
  controllers: [PaymentsController],
  providers: [PaymentsService, PaymentsExpirationService],
  exports: [PaymentsService, PaymentsExpirationService],
})
export class PaymentsModule {}

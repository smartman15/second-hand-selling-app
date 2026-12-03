import { Module } from '@nestjs/common';
import { PaymentsModule } from '../payments/payments.module.js';
import { PenaltiesController } from './penalties.controller.js';
import { PenaltiesService } from './penalties.service.js';

@Module({
  imports: [PaymentsModule],
  controllers: [PenaltiesController],
  providers: [PenaltiesService],
  exports: [PenaltiesService],
})
export class PenaltiesModule {}

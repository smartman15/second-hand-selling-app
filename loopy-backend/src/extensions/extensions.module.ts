import { Module } from '@nestjs/common';
import { PaymentsModule } from '../payments/payments.module.js';
import { RentalsModule } from '../rentals/rentals.module.js';
import { ExtensionsController } from './extensions.controller.js';
import { ExtensionsService } from './extensions.service.js';

@Module({
  imports: [RentalsModule, PaymentsModule],
  controllers: [ExtensionsController],
  providers: [ExtensionsService],
  exports: [ExtensionsService],
})
export class ExtensionsModule {}

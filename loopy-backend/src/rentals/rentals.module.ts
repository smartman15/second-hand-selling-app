import { Module } from '@nestjs/common';
import { AddressesModule } from '../addresses/addresses.module.js';
import {
  ItemAvailabilityController,
  RentalsController,
} from './rentals.controller.js';
import { RentalsService } from './rentals.service.js';

@Module({
  imports: [AddressesModule],
  controllers: [ItemAvailabilityController, RentalsController],
  providers: [RentalsService],
  exports: [RentalsService],
})
export class RentalsModule {}

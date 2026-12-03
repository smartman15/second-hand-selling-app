import { forwardRef, Module } from '@nestjs/common';
import { AddressesModule } from '../addresses/addresses.module.js';
import { MapsController } from './maps.controller.js';
import { MapsService } from './maps.service.js';

@Module({
  imports: [forwardRef(() => AddressesModule)],
  controllers: [MapsController],
  providers: [MapsService],
  exports: [MapsService],
})
export class MapsModule {}

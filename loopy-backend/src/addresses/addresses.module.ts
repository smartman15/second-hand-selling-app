import { forwardRef, Module } from '@nestjs/common';
import { MapsModule } from '../maps/maps.module.js';
import { AddressesController } from './addresses.controller.js';
import { AddressesService } from './addresses.service.js';

@Module({
  imports: [forwardRef(() => MapsModule)],
  controllers: [AddressesController],
  providers: [AddressesService],
  exports: [AddressesService],
})
export class AddressesModule {}

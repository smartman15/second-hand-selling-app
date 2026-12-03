import { Module } from '@nestjs/common';
import { ItemsController, UserItemsController } from './items.controller.js';
import { ItemsService } from './items.service.js';

@Module({
  controllers: [ItemsController, UserItemsController],
  providers: [ItemsService],
  exports: [ItemsService],
})
export class ItemsModule {}

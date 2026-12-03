import {
  Body,
  Controller,
  Get,
  Param,
  ParseUUIDPipe,
  Post,
} from '@nestjs/common';
import { CurrentUser } from '../common/decorators/current-user.decorator.js';
import type { AuthenticatedUser } from '../common/interfaces/authenticated-user.interface.js';
import { CreateShipmentDto } from './dto/create-shipment.dto.js';
import { ShipmentResponseDto } from './dto/shipment-response.dto.js';
import { ShipmentsService } from './shipments.service.js';

@Controller()
export class ShipmentsController {
  constructor(private readonly shipmentsService: ShipmentsService) {}

  @Get('shipments/:shipmentId')
  findOne(
    @CurrentUser() user: AuthenticatedUser,
    @Param('shipmentId', new ParseUUIDPipe({ version: '4' }))
    shipmentId: string,
  ): Promise<ShipmentResponseDto> {
    return this.shipmentsService.findOneForUser(shipmentId, user);
  }

  @Get('users/me/shipments')
  findMine(
    @CurrentUser() user: AuthenticatedUser,
  ): Promise<ShipmentResponseDto[]> {
    return this.shipmentsService.findForUser(user.userId);
  }

  @Post('orders/:orderId/ship')
  shipOrder(
    @CurrentUser() user: AuthenticatedUser,
    @Param('orderId', new ParseUUIDPipe({ version: '4' })) orderId: string,
    @Body() dto: CreateShipmentDto,
  ): Promise<ShipmentResponseDto> {
    return this.shipmentsService.shipOrder(orderId, user.userId, dto);
  }

  @Post('orders/:orderId/confirm-received')
  confirmOrderReceived(
    @CurrentUser() user: AuthenticatedUser,
    @Param('orderId', new ParseUUIDPipe({ version: '4' })) orderId: string,
  ): Promise<ShipmentResponseDto> {
    return this.shipmentsService.confirmOrderReceived(orderId, user.userId);
  }

  @Post('rentals/:rentalId/ship')
  shipRental(
    @CurrentUser() user: AuthenticatedUser,
    @Param('rentalId', new ParseUUIDPipe({ version: '4' })) rentalId: string,
    @Body() dto: CreateShipmentDto,
  ): Promise<ShipmentResponseDto> {
    return this.shipmentsService.shipRental(rentalId, user.userId, dto);
  }

  @Post('rentals/:rentalId/confirm-received')
  confirmRentalReceived(
    @CurrentUser() user: AuthenticatedUser,
    @Param('rentalId', new ParseUUIDPipe({ version: '4' })) rentalId: string,
  ): Promise<ShipmentResponseDto> {
    return this.shipmentsService.confirmRentalReceived(rentalId, user.userId);
  }

  @Post('rentals/:rentalId/return-shipment')
  createReturnShipment(
    @CurrentUser() user: AuthenticatedUser,
    @Param('rentalId', new ParseUUIDPipe({ version: '4' })) rentalId: string,
    @Body() dto: CreateShipmentDto,
  ): Promise<ShipmentResponseDto> {
    return this.shipmentsService.createReturnShipment(
      rentalId,
      user.userId,
      dto,
    );
  }

  @Post('rentals/:rentalId/confirm-return')
  confirmReturn(
    @CurrentUser() user: AuthenticatedUser,
    @Param('rentalId', new ParseUUIDPipe({ version: '4' })) rentalId: string,
  ): Promise<ShipmentResponseDto> {
    return this.shipmentsService.confirmRentalReturn(rentalId, user.userId);
  }
}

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
import { PaymentResponseDto } from '../payments/dto/payment-response.dto.js';
import { PayPenaltyDto, RentalPenaltySummaryDto } from './dto/penalty.dto.js';
import { PenaltiesService } from './penalties.service.js';

@Controller('rentals/:rentalId/penalty')
export class PenaltiesController {
  constructor(private readonly penaltiesService: PenaltiesService) {}

  @Get()
  getForRental(
    @CurrentUser() user: AuthenticatedUser,
    @Param('rentalId', new ParseUUIDPipe({ version: '4' })) rentalId: string,
  ): Promise<RentalPenaltySummaryDto> {
    return this.penaltiesService.getForRental(rentalId, user);
  }

  @Post('payment')
  payPenalty(
    @CurrentUser() user: AuthenticatedUser,
    @Param('rentalId', new ParseUUIDPipe({ version: '4' })) rentalId: string,
    @Body() dto: PayPenaltyDto,
  ): Promise<PaymentResponseDto> {
    return this.penaltiesService.payPenalty(rentalId, user.userId, dto);
  }
}

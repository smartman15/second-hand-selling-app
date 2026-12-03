import {
  Body,
  Controller,
  Get,
  Param,
  ParseUUIDPipe,
  Patch,
  Post,
} from '@nestjs/common';
import { CurrentUser } from '../common/decorators/current-user.decorator.js';
import type { AuthenticatedUser } from '../common/interfaces/authenticated-user.interface.js';
import { PaymentResponseDto } from '../payments/dto/payment-response.dto.js';
import { ExtensionResponseDto } from './dto/extension-response.dto.js';
import {
  CreateExtensionDto,
  DecideExtensionDto,
  PayExtensionDto,
} from './dto/extension.dto.js';
import { ExtensionsService } from './extensions.service.js';

@Controller()
export class ExtensionsController {
  constructor(private readonly extensionsService: ExtensionsService) {}

  @Post('rentals/:rentalId/extensions')
  requestExtension(
    @CurrentUser() user: AuthenticatedUser,
    @Param('rentalId', new ParseUUIDPipe({ version: '4' })) rentalId: string,
    @Body() dto: CreateExtensionDto,
  ): Promise<ExtensionResponseDto> {
    return this.extensionsService.requestExtension(rentalId, user.userId, dto);
  }

  @Get('rentals/:rentalId/extensions')
  findForRental(
    @CurrentUser() user: AuthenticatedUser,
    @Param('rentalId', new ParseUUIDPipe({ version: '4' })) rentalId: string,
  ): Promise<ExtensionResponseDto[]> {
    return this.extensionsService.findForRental(rentalId, user);
  }

  @Patch('extensions/:extensionId/decision')
  decide(
    @CurrentUser() user: AuthenticatedUser,
    @Param('extensionId', new ParseUUIDPipe({ version: '4' }))
    extensionId: string,
    @Body() dto: DecideExtensionDto,
  ): Promise<ExtensionResponseDto> {
    return this.extensionsService.decide(extensionId, user.userId, dto);
  }

  @Patch('extensions/:extensionId/cancel')
  cancel(
    @CurrentUser() user: AuthenticatedUser,
    @Param('extensionId', new ParseUUIDPipe({ version: '4' }))
    extensionId: string,
  ): Promise<ExtensionResponseDto> {
    return this.extensionsService.cancel(extensionId, user.userId);
  }

  @Post('extensions/:extensionId/payment')
  payExtension(
    @CurrentUser() user: AuthenticatedUser,
    @Param('extensionId', new ParseUUIDPipe({ version: '4' }))
    extensionId: string,
    @Body() dto: PayExtensionDto,
  ): Promise<PaymentResponseDto> {
    return this.extensionsService.payExtension(extensionId, user.userId, dto);
  }
}

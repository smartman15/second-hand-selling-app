import {
  Body,
  Controller,
  Get,
  Param,
  ParseUUIDPipe,
  Patch,
  Post,
} from '@nestjs/common';
import { IsObject, ValidateIf } from 'class-validator';
import { CurrentUser } from '../common/decorators/current-user.decorator.js';
import { Roles } from '../common/decorators/roles.decorator.js';
import { Role } from '../common/enums/role.enum.js';
import type { AuthenticatedUser } from '../common/interfaces/authenticated-user.interface.js';
import { CreateRefundDto, RefundResponseDto } from './dto/refund.dto.js';
import { RefundsService } from './refunds.service.js';

class FailRefundDto {
  @ValidateIf((_obj, value) => value !== undefined)
  @IsObject()
  refundDetails?: Record<string, unknown>;
}

@Controller('refunds')
export class RefundsController {
  constructor(private readonly refundsService: RefundsService) {}

  @Roles(Role.ADMIN)
  @Post()
  create(@Body() dto: CreateRefundDto): Promise<RefundResponseDto> {
    return this.refundsService.create(dto);
  }

  @Roles(Role.ADMIN)
  @Patch(':refundId/complete')
  complete(
    @Param('refundId', new ParseUUIDPipe({ version: '4' })) refundId: string,
  ): Promise<RefundResponseDto> {
    return this.refundsService.complete(refundId);
  }

  @Roles(Role.ADMIN)
  @Patch(':refundId/fail')
  markFailed(
    @Param('refundId', new ParseUUIDPipe({ version: '4' })) refundId: string,
    @Body() dto: FailRefundDto,
  ): Promise<RefundResponseDto> {
    return this.refundsService.markFailed(refundId, dto.refundDetails);
  }

  @Get(':refundId')
  findOne(
    @CurrentUser() user: AuthenticatedUser,
    @Param('refundId', new ParseUUIDPipe({ version: '4' })) refundId: string,
  ): Promise<RefundResponseDto> {
    return this.refundsService.findOneForUser(refundId, user);
  }
}

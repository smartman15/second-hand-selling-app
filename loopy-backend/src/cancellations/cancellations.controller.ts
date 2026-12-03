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
import { Roles } from '../common/decorators/roles.decorator.js';
import { Role } from '../common/enums/role.enum.js';
import type { AuthenticatedUser } from '../common/interfaces/authenticated-user.interface.js';
import { CancellationsService } from './cancellations.service.js';
import {
  CancellationResponseDto,
  CreateCancellationDto,
  DecideCancellationDto,
} from './dto/cancellation.dto.js';

@Controller('cancellations')
export class CancellationsController {
  constructor(private readonly cancellationsService: CancellationsService) {}

  @Post()
  create(
    @CurrentUser() user: AuthenticatedUser,
    @Body() dto: CreateCancellationDto,
  ): Promise<CancellationResponseDto> {
    return this.cancellationsService.create(user.userId, dto);
  }

  @Get('me')
  findMine(
    @CurrentUser() user: AuthenticatedUser,
  ): Promise<CancellationResponseDto[]> {
    return this.cancellationsService.findForUser(user.userId);
  }

  @Get(':cancellationId')
  findOne(
    @CurrentUser() user: AuthenticatedUser,
    @Param('cancellationId', new ParseUUIDPipe({ version: '4' }))
    cancellationId: string,
  ): Promise<CancellationResponseDto> {
    return this.cancellationsService.findOneForUser(cancellationId, user);
  }

  @Roles(Role.ADMIN)
  @Patch(':cancellationId/decision')
  decide(
    @Param('cancellationId', new ParseUUIDPipe({ version: '4' }))
    cancellationId: string,
    @Body() dto: DecideCancellationDto,
  ): Promise<CancellationResponseDto> {
    return this.cancellationsService.decide(cancellationId, dto);
  }
}

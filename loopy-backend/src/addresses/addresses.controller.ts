import {
  Body,
  Controller,
  Delete,
  Get,
  HttpCode,
  HttpStatus,
  Param,
  ParseUUIDPipe,
  Patch,
  Post,
} from '@nestjs/common';
import { CurrentUser } from '../common/decorators/current-user.decorator.js';
import type { AuthenticatedUser } from '../common/interfaces/authenticated-user.interface.js';
import { AddressesService } from './addresses.service.js';
import { AddressResponseDto } from './dto/address-response.dto.js';
import { CreateAddressDto } from './dto/create-address.dto.js';
import { UpdateAddressDto } from './dto/update-address.dto.js';

@Controller('users/me/addresses')
export class AddressesController {
  constructor(private readonly addressesService: AddressesService) {}

  @Get()
  findAll(@CurrentUser() user: AuthenticatedUser): Promise<AddressResponseDto[]> {
    return this.addressesService.findAllForUser(user.userId);
  }

  @Get(':addressId')
  findOne(
    @CurrentUser() user: AuthenticatedUser,
    @Param('addressId', new ParseUUIDPipe({ version: '4' })) addressId: string,
  ): Promise<AddressResponseDto> {
    return this.addressesService.findOneForUser(user.userId, addressId);
  }

  @Post()
  create(
    @CurrentUser() user: AuthenticatedUser,
    @Body() dto: CreateAddressDto,
  ): Promise<AddressResponseDto> {
    return this.addressesService.createForUser(user.userId, dto);
  }

  @Patch(':addressId')
  update(
    @CurrentUser() user: AuthenticatedUser,
    @Param('addressId', new ParseUUIDPipe({ version: '4' })) addressId: string,
    @Body() dto: UpdateAddressDto,
  ): Promise<AddressResponseDto> {
    return this.addressesService.updateForUser(user.userId, addressId, dto);
  }

  @Patch(':addressId/default')
  setDefault(
    @CurrentUser() user: AuthenticatedUser,
    @Param('addressId', new ParseUUIDPipe({ version: '4' })) addressId: string,
  ): Promise<AddressResponseDto> {
    return this.addressesService.setDefaultForUser(user.userId, addressId);
  }

  @Delete(':addressId')
  @HttpCode(HttpStatus.NO_CONTENT)
  remove(
    @CurrentUser() user: AuthenticatedUser,
    @Param('addressId', new ParseUUIDPipe({ version: '4' })) addressId: string,
  ): Promise<void> {
    return this.addressesService.removeForUser(user.userId, addressId);
  }
}

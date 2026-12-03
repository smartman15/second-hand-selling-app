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
  Put,
  Query,
} from '@nestjs/common';
import { CurrentUser } from '../common/decorators/current-user.decorator.js';
import { Public } from '../common/decorators/public.decorator.js';
import type { AuthenticatedUser } from '../common/interfaces/authenticated-user.interface.js';
import { AddItemImageDto } from './dto/add-item-image.dto.js';
import {
  CreateItemDto,
  ItemSpecificationInputDto,
} from './dto/create-item.dto.js';
import {
  ItemImageResponseDto,
  ItemResponseDto,
  PaginatedItemsResponseDto,
  SpecificationResponseDto,
} from './dto/item-response.dto.js';
import {
  RequestUploadUrlDto,
  SignedUploadUrlResponseDto,
} from '../storage/dto/storage.dto.js';
import { QueryItemsDto } from './dto/query-items.dto.js';
import { UpdateItemStatusDto } from './dto/update-item-status.dto.js';
import { UpdateItemDto } from './dto/update-item.dto.js';
import { ItemsService } from './items.service.js';

@Controller('items')
export class ItemsController {
  constructor(private readonly itemsService: ItemsService) {}

  @Public()
  @Get()
  findMarketplace(
    @Query() query: QueryItemsDto,
  ): Promise<PaginatedItemsResponseDto> {
    return this.itemsService.findMarketplace(query);
  }

  @Public()
  @Get('search')
  searchMarketplace(
    @Query() query: QueryItemsDto,
  ): Promise<PaginatedItemsResponseDto> {
    return this.itemsService.findMarketplace(query);
  }

  @Get('me')
  findMine(@CurrentUser() user: AuthenticatedUser): Promise<ItemResponseDto[]> {
    return this.itemsService.findOwnedByUser(user.userId);
  }

  @Public()
  @Get(':itemId')
  findOne(
    @Param('itemId', new ParseUUIDPipe({ version: '4' })) itemId: string,
  ): Promise<ItemResponseDto> {
    return this.itemsService.findOnePublic(itemId);
  }

  @Post()
  create(
    @CurrentUser() user: AuthenticatedUser,
    @Body() dto: CreateItemDto,
  ): Promise<ItemResponseDto> {
    return this.itemsService.create(user.userId, dto);
  }

  @Put(':itemId')
  replace(
    @CurrentUser() user: AuthenticatedUser,
    @Param('itemId', new ParseUUIDPipe({ version: '4' })) itemId: string,
    @Body() dto: UpdateItemDto,
  ): Promise<ItemResponseDto> {
    return this.itemsService.update(user.userId, itemId, dto);
  }

  @Patch(':itemId')
  update(
    @CurrentUser() user: AuthenticatedUser,
    @Param('itemId', new ParseUUIDPipe({ version: '4' })) itemId: string,
    @Body() dto: UpdateItemDto,
  ): Promise<ItemResponseDto> {
    return this.itemsService.update(user.userId, itemId, dto);
  }

  @Patch(':itemId/status')
  updateStatus(
    @CurrentUser() user: AuthenticatedUser,
    @Param('itemId', new ParseUUIDPipe({ version: '4' })) itemId: string,
    @Body() dto: UpdateItemStatusDto,
  ): Promise<ItemResponseDto> {
    return this.itemsService.updateStatus(user.userId, itemId, dto);
  }

  @Delete(':itemId')
  @HttpCode(HttpStatus.NO_CONTENT)
  remove(
    @CurrentUser() user: AuthenticatedUser,
    @Param('itemId', new ParseUUIDPipe({ version: '4' })) itemId: string,
  ): Promise<void> {
    return this.itemsService.deactivate(user.userId, itemId);
  }

  @Post(':itemId/images/upload-url')
  requestImageUploadUrl(
    @CurrentUser() user: AuthenticatedUser,
    @Param('itemId', new ParseUUIDPipe({ version: '4' })) itemId: string,
    @Body() dto: RequestUploadUrlDto,
  ): Promise<SignedUploadUrlResponseDto> {
    return this.itemsService.requestImageUploadUrl(user.userId, itemId, dto);
  }

  @Post(':itemId/images')
  addImage(
    @CurrentUser() user: AuthenticatedUser,
    @Param('itemId', new ParseUUIDPipe({ version: '4' })) itemId: string,
    @Body() dto: AddItemImageDto,
  ): Promise<ItemImageResponseDto> {
    return this.itemsService.addImage(user.userId, itemId, dto);
  }

  @Delete(':itemId/images/:imageId')
  @HttpCode(HttpStatus.NO_CONTENT)
  removeImage(
    @CurrentUser() user: AuthenticatedUser,
    @Param('itemId', new ParseUUIDPipe({ version: '4' })) itemId: string,
    @Param('imageId', new ParseUUIDPipe({ version: '4' })) imageId: string,
  ): Promise<void> {
    return this.itemsService.removeImage(user.userId, itemId, imageId);
  }

  @Post(':itemId/specifications')
  addSpecification(
    @CurrentUser() user: AuthenticatedUser,
    @Param('itemId', new ParseUUIDPipe({ version: '4' })) itemId: string,
    @Body() dto: ItemSpecificationInputDto,
  ): Promise<SpecificationResponseDto> {
    return this.itemsService.addSpecification(user.userId, itemId, dto);
  }

  @Delete(':itemId/specifications/:specId')
  @HttpCode(HttpStatus.NO_CONTENT)
  removeSpecification(
    @CurrentUser() user: AuthenticatedUser,
    @Param('itemId', new ParseUUIDPipe({ version: '4' })) itemId: string,
    @Param('specId', new ParseUUIDPipe({ version: '4' })) specId: string,
  ): Promise<void> {
    return this.itemsService.removeSpecification(user.userId, itemId, specId);
  }
}

@Controller('users/me/items')
export class UserItemsController {
  constructor(private readonly itemsService: ItemsService) {}

  @Get()
  findMyItems(
    @CurrentUser() user: AuthenticatedUser,
  ): Promise<ItemResponseDto[]> {
    return this.itemsService.findOwnedByUser(user.userId);
  }
}

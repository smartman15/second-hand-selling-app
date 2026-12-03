import {
  Body,
  Controller,
  Get,
  Param,
  ParseUUIDPipe,
  Post,
} from '@nestjs/common';
import { CurrentUser } from '../common/decorators/current-user.decorator.js';
import { Public } from '../common/decorators/public.decorator.js';
import type { AuthenticatedUser } from '../common/interfaces/authenticated-user.interface.js';
import {
  CreateReviewDto,
  ItemReviewsSummaryDto,
  ReviewResponseDto,
} from './dto/review.dto.js';
import { ReviewsService } from './reviews.service.js';

@Controller()
export class ReviewsController {
  constructor(private readonly reviewsService: ReviewsService) {}

  @Post('reviews')
  create(
    @CurrentUser() user: AuthenticatedUser,
    @Body() dto: CreateReviewDto,
  ): Promise<ReviewResponseDto> {
    return this.reviewsService.create(user.userId, dto);
  }

  @Public()
  @Get('items/:itemId/reviews')
  findForItem(
    @Param('itemId', new ParseUUIDPipe({ version: '4' })) itemId: string,
  ): Promise<ItemReviewsSummaryDto> {
    return this.reviewsService.findForItem(itemId);
  }

  @Get('users/me/reviews')
  findMine(
    @CurrentUser() user: AuthenticatedUser,
  ): Promise<ReviewResponseDto[]> {
    return this.reviewsService.findForUser(user.userId);
  }
}

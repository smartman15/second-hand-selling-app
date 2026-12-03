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
import {
  MeetupProposalResponseDto,
  ProposeMeetupDto,
} from '../meetup/dto/meetup.dto.js';
import { MeetupService } from '../meetup/meetup.service.js';
import { CreateOrderDto } from './dto/create-order.dto.js';
import { OrderResponseDto } from './dto/order-response.dto.js';
import { OrdersService } from './orders.service.js';

@Controller('orders')
export class OrdersController {
  constructor(
    private readonly ordersService: OrdersService,
    private readonly meetupService: MeetupService,
  ) {}

  @Post()
  create(
    @CurrentUser() user: AuthenticatedUser,
    @Body() dto: CreateOrderDto,
  ): Promise<OrderResponseDto> {
    return this.ordersService.create(user.userId, dto);
  }

  @Get('me')
  findMine(
    @CurrentUser() user: AuthenticatedUser,
  ): Promise<OrderResponseDto[]> {
    return this.ordersService.findForBuyer(user.userId);
  }

  @Get('incoming')
  findIncoming(
    @CurrentUser() user: AuthenticatedUser,
  ): Promise<OrderResponseDto[]> {
    return this.ordersService.findIncomingForOwner(user.userId);
  }

  @Get(':orderId')
  findOne(
    @CurrentUser() user: AuthenticatedUser,
    @Param('orderId', new ParseUUIDPipe({ version: '4' })) orderId: string,
  ): Promise<OrderResponseDto> {
    return this.ordersService.findOneForUser(orderId, user);
  }

  @Get(':orderId/meetup/proposals')
  listMeetupProposals(
    @CurrentUser() user: AuthenticatedUser,
    @Param('orderId', new ParseUUIDPipe({ version: '4' })) orderId: string,
  ): Promise<MeetupProposalResponseDto[]> {
    return this.meetupService.listProposals('order', orderId, user);
  }

  @Post(':orderId/meetup/proposals')
  proposeMeetup(
    @CurrentUser() user: AuthenticatedUser,
    @Param('orderId', new ParseUUIDPipe({ version: '4' })) orderId: string,
    @Body() dto: ProposeMeetupDto,
  ): Promise<MeetupProposalResponseDto> {
    return this.meetupService.propose('order', orderId, user.userId, dto);
  }

  @Patch(':orderId/meetup/proposals/:proposalId/approve')
  approveMeetup(
    @CurrentUser() user: AuthenticatedUser,
    @Param('orderId', new ParseUUIDPipe({ version: '4' })) orderId: string,
    @Param('proposalId', new ParseUUIDPipe({ version: '4' }))
    proposalId: string,
  ): Promise<MeetupProposalResponseDto> {
    return this.meetupService.approve(
      'order',
      orderId,
      proposalId,
      user.userId,
    );
  }

  @Patch(':orderId/meetup/proposals/:proposalId/reject')
  rejectMeetup(
    @CurrentUser() user: AuthenticatedUser,
    @Param('orderId', new ParseUUIDPipe({ version: '4' })) orderId: string,
    @Param('proposalId', new ParseUUIDPipe({ version: '4' }))
    proposalId: string,
  ): Promise<MeetupProposalResponseDto> {
    return this.meetupService.reject('order', orderId, proposalId, user.userId);
  }
}

import {
  Body,
  Controller,
  Get,
  Param,
  ParseUUIDPipe,
  Patch,
  Post,
  Query,
} from '@nestjs/common';
import { CurrentUser } from '../common/decorators/current-user.decorator.js';
import { Public } from '../common/decorators/public.decorator.js';
import type { AuthenticatedUser } from '../common/interfaces/authenticated-user.interface.js';
import {
  MeetupProposalResponseDto,
  ProposeMeetupDto,
} from '../meetup/dto/meetup.dto.js';
import { MeetupService } from '../meetup/meetup.service.js';
import { CheckRentalAvailabilityDto } from './dto/check-availability.dto.js';
import { CreateRentalDto } from './dto/create-rental.dto.js';
import {
  RentalAvailabilityResponseDto,
  RentalResponseDto,
} from './dto/rental-response.dto.js';
import { RentalsService } from './rentals.service.js';

@Controller('items/:itemId/availability')
export class ItemAvailabilityController {
  constructor(private readonly rentalsService: RentalsService) {}

  @Public()
  @Get()
  checkAvailability(
    @Param('itemId', new ParseUUIDPipe({ version: '4' })) itemId: string,
    @Query() query: CheckRentalAvailabilityDto,
  ): Promise<RentalAvailabilityResponseDto> {
    return this.rentalsService.checkAvailability(itemId, query);
  }
}

@Controller('rentals')
export class RentalsController {
  constructor(
    private readonly rentalsService: RentalsService,
    private readonly meetupService: MeetupService,
  ) {}

  @Post()
  create(
    @CurrentUser() user: AuthenticatedUser,
    @Body() dto: CreateRentalDto,
  ): Promise<RentalResponseDto> {
    return this.rentalsService.create(user.userId, dto);
  }

  @Get('me')
  findMine(
    @CurrentUser() user: AuthenticatedUser,
  ): Promise<RentalResponseDto[]> {
    return this.rentalsService.findForRenter(user.userId);
  }

  @Get('incoming')
  findIncoming(
    @CurrentUser() user: AuthenticatedUser,
  ): Promise<RentalResponseDto[]> {
    return this.rentalsService.findIncomingForOwner(user.userId);
  }

  @Get(':rentalId')
  findOne(
    @CurrentUser() user: AuthenticatedUser,
    @Param('rentalId', new ParseUUIDPipe({ version: '4' })) rentalId: string,
  ): Promise<RentalResponseDto> {
    return this.rentalsService.findOneForUser(rentalId, user);
  }

  @Get(':rentalId/meetup/proposals')
  listMeetupProposals(
    @CurrentUser() user: AuthenticatedUser,
    @Param('rentalId', new ParseUUIDPipe({ version: '4' })) rentalId: string,
  ): Promise<MeetupProposalResponseDto[]> {
    return this.meetupService.listProposals('rental', rentalId, user);
  }

  @Post(':rentalId/meetup/proposals')
  proposeMeetup(
    @CurrentUser() user: AuthenticatedUser,
    @Param('rentalId', new ParseUUIDPipe({ version: '4' })) rentalId: string,
    @Body() dto: ProposeMeetupDto,
  ): Promise<MeetupProposalResponseDto> {
    return this.meetupService.propose('rental', rentalId, user.userId, dto);
  }

  @Patch(':rentalId/meetup/proposals/:proposalId/approve')
  approveMeetup(
    @CurrentUser() user: AuthenticatedUser,
    @Param('rentalId', new ParseUUIDPipe({ version: '4' })) rentalId: string,
    @Param('proposalId', new ParseUUIDPipe({ version: '4' }))
    proposalId: string,
  ): Promise<MeetupProposalResponseDto> {
    return this.meetupService.approve(
      'rental',
      rentalId,
      proposalId,
      user.userId,
    );
  }

  @Patch(':rentalId/meetup/proposals/:proposalId/reject')
  rejectMeetup(
    @CurrentUser() user: AuthenticatedUser,
    @Param('rentalId', new ParseUUIDPipe({ version: '4' })) rentalId: string,
    @Param('proposalId', new ParseUUIDPipe({ version: '4' }))
    proposalId: string,
  ): Promise<MeetupProposalResponseDto> {
    return this.meetupService.reject(
      'rental',
      rentalId,
      proposalId,
      user.userId,
    );
  }
}

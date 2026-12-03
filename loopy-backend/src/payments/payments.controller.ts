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
import { Roles } from '../common/decorators/roles.decorator.js';
import { Role } from '../common/enums/role.enum.js';
import type { AuthenticatedUser } from '../common/interfaces/authenticated-user.interface.js';
import {
  RequestPaymentProofUploadUrlDto,
  SignedDownloadUrlResponseDto,
  SignedUploadUrlResponseDto,
} from '../storage/dto/storage.dto.js';
import { CreatePaymentDto, RejectPaymentDto } from './dto/create-payment.dto.js';
import {
  PaymentResponseDto,
  QueryPaymentsDto,
} from './dto/payment-response.dto.js';
import { PaymentsExpirationService } from './payments-expiration.service.js';
import { PaymentsService } from './payments.service.js';

@Controller('payments')
export class PaymentsController {
  constructor(
    private readonly paymentsService: PaymentsService,
    private readonly expirationService: PaymentsExpirationService,
  ) {}

  @Post('proof-upload-url')
  requestProofUploadUrl(
    @CurrentUser() user: AuthenticatedUser,
    @Body() dto: RequestPaymentProofUploadUrlDto,
  ): Promise<SignedUploadUrlResponseDto> {
    return this.paymentsService.requestProofUploadUrl(user.userId, dto);
  }

  @Post()
  submitPayment(
    @CurrentUser() user: AuthenticatedUser,
    @Body() dto: CreatePaymentDto,
  ): Promise<PaymentResponseDto> {
    return this.paymentsService.submitPayment(user.userId, dto);
  }

  @Get('me')
  findMine(
    @CurrentUser() user: AuthenticatedUser,
  ): Promise<PaymentResponseDto[]> {
    return this.paymentsService.findForUser(user.userId);
  }

  @Roles(Role.ADMIN)
  @Get()
  findAllForAdmin(
    @Query() query: QueryPaymentsDto,
  ): Promise<PaymentResponseDto[]> {
    return this.paymentsService.findAllForAdmin(query);
  }

  @Roles(Role.ADMIN)
  @Post('expire-overdue')
  expireOverdue(): Promise<{
    cancelledOrders: number;
    cancelledRentals: number;
    overdueRentals: number;
  }> {
    return this.expirationService.expireOverdueTransactions();
  }

  @Get(':paymentId/proof-url')
  getProofDownloadUrl(
    @CurrentUser() user: AuthenticatedUser,
    @Param('paymentId', new ParseUUIDPipe({ version: '4' })) paymentId: string,
  ): Promise<SignedDownloadUrlResponseDto> {
    return this.paymentsService.getProofDownloadUrl(paymentId, user);
  }

  @Get(':paymentId')
  findOne(
    @CurrentUser() user: AuthenticatedUser,
    @Param('paymentId', new ParseUUIDPipe({ version: '4' })) paymentId: string,
  ): Promise<PaymentResponseDto> {
    return this.paymentsService.findOneForUser(paymentId, user);
  }

  @Roles(Role.ADMIN)
  @Patch(':paymentId/verify')
  verify(
    @CurrentUser() admin: AuthenticatedUser,
    @Param('paymentId', new ParseUUIDPipe({ version: '4' })) paymentId: string,
  ): Promise<PaymentResponseDto> {
    return this.paymentsService.verifyPayment(paymentId, admin.userId);
  }

  @Roles(Role.ADMIN)
  @Patch(':paymentId/reject')
  reject(
    @CurrentUser() admin: AuthenticatedUser,
    @Param('paymentId', new ParseUUIDPipe({ version: '4' })) paymentId: string,
    @Body() dto: RejectPaymentDto,
  ): Promise<PaymentResponseDto> {
    return this.paymentsService.rejectPayment(paymentId, admin.userId, dto);
  }
}

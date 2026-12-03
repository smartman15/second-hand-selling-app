import {
  ConflictException,
  ForbiddenException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import {
  MeetupProposalStatus,
  MeetupStatus,
  OrderStatus,
  RentalStatus,
} from '../common/enums/domain.enum.js';
import { Role } from '../common/enums/role.enum.js';
import type { AuthenticatedUser } from '../common/interfaces/authenticated-user.interface.js';
import { NotificationsService } from '../notifications/notifications.service.js';
import { PrismaService } from '../prisma/prisma.service.js';
import {
  MeetupProposalResponseDto,
  ProposeMeetupDto,
} from './dto/meetup.dto.js';

const PAYMENT_WINDOW_MS = 24 * 60 * 60 * 1000;

type TransactionKind = 'order' | 'rental';

const TERMINAL_TX_STATUSES: string[] = [
  OrderStatus.COMPLETED,
  OrderStatus.CANCELLED,
  OrderStatus.REFUNDED,
  RentalStatus.COMPLETED,
  RentalStatus.CANCELLED,
  RentalStatus.REFUNDED,
];

@Injectable()
export class MeetupService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly notificationsService: NotificationsService,
  ) {}

  private async lockAndLoadTransaction(
    tx: {
      $executeRaw: PrismaService['$executeRaw'];
      order: PrismaService['order'];
      rental: PrismaService['rental'];
    },
    kind: TransactionKind,
    transactionId: string,
  ): Promise<{
    buyerOrRenterId: string;
    ownerId: string;
    status: string;
    meetupStatus: string;
    meetupDeadline: Date | null;
  }> {
    if (kind === 'order') {
      await tx.$executeRaw`SELECT 1 FROM "Orders" WHERE "order_id" = ${transactionId}::uuid FOR UPDATE`;
      const order = await tx.order.findUnique({
        where: { orderId: transactionId },
        select: {
          buyerId: true,
          ownerId: true,
          orderStatus: true,
          meetupStatus: true,
          meetupDeadline: true,
        },
      });
      if (!order) {
        throw new NotFoundException('Order not found');
      }
      return {
        buyerOrRenterId: order.buyerId,
        ownerId: order.ownerId,
        status: order.orderStatus,
        meetupStatus: order.meetupStatus,
        meetupDeadline: order.meetupDeadline,
      };
    }

    await tx.$executeRaw`SELECT 1 FROM "Rentals" WHERE "rental_id" = ${transactionId}::uuid FOR UPDATE`;
    const rental = await tx.rental.findUnique({
      where: { rentalId: transactionId },
      select: {
        renterId: true,
        ownerId: true,
        rentalStatus: true,
        meetupStatus: true,
        meetupDeadline: true,
      },
    });
    if (!rental) {
      throw new NotFoundException('Rental not found');
    }
    return {
      buyerOrRenterId: rental.renterId,
      ownerId: rental.ownerId,
      status: rental.rentalStatus,
      meetupStatus: rental.meetupStatus,
      meetupDeadline: rental.meetupDeadline,
    };
  }

  private assertActiveForMeetup(
    participants: {
      status: string;
      meetupStatus: string;
      meetupDeadline: Date | null;
    },
    now: Date,
  ): void {
    if (TERMINAL_TX_STATUSES.includes(participants.status)) {
      throw new ConflictException(
        `Cannot modify meet-up location for transaction in status ${participants.status}`,
      );
    }
    if (
      participants.meetupStatus !== MeetupStatus.AGREED &&
      participants.meetupDeadline &&
      participants.meetupDeadline.getTime() < now.getTime()
    ) {
      throw new ConflictException('Meet-up agreement deadline has expired');
    }
  }

  private assertParticipant(
    userId: string,
    participants: { buyerOrRenterId: string; ownerId: string },
  ): string {
    if (
      userId !== participants.buyerOrRenterId &&
      userId !== participants.ownerId
    ) {
      throw new ForbiddenException(
        'Only transaction participants can manage meet-up location',
      );
    }
    return userId === participants.buyerOrRenterId
      ? participants.ownerId
      : participants.buyerOrRenterId;
  }

  async listProposals(
    kind: TransactionKind,
    transactionId: string,
    user: AuthenticatedUser,
  ): Promise<MeetupProposalResponseDto[]> {
    const participants = await this.prisma.$transaction((tx) =>
      this.lockAndLoadTransaction(tx, kind, transactionId),
    );
    if (
      user.role !== Role.ADMIN &&
      user.userId !== participants.buyerOrRenterId &&
      user.userId !== participants.ownerId
    ) {
      throw new ForbiddenException(
        'You do not have access to this transaction meet-up history',
      );
    }

    const proposals = await this.prisma.meetupProposal.findMany({
      where:
        kind === 'order'
          ? { orderId: transactionId }
          : { rentalId: transactionId },
      orderBy: { createdAt: 'desc' },
    });

    return proposals.map((p) => MeetupProposalResponseDto.fromEntity(p));
  }

  async propose(
    kind: TransactionKind,
    transactionId: string,
    proposerId: string,
    dto: ProposeMeetupDto,
  ): Promise<MeetupProposalResponseDto> {
    const now = new Date();
    const created = await this.prisma.$transaction(async (tx) => {
      const participants = await this.lockAndLoadTransaction(
        tx,
        kind,
        transactionId,
      );
      const otherPartyId = this.assertParticipant(proposerId, participants);
      this.assertActiveForMeetup(participants, now);
      await tx.meetupProposal.updateMany({
        where: {
          ...(kind === 'order'
            ? { orderId: transactionId }
            : { rentalId: transactionId }),
          proposalStatus: {
            in: [MeetupProposalStatus.PENDING, MeetupProposalStatus.APPROVED],
          },
        },
        data: { proposalStatus: MeetupProposalStatus.SUPERSEDED },
      });

      const proposal = await tx.meetupProposal.create({
        data: {
          ...(kind === 'order'
            ? { orderId: transactionId }
            : { rentalId: transactionId }),
          proposedBy: proposerId,
          addressValue: dto.addressValue,
          latitude: dto.latitude,
          longitude: dto.longitude,
          placeId: dto.placeId ?? null,
          notes: dto.notes ?? null,
          proposalStatus: MeetupProposalStatus.PENDING,
        },
      });

      if (kind === 'order') {
        await tx.order.update({
          where: { orderId: transactionId },
          data: {
            meetupStatus: MeetupStatus.PROPOSED,
            meetupAgreedAt: null,
          },
        });
      } else {
        await tx.rental.update({
          where: { rentalId: transactionId },
          data: {
            meetupStatus: MeetupStatus.PROPOSED,
            meetupAgreedAt: null,
          },
        });
      }

      await this.notificationsService.createForUser(
        {
          userId: otherPartyId,
          title: 'Meet-up Location Proposed',
          message: `A meet-up location was proposed: ${dto.addressValue}`,
          relatedTransactionId: transactionId,
        },
        tx,
      );

      return proposal;
    });

    return MeetupProposalResponseDto.fromEntity(created);
  }

  async approve(
    kind: TransactionKind,
    transactionId: string,
    proposalId: string,
    approverId: string,
  ): Promise<MeetupProposalResponseDto> {
    const now = new Date();
    const newPaymentDeadline = new Date(now.getTime() + PAYMENT_WINDOW_MS);

    const updated = await this.prisma.$transaction(async (tx) => {
      const participants = await this.lockAndLoadTransaction(
        tx,
        kind,
        transactionId,
      );
      this.assertParticipant(approverId, participants);
      this.assertActiveForMeetup(participants, now);
      const proposal = await tx.meetupProposal.findFirst({
        where: {
          proposalId,
          ...(kind === 'order'
            ? { orderId: transactionId }
            : { rentalId: transactionId }),
        },
      });
      if (!proposal) {
        throw new NotFoundException('Meet-up proposal not found');
      }
      if (proposal.proposedBy === approverId) {
        throw new ForbiddenException(
          'Proposer cannot approve their own meet-up proposal',
        );
      }
      if (proposal.proposalStatus !== MeetupProposalStatus.PENDING) {
        throw new ConflictException('Meet-up proposal is no longer pending');
      }

      const approved = await tx.meetupProposal.update({
        where: { proposalId },
        data: {
          proposalStatus: MeetupProposalStatus.APPROVED,
          respondedBy: approverId,
          respondedAt: now,
        },
      });

      const snapshotData = {
        shippingAddress: proposal.addressValue,
        meetupAddress: proposal.addressValue,
        meetupLatitude: proposal.latitude,
        meetupLongitude: proposal.longitude,
        meetupPlaceId: proposal.placeId,
        meetupStatus: MeetupStatus.AGREED,
        meetupAgreedAt: now,
        paymentDeadline: newPaymentDeadline,
      };

      if (kind === 'order') {
        await tx.order.update({
          where: { orderId: transactionId },
          data: snapshotData,
        });
      } else {
        await tx.rental.update({
          where: { rentalId: transactionId },
          data: snapshotData,
        });
      }

      await this.notificationsService.createForUser(
        {
          userId: proposal.proposedBy,
          title: 'Meet-up Location Agreed',
          message: `Meet-up location "${proposal.addressValue}" has been agreed. Payment can now proceed.`,
          relatedTransactionId: transactionId,
        },
        tx,
      );

      return approved;
    });

    return MeetupProposalResponseDto.fromEntity(updated);
  }

  async reject(
    kind: TransactionKind,
    transactionId: string,
    proposalId: string,
    responderId: string,
  ): Promise<MeetupProposalResponseDto> {
    const now = new Date();
    const updated = await this.prisma.$transaction(async (tx) => {
      const participants = await this.lockAndLoadTransaction(
        tx,
        kind,
        transactionId,
      );
      this.assertParticipant(responderId, participants);
      this.assertActiveForMeetup(participants, now);
      const proposal = await tx.meetupProposal.findFirst({
        where: {
          proposalId,
          ...(kind === 'order'
            ? { orderId: transactionId }
            : { rentalId: transactionId }),
        },
      });
      if (!proposal) {
        throw new NotFoundException('Meet-up proposal not found');
      }
      if (proposal.proposedBy === responderId) {
        throw new ForbiddenException(
          'Proposer cannot reject their own meet-up proposal',
        );
      }
      if (proposal.proposalStatus !== MeetupProposalStatus.PENDING) {
        throw new ConflictException('Meet-up proposal is no longer pending');
      }

      const rejected = await tx.meetupProposal.update({
        where: { proposalId },
        data: {
          proposalStatus: MeetupProposalStatus.REJECTED,
          respondedBy: responderId,
          respondedAt: now,
        },
      });

      if (kind === 'order') {
        await tx.order.update({
          where: { orderId: transactionId },
          data: {
            meetupStatus: MeetupStatus.PENDING,
            meetupAgreedAt: null,
          },
        });
      } else {
        await tx.rental.update({
          where: { rentalId: transactionId },
          data: {
            meetupStatus: MeetupStatus.PENDING,
            meetupAgreedAt: null,
          },
        });
      }

      await this.notificationsService.createForUser(
        {
          userId: proposal.proposedBy,
          title: 'Meet-up Proposal Rejected',
          message: `Your meet-up proposal "${proposal.addressValue}" was rejected. Please propose an alternative location.`,
          relatedTransactionId: transactionId,
        },
        tx,
      );

      return rejected;
    });

    return MeetupProposalResponseDto.fromEntity(updated);
  }
}

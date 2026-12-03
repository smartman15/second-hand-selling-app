import { Module } from '@nestjs/common';
import { ConfigModule } from '@nestjs/config';
import { APP_GUARD } from '@nestjs/core';
import { AddressesModule } from './addresses/addresses.module.js';
import { AppController } from './app.controller.js';
import { AppService } from './app.service.js';
import { AuthModule } from './auth/auth.module.js';
import { JwtAuthGuard } from './auth/guards/jwt-auth.guard.js';
import { CancellationsModule } from './cancellations/cancellations.module.js';
import { CategoriesModule } from './categories/categories.module.js';
import { RolesGuard } from './common/guards/roles.guard.js';
import { ExtensionsModule } from './extensions/extensions.module.js';
import { ItemsModule } from './items/items.module.js';
import { MapsModule } from './maps/maps.module.js';
import { MeetupModule } from './meetup/meetup.module.js';
import { NotificationsModule } from './notifications/notifications.module.js';
import { OrdersModule } from './orders/orders.module.js';
import { PaymentsModule } from './payments/payments.module.js';
import { PenaltiesModule } from './penalties/penalties.module.js';
import { PrismaModule } from './prisma/prisma.module.js';
import { RefundsModule } from './refunds/refunds.module.js';
import { RentalsModule } from './rentals/rentals.module.js';
import { ReviewsModule } from './reviews/reviews.module.js';
import { ShipmentsModule } from './shipments/shipments.module.js';
import { StorageModule } from './storage/storage.module.js';
import { UsersModule } from './users/users.module.js';

@Module({
  imports: [
    ConfigModule.forRoot({
      isGlobal: true,
    }),
    PrismaModule,
    StorageModule,
    NotificationsModule,
    MeetupModule,
    CategoriesModule,
    UsersModule,
    AuthModule,
    AddressesModule,
    MapsModule,
    ItemsModule,
    OrdersModule,
    RentalsModule,
    PaymentsModule,
    ShipmentsModule,
    ExtensionsModule,
    PenaltiesModule,
    CancellationsModule,
    RefundsModule,
    ReviewsModule,
  ],
  controllers: [AppController],
  providers: [
    AppService,
    { provide: APP_GUARD, useClass: JwtAuthGuard },
    { provide: APP_GUARD, useClass: RolesGuard },
  ],
})
export class AppModule {}

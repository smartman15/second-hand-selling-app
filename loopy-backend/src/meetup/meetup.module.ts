import { Global, Module } from '@nestjs/common';
import { MeetupService } from './meetup.service.js';

@Global()
@Module({
  providers: [MeetupService],
  exports: [MeetupService],
})
export class MeetupModule {}

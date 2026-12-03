import { IsDateString } from 'class-validator';

export class CheckRentalAvailabilityDto {
  @IsDateString({ strict: true })
  startDate: string;

  @IsDateString({ strict: true })
  endDate: string;
}

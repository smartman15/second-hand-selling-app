import { IsIn } from 'class-validator';
import { ItemStatus } from '../../common/enums/domain.enum.js';

export class UpdateItemStatusDto {
  @IsIn([ItemStatus.AVAILABLE, ItemStatus.INACTIVE])
  itemStatus: ItemStatus.AVAILABLE | ItemStatus.INACTIVE;
}

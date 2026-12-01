import { Exclude, Expose, Type } from 'class-transformer';
import { UserResponseDto } from '../../users/dto/user-response.dto.js';

@Exclude()
export class AuthTokensDto {
  @Expose()
  accessToken: string;

  @Expose()
  refreshToken: string;

  constructor(partial: Partial<AuthTokensDto>) {
    Object.assign(this, partial);
  }
}

@Exclude()
export class AuthResponseDto extends AuthTokensDto {
  @Expose()
  @Type(() => UserResponseDto)
  user: UserResponseDto;

  constructor(partial: Partial<AuthResponseDto>) {
    super(partial);
    Object.assign(this, partial);
  }
}

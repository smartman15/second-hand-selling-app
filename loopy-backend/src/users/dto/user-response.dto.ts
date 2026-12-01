import { Exclude, Expose } from 'class-transformer';
import { Role } from '../../common/enums/role.enum.js';

export interface UserEntityShape {
  userId: string;
  username: string;
  email: string;
  name: string;
  dateOfBirth: Date | null;
  role: string;
  createdAt: Date;
}

@Exclude()
export class UserResponseDto {
  @Expose()
  userId: string;

  @Expose()
  username: string;

  @Expose()
  email: string;

  @Expose()
  name: string;

  @Expose()
  dateOfBirth: Date | null;

  @Expose()
  role: Role;

  @Expose()
  createdAt: Date;

  constructor(partial: Partial<UserResponseDto>) {
    Object.assign(this, partial);
  }

  static fromEntity(user: UserEntityShape): UserResponseDto {
    return new UserResponseDto({
      userId: user.userId,
      username: user.username,
      email: user.email,
      name: user.name,
      dateOfBirth: user.dateOfBirth,
      role: user.role as Role,
      createdAt: user.createdAt,
    });
  }
}

@Exclude()
export class PublicUserResponseDto {
  @Expose()
  userId: string;

  @Expose()
  username: string;

  @Expose()
  name: string;

  @Expose()
  createdAt: Date;

  constructor(partial: Partial<PublicUserResponseDto>) {
    Object.assign(this, partial);
  }

  static fromEntity(user: UserEntityShape): PublicUserResponseDto {
    return new PublicUserResponseDto({
      userId: user.userId,
      username: user.username,
      name: user.name,
      createdAt: user.createdAt,
    });
  }
}

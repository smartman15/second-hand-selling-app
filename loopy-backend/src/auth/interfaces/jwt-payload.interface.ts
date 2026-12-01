import { Role } from '../../common/enums/role.enum.js';

export interface AccessJwtPayload {
  sub: string;
  username: string;
  role: Role;
  type: 'access';
}

export interface RefreshJwtPayload {
  sub: string;
  jti: string;
  type: 'refresh';
}

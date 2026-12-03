import { Role } from '../enums/role.enum.js';

export interface AuthenticatedUser {
  userId: string;
  username: string;
  email: string;
  role: Role;
}

import { AccountStatus } from './account-status.model';
import { Grade } from './grade.model';
import { Role } from './role.model';
import { Subject } from './subject.model';

// Backend: UserResponse (the password hash is never sent)
export interface User {
  id: number;
  name: string;
  accountName: string;
  email: string | null; // admin-created accounts may have none
  phoneNumber: string | null; // optional
  accountStatus: AccountStatus; // PENDING, ACTIVE or DISABLED (only students are not ACTIVE)
  statusChangedAt: string | null; // for a pending student: when they signed up
  emailNotifications: boolean; // emails about the subscriptions (Settings page)
  role: Role;
  grades: Grade[];
  subjects: Subject[];
}

// Backend: LoginRequest
export interface LoginRequest {
  accountName: string;
  password: string;
}

// Backend: AuthResponse
export interface AuthResponse {
  token: string;
  user: User;
}

// ---- public sign-up flow ----

// Step 1 (POST /auth/register/start). Public sign-up only allows STUDENT or PARENT.
export interface RegistrationStartRequest {
  name: string;
  email: string;
  role: Role;
}

// GET /auth/register/info?token=...  (what the email link page shows)
export interface RegistrationInfo {
  name: string;
  email: string;
  role: Role;
}

// Step 2 (POST /auth/register/complete)
export interface CompleteRegistrationRequest {
  token: string;
  accountName: string; // 3 to 30 characters
  password: string;
  phoneNumber?: string; // optional: digits, spaces, optional leading +
  grade?: Grade; // required for students: GRADE_7, GRADE_8 or GRADE_9
}

export interface MessageResponse {
  message: string;
}

// POST /users/invite (admin only): the invited person finishes the account from the email link
export interface InviteRequest {
  name: string;
  email: string;
  role: Role; // TEACHER or ADMIN
}

// ---- admin ----

// Backend: RegisterRequest, used by the admin endpoint POST /users
export interface RegisterRequest {
  name: string;
  accountName: string;
  password: string;
  email?: string;
  role?: Role;
  grades?: Grade[];
  subjects?: Subject[];
}

// Admin: fixes the details of an account (never the password or the role).
// The grade is for students. If the account name changes, the person has to log in again.
export interface AdminEditUserRequest {
  name: string;
  accountName: string;
  email: string | null;
  phoneNumber: string | null;
  grade: Grade | null;
}

// The person turns the emails about their subscriptions on or off (Settings page)
export interface SettingsRequest {
  emailNotifications: boolean;
}

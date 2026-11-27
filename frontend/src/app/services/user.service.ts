import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from '../config/api.config';
import { AccountStatus } from '../models/account-status.model';
import { Grade } from '../models/grade.model';
import { Role } from '../models/role.model';
import { Subject } from '../models/subject.model';
import {
  AdminEditUserRequest,
  InviteRequest,
  MessageResponse,
  RegisterRequest,
  User,
} from '../models/user.model';

// One method per endpoint of the backend UserController.
// The roles in the comments are what the backend currently enforces.
@Injectable({ providedIn: 'root' })
export class UserService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${API_URL}/users`;

  // ADMIN
  createUser(request: RegisterRequest): Observable<User> {
    return this.http.post<User>(this.baseUrl, request);
  }

  // ADMIN: invites a TEACHER or ADMIN by email; they choose their own account name and password
  inviteUser(request: InviteRequest): Observable<MessageResponse> {
    return this.http.post<MessageResponse>(`${this.baseUrl}/invite`, request);
  }

  // ADMIN: fixes the details of an account (never the password or the role)
  updateProfile(id: number, request: AdminEditUserRequest): Observable<User> {
    return this.http.put<User>(`${this.baseUrl}/${id}/profile`, request);
  }

  // ADMIN
  deleteUser(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }

  // any logged-in user
  getMe(): Observable<User> {
    return this.http.get<User>(`${this.baseUrl}/me`);
  }

  // any logged-in user: the emails about the subscriptions on or off
  updateSettings(emailNotifications: boolean): Observable<User> {
    return this.http.put<User>(`${this.baseUrl}/me/settings`, { emailNotifications });
  }

  // ADMIN. Both filters are optional, for example { role: 'STUDENT', status: 'PENDING' }.
  getAllUsers(filters: { role?: Role; status?: AccountStatus } = {}): Observable<User[]> {
    let params = new HttpParams();
    if (filters.role) {
      params = params.set('role', filters.role);
    }
    if (filters.status) {
      params = params.set('status', filters.status);
    }
    return this.http.get<User[]>(this.baseUrl, { params });
  }

  // ADMIN
  getUserById(id: number): Observable<User> {
    return this.http.get<User>(`${this.baseUrl}/${id}`);
  }

  // ADMIN
  getUsersByRole(role: Role): Observable<User[]> {
    return this.http.get<User[]>(`${this.baseUrl}/role/${role}`);
  }

  // ADMIN, TEACHER
  getStudents(): Observable<User[]> {
    return this.http.get<User[]>(`${this.baseUrl}/students`);
  }

  // any logged-in user
  getTeachers(): Observable<User[]> {
    return this.http.get<User[]>(`${this.baseUrl}/teachers`);
  }

  // ADMIN, TEACHER
  getUsersByGrade(grade: Grade): Observable<User[]> {
    return this.http.get<User[]>(`${this.baseUrl}/grade/${grade}`);
  }

  // ADMIN, TEACHER
  getUsersBySubject(subject: Subject): Observable<User[]> {
    return this.http.get<User[]>(`${this.baseUrl}/subject/${subject}`);
  }
}

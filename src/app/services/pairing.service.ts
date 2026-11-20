import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from '../config/api.config';
import { ChildProgress, LinkedAccount, PairingCode, PairingPreview } from '../models/pairing.model';

// One method per endpoint of the backend PairingController
@Injectable({ providedIn: 'root' })
export class PairingService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${API_URL}/pairing`;

  // STUDENT, PARENT: show a code (valid a few minutes, usable once) to the other person
  createCode(): Observable<PairingCode> {
    return this.http.post<PairingCode>(`${this.baseUrl}/code`, null);
  }

  // Enter the other person's code and see who owns it. Nothing is linked yet.
  preview(code: string): Observable<PairingPreview> {
    return this.http.post<PairingPreview>(`${this.baseUrl}/preview`, { code });
  }

  // Confirm: the two accounts are now linked
  confirm(code: string): Observable<LinkedAccount> {
    return this.http.post<LinkedAccount>(`${this.baseUrl}/confirm`, { code });
  }

  list(): Observable<LinkedAccount[]> {
    return this.http.get<LinkedAccount[]>(this.baseUrl);
  }

  // The parent, the student or an admin
  unlink(linkId: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${linkId}`);
  }

  // PARENT: the progress of each linked student
  children(): Observable<ChildProgress[]> {
    return this.http.get<ChildProgress[]>(`${this.baseUrl}/children`);
  }
}

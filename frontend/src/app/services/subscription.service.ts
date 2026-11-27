import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from '../config/api.config';
import { Subject } from '../models/subject.model';
import { SubscriptionInfo } from '../models/subscription.model';

// Access of the students to the subjects (the payment is made outside the app, the admin unlocks the subjects)
@Injectable({ providedIn: 'root' })
export class SubscriptionService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${API_URL}/subscriptions`;

  // The student who is logged in: where they stand for each subject (banners, home page)
  readonly mine = signal<SubscriptionInfo[]>([]);
  readonly loaded = signal(false);

  refreshMine(): void {
    this.http.get<SubscriptionInfo[]>(`${this.baseUrl}/me`).subscribe({
      next: (infos) => {
        this.mine.set(infos);
        this.loaded.set(true);
      },
      error: () => {
        this.mine.set([]);
        this.loaded.set(true);
      },
    });
  }

  // ADMIN
  ofStudent(studentId: number): Observable<SubscriptionInfo[]> {
    return this.http.get<SubscriptionInfo[]>(`${this.baseUrl}/student/${studentId}`);
  }

  // ADMIN: starts, restarts or renews (also in advance) for 1 to 12 months
  grant(studentId: number, subject: Subject, months: number): Observable<SubscriptionInfo[]> {
    return this.http.post<SubscriptionInfo[]>(`${this.baseUrl}/grant`, { studentId, subject, months });
  }

  // ADMIN: ends a subscription now (for example one granted by mistake)
  cancel(subscriptionId: number): Observable<SubscriptionInfo[]> {
    return this.http.delete<SubscriptionInfo[]>(`${this.baseUrl}/${subscriptionId}`);
  }
}

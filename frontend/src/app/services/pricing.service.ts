import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { API_URL } from '../config/api.config';
import { Subject } from '../models/subject.model';
import { Offer, OfferRequest, PriceInfo, PricesResponse } from '../models/pricing.model';

// Prices of the subjects and the offers. Everybody who is logged in can read them, the admin edits them.
@Injectable({ providedIn: 'root' })
export class PricingService {
  private readonly http = inject(HttpClient);

  // What the banner and the prices page show (prices and ACTIVE offers only)
  readonly data = signal<PricesResponse | null>(null);

  refresh(): void {
    this.http.get<PricesResponse>(`${API_URL}/prices`).subscribe({
      next: (data) => this.data.set(data),
      error: () => this.data.set(null),
    });
  }

  // The same data, as a call (the admin page waits for it)
  getPrices(): Observable<PricesResponse> {
    return this.http.get<PricesResponse>(`${API_URL}/prices`);
  }

  priceOf(subject: Subject): PriceInfo | undefined {
    return this.data()?.prices.find((p) => p.subject === subject);
  }

  // ADMIN: the price of one month of a subject
  setPrice(subject: Subject, amount: number): Observable<PricesResponse> {
    return this.http
      .put<PricesResponse>(`${API_URL}/prices/${subject}`, { amount })
      .pipe(tap((data) => this.data.set(data)));
  }

  // ADMIN: all the offers, also the hidden ones
  allOffers(): Observable<Offer[]> {
    return this.http.get<Offer[]>(`${API_URL}/offers`);
  }

  createOffer(request: OfferRequest): Observable<Offer> {
    return this.http.post<Offer>(`${API_URL}/offers`, request);
  }

  updateOffer(id: number, request: OfferRequest): Observable<Offer> {
    return this.http.put<Offer>(`${API_URL}/offers/${id}`, request);
  }

  deleteOffer(id: number): Observable<void> {
    return this.http.delete<void>(`${API_URL}/offers/${id}`);
  }
}

import { Subject } from './subject.model';

// The price of one month of a subject. amount is null until the admin sets it.
export interface PriceInfo {
  subject: Subject;
  amount: number | null;
}

// A promotion shown in the banner and on the prices page
export interface Offer {
  id: number;
  title: string;
  description: string;
  active: boolean;
}

export interface OfferRequest {
  title: string;
  description: string;
  active: boolean;
}

// What students and parents get: the prices and only the ACTIVE offers
export interface PricesResponse {
  currency: string;
  prices: PriceInfo[];
  offers: Offer[];
}

import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Offer } from '../../models/pricing.model';
import { Subject } from '../../models/subject.model';
import { PricingService } from '../../services/pricing.service';
import { SubscriptionService } from '../../services/subscription.service';
import { getErrorMessage } from '../../utils/error.util';
import { subjectLabel } from '../../utils/label.util';

// Admin page: the price of a month of each subject, and the offers shown in the banner
@Component({
  selector: 'app-prices-admin',
  imports: [RouterLink],
  templateUrl: './prices-admin.component.html',
})
export class PricesAdminComponent implements OnInit {
  protected readonly pricing = inject(PricingService);
  protected readonly subjects: Subject[] = ['MATH', 'PHYSICS'];
  protected readonly subjectLabel = subjectLabel;

  // What is typed in the price fields (text, so that a half-typed number is fine)
  protected readonly priceInputs = signal<Record<string, string>>({});

  protected readonly offers = signal<Offer[]>([]);
  protected readonly editingOfferId = signal<number | null>(null);
  protected readonly offerTitle = signal('');
  protected readonly offerDescription = signal('');
  protected readonly offerActive = signal(true);

  protected readonly error = signal<string | null>(null);
  protected readonly success = signal<string | null>(null);

  ngOnInit(): void {
    this.pricing.refresh();
    this.loadPrices();
    this.loadOffers();
  }

  // ---- prices ----

  private loadPrices(): void {
    this.pricing.getPrices().subscribe({
      next: (data) => {
        const inputs: Record<string, string> = {};
        data.prices.forEach((p) => (inputs[p.subject] = p.amount === null ? '' : String(p.amount)));
        this.priceInputs.set(inputs);
      },
      error: (err) => this.error.set(getErrorMessage(err)),
    });
  }

  protected setPriceInput(subject: Subject, value: string): void {
    this.priceInputs.update((inputs) => ({ ...inputs, [subject]: value }));
  }

  protected savePrice(subject: Subject): void {
    const amount = Number((this.priceInputs()[subject] ?? '').replace(',', '.'));
    if (!Number.isFinite(amount) || amount < 0 || (this.priceInputs()[subject] ?? '').trim() === '') {
      this.error.set('Please enter a price (a number, 0 or more).');
      return;
    }
    this.pricing.setPrice(subject, amount).subscribe({
      next: () => {
        this.error.set(null);
        this.success.set(`The price of ${subjectLabel(subject)} was saved.`);
        this.loadPrices();
      },
      error: (err) => this.error.set(getErrorMessage(err)),
    });
  }

  // ---- offers ----

  private loadOffers(): void {
    this.pricing.allOffers().subscribe({
      next: (offers) => this.offers.set(offers),
      error: (err) => this.error.set(getErrorMessage(err)),
    });
  }

  protected startNewOffer(): void {
    this.editingOfferId.set(0); // 0 = a new offer
    this.offerTitle.set('');
    this.offerDescription.set('');
    this.offerActive.set(true);
  }

  protected startEditOffer(offer: Offer): void {
    this.editingOfferId.set(offer.id);
    this.offerTitle.set(offer.title);
    this.offerDescription.set(offer.description);
    this.offerActive.set(offer.active);
  }

  protected cancelOffer(): void {
    this.editingOfferId.set(null);
  }

  protected saveOffer(event: Event): void {
    event.preventDefault();
    const title = this.offerTitle().trim();
    if (!title) {
      this.error.set('An offer needs a title.');
      return;
    }
    const request = { title, description: this.offerDescription().trim(), active: this.offerActive() };
    const id = this.editingOfferId();
    const call = id ? this.pricing.updateOffer(id, request) : this.pricing.createOffer(request);
    call.subscribe({
      next: () => {
        this.editingOfferId.set(null);
        this.error.set(null);
        this.success.set('The offer was saved.');
        this.loadOffers();
        this.pricing.refresh(); // the banner follows
      },
      error: (err) => this.error.set(getErrorMessage(err)),
    });
  }

  // Show or hide an offer without deleting it
  protected toggleOffer(offer: Offer): void {
    this.pricing
      .updateOffer(offer.id, { title: offer.title, description: offer.description, active: !offer.active })
      .subscribe({
        next: () => {
          this.loadOffers();
          this.pricing.refresh();
        },
        error: (err) => this.error.set(getErrorMessage(err)),
      });
  }

  protected deleteOffer(offer: Offer): void {
    if (!window.confirm(`Delete the offer "${offer.title}"?`)) {
      return;
    }
    this.pricing.deleteOffer(offer.id).subscribe({
      next: () => {
        this.success.set('The offer was deleted.');
        this.loadOffers();
        this.pricing.refresh();
      },
      error: (err) => this.error.set(getErrorMessage(err)),
    });
  }
}

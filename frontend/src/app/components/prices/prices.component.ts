import { BackLinkComponent } from '../back-link/back-link.component';
import { DecimalPipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { PricingService } from '../../services/pricing.service';
import { subjectLabel } from '../../utils/label.util';

// Prices of a month of each subject, and the offers. Payments are made outside the app.
@Component({
  selector: 'app-prices',
  imports: [BackLinkComponent, DecimalPipe, RouterLink],
  templateUrl: './prices.component.html',
})
export class PricesComponent implements OnInit {
  private readonly auth = inject(AuthService);
  protected readonly pricing = inject(PricingService);
  protected readonly subjectLabel = subjectLabel;

  ngOnInit(): void {
    this.pricing.refresh();
  }

  protected isAdmin(): boolean {
    return this.auth.hasRole('ADMIN');
  }
}

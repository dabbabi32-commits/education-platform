import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';

// The arrow at the top left of a page: goes back to the home page, where the student sees their subscriptions
@Component({
  selector: 'app-back-link',
  imports: [RouterLink],
  template: `
    <a class="back-link" routerLink="/home" [attr.aria-label]="label()" [title]="label()">
      <span aria-hidden="true">←</span> {{ label() }}
    </a>
  `,
})
export class BackLinkComponent {
  private readonly auth = inject(AuthService);

  protected readonly label = computed(() =>
    this.auth.hasRole('STUDENT') ? 'Back to my subscriptions' : 'Back to home',
  );
}

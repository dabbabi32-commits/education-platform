import { Component, input, model, signal } from '@angular/core';

// Password input with a show/hide button.
// Usage: <app-password-field label="Password" [(value)]="password" autocomplete="new-password" />
//   where `password` is a signal in the parent component.
@Component({
  selector: 'app-password-field',
  templateUrl: './password-field.component.html',
})
export class PasswordFieldComponent {
  private static nextId = 0;

  readonly label = input.required<string>();
  readonly autocomplete = input('current-password');
  readonly value = model('');

  protected readonly id = `password-field-${PasswordFieldComponent.nextId++}`;
  protected readonly visible = signal(false);

  protected toggle(): void {
    this.visible.update((v) => !v);
  }

  protected onInput(event: Event): void {
    this.value.set((event.target as HTMLInputElement).value);
  }
}

import { CanDeactivateFn } from '@angular/router';

// A page that can have changes that are not saved yet
export interface HasUnsavedChanges {
  hasUnsavedChanges(): boolean;
}

// Asks before leaving such a page (a click on a link, the back button...)
export const unsavedChangesGuard: CanDeactivateFn<HasUnsavedChanges> = (component) =>
  !component.hasUnsavedChanges() ||
  window.confirm('You have changes that are not saved. If you leave this page you will lose them. Leave anyway?');

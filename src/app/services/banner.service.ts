import { Injectable, signal } from '@angular/core';

const STORAGE_KEY = 'dismissed_banners';

// The banners at the top (offers, subscription warnings) that the person closed.
// A banner is identified by its content (see the keys in the shell): a NEW offer or warning has a new key,
// so it shows up even if the old one was closed. Everything comes back after logging out and in again.
@Injectable({ providedIn: 'root' })
export class BannerService {
  private readonly dismissed = signal<ReadonlySet<string>>(this.load());

  isDismissed(key: string): boolean {
    return this.dismissed().has(key);
  }

  dismiss(key: string): void {
    const next = new Set(this.dismissed());
    next.add(key);
    this.dismissed.set(next);
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify([...next]));
    } catch {
      // storage unavailable: the banner just comes back after a page reload
    }
  }

  // Called when the person logs out or in
  reset(): void {
    this.dismissed.set(new Set());
    try {
      localStorage.removeItem(STORAGE_KEY);
    } catch {
      // ignore
    }
  }

  private load(): Set<string> {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      const list: unknown = raw ? JSON.parse(raw) : [];
      return new Set(Array.isArray(list) ? list.filter((item): item is string => typeof item === 'string') : []);
    } catch {
      return new Set();
    }
  }
}

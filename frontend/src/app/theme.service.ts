import { DOCUMENT } from '@angular/common';
import { DestroyRef, inject, Injectable, signal } from '@angular/core';

export type ThemePreference = 'system' | 'light' | 'dark';
const storageKey = 'psr-theme';

@Injectable({ providedIn: 'root' })
export class ThemeService {
  private readonly document = inject(DOCUMENT);
  private readonly media = this.document.defaultView?.matchMedia?.('(prefers-color-scheme: dark)');
  readonly preference = signal<ThemePreference>(this.initialPreference());

  constructor() {
    this.apply();
    const onChange = () => this.apply();
    this.media?.addEventListener('change', onChange);
    inject(DestroyRef).onDestroy(() => this.media?.removeEventListener('change', onChange));
  }

  private initialPreference(): ThemePreference {
    try {
      const saved = this.document.defaultView?.localStorage.getItem(storageKey);
      return saved === 'light' || saved === 'dark' ? saved : 'system';
    } catch { return 'system'; }
  }

  private apply(): void {
    const preference = this.preference();
    const theme = preference === 'system' ? (this.media?.matches ? 'dark' : 'light') : preference;
    this.document.documentElement.dataset['theme'] = theme;
  }

  setPreference(value: string): void {
    if (value !== 'system' && value !== 'light' && value !== 'dark') return;
    this.preference.set(value);
    this.apply();
    try { this.document.defaultView?.localStorage.setItem(storageKey, value); } catch { /* Storage may be disabled. */ }
  }
}

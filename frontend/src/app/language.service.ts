import { DOCUMENT } from '@angular/common';
import { inject, Injectable, signal } from '@angular/core';
import { swahili } from './translations';

export type AppLanguage = 'sw' | 'en';
const storageKey = 'psr-language';

@Injectable({ providedIn: 'root' })
export class LanguageService {
  private readonly document = inject(DOCUMENT);
  readonly language = signal<AppLanguage>(this.initialLanguage());

  constructor() {
    this.updateDocument();
  }

  private updateDocument(): void {
    this.document.documentElement.lang = this.language();
    this.document.title = this.translate('Public Service Reporting System');
  }

  private initialLanguage(): AppLanguage {
    try {
      const saved = this.document.defaultView?.localStorage.getItem(storageKey);
      return saved === 'en' ? 'en' : 'sw';
    } catch { return 'sw'; }
  }

  setLanguage(value: string): void {
    if (value !== 'sw' && value !== 'en') return;
    this.language.set(value);
    this.updateDocument();
    try { this.document.defaultView?.localStorage.setItem(storageKey, value); } catch { /* Storage may be disabled. */ }
  }

  readonly translate = (text: string | null | undefined): string => {
    if (!text) return '';
    if (this.language() === 'en') return text;
    if (Object.hasOwn(swahili, text)) return swahili[text];
    const staff = /^Staff account (.+) created for (.+)\.$/.exec(text);
    if (staff) return 'Akaunti ya mfanyakazi ' + staff[1] + ' imefunguliwa kwa ' + this.translate(staff[2]) + '.';
    const report = /^Report (.+) updated\.$/.exec(text);
    if (report) return 'Ripoti ' + report[1] + ' imesasishwa.';
    const submitted = /^Report submitted\. Reference: (.+)$/.exec(text);
    if (submitted) return 'Ripoti imetumwa. Namba ya kumbukumbu: ' + submitted[1];
    const saved = /^Report (.+) was saved\. The photo did not upload\.$/.exec(text);
    if (saved) return 'Ripoti ' + saved[1] + ' imehifadhiwa. Picha haikupakiwa.';
    const failed = /^Request failed \((\d+)\)\. Please try again\.$/.exec(text);
    if (failed) return 'Ombi halikufaulu (' + failed[1] + '). Tafadhali jaribu tena.';
    return text;
  };

  // Unknown server messages may contain implementation details. Keep errors
  // understandable in the selected language when no specific translation exists.
  readonly error = (message: string): string => {
    const translated = this.translate(message);
    if (this.language() === 'sw' && translated === message && message) {
      return 'Ombi halikufaulu. Tafadhali jaribu tena.';
    }
    return translated;
  };

  readonly status = (value: string | null | undefined): string => {
    const labels: Record<string, string> = {
      SUBMITTED: 'Submitted', ACKNOWLEDGED: 'Acknowledged', IN_PROGRESS: 'In progress',
      RESOLVED: 'Resolved', REJECTED: 'Rejected',
    };
    return this.translate(value ? labels[value] ?? value : 'Status unavailable');
  };

  readonly category = (value: string): string => {
    const labels: Record<string, string> = { roads: 'Roads', water: 'Water', electricity: 'Electricity' };
    return this.translate(labels[value.toLowerCase()] ?? value);
  };
}

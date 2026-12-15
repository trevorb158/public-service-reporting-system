import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, HostListener, OnDestroy, OnInit, computed, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Subject, takeUntil, timeout, TimeoutError } from 'rxjs';
import {
  ApiService,
  AdminAuthority,
  AdminStaff,
  AuthUser,
  CreateReportRequest,
  ReportHistoryEntry,
  ReportPage,
  ReportSummary,
  ReportStatus,
  ServiceCategory,
} from './api.service';

interface StatusDraft {
  status: ReportStatus;
  note: string;
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './app.html',
  styleUrls: ['./app.css', './app-design.css'],
})
export class App implements OnInit, OnDestroy {
  readonly user = signal<AuthUser | null>(null);
  readonly busy = signal(false);
  readonly signingOut = signal(false);
  readonly previewIndex = signal(0);
  readonly photoDragOver = signal(false);
  showLoginPassword = false;
  showRegistrationPassword = false;
  showStaffPassword = false;
  readonly issuePreviews = [
    { category: 'Roads desk', title: 'Damaged road surface', location: 'Near market junction', summary: 'A damaged section of road is slowing access to the junction.', scene: 'road' },
    { category: 'Electricity desk', title: 'Broken street transformer', location: 'Block C residential lane', summary: 'A damaged transformer needs inspection by the service desk.', scene: 'power' },
    { category: 'Water desk', title: 'Burst water pipe', location: 'Along school access road', summary: 'Water is collecting along the road near the school entrance.', scene: 'water' },
  ];
  private readonly sessionEnded = new Subject<void>();
  private signoutNoticeTimer: ReturnType<typeof setTimeout> | undefined;
  readonly headerCompact = signal(false);
  readonly errorMessage = signal('');
  readonly successMessage = signal('');
  readonly isResident = computed(() => this.user()?.role === 'ROLE_RESIDENT');
  readonly isStaff = computed(() => this.user()?.role === 'ROLE_AUTHORITY_STAFF');
  readonly isAdmin = computed(() => this.user()?.role === 'ROLE_SUPERADMIN');

  authMode: 'login' | 'register' = 'login';
  activeView: 'new-report' | 'my-reports' | 'authority-queue' | 'admin-panel' = 'new-report';
  loginForm = { username: '', password: '' };
  registrationForm = { phoneNumber: '', password: '', fullName: '' };
  readonly categories = signal<ServiceCategory[]>([]);
  readonly adminAuthorities = signal<AdminAuthority[]>([]);
  readonly adminStaff = signal<AdminStaff[]>([]);
  adminStaffForm = { username: '', fullName: '', password: '', authorityId: 0 };
  readonly myReports = signal<ReportSummary[]>([]);
  readonly authorityReports = signal<ReportSummary[]>([]);
  readonly historyByReference = signal<Record<string, ReportHistoryEntry[]>>({});
  readonly expandedHistoryReference = signal<string | null>(null);
  readonly historyLoadingReference = signal<string | null>(null);
  readonly selectedPhoto = signal<File | null>(null);
  readonly photoPreviewUrl = signal<string | null>(null);
  readonly photoRetryReference = signal<string | null>(null);
  statusDrafts: Record<string, StatusDraft> = {};
  queueFilters = { status: '', serviceCategory: '' };
  queuePage = 0;
  readonly queuePageSize = 10;
  queueTotalElements = 0;
  queueTotalPages = 0;
  reportDraft = {
    serviceCategory: '',
    title: '',
    description: '',
    landmark: '',
    latitude: null as number | null,
    longitude: null as number | null,
    locationSource: 'manual_entry' as 'manual_entry' | 'browser_geolocation',
    locationAccuracyM: null as number | null,
    locationCapturedAt: '',
    locationConfirmed: false,
    sharingConsent: false,
  };

  constructor(private readonly api: ApiService) {}

  @HostListener('window:scroll')
  updateHeaderOnScroll(): void {
    this.headerCompact.set(window.scrollY > 24);
  }

  ngOnDestroy(): void {
    this.revokePhotoPreview();
    this.sessionEnded.next();
    this.sessionEnded.complete();
    clearTimeout(this.signoutNoticeTimer);
  }

  cyclePreview(): void {
    this.previewIndex.update((index) => (index + 1) % this.issuePreviews.length);
  }

  initials(name: string): string {
    return name.trim().split(/\s+/).slice(0, 2).map((part) => part[0] || '').join('').toUpperCase();
  }

  staffCount(authorityId: number): number {
    return this.adminStaff().filter((staff) => staff.authorityId === authorityId).length;
  }

  dismissSignoutNotice(): void {
    clearTimeout(this.signoutNoticeTimer);
    if (this.successMessage() === 'You have signed out.') this.successMessage.set('');
  }

  onPhotoDrag(event: DragEvent, over: boolean): void {
    event.preventDefault();
    this.photoDragOver.set(over && !this.busy());
  }

  dropPhoto(event: DragEvent, input: HTMLInputElement): void {
    event.preventDefault();
    this.photoDragOver.set(false);
    if (this.busy()) return;
    const files = event.dataTransfer?.files;
    if (!files?.length) return;
    if (files.length !== 1) {
      this.clearMessages();
      this.errorMessage.set('Choose one JPEG or PNG image.');
      return;
    }
    input.value = '';
    this.setPhoto(files[0], input);
  }

  selectPhoto(event: Event): void {
    const input = event.target as HTMLInputElement;
    const photo = input.files?.[0] ?? null;
    this.setPhoto(photo, input);
  }

  private setPhoto(photo: File | null, input: HTMLInputElement): void {
    this.clearMessages();
    this.revokePhotoPreview();
    if (!photo) { this.selectedPhoto.set(null); return; }
    if (photo.size > 5 * 1024 * 1024) {
      this.selectedPhoto.set(null);
      input.value = '';
      this.errorMessage.set('Choose an image no larger than 5 MiB.');
      return;
    }
    if (!['image/jpeg', 'image/png'].includes(photo.type)) {
      this.selectedPhoto.set(null);
      input.value = '';
      this.errorMessage.set('Choose a JPEG or PNG image.');
      return;
    }
    this.selectedPhoto.set(photo);
    this.photoPreviewUrl.set(URL.createObjectURL(photo));
  }

  clearSelectedPhoto(): void {
    this.revokePhotoPreview();
    this.selectedPhoto.set(null);
  }

  ngOnInit(): void {
    this.api.me().subscribe({
      next: (user) => this.enterWorkspace(user),
      error: () => this.user.set(null),
    });
  }

  switchAuthMode(mode: 'login' | 'register'): void {
    this.clearMessages();
    this.authMode = mode;
  }

  login(): void {
    this.clearMessages();
    this.busy.set(true);
    this.api.login(this.loginForm).subscribe({
      next: (user) => {
        this.busy.set(false);
        this.loginForm.password = '';
        this.enterWorkspace(user);
        this.successMessage.set('You are signed in.');
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  register(): void {
    this.clearMessages();
    this.busy.set(true);
    this.api.register(this.registrationForm).subscribe({
      next: () => {
        this.busy.set(false);
        this.registrationForm.password = '';
        this.loginForm.username = this.registrationForm.phoneNumber;
        this.authMode = 'login';
        this.successMessage.set('Account created. Sign in with your phone number and password.');
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  logout(): void {
    if (this.signingOut()) return;
    this.clearMessages();
    this.signingOut.set(true);
    this.api.logout().pipe(timeout({ first: 15000 })).subscribe({
      next: () => {
        this.sessionEnded.next();
        this.signingOut.set(false);
        this.busy.set(false);
        this.user.set(null);
        this.myReports.set([]);
        this.authorityReports.set([]);
        this.historyByReference.set({});
        this.expandedHistoryReference.set(null);
        this.adminStaffForm = { username: '', fullName: '', password: '', authorityId: 0 };
        this.photoRetryReference.set(null);
        this.clearSelectedPhoto();
        this.successMessage.set('You have signed out.');
        this.signoutNoticeTimer = setTimeout(() => this.dismissSignoutNotice(), 5000);
      },
      error: (error: unknown) => { this.signingOut.set(false); this.showError(error); },
    });
  }

  openView(view: 'new-report' | 'my-reports' | 'authority-queue'): void {
    this.activeView = view;
    this.clearMessages();
    if (view === 'my-reports') this.loadMyReports();
    if (view === 'authority-queue') this.loadAuthorityReports();
  }

  createStaffAccount(): void {
    this.clearMessages();
    this.busy.set(true);
    this.api.createStaffAccount(this.adminStaffForm).subscribe({
      next: (staff) => {
        this.busy.set(false);
        this.adminStaffForm = { username: '', fullName: '', password: '', authorityId: 0 };
        this.successMessage.set(`Staff account ${staff.username} created for ${staff.authorityName}.`);
        this.loadAdminData();
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  loadAdminData(): void {
    this.busy.set(true);
    this.api.adminAuthorities().pipe(takeUntil(this.sessionEnded)).subscribe({
      next: (authorities) => {
        this.adminAuthorities.set(authorities);
        if (!this.adminStaffForm.authorityId && authorities.length) this.adminStaffForm.authorityId = authorities[0].id;
        this.api.adminStaff().pipe(takeUntil(this.sessionEnded)).subscribe({
          next: (staff) => { this.adminStaff.set(staff); this.busy.set(false); },
          error: (error: unknown) => this.fail(error),
        });
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  loadCategories(): void {
    this.api.categories().pipe(takeUntil(this.sessionEnded)).subscribe({
      next: (categories) => {
        this.categories.set(categories);
        if (!this.reportDraft.serviceCategory && categories.length > 0) {
          this.reportDraft.serviceCategory = categories[0].code;
        }
      },
      error: (error: unknown) => this.showError(error),
    });
  }

  useDeviceLocation(): void {
    this.clearMessages();
    if (!navigator.geolocation) {
      this.errorMessage.set('This browser does not provide location. Enter the coordinates manually.');
      return;
    }

    this.busy.set(true);
    navigator.geolocation.getCurrentPosition(
      (position) => {
        this.reportDraft.latitude = position.coords.latitude;
        this.reportDraft.longitude = position.coords.longitude;
        this.reportDraft.locationSource = 'browser_geolocation';
        this.reportDraft.locationAccuracyM = Math.round(position.coords.accuracy);
        this.reportDraft.locationCapturedAt = new Date(position.timestamp).toISOString();
        this.reportDraft.locationConfirmed = false;
        this.busy.set(false);
        this.successMessage.set('Location received. Check the coordinates and confirm they mark the incident.');
      },
      () => {
        this.busy.set(false);
        this.errorMessage.set('Location was unavailable or permission was declined. You can enter coordinates manually.');
      },
      { enableHighAccuracy: true, timeout: 10000, maximumAge: 0 },
    );
  }

  confirmLocation(): void {
    this.reportDraft.locationConfirmed = true;
    this.successMessage.set('Location confirmed for this report.');
  }

  locationAccuracyIsCoarse(): boolean {
    return this.reportDraft.locationAccuracyM !== null && this.reportDraft.locationAccuracyM > 1000;
  }

  locationAccuracyLabel(): string {
    const accuracy = this.reportDraft.locationAccuracyM;
    if (accuracy === null) return '';
    return accuracy >= 1000
      ? `${(accuracy / 1000).toFixed(1)} km`
      : `${Math.round(accuracy)} m`;
  }

  coordinatesChanged(): void {
    this.reportDraft.locationConfirmed = false;
    if (this.reportDraft.locationSource === 'browser_geolocation') {
      this.reportDraft.locationSource = 'manual_entry';
      this.reportDraft.locationAccuracyM = null;
      this.reportDraft.locationCapturedAt = '';
    }
  }

  createReport(): void {
    if (this.busy()) return;
    this.clearMessages();
    const request: CreateReportRequest = {
      serviceCategory: this.reportDraft.serviceCategory,
      title: this.reportDraft.title,
      description: this.reportDraft.description,
      landmark: this.reportDraft.landmark,
      latitude: this.reportDraft.latitude,
      longitude: this.reportDraft.longitude,
      locationSource: this.reportDraft.locationSource,
      locationAccuracyM: this.reportDraft.locationAccuracyM,
      locationCapturedAt: this.reportDraft.locationCapturedAt || null,
      locationConfirmed: this.reportDraft.locationConfirmed,
      sharingConsent: this.reportDraft.sharingConsent,
      sharingConsentPolicyVersion: 'demo-v1',
    };

    this.busy.set(true);
    this.api.createReport(request).pipe(timeout({ first: 45000 })).subscribe({
      next: (report) => {
        const photo = this.selectedPhoto();
        if (photo) {
          this.api.uploadReportPhoto(report.publicReference, photo).pipe(timeout({ first: 60000 })).subscribe({
            next: () => this.finishReportSubmission(report.publicReference),
            error: (error: unknown) => {
              this.busy.set(false);
              this.activeView = 'my-reports';
              this.photoRetryReference.set(report.publicReference);
              this.successMessage.set(`Report ${report.publicReference} was saved. The photo did not upload.`);
              this.errorMessage.set(this.errorText(error));
              this.loadMyReports();
            },
          });
        } else this.finishReportSubmission(report.publicReference);
      },
      error: (error: unknown) => {
        if (error instanceof TimeoutError) {
          this.busy.set(false);
          this.errorMessage.set('The request timed out. Check My reports before submitting again, as the report may have been saved.');
        } else this.fail(error);
      },
    });
  }

  retryPhotoUpload(): void {
    const reference = this.photoRetryReference();
    const photo = this.selectedPhoto();
    if (!reference || !photo || this.busy()) return;
    this.clearMessages();
    this.busy.set(true);
    this.api.uploadReportPhoto(reference, photo).pipe(timeout({ first: 60000 })).subscribe({
      next: () => {
        this.photoRetryReference.set(null);
        this.finishReportSubmission(reference);
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  private finishReportSubmission(reference: string): void {
    this.busy.set(false);
    this.activeView = 'my-reports';
    this.reportDraft.title = '';
    this.reportDraft.description = '';
    this.reportDraft.landmark = '';
    this.reportDraft.latitude = null;
    this.reportDraft.longitude = null;
    this.reportDraft.locationAccuracyM = null;
    this.reportDraft.locationCapturedAt = '';
    this.reportDraft.locationSource = 'manual_entry';
    this.reportDraft.locationConfirmed = false;
    this.reportDraft.sharingConsent = false;
    this.photoRetryReference.set(null);
    this.clearSelectedPhoto();
    this.loadMyReports();
    this.successMessage.set(`Report submitted. Reference: ${reference}`);
  }

  private revokePhotoPreview(): void {
    const url = this.photoPreviewUrl();
    if (url) URL.revokeObjectURL(url);
    this.photoPreviewUrl.set(null);
  }

  loadMyReports(): void {
    this.busy.set(true);
    this.api.myReports().pipe(takeUntil(this.sessionEnded), timeout({ first: 20000 })).subscribe({
      next: (page) => {
        this.myReports.set(page.content);
        this.busy.set(false);
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  applyQueueFilters(): void {
    this.queuePage = 0;
    this.loadAuthorityReports();
  }

  changeQueuePage(page: number): void {
    if (this.busy() || page < 0 || page >= this.queueTotalPages) return;
    this.queuePage = page;
    this.loadAuthorityReports();
  }

  queueRangeStart(): number {
    return this.queueTotalElements === 0 ? 0 : this.queuePage * this.queuePageSize + 1;
  }

  queueRangeEnd(): number {
    return Math.min((this.queuePage + 1) * this.queuePageSize, this.queueTotalElements);
  }

  loadAuthorityReports(): void {
    this.busy.set(true);
    this.api.authorityReports(this.queueFilters, this.queuePage, this.queuePageSize)
      .pipe(takeUntil(this.sessionEnded), timeout({ first: 20000 })).subscribe({
      next: (page) => {
        // A status update may remove the last row on this page; step back if needed.
        if (page.totalPages > 0 && this.queuePage >= page.totalPages) {
          this.queuePage = page.totalPages - 1;
          this.busy.set(false);
          this.loadAuthorityReports();
          return;
        }
        if (page.totalPages === 0) this.queuePage = 0;
        for (const report of page.content) this.ensureStatusDraft(report);
        this.authorityReports.set(page.content);
        this.queueTotalElements = page.totalElements;
        this.queueTotalPages = page.totalPages;
        this.busy.set(false);
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  statusChoices(report: ReportSummary): ReportStatus[] {
    switch (report.status) {
      case 'SUBMITTED': return ['ACKNOWLEDGED', 'REJECTED'];
      case 'ACKNOWLEDGED': return ['IN_PROGRESS', 'REJECTED'];
      case 'IN_PROGRESS': return ['RESOLVED'];
      default: return [];
    }
  }

  toggleHistory(report: ReportSummary): void {
    if (this.expandedHistoryReference() === report.publicReference) {
      this.expandedHistoryReference.set(null);
      return;
    }
    this.expandedHistoryReference.set(report.publicReference);
    if (Object.hasOwn(this.historyByReference(), report.publicReference)) return;
    this.loadHistory(report.publicReference);
  }

  historyItems(publicReference: string): ReportHistoryEntry[] {
    return this.historyByReference()[publicReference] ?? [];
  }

  isHistoryExpanded(publicReference: string): boolean {
    return this.expandedHistoryReference() === publicReference;
  }

  isHistoryLoading(publicReference: string): boolean {
    return this.historyLoadingReference() === publicReference;
  }

  statusDraft(report: ReportSummary): StatusDraft {
    this.ensureStatusDraft(report);
    return this.statusDrafts[report.publicReference];
  }

  saveStatus(report: ReportSummary): void {
    const draft = this.statusDraft(report);
    this.clearMessages();
    this.busy.set(true);
    this.api.updateStatus(report.publicReference, draft).subscribe({
      next: () => {
        this.busy.set(false);
        this.successMessage.set(`Report ${report.publicReference} updated.`);
        const cachedHistory = { ...this.historyByReference() };
        delete cachedHistory[report.publicReference];
        this.historyByReference.set(cachedHistory);
        if (this.isHistoryExpanded(report.publicReference)) this.loadHistory(report.publicReference);
        this.loadAuthorityReports();
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  private enterWorkspace(user: AuthUser): void {
    this.user.set(user);
    this.activeView = user.role === 'ROLE_AUTHORITY_STAFF' ? 'authority-queue'
      : user.role === 'ROLE_SUPERADMIN' ? 'admin-panel' : 'new-report';
    this.loadCategories();
    if (user.role === 'ROLE_AUTHORITY_STAFF') this.loadAuthorityReports();
    else if (user.role === 'ROLE_RESIDENT') this.loadMyReports();
    else this.loadAdminData();
  }

  private ensureStatusDraft(report: ReportSummary): void {
    if (!this.statusDrafts[report.publicReference]) {
      const firstChoice = this.statusChoices(report)[0] ?? 'ACKNOWLEDGED';
      this.statusDrafts[report.publicReference] = { status: firstChoice, note: '' };
    }
  }

  private loadHistory(publicReference: string): void {
    const user = this.user();
    if (!user) return;
    this.historyLoadingReference.set(publicReference);
    this.api.reportHistory(publicReference, user.role === 'ROLE_AUTHORITY_STAFF').subscribe({
      next: (entries) => {
        this.historyByReference.update((current) => ({ ...current, [publicReference]: entries }));
        this.historyLoadingReference.set(null);
      },
      error: (error: unknown) => {
        this.historyLoadingReference.set(null);
        this.showError(error);
      },
    });
  }

  private fail(error: unknown): void {
    this.busy.set(false);
    this.showError(error);
  }

  private showError(error: unknown): void {
    if (error instanceof TimeoutError) {
      this.errorMessage.set('The server did not respond in time. Please try again.');
      return;
    }
    if (error instanceof HttpErrorResponse) {
      const body = error.error as { message?: unknown } | string | null;
      const message = typeof body === 'object' && body !== null && typeof body.message === 'string'
        ? body.message
        : typeof body === 'string' && body.length > 0 ? body : '';
      this.errorMessage.set(message || `Request failed (${error.status || 'network error'}). Check that the backend is running and your session is valid.`);
      return;
    }
    this.errorMessage.set('Something went wrong. Please try again.');
  }

  private errorText(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      const body = error.error as { message?: unknown } | string | null;
      if (typeof body === 'object' && body !== null && typeof body.message === 'string') return body.message;
      if (typeof body === 'string' && body.length > 0) return body;
    }
    return 'Photo upload failed. Your report is saved; use Retry photo to attach it.';
  }

  private clearMessages(): void {
    this.errorMessage.set('');
    this.successMessage.set('');
  }
}

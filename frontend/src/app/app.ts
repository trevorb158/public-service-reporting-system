import { CommonModule, registerLocaleData } from '@angular/common';
import localeSw from '@angular/common/locales/sw';
import { ThemeService } from './theme.service';
import { LanguageService } from './language.service';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, ElementRef, HostListener, OnDestroy, OnInit, ViewChild, computed, inject, signal } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { Observable, Subject, takeUntil, timeout, TimeoutError } from 'rxjs';
import {
  ApiService,
  AdminAuthority,
  AdminAuditEntry,
  AuthoritySummary,
  AdminStaff,
  Announcement,
  AuthUser,
  CreateReportRequest,
  ReportHistoryEntry,
  ReportPage,
  ReportSummary,
  ReportStatus,
  ServiceCategory,
} from './api.service';

registerLocaleData(localeSw);

const MAX_PHOTO_BYTES = 10 * 1024 * 1024;

interface StatusDraft {
  status: ReportStatus;
  note: string;
}

interface PreviewSlide {
  scene: string; category: string; title: string; summary: string; location: string;
  photoUrl: string; photoAlt: string; credit: string; source: string | null; license: string; illustrative: boolean;
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './app.html',
  styleUrls: ['./app.css', './app-design.css', './language.css', './theme.css'],
})
export class App implements OnInit, OnDestroy {
  readonly user = signal<AuthUser | null>(null);
  readonly busy = signal(false);
  readonly signingOut = signal(false);
  readonly accountSettings = signal(false);
  passwordForm = { current: '', replacement: '', confirmation: '' };
  recoveryForm = { username: '', code: '', password: '', confirmation: '' };
  readonly issuedRecoveryCode = signal('');
  recoveryPassword = '';
  readonly previewIndex = signal(0);
  readonly previewPlaying = signal(true);
  readonly photoDragOver = signal(false);
  showLoginPassword = false;
  showRegistrationPassword = false;
  showStaffPassword = false;
  private readonly bundledPreviews = [
    { category: 'Roads desk', title: 'Damaged road surface', location: 'Near market junction', summary: 'A damaged section of road is slowing access to the junction.', scene: 'roads', credit: 'Immaculate Mwanja', photoAlt: 'An unpaved road in Dar es Salaam', source: 'https://commons.wikimedia.org/wiki/File:Unpaved_road,_Tanzania.jpg' },
    { category: 'Electricity desk', title: 'Broken street transformer', location: 'Block C residential lane', summary: 'A damaged transformer needs inspection by the service desk.', scene: 'electricity', credit: 'KelvinJM', photoAlt: 'A worker maintaining an electrical pole in Tanzania', source: 'https://commons.wikimedia.org/wiki/File:A_man_maintaining_electric_power_on_top_of_post.jpg' },
    { category: 'Water desk', title: 'Burst water pipe', location: 'Along school access road', summary: 'Water is collecting along the road near the school entrance.', scene: 'water', credit: 'Grahamcole', photoAlt: 'Water pipe installation in Masasi', source: 'https://commons.wikimedia.org/wiki/File:Installing_water_pipe_for_Masasi.jpg' },
  ];
  readonly issuePreviews = signal<PreviewSlide[]>(this.bundledPreviews.map((p) => ({ ...p,
    photoUrl: `preview/${p.scene}.jpg`, license: 'CC BY-SA 4.0', illustrative: true,
  })));
  private publicPage = 0;
  private publicHasMore = false;
  private publicLoading = false;
  readonly adminAnnouncements = signal<Announcement[]>([]);
  readonly announcementPage = signal(0);
  readonly announcementHasMore = signal(false);
  announcementForm = { authorityId: 0, title: '', body: '', credit: '', sourceUrl: '', license: '' };
  readonly announcementFiles = signal<File[]>([]);
  readonly announcementPreviews = signal<string[]>([]);
  readonly addingPhotosTo = signal<Announcement | null>(null);
  private readonly sessionEnded = new Subject<void>();
  private signoutNoticeTimer: ReturnType<typeof setTimeout> | undefined;
  private previewTimer: ReturnType<typeof setInterval> | undefined;
  readonly headerCompact = signal(false);
  readonly menuOpen = signal(false);
  @ViewChild('reportForm', { read: ElementRef }) private reportFormElement?: ElementRef<HTMLFormElement>;
  readonly reportValidationMessage = signal('');
  @ViewChild('menuToggle') private menuToggle?: ElementRef<HTMLButtonElement>;

  @HostListener('document:keydown.escape')
  closeMenuOnEscape(): void {
    if (!this.menuOpen()) return;
    this.menuOpen.set(false);
    this.menuToggle?.nativeElement.focus();
  }

  @HostListener('document:click', ['$event'])
  closeMenuOutside(event: MouseEvent): void {
    if (this.menuOpen() && !(event.target instanceof Element && event.target.closest('.topbar'))) {
      this.menuOpen.set(false);
    }
  }

  @HostListener('window:resize')
  closeMenuOnDesktop(): void {
    if (window.innerWidth > 900) this.menuOpen.set(false);
  }
  readonly errorMessage = signal('');
  readonly successMessage = signal('');
  readonly isResident = computed(() => this.user()?.role === 'ROLE_RESIDENT');
  readonly isStaff = computed(() => this.user()?.role === 'ROLE_AUTHORITY_STAFF');
  readonly isAdmin = computed(() => this.user()?.role === 'ROLE_SUPERADMIN');

  authMode: 'login' | 'register' | 'recover' = 'login';
  activeView: 'new-report' | 'my-reports' | 'authority-queue' | 'admin-panel' = 'new-report';
  loginForm = { username: '', password: '' };
  registrationForm = { phoneNumber: '', password: '', fullName: '' };
  readonly categories = signal<ServiceCategory[]>([]);
  readonly adminAuthorities = signal<AdminAuthority[]>([]);
  readonly adminStaff = signal<AdminStaff[]>([]);
  readonly auditEntries = signal<AdminAuditEntry[] | null>(null);
  adminStaffForm = { username: '', fullName: '', password: '', authorityId: 0 };
  readonly myReports = signal<ReportSummary[]>([]);
  readonly authorityReports = signal<ReportSummary[]>([]);
  readonly authoritySummary = signal<AuthoritySummary | null>(null);
  readonly visibleContact = signal<{ reference: string; phone: string } | null>(null);
  readonly contactLoading = signal<string | null>(null);
  readonly editingAnnouncement = signal<number | null>(null);
  announcementEdit = { title: '', body: '' };
  readonly historyByReference = signal<Record<string, ReportHistoryEntry[]>>({});
  readonly expandedHistoryReference = signal<string | null>(null);
  readonly historyLoadingReference = signal<string | null>(null);
  readonly selectedPhoto = signal<File | null>(null);
  readonly photoPreviewUrl = signal<string | null>(null);
  readonly photoLocation = signal<{ latitude: number; longitude: number } | null>(null);
  readonly photoLocationLoading = signal(false);
  readonly photoLocationNotice = signal('');
  private photoLocationRequest = 0;
  private reportRequestKey = '';
  private reportRequestSignature = '';
  readonly photoRetryReference = signal<string | null>(null);
  statusDrafts: Record<string, StatusDraft> = {};
  queueFilters = { status: '', serviceCategory: '' };
  myReportPage = 0;
  myReportTotalPages = 0;
  readonly myReportPageSize = 10;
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
    locationSource: 'manual_entry' as 'manual_entry' | 'browser_geolocation' | 'photo_metadata',
    locationAccuracyM: null as number | null,
    locationCapturedAt: '',
    locationConfirmed: false,
    sharingConsent: false,
    contactConsent: false,
  };

  private readonly themes = inject(ThemeService);
  readonly theme = this.themes.preference;
  setTheme(value: string): void { this.themes.setPreference(value); }

  private readonly languages = inject(LanguageService);
  readonly language = this.languages.language;
  readonly t = this.languages.translate;
  readonly errorLabel = this.languages.error;
  readonly statusLabel = this.languages.status;
  readonly categoryLabel = this.languages.category;

  constructor(private readonly api: ApiService) {}

  setLanguage(value: string): void { this.languages.setLanguage(value); }


  @HostListener('window:scroll')
  updateHeaderOnScroll(): void {
    this.headerCompact.set(window.scrollY > 24);
  }

  ngOnDestroy(): void {
    this.clearAnnouncementPreviews();
    this.revokePhotoPreview();
    this.sessionEnded.next();
    this.sessionEnded.complete();
    clearTimeout(this.signoutNoticeTimer);
    clearInterval(this.previewTimer);
  }

  cyclePreview(): void {
    const length = this.issuePreviews().length;
    if (!length) return;
    if (this.previewIndex() === length - 1 && this.publicHasMore) {
      this.loadPublicAnnouncements(false);
      return;
    }
    this.previewIndex.update((index) => (index + 1) % length);
  }

  private loadPublicAnnouncements(reset: boolean): void {
    if (this.publicLoading) return;
    this.publicLoading = true;
    const page = reset ? 0 : this.publicPage + 1;
    this.api.announcements(page).pipe(timeout({ first: 20000 })).subscribe({
      next: (result) => {
        const slides: PreviewSlide[] = result.content.flatMap((entry) => entry.photos.map((photo) => ({
          scene: `announcement-${entry.id}-${photo.id}`, category: entry.category, title: entry.title,
          summary: entry.body, location: entry.authorityName, photoUrl: `/api/announcements/photos/${photo.id}`,
          photoAlt: `Photo for ${entry.title}`, credit: photo.credit, source: photo.sourceUrl,
          license: photo.licenseName, illustrative: false,
        })));
        this.publicPage = page;
        this.publicHasMore = result.hasMore;
        if (reset) {
          if (slides.length) this.issuePreviews.set(slides);
          else this.issuePreviews.set(this.bundledPreviews.map((p) => ({ ...p, photoUrl: `preview/${p.scene}.jpg`, license: 'CC BY-SA 4.0', illustrative: true })));
          this.previewIndex.set(0);
        } else if (slides.length) {
          const oldLength = this.issuePreviews().length;
          this.issuePreviews.update((current) => [...current, ...slides]);
          this.previewIndex.set(oldLength);
        } else this.previewIndex.set(0);
        this.publicLoading = false;
      },
      error: () => { this.publicLoading = false; },
    });
  }

  togglePreviewPlayback(): void {
    this.previewPlaying.update((playing) => !playing);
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

  capturePhoto(event: Event): void {
    const input = event.target as HTMLInputElement;
    const photo = input.files?.[0];
    if (!photo) return;
    this.setPhoto(photo, input);
    // Preserve an incident location the resident has already entered.
    if (this.selectedPhoto() === photo && this.reportDraft.latitude === null && this.reportDraft.longitude === null) {
      this.useDeviceLocation();
    }
    input.value = '';
  }

  private setPhoto(photo: File | null, input: HTMLInputElement): void {
    this.invalidatePhotoCoordinates();
    this.resetPhotoLocation();
    this.clearMessages();
    this.revokePhotoPreview();
    if (!photo) { this.selectedPhoto.set(null); return; }
    if (photo.size > MAX_PHOTO_BYTES) {
      this.selectedPhoto.set(null);
      input.value = '';
      this.errorMessage.set('Choose an image no larger than 10 MiB.');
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
    this.invalidatePhotoCoordinates();
    this.resetPhotoLocation();
    this.revokePhotoPreview();
    this.selectedPhoto.set(null);
  }

  ngOnInit(): void {
    this.loadPublicAnnouncements(true);
    this.previewPlaying.set(!window.matchMedia('(prefers-reduced-motion: reduce)').matches);
    this.previewTimer = setInterval(() => {
      if (!this.user() && this.previewPlaying() && !document.hidden &&
          !document.activeElement?.closest('.issue-preview') && !document.querySelector('.issue-preview:hover')) {
        this.cyclePreview();
      }
    }, 7000);
    this.api.me().subscribe({
      next: (user) => this.enterWorkspace(user),
      error: () => this.user.set(null),
    });
  }

  switchAuthMode(mode: 'login' | 'register' | 'recover'): void {
    this.clearMessages();
    this.authMode = mode;
    this.recoveryForm = { username: '', code: '', password: '', confirmation: '' };
  }

  recoverAccount(): void {
    this.clearMessages();
    if (this.recoveryForm.password !== this.recoveryForm.confirmation) {
      this.errorMessage.set('The new passwords do not match.');
      return;
    }
    this.busy.set(true);
    const form = this.recoveryForm;
    this.api.recoverAccount(form.username, form.code.trim(), form.password).subscribe({
      next: () => {
        this.busy.set(false);
        this.switchAuthMode('login');
        this.successMessage.set('Password reset. Sign in again.');
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  issueRecoveryCode(): void {
    this.clearMessages();
    this.busy.set(true);
    this.api.issueRecoveryCode(this.recoveryPassword).subscribe({
      next: (result) => {
        this.busy.set(false);
        this.recoveryPassword = '';
        this.issuedRecoveryCode.set(result.code);
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  login(): void {
    this.clearMessages();
    this.busy.set(true);
    this.api.login(this.loginForm).subscribe({
      next: (user) => {
        this.busy.set(false);
        this.loginForm.password = '';
        this.enterWorkspace(user);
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

  openAccountSettings(): void {
    this.menuOpen.set(false);
    this.clearMessages();
    this.passwordForm = { current: '', replacement: '', confirmation: '' };
    this.accountSettings.set(true);
    window.scrollTo(0, 0);
  }

  closeAccountSettings(): void {
    this.issuedRecoveryCode.set('');
    this.recoveryPassword = '';
    this.passwordForm = { current: '', replacement: '', confirmation: '' };
    this.accountSettings.set(false);
    this.clearMessages();
  }

  changePassword(): void {
    this.clearMessages();
    if (this.passwordForm.replacement !== this.passwordForm.confirmation) {
      this.errorMessage.set('The new passwords do not match.');
      return;
    }
    this.busy.set(true);
    this.api.changePassword(this.passwordForm.current, this.passwordForm.replacement).subscribe({
      next: () => {
        this.sessionEnded.next();
        this.busy.set(false);
        this.passwordForm = { current: '', replacement: '', confirmation: '' };
        this.closeAccountSettings();
        this.user.set(null);
        this.myReports.set([]);
        this.authorityReports.set([]);
        this.visibleContact.set(null);
        this.contactLoading.set(null);
        this.authoritySummary.set(null);
        this.adminStaff.set([]);
        this.adminAnnouncements.set([]);
        this.auditEntries.set(null);
        this.clearSelectedPhoto();
        this.successMessage.set('Password changed. Sign in again.');
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  editAnnouncement(item: Announcement): void {
    this.editingAnnouncement.set(item.id);
    this.announcementEdit = { title: item.title, body: item.body };
  }

  saveAnnouncement(): void {
    const id = this.editingAnnouncement();
    if (id === null) return;
    this.clearMessages();
    this.busy.set(true);
    this.api.updateAnnouncement(id, this.announcementEdit.title, this.announcementEdit.body).subscribe({
      next: () => {
        this.busy.set(false);
        this.editingAnnouncement.set(null);
        this.announcementEdit = { title: '', body: '' };
        this.successMessage.set('Announcement updated.');
        this.loadAdminAnnouncements(this.announcementPage());
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  loadAudit(): void {
    this.api.adminAudit().subscribe({
      next: (entries) => this.auditEntries.set(entries),
      error: (error: unknown) => this.showError(error),
    });
  }

  auditActionLabel(action: string): string {
    const labels: Record<string, string> = {
      STAFF_CREATED: 'Staff created', STAFF_REACTIVATED: 'Staff reactivated',
      STAFF_DEACTIVATED: 'Staff deactivated', ANNOUNCEMENT_CREATED: 'Announcement created',
      ANNOUNCEMENT_PHOTOS_ADDED: 'Announcement photos added', ANNOUNCEMENT_PUBLISHED: 'Announcement published',
      ANNOUNCEMENT_HIDDEN: 'Announcement hidden', ANNOUNCEMENT_UPDATED: 'Announcement updated',
    };
    return this.t(labels[action] ?? action);
  }

  setStaffActive(staff: AdminStaff): void {
    const message = staff.active ? this.t('Deactivate this staff account?') : this.t('Reactivate this staff account?');
    if (!window.confirm(message)) return;
    this.clearMessages();
    this.busy.set(true);
    this.api.setStaffActive(staff.id, !staff.active).subscribe({
      next: () => {
        this.busy.set(false);
        this.successMessage.set('Staff account updated.');
        this.loadAdminData();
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
        this.closeAccountSettings();
        this.loadPublicAnnouncements(true);
        this.myReports.set([]);
        this.authorityReports.set([]);
        this.visibleContact.set(null);
        this.contactLoading.set(null);
        this.authoritySummary.set(null);
        this.historyByReference.set({});
        this.expandedHistoryReference.set(null);
        this.adminStaffForm = { username: '', fullName: '', password: '', authorityId: 0 };
        this.announcementForm = { authorityId: 0, title: '', body: '', credit: '', sourceUrl: '', license: '' };
        this.announcementFiles.set([]);
        this.clearAnnouncementPreviews();
        this.addingPhotosTo.set(null);
        this.adminAnnouncements.set([]);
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
    this.loadAdminAnnouncements(0);
    this.busy.set(true);
    this.api.adminAuthorities().pipe(takeUntil(this.sessionEnded)).subscribe({
      next: (authorities) => {
        this.adminAuthorities.set(authorities);
        if (!this.announcementForm.authorityId && authorities.length) this.announcementForm.authorityId = authorities[0].id;
        if (!this.adminStaffForm.authorityId && authorities.length) this.adminStaffForm.authorityId = authorities[0].id;
        this.api.adminStaff().pipe(takeUntil(this.sessionEnded)).subscribe({
          next: (staff) => { this.adminStaff.set(staff); this.busy.set(false); },
          error: (error: unknown) => this.fail(error),
        });
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  loadAdminAnnouncements(page: number): void {
    this.api.announcements(page, true).pipe(takeUntil(this.sessionEnded), timeout({ first: 20000 })).subscribe({
      next: (result) => {
        this.adminAnnouncements.set(result.content);
        this.announcementPage.set(page);
        this.announcementHasMore.set(result.hasMore);
      },
      error: (error: unknown) => this.showError(error),
    });
  }

  selectAnnouncementFiles(event: Event): void {
    const input = event.target as HTMLInputElement;
    const files = Array.from(input.files ?? []);
    this.clearAnnouncementPreviews();
    if (files.length > 10 || files.some((file) => !['image/jpeg', 'image/png'].includes(file.type) || file.size > MAX_PHOTO_BYTES)) {
      input.value = '';
      this.announcementFiles.set([]);
      this.errorMessage.set('Choose up to 10 JPEG or PNG photos, each at most 10 MiB.');
      return;
    }
    this.errorMessage.set('');
    this.announcementFiles.set(files);
    this.announcementPreviews.set(files.map((file) => URL.createObjectURL(file)));
  }

  private clearAnnouncementPreviews(): void {
    this.announcementPreviews().forEach((url) => URL.revokeObjectURL(url));
    this.announcementPreviews.set([]);
  }

  startAddingPhotos(item: Announcement | null, input: HTMLInputElement): void {
    this.addingPhotosTo.set(item);
    this.announcementForm.credit = '';
    this.announcementForm.sourceUrl = '';
    this.announcementForm.license = '';
    this.announcementFiles.set([]);
    this.clearAnnouncementPreviews();
    input.value = '';
    this.clearMessages();
    if (item) input.scrollIntoView({ block: 'center' });
  }

  publishAnnouncement(input: HTMLInputElement): void {
    if (this.busy() || !this.announcementFiles().length) return;
    this.clearMessages();
    const form = new FormData();
    const existing = this.addingPhotosTo();
    for (const [key, value] of Object.entries(this.announcementForm)) {
      if (!existing || ['credit', 'sourceUrl', 'license'].includes(key)) form.append(key, String(value));
    }
    for (const file of this.announcementFiles()) form.append('photos', file, file.name);
    this.busy.set(true);
    const request: Observable<unknown> = existing ? this.api.addAnnouncementPhotos(existing.id, form) : this.api.publishAnnouncement(form);
    request.pipe(timeout({ first: 120000 })).subscribe({
      next: () => {
        this.busy.set(false);
        this.announcementForm = { authorityId: 0, title: '', body: '', credit: '', sourceUrl: '', license: '' };
        this.announcementFiles.set([]);
        this.clearAnnouncementPreviews();
        input.value = '';
        this.addingPhotosTo.set(null);
        this.successMessage.set(existing ? 'Photos added to the announcement.' : 'Announcement published to the login preview.');
        this.loadAdminAnnouncements(0);
      },
      error: (error: unknown) => {
        this.busy.set(false);
        if (error instanceof TimeoutError) this.errorMessage.set('Upload timed out. Check the announcement list before publishing again.');
        else this.showError(error);
      },
    });
  }

  setAnnouncementPublished(item: Announcement): void {
    if (this.busy()) return;
    this.clearMessages();
    this.busy.set(true);
    this.api.setAnnouncementPublished(item.id, !item.published).subscribe({
      next: () => {
        this.busy.set(false);
        this.successMessage.set(item.published ? 'Announcement hidden from the login preview.' : 'Announcement published.');
        this.loadAdminAnnouncements(this.announcementPage());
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

  private invalidatePhotoCoordinates(): void {
    if (this.reportDraft.locationSource !== 'photo_metadata') return;
    this.reportDraft.latitude = null;
    this.reportDraft.longitude = null;
    this.reportDraft.locationSource = 'manual_entry';
    this.reportDraft.locationConfirmed = false;
  }

  private resetPhotoLocation(): void {
    this.photoLocationRequest++;
    this.photoLocation.set(null);
    this.photoLocationLoading.set(false);
    this.photoLocationNotice.set('');
  }

  readPhotoLocation(): void {
    const photo = this.selectedPhoto();
    if (!photo || this.photoLocationLoading() || this.busy()) return;
    this.resetPhotoLocation();
    const request = this.photoLocationRequest;
    this.photoLocationLoading.set(true);
    this.api.readPhotoLocation(photo).pipe(timeout({ first: 20000 })).subscribe({
      next: (result) => {
        if (request !== this.photoLocationRequest) return;
        this.photoLocationLoading.set(false);
        if (result.latitude === null || result.longitude === null) {
          this.photoLocationNotice.set('No GPS location was found in this photo. The camera or photo picker may have removed it. Enter coordinates manually if needed.');
        } else {
          this.photoLocation.set({ latitude: result.latitude, longitude: result.longitude });
        }
      },
      error: (error: unknown) => {
        if (request !== this.photoLocationRequest) return;
        this.photoLocationLoading.set(false);
        this.photoLocationNotice.set(error instanceof HttpErrorResponse && error.status === 403
          ? 'The server could not authorize the photo request. Sign in again and retry.'
          : 'The photo location could not be read. You can enter coordinates manually.');
      },
    });
  }

  usePhotoLocation(): void {
    const location = this.photoLocation();
    if (!location) return;
    this.reportDraft.latitude = location.latitude;
    this.reportDraft.longitude = location.longitude;
    this.reportDraft.locationSource = 'photo_metadata';
    this.reportDraft.locationAccuracyM = null;
    this.reportDraft.locationCapturedAt = '';
    this.reportDraft.locationConfirmed = false;
    this.resetPhotoLocation();
  }

  locationSourceLabel(source: string | null): string {
    if (source === 'manual_entry') return this.t('Manual entry');
    if (source === 'browser_geolocation') return this.t('Device location');
    if (source === 'photo_metadata') return this.t('Photo location');
    return this.t('Source unavailable');
  }

  useDeviceLocation(): void {
    this.clearMessages();
    if (!window.isSecureContext) {
      this.errorMessage.set('Device location requires HTTPS on your phone. Enter coordinates manually or use a secure connection.');
      return;
    }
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
      (error) => {
        this.busy.set(false);
        this.errorMessage.set(error.code === 1
          ? 'Location permission was denied. Check your browser permissions or enter coordinates manually.'
          : 'Location could not be obtained. Try again or enter coordinates manually.');
      },
      { enableHighAccuracy: true, timeout: 20000, maximumAge: 0 },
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
    if (this.reportDraft.locationSource !== 'manual_entry') {
      this.reportDraft.locationSource = 'manual_entry';
      this.reportDraft.locationAccuracyM = null;
      this.reportDraft.locationCapturedAt = '';
    }
  }

  createReport(form: NgForm): void {
    if (this.busy()) return;
    this.clearMessages();
    this.reportValidationMessage.set('');
    if (form.invalid) {
      form.control.markAllAsTouched();
      this.reportValidationMessage.set('Complete the required fields, confirm the location and agree to sharing before submitting.');
      setTimeout(() => this.reportFormElement?.nativeElement
        .querySelector<HTMLElement>('input.ng-invalid, select.ng-invalid, textarea.ng-invalid')?.focus());
      return;
    }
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
      contactConsent: this.reportDraft.contactConsent,
    };

    const signature = JSON.stringify(request);
    if (signature !== this.reportRequestSignature || !this.reportRequestKey) {
      this.reportRequestSignature = signature;
      // randomUUID is unavailable on ordinary LAN HTTP pages. getRandomValues
      // remains available in browsers that support Web Crypto in this context.
      const cryptoApi = globalThis.crypto;
      if (!cryptoApi?.getRandomValues) {
        this.errorMessage.set('This browser cannot create a secure report request. Use HTTPS or a supported browser.');
        return;
      }
      const bytes = cryptoApi.getRandomValues(new Uint8Array(16));
      bytes[6] = (bytes[6] & 0x0f) | 0x40;
      bytes[8] = (bytes[8] & 0x3f) | 0x80;
      const hex = Array.from(bytes, (byte) => byte.toString(16).padStart(2, '0')).join('');
      this.reportRequestKey = `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`;
    }
    this.busy.set(true);
    this.api.createReport(request, this.reportRequestKey).pipe(timeout({ first: 45000 })).subscribe({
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
      error: (error: unknown) => {
        if (error instanceof HttpErrorResponse && error.status === 409) {
          this.finishReportSubmission(reference);
          this.successMessage.set('This report already has a photo.');
        } else this.fail(error);
      },
    });
  }

  private finishReportSubmission(reference: string): void {
    this.busy.set(false);
    this.activeView = 'my-reports';
    this.reportRequestKey = '';
    this.reportRequestSignature = '';
    this.reportValidationMessage.set('');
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
    this.reportDraft.contactConsent = false;
    this.photoRetryReference.set(null);
    this.clearSelectedPhoto();
    this.myReportPage = 0;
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
    this.api.myReports(this.myReportPage, this.myReportPageSize).pipe(takeUntil(this.sessionEnded), timeout({ first: 20000 })).subscribe({
      next: (page) => {
        if (page.totalPages > 0 && this.myReportPage >= page.totalPages) {
          this.myReportPage = page.totalPages - 1;
          this.busy.set(false);
          this.loadMyReports();
          return;
        }
        if (page.totalPages === 0) this.myReportPage = 0;
        this.myReportTotalPages = page.totalPages;
        this.myReports.set(page.content);
        this.busy.set(false);
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  changeMyReportPage(page: number): void {
    if (this.busy() || page < 0 || page >= this.myReportTotalPages) return;
    this.myReportPage = page;
    this.loadMyReports();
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

  showReportContact(reference: string): void {
    if (this.visibleContact()?.reference === reference) {
      this.visibleContact.set(null);
      return;
    }
    if (this.contactLoading()) return;
    this.visibleContact.set(null);
    this.contactLoading.set(reference);
    this.api.reportContact(reference).pipe(takeUntil(this.sessionEnded), timeout({ first: 15000 })).subscribe({
      next: (contact) => {
        this.contactLoading.set(null);
        this.visibleContact.set({ reference, phone: contact.phoneNumber });
      },
      error: (error: unknown) => {
        this.contactLoading.set(null);
        if (error instanceof HttpErrorResponse && error.status === 404) {
          this.errorMessage.set('Contact information is unavailable.');
        } else this.showError(error);
      },
      complete: () => this.contactLoading.set(null),
    });
  }

  loadAuthorityReports(): void {
    this.api.authoritySummary().pipe(takeUntil(this.sessionEnded), timeout({ first: 20000 })).subscribe({
      next: (summary) => this.authoritySummary.set(summary),
      error: () => this.authoritySummary.set(null),
    });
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
    if (user.role !== 'ROLE_SUPERADMIN') this.loadCategories();
    if (user.role === 'ROLE_AUTHORITY_STAFF') this.loadAuthorityReports();
    else if (user.role === 'ROLE_RESIDENT') {
      this.myReportPage = 0;
      this.loadMyReports();
    }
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
      if (error.status === 401 && this.user()) {
        this.sessionEnded.next();
        this.user.set(null);
        this.closeAccountSettings();
        this.myReports.set([]);
        this.authorityReports.set([]);
        this.visibleContact.set(null);
        this.contactLoading.set(null);
        this.authoritySummary.set(null);
        this.adminStaff.set([]);
        this.adminAnnouncements.set([]);
        this.auditEntries.set(null);
        this.clearSelectedPhoto();
        this.errorMessage.set('Your session has ended. Sign in again.');
        return;
      }
      if (error.status === 502 || error.status === 503 || error.status === 504 || error.status === 0) {
        this.errorMessage.set('The service is temporarily unavailable. Please try again shortly.');
        return;
      }
      this.errorMessage.set(message || `Request failed (${error.status}). Please try again.`);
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

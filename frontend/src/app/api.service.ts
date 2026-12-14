import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { map, Observable, switchMap } from 'rxjs';

export type ReportStatus = 'SUBMITTED' | 'ACKNOWLEDGED' | 'IN_PROGRESS' | 'RESOLVED' | 'REJECTED';

export interface AuthUser {
  id: number;
  username: string;
  fullName: string | null;
  role: 'ROLE_RESIDENT' | 'ROLE_AUTHORITY_STAFF' | 'ROLE_SUPERADMIN';
  authorityId: number | null;
}

export interface ServiceCategory {
  code: string;
}

export interface AdminAuthority { id: number; code: string; name: string; serviceCategory: string; }
export interface AdminStaff { id: number; username: string; fullName: string; authorityId: number; authorityName: string; }

export interface ReportSummary {
  publicReference: string;
  serviceCategory: string;
  title: string;
  description: string;
  landmark: string;
  latitude: number | null;
  longitude: number | null;
  locationSource: string | null;
  status: ReportStatus | null;
  submittedAt: string | null;
  hasPhoto: boolean;
}

export interface ReportPage {
  content: ReportSummary[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface ReportHistoryEntry {
  previousStatus: ReportStatus | null;
  status: ReportStatus;
  actorType: 'RESIDENT' | 'AUTHORITY_STAFF' | 'AUTHORITY' | 'UNKNOWN';
  note: string | null;
  changedAt: string | null;
}

export interface CreateReportRequest {
  serviceCategory: string;
  title: string;
  description: string;
  landmark: string;
  latitude: number | null;
  longitude: number | null;
  locationSource: 'manual_entry' | 'browser_geolocation';
  locationAccuracyM: number | null;
  locationCapturedAt: string | null;
  locationConfirmed: boolean;
  sharingConsent: boolean;
  sharingConsentPolicyVersion: string;
}

export interface StatusUpdate {
  status: ReportStatus;
  note: string;
}

interface RegistrationRequest {
  phoneNumber: string;
  password: string;
  fullName: string;
}

interface QueueFilters {
  status: string;
  serviceCategory: string;
}

@Injectable({ providedIn: 'root' })
export class ApiService {
  constructor(private readonly http: HttpClient) {}

  me(): Observable<AuthUser> {
    return this.http.get<AuthUser>('/api/auth/me');
  }

  login(credentials: { username: string; password: string }): Observable<AuthUser> {
    return this.csrf().pipe(
      switchMap(() => this.http.post<AuthUser>('/api/auth/login', credentials)),
      switchMap((user) => this.csrf().pipe(map(() => user))),
    );
  }

  register(request: RegistrationRequest): Observable<unknown> {
    return this.csrf().pipe(switchMap(() => this.http.post('/api/auth/register', request)));
  }

  logout(): Observable<void> {
    return this.csrf().pipe(switchMap(() => this.http.post<void>('/api/auth/logout', {})));
  }

  categories(): Observable<ServiceCategory[]> {
    return this.http.get<ServiceCategory[]>('/api/reference/service-categories');
  }

  createReport(request: CreateReportRequest): Observable<ReportSummary> {
    return this.csrf().pipe(switchMap(() => this.http.post<ReportSummary>('/api/resident/reports', request)));
  }

  uploadReportPhoto(publicReference: string, photo: File): Observable<void> {
    const body = new FormData();
    body.append('photo', photo, photo.name);
    return this.csrf().pipe(
      switchMap(() => this.http.post<void>(`/api/resident/reports/${publicReference}/photo`, body)),
    );
  }

  myReports(): Observable<ReportPage> {
    return this.http.get<ReportPage>('/api/resident/reports/mine', {
      params: new HttpParams().set('page', 0).set('size', 10),
    });
  }

  authorityReports(filters: QueueFilters, page: number, size: number): Observable<ReportPage> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (filters.status) params = params.set('status', filters.status);
    if (filters.serviceCategory) params = params.set('serviceCategory', filters.serviceCategory);
    return this.http.get<ReportPage>('/api/authority/reports', { params });
  }

  updateStatus(publicReference: string, update: StatusUpdate): Observable<ReportSummary> {
    return this.csrf().pipe(
      switchMap(() => this.http.patch<ReportSummary>(`/api/authority/reports/${publicReference}/status`, update)),
    );
  }

  adminAuthorities(): Observable<AdminAuthority[]> { return this.http.get<AdminAuthority[]>('/api/admin/authorities'); }
  adminStaff(): Observable<AdminStaff[]> { return this.http.get<AdminStaff[]>('/api/admin/staff'); }
  createStaffAccount(request: { username: string; password: string; fullName: string; authorityId: number }): Observable<AdminStaff> {
    return this.csrf().pipe(switchMap(() => this.http.post<AdminStaff>('/api/admin/staff', request)));
  }

  reportHistory(publicReference: string, staffView: boolean): Observable<ReportHistoryEntry[]> {
    const rolePath = staffView ? 'authority' : 'resident';
    return this.http.get<ReportHistoryEntry[]>(`/api/${rolePath}/reports/${publicReference}/history`);
  }

  private csrf(): Observable<void> {
    return this.http.get<void>('/api/auth/csrf');
  }
}

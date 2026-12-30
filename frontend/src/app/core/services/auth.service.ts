import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';

export interface AuthResponse {
  token: string;
  userId: string;
  displayName: string;
  role: 'USER' | 'MERCHANT' | 'ADMIN';
}

export interface RegisterPayload {
  displayName: string;
  phone: string;
  email?: string;
  password: string;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);

  private readonly tokenSignal = signal<string | null>(localStorage.getItem('pb_token'));
  private readonly roleSignal = signal<string | null>(localStorage.getItem('pb_role'));
  private readonly nameSignal = signal<string | null>(localStorage.getItem('pb_name'));

  readonly isAuthenticated = computed(() => !!this.tokenSignal());
  readonly isMerchant = computed(() => this.roleSignal() === 'MERCHANT');
  readonly displayName = computed(() => this.nameSignal());

  getToken(): string | null {
    return this.tokenSignal();
  }

  login(phone: string, password: string): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>('/api/auth/login', { phone, password })
      .pipe(tap((res) => this.updateSession(res.token, res.role, res.displayName)));
  }

  register(payload: RegisterPayload): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>('/api/auth/register', payload)
      .pipe(tap((res) => this.updateSession(res.token, res.role, res.displayName)));
  }

  updateSession(token: string, role: string, displayName?: string): void {
    localStorage.setItem('pb_token', token);
    localStorage.setItem('pb_role', role);
    this.tokenSignal.set(token);
    this.roleSignal.set(role);

    if (displayName) {
      localStorage.setItem('pb_name', displayName);
      this.nameSignal.set(displayName);
    }
  }

  logout(): void {
    /*this.storeSummary.set({
      pendingCount: 0,
      completedCount: 0,
      walletTotal: 0,
      currency: 'MZN',
    });*/
    localStorage.removeItem('pb_token');
    localStorage.removeItem('pb_role');
    localStorage.removeItem('pb_name');
    this.tokenSignal.set(null);
    this.roleSignal.set(null);
    this.nameSignal.set(null);
    this.router.navigate(['/feed']);
  }
}

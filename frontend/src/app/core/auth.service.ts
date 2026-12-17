import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { environment } from '../../environments/environment';
import { CurrentEmployee, EmployeeSummary, LoginResponse } from './models';

const TOKEN_KEY = 'vehicle-rental.token';
const EMPLOYEE_KEY = 'vehicle-rental.employee';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly api = environment.apiBaseUrl;

  readonly employee = signal<EmployeeSummary | null>(this.readEmployee());
  readonly isAuthenticated = computed(() => this.token() !== null);
  private readonly tokenSignal = signal<string | null>(
    localStorage.getItem(TOKEN_KEY),
  );

  token(): string | null {
    return this.tokenSignal();
  }

  login(username: string, password: string): Observable<LoginResponse> {
    return this.http
      .post<LoginResponse>(`${this.api}/auth/login`, { username, password })
      .pipe(
        tap((response) => {
          localStorage.setItem(TOKEN_KEY, response.accessToken);
          localStorage.setItem(EMPLOYEE_KEY, JSON.stringify(response.employee));
          this.tokenSignal.set(response.accessToken);
          this.employee.set(response.employee);
        }),
      );
  }

  me(): Observable<CurrentEmployee> {
    return this.http.get<CurrentEmployee>(`${this.api}/auth/me`);
  }

  logout(): void {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(EMPLOYEE_KEY);
    this.tokenSignal.set(null);
    this.employee.set(null);
  }

  private readEmployee(): EmployeeSummary | null {
    try {
      const raw = localStorage.getItem(EMPLOYEE_KEY);
      return raw ? (JSON.parse(raw) as EmployeeSummary) : null;
    } catch {
      return null;
    }
  }
}

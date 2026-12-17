import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { apiErrorMessage } from '../core/api-error';
import { AuthService } from '../core/auth.service';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule],
  template: `
    <main class="login-page">
      <section class="login-card">
        <div class="brand">
          <span class="brand-mark">RV</span>
          <div>
            <h1>Renta de Vehículos</h1>
            <p>Acceso para empleados</p>
          </div>
        </div>

        @if (error()) {
          <div class="alert error" role="alert">{{ error() }}</div>
        }

        <form [formGroup]="form" (ngSubmit)="submit()" novalidate>
          <label class="field">
            Usuario
            <input type="text" formControlName="username" autocomplete="username"
                   placeholder="empleado" />
            @if (form.controls.username.touched && form.controls.username.invalid) {
              <span class="field-error">El usuario es obligatorio.</span>
            }
          </label>

          <label class="field">
            Contraseña
            <input type="password" formControlName="password"
                   autocomplete="current-password" placeholder="••••••••" />
            @if (form.controls.password.touched && form.controls.password.invalid) {
              <span class="field-error">La contraseña es obligatoria.</span>
            }
          </label>

          <button type="submit" class="submit" [disabled]="loading()">
            {{ loading() ? 'Ingresando…' : 'Ingresar' }}
          </button>
        </form>

        <p class="demo">
          Usuario de prueba: <strong>empleado</strong> /
          <strong>Empleado123!</strong>
        </p>
      </section>
    </main>
  `,
  styles: `
    .login-page {
      min-height: 100vh;
      display: grid;
      place-items: center;
      padding: 1.25rem;
      background: linear-gradient(145deg, #0e3d21, #14532d 55%, #166534);
    }
    .login-card {
      width: min(420px, 100%);
      background: #fff;
      border-radius: 16px;
      box-shadow: 0 24px 60px rgb(0 0 0 / 0.28);
      padding: 2rem;
    }
    .brand { display: flex; gap: 0.8rem; align-items: center; margin-bottom: 1.5rem; }
    .brand-mark {
      background: #16a34a; color: #fff; font-weight: 800;
      border-radius: 12px; padding: 0.65rem 0.7rem;
    }
    .brand h1 { font-size: 1.35rem; margin: 0; }
    .brand p { color: #64748b; margin: 0; }
    form { display: flex; flex-direction: column; gap: 1rem; }
    .submit { width: 100%; padding: 0.75rem; }
    .demo { color: #64748b; font-size: 0.88rem; margin: 1.25rem 0 0; text-align: center; }
  `,
})
export class Login {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);

  protected readonly form = this.fb.nonNullable.group({
    username: ['', Validators.required],
    password: ['', Validators.required],
  });

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.loading.set(true);
    this.error.set(null);
    const { username, password } = this.form.getRawValue();
    this.auth.login(username.trim(), password).subscribe({
      next: () => {
        this.loading.set(false);
        void this.router.navigate(['/']);
      },
      error: (error: unknown) => {
        this.loading.set(false);
        this.error.set(apiErrorMessage(error));
      },
    });
  }
}

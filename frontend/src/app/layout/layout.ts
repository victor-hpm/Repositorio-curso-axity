import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth.service';

@Component({
  selector: 'app-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <div class="shell">
      <aside class="sidebar">
        <div class="brand">
          <span class="brand-mark">RV</span>
          <div>
            <strong>Renta de Vehículos</strong>
            <small>Panel del empleado</small>
          </div>
        </div>

        <nav>
          <a routerLink="/" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }">Resumen</a>
          <a routerLink="/clientes" routerLinkActive="active">Clientes</a>
          <a routerLink="/categorias" routerLinkActive="active">Categorías</a>
          <a routerLink="/vehiculos" routerLinkActive="active">Vehículos</a>
          <a routerLink="/rentas" routerLinkActive="active">Rentas</a>
          <a routerLink="/reportes" routerLinkActive="active">Reportes</a>
        </nav>

        <div class="user-box">
          @if (auth.employee(); as employee) {
            <strong>{{ employee.fullName }}</strong>
            <small>{{ employee.username }} · {{ employee.role }}</small>
          }
          <button type="button" class="secondary small" (click)="logout()">
            Cerrar sesión
          </button>
        </div>
      </aside>

      <main class="content">
        <router-outlet />
      </main>
    </div>
  `,
  styles: `
    .shell { display: flex; min-height: 100vh; }
    .sidebar {
      width: 248px;
      flex: 0 0 248px;
      background: #0e3d21;
      color: #e7f4ec;
      display: flex;
      flex-direction: column;
      padding: 1.25rem 1rem;
      position: sticky;
      top: 0;
      height: 100vh;
    }
    .brand { display: flex; gap: 0.7rem; align-items: center; margin-bottom: 1.75rem; }
    .brand-mark {
      background: #16a34a;
      color: #fff;
      font-weight: 800;
      border-radius: 10px;
      padding: 0.45rem 0.55rem;
      letter-spacing: 0.03em;
    }
    .brand strong { display: block; line-height: 1.2; }
    .brand small, .user-box small { color: #a7c9b4; display: block; }
    nav { display: flex; flex-direction: column; gap: 0.3rem; flex: 1; }
    nav a {
      color: #d9ecdf;
      text-decoration: none;
      font-weight: 600;
      padding: 0.6rem 0.75rem;
      border-radius: 9px;
    }
    nav a:hover { background: rgb(255 255 255 / 0.08); }
    nav a.active { background: #16a34a; color: #fff; }
    .user-box {
      border-top: 1px solid rgb(255 255 255 / 0.16);
      padding-top: 1rem;
      display: flex;
      flex-direction: column;
      gap: 0.45rem;
      align-items: flex-start;
    }
    .content { flex: 1; min-width: 0; padding: 1.75rem; max-width: 1240px; margin: 0 auto; width: 100%; }
    @media (max-width: 820px) {
      .shell { flex-direction: column; }
      .sidebar { width: 100%; flex: none; height: auto; position: static; }
      nav { flex-direction: row; flex-wrap: wrap; }
      .content { padding: 1rem; }
    }
  `,
})
export class Layout {
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  logout(): void {
    this.auth.logout();
    void this.router.navigate(['/login']);
  }
}

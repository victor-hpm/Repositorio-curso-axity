import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { apiErrorMessage } from '../core/api-error';
import { ApiService } from '../core/api.service';
import {
  RENTAL_STATUS_LABELS,
  Rental,
  RentalStatus,
  ReportSummary,
  VehicleAvailability,
} from '../core/models';

function isoDate(date: Date): string {
  return date.toISOString().slice(0, 10);
}

@Component({
  selector: 'app-reports',
  imports: [ReactiveFormsModule, CurrencyPipe, DatePipe],
  template: `
    <div class="page-head">
      <div>
        <h1>Reportes</h1>
        <p class="subtitle">
          El periodo se filtra por la fecha de inicio de la renta. Los ingresos
          confirmados son solo rentas devueltas.
        </p>
      </div>
    </div>

    @if (error()) { <div class="alert error" role="alert">{{ error() }}</div> }

    <section class="card">
      <form [formGroup]="periodForm" (ngSubmit)="applyPeriod()">
        <div class="toolbar" style="margin-bottom: 0">
          <label class="field">
            Desde
            <input type="date" formControlName="from" />
          </label>
          <label class="field">
            Hasta
            <input type="date" formControlName="to" />
          </label>
          <label class="field">
            Estado (listado)
            <select formControlName="status">
              <option value="">Todas</option>
              <option value="ACTIVE">Activas</option>
              <option value="RETURNED">Devueltas</option>
              <option value="CANCELLED">Canceladas</option>
            </select>
          </label>
          <button type="submit" [disabled]="loading()">Aplicar periodo</button>
          <button type="button" class="secondary" (click)="clearPeriod()">Todo el historial</button>
        </div>
      </form>
    </section>

    @if (loading()) {
      <div class="card loading">Cargando reportes…</div>
    } @else {
      @if (summary(); as s) {
        <section class="stats">
          <article class="stat">
            <div class="label">Rentas del periodo</div>
            <div class="value">{{ s.totalRentals }}</div>
            <div class="note">
              {{ s.activeRentals }} activas · {{ s.returnedRentals }} devueltas ·
              {{ s.cancelledRentals }} canceladas
            </div>
          </article>
          <article class="stat">
            <div class="label">Ingresos confirmados</div>
            <div class="value">{{ s.returnedRevenue | currency: 'MXN' }}</div>
            <div class="note">Solo rentas devueltas</div>
          </article>
          <article class="stat">
            <div class="label">Monto proyectado</div>
            <div class="value">{{ s.activeProjectedAmount | currency: 'MXN' }}</div>
            <div class="note">Rentas activas, aún no cobrado</div>
          </article>
          <article class="stat">
            <div class="label">Días facturados</div>
            <div class="value">{{ s.billedDays }}</div>
            <div class="note">Sin contar canceladas</div>
          </article>
        </section>
      }

      <section class="card">
        <h2>Rentas del periodo</h2>
        @if (periodRentals().length === 0) {
          <div class="empty">No hay rentas en el periodo seleccionado.</div>
        } @else {
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>#</th><th>Cliente</th><th>Vehículo</th><th>Inicio</th>
                  <th>Días</th><th>Total</th><th>Estado</th>
                </tr>
              </thead>
              <tbody>
                @for (rental of periodRentals(); track rental.id) {
                  <tr>
                    <td>{{ rental.id }}</td>
                    <td>{{ rental.customerName }}</td>
                    <td>
                      {{ rental.vehicleDescription }}
                      <div class="sub">{{ rental.licensePlate }}</div>
                    </td>
                    <td>{{ rental.startDate | date: 'dd/MM/yyyy' }}</td>
                    <td>{{ rental.billedDays }}</td>
                    <td>{{ rental.totalAmount | currency: 'MXN' }}</td>
                    <td>
                      <span class="badge" [class]="badgeClass(rental.status)">
                        {{ statusLabels[rental.status] }}
                      </span>
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
          <div class="pagination">
            <span>{{ totalElements() }} rentas · Página {{ page() + 1 }} de {{ totalPages() || 1 }}</span>
            <button type="button" class="secondary small" [disabled]="page() === 0" (click)="changePage(-1)">Anterior</button>
            <button type="button" class="secondary small" [disabled]="page() + 1 >= totalPages()" (click)="changePage(1)">Siguiente</button>
          </div>
        }
      </section>

      <section class="card">
        <h2>Rentas activas</h2>
        @if (activeRentals().length === 0) {
          <div class="empty">No hay rentas activas.</div>
        } @else {
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Cliente</th><th>Vehículo</th><th>Inicio</th>
                  <th>Devolución planeada</th><th>Total</th>
                </tr>
              </thead>
              <tbody>
                @for (rental of activeRentals(); track rental.id) {
                  <tr>
                    <td>{{ rental.customerName }}</td>
                    <td>
                      {{ rental.vehicleDescription }}
                      <div class="sub">{{ rental.licensePlate }}</div>
                    </td>
                    <td>{{ rental.startDate | date: 'dd/MM/yyyy' }}</td>
                    <td>{{ rental.plannedEndDate | date: 'dd/MM/yyyy' }}</td>
                    <td>{{ rental.totalAmount | currency: 'MXN' }}</td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        }
      </section>

      @if (availability(); as a) {
        <section class="card">
          <h2>Disponibilidad actual</h2>
          <section class="stats" style="margin-bottom: 1rem">
            <article class="stat">
              <div class="label">Disponibles</div>
              <div class="value">{{ a.available }}</div>
            </article>
            <article class="stat">
              <div class="label">Rentados</div>
              <div class="value">{{ a.rented }}</div>
            </article>
            <article class="stat">
              <div class="label">En mantenimiento</div>
              <div class="value">{{ a.maintenance }}</div>
            </article>
            <article class="stat">
              <div class="label">Fuera de servicio</div>
              <div class="value">{{ a.outOfService }}</div>
            </article>
          </section>
          @if (a.availableVehicles.length === 0) {
            <div class="empty">No hay vehículos disponibles.</div>
          } @else {
            <div class="table-wrap">
              <table>
                <thead>
                  <tr><th>Vehículo</th><th>Categoría</th><th>Placas</th><th>Tarifa diaria</th></tr>
                </thead>
                <tbody>
                  @for (vehicle of a.availableVehicles; track vehicle.id) {
                    <tr>
                      <td>{{ vehicle.brand }} {{ vehicle.model }} {{ vehicle.modelYear }}</td>
                      <td>{{ vehicle.categoryName }}</td>
                      <td>{{ vehicle.licensePlate }}</td>
                      <td>{{ vehicle.dailyRate | currency: 'MXN' }}</td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          }
        </section>
      }
    }
  `,
})
export class Reports implements OnInit {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);

  protected readonly statusLabels = RENTAL_STATUS_LABELS;
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly summary = signal<ReportSummary | null>(null);
  protected readonly periodRentals = signal<Rental[]>([]);
  protected readonly activeRentals = signal<Rental[]>([]);
  protected readonly availability = signal<VehicleAvailability | null>(null);
  protected readonly page = signal(0);
  protected readonly totalPages = signal(0);
  protected readonly totalElements = signal(0);

  protected readonly periodForm = this.fb.nonNullable.group({
    from: [isoDate(new Date(new Date().getFullYear(), new Date().getMonth(), 1))],
    to: [isoDate(new Date())],
    status: ['' as RentalStatus | ''],
  });

  ngOnInit(): void {
    this.load();
  }

  protected badgeClass(status: RentalStatus): string {
    switch (status) {
      case 'ACTIVE': return 'badge info';
      case 'RETURNED': return 'badge ok';
      default: return 'badge muted';
    }
  }

  applyPeriod(): void {
    this.page.set(0);
    this.load();
  }

  clearPeriod(): void {
    this.periodForm.reset({ from: '', to: '', status: '' });
    this.page.set(0);
    this.load();
  }

  changePage(delta: number): void {
    this.page.update((p) => Math.max(0, p + delta));
    this.loadRentalsOnly();
  }

  private load(): void {
    const { from, to, status } = this.periodForm.getRawValue();
    if (from && to && to < from) {
      this.error.set('La fecha final no puede ser anterior a la inicial.');
      return;
    }
    this.loading.set(true);
    this.error.set(null);
    forkJoin({
      summary: this.api.reportSummary(from || undefined, to || undefined),
      rentals: this.api.reportRentals(
        from || undefined,
        to || undefined,
        status,
        this.page(),
        10,
      ),
      active: this.api.activeRentals(0, 20),
      availability: this.api.vehicleAvailability(),
    }).subscribe({
      next: ({ summary, rentals, active, availability }) => {
        this.summary.set(summary);
        this.periodRentals.set(rentals.content);
        this.totalPages.set(rentals.totalPages);
        this.totalElements.set(rentals.totalElements);
        this.activeRentals.set(active.content);
        this.availability.set(availability);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.error.set(apiErrorMessage(error));
        this.loading.set(false);
      },
    });
  }

  private loadRentalsOnly(): void {
    const { from, to, status } = this.periodForm.getRawValue();
    this.api
      .reportRentals(from || undefined, to || undefined, status, this.page(), 10)
      .subscribe({
        next: (rentals) => {
          this.periodRentals.set(rentals.content);
          this.totalPages.set(rentals.totalPages);
          this.totalElements.set(rentals.totalElements);
        },
        error: (error: unknown) => this.error.set(apiErrorMessage(error)),
      });
  }
}

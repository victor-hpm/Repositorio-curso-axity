import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { apiErrorMessage } from '../core/api-error';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import {
  RENTAL_STATUS_LABELS,
  Rental,
  ReportSummary,
  VehicleAvailability,
} from '../core/models';

@Component({
  selector: 'app-dashboard',
  imports: [CurrencyPipe, DatePipe, RouterLink],
  template: `
    <div class="page-head">
      <div>
        <h1>Resumen</h1>
        <p class="subtitle">
          Hola{{ auth.employee() ? ', ' + auth.employee()!.fullName : '' }}.
          Esto es lo que está pasando en la agencia.
        </p>
      </div>
      <a class="btn" routerLink="/rentas">Nueva renta</a>
    </div>

    @if (error()) {
      <div class="alert error" role="alert">{{ error() }}</div>
    }

    @if (loading()) {
      <div class="card loading">Cargando resumen…</div>
    } @else if (summary(); as s) {
      <section class="stats">
        <article class="stat">
          <div class="label">Rentas activas</div>
          <div class="value">{{ s.activeRentals }}</div>
          <div class="note">Monto proyectado: {{ s.activeProjectedAmount | currency: 'MXN' }}</div>
        </article>
        <article class="stat">
          <div class="label">Ingresos confirmados</div>
          <div class="value">{{ s.returnedRevenue | currency: 'MXN' }}</div>
          <div class="note">{{ s.returnedRentals }} rentas devueltas</div>
        </article>
        <article class="stat">
          <div class="label">Vehículos disponibles</div>
          <div class="value">{{ availability()?.available ?? 0 }}</div>
          <div class="note">
            de {{ availability()?.totalVehicles ?? 0 }} en la flotilla ·
            {{ availability()?.rented ?? 0 }} rentados ·
            {{ availability()?.maintenance ?? 0 }} en mantenimiento
          </div>
        </article>
        <article class="stat">
          <div class="label">Días facturados</div>
          <div class="value">{{ s.billedDays }}</div>
          <div class="note">{{ s.totalRentals }} rentas en total</div>
        </article>
      </section>

      <section class="card">
        <div class="section-head">
          <h2>Rentas activas</h2>
          <a routerLink="/rentas">Ver todas las rentas</a>
        </div>
        @if (activeRentals().length === 0) {
          <div class="empty">No hay rentas activas en este momento.</div>
        } @else {
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Cliente</th><th>Vehículo</th><th>Inicio</th>
                  <th>Devolución planeada</th><th>Total</th><th>Estado</th>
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
                    <td><span class="badge info">{{ statusLabels[rental.status] }}</span></td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        }
      </section>

      <section class="card">
        <div class="section-head">
          <h2>Vehículos disponibles</h2>
          <a routerLink="/vehiculos">Administrar vehículos</a>
        </div>
        @if ((availability()?.availableVehicles?.length ?? 0) === 0) {
          <div class="empty">No hay vehículos disponibles.</div>
        } @else {
          <div class="table-wrap">
            <table>
              <thead>
                <tr><th>Vehículo</th><th>Categoría</th><th>Placas</th><th>Tarifa diaria</th></tr>
              </thead>
              <tbody>
                @for (vehicle of availability()!.availableVehicles; track vehicle.id) {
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
  `,
  styles: `
    .section-head {
      display: flex; justify-content: space-between; align-items: center;
      gap: 1rem; margin-bottom: 0.5rem; flex-wrap: wrap;
    }
    .section-head h2 { margin: 0; }
  `,
})
export class Dashboard implements OnInit {
  protected readonly auth = inject(AuthService);
  private readonly api = inject(ApiService);

  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly summary = signal<ReportSummary | null>(null);
  protected readonly availability = signal<VehicleAvailability | null>(null);
  protected readonly activeRentals = signal<Rental[]>([]);
  protected readonly statusLabels = RENTAL_STATUS_LABELS;

  ngOnInit(): void {
    forkJoin({
      summary: this.api.reportSummary(),
      availability: this.api.vehicleAvailability(),
      active: this.api.activeRentals(0, 10),
    }).subscribe({
      next: ({ summary, availability, active }) => {
        this.summary.set(summary);
        this.availability.set(availability);
        this.activeRentals.set(active.content);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.error.set(apiErrorMessage(error));
        this.loading.set(false);
      },
    });
  }
}

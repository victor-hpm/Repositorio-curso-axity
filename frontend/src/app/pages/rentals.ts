import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { apiErrorMessage } from '../core/api-error';
import { ApiService } from '../core/api.service';
import {
  Customer,
  RENTAL_STATUS_LABELS,
  Rental,
  RentalStatus,
  Vehicle,
} from '../core/models';

function isoDate(date: Date): string {
  return date.toISOString().slice(0, 10);
}

function addDays(date: Date, days: number): Date {
  const copy = new Date(date);
  copy.setDate(copy.getDate() + days);
  return copy;
}

@Component({
  selector: 'app-rentals',
  imports: [ReactiveFormsModule, CurrencyPipe, DatePipe],
  template: `
    <div class="page-head">
      <div>
        <h1>Rentas</h1>
        <p class="subtitle">Registro de rentas, devoluciones y cancelaciones.</p>
      </div>
      <button type="button" (click)="startCreate()">Nueva renta</button>
    </div>

    @if (error()) { <div class="alert error" role="alert">{{ error() }}</div> }
    @if (success()) { <div class="alert success" role="status">{{ success() }}</div> }

    @if (createVisible()) {
      <section class="card">
        <h2>Nueva renta</h2>
        <form [formGroup]="createForm" (ngSubmit)="create()" novalidate>
          <div class="form-grid">
            <label class="field">
              Cliente
              <select formControlName="customerId">
                <option [ngValue]="null" disabled>Selecciona un cliente</option>
                @for (customer of customers(); track customer.id) {
                  <option [ngValue]="customer.id">{{ customer.fullName }} · {{ customer.phone }}</option>
                }
              </select>
              @if (createInvalid('customerId')) {
                <span class="field-error">El cliente es obligatorio.</span>
              }
            </label>
            <label class="field">
              Vehículo disponible
              <select formControlName="vehicleId">
                <option [ngValue]="null" disabled>Selecciona un vehículo</option>
                @for (vehicle of availableVehicles(); track vehicle.id) {
                  <option [ngValue]="vehicle.id">
                    {{ vehicle.brand }} {{ vehicle.model }} {{ vehicle.modelYear }}
                    ({{ vehicle.licensePlate }}) · {{ vehicle.dailyRate | currency: 'MXN' }}/día
                  </option>
                }
              </select>
              @if (createInvalid('vehicleId')) {
                <span class="field-error">El vehículo es obligatorio.</span>
              }
              @if (availableVehicles().length === 0) {
                <span class="hint">No hay vehículos disponibles en este momento.</span>
              }
            </label>
            <label class="field">
              Fecha de inicio
              <input type="date" formControlName="startDate" />
              @if (createInvalid('startDate')) {
                <span class="field-error">La fecha de inicio es obligatoria.</span>
              }
            </label>
            <label class="field">
              Devolución planeada
              <input type="date" formControlName="plannedEndDate" />
              @if (createInvalid('plannedEndDate')) {
                <span class="field-error">La fecha planeada es obligatoria.</span>
              }
              @if (dateRangeInvalid()) {
                <span class="field-error">Debe ser posterior a la fecha de inicio.</span>
              }
            </label>
            <label class="field full">
              Condición inicial del vehículo
              <textarea formControlName="initialCondition" rows="2" maxlength="2000"
                        placeholder="Sin daños visibles, tanque lleno…"></textarea>
              @if (createInvalid('initialCondition')) {
                <span class="field-error">La condición inicial es obligatoria.</span>
              }
            </label>
          </div>

          @if (estimate(); as est) {
            <div class="alert info" style="margin-top: 1rem">
              Total estimado: <strong>{{ est.total | currency: 'MXN' }}</strong>
              ({{ est.days }} {{ est.days === 1 ? 'día' : 'días' }} ×
              {{ est.rate | currency: 'MXN' }}). El total final se recalcula
              al devolver según los días reales, sin multa por retraso.
            </div>
          }

          <div class="form-actions">
            <button type="submit" [disabled]="saving()">
              {{ saving() ? 'Registrando…' : 'Registrar renta' }}
            </button>
            <button type="button" class="secondary" (click)="createVisible.set(false)">Cancelar</button>
          </div>
        </form>
      </section>
    }

    @if (returning(); as rental) {
      <section class="card">
        <h2>Registrar devolución</h2>
        <p>
          Renta #{{ rental.id }} · {{ rental.customerName }} ·
          {{ rental.vehicleDescription }} ({{ rental.licensePlate }}) ·
          inicio {{ rental.startDate | date: 'dd/MM/yyyy' }},
          devolución planeada {{ rental.plannedEndDate | date: 'dd/MM/yyyy' }},
          tarifa {{ rental.appliedDailyRate | currency: 'MXN' }}/día.
        </p>
        <form [formGroup]="returnForm" (ngSubmit)="registerReturn()" novalidate>
          <div class="form-grid">
            <label class="field">
              Fecha real de devolución
              <input type="date" formControlName="actualReturnDate" />
              @if (returnInvalid('actualReturnDate')) {
                <span class="field-error">La fecha de devolución es obligatoria.</span>
              }
            </label>
            <label class="field">
              Condición final
              <input type="text" formControlName="finalCondition" maxlength="2000"
                     placeholder="Sin daños visibles" />
              @if (returnInvalid('finalCondition')) {
                <span class="field-error">La condición final es obligatoria.</span>
              }
            </label>
            <label class="field">
              Observaciones
              <input type="text" formControlName="returnObservations" maxlength="2000" />
            </label>
            <label class="checkbox">
              <input type="checkbox" formControlName="hasIssues" />
              Regresa con fallas (pasa a mantenimiento)
            </label>
          </div>
          <div class="form-actions">
            <button type="submit" [disabled]="saving()">
              {{ saving() ? 'Registrando…' : 'Confirmar devolución' }}
            </button>
            <button type="button" class="secondary" (click)="returning.set(null)">Cancelar</button>
          </div>
        </form>
      </section>
    }

    <section class="card">
      <div class="toolbar">
        <label class="field">
          Estado
          <select [value]="statusFilter()" (change)="onStatus($any($event.target).value)">
            <option value="">Todas</option>
            <option value="ACTIVE">Activas</option>
            <option value="RETURNED">Devueltas</option>
            <option value="CANCELLED">Canceladas</option>
          </select>
        </label>
      </div>

      @if (loading()) {
        <div class="loading">Cargando rentas…</div>
      } @else if (rentals().length === 0) {
        <div class="empty">No se encontraron rentas.</div>
      } @else {
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>#</th><th>Cliente</th><th>Vehículo</th><th>Periodo</th>
                <th>Días</th><th>Total</th><th>Estado</th><th>Acciones</th>
              </tr>
            </thead>
            <tbody>
              @for (rental of rentals(); track rental.id) {
                <tr>
                  <td>{{ rental.id }}</td>
                  <td>
                    {{ rental.customerName }}
                    <div class="sub">Empleado: {{ rental.employeeName }}</div>
                  </td>
                  <td>
                    {{ rental.vehicleDescription }}
                    <div class="sub">{{ rental.licensePlate }}</div>
                  </td>
                  <td>
                    {{ rental.startDate | date: 'dd/MM/yyyy' }} →
                    {{ rental.plannedEndDate | date: 'dd/MM/yyyy' }}
                    @if (rental.actualReturnDate) {
                      <div class="sub">Devuelto: {{ rental.actualReturnDate | date: 'dd/MM/yyyy' }}</div>
                    }
                  </td>
                  <td>{{ rental.billedDays }}</td>
                  <td>{{ rental.totalAmount | currency: 'MXN' }}</td>
                  <td>
                    <span class="badge" [class]="badgeClass(rental.status)">
                      {{ statusLabels[rental.status] }}
                    </span>
                  </td>
                  <td>
                    @if (rental.status === 'ACTIVE') {
                      <div class="row-actions">
                        <button type="button" class="small" (click)="startReturn(rental)">Devolver</button>
                        <button type="button" class="danger small" (click)="cancel(rental)">Cancelar</button>
                      </div>
                    } @else {
                      <span class="sub">—</span>
                    }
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
  `,
})
export class Rentals implements OnInit {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);

  protected readonly statusLabels = RENTAL_STATUS_LABELS;
  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly success = signal<string | null>(null);
  protected readonly rentals = signal<Rental[]>([]);
  protected readonly customers = signal<Customer[]>([]);
  protected readonly availableVehicles = signal<Vehicle[]>([]);
  protected readonly statusFilter = signal<RentalStatus | ''>('');
  protected readonly page = signal(0);
  protected readonly totalPages = signal(0);
  protected readonly totalElements = signal(0);
  protected readonly createVisible = signal(false);
  protected readonly returning = signal<Rental | null>(null);

  protected readonly createForm = this.fb.group({
    customerId: [null as number | null, Validators.required],
    vehicleId: [null as number | null, Validators.required],
    startDate: [isoDate(new Date()), Validators.required],
    plannedEndDate: [isoDate(addDays(new Date(), 3)), Validators.required],
    initialCondition: ['Sin daños visibles', [Validators.required, Validators.maxLength(2000)]],
  });

  protected readonly returnForm = this.fb.nonNullable.group({
    actualReturnDate: [isoDate(new Date()), Validators.required],
    finalCondition: ['Sin daños visibles', [Validators.required, Validators.maxLength(2000)]],
    returnObservations: ['', Validators.maxLength(2000)],
    hasIssues: [false],
  });

  private readonly formTick = signal(0);

  protected readonly estimate = computed(() => {
    this.formTick();
    const value = this.createForm.getRawValue();
    const vehicle = this.availableVehicles().find((v) => v.id === value.vehicleId);
    if (!vehicle || !value.startDate || !value.plannedEndDate) return null;
    const days = Math.round(
      (Date.parse(value.plannedEndDate) - Date.parse(value.startDate)) / 86_400_000,
    );
    if (days <= 0) return null;
    return { days, rate: vehicle.dailyRate, total: days * vehicle.dailyRate };
  });

  protected readonly dateRangeInvalid = computed(() => {
    this.formTick();
    const { startDate, plannedEndDate } = this.createForm.getRawValue();
    return !!startDate && !!plannedEndDate && plannedEndDate <= startDate;
  });

  ngOnInit(): void {
    this.createForm.valueChanges.subscribe(() =>
      this.formTick.update((n) => n + 1),
    );
    this.load();
    this.loadOptions();
  }

  protected createInvalid(field: keyof typeof this.createForm.controls): boolean {
    const control = this.createForm.controls[field];
    return control.touched && control.invalid;
  }

  protected returnInvalid(field: keyof typeof this.returnForm.controls): boolean {
    const control = this.returnForm.controls[field];
    return control.touched && control.invalid;
  }

  protected badgeClass(status: RentalStatus): string {
    switch (status) {
      case 'ACTIVE': return 'badge info';
      case 'RETURNED': return 'badge ok';
      default: return 'badge muted';
    }
  }

  onStatus(value: string): void {
    this.statusFilter.set(value as RentalStatus | '');
    this.page.set(0);
    this.load();
  }

  changePage(delta: number): void {
    this.page.update((p) => Math.max(0, p + delta));
    this.load();
  }

  startCreate(): void {
    this.returning.set(null);
    this.createVisible.set(true);
    this.clearMessages();
    this.loadOptions();
  }

  create(): void {
    if (this.createForm.invalid || this.dateRangeInvalid()) {
      this.createForm.markAllAsTouched();
      if (this.dateRangeInvalid()) {
        this.error.set('La fecha planeada de devolución debe ser posterior a la fecha de inicio.');
      }
      return;
    }
    this.saving.set(true);
    this.clearMessages();
    const value = this.createForm.getRawValue();
    this.api
      .createRental({
        customerId: value.customerId!,
        vehicleId: value.vehicleId!,
        startDate: value.startDate!,
        plannedEndDate: value.plannedEndDate!,
        initialCondition: value.initialCondition!.trim(),
      })
      .subscribe({
        next: (rental) => {
          this.saving.set(false);
          this.success.set(
            `Renta #${rental.id} registrada: ${rental.vehicleDescription} para ${rental.customerName}.`,
          );
          this.createVisible.set(false);
          this.createForm.reset({
            customerId: null,
            vehicleId: null,
            startDate: isoDate(new Date()),
            plannedEndDate: isoDate(addDays(new Date(), 3)),
            initialCondition: 'Sin daños visibles',
          });
          this.load();
          this.loadOptions();
        },
        error: (error: unknown) => {
          this.saving.set(false);
          this.error.set(apiErrorMessage(error));
        },
      });
  }

  startReturn(rental: Rental): void {
    this.createVisible.set(false);
    this.returning.set(rental);
    this.returnForm.reset({
      actualReturnDate: isoDate(new Date()),
      finalCondition: 'Sin daños visibles',
      returnObservations: '',
      hasIssues: false,
    });
    this.clearMessages();
  }

  registerReturn(): void {
    const rental = this.returning();
    if (!rental) return;
    if (this.returnForm.invalid) {
      this.returnForm.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.clearMessages();
    const value = this.returnForm.getRawValue();
    this.api
      .returnRental(rental.id, {
        actualReturnDate: value.actualReturnDate,
        finalCondition: value.finalCondition.trim(),
        returnObservations: value.returnObservations.trim() || null,
        hasIssues: value.hasIssues,
      })
      .subscribe({
        next: (updated) => {
          this.saving.set(false);
          this.success.set(
            `Devolución registrada: ${updated.billedDays} días, total ${updated.totalAmount.toFixed(2)} MXN.`,
          );
          this.returning.set(null);
          this.load();
          this.loadOptions();
        },
        error: (error: unknown) => {
          this.saving.set(false);
          this.error.set(apiErrorMessage(error));
        },
      });
  }

  cancel(rental: Rental): void {
    if (!confirm(`¿Cancelar la renta #${rental.id} de ${rental.customerName}? El vehículo volverá a estar disponible.`)) {
      return;
    }
    this.clearMessages();
    this.api.cancelRental(rental.id).subscribe({
      next: () => {
        this.success.set(`Renta #${rental.id} cancelada.`);
        this.load();
        this.loadOptions();
      },
      error: (error: unknown) => this.error.set(apiErrorMessage(error)),
    });
  }

  private loadOptions(): void {
    forkJoin({
      customers: this.api.listCustomers({ size: 100 }),
      vehicles: this.api.listVehicles({ status: 'AVAILABLE', size: 100 }),
    }).subscribe({
      next: ({ customers, vehicles }) => {
        this.customers.set(customers.content);
        this.availableVehicles.set(vehicles.content);
        this.formTick.update((n) => n + 1);
      },
      error: (error: unknown) => this.error.set(apiErrorMessage(error)),
    });
  }

  private load(): void {
    this.loading.set(true);
    this.api
      .listRentals({
        status: this.statusFilter(),
        page: this.page(),
        size: 10,
      })
      .subscribe({
        next: (page) => {
          this.rentals.set(page.content);
          this.totalPages.set(page.totalPages);
          this.totalElements.set(page.totalElements);
          this.loading.set(false);
        },
        error: (error: unknown) => {
          this.error.set(apiErrorMessage(error));
          this.loading.set(false);
        },
      });
  }

  private clearMessages(): void {
    this.error.set(null);
    this.success.set(null);
  }
}

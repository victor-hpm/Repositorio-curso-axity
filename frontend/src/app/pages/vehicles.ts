import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { apiErrorMessage } from '../core/api-error';
import { ApiService } from '../core/api.service';
import {
  VEHICLE_STATUS_LABELS,
  Vehicle,
  VehicleCategory,
  VehicleStatus,
} from '../core/models';

@Component({
  selector: 'app-vehicles',
  imports: [ReactiveFormsModule, CurrencyPipe],
  template: `
    <div class="page-head">
      <div>
        <h1>Vehículos</h1>
        <p class="subtitle">Flotilla, tarifas y disponibilidad.</p>
      </div>
      <button type="button" (click)="startCreate()">Nuevo vehículo</button>
    </div>

    @if (error()) { <div class="alert error" role="alert">{{ error() }}</div> }
    @if (success()) { <div class="alert success" role="status">{{ success() }}</div> }

    @if (formVisible()) {
      <section class="card">
        <h2>{{ editing() ? 'Editar vehículo' : 'Nuevo vehículo' }}</h2>
        <form [formGroup]="form" (ngSubmit)="save()" novalidate>
          <div class="form-grid">
            <label class="field">
              Categoría
              <select formControlName="categoryId">
                <option [ngValue]="null" disabled>Selecciona una categoría</option>
                @for (category of categories(); track category.id) {
                  <option [ngValue]="category.id">{{ category.name }}</option>
                }
              </select>
              @if (invalid('categoryId')) {
                <span class="field-error">La categoría es obligatoria.</span>
              }
            </label>
            <label class="field">
              Marca
              <input type="text" formControlName="brand" maxlength="80" />
              @if (invalid('brand')) { <span class="field-error">La marca es obligatoria.</span> }
            </label>
            <label class="field">
              Modelo
              <input type="text" formControlName="model" maxlength="80" />
              @if (invalid('model')) { <span class="field-error">El modelo es obligatorio.</span> }
            </label>
            <label class="field">
              Año
              <input type="number" formControlName="modelYear" min="1950" max="2100" />
              @if (invalid('modelYear')) {
                <span class="field-error">El año debe estar entre 1950 y 2100.</span>
              }
            </label>
            <label class="field">
              Placas
              <input type="text" formControlName="licensePlate" maxlength="20"
                     placeholder="ECO-101" style="text-transform: uppercase" />
              @if (invalid('licensePlate')) {
                <span class="field-error">Usa letras, números y guiones (3 a 20 caracteres).</span>
              }
            </label>
            <label class="field">
              Color
              <input type="text" formControlName="color" maxlength="50" />
            </label>
            <label class="field">
              Tarifa diaria (MXN)
              <input type="number" formControlName="dailyRate" min="0.01" step="0.01" />
              @if (invalid('dailyRate')) {
                <span class="field-error">La tarifa debe ser mayor que cero.</span>
              }
            </label>
            <label class="field">
              Estado
              <select formControlName="status">
                <option value="AVAILABLE">Disponible</option>
                <option value="MAINTENANCE">En mantenimiento</option>
                <option value="OUT_OF_SERVICE">Fuera de servicio</option>
              </select>
              <span class="hint">El estado «Rentado» solo lo asigna el flujo de renta.</span>
            </label>
            <label class="field full">
              Notas de condición
              <textarea formControlName="conditionNotes" rows="2" maxlength="2000"></textarea>
            </label>
          </div>
          <div class="form-actions">
            <button type="submit" [disabled]="saving()">
              {{ saving() ? 'Guardando…' : editing() ? 'Guardar cambios' : 'Crear vehículo' }}
            </button>
            <button type="button" class="secondary" (click)="closeForm()">Cancelar</button>
          </div>
        </form>
      </section>
    }

    <section class="card">
      <div class="toolbar">
        <label class="field grow">
          Buscar
          <input type="search" placeholder="Marca, modelo o placas"
                 [value]="search()" (input)="onSearch($any($event.target).value)" />
        </label>
        <label class="field">
          Estado
          <select [value]="statusFilter()" (change)="onStatus($any($event.target).value)">
            <option value="">Todos</option>
            <option value="AVAILABLE">Disponible</option>
            <option value="RENTED">Rentado</option>
            <option value="MAINTENANCE">En mantenimiento</option>
            <option value="OUT_OF_SERVICE">Fuera de servicio</option>
          </select>
        </label>
        <label class="checkbox">
          <input type="checkbox" [checked]="includeInactive()"
                 (change)="onIncludeInactive($any($event.target).checked)" />
          Incluir desactivados
        </label>
      </div>

      @if (loading()) {
        <div class="loading">Cargando vehículos…</div>
      } @else if (vehicles().length === 0) {
        <div class="empty">No se encontraron vehículos.</div>
      } @else {
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Vehículo</th><th>Categoría</th><th>Placas</th>
                <th>Tarifa diaria</th><th>Estado</th><th>Acciones</th>
              </tr>
            </thead>
            <tbody>
              @for (vehicle of vehicles(); track vehicle.id) {
                <tr>
                  <td>
                    {{ vehicle.brand }} {{ vehicle.model }} {{ vehicle.modelYear }}
                    @if (vehicle.color) { <div class="sub">{{ vehicle.color }}</div> }
                    @if (!vehicle.active) { <div class="sub">Desactivado</div> }
                  </td>
                  <td>{{ vehicle.categoryName }}</td>
                  <td>{{ vehicle.licensePlate }}</td>
                  <td>{{ vehicle.dailyRate | currency: 'MXN' }}</td>
                  <td>
                    <span class="badge" [class]="badgeClass(vehicle.status)">
                      {{ statusLabels[vehicle.status] }}
                    </span>
                  </td>
                  <td>
                    <div class="row-actions">
                      <button type="button" class="secondary small"
                              [disabled]="vehicle.status === 'RENTED'"
                              [title]="vehicle.status === 'RENTED' ? 'No se puede editar mientras está rentado' : ''"
                              (click)="startEdit(vehicle)">Editar</button>
                      @if (vehicle.active) {
                        <button type="button" class="danger small"
                                [disabled]="vehicle.status === 'RENTED'"
                                (click)="deactivate(vehicle)">Desactivar</button>
                      }
                    </div>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
        <div class="pagination">
          <span>{{ totalElements() }} vehículos · Página {{ page() + 1 }} de {{ totalPages() || 1 }}</span>
          <button type="button" class="secondary small" [disabled]="page() === 0" (click)="changePage(-1)">Anterior</button>
          <button type="button" class="secondary small" [disabled]="page() + 1 >= totalPages()" (click)="changePage(1)">Siguiente</button>
        </div>
      }
    </section>
  `,
})
export class Vehicles implements OnInit {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);
  private searchTimer: ReturnType<typeof setTimeout> | undefined;

  protected readonly statusLabels = VEHICLE_STATUS_LABELS;
  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly success = signal<string | null>(null);
  protected readonly vehicles = signal<Vehicle[]>([]);
  protected readonly categories = signal<VehicleCategory[]>([]);
  protected readonly search = signal('');
  protected readonly statusFilter = signal<VehicleStatus | ''>('');
  protected readonly includeInactive = signal(false);
  protected readonly page = signal(0);
  protected readonly totalPages = signal(0);
  protected readonly totalElements = signal(0);
  protected readonly formVisible = signal(false);
  protected readonly editing = signal<Vehicle | null>(null);

  protected readonly form = this.fb.group({
    categoryId: [null as number | null, Validators.required],
    brand: ['', [Validators.required, Validators.maxLength(80)]],
    model: ['', [Validators.required, Validators.maxLength(80)]],
    modelYear: [new Date().getFullYear(), [Validators.required, Validators.min(1950), Validators.max(2100)]],
    licensePlate: ['', [Validators.required, Validators.pattern(/^[A-Za-z0-9\-]{3,20}$/)]],
    color: ['', Validators.maxLength(50)],
    dailyRate: [null as number | null, [Validators.required, Validators.min(0.01)]],
    status: ['AVAILABLE' as VehicleStatus, Validators.required],
    conditionNotes: ['', Validators.maxLength(2000)],
  });

  ngOnInit(): void {
    this.loadCategories();
    this.load();
  }

  protected invalid(field: keyof typeof this.form.controls): boolean {
    const control = this.form.controls[field];
    return control.touched && control.invalid;
  }

  protected badgeClass(status: VehicleStatus): string {
    switch (status) {
      case 'AVAILABLE': return 'badge ok';
      case 'RENTED': return 'badge info';
      case 'MAINTENANCE': return 'badge warn';
      default: return 'badge bad';
    }
  }

  onSearch(value: string): void {
    this.search.set(value);
    clearTimeout(this.searchTimer);
    this.searchTimer = setTimeout(() => {
      this.page.set(0);
      this.load();
    }, 350);
  }

  onStatus(value: string): void {
    this.statusFilter.set(value as VehicleStatus | '');
    this.page.set(0);
    this.load();
  }

  onIncludeInactive(value: boolean): void {
    this.includeInactive.set(value);
    this.page.set(0);
    this.load();
  }

  changePage(delta: number): void {
    this.page.update((p) => Math.max(0, p + delta));
    this.load();
  }

  startCreate(): void {
    this.editing.set(null);
    this.form.reset({
      categoryId: null,
      brand: '',
      model: '',
      modelYear: new Date().getFullYear(),
      licensePlate: '',
      color: '',
      dailyRate: null,
      status: 'AVAILABLE',
      conditionNotes: '',
    });
    this.formVisible.set(true);
    this.clearMessages();
  }

  startEdit(vehicle: Vehicle): void {
    this.editing.set(vehicle);
    this.form.setValue({
      categoryId: vehicle.categoryId,
      brand: vehicle.brand,
      model: vehicle.model,
      modelYear: vehicle.modelYear,
      licensePlate: vehicle.licensePlate,
      color: vehicle.color ?? '',
      dailyRate: vehicle.dailyRate,
      status: vehicle.status === 'RENTED' ? 'AVAILABLE' : vehicle.status,
      conditionNotes: vehicle.conditionNotes ?? '',
    });
    this.formVisible.set(true);
    this.clearMessages();
  }

  closeForm(): void {
    this.formVisible.set(false);
    this.editing.set(null);
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.clearMessages();
    const value = this.form.getRawValue();
    const request = {
      categoryId: value.categoryId!,
      brand: value.brand!.trim(),
      model: value.model!.trim(),
      modelYear: value.modelYear!,
      licensePlate: value.licensePlate!.trim().toUpperCase(),
      color: value.color?.trim() || null,
      dailyRate: value.dailyRate!,
      status: value.status,
      conditionNotes: value.conditionNotes?.trim() || null,
    };
    const editing = this.editing();
    const operation = editing
      ? this.api.updateVehicle(editing.id, request)
      : this.api.createVehicle(request);
    operation.subscribe({
      next: () => {
        this.saving.set(false);
        this.success.set(editing ? 'Vehículo actualizado.' : 'Vehículo creado.');
        this.closeForm();
        this.load();
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.error.set(apiErrorMessage(error));
      },
    });
  }

  deactivate(vehicle: Vehicle): void {
    if (!confirm(`¿Desactivar el vehículo ${vehicle.brand} ${vehicle.model} (${vehicle.licensePlate})? Su historial se conservará.`)) {
      return;
    }
    this.clearMessages();
    this.api.deleteVehicle(vehicle.id).subscribe({
      next: () => {
        this.success.set('Vehículo desactivado.');
        this.load();
      },
      error: (error: unknown) => this.error.set(apiErrorMessage(error)),
    });
  }

  private loadCategories(): void {
    this.api.listCategories({ size: 100 }).subscribe({
      next: (page) => this.categories.set(page.content),
      error: (error: unknown) => this.error.set(apiErrorMessage(error)),
    });
  }

  private load(): void {
    this.loading.set(true);
    this.api
      .listVehicles({
        search: this.search(),
        status: this.statusFilter(),
        includeInactive: this.includeInactive(),
        page: this.page(),
        size: 10,
      })
      .subscribe({
        next: (page) => {
          this.vehicles.set(page.content);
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

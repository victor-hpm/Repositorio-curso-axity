import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { apiErrorMessage } from '../core/api-error';
import { ApiService } from '../core/api.service';
import { Customer } from '../core/models';

@Component({
  selector: 'app-customers',
  imports: [ReactiveFormsModule, DatePipe],
  template: `
    <div class="page-head">
      <div>
        <h1>Clientes</h1>
        <p class="subtitle">Personas que pueden rentar un vehículo.</p>
      </div>
      <button type="button" (click)="startCreate()">Nuevo cliente</button>
    </div>

    @if (error()) { <div class="alert error" role="alert">{{ error() }}</div> }
    @if (success()) { <div class="alert success" role="status">{{ success() }}</div> }

    @if (formVisible()) {
      <section class="card">
        <h2>{{ editing() ? 'Editar cliente' : 'Nuevo cliente' }}</h2>
        <form [formGroup]="form" (ngSubmit)="save()" novalidate>
          <div class="form-grid">
            <label class="field">
              Nombre completo
              <input type="text" formControlName="fullName" maxlength="150" />
              @if (invalid('fullName')) {
                <span class="field-error">El nombre es obligatorio (máx. 150 caracteres).</span>
              }
            </label>
            <label class="field">
              Teléfono
              <input type="tel" formControlName="phone" placeholder="5512345678" />
              @if (invalid('phone')) {
                <span class="field-error">Ingresa un teléfono válido.</span>
              }
            </label>
            <label class="field">
              Fecha de nacimiento
              <input type="date" formControlName="birthDate" />
              @if (invalid('birthDate')) {
                <span class="field-error">La fecha es obligatoria y debe ser anterior a hoy.</span>
              }
            </label>
            <label class="field">
              Dirección
              <input type="text" formControlName="address" maxlength="255" />
              @if (invalid('address')) {
                <span class="field-error">La dirección es obligatoria.</span>
              }
            </label>
          </div>
          <div class="form-actions">
            <button type="submit" [disabled]="saving()">
              {{ saving() ? 'Guardando…' : editing() ? 'Guardar cambios' : 'Crear cliente' }}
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
          <input type="search" placeholder="Nombre o teléfono"
                 [value]="search()" (input)="onSearch($any($event.target).value)" />
        </label>
        <label class="checkbox">
          <input type="checkbox" [checked]="includeInactive()"
                 (change)="onIncludeInactive($any($event.target).checked)" />
          Incluir desactivados
        </label>
      </div>

      @if (loading()) {
        <div class="loading">Cargando clientes…</div>
      } @else if (customers().length === 0) {
        <div class="empty">No se encontraron clientes.</div>
      } @else {
        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Nombre</th><th>Teléfono</th><th>Nacimiento</th>
                <th>Dirección</th><th>Estado</th><th>Acciones</th>
              </tr>
            </thead>
            <tbody>
              @for (customer of customers(); track customer.id) {
                <tr>
                  <td>{{ customer.fullName }}</td>
                  <td>{{ customer.phone }}</td>
                  <td>{{ customer.birthDate | date: 'dd/MM/yyyy' }}</td>
                  <td>{{ customer.address }}</td>
                  <td>
                    <span class="badge" [class.ok]="customer.active" [class.muted]="!customer.active">
                      {{ customer.active ? 'Activo' : 'Desactivado' }}
                    </span>
                  </td>
                  <td>
                    <div class="row-actions">
                      <button type="button" class="secondary small" (click)="startEdit(customer)">Editar</button>
                      @if (customer.active) {
                        <button type="button" class="danger small" (click)="deactivate(customer)">Desactivar</button>
                      }
                    </div>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
        <div class="pagination">
          <span>{{ totalElements() }} clientes · Página {{ page() + 1 }} de {{ totalPages() || 1 }}</span>
          <button type="button" class="secondary small" [disabled]="page() === 0" (click)="changePage(-1)">Anterior</button>
          <button type="button" class="secondary small" [disabled]="page() + 1 >= totalPages()" (click)="changePage(1)">Siguiente</button>
        </div>
      }
    </section>
  `,
})
export class Customers implements OnInit {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);
  private searchTimer: ReturnType<typeof setTimeout> | undefined;

  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly success = signal<string | null>(null);
  protected readonly customers = signal<Customer[]>([]);
  protected readonly search = signal('');
  protected readonly includeInactive = signal(false);
  protected readonly page = signal(0);
  protected readonly totalPages = signal(0);
  protected readonly totalElements = signal(0);
  protected readonly formVisible = signal(false);
  protected readonly editing = signal<Customer | null>(null);

  protected readonly form = this.fb.nonNullable.group({
    fullName: ['', [Validators.required, Validators.maxLength(150)]],
    address: ['', [Validators.required, Validators.maxLength(255)]],
    birthDate: ['', Validators.required],
    phone: ['', [Validators.required, Validators.pattern(/^[+0-9][0-9\s\-()]{6,29}$/)]],
  });

  ngOnInit(): void {
    this.load();
  }

  protected invalid(field: keyof typeof this.form.controls): boolean {
    const control = this.form.controls[field];
    return control.touched && control.invalid;
  }

  onSearch(value: string): void {
    this.search.set(value);
    clearTimeout(this.searchTimer);
    this.searchTimer = setTimeout(() => {
      this.page.set(0);
      this.load();
    }, 350);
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
    this.form.reset({ fullName: '', address: '', birthDate: '', phone: '' });
    this.formVisible.set(true);
    this.clearMessages();
  }

  startEdit(customer: Customer): void {
    this.editing.set(customer);
    this.form.setValue({
      fullName: customer.fullName,
      address: customer.address,
      birthDate: customer.birthDate,
      phone: customer.phone,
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
    const value = this.form.getRawValue();
    if (value.birthDate >= new Date().toISOString().slice(0, 10)) {
      this.error.set('La fecha de nacimiento debe ser anterior a hoy.');
      return;
    }
    this.saving.set(true);
    this.clearMessages();
    const request = {
      fullName: value.fullName.trim(),
      address: value.address.trim(),
      birthDate: value.birthDate,
      phone: value.phone.trim(),
    };
    const editing = this.editing();
    const operation = editing
      ? this.api.updateCustomer(editing.id, request)
      : this.api.createCustomer(request);
    operation.subscribe({
      next: () => {
        this.saving.set(false);
        this.success.set(editing ? 'Cliente actualizado.' : 'Cliente creado.');
        this.closeForm();
        this.load();
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.error.set(apiErrorMessage(error));
      },
    });
  }

  deactivate(customer: Customer): void {
    if (!confirm(`¿Desactivar a ${customer.fullName}? Su historial de rentas se conservará.`)) {
      return;
    }
    this.clearMessages();
    this.api.deleteCustomer(customer.id).subscribe({
      next: () => {
        this.success.set('Cliente desactivado.');
        this.load();
      },
      error: (error: unknown) => this.error.set(apiErrorMessage(error)),
    });
  }

  private load(): void {
    this.loading.set(true);
    this.api
      .listCustomers({
        search: this.search(),
        includeInactive: this.includeInactive(),
        page: this.page(),
        size: 10,
      })
      .subscribe({
        next: (page) => {
          this.customers.set(page.content);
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

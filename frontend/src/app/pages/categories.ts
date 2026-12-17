import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { apiErrorMessage } from '../core/api-error';
import { ApiService } from '../core/api.service';
import { VehicleCategory } from '../core/models';

@Component({
  selector: 'app-categories',
  imports: [ReactiveFormsModule],
  template: `
    <div class="page-head">
      <div>
        <h1>Categorías</h1>
        <p class="subtitle">Clasificación de la flotilla: económico, sedán, SUV…</p>
      </div>
      <button type="button" (click)="startCreate()">Nueva categoría</button>
    </div>

    @if (error()) { <div class="alert error" role="alert">{{ error() }}</div> }
    @if (success()) { <div class="alert success" role="status">{{ success() }}</div> }

    @if (formVisible()) {
      <section class="card">
        <h2>{{ editing() ? 'Editar categoría' : 'Nueva categoría' }}</h2>
        <form [formGroup]="form" (ngSubmit)="save()" novalidate>
          <div class="form-grid">
            <label class="field">
              Nombre
              <input type="text" formControlName="name" maxlength="80" />
              @if (invalid('name')) {
                <span class="field-error">El nombre es obligatorio (máx. 80 caracteres).</span>
              }
            </label>
            <label class="field">
              Descripción
              <input type="text" formControlName="description" maxlength="255" />
              @if (invalid('description')) {
                <span class="field-error">La descripción no puede superar 255 caracteres.</span>
              }
            </label>
          </div>
          <div class="form-actions">
            <button type="submit" [disabled]="saving()">
              {{ saving() ? 'Guardando…' : editing() ? 'Guardar cambios' : 'Crear categoría' }}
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
          <input type="search" placeholder="Nombre de la categoría"
                 [value]="search()" (input)="onSearch($any($event.target).value)" />
        </label>
        <label class="checkbox">
          <input type="checkbox" [checked]="includeInactive()"
                 (change)="onIncludeInactive($any($event.target).checked)" />
          Incluir desactivadas
        </label>
      </div>

      @if (loading()) {
        <div class="loading">Cargando categorías…</div>
      } @else if (categories().length === 0) {
        <div class="empty">No se encontraron categorías.</div>
      } @else {
        <div class="table-wrap">
          <table>
            <thead>
              <tr><th>Nombre</th><th>Descripción</th><th>Estado</th><th>Acciones</th></tr>
            </thead>
            <tbody>
              @for (category of categories(); track category.id) {
                <tr>
                  <td>{{ category.name }}</td>
                  <td>{{ category.description || '—' }}</td>
                  <td>
                    <span class="badge" [class.ok]="category.active" [class.muted]="!category.active">
                      {{ category.active ? 'Activa' : 'Desactivada' }}
                    </span>
                  </td>
                  <td>
                    <div class="row-actions">
                      <button type="button" class="secondary small" (click)="startEdit(category)">Editar</button>
                      @if (category.active) {
                        <button type="button" class="danger small" (click)="deactivate(category)">Desactivar</button>
                      }
                    </div>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
        <div class="pagination">
          <span>{{ totalElements() }} categorías · Página {{ page() + 1 }} de {{ totalPages() || 1 }}</span>
          <button type="button" class="secondary small" [disabled]="page() === 0" (click)="changePage(-1)">Anterior</button>
          <button type="button" class="secondary small" [disabled]="page() + 1 >= totalPages()" (click)="changePage(1)">Siguiente</button>
        </div>
      }
    </section>
  `,
})
export class Categories implements OnInit {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);
  private searchTimer: ReturnType<typeof setTimeout> | undefined;

  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly success = signal<string | null>(null);
  protected readonly categories = signal<VehicleCategory[]>([]);
  protected readonly search = signal('');
  protected readonly includeInactive = signal(false);
  protected readonly page = signal(0);
  protected readonly totalPages = signal(0);
  protected readonly totalElements = signal(0);
  protected readonly formVisible = signal(false);
  protected readonly editing = signal<VehicleCategory | null>(null);

  protected readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(80)]],
    description: ['', Validators.maxLength(255)],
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
    this.form.reset({ name: '', description: '' });
    this.formVisible.set(true);
    this.clearMessages();
  }

  startEdit(category: VehicleCategory): void {
    this.editing.set(category);
    this.form.setValue({
      name: category.name,
      description: category.description ?? '',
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
      name: value.name.trim(),
      description: value.description.trim() || null,
    };
    const editing = this.editing();
    const operation = editing
      ? this.api.updateCategory(editing.id, request)
      : this.api.createCategory(request);
    operation.subscribe({
      next: () => {
        this.saving.set(false);
        this.success.set(editing ? 'Categoría actualizada.' : 'Categoría creada.');
        this.closeForm();
        this.load();
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.error.set(apiErrorMessage(error));
      },
    });
  }

  deactivate(category: VehicleCategory): void {
    if (!confirm(`¿Desactivar la categoría ${category.name}? Solo es posible si no tiene vehículos activos.`)) {
      return;
    }
    this.clearMessages();
    this.api.deleteCategory(category.id).subscribe({
      next: () => {
        this.success.set('Categoría desactivada.');
        this.load();
      },
      error: (error: unknown) => this.error.set(apiErrorMessage(error)),
    });
  }

  private load(): void {
    this.loading.set(true);
    this.api
      .listCategories({
        search: this.search(),
        includeInactive: this.includeInactive(),
        page: this.page(),
        size: 10,
      })
      .subscribe({
        next: (page) => {
          this.categories.set(page.content);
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

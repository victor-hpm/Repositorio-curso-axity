import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  Customer,
  CustomerRequest,
  PageResponse,
  Rental,
  RentalCreateRequest,
  RentalReturnRequest,
  RentalStatus,
  ReportSummary,
  Vehicle,
  VehicleAvailability,
  VehicleCategory,
  VehicleCategoryRequest,
  VehicleRequest,
  VehicleStatus,
} from './models';

export interface ListQuery {
  search?: string;
  includeInactive?: boolean;
  page?: number;
  size?: number;
  sort?: string;
}

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly api = environment.apiBaseUrl;

  listCustomers(query: ListQuery = {}): Observable<PageResponse<Customer>> {
    return this.http.get<PageResponse<Customer>>(`${this.api}/customers`, {
      params: this.params(query),
    });
  }

  createCustomer(request: CustomerRequest): Observable<Customer> {
    return this.http.post<Customer>(`${this.api}/customers`, request);
  }

  updateCustomer(id: number, request: CustomerRequest): Observable<Customer> {
    return this.http.put<Customer>(`${this.api}/customers/${id}`, request);
  }

  deleteCustomer(id: number): Observable<void> {
    return this.http.delete<void>(`${this.api}/customers/${id}`);
  }

  listCategories(
    query: ListQuery = {},
  ): Observable<PageResponse<VehicleCategory>> {
    return this.http.get<PageResponse<VehicleCategory>>(
      `${this.api}/vehicle-categories`,
      { params: this.params(query) },
    );
  }

  createCategory(
    request: VehicleCategoryRequest,
  ): Observable<VehicleCategory> {
    return this.http.post<VehicleCategory>(
      `${this.api}/vehicle-categories`,
      request,
    );
  }

  updateCategory(
    id: number,
    request: VehicleCategoryRequest,
  ): Observable<VehicleCategory> {
    return this.http.put<VehicleCategory>(
      `${this.api}/vehicle-categories/${id}`,
      request,
    );
  }

  deleteCategory(id: number): Observable<void> {
    return this.http.delete<void>(`${this.api}/vehicle-categories/${id}`);
  }

  listVehicles(
    query: ListQuery & { status?: VehicleStatus | ''; categoryId?: number | null } = {},
  ): Observable<PageResponse<Vehicle>> {
    let params = this.params(query);
    if (query.status) params = params.set('status', query.status);
    if (query.categoryId) params = params.set('categoryId', query.categoryId);
    return this.http.get<PageResponse<Vehicle>>(`${this.api}/vehicles`, {
      params,
    });
  }

  createVehicle(request: VehicleRequest): Observable<Vehicle> {
    return this.http.post<Vehicle>(`${this.api}/vehicles`, request);
  }

  updateVehicle(id: number, request: VehicleRequest): Observable<Vehicle> {
    return this.http.put<Vehicle>(`${this.api}/vehicles/${id}`, request);
  }

  deleteVehicle(id: number): Observable<void> {
    return this.http.delete<void>(`${this.api}/vehicles/${id}`);
  }

  listRentals(
    query: {
      status?: RentalStatus | '';
      customerId?: number | null;
      vehicleId?: number | null;
      page?: number;
      size?: number;
    } = {},
  ): Observable<PageResponse<Rental>> {
    let params = new HttpParams()
      .set('page', query.page ?? 0)
      .set('size', query.size ?? 20);
    if (query.status) params = params.set('status', query.status);
    if (query.customerId) params = params.set('customerId', query.customerId);
    if (query.vehicleId) params = params.set('vehicleId', query.vehicleId);
    return this.http.get<PageResponse<Rental>>(`${this.api}/rentals`, {
      params,
    });
  }

  createRental(request: RentalCreateRequest): Observable<Rental> {
    return this.http.post<Rental>(`${this.api}/rentals`, request);
  }

  returnRental(id: number, request: RentalReturnRequest): Observable<Rental> {
    return this.http.post<Rental>(`${this.api}/rentals/${id}/return`, request);
  }

  cancelRental(id: number): Observable<Rental> {
    return this.http.post<Rental>(`${this.api}/rentals/${id}/cancel`, {});
  }

  reportSummary(from?: string, to?: string): Observable<ReportSummary> {
    let params = new HttpParams();
    if (from) params = params.set('from', from);
    if (to) params = params.set('to', to);
    return this.http.get<ReportSummary>(`${this.api}/reports/summary`, {
      params,
    });
  }

  reportRentals(
    from?: string,
    to?: string,
    status?: RentalStatus | '',
    page = 0,
    size = 20,
  ): Observable<PageResponse<Rental>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (from) params = params.set('from', from);
    if (to) params = params.set('to', to);
    if (status) params = params.set('status', status);
    return this.http.get<PageResponse<Rental>>(`${this.api}/reports/rentals`, {
      params,
    });
  }

  activeRentals(page = 0, size = 20): Observable<PageResponse<Rental>> {
    return this.http.get<PageResponse<Rental>>(
      `${this.api}/reports/active-rentals`,
      { params: new HttpParams().set('page', page).set('size', size) },
    );
  }

  vehicleAvailability(): Observable<VehicleAvailability> {
    return this.http.get<VehicleAvailability>(
      `${this.api}/reports/vehicle-availability`,
    );
  }

  private params(query: ListQuery): HttpParams {
    let params = new HttpParams()
      .set('page', query.page ?? 0)
      .set('size', query.size ?? 20)
      .set('includeInactive', query.includeInactive ?? false);
    if (query.search?.trim()) params = params.set('search', query.search.trim());
    if (query.sort) params = params.set('sort', query.sort);
    return params;
  }
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface EmployeeSummary {
  id: number;
  username: string;
  fullName: string;
  role: string;
}

export interface LoginResponse {
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
  employee: EmployeeSummary;
}

export interface CurrentEmployee {
  username: string;
  employeeId: number;
  fullName: string;
  role: string;
}

export interface Customer {
  id: number;
  fullName: string;
  address: string;
  birthDate: string;
  phone: string;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface CustomerRequest {
  fullName: string;
  address: string;
  birthDate: string;
  phone: string;
}

export interface VehicleCategory {
  id: number;
  name: string;
  description: string | null;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface VehicleCategoryRequest {
  name: string;
  description: string | null;
}

export type VehicleStatus = 'AVAILABLE' | 'RENTED' | 'MAINTENANCE' | 'OUT_OF_SERVICE';

export interface Vehicle {
  id: number;
  categoryId: number;
  categoryName: string;
  brand: string;
  model: string;
  modelYear: number;
  licensePlate: string;
  color: string | null;
  dailyRate: number;
  status: VehicleStatus;
  conditionNotes: string | null;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface VehicleRequest {
  categoryId: number;
  brand: string;
  model: string;
  modelYear: number;
  licensePlate: string;
  color: string | null;
  dailyRate: number;
  status: VehicleStatus | null;
  conditionNotes: string | null;
}

export type RentalStatus = 'ACTIVE' | 'RETURNED' | 'CANCELLED';

export interface Rental {
  id: number;
  customerId: number;
  customerName: string;
  vehicleId: number;
  vehicleDescription: string;
  licensePlate: string;
  employeeId: number;
  employeeName: string;
  startDate: string;
  plannedEndDate: string;
  actualReturnDate: string | null;
  status: RentalStatus;
  initialCondition: string;
  finalCondition: string | null;
  returnObservations: string | null;
  appliedDailyRate: number;
  billedDays: number;
  totalAmount: number;
  createdAt: string;
  updatedAt: string;
}

export interface RentalCreateRequest {
  customerId: number;
  vehicleId: number;
  startDate: string;
  plannedEndDate: string;
  initialCondition: string;
}

export interface RentalReturnRequest {
  actualReturnDate: string;
  finalCondition: string;
  returnObservations: string | null;
  hasIssues: boolean;
}

export interface ReportSummary {
  from: string;
  to: string;
  totalRentals: number;
  activeRentals: number;
  returnedRentals: number;
  cancelledRentals: number;
  billedDays: number;
  returnedRevenue: number;
  activeProjectedAmount: number;
}

export interface VehicleAvailability {
  totalVehicles: number;
  available: number;
  rented: number;
  maintenance: number;
  outOfService: number;
  availableVehicles: Vehicle[];
}

export interface ApiError {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  details: { field: string; message: string }[];
}

export const VEHICLE_STATUS_LABELS: Record<VehicleStatus, string> = {
  AVAILABLE: 'Disponible',
  RENTED: 'Rentado',
  MAINTENANCE: 'En mantenimiento',
  OUT_OF_SERVICE: 'Fuera de servicio',
};

export const RENTAL_STATUS_LABELS: Record<RentalStatus, string> = {
  ACTIVE: 'Activa',
  RETURNED: 'Devuelta',
  CANCELLED: 'Cancelada',
};

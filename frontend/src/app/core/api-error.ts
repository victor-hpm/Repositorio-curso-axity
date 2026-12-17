import { HttpErrorResponse } from '@angular/common/http';
import { ApiError } from './models';

/** Extrae un mensaje legible del formato ApiError del backend. */
export function apiErrorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    const body = error.error as Partial<ApiError> | null;
    if (body && typeof body === 'object') {
      const details = body.details ?? [];
      if (details.length > 0) {
        return details.map((d) => d.message).join('. ');
      }
      if (body.message) {
        return body.message;
      }
    }
    if (error.status === 0) {
      return 'No se pudo conectar con el servidor. Verifica que el backend esté corriendo en http://localhost:8080.';
    }
    return `Error ${error.status}: ${error.statusText || 'solicitud rechazada'}`;
  }
  return 'Ocurrió un error inesperado.';
}

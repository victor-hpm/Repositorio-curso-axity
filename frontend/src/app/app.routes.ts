import { Routes } from '@angular/router';
import { authGuard, guestGuard } from './core/auth.guard';
import { Layout } from './layout/layout';
import { Categories } from './pages/categories';
import { Customers } from './pages/customers';
import { Dashboard } from './pages/dashboard';
import { Login } from './pages/login';
import { Rentals } from './pages/rentals';
import { Reports } from './pages/reports';
import { Vehicles } from './pages/vehicles';

export const routes: Routes = [
  { path: 'login', component: Login, canActivate: [guestGuard], title: 'Ingresar · Renta de Vehículos' },
  {
    path: '',
    component: Layout,
    canActivate: [authGuard],
    children: [
      { path: '', component: Dashboard, title: 'Resumen · Renta de Vehículos' },
      { path: 'clientes', component: Customers, title: 'Clientes · Renta de Vehículos' },
      { path: 'categorias', component: Categories, title: 'Categorías · Renta de Vehículos' },
      { path: 'vehiculos', component: Vehicles, title: 'Vehículos · Renta de Vehículos' },
      { path: 'rentas', component: Rentals, title: 'Rentas · Renta de Vehículos' },
      { path: 'reportes', component: Reports, title: 'Reportes · Renta de Vehículos' },
    ],
  },
  { path: '**', redirectTo: '' },
];

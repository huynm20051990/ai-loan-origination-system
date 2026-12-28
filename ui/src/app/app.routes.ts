import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth.guard';
import { roleGuard } from './core/auth/role.guard';

export const routes: Routes = [
  { path: '', redirectTo: 'login', pathMatch: 'full' },
  {
    path: 'login',
    loadComponent: () =>
      import('./features/login/login.component').then((m) => m.LoginComponent),
  },
  {
    path: 'seller',
    canActivate: [authGuard, roleGuard],
    data: { requiredRole: 'SELLER' },
    loadChildren: () =>
      import('./features/seller/seller.routes').then((m) => m.SELLER_ROUTES),
  },
  {
    path: 'borrower',
    canActivate: [authGuard, roleGuard],
    data: { requiredRole: 'BORROWER' },
    loadChildren: () =>
      import('./features/borrower/borrower.routes').then((m) => m.BORROWER_ROUTES),
  },
  {
    path: 'banker',
    canActivate: [authGuard, roleGuard],
    data: { requiredRole: 'BANKER' },
    loadChildren: () =>
      import('./features/banker/banker.routes').then((m) => m.BANKER_ROUTES),
  },
  { path: '**', redirectTo: 'login' },
];

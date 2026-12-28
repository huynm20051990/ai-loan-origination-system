import { Routes } from '@angular/router';
import { ShellComponent } from '../../layout/shell/shell.component';

export const SELLER_ROUTES: Routes = [
  {
    path: '',
    component: ShellComponent,
    children: [
      {
        path: '',
        loadComponent: () =>
          import('./dashboard/seller-dashboard.component').then(
            (m) => m.SellerDashboardComponent
          ),
      },
      {
        path: 'properties/new',
        loadComponent: () =>
          import('./property-form/property-form.component').then(
            (m) => m.PropertyFormComponent
          ),
      },
      {
        path: 'properties/:id',
        loadComponent: () =>
          import('./property-detail/property-detail.component').then(
            (m) => m.PropertyDetailComponent
          ),
      },
      {
        path: 'properties/:id/edit',
        loadComponent: () =>
          import('./property-form/property-form.component').then(
            (m) => m.PropertyFormComponent
          ),
      },
    ],
  },
];

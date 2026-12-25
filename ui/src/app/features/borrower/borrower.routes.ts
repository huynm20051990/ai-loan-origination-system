import { Routes } from '@angular/router';
import { ShellComponent } from '../../layout/shell/shell.component';

export const BORROWER_ROUTES: Routes = [
  {
    path: '',
    component: ShellComponent,
    children: [
      {
        path: '',
        loadComponent: () =>
          import('./dashboard/borrower-dashboard.component').then(
            (m) => m.BorrowerDashboardComponent
          ),
      },
      {
        path: 'search',
        loadComponent: () =>
          import('./property-search/property-search.component').then(
            (m) => m.PropertySearchComponent
          ),
      },
      {
        path: 'applications/new',
        loadComponent: () =>
          import('./loan-application-form/loan-application-form.component').then(
            (m) => m.LoanApplicationFormComponent
          ),
      },
      {
        path: 'applications',
        loadComponent: () =>
          import('./loan-application-list/loan-application-list.component').then(
            (m) => m.LoanApplicationListComponent
          ),
      },
      {
        path: 'applications/:id',
        loadComponent: () =>
          import('./loan-application-detail/loan-application-detail.component').then(
            (m) => m.LoanApplicationDetailComponent
          ),
      },
    ],
  },
];

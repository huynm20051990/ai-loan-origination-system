import { Routes } from '@angular/router';
import { ShellComponent } from '../../layout/shell/shell.component';

export const BANKER_ROUTES: Routes = [
  {
    path: '',
    component: ShellComponent,
    children: [
      {
        path: '',
        redirectTo: 'applications',
        pathMatch: 'full',
      },
      {
        path: 'applications',
        loadComponent: () =>
          import('./loan-applications/loan-applications.component').then(
            (m) => m.LoanApplicationsComponent
          ),
      },
      {
        path: 'applications/:id',
        loadComponent: () =>
          import('./application-review/application-review.component').then(
            (m) => m.ApplicationReviewComponent
          ),
      },
    ],
  },
];

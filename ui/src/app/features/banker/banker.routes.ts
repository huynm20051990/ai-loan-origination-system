import { Routes } from '@angular/router';
import { ShellComponent } from '../../layout/shell/shell.component';

export const BANKER_ROUTES: Routes = [
  {
    path: '',
    component: ShellComponent,
    children: [
      {
        path: '',
        loadComponent: () =>
          import('./dashboard/banker-dashboard.component').then(
            (m) => m.BankerDashboardComponent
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

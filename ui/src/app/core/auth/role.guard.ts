import { CanActivateFn, Router, ActivatedRouteSnapshot } from '@angular/router';
import { inject } from '@angular/core';
import { AuthService } from './auth.service';

export const roleGuard: CanActivateFn = (route: ActivatedRouteSnapshot) => {
  const authService = inject(AuthService);
  const router = inject(Router);

  const requiredRole = route.data['requiredRole'] as string;
  const userRole = authService.userRole();

  if (userRole === requiredRole) {
    return true;
  }

  // Redirect to the user's correct dashboard
  switch (userRole) {
    case 'SELLER':
      return router.createUrlTree(['/seller']);
    case 'BORROWER':
      return router.createUrlTree(['/borrower']);
    case 'BANKER':
      return router.createUrlTree(['/banker']);
    default:
      return router.createUrlTree(['/login']);
  }
};

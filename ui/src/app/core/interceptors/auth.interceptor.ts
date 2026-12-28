import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { from, switchMap } from 'rxjs';
import { AuthService } from '../auth/auth.service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const router = inject(Router);

  const addToken = (token: string) =>
    req.clone({ headers: req.headers.set('Authorization', `Bearer ${token}`) });

  if (!authService.getToken()) {
    return next(req);
  }

  if (authService.isTokenExpired()) {
    return from(
      authService.refreshAccessToken().catch(() => {
        router.navigate(['/login']);
      })
    ).pipe(
      switchMap(() => {
        const token = authService.getToken();
        return next(token ? addToken(token) : req);
      })
    );
  }

  return next(addToken(authService.getToken()!));
};

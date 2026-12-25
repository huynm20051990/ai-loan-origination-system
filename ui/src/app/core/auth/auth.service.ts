import { Injectable } from '@angular/core';
import { BehaviorSubject } from 'rxjs';
import Keycloak from 'keycloak-js';
import { environment } from '../../../environments/environment';

interface JwtPayload {
  sub: string;
  realm_access?: {
    roles: string[];
  };
  exp?: number;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private keycloak: Keycloak = new Keycloak({
    url: environment.keycloakUrl,
    realm: environment.keycloakRealm,
    clientId: environment.keycloakClientId,
  });

  private _token: string | null = null;
  private _ropcMode = false;

  readonly token$ = new BehaviorSubject<string | null>(null);

  async init(): Promise<void> {
    // No Keycloak redirect init — ROPC login is used exclusively for demo purposes.
  }

  async loginWithCredentials(username: string, password: string): Promise<void> {
    const params = new URLSearchParams();
    params.set('grant_type', 'password');
    params.set('client_id', environment.keycloakClientId);
    params.set('username', username);
    params.set('password', password);

    const response = await fetch(
      `${environment.keycloakUrl}/realms/${environment.keycloakRealm}/protocol/openid-connect/token`,
      {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
        body: params.toString(),
      }
    );

    if (!response.ok) {
      const error = await response.json().catch(() => ({}));
      throw new Error(error['error_description'] ?? 'Login failed');
    }

    const data = await response.json();
    this._token = data['access_token'] as string;
    this._ropcMode = true;
    this.token$.next(this._token);
  }

  isAuthenticated(): boolean {
    return this._token !== null;
  }

  userRole(): 'SELLER' | 'BORROWER' | 'BANKER' | null {
    const payload = this.parseToken();
    if (!payload) return null;
    const roles = payload.realm_access?.roles ?? [];
    if (roles.includes('SELLER')) return 'SELLER';
    if (roles.includes('BORROWER')) return 'BORROWER';
    if (roles.includes('BANKER')) return 'BANKER';
    return null;
  }

  userId(): string {
    const payload = this.parseToken();
    return payload?.sub ?? '';
  }

  getToken(): string | null {
    return this._token;
  }

  logout(): void {
    this._token = null;
    this.token$.next(null);
    if (!this._ropcMode) {
      this.keycloak.logout({ redirectUri: window.location.origin + '/login' });
    }
    this._ropcMode = false;
  }

  private parseToken(): JwtPayload | null {
    if (!this._token) return null;
    try {
      const parts = this._token.split('.');
      if (parts.length !== 3) return null;
      const payload = parts[1];
      const decoded = atob(payload.replace(/-/g, '+').replace(/_/g, '/'));
      return JSON.parse(decoded) as JwtPayload;
    } catch {
      return null;
    }
  }
}

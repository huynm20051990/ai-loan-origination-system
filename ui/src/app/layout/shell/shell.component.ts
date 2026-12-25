import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterOutlet, RouterLinkActive } from '@angular/router';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatChipsModule } from '@angular/material/chips';
import { CommonModule } from '@angular/common';
import { AuthService } from '../../core/auth/auth.service';

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [
    CommonModule,
    RouterLink,
    RouterOutlet,
    RouterLinkActive,
    MatToolbarModule,
    MatButtonModule,
    MatIconModule,
    MatChipsModule,
  ],
  template: `
    <div class="min-h-screen flex flex-col">
      <mat-toolbar style="background-color: #0F2044; color: white;">
        <span class="text-xl font-bold tracking-wide" style="color: #C9A227;">
          <mat-icon style="vertical-align: middle; margin-right: 8px;">account_balance</mat-icon>
          LoanOriginate AI
        </span>

        <span class="flex-1"></span>

        <nav class="flex gap-2 mr-4">
          @if (role === 'SELLER') {
            <a mat-button color="accent" routerLink="/seller" routerLinkActive="opacity-100"
               [routerLinkActiveOptions]="{ exact: true }" style="color: white;">
              Dashboard
            </a>
            <a mat-button routerLink="/seller/properties/new" style="color: white;">
              Add Property
            </a>
          }
          @if (role === 'BORROWER') {
            <a mat-button routerLink="/borrower" [routerLinkActiveOptions]="{ exact: true }"
               routerLinkActive="opacity-100" style="color: white;">
              Dashboard
            </a>
            <a mat-button routerLink="/borrower/search" style="color: white;">
              Search Properties
            </a>
            <a mat-button routerLink="/borrower/applications" style="color: white;">
              My Applications
            </a>
          }
          @if (role === 'BANKER') {
            <a mat-button routerLink="/banker" [routerLinkActiveOptions]="{ exact: true }"
               routerLinkActive="opacity-100" style="color: white;">
              Dashboard
            </a>
          }
        </nav>

        <div class="flex items-center gap-2">
          <span class="text-sm opacity-80">{{ userId }}</span>
          @if (role) {
            <span class="px-2 py-1 rounded text-xs font-semibold"
                  [style.background-color]="roleBadgeColor"
                  style="color: white;">
              {{ role }}
            </span>
          }
          <button mat-icon-button (click)="logout()" title="Logout" style="color: white;">
            <mat-icon>logout</mat-icon>
          </button>
        </div>
      </mat-toolbar>

      <main class="flex-1 p-6 bg-gray-50">
        <router-outlet />
      </main>
    </div>
  `,
})
export class ShellComponent {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  get role() {
    return this.authService.userRole();
  }

  get userId() {
    return this.authService.userId();
  }

  get roleBadgeColor(): string {
    switch (this.role) {
      case 'SELLER':
        return '#2196F3';
      case 'BORROWER':
        return '#4CAF50';
      case 'BANKER':
        return '#9C27B0';
      default:
        return '#757575';
    }
  }

  logout(): void {
    this.authService.logout();
    this.router.navigate(['/login']);
  }
}

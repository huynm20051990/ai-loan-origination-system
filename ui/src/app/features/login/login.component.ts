import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { AuthService } from '../../core/auth/auth.service';

interface RoleCard {
  role: 'SELLER' | 'BORROWER' | 'BANKER';
  icon: string;
  title: string;
  description: string;
  username: string;
  password: string;
  color: string;
  loading: boolean;
}

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [
    CommonModule,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatSnackBarModule,
    MatProgressSpinnerModule,
  ],
  template: `
    <div class="min-h-screen flex flex-col" style="background: linear-gradient(135deg, #0F2044 0%, #1a3a7c 100%);">
      <!-- Header -->
      <div class="flex flex-col items-center pt-16 pb-10 px-4">
        <div class="flex items-center gap-3 mb-3">
          <mat-icon class="text-5xl" style="font-size: 48px; width: 48px; height: 48px; color: #C9A227;">
            account_balance
          </mat-icon>
          <h1 class="text-5xl font-bold tracking-tight" style="color: white; margin: 0;">
            LoanOriginate <span style="color: #C9A227;">AI</span>
          </h1>
        </div>
        <p class="text-lg opacity-80 text-center" style="color: #d4d4d4; max-width: 500px;">
          AI-Powered Mortgage Origination Platform
        </p>
        <div class="mt-2 w-24 h-1 rounded" style="background-color: #C9A227;"></div>
      </div>

      <!-- Role Cards -->
      <div class="flex flex-wrap justify-center gap-6 px-6 pb-16">
        @for (card of roleCards; track card.role) {
          <mat-card class="w-80 shadow-xl" style="border-top: 4px solid {{ card.color }};">
            <mat-card-header class="pb-4">
              <div class="flex flex-col items-center w-full pt-4">
                <div class="w-16 h-16 rounded-full flex items-center justify-center mb-3"
                     [style.background-color]="card.color + '22'">
                  <mat-icon class="text-4xl" [style.color]="card.color"
                            style="font-size: 36px; width: 36px; height: 36px;">
                    {{ card.icon }}
                  </mat-icon>
                </div>
                <mat-card-title class="text-center text-xl font-bold">{{ card.title }}</mat-card-title>
              </div>
            </mat-card-header>

            <mat-card-content class="px-4">
              <p class="text-gray-600 text-sm text-center mb-4">{{ card.description }}</p>

              <div class="rounded-lg p-3 mb-4" style="background-color: #f8f9fa; border: 1px solid #e9ecef;">
                <p class="text-xs font-semibold text-gray-500 uppercase tracking-wider mb-2">
                  Demo Credentials
                </p>
                <div class="font-mono text-sm space-y-1">
                  <div class="flex justify-between">
                    <span class="text-gray-500">Username:</span>
                    <span class="font-semibold text-gray-800">{{ card.username }}</span>
                  </div>
                  <div class="flex justify-between">
                    <span class="text-gray-500">Password:</span>
                    <span class="font-semibold text-gray-800">{{ card.password }}</span>
                  </div>
                </div>
              </div>
            </mat-card-content>

            <mat-card-actions class="px-4 pb-4">
              <button
                mat-raised-button
                class="w-full"
                [style.background-color]="card.color"
                style="color: white;"
                [disabled]="card.loading"
                (click)="loginAs(card)"
              >
                @if (card.loading) {
                  Signing in...
                } @else {
                  <ng-container>
                    <mat-icon style="margin-right: 6px;">login</mat-icon>
                    Login as {{ card.title }}
                  </ng-container>
                }
              </button>
            </mat-card-actions>
          </mat-card>
        }
      </div>

      <!-- Footer -->
      <div class="text-center pb-8" style="color: rgba(255,255,255,0.4);">
        <p class="text-sm">AI Loan Origination System &copy; 2025</p>
      </div>
    </div>
  `,
})
export class LoginComponent {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly snackBar = inject(MatSnackBar);

  roleCards: RoleCard[] = [
    {
      role: 'SELLER',
      icon: 'home',
      title: 'Seller',
      description: 'List and manage properties for sale. Track your listings and their details.',
      username: 'alice-seller',
      password: 'seller123',
      color: '#2196F3',
      loading: false,
    },
    {
      role: 'BORROWER',
      icon: 'person',
      title: 'Borrower',
      description: 'Search for properties and submit loan applications for mortgage approval.',
      username: 'bob-borrower',
      password: 'borrower123',
      color: '#4CAF50',
      loading: false,
    },
    {
      role: 'BANKER',
      icon: 'account_balance',
      title: 'Banker',
      description: 'Review loan applications, assess eligibility, and make approval decisions.',
      username: 'carol-banker',
      password: 'banker123',
      color: '#9C27B0',
      loading: false,
    },
  ];

  async loginAs(card: RoleCard): Promise<void> {
    card.loading = true;
    try {
      await this.authService.loginWithCredentials(card.username, card.password);
      const role = this.authService.userRole();
      switch (role) {
        case 'SELLER':
          await this.router.navigate(['/seller']);
          break;
        case 'BORROWER':
          await this.router.navigate(['/borrower']);
          break;
        case 'BANKER':
          await this.router.navigate(['/banker']);
          break;
        default:
          this.snackBar.open('Unknown role. Please contact support.', 'Close', { duration: 4000 });
      }
    } catch (err) {
      const message = err instanceof Error ? err.message : 'Login failed. Please try again.';
      this.snackBar.open(message, 'Close', {
        duration: 5000,
        panelClass: ['bg-red-600'],
      });
    } finally {
      card.loading = false;
    }
  }
}

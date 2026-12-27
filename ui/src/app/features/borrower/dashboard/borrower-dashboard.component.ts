import { Component, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { CommonModule } from '@angular/common';
import { MatIconModule } from '@angular/material/icon';
import { LoanApplicationService } from '../../../core/services/loan-application.service';
import { AuthService } from '../../../core/auth/auth.service';
import { StatusBadgeComponent } from '../../../shared/components/status-badge/status-badge.component';
import { CurrencyFormatPipe } from '../../../shared/pipes/currency-format.pipe';

@Component({
  selector: 'app-borrower-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink, MatIconModule, StatusBadgeComponent, CurrencyFormatPipe],
  template: `
    <div style="max-width: 860px;">
      <!-- Page header -->
      <div class="mb-8">
        <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Borrower Portal</p>
        <h1 class="text-2xl font-bold leading-tight" style="color: #0F2044;">{{ greeting }}, {{ firstName }}</h1>
        <p class="text-sm mt-1" style="color: #6B7280;">Find your dream home and apply for a mortgage</p>
      </div>

      <!-- Stats row -->
      <div class="grid grid-cols-3 gap-4 mb-8">
        <div class="rounded-xl px-5 py-4"
             style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 1px 3px rgba(0,0,0,0.06);">
          <div class="flex items-center gap-2 mb-2">
            <div class="w-7 h-7 rounded-lg flex items-center justify-center"
                 style="background-color: rgba(5,150,105,0.1);">
              <mat-icon style="font-size: 14px; width: 14px; height: 14px; color: #059669;">description</mat-icon>
            </div>
            <p class="text-xs font-semibold uppercase tracking-widest" style="color: #9CA3AF;">Applications</p>
          </div>
          <p class="text-2xl font-bold" style="color: #0F2044;">{{ totalApplications }}</p>
        </div>
        <div class="rounded-xl px-5 py-4"
             style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 1px 3px rgba(0,0,0,0.06);">
          <div class="flex items-center gap-2 mb-2">
            <div class="w-7 h-7 rounded-lg flex items-center justify-center"
                 style="background-color: rgba(5,150,105,0.1);">
              <mat-icon style="font-size: 14px; width: 14px; height: 14px; color: #059669;">check_circle</mat-icon>
            </div>
            <p class="text-xs font-semibold uppercase tracking-widest" style="color: #9CA3AF;">Approved</p>
          </div>
          <p class="text-2xl font-bold" style="color: #0F2044;">{{ approvedCount }}</p>
        </div>
        <div class="rounded-xl px-5 py-4"
             style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 1px 3px rgba(0,0,0,0.06);">
          <div class="flex items-center gap-2 mb-2">
            <div class="w-7 h-7 rounded-lg flex items-center justify-center"
                 style="background-color: rgba(249,115,22,0.1);">
              <mat-icon style="font-size: 14px; width: 14px; height: 14px; color: #F97316;">schedule</mat-icon>
            </div>
            <p class="text-xs font-semibold uppercase tracking-widest" style="color: #9CA3AF;">In Progress</p>
          </div>
          <p class="text-2xl font-bold" style="color: #0F2044;">{{ pendingCount }}</p>
        </div>
      </div>

      <!-- Quick action cards -->
      <div class="grid grid-cols-2 gap-4 mb-8">
        <a routerLink="/borrower/search"
           class="quick-action flex items-center gap-4 rounded-xl p-5 cursor-pointer"
           style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 1px 3px rgba(0,0,0,0.06); text-decoration: none;">
          <div class="w-11 h-11 rounded-xl flex items-center justify-center flex-shrink-0"
               style="background-color: rgba(5,150,105,0.1);">
            <mat-icon style="color: #059669;">search</mat-icon>
          </div>
          <div>
            <p class="font-semibold text-sm" style="color: #111827;">Search Properties</p>
            <p class="text-xs mt-0.5" style="color: #9CA3AF;">Use AI-powered semantic search</p>
          </div>
          <mat-icon class="ml-auto" style="color: #D1D5DB; font-size: 18px; width: 18px; height: 18px;">chevron_right</mat-icon>
        </a>

        <a routerLink="/borrower/applications"
           class="quick-action flex items-center gap-4 rounded-xl p-5 cursor-pointer"
           style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 1px 3px rgba(0,0,0,0.06); text-decoration: none;">
          <div class="w-11 h-11 rounded-xl flex items-center justify-center flex-shrink-0"
               style="background-color: rgba(5,150,105,0.1);">
            <mat-icon style="color: #059669;">description</mat-icon>
          </div>
          <div>
            <p class="font-semibold text-sm" style="color: #111827;">My Application</p>
            <p class="text-xs mt-0.5" style="color: #9CA3AF;">Track your loan applications</p>
          </div>
          <mat-icon class="ml-auto" style="color: #D1D5DB; font-size: 18px; width: 18px; height: 18px;">chevron_right</mat-icon>
        </a>
      </div>

      <!-- Recent Applications -->
      <div>
        <div class="flex justify-between items-center mb-4">
          <h2 class="text-base font-semibold" style="color: #0F2044;">Recent Applications</h2>
          <a routerLink="/borrower/applications"
             class="text-xs font-semibold" style="color: #059669; text-decoration: none;">View All →</a>
        </div>

        @if (recentApplications.length === 0) {
          <div class="rounded-2xl flex flex-col items-center py-12 px-6 text-center"
               style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 1px 3px rgba(0,0,0,0.06);">
            <div class="w-14 h-14 rounded-2xl flex items-center justify-center mb-4"
                 style="background-color: #F3F4F6;">
              <mat-icon style="font-size: 28px; width: 28px; height: 28px; color: #9CA3AF;">inbox</mat-icon>
            </div>
            <p class="text-sm font-medium mb-1" style="color: #374151;">No applications yet</p>
            <p class="text-xs mb-5" style="color: #9CA3AF;">Search for a property to get started</p>
            <a routerLink="/borrower/search"
               class="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl text-sm font-semibold"
               style="background-color: #059669; color: white; text-decoration: none; box-shadow: 0 2px 8px rgba(5,150,105,0.25);">
              Search for Properties
            </a>
          </div>
        } @else {
          <div class="rounded-2xl overflow-hidden"
               style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 1px 4px rgba(0,0,0,0.06);">
            @for (app of recentApplications; track app.id; let last = $last) {
              <a [routerLink]="['/borrower/applications', app.id]"
                 class="flex items-center justify-between px-5 py-4 cursor-pointer transition-colors app-row"
                 [style.border-bottom]="last ? 'none' : '1px solid #F3F4F6'"
                 style="text-decoration: none;">
                <div class="flex items-center gap-4">
                  <div class="w-9 h-9 rounded-lg flex items-center justify-center flex-shrink-0"
                       style="background-color: rgba(33,150,243,0.08);">
                    <mat-icon style="font-size: 16px; width: 16px; height: 16px; color: #2196F3;">description</mat-icon>
                  </div>
                  <div>
                    <p class="text-sm font-semibold" style="color: #111827;">{{ app.applicationNumber }}</p>
                    <p class="text-xs mt-0.5" style="color: #9CA3AF;">
                      Property: {{ app.propertyId.substring(0, 8) }}...
                    </p>
                  </div>
                </div>
                <div class="flex items-center gap-4">
                  <span class="text-sm font-semibold" style="color: #059669;">{{ app.loanAmount | currencyFormat }}</span>
                  <app-status-badge [status]="app.status" />
                  <mat-icon style="color: #D1D5DB; font-size: 16px; width: 16px; height: 16px;">chevron_right</mat-icon>
                </div>
              </a>
            }
          </div>
        }
      </div>
    </div>

    <style>
      .app-row:hover { background-color: #F9FAFB; }
      .quick-action:hover { box-shadow: 0 4px 12px rgba(0,0,0,0.1) !important; }
    </style>
  `,
})
export class BorrowerDashboardComponent {
  private readonly loanApplicationService = inject(LoanApplicationService);
  private readonly router = inject(Router);
  private readonly authService = inject(AuthService);

  get greeting(): string {
    const hour = new Date().getHours();
    if (hour < 12) return 'Good morning';
    if (hour < 17) return 'Good afternoon';
    return 'Good evening';
  }

  get firstName(): string {
    return this.authService.displayName();
  }

  get recentApplications() {
    const all = this.loanApplicationService.applications$.getValue();
    return all.slice(-3).reverse();
  }

  get totalApplications(): number {
    return this.loanApplicationService.applications$.getValue().length;
  }

  get approvedCount(): number {
    return this.loanApplicationService.applications$.getValue()
      .filter((a) => a.status.value === 'APPROVED').length;
  }

  get pendingCount(): number {
    return this.loanApplicationService.applications$.getValue()
      .filter((a) => a.status.value !== 'APPROVED' && a.status.value !== 'DENIED').length;
  }
}

import { Component, inject, OnInit, DestroyRef } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { MatIconModule } from '@angular/material/icon';
import { LoanApplicationService } from '../../../../core/services/loan-application.service';
import { LoanApplicationResponse } from '../../../../core/models/loan-application.models';
import { StatusBadgeComponent } from '../../../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-approved-applications',
  standalone: true,
  imports: [CommonModule, MatIconModule, StatusBadgeComponent],
  template: `
    <div>
      <!-- Header -->
      <div class="mb-6">
        <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Applications</p>
        <h1 class="text-2xl font-bold leading-tight" style="color: #0F2044;">Approved</h1>
        <p class="text-sm mt-1" style="color: #6B7280;">Applications that have been approved</p>
      </div>

      <!-- Error state -->
      @if (error) {
        <div class="rounded-xl p-4 mb-6 flex items-center gap-3"
             style="background: #FEF2F2; border: 1px solid #FECACA;">
          <mat-icon style="color: #DC2626; font-size: 18px; width: 18px; height: 18px;">error</mat-icon>
          <span class="text-sm" style="color: #991B1B;">Failed to load applications.</span>
          <button class="ml-auto text-sm font-semibold cursor-pointer"
                  style="color: #DC2626; background: none; border: none;"
                  (click)="load()">Retry</button>
        </div>
      }

      <!-- Table card -->
      <div class="rounded-2xl overflow-hidden"
           style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 1px 4px rgba(0,0,0,0.06);">

        <!-- Skeleton -->
        @if (loading) {
          <table class="w-full">
            <thead>
              <tr style="border-bottom: 1px solid #F3F4F6;">
                <th class="text-left px-6 py-3 text-xs font-semibold uppercase tracking-widest" style="color: #9CA3AF; width: 140px;">App #</th>
                <th class="text-left px-6 py-3 text-xs font-semibold uppercase tracking-widest" style="color: #9CA3AF;">Applicant</th>
                <th class="text-left px-6 py-3 text-xs font-semibold uppercase tracking-widest" style="color: #9CA3AF; width: 130px;">Loan Amount</th>
                <th class="text-left px-6 py-3 text-xs font-semibold uppercase tracking-widest" style="color: #9CA3AF; width: 120px;">Submitted</th>
                <th class="text-left px-6 py-3 text-xs font-semibold uppercase tracking-widest" style="color: #9CA3AF; width: 140px;">Status</th>
              </tr>
            </thead>
            <tbody>
              @for (i of skeletonRows; track i) {
                <tr style="border-bottom: 1px solid #F9FAFB;">
                  <td class="px-6 py-4"><div class="skeleton-bar" style="width: 90px; height: 14px;"></div></td>
                  <td class="px-6 py-4">
                    <div class="skeleton-bar mb-1.5" style="width: 120px; height: 14px;"></div>
                    <div class="skeleton-bar" style="width: 160px; height: 12px;"></div>
                  </td>
                  <td class="px-6 py-4"><div class="skeleton-bar" style="width: 80px; height: 14px;"></div></td>
                  <td class="px-6 py-4"><div class="skeleton-bar" style="width: 90px; height: 14px;"></div></td>
                  <td class="px-6 py-4"><div class="skeleton-bar" style="width: 100px; height: 22px; border-radius: 999px;"></div></td>
                </tr>
              }
            </tbody>
          </table>
        }

        <!-- Empty state -->
        @if (!loading && !error && applications.length === 0) {
          <div class="flex flex-col items-center justify-center py-16">
            <div class="w-12 h-12 rounded-full flex items-center justify-center mb-3"
                 style="background: rgba(5,150,105,0.08);">
              <mat-icon style="font-size: 24px; width: 24px; height: 24px; color: #059669;">check_circle</mat-icon>
            </div>
            <p class="text-sm font-semibold" style="color: #374151;">No approved applications</p>
            <p class="text-xs mt-1" style="color: #9CA3AF;">Approved applications will appear here</p>
          </div>
        }

        <!-- Data table -->
        @if (!loading && applications.length > 0) {
          <table class="w-full">
            <thead>
              <tr style="border-bottom: 1px solid #F3F4F6;">
                <th class="text-left px-6 py-3 text-xs font-semibold uppercase tracking-widest" style="color: #9CA3AF; width: 140px;">App #</th>
                <th class="text-left px-6 py-3 text-xs font-semibold uppercase tracking-widest" style="color: #9CA3AF;">Applicant</th>
                <th class="text-left px-6 py-3 text-xs font-semibold uppercase tracking-widest" style="color: #9CA3AF; width: 130px;">Loan Amount</th>
                <th class="text-left px-6 py-3 text-xs font-semibold uppercase tracking-widest" style="color: #9CA3AF; width: 120px;">Submitted</th>
                <th class="text-left px-6 py-3 text-xs font-semibold uppercase tracking-widest" style="color: #9CA3AF; width: 140px;">Status</th>
              </tr>
            </thead>
            <tbody>
              @for (app of applications; track app.id) {
                <tr class="app-row cursor-pointer"
                    style="border-bottom: 1px solid #F9FAFB;"
                    (click)="review(app.id)">
                  <td class="px-6 py-4 text-sm font-mono" style="color: #374151;">{{ app.applicationNumber }}</td>
                  <td class="px-6 py-4">
                    <p class="text-sm font-medium" style="color: #111827;">{{ app.fullName }}</p>
                    <p class="text-xs mt-0.5" style="color: #9CA3AF;">{{ app.email }}</p>
                  </td>
                  <td class="px-6 py-4 text-sm font-semibold" style="color: #0F2044;">\${{ app.loanAmount | number:'1.0-0' }}</td>
                  <td class="px-6 py-4 text-sm" style="color: #6B7280;">{{ app.createdAt | date:'mediumDate' }}</td>
                  <td class="px-6 py-4"><app-status-badge [status]="app.status" /></td>
                </tr>
              }
            </tbody>
          </table>

          <!-- Pagination footer -->
          <div class="flex items-center justify-between px-6 py-3"
               style="border-top: 1px solid #F3F4F6;">
            <p class="text-xs" style="color: #9CA3AF;">
              Showing {{ currentPage * pageSize + 1 }}–{{ min((currentPage + 1) * pageSize, totalElements) }} of {{ totalElements }}
            </p>
            <div class="flex items-center gap-2">
              <button class="pagination-btn flex items-center justify-center rounded-lg"
                      style="width: 32px; height: 32px; background: #F9FAFB; border: 1px solid #E5E7EB; color: #6B7280;"
                      [disabled]="currentPage === 0"
                      [style.opacity]="currentPage === 0 ? '0.4' : '1'"
                      (click)="goToPage(currentPage - 1)">
                <mat-icon style="font-size: 16px; width: 16px; height: 16px;">chevron_left</mat-icon>
              </button>
              <span class="text-xs font-medium px-3 py-1 rounded-lg"
                    style="color: #374151; background: #F3F4F6;">{{ currentPage + 1 }} / {{ totalPages }}</span>
              <button class="pagination-btn flex items-center justify-center rounded-lg"
                      style="width: 32px; height: 32px; background: #F9FAFB; border: 1px solid #E5E7EB; color: #6B7280;"
                      [disabled]="currentPage >= totalPages - 1"
                      [style.opacity]="currentPage >= totalPages - 1 ? '0.4' : '1'"
                      (click)="goToPage(currentPage + 1)">
                <mat-icon style="font-size: 16px; width: 16px; height: 16px;">chevron_right</mat-icon>
              </button>
            </div>
          </div>
        }
      </div>
    </div>

    <style>
      .app-row:hover { background-color: rgba(5, 150, 105, 0.03); }
      .skeleton-bar { background: linear-gradient(90deg, #F3F4F6 25%, #E5E7EB 50%, #F3F4F6 75%); background-size: 200% 100%; animation: shimmer 1.4s infinite; border-radius: 4px; }
      @keyframes shimmer { 0% { background-position: 200% 0; } 100% { background-position: -200% 0; } }
      .pagination-btn:hover:not([disabled]) { background: #F3F4F6 !important; }
    </style>
  `,
})
export class ApprovedApplicationsComponent implements OnInit {
  private readonly loanApplicationService = inject(LoanApplicationService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  loading = true;
  error = false;
  applications: LoanApplicationResponse[] = [];
  currentPage = 0;
  pageSize = 20;
  totalElements = 0;
  totalPages = 0;
  readonly skeletonRows = [1, 2, 3, 4, 5];

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    this.error = false;
    this.loanApplicationService
      .getLoanApplicationsForBanker('APPROVED', this.currentPage, this.pageSize)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (page) => {
          this.applications = page.content;
          this.totalElements = page.totalElements;
          this.totalPages = page.totalPages;
          this.loading = false;
        },
        error: () => {
          this.error = true;
          this.loading = false;
        },
      });
  }

  goToPage(page: number): void {
    this.currentPage = page;
    this.load();
  }

  review(id: string): void {
    this.router.navigate(['/banker/applications', id]);
  }

  min(a: number, b: number): number {
    return Math.min(a, b);
  }
}

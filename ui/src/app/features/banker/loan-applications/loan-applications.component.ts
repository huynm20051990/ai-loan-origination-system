import { Component, inject, OnInit, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatIconModule } from '@angular/material/icon';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { LoanApplicationService } from '../../../core/services/loan-application.service';
import { LoanApplicationResponse } from '../../../core/models/loan-application.models';
import { StatusBadgeComponent } from '../../../shared/components/status-badge/status-badge.component';
import {
  LoanApplicationDetailDialogComponent,
  LoanApplicationDialogData,
} from '../loan-application-detail-dialog/loan-application-detail-dialog.component';

@Component({
  selector: 'app-loan-applications',
  standalone: true,
  imports: [CommonModule, MatIconModule, MatDialogModule, StatusBadgeComponent],
  template: `
    <div>
      <!-- Table card -->
      <div class="rounded-2xl overflow-hidden"
           style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 1px 4px rgba(0,0,0,0.06);">

        <!-- Toolbar -->
        <div class="flex items-center gap-3 px-4 pt-4 pb-3" style="border-bottom: 1px solid #F3F4F6;">
          <p class="text-sm font-semibold" style="color: #111827;">
            All Applications
            @if (totalElements > 0) {
              <span class="ml-2 px-2 py-0.5 rounded-full text-xs font-medium"
                    style="background: #F3F4F6; color: #6B7280;">{{ totalElements }}</span>
            }
          </p>
          <div class="flex items-center gap-2">
            <span class="text-xs" style="color: #9CA3AF;">Per page</span>
            <select (change)="onPageSizeChange($event)"
                    style="padding: 4px 8px; border-radius: 8px; border: 1px solid #E5E7EB; background: #F9FAFB; color: #374151; font-size: 12px; cursor: pointer; outline: none;">
              @for (size of pageSizeOptions; track size) {
                <option [value]="size" [selected]="size === pageSize">{{ size }}</option>
              }
            </select>
          </div>
        </div>

        <!-- Empty state -->
        @if (applications.length === 0) {
          <div class="flex flex-col items-center justify-center py-16">
            <div class="w-12 h-12 rounded-full flex items-center justify-center mb-3"
                 style="background: rgba(124,58,237,0.08);">
              <mat-icon style="font-size: 24px; width: 24px; height: 24px; color: #7C3AED;">description</mat-icon>
            </div>
            <p class="text-sm font-semibold" style="color: #374151;">No applications yet</p>
            <p class="text-xs mt-1" style="color: #9CA3AF;">No applications in the system yet</p>
          </div>
        }

        <!-- Data table — horizontally scrollable on mobile -->
        @if (applications.length > 0) {
          <div style="overflow-x: auto;">
          <table class="w-full" style="min-width: 540px;">
            <thead>
              <tr style="border-bottom: 1px solid #F3F4F6;">
                <th class="text-left px-6 py-3 text-xs font-semibold uppercase tracking-widest" style="color: #9CA3AF; width: 140px;">App #</th>
                <th class="text-left px-6 py-3 text-xs font-semibold uppercase tracking-widest" style="color: #9CA3AF; width: 140px;">Status</th>
                <th class="text-left px-6 py-3 text-xs font-semibold uppercase tracking-widest" style="color: #9CA3AF;">Applicant</th>
                <th class="text-left px-6 py-3 text-xs font-semibold uppercase tracking-widest" style="color: #9CA3AF; width: 130px;">Loan Amount</th>
                <th class="text-left px-6 py-3 text-xs font-semibold uppercase tracking-widest" style="color: #9CA3AF; width: 120px;">Submitted</th>
              </tr>
            </thead>
            <tbody>
              @for (app of applications; track app.id) {
                <tr class="app-row cursor-pointer"
                    style="border-bottom: 1px solid #F9FAFB;"
                    (click)="openDetail(app)">
                  <td class="px-6 py-4 text-sm font-mono" style="color: #374151;">{{ app.applicationNumber }}</td>
                  <td class="px-6 py-4"><app-status-badge [status]="app.status" /></td>
                  <td class="px-6 py-4">
                    <p class="text-sm font-medium" style="color: #111827;">{{ app.fullName }}</p>
                    <p class="text-xs mt-0.5" style="color: #9CA3AF;">{{ app.email }}</p>
                  </td>
                  <td class="px-6 py-4 text-sm font-semibold" style="color: #0F2044;">\${{ app.loanAmount | number:'1.0-0' }}</td>
                  <td class="px-6 py-4 text-sm" style="color: #6B7280;">{{ app.createdAt | date:'mediumDate' }}</td>
                </tr>
              }
            </tbody>
          </table>
          </div>

          <!-- Pagination footer -->
          <div class="flex items-center justify-between px-6 py-3"
               style="border-top: 1px solid #F3F4F6;">
            <p class="text-xs" style="color: #9CA3AF;">
              Showing {{ currentPage * pageSize + 1 }}–{{ min((currentPage + 1) * pageSize, totalElements) }} of {{ totalElements }}
            </p>
            <div class="flex items-center gap-2">
              <button class="flex items-center justify-center rounded-lg"
                      style="width: 32px; height: 32px; background: #F9FAFB; border: 1px solid #E5E7EB; color: #6B7280; cursor: pointer;"
                      [disabled]="currentPage === 0"
                      [style.opacity]="currentPage === 0 ? '0.4' : '1'"
                      (click)="goToPage(currentPage - 1)">
                <mat-icon style="font-size: 16px; width: 16px; height: 16px;">chevron_left</mat-icon>
              </button>
              <span class="text-xs font-medium px-3 py-1 rounded-lg"
                    style="color: #374151; background: #F3F4F6;">{{ currentPage + 1 }} / {{ totalPages }}</span>
              <button class="flex items-center justify-center rounded-lg"
                      style="width: 32px; height: 32px; background: #F9FAFB; border: 1px solid #E5E7EB; color: #6B7280; cursor: pointer;"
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
      .app-row:hover { background-color: rgba(124, 58, 237, 0.03); }
      /* Touch targets */
      button { min-height: 40px; min-width: 40px; }
    </style>
  `,
})
export class LoanApplicationsComponent implements OnInit {
  private readonly loanApplicationService = inject(LoanApplicationService);
  private readonly dialog = inject(MatDialog);
  private readonly cdr = inject(ChangeDetectorRef);

  applications: LoanApplicationResponse[] = [];
  currentPage = 0;
  pageSize = 10;
  totalElements = 0;
  totalPages = 0;
  readonly pageSizeOptions = [5, 10, 20, 50];

  ngOnInit(): void {
    this.loadApplications();
  }

  loadApplications(): void {
    this.loanApplicationService
      .getLoanApplicationsForBanker(null, this.currentPage, this.pageSize)
      .subscribe({
        next: (page) => {
          this.applications = page.content;
          this.totalElements = page.totalElements;
          this.totalPages = page.totalPages;
          this.cdr.detectChanges();
        },
        error: (err) => {
          console.error('[LoanApplications] failed to load', err?.status, err?.message, err);
          this.cdr.detectChanges();
        },
      });
  }

  onPageSizeChange(event: Event): void {
    this.pageSize = Number((event.target as HTMLSelectElement).value);
    this.currentPage = 0;
    this.loadApplications();
  }

  goToPage(page: number): void {
    this.currentPage = page;
    this.loadApplications();
  }

  openDetail(application: LoanApplicationResponse): void {
    const dialogRef = this.dialog.open(LoanApplicationDetailDialogComponent, {
      data: { application } as LoanApplicationDialogData,
      panelClass: 'loan-detail-dialog',
      disableClose: false,
    });

    dialogRef.afterClosed().subscribe((result) => {
      if (result?.refreshed) {
        this.loadApplications();
      }
    });
  }

  min(a: number, b: number): number {
    return Math.min(a, b);
  }
}

import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatIconModule } from '@angular/material/icon';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { BehaviorSubject } from 'rxjs';
import { LoanApplicationService } from '../../../core/services/loan-application.service';
import { LoanApplicationResponse, PagedResponse } from '../../../core/models/loan-application.models';
import { StatusBadgeComponent } from '../../../shared/components/status-badge/status-badge.component';
import {
  LoanApplicationDetailDialogComponent,
  LoanApplicationDialogData,
} from '../loan-application-detail-dialog/loan-application-detail-dialog.component';

type FilterTab = 'ALL' | 'PENDING_APPROVAL' | 'APPROVED' | 'DENIED';

interface TabConfig {
  label: string;
  value: FilterTab;
}

@Component({
  selector: 'app-loan-applications',
  standalone: true,
  imports: [CommonModule, MatIconModule, MatDialogModule, StatusBadgeComponent],
  template: `
    <div>
      <!-- Stats row -->
      <div class="grid grid-cols-3 gap-4 mb-6">
        <div class="rounded-xl px-5 py-4 cursor-pointer stat-card"
             style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 1px 3px rgba(0,0,0,0.06);"
             (click)="setFilter('PENDING_APPROVAL')">
          <div class="flex items-center gap-2 mb-2">
            <div class="w-7 h-7 rounded-lg flex items-center justify-center"
                 style="background: rgba(124,58,237,0.1);">
              <mat-icon style="font-size: 14px; width: 14px; height: 14px; color: #7C3AED;">pending</mat-icon>
            </div>
            <p class="text-xs font-semibold uppercase tracking-widest" style="color: #9CA3AF;">Pending</p>
          </div>
          <p class="text-2xl font-bold" style="color: #0F2044;">{{ pendingCount }}</p>
        </div>
        <div class="rounded-xl px-5 py-4 cursor-pointer stat-card"
             style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 1px 3px rgba(0,0,0,0.06);"
             (click)="setFilter('APPROVED')">
          <div class="flex items-center gap-2 mb-2">
            <div class="w-7 h-7 rounded-lg flex items-center justify-center"
                 style="background: rgba(5,150,105,0.1);">
              <mat-icon style="font-size: 14px; width: 14px; height: 14px; color: #059669;">check_circle</mat-icon>
            </div>
            <p class="text-xs font-semibold uppercase tracking-widest" style="color: #9CA3AF;">Approved</p>
          </div>
          <p class="text-2xl font-bold" style="color: #0F2044;">{{ approvedCount }}</p>
        </div>
        <div class="rounded-xl px-5 py-4 cursor-pointer stat-card"
             style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 1px 3px rgba(0,0,0,0.06);"
             (click)="setFilter('DENIED')">
          <div class="flex items-center gap-2 mb-2">
            <div class="w-7 h-7 rounded-lg flex items-center justify-center"
                 style="background: rgba(239,68,68,0.1);">
              <mat-icon style="font-size: 14px; width: 14px; height: 14px; color: #EF4444;">cancel</mat-icon>
            </div>
            <p class="text-xs font-semibold uppercase tracking-widest" style="color: #9CA3AF;">Denied</p>
          </div>
          <p class="text-2xl font-bold" style="color: #0F2044;">{{ deniedCount }}</p>
        </div>
      </div>

      <!-- Table card -->
      <div class="rounded-2xl overflow-hidden"
           style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 1px 4px rgba(0,0,0,0.06);">

        <!-- Filter tabs -->
        <div class="flex items-center gap-1 px-4 pt-4 pb-3" style="border-bottom: 1px solid #F3F4F6;">
          @for (tab of tabs; track tab.value) {
            <button class="filter-tab px-4 py-1.5 rounded-lg text-sm font-medium cursor-pointer"
                    [class.tab-active]="activeFilter === tab.value"
                    style="border: none; transition: all 0.15s;"
                    (click)="setFilter(tab.value)">
              {{ tab.label }}
            </button>
          }
        </div>

        <!-- Empty state -->
        @if (applications.length === 0) {
          <div class="flex flex-col items-center justify-center py-16">
            <div class="w-12 h-12 rounded-full flex items-center justify-center mb-3"
                 style="background: rgba(124,58,237,0.08);">
              <mat-icon style="font-size: 24px; width: 24px; height: 24px; color: #7C3AED;">description</mat-icon>
            </div>
            <p class="text-sm font-semibold" style="color: #374151;">No applications yet</p>
            <p class="text-xs mt-1" style="color: #9CA3AF;">
              {{ activeFilter === 'ALL' ? 'No applications in the system yet' : 'No ' + activeFilterLabel.toLowerCase() + ' applications' }}
            </p>
          </div>
        }

        <!-- Data table -->
        @if (applications.length > 0) {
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
                    (click)="openDetail(app)">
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
      .filter-tab { background: transparent; color: #6B7280; }
      .filter-tab:hover { background: #F9FAFB; color: #111827; }
      .tab-active { background: rgba(124,58,237,0.08) !important; color: #7C3AED !important; font-weight: 600 !important; }
      .stat-card:hover { border-color: #C4B5FD !important; box-shadow: 0 2px 8px rgba(124,58,237,0.1) !important; }
    </style>
  `,
})
export class LoanApplicationsComponent implements OnInit {
  private readonly loanApplicationService = inject(LoanApplicationService);
  private readonly dialog = inject(MatDialog);

  applications: LoanApplicationResponse[] = [];
  activeFilter: FilterTab = 'ALL';
  currentPage = 0;
  pageSize = 20;
  totalElements = 0;
  totalPages = 0;
  pendingCount = 0;
  approvedCount = 0;
  deniedCount = 0;

  readonly tabs: TabConfig[] = [
    { label: 'All', value: 'ALL' },
    { label: 'Pending', value: 'PENDING_APPROVAL' },
    { label: 'Approved', value: 'APPROVED' },
    { label: 'Denied', value: 'DENIED' },
  ];

  get activeFilterLabel(): string {
    return this.tabs.find((t) => t.value === this.activeFilter)?.label ?? 'All';
  }

  ngOnInit(): void {
    this.loadStats();
    this.loadApplications();
  }

  loadStats(): void {
    const load = (status: string) =>
      this.loanApplicationService.getLoanApplicationsForBanker(status, 0, 1).subscribe({
        next: (page) => {
          if (status === 'PENDING_APPROVAL') this.pendingCount = page.totalElements;
          if (status === 'APPROVED') this.approvedCount = page.totalElements;
          if (status === 'DENIED') this.deniedCount = page.totalElements;
        },
      });
    load('PENDING_APPROVAL');
    load('APPROVED');
    load('DENIED');
  }

  loadApplications(): void {
    const status = this.activeFilter === 'ALL' ? null : this.activeFilter;
    this.loanApplicationService
      .getLoanApplicationsForBanker(status, this.currentPage, this.pageSize)
      .subscribe({
        next: (page) => {
          this.applications = page.content;
          this.totalElements = page.totalElements;
          this.totalPages = page.totalPages;
        },
      });
  }

  setFilter(filter: FilterTab): void {
    this.activeFilter = filter;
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
        this.loadStats();
        this.loadApplications();
      }
    });
  }

  min(a: number, b: number): number {
    return Math.min(a, b);
  }
}

import { Component, inject, OnInit, OnDestroy } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { Subject, timer } from 'rxjs';
import { takeUntil, switchMap } from 'rxjs/operators';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatStepperModule } from '@angular/material/stepper';
import { MatDividerModule } from '@angular/material/divider';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { LoanApplicationService } from '../../../core/services/loan-application.service';
import { AssessmentService } from '../../../core/services/assessment.service';
import { LoanApplicationResponse } from '../../../core/models/loan-application.models';
import { AssessmentResponse } from '../../../core/models/assessment.models';
import { StatusBadgeComponent } from '../../../shared/components/status-badge/status-badge.component';
import { CurrencyFormatPipe } from '../../../shared/pipes/currency-format.pipe';
import { LoadingSpinnerComponent } from '../../../shared/components/loading-spinner/loading-spinner.component';

@Component({
  selector: 'app-loan-application-detail',
  standalone: true,
  imports: [
    CommonModule,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatStepperModule,
    MatDividerModule,
    MatSnackBarModule,
    MatProgressSpinnerModule,
    StatusBadgeComponent,
    CurrencyFormatPipe,
    LoadingSpinnerComponent,
  ],
  template: `
    <app-loading-spinner [loading]="loading" />

    <div class="max-w-3xl mx-auto">
      <div class="flex items-center gap-3 mb-6">
        <button mat-icon-button (click)="goBack()">
          <mat-icon>arrow_back</mat-icon>
        </button>
        <div class="flex-1">
          <h1 class="text-2xl font-bold text-gray-800">Application Detail</h1>
          @if (application) {
            <p class="text-gray-500 text-sm font-mono">{{ application.applicationNumber }}</p>
          }
        </div>
        @if (application) {
          <app-status-badge [status]="application.status" />
        }
      </div>

      @if (application) {
        <!-- Status Timeline -->
        <mat-card class="mb-6">
          <mat-card-header class="p-4">
            <mat-card-title>Application Progress</mat-card-title>
          </mat-card-header>
          <mat-card-content class="px-4 pb-4">
            <mat-stepper orientation="horizontal" [selectedIndex]="currentStepIndex" [linear]="false">
              <mat-step label="Submitted" [completed]="isStepComplete('SUBMITTED')" />
              <mat-step label="Under Review" [completed]="isStepComplete('ASSESSING')" />
              <mat-step label="Pending Approval" [completed]="isStepComplete('PENDING_APPROVAL')" />
              <mat-step [label]="terminalLabel" [completed]="isTerminal()" />
            </mat-stepper>
          </mat-card-content>
        </mat-card>

        <!-- Application Details -->
        <mat-card class="mb-6">
          <mat-card-header class="p-4">
            <mat-card-title>Application Details</mat-card-title>
          </mat-card-header>
          <mat-divider />
          <mat-card-content class="p-6">
            <div class="grid grid-cols-2 gap-4">
              <div>
                <label class="text-xs uppercase tracking-wider text-gray-400 font-semibold">Property ID</label>
                <p class="font-mono text-sm mt-1">{{ application.propertyId }}</p>
              </div>
              <div>
                <label class="text-xs uppercase tracking-wider text-gray-400 font-semibold">Loan Amount</label>
                <p class="font-semibold text-green-700 text-lg mt-1">{{ application.loanAmount | currencyFormat }}</p>
              </div>
              <div>
                <label class="text-xs uppercase tracking-wider text-gray-400 font-semibold">Full Name</label>
                <p class="mt-1">{{ application.fullName }}</p>
              </div>
              <div>
                <label class="text-xs uppercase tracking-wider text-gray-400 font-semibold">Email</label>
                <p class="mt-1">{{ application.email }}</p>
              </div>
              <div>
                <label class="text-xs uppercase tracking-wider text-gray-400 font-semibold">Date of Birth</label>
                <p class="mt-1">{{ application.dateOfBirth }}</p>
              </div>
              @if (application.loanPurpose) {
                <div>
                  <label class="text-xs uppercase tracking-wider text-gray-400 font-semibold">Loan Purpose</label>
                  <p class="mt-1">{{ application.loanPurpose }}</p>
                </div>
              }
              <div>
                <label class="text-xs uppercase tracking-wider text-gray-400 font-semibold">Submitted</label>
                <p class="mt-1">{{ application.createdAt | date: 'medium' }}</p>
              </div>
              <div>
                <label class="text-xs uppercase tracking-wider text-gray-400 font-semibold">Last Updated</label>
                <p class="mt-1">{{ application.createdAt | date: 'medium' }}</p>
              </div>
            </div>

            @if (application.reason) {
              <mat-divider class="my-4" />
              <div class="p-3 rounded-lg bg-red-50 border border-red-200">
                <label class="text-xs uppercase tracking-wider text-red-500 font-semibold">Decision Reason</label>
                <p class="mt-1 text-red-700">{{ application.reason }}</p>
              </div>
            }
          </mat-card-content>
        </mat-card>

        <!-- Assessment Section -->
        @if (assessment) {
          <mat-card class="mb-6">
            <mat-card-header class="p-4">
              <mat-card-title>Assessment Results</mat-card-title>
            </mat-card-header>
            <mat-divider />
            <mat-card-content class="p-6">
              <div class="grid grid-cols-2 gap-4">
                <div>
                  <label class="text-xs uppercase tracking-wider text-gray-400 font-semibold">Status</label>
                  <p class="mt-1 font-medium">{{ assessment.status }}</p>
                </div>
                @if (assessment.creditReport) {
                  <div>
                    <label class="text-xs uppercase tracking-wider text-gray-400 font-semibold">Credit Score</label>
                    <p class="mt-1 font-semibold text-blue-700">{{ assessment.creditReport.creditScore }}</p>
                  </div>
                  <div>
                    <label class="text-xs uppercase tracking-wider text-gray-400 font-semibold">Total Debt</label>
                    <p class="mt-1">\${{ assessment.creditReport.totalDebt | number:'1.0-0' }}</p>
                  </div>
                }
                @if (assessment.employmentHistory) {
                  <div>
                    <label class="text-xs uppercase tracking-wider text-gray-400 font-semibold">Annual Salary</label>
                    <p class="mt-1">\${{ assessment.employmentHistory.annualSalary | number:'1.0-0' }}</p>
                  </div>
                }
              </div>
              @if (assessment.llmDecision?.reason || assessment.eligibilityReason) {
                <mat-divider class="my-4" />
                <div>
                  <label class="text-xs uppercase tracking-wider text-gray-400 font-semibold">AI Reasoning</label>
                  <p class="mt-1 text-gray-700">{{ assessment.llmDecision?.reason ?? assessment.eligibilityReason }}</p>
                </div>
              }
            </mat-card-content>
          </mat-card>
        }

        <!-- Actions -->
        <mat-card>
          <mat-card-content class="p-4">
            <div class="flex justify-between items-center">
              <div>
                @if (polling) {
                  <div class="flex items-center gap-2 text-blue-600">
                    <mat-spinner diameter="20" />
                    <span class="text-sm">Assessment in progress...</span>
                  </div>
                }
              </div>
              <button
                mat-raised-button
                color="primary"
                [disabled]="application.status.value !== 'SUBMITTED' || startingAssessment || polling"
                (click)="startAssessment()"
              >
                @if (startingAssessment) {
                  Starting...
                } @else {
                  <ng-container>
                    <mat-icon>play_arrow</mat-icon>
                    Start Assessment
                  </ng-container>
                }
              </button>
            </div>
          </mat-card-content>
        </mat-card>
      }
    </div>
  `,
})
export class LoanApplicationDetailComponent implements OnInit, OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly loanApplicationService = inject(LoanApplicationService);
  private readonly assessmentService = inject(AssessmentService);
  private readonly snackBar = inject(MatSnackBar);
  private readonly destroy$ = new Subject<void>();

  application: LoanApplicationResponse | null = null;
  assessment: AssessmentResponse | null = null;
  loading = false;
  startingAssessment = false;
  polling = false;

  private readonly statusOrder = ['SUBMITTED', 'ASSESSING', 'PENDING_APPROVAL'];

  get currentStepIndex(): number {
    if (!this.application) return 0;
    const val = this.application.status.value;
    const idx = this.statusOrder.indexOf(val);
    if (idx >= 0) return idx;
    if (this.isTerminal()) return 3;
    return 0;
  }

  get terminalLabel(): string {
    if (!this.application) return 'Decision';
    const val = this.application.status.value;
    if (val === 'APPROVED') return 'Approved';
    if (val === 'DENIED') return 'Denied';
    if (val === 'INELIGIBLE') return 'Ineligible';
    if (val === 'CLOSED') return 'Closed';
    return 'Decision';
  }

  isStepComplete(step: string): boolean {
    if (!this.application) return false;
    const val = this.application.status.value;
    const currentIdx = this.statusOrder.indexOf(val);
    const stepIdx = this.statusOrder.indexOf(step);
    return currentIdx > stepIdx || this.isTerminal();
  }

  isTerminal(): boolean {
    const terminal = ['APPROVED', 'DENIED', 'INELIGIBLE', 'CLOSED'];
    return terminal.includes(this.application?.status.value ?? '');
  }

  ngOnInit(): void {
    const navState = history.state as { application?: LoanApplicationResponse };
    if (navState?.application) {
      this.application = navState.application;
    }

    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.loading = !this.application;
      this.loanApplicationService.getLoanApplication(id).subscribe({
        next: (app) => {
          this.application = app;
          this.loading = false;
        },
        error: () => {
          this.loading = false;
          if (!this.application) {
            this.snackBar.open('Application not found', 'Close', { duration: 3000 });
            this.router.navigate(['/borrower/applications']);
          }
        },
      });
    }
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  startAssessment(): void {
    if (!this.application) return;
    this.startingAssessment = true;

    this.assessmentService.startAssessment(this.application.id).subscribe({
      next: (assessment) => {
        this.assessment = assessment;
        this.startingAssessment = false;
        this.pollAssessment(assessment.id);
      },
      error: () => {
        this.snackBar.open('Failed to start assessment', 'Close', { duration: 3000 });
        this.startingAssessment = false;
      },
    });
  }

  private pollAssessment(assessmentId: string): void {
    this.polling = true;
    timer(0, 3000)
      .pipe(
        takeUntil(this.destroy$),
        switchMap(() => this.assessmentService.getAssessment(assessmentId))
      )
      .subscribe({
        next: (assessment) => {
          this.assessment = assessment;
          const doneStatuses = ['COMPLETED', 'FAILED', 'ERROR'];
          if (doneStatuses.includes(assessment.status)) {
            this.polling = false;
            this.destroy$.next();
            // Reload application to get updated status
            if (this.application) {
              this.loanApplicationService
                .getLoanApplication(this.application.id)
                .subscribe((app) => {
                  this.application = app;
                });
            }
          }
        },
        error: () => {
          this.polling = false;
        },
      });
  }

  goBack(): void {
    this.router.navigate(['/borrower/applications']);
  }

  formatEnum(value: string): string {
    return value.replace(/_/g, ' ').replace(/\b\w/g, (c) => c.toUpperCase());
  }
}

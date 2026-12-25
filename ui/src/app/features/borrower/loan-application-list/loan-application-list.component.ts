import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { CommonModule, AsyncPipe } from '@angular/common';
import { MatTableModule } from '@angular/material/table';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatCardModule } from '@angular/material/card';
import { LoanApplicationService } from '../../../core/services/loan-application.service';
import { StatusBadgeComponent } from '../../../shared/components/status-badge/status-badge.component';
import { CurrencyFormatPipe } from '../../../shared/pipes/currency-format.pipe';
import { EmptyStateComponent } from '../../../shared/components/empty-state/empty-state.component';

@Component({
  selector: 'app-loan-application-list',
  standalone: true,
  imports: [
    CommonModule,
    AsyncPipe,
    MatTableModule,
    MatButtonModule,
    MatIconModule,
    MatCardModule,
    StatusBadgeComponent,
    CurrencyFormatPipe,
    EmptyStateComponent,
  ],
  template: `
    <div class="flex justify-between items-center mb-6">
      <div>
        <h1 class="text-2xl font-bold text-gray-800">My Loan Applications</h1>
        <p class="text-gray-500 text-sm">Track all your mortgage applications</p>
      </div>
      <button mat-raised-button color="primary" (click)="newApplication()">
        <mat-icon>add</mat-icon>
        New Application
      </button>
    </div>

    @if ((applications$ | async)?.length === 0) {
      <app-empty-state
        message="No loan applications yet. Search for a property to get started."
        icon="description"
      />
    } @else {
      <mat-card>
        <table mat-table [dataSource]="(applications$ | async) ?? []" class="w-full">
          <ng-container matColumnDef="applicationNumber">
            <th mat-header-cell *matHeaderCellDef>Application #</th>
            <td mat-cell *matCellDef="let row" class="font-mono text-sm font-medium">
              {{ row.applicationNumber }}
            </td>
          </ng-container>

          <ng-container matColumnDef="propertyId">
            <th mat-header-cell *matHeaderCellDef>Property ID</th>
            <td mat-cell *matCellDef="let row" class="font-mono text-xs text-gray-500">
              {{ row.propertyId.substring(0, 8) }}...
            </td>
          </ng-container>

          <ng-container matColumnDef="loanAmount">
            <th mat-header-cell *matHeaderCellDef>Loan Amount</th>
            <td mat-cell *matCellDef="let row" class="font-semibold text-green-700">
              {{ row.loanAmount | currencyFormat }}
            </td>
          </ng-container>

          <ng-container matColumnDef="status">
            <th mat-header-cell *matHeaderCellDef>Status</th>
            <td mat-cell *matCellDef="let row">
              <app-status-badge [status]="row.status" />
            </td>
          </ng-container>

          <ng-container matColumnDef="submittedAt">
            <th mat-header-cell *matHeaderCellDef>Submitted</th>
            <td mat-cell *matCellDef="let row">{{ row.submittedAt | date: 'mediumDate' }}</td>
          </ng-container>

          <ng-container matColumnDef="actions">
            <th mat-header-cell *matHeaderCellDef></th>
            <td mat-cell *matCellDef="let row">
              <button mat-icon-button color="primary" (click)="viewDetail(row.id)" title="View">
                <mat-icon>chevron_right</mat-icon>
              </button>
            </td>
          </ng-container>

          <tr mat-header-row *matHeaderRowDef="displayedColumns"></tr>
          <tr mat-row *matRowDef="let row; columns: displayedColumns;"
              class="cursor-pointer hover:bg-gray-50"
              (click)="viewDetail(row.id)"></tr>
        </table>
      </mat-card>
    }
  `,
})
export class LoanApplicationListComponent {
  private readonly loanApplicationService = inject(LoanApplicationService);
  private readonly router = inject(Router);

  readonly applications$ = this.loanApplicationService.applications$;
  readonly displayedColumns = ['applicationNumber', 'propertyId', 'loanAmount', 'status', 'submittedAt', 'actions'];

  newApplication(): void {
    this.router.navigate(['/borrower/applications/new']);
  }

  viewDetail(id: string): void {
    this.router.navigate(['/borrower/applications', id]);
  }
}

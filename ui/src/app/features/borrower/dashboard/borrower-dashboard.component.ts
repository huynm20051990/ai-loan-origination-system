import { Component, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder } from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { LoanApplicationService } from '../../../core/services/loan-application.service';
import { StatusBadgeComponent } from '../../../shared/components/status-badge/status-badge.component';
import { CurrencyFormatPipe } from '../../../shared/pipes/currency-format.pipe';

@Component({
  selector: 'app-borrower-dashboard',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    RouterLink,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatFormFieldModule,
    MatInputModule,
    StatusBadgeComponent,
    CurrencyFormatPipe,
  ],
  template: `
    <div class="max-w-4xl mx-auto">
      <div class="mb-8">
        <h1 class="text-2xl font-bold text-gray-800">Welcome Back</h1>
        <p class="text-gray-500">Find your dream home and apply for a mortgage</p>
      </div>

      <!-- Quick actions -->
      <div class="grid grid-cols-2 gap-4 mb-8">
        <mat-card class="cursor-pointer hover:shadow-md transition-shadow" routerLink="/borrower/search">
          <mat-card-content class="p-6 flex items-center gap-4">
            <div class="w-12 h-12 rounded-full bg-blue-100 flex items-center justify-center">
              <mat-icon class="text-blue-600">search</mat-icon>
            </div>
            <div>
              <p class="font-semibold text-gray-800">Search Properties</p>
              <p class="text-sm text-gray-500">Use AI-powered semantic search</p>
            </div>
          </mat-card-content>
        </mat-card>

        <mat-card class="cursor-pointer hover:shadow-md transition-shadow" routerLink="/borrower/applications">
          <mat-card-content class="p-6 flex items-center gap-4">
            <div class="w-12 h-12 rounded-full bg-green-100 flex items-center justify-center">
              <mat-icon class="text-green-600">description</mat-icon>
            </div>
            <div>
              <p class="font-semibold text-gray-800">My Applications</p>
              <p class="text-sm text-gray-500">Track your loan applications</p>
            </div>
          </mat-card-content>
        </mat-card>
      </div>

      <!-- Recent Applications -->
      <div>
        <div class="flex justify-between items-center mb-4">
          <h2 class="text-lg font-semibold text-gray-700">Recent Applications</h2>
          <a mat-button routerLink="/borrower/applications">View All</a>
        </div>

        @if (recentApplications.length === 0) {
          <mat-card>
            <mat-card-content class="p-8 flex flex-col items-center text-gray-400">
              <mat-icon class="text-5xl mb-3" style="font-size: 48px; width: 48px; height: 48px;">inbox</mat-icon>
              <p>No loan applications yet.</p>
              <a mat-raised-button color="primary" routerLink="/borrower/search" class="mt-3">
                Search for Properties
              </a>
            </mat-card-content>
          </mat-card>
        } @else {
          <div class="space-y-3">
            @for (app of recentApplications; track app.id) {
              <mat-card class="cursor-pointer hover:shadow-md transition-shadow"
                        [routerLink]="['/borrower/applications', app.id]">
                <mat-card-content class="p-4 flex items-center justify-between">
                  <div>
                    <p class="font-medium text-gray-800">{{ app.applicationNumber }}</p>
                    <p class="text-sm text-gray-500">
                      Property: {{ app.propertyId.substring(0, 8) }}...
                    </p>
                  </div>
                  <div class="flex items-center gap-4">
                    <span class="font-semibold text-green-700">{{ app.loanAmount | currencyFormat }}</span>
                    <app-status-badge [status]="app.status" />
                  </div>
                </mat-card-content>
              </mat-card>
            }
          </div>
        }
      </div>
    </div>
  `,
})
export class BorrowerDashboardComponent {
  private readonly loanApplicationService = inject(LoanApplicationService);
  private readonly router = inject(Router);

  get recentApplications() {
    const all = this.loanApplicationService.applications$.getValue();
    return all.slice(-3).reverse();
  }
}

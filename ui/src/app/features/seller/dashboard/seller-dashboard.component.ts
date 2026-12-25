import { Component, inject, OnInit, ChangeDetectorRef } from '@angular/core';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { MatTableModule } from '@angular/material/table';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatCardModule } from '@angular/material/card';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { PropertyService } from '../../../core/services/property.service';
import { AuthService } from '../../../core/auth/auth.service';
import { PropertyResponse } from '../../../core/models/property.models';
import { CurrencyFormatPipe } from '../../../shared/pipes/currency-format.pipe';
import { LoadingSpinnerComponent } from '../../../shared/components/loading-spinner/loading-spinner.component';
import { EmptyStateComponent } from '../../../shared/components/empty-state/empty-state.component';
import {
  ConfirmDialogComponent,
  ConfirmDialogData,
} from '../../../shared/components/confirm-dialog/confirm-dialog.component';

@Component({
  selector: 'app-seller-dashboard',
  standalone: true,
  imports: [
    CommonModule,
    MatTableModule,
    MatButtonModule,
    MatIconModule,
    MatCardModule,
    MatDialogModule,
    MatSnackBarModule,
    CurrencyFormatPipe,
    LoadingSpinnerComponent,
    EmptyStateComponent,
  ],
  template: `
    <app-loading-spinner [loading]="loading" />

    <div class="flex justify-between items-center mb-6">
      <div>
        <h1 class="text-2xl font-bold text-gray-800">My Properties</h1>
        <p class="text-gray-500 text-sm mt-1">Manage your property listings</p>
      </div>
      <button mat-raised-button color="primary" (click)="addProperty()">
        <mat-icon>add</mat-icon>
        Add Property
      </button>
    </div>

    @if (!loading && properties.length === 0) {
      <app-empty-state
        message="You have no properties listed yet. Add your first property!"
        icon="home"
      />
    } @else {
      <mat-card>
        <table mat-table [dataSource]="properties" class="w-full">
          <ng-container matColumnDef="address">
            <th mat-header-cell *matHeaderCellDef>Address</th>
            <td mat-cell *matCellDef="let row">
              <div class="font-medium">{{ row.streetAddress }}</div>
              <div class="text-sm text-gray-500">{{ row.city }}, {{ row.state }} {{ row.zipCode }}</div>
            </td>
          </ng-container>

          <ng-container matColumnDef="type">
            <th mat-header-cell *matHeaderCellDef>Type</th>
            <td mat-cell *matCellDef="let row">{{ formatEnum(row.propertyType) }}</td>
          </ng-container>

          <ng-container matColumnDef="usage">
            <th mat-header-cell *matHeaderCellDef>Usage</th>
            <td mat-cell *matCellDef="let row">{{ formatEnum(row.propertyUsage) }}</td>
          </ng-container>

          <ng-container matColumnDef="askingPrice">
            <th mat-header-cell *matHeaderCellDef>Asking Price</th>
            <td mat-cell *matCellDef="let row" class="font-semibold text-green-700">
              {{ row.askingPrice | currencyFormat }}
            </td>
          </ng-container>

          <ng-container matColumnDef="bedrooms">
            <th mat-header-cell *matHeaderCellDef>Beds</th>
            <td mat-cell *matCellDef="let row">{{ row.bedrooms }}</td>
          </ng-container>

          <ng-container matColumnDef="bathrooms">
            <th mat-header-cell *matHeaderCellDef>Baths</th>
            <td mat-cell *matCellDef="let row">{{ row.bathrooms }}</td>
          </ng-container>

          <ng-container matColumnDef="createdAt">
            <th mat-header-cell *matHeaderCellDef>Listed</th>
            <td mat-cell *matCellDef="let row">{{ row.createdAt | date: 'mediumDate' }}</td>
          </ng-container>

          <ng-container matColumnDef="actions">
            <th mat-header-cell *matHeaderCellDef>Actions</th>
            <td mat-cell *matCellDef="let row">
              <div class="flex gap-1">
                <button mat-icon-button color="primary" (click)="viewProperty(row)" title="View">
                  <mat-icon>visibility</mat-icon>
                </button>
                <button mat-icon-button (click)="editProperty(row)" title="Edit">
                  <mat-icon>edit</mat-icon>
                </button>
                <button mat-icon-button color="warn" (click)="deleteProperty(row)" title="Delete">
                  <mat-icon>delete</mat-icon>
                </button>
              </div>
            </td>
          </ng-container>

          <tr mat-header-row *matHeaderRowDef="displayedColumns"></tr>
          <tr mat-row *matRowDef="let row; columns: displayedColumns;"></tr>
        </table>
      </mat-card>
    }
  `,
})
export class SellerDashboardComponent implements OnInit {
  private readonly propertyService = inject(PropertyService);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);
  private readonly cdr = inject(ChangeDetectorRef);

  properties: PropertyResponse[] = [];
  loading = false;
  displayedColumns = ['address', 'type', 'usage', 'askingPrice', 'bedrooms', 'bathrooms', 'createdAt', 'actions'];

  ngOnInit(): void {
    this.loadProperties();
  }

  loadProperties(): void {
    this.loading = true;
    const sellerId = this.authService.userId();
    this.propertyService.listSellerProperties(sellerId).subscribe({
      next: (data) => {
        this.properties = data;
        this.loading = false;
        this.cdr.detectChanges();
      },
      error: () => {
        this.loading = false;
        this.cdr.detectChanges();
        this.snackBar.open('Failed to load properties', 'Close', { duration: 3000 });
      },
    });
  }

  addProperty(): void {
    this.router.navigate(['/seller/properties/new']);
  }

  viewProperty(property: PropertyResponse): void {
    this.router.navigate(['/seller/properties', property.id]);
  }

  editProperty(property: PropertyResponse): void {
    this.router.navigate(['/seller/properties', property.id, 'edit']);
  }

  deleteProperty(property: PropertyResponse): void {
    const dialogRef = this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: 'Delete Property',
        message: `Are you sure you want to delete "${property.streetAddress}"? This action cannot be undone.`,
        confirmLabel: 'Delete',
        confirmColor: 'warn',
      } as ConfirmDialogData,
    });

    dialogRef.afterClosed().subscribe((confirmed) => {
      if (confirmed) {
        this.propertyService.deleteProperty(property.id).subscribe({
          next: () => {
            this.snackBar.open('Property deleted successfully', 'Close', { duration: 3000 });
            this.loadProperties();
          },
          error: () => {
            this.snackBar.open('Failed to delete property', 'Close', { duration: 3000 });
          },
        });
      }
    });
  }

  formatEnum(value: string): string {
    return value.replace(/_/g, ' ').replace(/\b\w/g, (c) => c.toUpperCase());
  }
}

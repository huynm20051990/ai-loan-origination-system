import { Component, inject, OnInit, ChangeDetectorRef } from '@angular/core';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { MatTableModule } from '@angular/material/table';
import { MatIconModule } from '@angular/material/icon';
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
import {
  PropertyDetailDialogComponent,
} from '../property-detail-dialog/property-detail-dialog.component';

@Component({
  selector: 'app-seller-dashboard',
  standalone: true,
  imports: [
    CommonModule,
    MatTableModule,
    MatIconModule,
    MatDialogModule,
    MatSnackBarModule,
    CurrencyFormatPipe,
    LoadingSpinnerComponent,
    EmptyStateComponent,
  ],
  template: `
    <app-loading-spinner [loading]="loading" />

    <!-- Summary stats -->
    @if (!loading) {
      <div class="stats-grid grid gap-4 mb-8" style="max-width: 480px;">
        <div class="rounded-xl px-5 py-4 flex flex-col justify-between"
             style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 1px 3px rgba(0,0,0,0.06); min-height: 100px;">
          <div>
            <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Total Listings</p>
            <p class="text-3xl font-bold" style="color: #0F2044;">{{ properties.length }}</p>
          </div>
          <div class="flex justify-end mt-2">
            <button
              class="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg text-xs font-semibold cursor-pointer"
              style="background-color: #2563EB; color: white; border: none; box-shadow: 0 1px 4px rgba(37,99,235,0.3);"
              [style.opacity]="loading ? '0.6' : '1'"
              [disabled]="loading"
              (click)="addProperty()"
            >
              <mat-icon style="font-size: 14px; width: 14px; height: 14px;">add</mat-icon>
              Add Property
            </button>
          </div>
        </div>
        <div class="rounded-xl px-5 py-4"
             style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 1px 3px rgba(0,0,0,0.06);">
          <p class="text-xs font-semibold uppercase tracking-widest mb-1" style="color: #9CA3AF;">Portfolio Value</p>
          <p class="text-2xl font-bold" style="color: #0F2044;">{{ totalValue | currencyFormat }}</p>
        </div>
      </div>
    }

    @if (!loading && properties.length === 0) {
      <app-empty-state
        message="You have no properties listed yet. Add your first property!"
        icon="home"
      />
    } @else {
      <!-- Styled table — horizontally scrollable on mobile -->
      <div class="rounded-2xl overflow-hidden"
           style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 1px 4px rgba(0,0,0,0.06); overflow-x: auto;">
        <table mat-table [dataSource]="properties" class="w-full property-table" style="min-width: 640px;">
          <ng-container matColumnDef="address">
            <th mat-header-cell *matHeaderCellDef>Address</th>
            <td mat-cell *matCellDef="let row">
              <div class="font-semibold" style="color: #111827;">{{ row.address.street }}</div>
              <div class="text-xs mt-0.5" style="color: #9CA3AF;">{{ row.address.city }}, {{ row.address.state }} {{ row.address.zip }}</div>
            </td>
          </ng-container>

          <ng-container matColumnDef="type">
            <th mat-header-cell *matHeaderCellDef>Type</th>
            <td mat-cell *matCellDef="let row">
              <span class="text-sm" style="color: #374151;">{{ formatEnum(row.propertyType) }}</span>
            </td>
          </ng-container>

          <ng-container matColumnDef="usage">
            <th mat-header-cell *matHeaderCellDef>Usage</th>
            <td mat-cell *matCellDef="let row">
              <span class="text-sm" style="color: #374151;">{{ formatEnum(row.usage) }}</span>
            </td>
          </ng-container>

          <ng-container matColumnDef="askingPrice">
            <th mat-header-cell *matHeaderCellDef>Asking Price</th>
            <td mat-cell *matCellDef="let row">
              <span class="font-semibold" style="color: #059669;">{{ row.askingPrice | currencyFormat }}</span>
            </td>
          </ng-container>

          <ng-container matColumnDef="bedrooms">
            <th mat-header-cell *matHeaderCellDef>Beds</th>
            <td mat-cell *matCellDef="let row">
              <span class="inline-flex items-center gap-1 text-sm" style="color: #374151;">
                <mat-icon style="font-size: 14px; width: 14px; height: 14px; color: #9CA3AF;">bed</mat-icon>
                {{ row.bedrooms }}
              </span>
            </td>
          </ng-container>

          <ng-container matColumnDef="bathrooms">
            <th mat-header-cell *matHeaderCellDef>Baths</th>
            <td mat-cell *matCellDef="let row">
              <span class="inline-flex items-center gap-1 text-sm" style="color: #374151;">
                <mat-icon style="font-size: 14px; width: 14px; height: 14px; color: #9CA3AF;">bathroom</mat-icon>
                {{ row.bathrooms }}
              </span>
            </td>
          </ng-container>

          <ng-container matColumnDef="createdAt">
            <th mat-header-cell *matHeaderCellDef>Listed</th>
            <td mat-cell *matCellDef="let row">
              <span class="text-sm" style="color: #6B7280;">{{ row.createdAt | date: 'mediumDate' }}</span>
            </td>
          </ng-container>

          <ng-container matColumnDef="actions">
            <th mat-header-cell *matHeaderCellDef></th>
            <td mat-cell *matCellDef="let row">
              <div class="flex gap-1 justify-end">
                <button class="tbl-icon-btn" (click)="viewProperty(row)" title="View"
                        style="color: #2563EB;">
                  <mat-icon style="font-size: 16px; width: 16px; height: 16px;">visibility</mat-icon>
                </button>
                <button class="tbl-icon-btn" (click)="editProperty(row)" title="Edit"
                        style="color: #6B7280;">
                  <mat-icon style="font-size: 16px; width: 16px; height: 16px;">edit</mat-icon>
                </button>
                <button class="tbl-icon-btn" (click)="deleteProperty(row)" title="Delete"
                        style="color: #EF4444;">
                  <mat-icon style="font-size: 16px; width: 16px; height: 16px;">delete</mat-icon>
                </button>
              </div>
            </td>
          </ng-container>

          <tr mat-header-row *matHeaderRowDef="displayedColumns"></tr>
          <tr mat-row *matRowDef="let row; columns: displayedColumns;" class="property-row"></tr>
        </table>
      </div>
    }

    <style>
      .property-table .mat-mdc-header-cell {
        font-size: 11px;
        font-weight: 700;
        text-transform: uppercase;
        letter-spacing: 0.06em;
        color: #9CA3AF !important;
        background-color: #F9FAFB;
        border-bottom: 1px solid #E5E7EB;
        padding: 12px 16px;
      }
      .property-table .mat-mdc-cell {
        padding: 14px 16px;
        border-bottom: 1px solid #F3F4F6;
      }
      .property-row:last-child .mat-mdc-cell {
        border-bottom: none;
      }
      .property-row:hover .mat-mdc-cell {
        background-color: #F9FAFB;
      }
      .tbl-icon-btn {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        width: 30px;
        height: 30px;
        border-radius: 6px;
        border: none;
        background: transparent;
        cursor: pointer;
        transition: background-color 0.1s;
      }
      .tbl-icon-btn:hover { background-color: rgba(0,0,0,0.05); }

      /* Responsive stats grid */
      .stats-grid { grid-template-columns: 1fr; }
      @media (min-width: 400px) { .stats-grid { grid-template-columns: 1fr 1fr; } }
    </style>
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

  get totalValue(): number {
    return this.properties.reduce((sum, p) => sum + p.askingPrice, 0);
  }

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
    const dialogRef = this.dialog.open(PropertyDetailDialogComponent, {
      data: { property },
      panelClass: 'property-detail-panel',
      maxWidth: '100vw',
    });
    dialogRef.afterClosed().subscribe((result) => {
      if (result?.deleted) {
        this.loadProperties();
      }
    });
  }

  editProperty(property: PropertyResponse): void {
    this.router.navigate(['/seller/properties', property.propertyId, 'edit']);
  }

  deleteProperty(property: PropertyResponse): void {
    const dialogRef = this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: 'Delete Property',
        message: `Are you sure you want to delete "${property.address.street}"? This action cannot be undone.`,
        confirmLabel: 'Delete',
        confirmColor: 'warn',
      } as ConfirmDialogData,
    });

    dialogRef.afterClosed().subscribe((confirmed) => {
      if (confirmed) {
        this.propertyService.deleteProperty(property.propertyId).subscribe({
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

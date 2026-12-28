import { Component, inject, ChangeDetectorRef } from '@angular/core';
import { Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { MatIconModule } from '@angular/material/icon';
import { MatDialogRef, MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { PropertyService } from '../../../core/services/property.service';
import { PropertyResponse } from '../../../core/models/property.models';
import { CurrencyFormatPipe } from '../../../shared/pipes/currency-format.pipe';
import {
  ConfirmDialogComponent,
  ConfirmDialogData,
} from '../../../shared/components/confirm-dialog/confirm-dialog.component';
import { MatDialog } from '@angular/material/dialog';

export interface PropertyDetailDialogData {
  property: PropertyResponse;
}

@Component({
  selector: 'app-property-detail-dialog',
  standalone: true,
  imports: [CommonModule, MatIconModule, MatDialogModule, MatSnackBarModule, CurrencyFormatPipe],
  template: `
    <div style="width: 360px; font-family: inherit;">

      <!-- Header -->
      <div class="px-4 pt-4 pb-3"
           style="background: linear-gradient(135deg, #1E3A8A 0%, #2563EB 100%);">
        <div class="flex items-start justify-between gap-2 mb-2">
          <div class="flex-1 min-w-0">
            <p class="text-xs font-semibold mb-1" style="color: rgba(255,255,255,0.65);">
              {{ formatEnum(property.propertyType) }} · {{ formatEnum(property.usage) }}
            </p>
            <h2 class="text-base font-bold leading-snug" style="color: white;">
              {{ property.address.street }}
            </h2>
            <p class="text-xs mt-0.5" style="color: rgba(255,255,255,0.65);">
              {{ property.address.city }}, {{ property.address.state }} {{ property.address.zip }}
            </p>
          </div>
          <button class="flex items-center justify-center rounded-lg flex-shrink-0 cursor-pointer"
                  style="width: 26px; height: 26px; background: rgba(255,255,255,0.15); border: none; color: white; margin-top: 1px;"
                  (click)="close()">
            <mat-icon style="font-size: 15px; width: 15px; height: 15px;">close</mat-icon>
          </button>
        </div>
        <span class="text-base font-bold" style="color: #86EFAC;">{{ property.askingPrice | currencyFormat }}</span>
      </div>

      <!-- Body -->
      <div class="px-4 py-3">

        <!-- Stats row -->
        <div class="grid grid-cols-4 gap-2 mb-3">
          <div class="flex flex-col items-center gap-0.5 py-2 rounded-lg"
               style="background: #F8FAFF; border: 1px solid #EEF2FF;">
            <mat-icon style="font-size: 14px; width: 14px; height: 14px; color: #2563EB;">bed</mat-icon>
            <span class="text-sm font-bold" style="color: #111827;">{{ property.bedrooms }}</span>
            <span class="text-xs" style="color: #9CA3AF;">Beds</span>
          </div>
          <div class="flex flex-col items-center gap-0.5 py-2 rounded-lg"
               style="background: #F0FDF4; border: 1px solid #DCFCE7;">
            <mat-icon style="font-size: 14px; width: 14px; height: 14px; color: #059669;">bathtub</mat-icon>
            <span class="text-sm font-bold" style="color: #111827;">{{ property.bathrooms }}</span>
            <span class="text-xs" style="color: #9CA3AF;">Baths</span>
          </div>
          <div class="flex flex-col items-center gap-0.5 py-2 rounded-lg"
               style="background: #FFF7ED; border: 1px solid #FED7AA;">
            <mat-icon style="font-size: 14px; width: 14px; height: 14px; color: #EA580C;">straighten</mat-icon>
            <span class="text-sm font-bold" style="color: #111827;">{{ property.squareFootage }}</span>
            <span class="text-xs" style="color: #9CA3AF;">sq ft</span>
          </div>
          <div class="flex flex-col items-center gap-0.5 py-2 rounded-lg"
               style="background: #F5F3FF; border: 1px solid #EDE9FE;">
            <mat-icon style="font-size: 14px; width: 14px; height: 14px; color: #7C3AED;">calendar_today</mat-icon>
            <span class="text-sm font-bold" style="color: #111827;">{{ property.yearBuilt }}</span>
            <span class="text-xs" style="color: #9CA3AF;">Built</span>
          </div>
        </div>

        <!-- Key details -->
        <div class="space-y-1.5 mb-3">
          <div class="flex justify-between items-center">
            <span class="text-xs" style="color: #9CA3AF;">Ownership</span>
            <span class="text-xs font-semibold" style="color: #374151;">{{ formatEnum(property.ownershipStatus) }}</span>
          </div>
          <div class="flex justify-between items-center">
            <span class="text-xs" style="color: #9CA3AF;">Listed</span>
            <span class="text-xs font-semibold" style="color: #374151;">{{ property.createdAt | date: 'mediumDate' }}</span>
          </div>
          @if (property.description) {
            <div class="pt-1">
              <p class="text-xs leading-relaxed" style="color: #6B7280; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;">
                {{ property.description }}
              </p>
            </div>
          }
        </div>

        <!-- Action buttons -->
        <div class="flex gap-2 pt-2" style="border-top: 1px solid #F3F4F6;">
          <button class="flex-1 flex items-center justify-center gap-1.5 py-2 rounded-lg text-xs font-semibold cursor-pointer"
                  style="background: white; border: 1px solid #E5E7EB; color: #374151;"
                  (click)="edit()">
            <mat-icon style="font-size: 13px; width: 13px; height: 13px;">edit</mat-icon>
            Edit
          </button>
          <button class="flex-1 flex items-center justify-center gap-1.5 py-2 rounded-lg text-xs font-semibold cursor-pointer"
                  [style.opacity]="deleting ? '0.6' : '1'"
                  [disabled]="deleting"
                  style="background: #FEF2F2; border: 1px solid #FECACA; color: #EF4444;"
                  (click)="delete()">
            @if (deleting) {
              <mat-icon style="font-size: 13px; width: 13px; height: 13px; animation: spin 0.8s linear infinite;">refresh</mat-icon>
              Deleting…
            } @else {
              <mat-icon style="font-size: 13px; width: 13px; height: 13px;">delete</mat-icon>
              Delete
            }
          </button>
        </div>

      </div>
    </div>

    <style>
      @keyframes spin { from { transform: rotate(0deg); } to { transform: rotate(360deg); } }
    </style>
  `,
})
export class PropertyDetailDialogComponent {
  private readonly dialogRef = inject(MatDialogRef<PropertyDetailDialogComponent>);
  readonly property: PropertyResponse = inject(MAT_DIALOG_DATA).property;
  private readonly router = inject(Router);
  private readonly dialog = inject(MatDialog);
  private readonly propertyService = inject(PropertyService);
  private readonly snackBar = inject(MatSnackBar);
  private readonly cdr = inject(ChangeDetectorRef);

  deleting = false;

  close(): void {
    this.dialogRef.close();
  }

  edit(): void {
    this.dialogRef.close();
    this.router.navigate(['/seller/properties', this.property.propertyId, 'edit']);
  }

  delete(): void {
    const confirmRef = this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: 'Delete Property',
        message: `Are you sure you want to delete "${this.property.address.street}"? This action cannot be undone.`,
        confirmLabel: 'Delete',
        confirmColor: 'warn',
      } as ConfirmDialogData,
    });

    confirmRef.afterClosed().subscribe((confirmed) => {
      if (!confirmed) return;
      this.deleting = true;
      this.cdr.detectChanges();
      this.propertyService.deleteProperty(this.property.propertyId).subscribe({
        next: () => {
          this.dialogRef.close({ deleted: true });
          this.snackBar.open('Property deleted successfully', 'Close', { duration: 3000 });
        },
        error: () => {
          this.deleting = false;
          this.cdr.detectChanges();
          this.snackBar.open('Failed to delete property', 'Close', { duration: 3000 });
        },
      });
    });
  }

  formatEnum(value: string): string {
    return value.replace(/_/g, ' ').replace(/\b\w/g, (c) => c.toUpperCase());
  }
}

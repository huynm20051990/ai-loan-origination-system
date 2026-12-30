import { Component, inject, OnInit, OnDestroy } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, Validators, AbstractControl, ValidationErrors } from '@angular/forms';
import { MatIconModule } from '@angular/material/icon';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { Subscription, debounceTime, skip } from 'rxjs';
import { PropertyService } from '../../../core/services/property.service';
import { AuthService } from '../../../core/auth/auth.service';
import { PropertyType, PropertyUsage, OwnershipStatus } from '../../../core/models/property.models';
import { ConfirmDialogComponent, ConfirmDialogData } from '../../../shared/components/confirm-dialog/confirm-dialog.component';

const CURRENT_YEAR = new Date().getFullYear();

function maxYearValidator(control: AbstractControl): ValidationErrors | null {
  if (control.value && Number(control.value) > CURRENT_YEAR) {
    return { maxYear: true };
  }
  return null;
}

@Component({
  selector: 'app-property-form',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, MatIconModule, MatSnackBarModule, MatDialogModule],
  template: `
    <!-- Page header card -->
    <div class="rounded-2xl mb-6 px-4 py-4 flex flex-wrap items-start justify-between gap-3"
         style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 1px 4px rgba(0,0,0,0.05);">
      <!-- Left: breadcrumb + title + subtitle -->
      <div style="min-width: 0; flex: 1;">
        <nav class="flex items-center gap-1 mb-2">
          <button type="button"
                  style="background: none; border: none; padding: 0; color: #9CA3AF; font-size: 12px; cursor: pointer; font-weight: 500;"
                  (click)="goBack()">Dashboard</button>
          <mat-icon style="font-size: 12px; width: 12px; height: 12px; color: #D1D5DB;">chevron_right</mat-icon>
          <span style="color: #6B7280; font-size: 12px; font-weight: 500;">
            {{ isEditMode ? 'Edit Property' : 'Add New Property' }}
          </span>
        </nav>
        <h1 class="text-xl font-bold mb-1" style="color: #111827;">
          {{ isEditMode ? 'Edit Property' : 'Add New Property' }}
        </h1>
        <p class="text-sm" style="color: #6B7280;">
          {{ isEditMode ? 'Changes will be visible to buyers immediately after saving.' : 'Fill in the details across all 4 steps to publish your listing.' }}
        </p>
      </div>

      <!-- Right: step counter + auto-save -->
      <div class="flex flex-col items-end gap-2 flex-shrink-0">
        <div class="flex items-center gap-1.5 px-3 py-1.5 rounded-full text-xs font-semibold"
             style="background: #EFF6FF; color: #2563EB; white-space: nowrap;">
          <mat-icon style="font-size: 13px; width: 13px; height: 13px;">list_alt</mat-icon>
          Step {{ tabIndex + 1 }} of {{ tabs.length }}
        </div>
        <div class="flex items-center gap-1 text-xs"
             [style.color]="draftSaving ? '#F59E0B' : draftSavedAt ? '#059669' : '#9CA3AF'"
             style="white-space: nowrap;">
          @if (draftSaving) {
            <mat-icon style="font-size: 12px; width: 12px; height: 12px; animation: spin 0.8s linear infinite;">refresh</mat-icon>
            Saving draft…
          } @else if (draftSavedAt) {
            <mat-icon style="font-size: 12px; width: 12px; height: 12px;">cloud_done</mat-icon>
            Draft saved {{ draftSavedAt }}
          } @else {
            <mat-icon style="font-size: 12px; width: 12px; height: 12px;">cloud_queue</mat-icon>
            Start typing to save a draft
          }
        </div>
      </div>
    </div>

    <!-- Draft restore banner -->
    @if (showDraftBanner) {
      <div class="flex items-center justify-between gap-4 px-4 py-3 rounded-xl mb-5"
           style="background: #FFF7ED; border: 1px solid #FED7AA;">
        <div class="flex items-center gap-2">
          <mat-icon style="font-size: 16px; width: 16px; height: 16px; color: #EA580C;">restore</mat-icon>
          <span class="text-sm" style="color: #9A3412;">
            You have an unsaved draft from {{ draftSavedAt }}. Would you like to restore it?
          </span>
        </div>
        <div class="flex gap-2 flex-shrink-0">
          <button type="button" class="text-xs font-semibold px-3 py-1.5 rounded-lg cursor-pointer"
                  style="background: white; border: 1px solid #FED7AA; color: #9A3412;"
                  (click)="discardDraft()">Discard</button>
          <button type="button" class="text-xs font-semibold px-3 py-1.5 rounded-lg cursor-pointer"
                  style="background: #EA580C; color: white; border: none;"
                  (click)="restoreDraft()">Restore Draft</button>
        </div>
      </div>
    }

    <!-- Two-column layout -->
    <div class="flex gap-6 items-start">

    <!-- Form card -->
    <div class="flex-1 min-w-0 rounded-2xl overflow-hidden"
         style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 2px 8px rgba(0,0,0,0.05);">

      <!-- Gradient accent bar -->
      <div style="height: 4px; background: linear-gradient(90deg, #2563EB 0%, #60A5FA 100%);"></div>

      <!-- Tab bar -->
      <div class="flex" style="border-bottom: 1px solid #F3F4F6;">
        @for (tab of tabs; track tab.id) {
          <button type="button"
            class="tab-btn flex items-center gap-2 px-5 py-3.5 text-sm font-medium relative flex-1 justify-center"
            [class.tab-active]="activeTab === tab.id"
            [class.tab-complete]="isTabComplete(tab.id) && activeTab !== tab.id"
            [class.tab-unlocked]="visitedTabs.has(tab.id)"
            [style.--tab-color]="tab.color"
            [style.cursor]="visitedTabs.has(tab.id) ? 'pointer' : 'default'"
            (click)="selectTab(tab.id)"
            style="background: transparent; border: none;">
            <div class="flex items-center justify-center rounded-lg flex-shrink-0"
                 style="width: 26px; height: 26px;"
                 [style.background-color]="activeTab === tab.id ? tab.color + '18' : isTabComplete(tab.id) ? tab.color + '12' : '#F3F4F6'">
              <mat-icon style="font-size: 14px; width: 14px; height: 14px;"
                        [style.color]="activeTab === tab.id ? tab.color : isTabComplete(tab.id) ? tab.color : '#9CA3AF'">
                {{ isTabComplete(tab.id) && activeTab !== tab.id ? 'check' : tab.icon }}
              </mat-icon>
            </div>
            <span [style.color]="activeTab === tab.id ? tab.color : isTabComplete(tab.id) ? tab.color : visitedTabs.has(tab.id) ? '#6B7280' : '#C4C9D4'">
              {{ tab.label }}
            </span>
            @if (tabHasErrors(tab.id)) {
              <span class="w-1.5 h-1.5 rounded-full flex-shrink-0" style="background: #EF4444;"></span>
            }
          </button>
        }
      </div>

      <form [formGroup]="form" (ngSubmit)="onSubmit()">

        <!-- Tab content -->
        <div class="px-6 py-6" style="min-height: 240px;">

          @if (activeTab === 'location') {
            <div class="space-y-4">
              <div>
                <label class="field-label">Street Address</label>
                <input formControlName="streetAddress" class="field-input" placeholder="123 Main St" />
                @if (err('streetAddress', 'required')) {
                  <p class="field-error">Street address is required</p>
                }
              </div>
              <div class="grid grid-cols-3 gap-4">
                <div>
                  <label class="field-label">City</label>
                  <input formControlName="city" class="field-input" placeholder="San Francisco" />
                  @if (err('city', 'required')) { <p class="field-error">Required</p> }
                </div>
                <div>
                  <label class="field-label">State</label>
                  <input formControlName="state" class="field-input" placeholder="CA" maxlength="2" />
                  @if (err('state', 'required')) { <p class="field-error">Required</p> }
                </div>
                <div>
                  <label class="field-label">ZIP Code</label>
                  <input formControlName="zipCode" class="field-input" placeholder="90210" />
                  @if (err('zipCode', 'required')) { <p class="field-error">Required</p> }
                </div>
              </div>
            </div>
          }

          @if (activeTab === 'classification') {
            <div class="grid grid-cols-3 gap-4">
              <div>
                <label class="field-label">Property Type</label>
                <select formControlName="propertyType" class="field-select">
                  <option value="">Select type</option>
                  @for (type of propertyTypes; track type.value) {
                    <option [value]="type.value">{{ type.label }}</option>
                  }
                </select>
                @if (err('propertyType', 'required')) { <p class="field-error">Required</p> }
              </div>
              <div>
                <label class="field-label">Usage</label>
                <select formControlName="propertyUsage" class="field-select">
                  <option value="">Select usage</option>
                  @for (usage of propertyUsages; track usage.value) {
                    <option [value]="usage.value">{{ usage.label }}</option>
                  }
                </select>
                @if (err('propertyUsage', 'required')) { <p class="field-error">Required</p> }
              </div>
              <div>
                <label class="field-label">Ownership</label>
                <select formControlName="ownershipStatus" class="field-select">
                  <option value="">Select status</option>
                  @for (status of ownershipStatuses; track status.value) {
                    <option [value]="status.value">{{ status.label }}</option>
                  }
                </select>
                @if (err('ownershipStatus', 'required')) { <p class="field-error">Required</p> }
              </div>
            </div>
          }

          @if (activeTab === 'specifications') {
            <div class="grid grid-cols-3 gap-4">
              <div>
                <label class="field-label">Asking Price ($)</label>
                <input formControlName="askingPrice" class="field-input" placeholder="450000.00" />
                @if (err('askingPrice', 'required')) { <p class="field-error">Required</p> }
                @if (err('askingPrice', 'pattern')) { <p class="field-error">e.g. 450000.00</p> }
              </div>
              <div>
                <label class="field-label">Square Footage</label>
                <input formControlName="squareFootage" class="field-input" placeholder="2000.00" />
                @if (err('squareFootage', 'required')) { <p class="field-error">Required</p> }
              </div>
              <div>
                <label class="field-label">Year Built</label>
                <input formControlName="yearBuilt" class="field-input" type="number"
                       [placeholder]="currentYear.toString()" />
                @if (err('yearBuilt', 'required')) { <p class="field-error">Required</p> }
                @if (err('yearBuilt', 'min')) { <p class="field-error">Must be after 1800</p> }
                @if (err('yearBuilt', 'maxYear')) { <p class="field-error">Cannot be in the future</p> }
              </div>
              <div>
                <label class="field-label">Bedrooms</label>
                <input formControlName="bedrooms" class="field-input" type="number" min="0" />
                @if (err('bedrooms', 'required')) { <p class="field-error">Required</p> }
              </div>
              <div>
                <label class="field-label">Bathrooms</label>
                <input formControlName="bathrooms" class="field-input" type="number" min="0" step="0.5" />
                @if (err('bathrooms', 'required')) { <p class="field-error">Required</p> }
              </div>
            </div>
          }

          @if (activeTab === 'description') {
            <div>
              <label class="field-label">Description</label>
              <textarea formControlName="description" class="field-input" rows="6"
                        placeholder="Describe the property, notable features, neighbourhood…"
                        maxlength="2000"></textarea>
              <p class="text-xs mt-1" style="color: #9CA3AF; text-align: right;">
                {{ (form.get('description')?.value?.length ?? 0) }} / 2000
              </p>
              @if (err('description', 'required')) {
                <p class="field-error">Description is required</p>
              }
              @if (err('description', 'maxlength')) {
                <p class="field-error">Description must be 2000 characters or fewer</p>
              }
            </div>
          }

        </div>

        <!-- Footer actions -->
        <div class="px-6 py-4 flex justify-between items-center" style="background: #F9FAFB; border-top: 1px solid #F3F4F6;">
          <!-- Step indicator -->
          <div class="flex items-center gap-2">
            @for (tab of tabs; track tab.id; let i = $index) {
              <div class="flex items-center gap-2">
                <div class="flex items-center justify-center rounded-full text-xs font-bold"
                     style="width: 22px; height: 22px; transition: all 0.2s;"
                     [style.background-color]="activeTab === tab.id ? tab.color : isTabComplete(tab.id) ? tab.color + '20' : '#E5E7EB'"
                     [style.color]="activeTab === tab.id ? 'white' : isTabComplete(tab.id) ? tab.color : '#9CA3AF'">
                  @if (isTabComplete(tab.id) && activeTab !== tab.id) {
                    <mat-icon style="font-size: 12px; width: 12px; height: 12px;">check</mat-icon>
                  } @else {
                    {{ i + 1 }}
                  }
                </div>
                @if (i < tabs.length - 1) {
                  <div class="h-px w-6"
                       [style.background-color]="isTabComplete(tab.id) ? tab.color + '40' : '#E5E7EB'"></div>
                }
              </div>
            }
          </div>
          <!-- Navigation buttons -->
          <div class="flex gap-3">
            <button
              type="button"
              class="px-5 py-2.5 rounded-xl text-sm font-semibold cursor-pointer"
              style="background: white; border: 1px solid #E5E7EB; color: #374151;"
              (click)="goBack()">
              Cancel
            </button>
            @if (!isFirstTab) {
              <button
                type="button"
                class="flex items-center gap-2 px-5 py-2.5 rounded-xl text-sm font-semibold cursor-pointer"
                style="background: white; border: 1px solid #E5E7EB; color: #374151;"
                (click)="prevTab()">
                <mat-icon style="font-size: 16px; width: 16px; height: 16px;">arrow_back</mat-icon>
                Back
              </button>
            }
            @if (!isLastTab) {
              <button
                type="button"
                class="flex items-center gap-2 px-5 py-2.5 rounded-xl text-sm font-semibold cursor-pointer"
                style="background-color: #2563EB; color: white; border: none; box-shadow: 0 2px 8px rgba(37,99,235,0.2);"
                (click)="nextTab()">
                Next
                <mat-icon style="font-size: 16px; width: 16px; height: 16px;">arrow_forward</mat-icon>
              </button>
            } @else {
              <button
                type="submit"
                class="flex items-center gap-2 px-5 py-2.5 rounded-xl text-sm font-semibold cursor-pointer"
                style="background-color: #2563EB; color: white; border: none; box-shadow: 0 2px 8px rgba(37,99,235,0.25);"
                [style.opacity]="form.invalid || submitting ? '0.55' : '1'"
                [disabled]="form.invalid || submitting"
              >
                @if (submitting) {
                  <mat-icon style="font-size: 16px; width: 16px; height: 16px; animation: spin 0.8s linear infinite;">refresh</mat-icon>
                  Saving…
                } @else {
                  <mat-icon style="font-size: 16px; width: 16px; height: 16px;">{{ isEditMode ? 'save' : 'add_home' }}</mat-icon>
                  {{ isEditMode ? 'Update Property' : 'Add Property' }}
                }
              </button>
            }
          </div>
        </div>

      </form>
    </div>

    <!-- Listing Tips panel -->
    <div style="width: 272px; flex-shrink: 0;">
      <div class="rounded-2xl overflow-hidden"
           style="background: white; border: 1px solid #E5E7EB; box-shadow: 0 2px 8px rgba(0,0,0,0.05);">
        <div style="height: 4px; background: linear-gradient(90deg, #2563EB 0%, #60A5FA 100%);"></div>
        <div class="p-5">
          <div class="flex items-center gap-2 mb-4">
            <mat-icon style="font-size: 18px; width: 18px; height: 18px; color: #2563EB;">tips_and_updates</mat-icon>
            <p class="text-sm font-semibold" style="color: #111827;">Listing Tips</p>
          </div>
          <div class="space-y-4">
            <div class="flex gap-3">
              <div class="flex items-center justify-center rounded-lg flex-shrink-0 mt-0.5"
                   style="width: 26px; height: 26px; background: #EFF6FF;">
                <mat-icon style="font-size: 13px; width: 13px; height: 13px; color: #2563EB;">location_on</mat-icon>
              </div>
              <div>
                <p class="text-xs font-semibold mb-0.5" style="color: #374151;">Accurate Address</p>
                <p class="text-xs leading-relaxed" style="color: #9CA3AF;">Double-check the ZIP code — it affects how buyers find your listing.</p>
              </div>
            </div>
            <div class="flex gap-3">
              <div class="flex items-center justify-center rounded-lg flex-shrink-0 mt-0.5"
                   style="width: 26px; height: 26px; background: #F0FDF4;">
                <mat-icon style="font-size: 13px; width: 13px; height: 13px; color: #059669;">attach_money</mat-icon>
              </div>
              <div>
                <p class="text-xs font-semibold mb-0.5" style="color: #374151;">Competitive Pricing</p>
                <p class="text-xs leading-relaxed" style="color: #9CA3AF;">Research comparable listings nearby before setting your asking price.</p>
              </div>
            </div>
            <div class="flex gap-3">
              <div class="flex items-center justify-center rounded-lg flex-shrink-0 mt-0.5"
                   style="width: 26px; height: 26px; background: #F5F3FF;">
                <mat-icon style="font-size: 13px; width: 13px; height: 13px; color: #7C3AED;">straighten</mat-icon>
              </div>
              <div>
                <p class="text-xs font-semibold mb-0.5" style="color: #374151;">Square Footage</p>
                <p class="text-xs leading-relaxed" style="color: #9CA3AF;">Use liveable area only — exclude garages and unfinished spaces.</p>
              </div>
            </div>
            <div class="flex gap-3">
              <div class="flex items-center justify-center rounded-lg flex-shrink-0 mt-0.5"
                   style="width: 26px; height: 26px; background: #FFF7ED;">
                <mat-icon style="font-size: 13px; width: 13px; height: 13px; color: #EA580C;">notes</mat-icon>
              </div>
              <div>
                <p class="text-xs font-semibold mb-0.5" style="color: #374151;">Write a Description</p>
                <p class="text-xs leading-relaxed" style="color: #9CA3AF;">Listings with descriptions get significantly more buyer interest.</p>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    </div><!-- end two-column -->

    <style>
      .field-label {
        display: block;
        font-size: 13px;
        font-weight: 500;
        color: #374151;
        margin-bottom: 5px;
      }
      .field-input, .field-select {
        width: 100%;
        padding: 9px 12px;
        border-radius: 8px;
        border: 1px solid #D1D5DB;
        background-color: #FAFAFA;
        font-size: 13px;
        color: #111827;
        outline: none;
        transition: border-color 0.15s, box-shadow 0.15s, background-color 0.15s;
        box-sizing: border-box;
        font-family: inherit;
      }
      textarea.field-input { resize: vertical; }
      .field-input:focus, .field-select:focus {
        border-color: #2563EB;
        background-color: white;
        box-shadow: 0 0 0 3px rgba(37,99,235,0.1);
      }
      .field-input.ng-invalid.ng-touched,
      .field-select.ng-invalid.ng-touched {
        border-color: #EF4444;
        background-color: #FFF8F8;
      }
      .field-input.ng-invalid.ng-touched:focus,
      .field-select.ng-invalid.ng-touched:focus {
        box-shadow: 0 0 0 3px rgba(239,68,68,0.1);
      }
      .field-error {
        font-size: 12px;
        color: #EF4444;
        margin-top: 4px;
      }
      .tab-btn { transition: background-color 0.15s, color 0.15s; }
      .tab-unlocked:not(.tab-active):hover {
        background-color: color-mix(in srgb, var(--tab-color) 8%, transparent) !important;
      }
      .tab-unlocked:not(.tab-active):hover span {
        color: var(--tab-color) !important;
      }
      .tab-unlocked:not(.tab-active):hover mat-icon {
        color: var(--tab-color) !important;
      }
      .tab-unlocked:not(.tab-active):hover > div {
        background-color: color-mix(in srgb, var(--tab-color) 12%, transparent) !important;
      }
      .tab-active { background-color: color-mix(in srgb, var(--tab-color) 8%, transparent) !important; }
      .tab-active::after {
        content: '';
        position: absolute;
        bottom: 0;
        left: 0;
        right: 0;
        height: 2px;
        background-color: var(--tab-color);
        border-radius: 2px 2px 0 0;
      }
      .back-btn:hover { background-color: #F3F4F6 !important; }
      .breadcrumb-link:hover { color: #2563EB !important; text-decoration: underline; }
      @keyframes spin { from { transform: rotate(0deg); } to { transform: rotate(360deg); } }
    </style>
  `,
})
export class PropertyFormComponent implements OnInit, OnDestroy {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly propertyService = inject(PropertyService);
  private readonly authService = inject(AuthService);
  private readonly snackBar = inject(MatSnackBar);
  private readonly dialog = inject(MatDialog);

  isEditMode = false;
  submitting = false;
  propertyId: string | null = null;
  currentYear = CURRENT_YEAR;
  activeTab: 'location' | 'classification' | 'specifications' | 'description' = 'location';
  visitedTabs = new Set<string>(['location']);

  draftSaving = false;
  draftSavedAt: string | null = null;
  showDraftBanner = false;
  private draftKey = 'property-form-draft';
  private draftSub: Subscription | null = null;

  readonly tabs = [
    { id: 'location' as const,       label: 'Location',       icon: 'location_on',  color: '#2563EB' },
    { id: 'classification' as const, label: 'Classification', icon: 'category',     color: '#059669' },
    { id: 'specifications' as const, label: 'Specifications', icon: 'straighten',   color: '#7C3AED' },
    { id: 'description' as const,    label: 'Description',    icon: 'notes',        color: '#EA580C' },
  ];

  private readonly tabFields: Record<string, string[]> = {
    location:       ['streetAddress', 'city', 'state', 'zipCode'],
    classification: ['propertyType', 'propertyUsage', 'ownershipStatus'],
    specifications: ['askingPrice', 'squareFootage', 'yearBuilt', 'bedrooms', 'bathrooms'],
    description:    ['description'],
  };

  get tabIndex(): number {
    return this.tabs.findIndex(t => t.id === this.activeTab);
  }

  get isFirstTab(): boolean {
    return this.tabIndex === 0;
  }

  get isLastTab(): boolean {
    return this.tabIndex === this.tabs.length - 1;
  }

  isTabComplete(tabId: string): boolean {
    return (this.tabFields[tabId] ?? []).every(f => this.form.get(f)?.valid);
  }

  tabHasErrors(tabId: string): boolean {
    return (this.tabFields[tabId] ?? []).some(f => {
      const ctrl = this.form.get(f);
      return !!(ctrl?.invalid && ctrl.touched);
    });
  }

  selectTab(tabId: 'location' | 'classification' | 'specifications' | 'description'): void {
    if (this.visitedTabs.has(tabId)) {
      this.activeTab = tabId;
    }
  }

  nextTab(): void {
    const fields = this.tabFields[this.activeTab] ?? [];
    fields.forEach(f => this.form.get(f)?.markAsTouched());
    if (fields.some(f => this.form.get(f)?.invalid)) return;
    const next = this.tabs[this.tabIndex + 1];
    if (next) {
      this.activeTab = next.id;
      this.visitedTabs.add(next.id);
    }
  }

  prevTab(): void {
    const prev = this.tabs[this.tabIndex - 1];
    if (prev) this.activeTab = prev.id;
  }

  readonly propertyTypes: { value: PropertyType; label: string }[] = [
    { value: 'SINGLE_FAMILY', label: 'Single Family' },
    { value: 'CONDO', label: 'Condo' },
    { value: 'MULTI_FAMILY', label: 'Multi Family' },
    { value: 'COMMERCIAL', label: 'Commercial' },
  ];

  readonly propertyUsages: { value: PropertyUsage; label: string }[] = [
    { value: 'PRIMARY_RESIDENCE', label: 'Primary Residence' },
    { value: 'INVESTMENT', label: 'Investment' },
  ];

  readonly ownershipStatuses: { value: OwnershipStatus; label: string }[] = [
    { value: 'FREE_AND_CLEAR', label: 'Free and Clear' },
    { value: 'MORTGAGED', label: 'Mortgaged' },
    { value: 'INHERITED', label: 'Inherited' },
  ];

  form = this.fb.group({
    streetAddress: ['', Validators.required],
    city: ['', Validators.required],
    state: ['', Validators.required],
    zipCode: ['', Validators.required],
    propertyType: ['', Validators.required],
    propertyUsage: ['', Validators.required],
    ownershipStatus: ['', Validators.required],
    askingPrice: ['', [Validators.required, Validators.pattern(/^\d+(\.\d{1,2})?$/)]],
    squareFootage: ['', Validators.required],
    yearBuilt: [null as number | null, [Validators.required, Validators.min(1800), maxYearValidator]],
    bedrooms: [null as number | null, Validators.required],
    bathrooms: [null as number | null, Validators.required],
    description: ['', [Validators.required, Validators.maxLength(2000)]],
  });

  err(field: string, error: string): boolean {
    const ctrl = this.form.get(field);
    return !!(ctrl?.hasError(error) && ctrl.touched);
  }

  ngOnInit(): void {
    this.propertyId = this.route.snapshot.paramMap.get('id');
    this.isEditMode = this.propertyId !== null && this.router.url.endsWith('/edit');

    if (this.isEditMode) {
      this.tabs.forEach(t => this.visitedTabs.add(t.id));
    }

    if (!this.isEditMode) {
      const saved = localStorage.getItem(this.draftKey);
      if (saved) {
        try {
          const { value, savedAt } = JSON.parse(saved) as { value: unknown; savedAt: string };
          this.draftSavedAt = savedAt;
          this.showDraftBanner = true;
          // pre-load draft silently so restore can apply it
          this._pendingDraft = value;
        } catch { /* ignore corrupt draft */ }
      }
      this.draftSub = this.form.valueChanges.pipe(debounceTime(1500), skip(0)).subscribe(() => {
        if (this.form.dirty) this.saveDraft();
      });
    }

    if (this.isEditMode && this.propertyId) {
      this.propertyService.getProperty(this.propertyId).subscribe({
        next: (property) => {
          this.form.patchValue({
            streetAddress: property.address.street,
            city: property.address.city,
            state: property.address.state,
            zipCode: property.address.zip,
            propertyType: property.propertyType,
            propertyUsage: property.usage,
            ownershipStatus: property.ownershipStatus,
            askingPrice: String(property.askingPrice),
            squareFootage: String(property.squareFootage),
            yearBuilt: property.yearBuilt,
            bedrooms: property.bedrooms,
            bathrooms: property.bathrooms,
            description: property.description,
          });
        },
        error: () => {
          this.snackBar.open('Failed to load property', 'Close', { duration: 3000 });
          this.router.navigate(['/seller']);
        },
      });
    }
  }

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.submitting = true;
    const sellerId = this.authService.userId();
    const v = this.form.value;

    if (this.isEditMode && this.propertyId) {
      this.propertyService
        .updateProperty(this.propertyId, sellerId, {
          address: v.streetAddress ? {
            street: v.streetAddress,
            city: v.city!,
            state: v.state!,
            zip: v.zipCode!,
            country: 'US',
          } : undefined,
          propertyType: (v.propertyType as PropertyType) ?? undefined,
          usage: (v.propertyUsage as PropertyUsage) ?? undefined,
          ownershipStatus: (v.ownershipStatus as OwnershipStatus) ?? undefined,
          askingPrice: v.askingPrice ? Number(v.askingPrice) : undefined,
          squareFootage: v.squareFootage ? Number(v.squareFootage) : undefined,
          yearBuilt: v.yearBuilt ?? undefined,
          bedrooms: v.bedrooms ?? undefined,
          bathrooms: v.bathrooms ?? undefined,
          description: v.description ?? undefined,
        })
        .subscribe({
          next: () => {
            this.snackBar.open('Property updated successfully', 'Close', { duration: 3000 });
            this.router.navigate(['/seller']);
          },
          error: () => {
            this.snackBar.open('Failed to update property', 'Close', { duration: 3000 });
            this.submitting = false;
          },
        });
    } else {
      this.propertyService
        .addProperty({
          sellerId,
          address: {
            street: v.streetAddress!,
            city: v.city!,
            state: v.state!,
            zip: v.zipCode!,
            country: 'US',
          },
          propertyType: v.propertyType as PropertyType,
          usage: v.propertyUsage as PropertyUsage,
          ownershipStatus: v.ownershipStatus as OwnershipStatus,
          askingPrice: Number(v.askingPrice),
          squareFootage: Number(v.squareFootage),
          yearBuilt: v.yearBuilt!,
          bedrooms: v.bedrooms!,
          bathrooms: v.bathrooms!,
          description: v.description!,
        })
        .subscribe({
          next: () => {
            localStorage.removeItem(this.draftKey);
            this.snackBar.open('Property added successfully', 'Close', { duration: 3000 });
            this.router.navigate(['/seller']);
          },
          error: () => {
            this.snackBar.open('Failed to add property', 'Close', { duration: 3000 });
            this.submitting = false;
          },
        });
    }
  }

  private _pendingDraft: unknown = null;

  private saveDraft(): void {
    this.draftSaving = true;
    const savedAt = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    localStorage.setItem(this.draftKey, JSON.stringify({ value: this.form.value, savedAt }));
    setTimeout(() => {
      this.draftSaving = false;
      this.draftSavedAt = savedAt;
    }, 600);
  }

  restoreDraft(): void {
    if (this._pendingDraft) {
      this.form.patchValue(this._pendingDraft as object);
      this.tabs.forEach(t => this.visitedTabs.add(t.id));
    }
    this.showDraftBanner = false;
  }

  discardDraft(): void {
    localStorage.removeItem(this.draftKey);
    this.showDraftBanner = false;
    this.draftSavedAt = null;
  }

  ngOnDestroy(): void {
    this.draftSub?.unsubscribe();
  }

  goBack(): void {
    if (this.form.dirty) {
      const dialogRef = this.dialog.open(ConfirmDialogComponent, {
        data: {
          title: 'Discard Changes',
          message: 'You have unsaved changes. Are you sure you want to leave? All entered data will be lost.',
          confirmLabel: 'Discard',
          confirmColor: 'warn',
        } as ConfirmDialogData,
      });
      dialogRef.afterClosed().subscribe((confirmed) => {
        if (confirmed) this.router.navigate(['/seller']);
      });
    } else {
      this.router.navigate(['/seller']);
    }
  }
}

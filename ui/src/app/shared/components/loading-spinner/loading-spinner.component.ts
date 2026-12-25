import { Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';

@Component({
  selector: 'app-loading-spinner',
  standalone: true,
  imports: [CommonModule, MatProgressSpinnerModule],
  template: `
    @if (loading) {
      <div class="fixed inset-0 bg-black bg-opacity-30 flex items-center justify-center z-50">
        <div class="bg-white rounded-lg p-6 shadow-xl flex flex-col items-center gap-3">
          <mat-spinner diameter="48"></mat-spinner>
          <span class="text-gray-600 text-sm">Loading...</span>
        </div>
      </div>
    }
  `,
})
export class LoadingSpinnerComponent {
  @Input() loading = false;
}

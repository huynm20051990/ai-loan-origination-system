import { Component, Input } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';

@Component({
  selector: 'app-empty-state',
  standalone: true,
  imports: [MatIconModule],
  template: `
    <div class="flex flex-col items-center justify-center py-16 text-gray-400">
      <mat-icon class="text-6xl mb-4" style="font-size: 64px; width: 64px; height: 64px;">
        {{ icon }}
      </mat-icon>
      <p class="text-lg font-medium">{{ message }}</p>
    </div>
  `,
})
export class EmptyStateComponent {
  @Input() message = 'No items found';
  @Input() icon = 'inbox';
}

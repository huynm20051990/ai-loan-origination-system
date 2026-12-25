import { Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ApplicationStatus } from '../../../core/models/loan-application.models';

@Component({
  selector: 'app-status-badge',
  standalone: true,
  imports: [CommonModule],
  template: `
    <span
      class="px-2 py-1 rounded-full text-xs font-semibold"
      [style.background-color]="bgColor"
      [style.color]="textColor"
    >
      {{ status?.displayName ?? status?.value ?? 'UNKNOWN' }}
    </span>
  `,
})
export class StatusBadgeComponent {
  @Input() status: ApplicationStatus | undefined;

  get bgColor(): string {
    switch (this.status?.value) {
      case 'SUBMITTED':
        return '#DBEAFE';
      case 'ASSESSING':
        return '#FEF3C7';
      case 'PENDING_APPROVAL':
        return '#EDE9FE';
      case 'APPROVED':
        return '#D1FAE5';
      case 'INELIGIBLE':
      case 'DENIED':
        return '#FEE2E2';
      case 'CLOSED':
        return '#F3F4F6';
      default:
        return '#F3F4F6';
    }
  }

  get textColor(): string {
    switch (this.status?.value) {
      case 'SUBMITTED':
        return '#1E40AF';
      case 'ASSESSING':
        return '#92400E';
      case 'PENDING_APPROVAL':
        return '#5B21B6';
      case 'APPROVED':
        return '#065F46';
      case 'INELIGIBLE':
      case 'DENIED':
        return '#991B1B';
      case 'CLOSED':
        return '#374151';
      default:
        return '#374151';
    }
  }
}

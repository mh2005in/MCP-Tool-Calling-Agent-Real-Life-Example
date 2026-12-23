import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute } from '@angular/router';
import { ApiService } from '../../../core/services/api.service';
import { PartyPortal, PartyPortalItem } from '../../../core/models/party.model';
import { DocumentStatus } from '../../../core/models/checklist.model';

interface TaskGroup {
  category: string;
  items: PartyPortalItem[];
  completedCount: number;
}

@Component({
  selector: 'app-party-task-view',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './party-task-view.component.html',
  styleUrls: ['./party-task-view.component.css']
})
export class PartyTaskViewComponent implements OnInit {
  party: PartyPortal | null = null;
  taskGroups: TaskGroup[] = [];
  loading = true;
  error = '';
  uploadingItemId = '';
  uploadErrorItemId = '';
  uploadError = '';

  private token = '';

  constructor(private api: ApiService, private route: ActivatedRoute) {}

  ngOnInit() {
    this.token = this.route.snapshot.paramMap.get('token') || '';
    this.loadPortal();
  }

  private loadPortal() {
    this.loading = true;
    this.api.getPortalByToken(this.token).subscribe({
      next: (portal) => {
        this.party = portal;
        this.groupItems();
        this.loading = false;
      },
      error: (err: HttpErrorResponse) => {
        this.error = err.status === 403
          ? 'This link is invalid or has expired. Please ask your immigration consultant for a new one.'
          : 'Unable to load your documents. Please try again later.';
        this.loading = false;
      }
    });
  }

  private groupItems() {
    const map = new Map<string, PartyPortalItem[]>();
    for (const item of this.party?.items ?? []) {
      const cat = item.category || 'Other';
      if (!map.has(cat)) map.set(cat, []);
      map.get(cat)!.push(item);
    }

    this.taskGroups = Array.from(map.entries()).map(([category, items]) => ({
      category,
      items: items.sort((a, b) => a.sortOrder - b.sortOrder),
      completedCount: items.filter(i => i.status === 'ACCEPTED' || i.status === 'UPLOADED').length
    }));
  }

  get totalItems(): number {
    return this.taskGroups.reduce((sum, g) => sum + g.items.length, 0);
  }

  get completedItems(): number {
    return this.taskGroups.reduce((sum, g) => sum + g.completedCount, 0);
  }

  get progressPct(): number {
    if (this.totalItems === 0) return 0;
    return Math.round((this.completedItems / this.totalItems) * 100);
  }

  partyTypeLabel(type: string): string {
    const map: Record<string, string> = {
      HOST: 'Host',
      SPONSOR: 'Sponsor',
      EMPLOYER: 'Employer'
    };
    return map[type] || type;
  }

  partyTypeIcon(type: string): string {
    const map: Record<string, string> = {
      HOST: 'person_pin',
      SPONSOR: 'favorite',
      EMPLOYER: 'business'
    };
    return map[type] || 'person';
  }

  statusIcon(status: DocumentStatus): string {
    const map: Record<string, string> = {
      NOT_UPLOADED: 'radio_button_unchecked',
      UPLOADED: 'pending',
      NEEDS_REVIEW: 'help_outline',
      ACCEPTED: 'check_circle',
      REJECTED: 'cancel',
      EXPIRED: 'schedule',
      TRANSLATION_REQUIRED: 'translate',
      CLIENT_ACTION_NEEDED: 'person',
      CONSULTANT_ACTION_NEEDED: 'assignment_ind',
      INCORRECT_DOCUMENT: 'error_outline',
      NOTARIZATION_REQUIRED: 'verified'
    };
    return map[status] || 'circle';
  }

  statusClass(status: DocumentStatus): string {
    const map: Record<string, string> = {
      NOT_UPLOADED: 'status-pending',
      UPLOADED: 'status-info',
      NEEDS_REVIEW: 'status-warning',
      ACCEPTED: 'status-success',
      REJECTED: 'status-danger',
      EXPIRED: 'status-danger',
      TRANSLATION_REQUIRED: 'status-warning',
      CLIENT_ACTION_NEEDED: 'status-warning',
      CONSULTANT_ACTION_NEEDED: 'status-info'
    };
    return map[status] || 'status-pending';
  }

  statusLabel(status: DocumentStatus): string {
    const map: Record<string, string> = {
      NOT_UPLOADED: 'Not yet uploaded',
      UPLOADED: 'Uploaded',
      NEEDS_REVIEW: 'Needs review',
      ACCEPTED: 'Accepted',
      REJECTED: 'Rejected',
      EXPIRED: 'Expired',
      TRANSLATION_REQUIRED: 'Translation required',
      CLIENT_ACTION_NEEDED: 'Action needed',
      CONSULTANT_ACTION_NEEDED: 'Under review',
      INCORRECT_DOCUMENT: 'Incorrect document',
      NOTARIZATION_REQUIRED: 'Notarization required'
    };
    return map[status] || status;
  }

  onFileSelected(event: Event, item: PartyPortalItem) {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = ''; // so picking the same file again after an error still fires a change
    if (!file || !this.party || this.uploadingItemId) return;

    this.uploadErrorItemId = '';
    this.uploadingItemId = item.id;
    this.api.uploadPortalDocument(this.token, item.id, file).subscribe({
      next: (updated) => {
        this.party!.items = this.party!.items.map(i => i.id === updated.id ? updated : i);
        this.groupItems();
        this.uploadingItemId = '';
      },
      error: (err: HttpErrorResponse) => {
        this.uploadError = err.status === 400 || err.status === 403
          ? err.error?.message
          : 'Upload failed. Please try again.';
        this.uploadErrorItemId = item.id;
        this.uploadingItemId = '';
      }
    });
  }
}

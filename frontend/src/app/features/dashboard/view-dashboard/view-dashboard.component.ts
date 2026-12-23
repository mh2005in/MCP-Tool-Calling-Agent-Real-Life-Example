import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink, ActivatedRoute } from '@angular/router';
import { ApiService } from '../../../core/services/api.service';
import { formatEnum, formatServiceType } from '../../../core/util/label.util';
import { Dashboard } from '../../../core/models/dashboard.model';
import { ImmigrationCase } from '../../../core/models/case.model';
import { Consultant } from '../../../core/models/consultant.model';

@Component({
  selector: 'app-view-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './view-dashboard.component.html',
  styleUrls: ['./view-dashboard.component.css']
})
export class ViewDashboardComponent implements OnInit {
  adminConsultantId = '';
  viewedConsultantId = '';
  viewedConsultant: Consultant | null = null;
  dashboard: Dashboard | null = null;
  cases: ImmigrationCase[] = [];
  loading = true;

  constructor(private api: ApiService, private route: ActivatedRoute) {}

  ngOnInit() {
    this.adminConsultantId = this.route.snapshot.paramMap.get('consultantId') || '';
    this.viewedConsultantId = this.route.snapshot.paramMap.get('targetId') || '';

    this.api.getConsultant(this.viewedConsultantId).subscribe({
      next: (c) => this.viewedConsultant = c,
      error: () => {}
    });

    this.api.getDashboard(this.viewedConsultantId).subscribe({
      next: (d) => {
        this.dashboard = d;
        this.cases = d.recentCases || [];
        this.loading = false;
      },
      error: () => { this.loading = false; }
    });
  }

  readonly formatServiceType = formatServiceType;
  readonly formatEnum = formatEnum;

  getStatusBadgeClass(status: string): string {
    const map: Record<string, string> = {
      'INTAKE_PENDING': 'badge-neutral', 'INTAKE_COMPLETED': 'badge-info',
      'CHECKLIST_PENDING': 'badge-warning', 'DOCUMENTS_COLLECTING': 'badge-warning',
      'DOCUMENTS_UNDER_REVIEW': 'badge-info', 'FILE_READY': 'badge-success',
      'APPLICATION_PREP': 'badge-info', 'FINAL_REVIEW': 'badge-warning',
      'APPLICATION_SUBMITTED': 'badge-primary', 'POST_SUBMISSION': 'badge-info',
      'DECISION_RECEIVED': 'badge-success', 'CLOSED': 'badge-neutral'
    };
    return map[status] || 'badge-neutral';
  }

  getDocProgress(c: ImmigrationCase): number {
    if (!c.totalChecklistItems) return 0;
    return Math.round(((c.completedItems || 0) / c.totalChecklistItems) * 100);
  }
}

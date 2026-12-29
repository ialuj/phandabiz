import { Component, OnInit, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { MerchantService } from '../../core/services/merchant.service';

@Component({
  selector: 'app-dashboard',
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss',
})
export class DashboardComponent implements OnInit {
  readonly merchantService = inject(MerchantService);

  ngOnInit(): void {
    this.merchantService.refreshStoreSummary().subscribe({ error: () => {} });
  }
}

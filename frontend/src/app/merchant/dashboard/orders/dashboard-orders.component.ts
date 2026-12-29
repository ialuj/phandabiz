import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MerchantService } from '../../../core/services/merchant.service';
import { OrderResponse } from '../../../shared/models/api.models';

@Component({
  selector: 'app-dashboard-orders',
  imports: [DatePipe],
  templateUrl: './dashboard-orders.component.html',
  styleUrl: './dashboard-orders.component.scss',
})
export class DashboardOrdersComponent implements OnInit {
  private merchantService = inject(MerchantService);
  readonly orders = signal<OrderResponse[]>([]);

  ngOnInit(): void {
    this.merchantService.getStoreOrders().subscribe((res) => this.orders.set(res));
  }
}

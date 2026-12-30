import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { MerchantService } from '../../../core/services/merchant.service';
import { OrderResponse } from '../../../shared/models/api.models';
import { PushNotificationService } from '../../../core/services/push-notification.service';

@Component({
  selector: 'app-dashboard-orders',
  imports: [DecimalPipe, DatePipe],
  templateUrl: './dashboard-orders.component.html',
  styleUrl: './dashboard-orders.component.scss',
})
export class DashboardOrdersComponent implements OnInit {
  readonly merchantService = inject(MerchantService);

  private readonly rawOrders = signal<OrderResponse[]>([]);
  readonly loading = signal(true);
  readonly updatingId = signal<string | null>(null);
  readonly error = signal('');

  // Garante pendentes sempre no topo, ordenados do mais recente para o mais antigo
  readonly orders = computed(() => {
    return [...this.rawOrders()].sort((a, b) => {
      const aPending = a.status === 'PENDING' ? 0 : 1;
      const bPending = b.status === 'PENDING' ? 0 : 1;
      if (aPending !== bPending) return aPending - bPending;
      return new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime();
    });
  });

  readonly pushService = inject(PushNotificationService);

  ngOnInit(): void {
    this.loadOrders();
    void this.pushService.syncStatus();
  }

  loadOrders(): void {
    this.loading.set(true);
    this.error.set('');

    this.merchantService.refreshStoreSummary().subscribe({ error: () => {} });
    this.merchantService.getStoreOrders().subscribe({
      next: (res) => {
        this.rawOrders.set(res);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Não foi possível carregar os pedidos.');
        this.loading.set(false);
      },
    });
  }

  markAsAttended(order: OrderResponse): void {
    this.updatingId.set(order.orderId);
    this.error.set('');

    this.merchantService.updateOrderStatus(order.orderId, 'FULFILLED').subscribe({
      next: (updated) => {
        this.rawOrders.update((list) =>
          list.map((item) => (item.orderId === updated.orderId ? updated : item)),
        );
        this.updatingId.set(null);
      },
      error: (err) => {
        this.error.set(err.error?.message || 'Erro ao atualizar estado do pedido.');
        this.updatingId.set(null);
      },
    });
  }

  getStatusLabel(status: string): string {
    switch (status) {
      case 'PENDING':
        return 'Pendente';
      case 'PAID':
        return 'Pago';
      case 'FULFILLED':
        return 'Atendido';
      case 'CANCELLED':
        return 'Cancelado';
      default:
        return status;
    }
  }
}

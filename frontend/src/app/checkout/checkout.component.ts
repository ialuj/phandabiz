import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { OrderService } from '../core/services/order.service';
import { OrderResponse, ProductDetail } from '../shared/models/api.models';

@Component({
  selector: 'app-checkout',
  imports: [FormsModule],
  templateUrl: './checkout.component.html',
  styleUrl: './checkout.component.scss',
})
export class CheckoutComponent implements OnInit {
  private http = inject(HttpClient);
  private orderService = inject(OrderService);

  readonly productId = input.required<string>();
  readonly product = signal<ProductDetail | null>(null);
  readonly quantity = signal(1);
  readonly submitting = signal(false);
  readonly error = signal('');
  readonly createdOrder = signal<OrderResponse | null>(null);

  readonly total = computed(() => (this.product()?.price ?? 0) * this.quantity());

  ngOnInit(): void {
    this.http.get<ProductDetail>(`/api/products/${this.productId()}`).subscribe({
      next: (res) => this.product.set(res),
      error: () => this.error.set('Produto não encontrado.'),
    });
  }

  confirmOrder(): void {
    this.submitting.set(true);
    this.error.set('');
    this.orderService.createOrder(this.productId(), this.quantity()).subscribe({
      next: (order) => {
        this.createdOrder.set(order);
        this.submitting.set(false);
      },
      error: (err) => {
        this.error.set(err.error?.message || 'Erro ao criar pedido.');
        this.submitting.set(false);
      },
    });
  }

  whatsappLink(p: ProductDetail, o: OrderResponse): string {
    const phone = p.storeWhatsapp.replace(/\D/g, '');
    const msg = encodeURIComponent(
      `Olá ${p.storeName}, fiz o pedido #${o.orderId.slice(0, 8)} no PhandaBiz: ${o.quantity}x ${p.name} (${o.total} ${o.currency}).`,
    );
    return `https://wa.me/${phone}?text=${msg}`;
  }
}

import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MerchantService } from '../../../core/services/merchant.service';
import { MerchantVideo, ProductDetail } from '../../../shared/models/api.models';

@Component({
  selector: 'app-dashboard-products',
  imports: [FormsModule],
  templateUrl: './dashboard-products.component.html',
  styleUrl: './dashboard-products.component.scss',
})
export class DashboardProductsComponent implements OnInit {
  private merchantService = inject(MerchantService);
  readonly products = signal<ProductDetail[]>([]);
  readonly videos = signal<MerchantVideo[]>([]);

  form = {
    videoId: null as string | null,
    name: '',
    description: '',
    price: 0,
    productType: 'PHYSICAL' as 'PHYSICAL' | 'SERVICE',
    stock: 1 as number | null,
  };

  ngOnInit(): void {
    this.loadAll();
  }

  loadAll(): void {
    this.merchantService.getMyProducts().subscribe((res) => this.products.set(res));
    this.merchantService.getMyVideos().subscribe((res) => this.videos.set(res));
  }

  create(): void {
    this.merchantService.createProduct(this.form).subscribe(() => {
      this.form = {
        videoId: null,
        name: '',
        description: '',
        price: 0,
        productType: 'PHYSICAL',
        stock: 1,
      };
      this.loadAll();
    });
  }
}

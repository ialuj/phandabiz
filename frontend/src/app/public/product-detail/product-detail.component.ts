import { Component, OnInit, inject, input, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { I18nService } from '../../core/services/i18n.service';
import { ProductDetail } from '../../shared/models/api.models';

@Component({
  selector: 'app-product-detail',
  imports: [RouterLink],
  templateUrl: './product-detail.component.html',
  styleUrl: './product-detail.component.scss',
})
export class ProductDetailComponent implements OnInit {
  private http = inject(HttpClient);
  readonly i18n = inject(I18nService);

  readonly id = input.required<string>();
  readonly product = signal<ProductDetail | null>(null);
  readonly selectedImage = signal<string | null>(null);

  ngOnInit(): void {
    this.http.get<ProductDetail>(`/api/products/${this.id()}`).subscribe((res) => {
      this.product.set(res);
      if (!res.videoUrl && res.imageUrls?.length) {
        this.selectedImage.set(res.imageUrls[0]);
      }
    });
  }

  selectVideo(): void {
    this.selectedImage.set(null);
  }

  selectImage(url: string): void {
    this.selectedImage.set(url);
  }
}

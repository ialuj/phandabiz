import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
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
  readonly selectedPhotos = signal<File[]>([]);
  readonly photoPreviews = signal<string[]>([]);
  readonly editingProductId = signal<string | null>(null);
  readonly saving = signal(false);
  readonly error = signal('');
  readonly success = signal('');

  stockDrafts: Record<string, number> = {};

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
    this.merchantService.getMyProducts().subscribe((res) => {
      this.products.set(res);
      res.forEach((p) => {
        if (p.productType === 'PHYSICAL') {
          this.stockDrafts[p.id] = p.stock ?? 0;
        }
      });
    });
    this.merchantService.getMyVideos().subscribe((res) => this.videos.set(res));
  }

  onPhotosSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const files = Array.from(input.files || []);
    this.error.set('');

    if (this.selectedPhotos().length + files.length > 5) {
      this.error.set('Limite máximo de 5 fotos por produto ou serviço.');
    }

    const combined = [...this.selectedPhotos(), ...files].slice(0, 5);
    this.selectedPhotos.set(combined);
    this.photoPreviews.set(combined.map((f) => URL.createObjectURL(f)));
    input.value = '';
  }

  removePhoto(index: number): void {
    const files = this.selectedPhotos().filter((_, i) => i !== index);
    this.selectedPhotos.set(files);
    this.photoPreviews.set(files.map((f) => URL.createObjectURL(f)));
  }

  startEdit(p: ProductDetail): void {
    this.editingProductId.set(p.id);
    this.error.set('');
    this.success.set('');
    this.form = {
      videoId: p.videoId ?? null,
      name: p.name,
      description: p.description || '',
      price: p.price,
      productType: p.productType,
      stock: p.productType === 'PHYSICAL' ? (p.stock ?? 0) : null,
    };
    this.selectedPhotos.set([]);
    this.photoPreviews.set([]);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  cancelEdit(): void {
    this.editingProductId.set(null);
    this.resetForm();
  }

  async save(): Promise<void> {
    this.saving.set(true);
    this.error.set('');
    this.success.set('');

    try {
      const editId = this.editingProductId();
      const saved = editId
        ? await firstValueFrom(this.merchantService.updateProduct(editId, this.form))
        : await firstValueFrom(this.merchantService.createProduct(this.form));

      for (const photo of this.selectedPhotos()) {
        await this.merchantService.uploadProductImage(saved.id, photo);
      }

      this.editingProductId.set(null);
      this.resetForm();
      this.success.set(
        editId ? 'Produto atualizado com sucesso!' : 'Produto guardado com sucesso!',
      );
      this.loadAll();
    } catch (e: any) {
      this.error.set(e.error?.message || e.message || 'Erro ao guardar produto.');
    } finally {
      this.saving.set(false);
    }
  }

  adjustStock(p: ProductDetail, delta: number): void {
    this.merchantService.updateProductStock(p.id, { delta }).subscribe((updated) => {
      this.replaceProduct(updated);
    });
  }

  saveExactStock(p: ProductDetail): void {
    const newStock = Math.max(0, Number(this.stockDrafts[p.id] ?? 0));
    this.merchantService.updateProductStock(p.id, { stock: newStock }).subscribe((updated) => {
      this.replaceProduct(updated);
    });
  }

  deleteProduct(p: ProductDetail): void {
    if (!confirm(`Apagar "${p.name}"? As fotos associadas também serão removidas.`)) return;
    this.merchantService.deleteProduct(p.id).subscribe(() => {
      if (this.editingProductId() === p.id) {
        this.cancelEdit();
      }
      this.loadAll();
    });
  }

  private replaceProduct(updated: ProductDetail): void {
    this.products.update((list) => list.map((item) => (item.id === updated.id ? updated : item)));
    if (updated.productType === 'PHYSICAL') {
      this.stockDrafts[updated.id] = updated.stock ?? 0;
    }
  }

  private resetForm(): void {
    this.form = {
      videoId: null,
      name: '',
      description: '',
      price: 0,
      productType: 'PHYSICAL',
      stock: 1,
    };
    this.selectedPhotos.set([]);
    this.photoPreviews.set([]);
  }
}

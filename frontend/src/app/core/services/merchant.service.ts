import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, firstValueFrom, tap } from 'rxjs';
import {
  ImageUploadUrlResponse,
  MerchantVideo,
  OrderResponse,
  ProductDetail,
  StoreOrdersSummary,
} from '../../shared/models/api.models';

export interface CreateProductPayload {
  videoId?: string | null;
  name: string;
  description: string;
  price: number;
  productType: 'PHYSICAL' | 'SERVICE';
  stock: number | null;
}

@Injectable({ providedIn: 'root' })
export class MerchantService {
  private http = inject(HttpClient);

  getMyVideos(): Observable<MerchantVideo[]> {
    return this.http.get<MerchantVideo[]>('/api/videos/my');
  }

  async uploadVideo(
    file: File,
    title: string,
    caption: string,
    durationSeconds: number,
  ): Promise<string> {
    const { videoId, uploadUrl } = await firstValueFrom(
      this.http.post<{ videoId: string; uploadUrl: string }>('/api/videos/upload-url', {
        title,
        caption,
        durationSeconds,
      }),
    );

    const uploadRes = await fetch(uploadUrl, {
      method: 'PUT',
      body: file,
      headers: { 'Content-Type': file.type || 'video/mp4' },
    });

    if (!uploadRes.ok) {
      throw new Error('Falha ao enviar o ficheiro de vídeo para o armazenamento.');
    }

    await firstValueFrom(this.http.post<void>(`/api/videos/${videoId}/confirm`, {}));
    return videoId;
  }

  getMyProducts(): Observable<ProductDetail[]> {
    return this.http.get<ProductDetail[]>('/api/products/my');
  }

  createProduct(payload: CreateProductPayload): Observable<ProductDetail> {
    return this.http.post<ProductDetail>('/api/products', payload);
  }

  async uploadProductImage(productId: string, file: File): Promise<string> {
    const compressed = await this.compressImage(file, 1080, 0.78);

    const { uploadUrl, imageUrl } = await firstValueFrom(
      this.http.post<ImageUploadUrlResponse>(
        `/api/products/${productId}/images/upload-url?contentType=image/jpeg`,
        {},
      ),
    );

    const res = await fetch(uploadUrl, {
      method: 'PUT',
      body: compressed,
      headers: { 'Content-Type': 'image/jpeg' },
    });

    if (!res.ok) {
      throw new Error('Falha ao enviar a foto para o armazenamento.');
    }

    return imageUrl;
  }

  getStoreOrders(): Observable<OrderResponse[]> {
    return this.http.get<OrderResponse[]>('/api/orders/store');
  }

  private compressImage(file: File, maxSize: number, quality: number): Promise<Blob> {
    return new Promise((resolve, reject) => {
      const img = new Image();
      img.onload = () => {
        let { width, height } = img;
        if (width > maxSize || height > maxSize) {
          const ratio = Math.min(maxSize / width, maxSize / height);
          width = Math.round(width * ratio);
          height = Math.round(height * ratio);
        }

        const canvas = document.createElement('canvas');
        canvas.width = width;
        canvas.height = height;
        canvas.getContext('2d')?.drawImage(img, 0, 0, width, height);

        canvas.toBlob(
          (blob) => (blob ? resolve(blob) : reject(new Error('Erro ao comprimir imagem.'))),
          'image/jpeg',
          quality,
        );
        URL.revokeObjectURL(img.src);
      };
      img.onerror = () => reject(new Error('Ficheiro de imagem inválido.'));
      img.src = URL.createObjectURL(file);
    });
  }

  updateVideo(
    videoId: string,
    payload: { title: string; caption: string },
  ): Observable<MerchantVideo> {
    return this.http.put<MerchantVideo>(`/api/videos/${videoId}`, payload);
  }

  deleteVideo(videoId: string): Observable<void> {
    return this.http.delete<void>(`/api/videos/${videoId}`);
  }

  updateProduct(productId: string, payload: CreateProductPayload): Observable<ProductDetail> {
    return this.http.put<ProductDetail>(`/api/products/${productId}`, payload);
  }

  updateProductStock(
    productId: string,
    payload: { stock?: number; delta?: number },
  ): Observable<ProductDetail> {
    return this.http.patch<ProductDetail>(`/api/products/${productId}/stock`, payload);
  }

  deleteProduct(productId: string): Observable<void> {
    return this.http.delete<void>(`/api/products/${productId}`);
  }

  // Dentro da classe MerchantService:
  readonly storeSummary = signal<StoreOrdersSummary>({
    pendingCount: 0,
    completedCount: 0,
    walletTotal: 0,
    currency: 'MZN',
  });

  readonly pendingOrdersCount = computed(() => this.storeSummary().pendingCount);
  readonly completedOrdersCount = computed(() => this.storeSummary().completedCount);
  readonly walletTotal = computed(() => this.storeSummary().walletTotal);
  readonly walletCurrency = computed(() => this.storeSummary().currency || 'MZN');

  refreshStoreSummary(): Observable<StoreOrdersSummary> {
    return this.http
      .get<StoreOrdersSummary>('/api/orders/store/summary')
      .pipe(tap((summary) => this.storeSummary.set(summary)));
  }

  updateOrderStatus(
    orderId: string,
    status: 'PENDING' | 'PAID' | 'FULFILLED' | 'CANCELLED',
  ): Observable<OrderResponse> {
    return this.http
      .patch<OrderResponse>(`/api/orders/${orderId}/status`, { status })
      .pipe(tap(() => this.refreshStoreSummary().subscribe({ error: () => {} })));
  }
}

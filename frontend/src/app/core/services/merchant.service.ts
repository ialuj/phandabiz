import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, firstValueFrom } from 'rxjs';
import { MerchantVideo, OrderResponse, ProductDetail } from '../../shared/models/api.models';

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
    // 1. Pedir URL pré-assinada ao Spring Boot
    const { videoId, uploadUrl } = await firstValueFrom(
      this.http.post<{ videoId: string; uploadUrl: string }>('/api/videos/upload-url', {
        title,
        caption,
        durationSeconds,
      }),
    );

    // 2. Upload direto para o MinIO / Cloudflare R2 (sem JWT)
    const uploadRes = await fetch(uploadUrl, {
      method: 'PUT',
      body: file,
      headers: { 'Content-Type': file.type || 'video/mp4' },
    });

    if (!uploadRes.ok) {
      throw new Error('Falha ao enviar o ficheiro de vídeo para o armazenamento.');
    }

    // 3. Confirmar upload para disparar a transcodificação FFmpeg
    await firstValueFrom(this.http.post<void>(`/api/videos/${videoId}/confirm`, {}));
    return videoId;
  }

  getMyProducts(): Observable<ProductDetail[]> {
    return this.http.get<ProductDetail[]>('/api/products/my');
  }

  createProduct(payload: {
    videoId?: string | null;
    name: string;
    description: string;
    price: number;
    productType: 'PHYSICAL' | 'SERVICE';
    stock: number | null;
  }): Observable<ProductDetail> {
    return this.http.post<ProductDetail>('/api/products', payload);
  }

  getStoreOrders(): Observable<OrderResponse[]> {
    return this.http.get<OrderResponse[]>('/api/orders/store');
  }
}

import { Injectable, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';

export interface FeedItem {
  videoId: string;
  title: string;
  caption?: string;
  videoUrl: string;
  thumbnailUrl?: string;
  viewCount: number;
  likeCount: number;
  storeId: string;
  storeName: string;
  productId?: string;
  productName?: string;
  productPrice?: number;
  currency: string;
}

interface PageResponse<T> {
  content: T[];
  last: boolean;
  totalElements: number;
}

@Injectable({ providedIn: 'root' })
export class FeedService {
  private http = inject(HttpClient);

  readonly videos = signal<FeedItem[]>([]);
  readonly loading = signal(false);

  private page = 0;
  private hasMore = true;

  loadNextPage(): void {
    if (this.loading() || !this.hasMore) return;
    this.loading.set(true);

    this.http.get<PageResponse<FeedItem>>(`/api/videos/feed?page=${this.page}&size=10`).subscribe({
      next: (res) => {
        this.videos.update((curr) => [...curr, ...res.content]);
        this.hasMore = !res.last;
        this.page++;
        this.loading.set(false);
      },
      error: () => {
        this.loading.set(false);
      },
    });
  }

  reset(): void {
    this.videos.set([]);
    this.page = 0;
    this.hasMore = true;
    this.loadNextPage();
  }
}

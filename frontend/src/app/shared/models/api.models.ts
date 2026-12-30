export interface StorePublic {
  id: string;
  name: string;
  description?: string;
  category: string;
  whatsapp: string;
  location: string;
  verified: boolean;
}

export interface MerchantVideo {
  id: string;
  title: string;
  status: 'UPLOADING' | 'TRANSCODING' | 'READY' | 'FAILED';
  videoUrl?: string;
  thumbnailUrl?: string;
  viewCount: number;
  likeCount: number;
  createdAt: string;
  caption?: string | null;
}

export interface ImageUploadUrlResponse {
  imageId: string;
  uploadUrl: string;
  imageUrl: string;
}

export interface ProductDetail {
  id: string;
  storeId: string;
  storeName: string;
  storeWhatsapp: string;
  videoId?: string | null;
  videoUrl?: string | null;
  imageUrls?: string[];
  name: string;
  description: string;
  price: number;
  currency: string;
  productType: 'PHYSICAL' | 'SERVICE';
  stock?: number | null;
}

export interface OrderResponse {
  orderId: string;
  productId: string;
  productName: string;
  quantity: number;
  unitPrice: number;
  total: number;
  currency: string;
  status: 'PENDING' | 'PAID' | 'FULFILLED' | 'CANCELLED';
  createdAt: string;
}

export interface StoreOrdersSummary {
  pendingCount: number;
  completedCount: number;
  walletTotal: number;
  currency: string;
}

export interface VapidPublicKeyResponse {
  publicKey: string;
}

export interface PushSubscriptionPayload {
  endpoint: string;
  keys: {
    p256dh: string;
    auth: string;
  };
}

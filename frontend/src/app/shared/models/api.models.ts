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
}

export interface ProductDetail {
  id: string;
  name: string;
  description?: string;
  price: number;
  currency: string;
  productType: 'PHYSICAL' | 'SERVICE';
  stock?: number | null;
  status: 'ACTIVE' | 'INACTIVE';
  storeId: string;
  storeName: string;
  storeWhatsapp: string;
  videoUrl?: string;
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

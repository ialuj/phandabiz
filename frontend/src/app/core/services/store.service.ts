import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { StorePublic } from '../../shared/models/api.models';

export interface CreateStorePayload {
  name: string;
  description?: string;
  category: string;
  whatsapp: string;
  location: string;
}

export interface StoreCreatedResponse {
  storeId: string;
  name: string;
  newToken: string;
  role: 'MERCHANT';
}

@Injectable({ providedIn: 'root' })
export class StoreService {
  private http = inject(HttpClient);

  getStore(id: string): Observable<StorePublic> {
    return this.http.get<StorePublic>(`/api/stores/${id}`);
  }

  createStore(payload: CreateStorePayload): Observable<StoreCreatedResponse> {
    return this.http.post<StoreCreatedResponse>('/api/stores', payload);
  }
}

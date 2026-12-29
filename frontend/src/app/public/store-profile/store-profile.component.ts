import { Component, OnInit, inject, input, signal } from '@angular/core';
import { StoreService } from '../../core/services/store.service';
import { StorePublic } from '../../shared/models/api.models';

@Component({
  selector: 'app-store-profile',
  templateUrl: './store-profile.component.html',
  styleUrl: './store-profile.component.scss',
})
export class StoreProfileComponent implements OnInit {
  private storeService = inject(StoreService);
  readonly id = input.required<string>();
  readonly store = signal<StorePublic | null>(null);

  ngOnInit(): void {
    this.storeService.getStore(this.id()).subscribe((res) => this.store.set(res));
  }

  cleanPhone(phone: string): string {
    return phone.replace(/\D/g, '');
  }
}

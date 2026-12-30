import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { PushSubscriptionPayload, VapidPublicKeyResponse } from '../../shared/models/api.models';

@Injectable({ providedIn: 'root' })
export class PushNotificationService {
  private readonly http = inject(HttpClient);
  private readonly swPath = '/sw-push.js';

  readonly isSupported = signal<boolean>(
    typeof window !== 'undefined' &&
      'serviceWorker' in navigator &&
      'PushManager' in window &&
      'Notification' in window,
  );
  readonly permission = signal<NotificationPermission>(
    typeof window !== 'undefined' && 'Notification' in window ? Notification.permission : 'default',
  );
  readonly isSubscribed = signal<boolean>(false);
  readonly loading = signal<boolean>(false);
  readonly error = signal<string>('');

  async syncStatus(): Promise<void> {
    if (!this.isSupported()) return;

    this.permission.set(Notification.permission);
    const registration = await navigator.serviceWorker.getRegistration('/');
    const existingSub = await registration?.pushManager.getSubscription();
    this.isSubscribed.set(Boolean(existingSub));
  }

  async enablePush(): Promise<void> {
    if (!this.isSupported()) {
      this.error.set('Este browser não suporta notificações push.');
      return;
    }

    this.loading.set(true);
    this.error.set('');

    try {
      const result = await Notification.requestPermission();
      this.permission.set(result);

      if (result !== 'granted') {
        this.error.set(
          result === 'denied'
            ? 'Notificações bloqueadas no browser. Ativa-as nas definições do site.'
            : 'Permissão de notificações não concedida.',
        );
        return;
      }

      const registration = await navigator.serviceWorker.register(this.swPath, {
        scope: '/',
      });
      await navigator.serviceWorker.ready;

      const { publicKey } = await firstValueFrom(
        this.http.get<VapidPublicKeyResponse>('/api/notifications/vapid-public-key'),
      );

      if (!publicKey) {
        this.error.set('Alertas push ainda não estão configurados no servidor.');
        return;
      }

      let subscription = await registration.pushManager.getSubscription();
      if (!subscription) {
        subscription = await registration.pushManager.subscribe({
          userVisibleOnly: true,
          applicationServerKey: this.urlBase64ToUint8Array(publicKey),
        });
      }

      const payload = this.toPayload(subscription);
      await firstValueFrom(this.http.post<void>('/api/notifications/subscribe', payload));

      this.isSubscribed.set(true);
    } catch {
      this.error.set('Não foi possível ativar as notificações push.');
    } finally {
      this.loading.set(false);
    }
  }

  async disablePush(): Promise<void> {
    if (!this.isSupported()) return;

    this.loading.set(true);
    this.error.set('');

    try {
      const registration = await navigator.serviceWorker.getRegistration('/');
      const subscription = await registration?.pushManager.getSubscription();

      if (subscription) {
        await firstValueFrom(
          this.http.post<void>('/api/notifications/unsubscribe', {
            endpoint: subscription.endpoint,
          }),
        );
        await subscription.unsubscribe();
      }

      this.isSubscribed.set(false);
    } catch {
      this.error.set('Não foi possível desativar as notificações.');
    } finally {
      this.loading.set(false);
    }
  }

  private toPayload(sub: PushSubscription): PushSubscriptionPayload {
    const json = sub.toJSON();
    const p256dh = json.keys?.['p256dh'];
    const auth = json.keys?.['auth'];

    if (!json.endpoint || !p256dh || !auth) {
      throw new Error('Subscrição push incompleta.');
    }

    return {
      endpoint: json.endpoint,
      keys: { p256dh, auth },
    };
  }

  // Usa ArrayBuffer explícito para evitar erro TS2322 nas versões recentes do TypeScript
  private urlBase64ToUint8Array(base64String: string): Uint8Array<ArrayBuffer> {
    const padding = '='.repeat((4 - (base64String.length % 4)) % 4);
    const base64 = (base64String + padding).replace(/-/g, '+').replace(/_/g, '/');
    const rawData = window.atob(base64);
    const buffer = new ArrayBuffer(rawData.length);
    const output = new Uint8Array(buffer);

    for (let i = 0; i < rawData.length; i++) {
      output[i] = rawData.charCodeAt(i);
    }

    return output;
  }
}

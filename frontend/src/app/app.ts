import { Component, effect, inject } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';
import { AuthService } from './core/services/auth.service';
import { I18nService } from './core/services/i18n.service';
import { MerchantService } from './core/services/merchant.service';
import { untracked } from '@angular/core/primitives/signals';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class AppComponent {
  readonly auth = inject(AuthService);
  readonly i18n = inject(I18nService);

  // Dentro da classe (ao lado de auth e i18n):
  readonly merchantService = inject(MerchantService);

  constructor() {
    effect((onCleanup) => {
      const shouldLoad = this.auth.isAuthenticated() && this.auth.isMerchant();

      if (!shouldLoad) {
        untracked(() => {
          this.merchantService.clearStoreSummary();
          this.merchantService.latestOrderAlert.set(null);
        });
        return;
      }

      untracked(() => {
        this.merchantService.refreshStoreSummary().subscribe({ error: () => {} });
      });

      // Ajusta this.auth.getToken() para o método real do teu AuthService (ou () => null se usares cookie)
      const stopStream = this.merchantService.connectOrderStream(() => this.auth.getToken());

      const fallbackTimer = setInterval(() => {
        this.merchantService.refreshStoreSummary().subscribe({ error: () => {} });
      }, 300_000); // fallback leve a cada 5 min

      onCleanup(() => {
        stopStream();
        clearInterval(fallbackTimer);
      });
    });
  }
}

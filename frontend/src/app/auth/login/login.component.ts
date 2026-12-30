import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { sanitizeReturnUrl } from '../../core/utils/return-url.util';

@Component({
  selector: 'app-login',
  imports: [FormsModule, RouterLink],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss',
})
export class LoginComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  phone = '';
  password = '';
  error = signal('');

  readonly returnUrl = sanitizeReturnUrl(
    this.route.snapshot.queryParamMap.get('returnUrl'),
    '/feed',
  );

  submit(): void {
    this.error.set('');
    this.auth.login(this.phone, this.password).subscribe({
      next: () => {
        const target = sanitizeReturnUrl(
          this.route.snapshot.queryParamMap.get('returnUrl'),
          '/feed',
        );
        this.router.navigateByUrl(target, { replaceUrl: true });
      },
      error: () => this.error.set('Telefone ou palavra-passe incorretos.'),
    });
  }
}

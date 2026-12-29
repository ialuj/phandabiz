import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-register',
  imports: [FormsModule, RouterLink],
  templateUrl: './register.component.html',
  styleUrl: './register.component.scss',
})
export class RegisterComponent {
  private auth = inject(AuthService);
  private router = inject(Router);
  displayName = '';
  phone = '';
  password = '';
  error = signal('');

  submit(): void {
    this.error.set('');
    this.auth
      .register({
        displayName: this.displayName,
        phone: this.phone,
        password: this.password,
      })
      .subscribe({
        next: () => this.router.navigate(['/feed']),
        error: (err) => this.error.set(err.error?.message || 'Erro ao criar conta.'),
      });
  }
}

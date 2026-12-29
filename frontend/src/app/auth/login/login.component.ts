import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-login',
  imports: [FormsModule, RouterLink],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss',
})
export class LoginComponent {
  private auth = inject(AuthService);
  private router = inject(Router);
  phone = '';
  password = '';
  error = signal('');

  submit(): void {
    this.error.set('');
    this.auth.login(this.phone, this.password).subscribe({
      next: () => this.router.navigate(['/feed']),
      error: () => this.error.set('Telefone ou palavra-passe incorretos.'),
    });
  }
}

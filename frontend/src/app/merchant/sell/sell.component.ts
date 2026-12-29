import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-sell',
  imports: [FormsModule],
  templateUrl: './sell.component.html',
  styleUrl: './sell.component.scss',
})
export class SellComponent {
  private http = inject(HttpClient);
  private auth = inject(AuthService);
  private router = inject(Router);

  form = { name: '', category: '', whatsapp: '', location: '', description: '' };
  error = signal('');

  submit(): void {
    this.error.set('');
    this.http.post<{ newToken: string; role: 'MERCHANT' }>('/api/stores', this.form).subscribe({
      next: (res) => {
        this.auth.updateSession(res.newToken, res.role);
        this.router.navigate(['/dashboard']);
      },
      error: (err) => this.error.set(err.error?.message || 'Erro ao criar loja.'),
    });
  }
}

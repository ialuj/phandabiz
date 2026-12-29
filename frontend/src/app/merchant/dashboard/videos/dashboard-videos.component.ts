import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MerchantService } from '../../../core/services/merchant.service';
import { MerchantVideo } from '../../../shared/models/api.models';

@Component({
  selector: 'app-dashboard-videos',
  imports: [FormsModule],
  templateUrl: './dashboard-videos.component.html',
  styleUrl: './dashboard-videos.component.scss',
})
export class DashboardVideosComponent implements OnInit {
  private merchantService = inject(MerchantService);
  readonly videos = signal<MerchantVideo[]>([]);
  readonly uploading = signal(false);
  readonly duration = signal(0);
  readonly error = signal('');
  readonly success = signal('');

  title = '';
  caption = '';
  selectedFile: File | null = null;

  ngOnInit(): void {
    this.loadVideos();
  }

  loadVideos(): void {
    this.merchantService.getMyVideos().subscribe((res) => this.videos.set(res));
  }

  onFileSelected(event: Event): void {
    const file = (event.target as HTMLInputElement).files?.[0] || null;
    this.error.set('');
    this.selectedFile = null;
    this.duration.set(0);
    if (!file) return;

    const videoEl = document.createElement('video');
    videoEl.preload = 'metadata';
    videoEl.onloadedmetadata = () => {
      URL.revokeObjectURL(videoEl.src);
      const secs = Math.ceil(videoEl.duration);
      if (secs > 20) {
        this.error.set(`O vídeo tem ${secs}s. O limite máximo é 20 segundos.`);
        return;
      }
      this.duration.set(secs);
      this.selectedFile = file;
    };
    videoEl.src = URL.createObjectURL(file);
  }

  async upload(): Promise<void> {
    if (!this.selectedFile || !this.title.trim()) return;
    this.uploading.set(true);
    this.error.set('');
    this.success.set('');

    try {
      await this.merchantService.uploadVideo(
        this.selectedFile,
        this.title,
        this.caption,
        this.duration(),
      );
      this.success.set('Vídeo enviado! Está em transcodificação e aparecerá no feed em breve.');
      this.title = '';
      this.caption = '';
      this.selectedFile = null;
      this.duration.set(0);
      this.loadVideos();
    } catch (e: any) {
      this.error.set(e.message || 'Erro ao enviar vídeo.');
    } finally {
      this.uploading.set(false);
    }
  }

  readonly editingVideoId = signal<string | null>(null);
  editVideoForm = { title: '', caption: '' };

  startEditVideo(v: MerchantVideo): void {
    this.editingVideoId.set(v.id);
    this.editVideoForm = { title: v.title, caption: v.caption || '' };
  }

  cancelEditVideo(): void {
    this.editingVideoId.set(null);
  }

  saveVideoEdit(videoId: string): void {
    this.merchantService.updateVideo(videoId, this.editVideoForm).subscribe(() => {
      this.editingVideoId.set(null);
      this.loadVideos();
    });
  }

  deleteVideo(v: MerchantVideo): void {
    if (!confirm(`Apagar o vídeo "${v.title}"? Esta ação não pode ser desfeita.`)) return;
    this.merchantService.deleteVideo(v.id).subscribe(() => this.loadVideos());
  }
}

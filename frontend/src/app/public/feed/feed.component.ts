import {
  AfterViewInit,
  Component,
  ElementRef,
  OnDestroy,
  OnInit,
  QueryList,
  ViewChild,
  ViewChildren,
  inject,
  signal,
} from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { FeedService } from '../../core/services/feed.service';
import { I18nService } from '../../core/services/i18n.service';

@Component({
  selector: 'app-feed',
  imports: [RouterLink],
  templateUrl: './feed.component.html',
  styleUrl: './feed.component.scss',
})
export class FeedComponent implements OnInit, AfterViewInit, OnDestroy {
  readonly feedService = inject(FeedService);
  readonly i18n = inject(I18nService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  @ViewChild('feedContainer') feedContainer!: ElementRef<HTMLElement>;
  @ViewChildren('slideEl') slideElements!: QueryList<ElementRef<HTMLElement>>;
  @ViewChildren('videoEl') videoElements!: QueryList<ElementRef<HTMLVideoElement>>;

  readonly currentIndex = signal(0);
  readonly isMuted = signal(true);
  readonly isPaused = signal(false);

  private observer = new IntersectionObserver(
    (entries) => {
      entries.forEach((entry) => {
        const video = entry.target as HTMLVideoElement;
        const index = Number(video.dataset['index'] ?? 0);

        if (entry.isIntersecting) {
          this.currentIndex.set(index);
          this.isPaused.set(false);
          video.muted = this.isMuted();
          video.play().catch(() => {});
        } else {
          video.pause();
        }
      });
    },
    { threshold: 0.7 },
  );

  ngOnInit(): void {
    this.feedService.loadNextPage();
  }

  ngAfterViewInit(): void {
    this.videoElements.changes.subscribe(() => this.observeAll());
    this.observeAll();
  }

  private observeAll(): void {
    this.videoElements.forEach((el) => this.observer.observe(el.nativeElement));
  }

  buyProduct(productId: string | null | undefined, storeId: string): void {
    const targetUrl = this.router.serializeUrl(
      this.router.createUrlTree(productId ? ['/product', productId] : ['/store', storeId]),
    );

    if (!this.auth.isAuthenticated()) {
      this.router.navigate(['/auth/login'], {
        queryParams: { returnUrl: targetUrl },
      });
      return;
    }

    this.router.navigateByUrl(targetUrl);
  }

  scrollTo(direction: 'up' | 'down'): void {
    const slides = this.slideElements.toArray();
    if (!slides.length) return;

    const targetIndex =
      direction === 'up'
        ? Math.max(0, this.currentIndex() - 1)
        : Math.min(slides.length - 1, this.currentIndex() + 1);

    slides[targetIndex].nativeElement.scrollIntoView({ behavior: 'smooth' });

    if (direction === 'down' && targetIndex >= slides.length - 2) {
      this.feedService.loadNextPage();
    }
  }

  toggleMute(): void {
    const nextMuted = !this.isMuted();
    this.isMuted.set(nextMuted);
    this.videoElements.forEach((el) => (el.nativeElement.muted = nextMuted));
  }

  togglePlay(video: HTMLVideoElement): void {
    if (video.paused) {
      video.play().catch(() => {});
      this.isPaused.set(false);
    } else {
      video.pause();
      this.isPaused.set(true);
    }
  }

  onScroll(event: Event): void {
    const el = event.target as HTMLElement;
    if (el.scrollTop + el.clientHeight >= el.scrollHeight - 300) {
      this.feedService.loadNextPage();
    }
  }

  ngOnDestroy(): void {
    this.observer.disconnect();
  }
}

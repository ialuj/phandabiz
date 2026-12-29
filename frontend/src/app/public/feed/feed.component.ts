import {
  AfterViewInit,
  Component,
  ElementRef,
  OnDestroy,
  OnInit,
  QueryList,
  ViewChildren,
  inject,
} from '@angular/core';
import { RouterLink } from '@angular/router';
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
  @ViewChildren('videoEl') videoElements!: QueryList<ElementRef<HTMLVideoElement>>;

  private observer = new IntersectionObserver(
    (entries) => {
      entries.forEach((entry) => {
        const video = entry.target as HTMLVideoElement;
        if (entry.isIntersecting) video.play().catch(() => {});
        else video.pause();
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

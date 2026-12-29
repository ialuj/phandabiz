import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';
import { merchantGuard } from './core/guards/merchant.guard';

export const routes: Routes = [
  { path: '', redirectTo: 'feed', pathMatch: 'full' },
  {
    path: 'feed',
    loadComponent: () => import('./public/feed/feed.component').then((m) => m.FeedComponent),
  },
  {
    path: 'product/:id',
    loadComponent: () =>
      import('./public/product-detail/product-detail.component').then(
        (m) => m.ProductDetailComponent,
      ),
  },
  {
    path: 'store/:id',
    loadComponent: () =>
      import('./public/store-profile/store-profile.component').then((m) => m.StoreProfileComponent),
  },
  {
    path: 'auth/login',
    loadComponent: () => import('./auth/login/login.component').then((m) => m.LoginComponent),
  },
  {
    path: 'auth/register',
    loadComponent: () =>
      import('./auth/register/register.component').then((m) => m.RegisterComponent),
  },
  {
    path: 'sell',
    canActivate: [authGuard],
    loadComponent: () => import('./merchant/sell/sell.component').then((m) => m.SellComponent),
  },
  {
    path: 'checkout/:productId',
    canActivate: [authGuard],
    loadComponent: () => import('./checkout/checkout.component').then((m) => m.CheckoutComponent),
  },
  {
    path: 'dashboard',
    canActivate: [merchantGuard],
    loadComponent: () =>
      import('./merchant/dashboard/dashboard.component').then((m) => m.DashboardComponent),
    children: [
      { path: '', redirectTo: 'videos', pathMatch: 'full' },
      {
        path: 'videos',
        loadComponent: () =>
          import('./merchant/dashboard/videos/dashboard-videos.component').then(
            (m) => m.DashboardVideosComponent,
          ),
      },
      {
        path: 'products',
        loadComponent: () =>
          import('./merchant/dashboard/products/dashboard-products.component').then(
            (m) => m.DashboardProductsComponent,
          ),
      },
      {
        path: 'orders',
        loadComponent: () =>
          import('./merchant/dashboard/orders/dashboard-orders.component').then(
            (m) => m.DashboardOrdersComponent,
          ),
      },
    ],
  },
  { path: '**', redirectTo: 'feed' },
];

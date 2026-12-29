import { Injectable, signal } from '@angular/core';

export type Lang = 'pt' | 'en';

const DICT: Record<Lang, Record<string, string>> = {
  pt: {
    buyNow: 'Comprar / Contratar',
    login: 'Entrar',
    register: 'Criar Conta',
    wantToSell: 'Quero Vender',
    dashboard: 'Painel do Comerciante',
    createStore: 'Abrir a minha Loja',
    logout: 'Sair',
    myVideos: 'Meus Vídeos',
    myProducts: 'Meus Produtos',
    orders: 'Pedidos',
  },
  en: {
    buyNow: 'Buy / Hire',
    login: 'Sign In',
    register: 'Sign Up',
    wantToSell: 'Start Selling',
    dashboard: 'Merchant Dashboard',
    createStore: 'Open my Store',
    logout: 'Sign Out',
    myVideos: 'My Videos',
    myProducts: 'My Products',
    orders: 'Orders',
  },
};

@Injectable({ providedIn: 'root' })
export class I18nService {
  readonly lang = signal<Lang>((localStorage.getItem('pb_lang') as Lang) || 'pt');

  t(key: string): string {
    return DICT[this.lang()][key] ?? key;
  }

  setLang(lang: Lang): void {
    this.lang.set(lang);
    localStorage.setItem('pb_lang', lang);
  }

  toggle(): void {
    this.setLang(this.lang() === 'pt' ? 'en' : 'pt');
  }
}

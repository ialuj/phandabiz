// src/app/core/utils/return-url.util.ts
export function sanitizeReturnUrl(url: string | null | undefined, fallback = '/feed'): string {
  if (!url) return fallback;
  const trimmed = url.trim();

  if (
    !trimmed.startsWith('/') ||
    trimmed.startsWith('//') ||
    trimmed.startsWith('/\\') ||
    trimmed.startsWith('/auth/login') ||
    trimmed.startsWith('/auth/register')
  ) {
    return fallback;
  }

  return trimmed;
}

// Frontend source file for captchaSiteKey.
export function resolveCaptchaSiteKey() {
  return (import.meta.env.VITE_CAPTCHA_SITE_KEY || '').trim()
}

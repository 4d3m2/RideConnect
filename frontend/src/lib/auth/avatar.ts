export function safeAvatar(value?: string | null) {
  if (!value) return undefined;
  try {
    const url = new URL(value);
    if (
      url.origin === 'https://lh3.googleusercontent.com' &&
      !url.username &&
      !url.password
    ) {
      return url.href;
    }
  } catch {
    // Invalid or unsupported photos use initials.
  }
  return undefined;
}

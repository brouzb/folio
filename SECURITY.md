# Security Policy

## Threat Model Overview
Folio is designed to protect against casual physical snooping when handing an unlocked phone to another person:
- Prevents browsing outside the selected photos via Screen Pinning and `SessionGuard` lifecycle monitoring.
- Forces immediate device lock via `DevicePolicyManager.lockNow()` on Home, Recents, Screen-Off, unpinning, or session timeout.
- Blocks screenshots and recents thumbnails using `FLAG_SECURE`.
- Suppresses heads-up notification banners using temporary Do Not Disturb rules without requesting notification-reading access.
- Uses salted PBKDF2-HMAC-SHA256 with retry rate limiting for the optional backup PIN.

## Reporting a Vulnerability
If you discover a lockdown bypass, authentication flaw, or privacy issue, please **do not** disclose it publicly before a fix is available.
- Use GitHub's **Private Vulnerability Reporting** (Security tab > Advisories > Report a vulnerability) if enabled on this repository.
- Include your device model, Android version, OEM skin (e.g., One UI, HyperOS, Pixel), and exact reproduction steps.
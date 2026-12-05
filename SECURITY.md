# Security Policy

## Supported Versions

Security updates are provided for the latest release line only:

| Version | Supported |
| --- | --- |
| 7.x (latest) | Yes |
| < 7.0 | No |

## Reporting a Vulnerability

Please **do not** open a public GitHub issue for security vulnerabilities.

Instead, report vulnerabilities privately through one of the following channels:

1. **GitHub Security Advisories (preferred):** Open a private vulnerability report at `https://github.com/jellevski/cadence-radio/security/advisories/new`.
2. **Email:** Send an encrypted or plain report to `<security@example.com>` (placeholder address — replace with a monitored maintainer contact before publishing).

Please include as much of the following information as possible to help reproduce and assess the issue:

- Affected app version (`versionName` / `versionCode`) and Android version
- Component or file path involved
- Clear steps to reproduce or a minimal proof of concept
- Potential impact (for example: local file exposure, intent hijacking, cleartext traffic leakage, or arbitrary code execution)

You should receive an acknowledgment within a few days, followed by a status update once the report has been triaged.

## Scope Notes

- **In scope:**
  - The Cadence Android application (`app/`), including exported components, `FileProvider` / `ContentProvider` permissions, deep links or intents, local storage, RSS/M3U parsing, and network security configuration.
- **Out of scope:**
  - Availability, rate-limiting, or API changes on third-party radio stream hosts, podcast RSS feeds, or the unofficial YouTube Music InnerTube integration.
  - Issues requiring a rooted device, physical access to an unlocked device, or modified system frameworks.
  - Known cleartext HTTP exceptions explicitly listed in `app/src/main/res/xml/network_security_config.xml` for legacy radio streams that do not offer HTTPS.

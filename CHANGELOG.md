# Changelog

## Unreleased

### Security
- `SESSION_SIGN_KEY` must be at least 32 bytes in hex (`openssl rand -hex 32`): the server now refuses to start with a shorter or malformed key, which could be brute-forced from one cookie to sign sessions for any account. Ktor's hex parsing also dropped an odd last digit silently. **Upgrade note:** check the key in `.env` before pulling the new image.
- Password reset and verification emails are capped per address: `LINK_EMAILS_PER_HOUR` (default `5`, both kinds together, `0`: no cap). Over it the answer doesn't change and no email is sent. Before, anyone could flood an inbox with them from many IPs, for example by signing up again and again over an unverified account, which the hourly sign-up cap didn't count.
- The server warns at start when it runs in `dev` (the default `KTOR_ENV`) on a persistent database: `dev` has a random session key, open registration, non-`Secure` cookies and logs emails with their links.

### Changed
- `GET /login` answers `200 "Not logged"` instead of `401` without a valid session: it's the dashboard's startup check, not an error (no 4xx on every visit). The dashboard only reads the body.

### Added
- `GET /apps/{app}/flows?period=&offset=&tz=` (role `read`): screen paths as aggregates only. Transitions from one screen to the next within a session (sessions, count, mean time on the first screen), entry and exit screens. A transition seen in fewer than 5 sessions isn't listed, only counted in `hiddenSessions`. Uses raw views, so the retention period only (`detailFrom`).
- `GET /versions`, public: the latest release of the Android and iOS libraries (`{"android","ios"}`), fetched from GitHub at start and every hour, the last known one kept when GitHub fails. `VERSIONS_REFRESH=false` turns it off.
- Sharing applications with other accounts, by email, with a role: `read` (pages and stats) or `manage` (also pages and view deletion). Deleting the application and sharing it stay with the owner.
- `GET /apps/{app}/members`, `POST /apps/{app}/members` (`{"email","role"}`, 404 when no account has this email) and `DELETE /apps/{app}/members/{userId}` (also `/members/me`, for a member to leave).
- `GET /apps` also lists the applications shared with the account, with its `role` and the owner's email (`owner`).

### Changed
- An application with too low a role answers `403`; without any access it still answers `404`.
- Shares disappear with the application or either account. Quotas still count the owner's applications only.
- New `app_members` table, created automatically on start.

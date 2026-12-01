# Education Platform: Frontend

Web app for an online learning platform for 7th to 9th grade students (Math and Physics). Students watch video
chapters in order, parents follow their children's progress, teachers upload videos, and admins manage the courses,
the subscriptions and the prices.

This is the **Angular frontend**. The REST API it talks to is in the backend repository:
**[education-platform-backend](https://github.com/YOUR-USER/education-platform-backend)**.

![alt text](<src/docs/screenshots/price managment.png>)
![alt text](<src/docs/screenshots/student parent account linking.png>)
![alt text](<src/docs/screenshots/student view.png>)
![alt text](<src/docs/screenshots/user managment.png>)

## Features

**For everybody**

- Sign-up with an email link, login, "forgot password" flow (masked email hint, one-time reset link)
- Settings page (the student chooses whether to receive subscription emails)

**Students**

- Sidebar with the chapters of their grade, grouped by subject; a video unlocks only after the previous videos of its
  chapter were watched
- Access per subject: Math and Physics need a subscription, other videos are free
- Banners for prices, offers and subscriptions ending in the last 4 days (each can be closed)
- Video player with short-lived signed links

**Parents**

- Link with a student using a one-time code or a QR code (one parent per student, up to 4 students per parent)
- "My children" page with progress counts

**Teachers and admins**

- Upload videos with a progress bar
- Admin: **Organize** page with drag and drop of chapters and videos, a review and confirm step before saving, and a
  change history
- Admin: users page (subscriptions window, account editing, invitations), prices and offers

## Tech

- Angular (standalone components, signals, `@if` / `@for` control flow), TypeScript
- RxJS and `HttpClient` with a functional interceptor
- Angular CDK drag and drop, `qrcode` for the QR codes
- Plain CSS, no UI framework

## How it is organised

```
src/app
├── components/    one folder per page or widget (shell, home, organize, users-admin, account, ...)
├── services/      one service per backend area (auth, videos, chapters, subscriptions, pricing, pairing, users)
├── guards/        authGuard, roleGuard, unsavedChangesGuard
├── interceptors/  adds the Bearer token and turns 401 answers into clear login messages
├── models/        TypeScript types that mirror the backend DTOs and enums
├── utils/         small pure helpers (labels, date and size formatting)
└── config/        API address
```

A few design choices:

- The guards only hide pages. **The backend enforces every permission**: roles, subscriptions and the order of
  videos are checked on the server, never trusted from the browser.
- Shared state (library, subscriptions, prices, closed banners) lives in small signal-based services.
- The video address carries a short-lived signed token, because a `<video>` element cannot send headers.
- No secret is stored in this repository.

## Getting started

You need a recent Node.js (developed with Node 24) and the backend running.

```bash
git clone https://github.com/YOUR-USER/education-platform-frontend.git
cd education-platform-frontend
npm install
npm start
```

Then open http://localhost:4200.

The backend address is set in [`src/app/config/api.config.ts`](src/app/config/api.config.ts)
(default `http://localhost:8082/spring2023/api`). See the backend README to start the API, the database and the
local mail catcher.

| Command         | What it does                    |
| --------------- | ------------------------------- |
| `npm start`     | development server on port 4200 |
| `npm run build` | production build in `dist/`     |
| `npm test`      | unit tests                      |

## Status and limits

This is a work in progress. Honest list of what is not done yet:

- Few unit tests, no end-to-end tests
- The API address is not yet in environment files
- The login token is kept in `localStorage` (a production setup would use an HttpOnly cookie)
- Video protection (encrypted streaming, watermark) and deployment are planned

## License

TODO: choose a license (for example MIT) and add a `LICENSE` file, or state "all rights reserved".

## Author

MOHAMED AMINE DABBABI: [GitHub](https://github.com/dabbabi32-commits) ·

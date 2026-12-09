# Frontend setup notes

```bash
cd frontend
cp .env.example .env
npm install
npm run dev        # http://localhost:5173  (backend must run on :8080)
npm run build
npm run lint
```

- `/api` calls are proxied to `http://localhost:8080` in dev (see `vite.config.js`), so the refresh cookie works without CORS setup.
- `npx shadcn@latest add <component>` works: `components.json` is already configured (JS, `@` alias, new-york style).
- The access token is kept in memory only; the refresh token is an HttpOnly cookie set by the backend. On page reload the app calls `/api/auth/refresh` to restore the session.
- Pages built so far: login (with lockout countdown), register, verify email (OTP), forgot/reset password, dashboard layout, settings (profile, password, active sessions). Other pages are placeholders.

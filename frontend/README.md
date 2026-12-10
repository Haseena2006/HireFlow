# HireFlow frontend

React 18 + Vite + Tailwind CSS. Talks to the Spring Boot API at `/api` (proxied to `http://localhost:8080` in dev).

```bash
npm install
npm run dev      # http://localhost:5173
npm test         # vitest component tests
npm run build    # production bundle in dist/
```

Set `VITE_API_URL` (see `.env.example`) only if the API lives on a different origin.
In dev mode the login page shows click-to-fill demo credentials (they only exist when the backend runs with the `dev` profile).

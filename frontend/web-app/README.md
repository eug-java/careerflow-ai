# CareerFlow AI — Web App

React 19 + TypeScript + Vite 8 + Tailwind. The Docker build and CI use Node.js 24. The app talks to the API through the gateway at `VITE_API_BASE_URL` (default `http://localhost:8080`). The production build type-checks with TypeScript 7; ESLint still uses the TypeScript 6 package required by `typescript-eslint`.

## Scripts

| Command | Purpose |
|---------|---------|
| `npm run dev` | Local dev server (port 5173) |
| `npm run build` | Production build |
| `npm run lint` | ESLint |
| `npm test` | Vitest unit tests |
| `npm run test:e2e` | Playwright (UI specs) |
| `npm run test:e2e:fullstack` | Playwright against real auth/gateway |

## Docker

The root `compose.yaml` builds this app with `VITE_API_BASE_URL=http://localhost:8080` and serves it on http://localhost:5173.

Project-wide setup, demo login, and architecture: [../../README.md](../../README.md).

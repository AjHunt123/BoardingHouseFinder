# BoardingHouse Finder - web app (React + TypeScript + Vite)

Runs in GitHub Codespaces next to the backend. The browser calls `/api/...` on the web app's own address and
Vite forwards it to the Spring Boot backend on port 8080 (see `vite.config.ts`), so there is no CORS setup.

## First-time setup
1. `cd web`
2. `echo 'VITE_FIREBASE_API_KEY=PASTE-YOUR-WEB-API-KEY' > .env.local`
   (Firebase console > Project settings > General > Your apps > apiKey). `.env.local` is ignored by Git.
3. `npm install`

## Run
1. Terminal 1: start the backend (`cd backend`, `export FIREBASE_WEB_API_KEY=...`, `mvn spring-boot:run`).
2. Terminal 2: `cd web` then `npm run dev`.
3. Open the **Ports** tab, click the globe next to port **5173**.

## Check it
- `npm test` runs the automated tests (61 at this step).
- `npm run build` type-checks and builds for production.

## Structure
```
src/
  components/   small reusable pieces (banners, cards, the demo account picker, notification bell)
  context/      AuthContext: who is logged in (Firebase sign-in + the profile from /api/users/me)
  hooks/        useAuth, useApi (loads data for a page)
  layouts/      AuthLayout (login/register), AppLayout (menu, notifications, logout)
  pages/        one file per screen
  routes/       route table and guards (RequireAuth, RequireRole)
  services/     api.ts (fetch + token), firebase.ts, authService.ts
  test/         test helpers: fake login state, fake backend (fakeServer), sample data
  types/        TypeScript shapes of the API data
  utils/        formatting and role helpers
```

## Security note
Hiding menus or pages by role here is for convenience only. The backend checks the role on every request, so
changing the browser code cannot give anyone more access.

## Student pages (step 2)
| Page | Address | What it does |
|---|---|---|
| Browse | `/student` | Search + filters (price, room type, amenities, campus, distance, rating, sort), list or **map** view, save, pick to compare. Filters live in the address, so Back works and a search can be shared |
| Listing details | `/student/listings/:id` | Photo gallery, rooms and free slots, amenities, house rules, map with the 300 m nearby-alert circle, distance and travel time to each campus, reviews, reserve form, report listing/review |
| My reservations | `/student/reservations` | Status of every request, landlord notes, cancel (with confirmation), write a review for approved/completed stays |
| Saved | `/student/saved` | Saved listings |
| Compare | `/student/compare` | Up to 3 listings side by side (the selection is remembered in the browser) |

The map uses Leaflet + OpenStreetMap tiles: free and no API key. Green dot = rooms free, red = fully booked,
blue = campus. All rules (free slots, one request per room, who may review) are checked by the backend; the
pages only show what the API allows.

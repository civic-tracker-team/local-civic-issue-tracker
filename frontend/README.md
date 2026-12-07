# Frontend

The selected frontend stack is React, TypeScript and Vite. Browser code belongs in `src/`.

The intended interface supports exploring issues, meetings and individual records, following issue evolution and inspecting source evidence. It consumes application APIs through the routing boundary.

## Run locally

Use Node.js 26 LTS and npm.

```sh
cd frontend
npm ci
npm run dev
```

Open the localhost address Vite prints. The app provides all seven Ledger screens: home, search, issue timeline, meeting, record, browse issues and browse meetings. It uses typed sample data by default.

To read the published collection instead, start analysis-service and search-service, then:

```sh
LCIT_PAGES_URL=http://127.0.0.1:<analysis port> LCIT_SEARCH_URL=http://127.0.0.1:<search port> VITE_DATA_MODE=live npm run dev
```

The dev server proxies `/api/v1` to those services ([API routing](../infra/api-routing/README.md)). The "Sample data" badge appears only in sample mode.

```sh
npm test
npm run build
npm run preview
```

`npm test` runs the Vitest checks of the wire-to-screen mappers.

The build type-checks strict TypeScript before producing `dist/`. Preview serves that build locally. Stop either server with Ctrl+C when finished.

Screen ownership, API signatures and shared components are documented in [src/screens/README.md](src/screens/README.md). Inter 4.1 and its OFL licence are self-hosted under `public/fonts/`. The page starts in the reader's system light or dark setting; the theme toggle at the top right of the header switches it, and the choice is kept in that browser.

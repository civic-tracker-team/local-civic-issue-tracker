# Frontend

The selected frontend stack is React, TypeScript and Vite. Browser code belongs in `src/`.

The app has seven screens: home, search, issue timeline, meeting, record, browse issues and browse meetings. Readers use them to explore issues, meetings and individual records, follow how an issue develops and inspect the source evidence.

Use Node.js 26 LTS and npm, and install the dependencies first:

```sh
cd frontend
npm ci
```

## Live mode (the Release 1 setup)

Release 1 runs in live mode. Every screen reads one published collection through the public routes:
- issue, meeting and record pages and the collection summary from analysis-service ([Public page reads](../docs/development/PUBLIC_READS.md))
- search results from search-service ([Search](../docs/development/SEARCH.md))

Start records, analysis, the pipeline coordinator and search as described in [development setup](../docs/development/README.md), with a publication available from the coordinator. Then start the frontend with the two public service addresses:

```sh
ANALYSIS_PORT=8081  # the port analysis-service reported at startup
SEARCH_PORT=8084    # the port search-service reported at startup
LCIT_PAGES_URL="http://127.0.0.1:$ANALYSIS_PORT" LCIT_SEARCH_URL="http://127.0.0.1:$SEARCH_PORT" VITE_DATA_MODE=live npm run dev
```

Open the localhost address Vite prints. The dev server proxies `/api/v1/search` to search-service and every other `/api/v1` path to analysis-service ([API routing](../infra/api-routing/README.md)). Without these addresses, nothing is proxied and the live screens show their load errors.

Analysis builds a publication's pages on the first request after it starts, which takes several seconds. Later reads come from its cache. The browser keeps every page on the publication its first reads were answered from. A search moves it to the publication the search index was built from, so result links open pages from the same publication.

`VITE_DATA_MODE` is read when the app is built, so a live production build needs it at build time:

```sh
VITE_DATA_MODE=live npm run build
LCIT_PAGES_URL=... LCIT_SEARCH_URL=... npm run preview
```

Preview proxies the same paths. No deployment gateway has been chosen: [API routing](../infra/api-routing/README.md#deployment) lists what a reverse proxy would need.

## Sample mode

Without `VITE_DATA_MODE=live`, the app uses the typed sample data in `src/api/sample.ts` and needs no services:

```sh
npm run dev
```

Sample mode is for working on screens without a backend. A "Sample data" badge appears only in this mode, and some wording changes so sample content isn't presented as the published collection.

## Test and build

```sh
npm test
npm run build
```

`npm test` runs the Vitest checks of the wire-to-screen mappers and the live client. The build type-checks strict TypeScript before producing `dist/`. Stop the dev or preview server with Ctrl+C when finished.

Screen ownership, API signatures and shared components are documented in [src/screens/README.md](src/screens/README.md). Inter 4.1 and its OFL licence are self-hosted under `public/fonts/`. The page starts in the reader's system light or dark setting; the theme toggle at the top right of the header switches it, and the choice is kept in that browser.

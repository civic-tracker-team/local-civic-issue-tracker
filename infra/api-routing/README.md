# API routing

The browser reaches two public APIs. Internal `/internal/v1` routes are never routed publicly.

| Browser path | Service | Guide |
|---|---|---|
| `/api/v1/search` | search-service | [Search](../../docs/development/SEARCH.md) |
| `/api/v1/collection`, `/api/v1/issues`, `/api/v1/meetings`, `/api/v1/records` and their sub-paths | analysis-service | [Public page reads](../../docs/development/PUBLIC_READS.md) |

## Development

The Vite dev and preview servers proxy these paths. Set the service base URLs before starting:

```sh
cd frontend
LCIT_PAGES_URL=http://127.0.0.1:<analysis port> LCIT_SEARCH_URL=http://127.0.0.1:<search port> VITE_DATA_MODE=live npm run dev
```

The search rule is matched before the general `/api/v1` rule. Without a URL, that path isn't proxied, and live screens show their load errors.

## Deployment

No gateway product or deployment configuration has been chosen ([ADR-0053](../../docs/engineering/adr/ADR-0053-public-page-routes-in-analysis.md)). Both services require HTTPS for non-loopback callers, as reported by the servlet connection. A reverse proxy therefore needs a trusted forwarding configuration, and it must route only the paths in the table above.

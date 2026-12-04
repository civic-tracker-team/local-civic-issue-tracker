# Infrastructure

This directory contains shared infrastructure configuration. `postgres/records-bootstrap.sql`, `postgres/analysis-bootstrap.sql` and `postgres/search-bootstrap.sql` provision each service's schema and roles. `api-routing/` lists which service answers each public path. The model-runtime configuration remains a placeholder.

There is no runnable Compose setup yet. Keep developer datasets, database exports, model files and private configuration outside version control; use configurable locations rather than machine-specific paths.

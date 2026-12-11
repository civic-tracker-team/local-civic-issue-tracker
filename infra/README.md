# Infrastructure

This directory contains shared infrastructure configuration. The PostgreSQL bootstrap scripts provision each Java service's schema and roles.

- [records-bootstrap.sql](postgres/records-bootstrap.sql)
- [analysis-bootstrap.sql](postgres/analysis-bootstrap.sql)
- [search-bootstrap.sql](postgres/search-bootstrap.sql)
- [coordinator-bootstrap.sql](postgres/coordinator-bootstrap.sql)

[API routing](api-routing/README.md) lists which service answers each public path. The [model-runtime guide](model-runtime/README.md) describes the local feasibility runtime; it does not provide a production deployment configuration.

There is no runnable Compose setup yet. Keep developer datasets, database exports, model files and private configuration outside version control. Use configurable locations rather than machine-specific paths.

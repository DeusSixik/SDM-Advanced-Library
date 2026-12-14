# Bundled repository runtime

This module contains no mod or Minecraft classes. It exposes repository libraries
to the common compilation classpath. Each original library JAR is nested individually
in each loader's production JAR.

Bundled components:

- MongoDB Java sync driver / core / BSON 5.6.5 — Apache License 2.0.
- H2 2.5.252 — MPL 2.0 or EPL 1.0.
- Gson 2.13.2 — Apache License 2.0.

MongoDB, H2, Gson and their transitive runtime dependencies are included as separate
nested JARs with their original packages and bytecode. License texts and source
references are included under `META-INF/sdmal/repository-licenses/`.

The production mod omits the global JDBC service descriptor. `Repositories.h2`
loads the bundled driver explicitly; external databases are supplied through the
standard JDBC API or a caller-owned DataSource.

H2 SQL URLs, MongoDB URIs, table names, and on-disk representations are configuration
data and are not changed.

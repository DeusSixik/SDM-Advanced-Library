# Bundled repository runtime

This module contains no mod or Minecraft classes. It exposes repository libraries
to the common compilation classpath. Each original library JAR is nested individually
in each loader's production JAR.

Bundled components:

- MongoDB Java sync driver / core / BSON 5.6.5 — Apache License 2.0.
- H2 2.5.252 — MPL 2.0 or EPL 1.0.

MongoDB, H2 and their transitive runtime dependencies are included as separate
nested JARs with their original packages and bytecode. Fabric Loom adds mod metadata
to the nested libraries for Fabric Loader. SDMAL uses the Gson version provided by
Minecraft. License texts and source references are included under
`META-INF/sdmal/repository-licenses/`.

`Repositories.h2` loads the bundled driver explicitly. External databases are
supplied through the standard JDBC API or a caller-owned DataSource.

H2 SQL URLs, MongoDB URIs, table names, and on-disk representations are configuration
data and are not changed.

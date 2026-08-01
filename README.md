# Component Inspector

A standalone Swing application for inspecting the internal structure of another
application built from many Gradle projects.

Each Gradle project is a **module** named `<component>-<suffix>` (e.g. `core-api`,
`core-impl`). Modules sharing a base name form a **component** (`core`). The
inspector scans the target's build files, builds the module dependency graph in
memory, and analyses it.

## Features

- **Scan** `settings.gradle(.kts)` and each `build.gradle(.kts)` (Groovy & Kotlin
  DSL, string `project(...)` refs and type-safe `projects.*` accessors). Only
  internal project dependencies are considered; external libraries are ignored.
- **Module dependencies** — each module and the modules it depends on; a **Reversed module
  dependencies** view lists, for each module, the modules that depend on it. Both have a
  filter field that restricts the top-level modules by case-insensitive substring match, and
  an *Include transitive* checkbox (off by default) that additionally lists transitively
  reached modules in italic (direct ones stay in normal font); each transitive entry is
  annotated with the number of paths by which it is included. Right-click a transitive
  module and choose *Show transitive include paths* to list those routes (up to
  `DependencyPaths.MAX_PATHS`, with a note when there are more).
- **Components** browser — components, their modules, and each module's dependencies and
  dependents, with a
  filter field that restricts the tree to modules whose name matches (case-insensitive
  substring).
- **Component dependencies** — the module graph collapsed to the component level, with the
  underlying module edges for each component edge. A **Reversed component dependencies** view
  lists, for each component, the components that depend on it. Both views have a filter
  field that restricts the top-level components by case-insensitive substring match, and the
  same *Include transitive* checkbox (transitive components shown in italic).
- **Cycle detection** — finds component-level cycles (which Gradle does not prevent)
  and explains each one via the module edges that cause it. Components can be
  **ignored for cycle detection** (Project → Ignore components…): a cycle that only
  exists because it routes through an ignored component is not reported, while genuine
  cycles among other components still are. Ignored components remain in the other views.
- **Rule validation**:
  - only `testhelper` modules may depend on an `impl` module;
  - a `domain` module may depend only on other domain modules and low-level utilities.
- **Scan options** (Options menu, on by default, persisted per project):
  - *Skip test dependencies* — ignore project deps declared under a test configuration;
  - *Skip test-helper modules* — exclude `testhelper`-role modules from the model.
- **Per-project settings** (Project menu, persisted under `~/.componentinspector/projects/` as one
  `<name>.config` file per project, with the root path in a separate `<name>.location.config`):
  - *Configure suffixes* — the suffix→role mappings (defaults: `api`, `impl`, `spi`,
    `domain`, `model`→domain, `testhelper`);
  - *Ignore components* — components excluded from cycle detection;
  - *Test source sets* — source-set names whose configurations count as test
    (seeded with `test`; add e.g. `integrationTest` so `integrationTestImplementation`
    deps are treated as test dependencies).
  - *Import config* — paste the current project's configuration JSON and save it (with an
    overwrite confirmation); the imported name and root path are ignored — the open project's
    name and location are kept;
  - *View config* — a read-only view of the current project's configuration JSON, with a Copy
    button.

  *Import config* and *View config* act on the currently open project and are available only when
  a project is open.

## Requirements

- Java 21 (the Gradle toolchain will locate a matching JDK)

## Build & run

```bash
./build.sh                                 # run the tests and build a runnable jar
./gradlew run                              # launch the UI
./gradlew run --args="/path/to/project"    # launch and open a project immediately
./gradlew test                             # run the test suite
./gradlew fatJar                           # build build/libs/componentinspector-<version>-all.jar
./gradlew installDist                      # produce a runnable distribution under build/install
```

`build.sh` runs the test suite and produces a single runnable jar at
`build/libs/componentinspector-<version>-all.jar` — run it with
`java -jar build/libs/componentinspector-<version>-all.jar`.

## Notes / current limitations

- Module directories are resolved using Gradle's default layout; custom
  `projectDir` assignments in `settings.gradle` are not yet honoured.
- Parsing is static/heuristic — dynamically computed includes or dependencies are
  not evaluated.
- The graphs are presented as trees rather than a rendered node graph.

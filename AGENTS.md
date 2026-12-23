# AGENTS.md — lsFusion platform

Durable cross-cutting process knowledge for AI coding agents (Codex, Cursor, Claude Code, Gemini CLI, GitHub Copilot); feature-level lore stays in commit messages, code, and per-agent memory.

A module's nested `AGENTS.md` (e.g. `docs/AGENTS.md` for documentation tasks; see Per-agent extension files) **complements** this file, never replaces it: commit conventions, issue policy and risk discipline apply to docs and module commits too.

**Workspace assumption.** Sibling paths (`../plugin-idea/`, `../docusaurus/`, `../mcp/`, apps like `../mycompany/`) assume the `lsfusion-aggregate/` super-workspace, with `platform/` next to those repos; in a standalone clone adjust them or skip those steps.

## Repo layout

Maven multi-module project. Top-level modules: `api/`, `ai/`, `build/`, `desktop-client/`, `server/`, `web-client/`, `tests/`, `docs/`.

- `server/` — Java server, core platform logic: sources in `server/src/main/java/lsfusion/server/...`; the system `.lsf` modules shipped with the platform in `server/src/main/lsfusion/` (`Service.lsf`, `SystemEvents.lsf`, `Chat.lsf`, …); the ANTLR3 grammar `server/src/main/antlr3/lsfusion/server/language/LsfLogics.g`, whose parser/lexer is generated into `src/main/java` (path set in `server/pom.xml`) — never hand-edit generated files.
- `web-client/` — GWT web client. `desktop-client/` — Swing/Java desktop client.
- `tests/` — the platform's own compile corpus and server/browser behaviour tests, see Tests.
- `docs/<type>/{en,ru}/` — primary documentation, type-first (type ∈ `language`, `paradigm`, `how-to`, `brief`, `rules`), consumed by the sibling `../docusaurus/`; see Documentation.

## Sister repository

The IntelliJ plugin lives next door at `../plugin-idea/`. Grammar changes in `LsfLogics.g` typically require parallel updates to the plugin's `LSF.bnf` (and sometimes `LSF.flex` if new keywords are introduced). Coordinate commits across the two repos (cross-link in commit messages, or close the same GitHub issue from both sides).

## Build and run

The platform is a framework — runtime needs to be paired with an lsFusion application from a sibling repo (`../mycompany/`, `../erp/`, …).

```
mvn -pl server install -DskipTests              # server only (deps already built)
mvn -pl server -am clean install -DskipTests    # server + ai/api/build/base
mvn -pl web-client gwt:compile -q               # GWT client only
# Add -am to also rebuild upstream deps; append -o for offline mode (deps must already be cached).
mvn -pl <module> test -Dmaven.test.skip=false    # JUnit in <module>/src/test/java; -am test rebuilds deps first
mvn -pl web-client test -Dmaven.test.skip=false -Dgwt.skipCompilation   # web-client without its GWT compile
```

`-DskipTests` is a build verification, not a test run — don't claim "tests passed" in a commit body unless a `test` target actually ran (say which one) and the suite executed.

### When to rebuild and restart

A "verification" with the wrong restart verifies the old code:

| Change | Rebuild | Restart |
|---|---|---|
| Server Java | `mvn -pl server -am install -DskipTests` | BLB |
| ANTLR grammar (`LsfLogics.g`) | `mvn -pl server -am clean install -DskipTests` — a clean build (or just `generate-sources`, where `antlr3-maven-plugin` regenerates the parser/lexer) is required before new keywords reach downstream code; `.lsf`-only edits need no regen | BLB |
| Platform's own `.lsf` under `server/src/main/lsfusion/` | `mvn -pl server resources:resources` (or a full server rebuild) | BLB |
| Application `.lsf` in a sibling app (`../mycompany/`, `../erp/`, …) | none | BLB |
| Web-client Java / GWT | `mvn -pl web-client gwt:compile` | Jetty (or page reload if hot-deploy is on) |
| `api/` protocol | rebuild `api/` + dependent server/client modules together | BLB **and** Jetty |
| Docs only (`docs/`) | none | none |

### Topology and smoke tests

- **BLB** (`lsfusion.server.logics.BusinessLogicsBootstrap`) — the lsFusion server. Loads `.lsf` modules from the application project (e.g. `../mycompany/`, also its working directory), connects to Postgres, exposes RMI. Classpath from `server/target/`; needs `--add-opens=java.base/java.{util,lang}=ALL-UNNAMED`. Ready when the tail of its log shows `Application '<name>' is ready` / `Server started` / `Ready for connections`.
- **Jetty** — serves the GWT web client, proxies HTTP/RMI to BLB. Working dir `platform/`; listens on `http://localhost:8080/main`. Ready when `curl -sI http://localhost:8080/main` returns 2xx/3xx (a 3xx to a login URL is normal); a 200 alone does not confirm the lsFusion UI loaded — that takes the browser check below.
- **Postgres** — local; `compose.yaml` defines the canonical docker stack.

Normally started from IDE run configurations. For headless automation, capture each command line once (`cat /proc/<pid>/cmdline | tr '\0' '\n'`) and re-exec it (stable across sessions), redirect stdout/stderr to logs, and poll with a bounded loop (e.g. 30 × 5 s) until both readiness signals show before driving the UI.

### UI / visual verification

For GWT-rendered forms, popovers, screenshots, layout — anything a log message can't confirm — run Chrome headlessly and drive it over CDP (the recipe: `web-client/AGENTS.md`).

A check must produce **evidence**: a saved screenshot, a DOM assertion (expected element with expected text), a console-error count, or a confirmed visible form name. Record the evidence (or its absence) in the commit body. An opened tab with no obvious error is **not** verification: the page may show a login screen, stale cache, or a calm-looking error component. Use it only for genuinely UI-shaped changes; for backend-only ones the log smoke tests are enough.

## Tests

`build/base` skips tests platform-wide (`maven.test.skip`); `tests/` — an ordinary lsFusion logics, never deployed — turns them back on. The other modules' unit tests stay off in a local build and run when asked for with `-Dmaven.test.skip=false`, as Jenkins asks for them. How the kinds `tests/` runs work, running them (cleanup after a rename, Postgres, reruns, quarantine) and the browser tests: `tests/AGENTS.md`. Where a new test goes:

- **unit** — plain JUnit in the module's own `src/test/java`, for what needs no server; the web client's GWT tests (`GWTTestCase`) too, which its surefire runs as JavaScript in HtmlUnit. The custom-view registry's JS has a node test, which the server's unit tests run (`CustomRegistryJsTest`, skipped without `node`) and which also runs by hand: `node server/src/test/js/lsfusion-custom-registry-test.js`;
- **syntax** — `tests/compile/ok/<theme>/X.lsf` has to compile, `tests/compile/fail/<theme>/X.lsf` to fail with every non-blank line of its `X.expected` somewhere in the output (`LsfCompileTest`);
- **start anyway** — `tests/startanyway/fail/<theme>/X.lsf` compiles, but has to stop the server's start even with `startServerAnyWay`, with every non-blank line of its `X.expected` in the output (`LsfStartAnyWayIT`);
- **server behaviour** — a parameterless action named `test*` at the top level of a module under `tests/src/main/lsfusion/<theme>/` (`LsfServerIT`);
- **migration** — what a start does with the database an earlier start left: `tests/migration/`, one directory of logics per start (`LsfMigrationIT`);
- **browser** — what only the web client shows: `Ui<Theme>IT extends UiTest` in `tests/src/ui/java/lsfusion/tests/`, its forms and actions in `tests/src/main/lsfusion/ui/Ui<Theme>.lsf`.

A class with a server started with settings of its own is the last resort (`tests/AGENTS.md`).

A bug fix always comes with a test of that bug: one that fails on the code before the fix and passes after it, of whichever kind above reaches the code; where none reaches it yet, the fix extends a harness until one does. Such a test says so in a comment and names the issue, not the commit (a backport gives one fix several hashes; the changelog points at the issue); with no issue behind it, the comment says what the test holds. File and directory names stay descriptive either way. A check worth keeping goes where its kind does, not into a scratch directory, in the same commit as the fix it guards — except a fix on a `vN` branch without `tests/` (v6 and older): its test lands on `master` in a commit of its own, after the merge-up has brought the fix there.

Locally, run the tests a change adds or changes and no others. A fix's test is written and run before the fix, to see it fail (after the fix that takes undoing it and rebuilding). For a change to the platform's own `.lsf` modules with no behaviour test of its own, run one, any: no build compiles those modules, and the server a behaviour test starts compiles all of them. The rest is Jenkins': each deploy runs every test but the browser ones, which GitHub Actions runs after it, and the migration ones, run only when asked for. Run more only for one of these reasons: what you are asked to run; a test the deploy reported failing, to reproduce it; the whole `verify`, once before committing, for a change to query compilation and planning, apply or locking, or to the harness in `tests/src/test/java` — such a change can fail any test, and a failed deploy holds up every deploy after it until the fix lands.

```
mvn -pl tests -am test                        # the compile corpus only
mvn -pl tests -am verify                      # and the start anyway and the behaviour tests, which need postgres
mvn -pl tests -am verify -DskipITs            # skip them, e.g. in a full build without a database
mvn -pl tests -am verify -Pui                 # and the browser tests: build the war first, see tests/AGENTS.md
mvn -pl tests -am verify -Dlsf.migrationTests=true  # and the migration tests, several server starts each
# only the behaviour tests -Dlsf.tests names, and a failed one is not run again;
# -Dlsf.tests is a glob of <theme>/<Module>.<action>: a whole name one test, forms/* a theme
mvn -pl tests -am verify -Dlsf.tests=<theme>/<Module>.<action> -Dit.test=LsfServerIT -Dtest=none -Dsurefire.failIfNoSpecifiedTests=false -Dfailsafe.rerunFailingTestsCount=0
```

`-am` puts the server of the working tree into the run, and a change to `tests/` alone needs it too: without it the tests get whichever `lsfusion-server` snapshot is newest — an `install` from any working tree on the machine, or one Jenkins has deployed since. A run, even of one test, builds and starts a server, which can outlast some agent shells' default command timeout (Claude Code's is two minutes): give it a longer one.

## Commits

- Short imperative subject in English, ≤72 chars; suffix `(closes #NNNN)` when the commit fully resolves a tracked issue.
- Body explains **why** — motivation, design constraints, alternatives rejected; the diff shows what. Multi-paragraph bodies are normal for non-trivial changes. For non-trivial changes the body also records which verifications ran (compile, smoke test, CDP render, click-through) and which were skipped and why.
- Never amend or force-push commits that may have been pulled by others: a correction to them is a new commit on top (one to a series still local is folded in: `CODE_RULES.md` K2). Never pass `--no-verify` or otherwise skip hooks unless the user explicitly asks; if a pre-commit hook fails, fix the cause and create a **new** commit — not `--amend`: the failed commit never landed.
- An AI-assisted change carries a `Co-Authored-By:` trailer naming the model.
- Stage new files (`git add <path>`) at creation, not at commit time: pending work then shows as `A`/`M` in `git status`, not `??`, and can't silently fall out of the commit.
- Before each commit, run `git status`, `git diff`, and `git diff --cached`; stage only files relevant to the change, never unrelated working-tree edits.

Use a HEREDOC so newlines and trailers are preserved:

```
git commit -m "$(cat <<'EOF'
Subject line (closes #NNNN)

Body paragraph explaining the why.

Co-Authored-By: <model name> <agent-noreply-email>
EOF
)"
```

## Branches and backports

- `master` is the active development line. The two `vN` branches immediately preceding it are the supported LTS maintenance branches; older ones are end-of-life. Never force-push `master` or any `vN` branch.
- **A bugfix is a backport candidate — check it alongside plugin and docs impact.** Just as a change prompts you to ask whether the plugin (`LSF.bnf`/`LSF.flex`) or `docs/` need a parallel update, a fix to a defect prompts you to ask whether it should land on the supported `vN` branches too. If the bug predates the current development line and is present in one or more maintained releases, name the oldest still-supported branch it affects and **suggest** backporting from there — a recommendation, not an action: a backport changes what ships in a maintenance release, so confirm with the user before touching a `vN` branch. New features, syntax additions, and intentional behavior changes normally stay on `master` only.
- Backports go **merge-up**: land the fix (cherry-pick or commit) on the oldest still-supported `vN`, then merge it forward through each successive `vN` up to `master`. Don't apply the same commit independently to several branches — divergent histories bite at the next merge.

## GitHub issues

Significant, user-visible platform changes get a GitHub issue on `lsfusion/platform` **before** the commit lands; the commit resolving it ends its subject with `(closes #NNNN)` — **release notes are generated from these references**, so missing or vague issues degrade the changelog. The reference (or `fixes` / `resolves`) makes GitHub close the issue when the commit lands on the default branch (`master`), on push — don't close it by hand. The resolving change and its documentation are **one** commit carrying it, not a docs follow-up.

Creating an issue is publishing and requires explicit user authorization (see Risk discipline). When it isn't authorized but the change warrants an issue, prepare the `github_issue*.md` draft locally and either commit without `closes #NNNN` or leave the user a TODO to wire it up after publishing. **Never write `closes #NNNN` for an issue not actually opened** — the changelog generator would follow it to a broken link.

Create one for: a new language operator, keyword, option, or syntax form; a behavioral change visible to application developers (semantics, defaults, deprecations); a server-side feature with user-facing impact (logging, scheduling, integrations, security, API); a non-trivial fix to externally observable behavior (wrong query results, broken form rendering, races affecting users). Not for: internal refactors with no behavior change; typo fixes, comment edits, dependency bumps with no behavior change; build/devtool tweaks invisible to platform users; migrating the platform's own system `.lsf` modules to a new spelling of a syntax an earlier issue already covered.

Issues are drafted as local `github_issue*.md` files before posting:

```
### Title
<short imperative title>

### Description
<context, developer-facing behavior or syntax spec, with a short example>

### Reason
<motivation: why this matters, what it unblocks or fixes>
```

A bug report may add `### Fix`, in developer-facing terms (what observable behavior changes) — not files, classes, or methods.

The reader is an **application developer using the platform**, not a maintainer debugging internals. Lead with the developer-facing surface (syntax, option, default, behavior), in developer vocabulary (`operator`, `form`, `property`, `action`, `session` — not `aspect`, `post-process visitor`, `ImMap`). By default **no implementation specifics** — file/class/method names, internal grammar-rule or collection names, refactoring shape go only into the commit body. Include a short fenced `.lsf` example (3–10 lines) whenever syntax is introduced, changed, or deprecated (old vs new side by side for a deprecation); a bug fix shows its minimal reproducer.

## Pull requests

Workflow is master-direct (commits push to `master` after review). An opened PR follows the commit conventions: short imperative title, body explaining the why, `closes #NNNN` linking the driving issue.

## Documentation and MCP guidance

A user-visible platform change is not done when the code compiles — `docs/` must reflect the new behavior, **in the same commit** (where the commit closes no issue, an immediate follow-up before the change is published will do). As a rule of thumb, if the change warrants a GitHub issue, it warrants a docs update too. Docs rules: `docs/AGENTS.md`, and per type `docs/<type>/AGENTS.md`; among them, both language versions of a page — translations of the same content — change in lockstep, and `docs/sidebars.js` (in this repo) is the navigation source of truth, updated when pages are added or sections restructured; `../docusaurus/` is a derived copy (its `sidebars.js` only loads this one), never edited.

- **Migration notes** (root `MIGRATION.md`): a change with a non-obvious regression risk — typically a non-local change near the core (query compilation and planning, apply/materialization semantics, locking) whose effects may surface only on production data volumes or rare query/data shapes — gets a section under the target version: the symptoms an upgrading application may see (errors, performance degradations) and the quickest way back — the backward-compatibility setting when one exists (also document it in `docs/paradigm/{en,ru}/Working_parameters.md`), otherwise the revert/workaround. Rules of thumb: a change that warranted a `...BackwardCompatibility` setting, or whose commit body says something like "changes plans globally", needs a note; a local fix with an obvious blast radius doesn't.
- **What's new** (`docs/paradigm/{en,ru}/Whats_new.md`, both locales in lockstep): what the major version developed on `master` adds against the previous one, grouped by topic — what someone choosing a version or upgrading would want to know. Not the per-issue changelog (`CHANGELOG.md` is generated at release from the `closes #NNNN` references), no repeat of `MIGRATION.md`. Touch it in the commit that lands a change on `master` which gives application developers or administrators something new or changes how they write, deploy or run an application: a new operator, option or syntax form, a new subsystem or integration, a changed default, a removal or deprecation, a library upgrade that breaks custom Java code. Bug fixes, performance tuning, internal refactoring, docs-only changes, and anything merged up from a `vN` branch (not new in this version) stay out. Prefer extending an existing item over adding a neighbour: an item is one to three sentences naming the feature by its syntax, with the issue and docs links; a change that also has a `MIGRATION.md` note gets a short line in "Moving to version N" pointing there. Before a release, or when asked, audit the article against `git log --no-merges origin/vN..master` and the issues it closes, and add what the per-commit rule missed (commits made without this file in view).

The AI guidance is published as documentation pages — `docs/brief/{en,ru}/Brief.md` (the concise capability map) and `docs/rules/{en,ru}/Rules.md` (the task rules) — which the MCP `lsfusion_get_guidance` tool serves by fetching the published pages (`../mcp/` no longer ships separate `brief.md`/`rules.md`). Touch them only when a platform change materially alters how assistants or developers reason about, structure, or write `.lsf`: a broadly applicable new core operator/paradigm, a deprecation of something the guidance recommends, a default change that breaks existing examples. Leave alone niche options, isolated bug fixes, internal plumbing, subsystems most app developers never touch; when in doubt, leave alone — the guidance is deliberately compact, and noise hurts more than missing edges. The guidance distills from the docs, not the reverse.

## Code conventions

- The rules platform code is written and reviewed by are in `CODE_RULES.md`: read it before writing or reviewing code here. It is a file of its own to stay out of codex's `AGENTS.md` budget (Per-agent extension files).
- Before writing code, find how the platform's code already does the same thing and do it that way; a new mechanism only where nothing fits (`CODE_RULES.md` P1).
- No emojis in source, commits, or comments unless the user explicitly asks. Prefer editing existing files to creating new ones (when a class is one of its own: `CODE_RULES.md` G3).

## Risk discipline

Treat the following as requiring explicit user authorization each time, even if a similar action was authorized earlier in the session:

- `git push` (especially to remote branches); force-pushes are never automatic.
- Destructive operations: `git reset --hard`, `git clean -fd`, branch deletion, dropping database tables, `rm -rf` of working trees.
- Anything that publishes outside the local machine: opening or commenting on GitHub PRs and issues, releases, deployments, messages to external services.

Local, reversible work — editing files, running tests, regenerating parsers, creating local commits — doesn't need per-action confirmation.

## Per-agent extension files

- `CLAUDE.md`, `GEMINI.md` at the repo root are thin wrappers that import this file and `CODE_RULES.md` (Claude Code and Gemini CLI don't auto-read `AGENTS.md` out of the box).
- A module with rules of its own carries a local `AGENTS.md` plus `CLAUDE.md`/`GEMINI.md` wrappers, auto-loaded by ancestry when working in that subtree: `api/AGENTS.md` (API-version bumping), `server/AGENTS.md` (development mode, language-syntax deprecation, the system `.lsf` deprecation-warning policy), `web-client/AGENTS.md` (the JS controllers' methods and the page's WebMCP tool, checking the UI in headless Chrome), `tests/AGENTS.md` (how the kinds `tests/` runs work, running them, the browser tests), `docs/AGENTS.md` (documentation rules, split further per type). A rule of one module goes there, not here.
- Keep these files lean: codex reads the `AGENTS.md` files from the repo root down to its working directory under one 32 KiB budget (`project_doc_max_bytes`) and drops whatever is past it.
- `.github/copilot-instructions.md`, if added, is picked up by GitHub Copilot in IDEs that don't read `AGENTS.md`: keep canonical guidance here, and that file a short reference or a generated mirror. `.cursor/rules/*.mdc`, if added, lets Cursor apply scoped rules; Cursor also reads `AGENTS.md` natively, so most guidance can stay here.

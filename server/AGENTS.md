# AGENTS.md — lsFusion platform server

Module-specific rules for `server/`. The cross-cutting process, commit, issue,
verification, rebuild, sister-repository, and documentation rules in `../AGENTS.md`
still apply.

## The MCP server's tools

The application's page registers the tools of `/mcp` (`physics/admin/mcp`) as its own: what their descriptions say and what their answers carry - the contract in the description, the data and the marks of a call in its answer, a `note` only for what neither says, a refusal naming the way out - follows `../web-client/AGENTS.md`, "What a description says, what an answer, what a refusal".

## Reading a form that code compiled at run time names

A form keeps its parts in versioned collections (`NF...`). While it is being built they are read by the version (`getNF...(version)`), once it is
final only the final value is left, and a read by the version fails with `NF COLLECTION RESTARTED`. Code compiled while the server runs (`EVAL`, the
code of a customized form) sees forms of both kinds: those it declares are still being built, all the others are final. So where such code can name a
form, as in `FILTER PROPERTY f.p`:

- **A part looked up by its name, one read:** pass `allowRead = true` where the reference is resolved, as `ScriptingLogicsModule.findPropertyDrawEntity`
  and the other `find...` methods there do.
- **A value computed from several parts**, as the object group a property is drawn in: do not add `allowRead` to every method on the way. The final
  form has the same calculation without versions (`getToDraw(form)` for `getNFToDraw(form, version)`). Override the method that asks in
  `EvalScriptingLogicsModule` and choose there by `isNewForm(form)`, which tells the forms the code declares from the others, as `checkUserFilter` does.
  Never call the final getter on a form that is still being built: it makes the collections it reads final, and a later statement on them fails.

A statement on the form itself (`FORM`, `DESIGN`) stays strict: it reads by the version only.

## Running the server in development mode

When starting BLB for local development or debugging, pass `-Dlsfusion.server.devmode=true`
(the `lsfusion.server.devmode` system property, exposed as `SystemProperties.inDevMode`).
The IDE's lsFusion server run configuration sets it automatically; for headless or manual
launches add it to the JVM args yourself. When unset it falls back to
`lsfusion.server.plugin.enabled`; an explicit `=false` disables dev mode even with the plugin enabled.

In dev mode:

- Some periodic system tasks are skipped (the `if (!inDevMode)` block in `getSystemTasks`), so
  maintenance/background jobs are less likely to interfere with breakpoints.
- Anonymous access to the API and UI is enabled and runs as the admin user (`enableAPI`/`enableUI`
  are forced to `2`).
- Report designs can be edited from the interactive `PRINT` view, and the cache for reading reports
  from resources is turned off, so edits are picked up without a restart.
- The client auto-reconnects when the connection is lost.

Don't enable it in production — it allows anonymous API/UI access as the admin user.

## Deprecating language syntax

When introducing a keyword rename, an alternative form, or removing a syntax construct:

1. Update `LsfLogics.g`: accept both forms during a deprecation window, or drop the old form for an outright removal.
2. **Deprecation only.** In `ScriptingLogicsModule.java`, desugar the old form into the new internal representation and append a migration hint to `warningList`. (For removals, skip this — the parser rejects the old form directly, and step 4 must land in the same commit so the platform doesn't fail to start.)
3. Update the IntelliJ plugin per the Sister repository checklist (grammar + lexer + regeneration + annotator).
4. Migrate the platform's own system `.lsf` modules (under `server/src/main/lsfusion/`) off the old form so the platform doesn't warn about itself on startup.
5. Update documentation per the Documentation section.
6. Land the platform change and self-migration together; coordinate the plugin commit via cross-link.

## System `.lsf` modules

- System `.lsf` modules shipped under `server/src/main/lsfusion/` must not emit deprecation warnings against their own code on startup. When a syntax form is deprecated, migrate those modules off the old form in the same change set (see Deprecating language syntax above).

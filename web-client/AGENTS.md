# AGENTS.md — lsFusion platform web-client

Module-specific rules for `web-client/`. The cross-cutting process, commit, issue,
verification, rebuild, and documentation rules in `../AGENTS.md` still apply.

## The JS controllers and the page's WebMCP tool

The page's own WebMCP tool, `lsfusion_client` (`WebMCP.java`), gives the browser's AI agent the methods of a form's and of the navigator's JS controller by a catalog kept by hand: `getFormMethods` for a form's controller (`GReactFormData.addFormMethods`, `GFormController.addFormVerbs`), `getNavigatorMethods` for the navigator's (`GNavigatorActionDispatcher.initController`). An entry names the method's arguments (`takes`), those it can do without (`optional`), and has the sentence the tool's description says of the method (`does`). The calls of the logic that both controllers have (`GController.initController`) are the tools `lsfusion_eval` and `lsfusion_exec`, and their `state` is `lsfusion_client`'s `state`, which gives it as the controller does; the members of a React view's own controller — a group's, a property's, a container's — are not the tool's.

A change of those methods, or of the code under them that decides what one takes, does or answers, goes with the catalog, in the same commit:

- **A method added, removed or renamed.** A new method goes into the catalog, or — where the agent cannot call it — into the list of those the tool leaves out in `UiWebMCPIT.theClientToolsMethodsAreTheControllers`, with the reason in the comment over `getFormMethods`. The test fails until the method is in one of the two.
- **What a method takes.** That test compares names only. An argument added or removed, a new field of an options object, another way to name a row, a column or a property is checked by nothing: read the entry — its `takes` and `optional`, its text — against the method.
- **What a method does and answers.** The entry's text says it, with what the method refuses and what it lists — the `compare` of a filter's condition, the modes of a selection, of a lookup. A value added to such a list, a refusal added or lifted, another shape of the answer leaves the text false with every test green.
- **What a call names has to be in the state, and on the page.** The agent knows what a call names from the client: it names a group, a property, a row, an element of the navigator by what `lsfusion_client`'s `state` gives — the form's state (`GFormState`), the navigator's (`GNavigatorState`) —, or by what the DOM shows — `lsfusion-container`, `lsfusion-property`, `lsfusion-group` and `lsfusion-row`, `lsfusion-column`, `lsfusion-tab`, `lsfusion-form` and its neighbours. The design's tabs and the containers that collapse, which `activateTab`, `collapseContainer` and `expandContainer` take, the state gives in `components` (GFormState.writeComponents). In the mobile layout, where the navigator is a menu, its state gives the menu's elements (`menu`) in place of its windows. A row the client may not have - one `getValues` finds, one whose ids values of objects give - the agent names, of a list group, by its objects' values, `{object: value}`, as `objectValues` gives them (a key spelled by its objects' values still reads back: `GGroupObjectValue.fromKeyString`); a column of a property grouped in COLUMNS, by its key or its objects' values, as the state's `columns` give them (`GReactFormData.readColumn`). An argument that names something new needs it in the state, by the name the call takes, and an attribute that shows it on what the platform draws; the tool's description says where it is, and a name or an attribute renamed is renamed there.
- **What a detailed tooltip shows, the state gives.** The form's state and the navigator's give each element's `debugInfo` — the form's, a property's, a tab's or a container's of `components`, a navigator element's — whatever the user's roles show the user (`MainFrame.showDetailedInfo`): the agent reads the code by it. It is made from the fields the element's tooltip shows (`GForm.getTooltip`, `GPropertyDraw.getTooltip`, `GContainer.getTooltip`, `GNavigatorElement.getTooltipText`), its `declaration` read by `GDebugPoint`, which the tooltip's link reads it by too. A field the detailed part of a tooltip gains or loses is gained or lost by `debugInfo`, and by the description of `lsfusion_client`'s `state`.
- **A row** reaches a method as its key or its objects' values by their names (`{object: value}`, as `objectValues` gives them), which `WebMCP.readRow` reads: a row the form has - or, of a list group not in a tree, the objects they give - of a custom class by its id, of a built-in class by its value (`GUnreadObject`, `GFormController.readRow`, `GGroupObjectValue.readObjectValues`), which the client may not have: the server finds the row in the request that takes it, where the list's filters leave it and the form shows it (`RemoteForm.deserializeRowKeysValues`). Not as the row a call makes the current one in a batch, whose later calls take the current row the page has. A lookup takes it in its queued request (`GFormController.getAsyncValues`): the optimistic one goes around the form's lock, which the server finds the row under. A method that takes the row in no place of its own — among its options, beside a value — needs a `call` in its entry.

The tool's description says only what a method does, takes and answers; what the state gives, the description of its `state` in the input schema says - a client may cut a tool's description short. What the tool is for is in `docs/paradigm/{en,ru}/MCP_server.md`.

## Checking the UI in headless Chrome (CDP)

The recipe for the UI / visual verification that `../AGENTS.md` asks of a UI-shaped change; its evidence rule is there.

```
google-chrome --headless=new --remote-debugging-port=9333 \
  --user-data-dir=/tmp/chrome-profile-headless --window-size=1280,800 &
```

The persistent `--user-data-dir` keeps a one-time login across sessions. Once it listens, open a tab (modern Chrome requires `PUT`):

```
curl -s -X PUT "http://localhost:9333/json/new?http://localhost:8080/main"
```

Or attach to an existing tab via `GET /json/list` and drive `Page.navigate`. The response carries the tab's `webSocketDebuggerUrl`; drive JS evaluation, clicks and screenshots over that websocket via CDP (`Runtime.evaluate`, `Page.captureScreenshot`, or in-page `html-to-image` / `html2canvas`).

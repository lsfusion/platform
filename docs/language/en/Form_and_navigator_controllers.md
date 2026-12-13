---
slug: "/Form_and_navigator_controllers"
title: 'Form and navigator controllers'
---

The JavaScript code of a [custom view](../paradigm/Custom_views.md), or other client JavaScript code, works with a form open in the [interactive view](../paradigm/Interactive_view.md) through the form controller, and with the [navigator](../paradigm/Navigator.md) through the navigator controller.

A custom view written in JavaScript communicates with the form through a *controller* object — with it the view sets the current object of a group, changes property values, looks up suggestions, and calls actions or scripts on the server.

The controller is obtained in different ways:

- a React view gets the controller of its own projection — the [members](React_view_controller.md#members), at the same paths as the corresponding entries in `props.data` — and the form's controller as its `form`;
- a classic view finds the form's controller as `controller.form`;
- an `INTERNAL CLIENT` action is given the form's controller as an argument.

The form's controller provides:

- the server calls (`exec` / `eval` / `evalAction` / `change`);
- the [methods](#across-containers) that do what a view's members do to what another container or the platform draws (`changeOrders('i', …)`, `changeObject('i', row)`, …);
- the [editing declaration](#editing) (`startEditing` / `stopEditing` / `isEditing`);
- the [batch](#batch).

Properties and actions are addressed by their integration name — the name on the form (or the alias / `NEW` / `DELETE` integration name of a button). Unless an `EXTID` gives it one of its own, that name is the property's name on the form with everything from `(` cut off, so `f(a)` and `f(b)` drawn on one group are both `f`: an integration name is not, by itself, unique.

That is the name a view has, everywhere: `props.data` is keyed by it and every controller member is named by it. The form's own operators — `FILTER`, `ORDER` and the `READ` that writes their state back out — use the other name, the property's SID on the form, in both directions. So a name a view was handed is not a name one of those operators takes: convert in the `lsf` code that calls the operator, rather than expecting either side to accept both.

Optional arguments are bracketed.

### Controllers by view type {#how-a-view-gets-its-controller}

| view | declared | JavaScript entry point | its controller is |
| --- | --- | --- | --- |
| [React view](React_views.md) | `DESIGN c { custom = 'Name'; }` | a component taking `props` (`data`, `controller`) | `props.controller` |
| [React component in CUSTOM](React_component_views.md#form-custom) | `OBJECTS g = Cls CUSTOM 'Name'` or `PROPERTIES p CUSTOM 'Name'` | a component registered with the kind `reactView`, taking `props` (`data`, `controller`) | `props.controller.form` |
| [Navigator window](React_windows.md#navigator-window) | `EXTEND WINDOW System.toolbar CUSTOM 'Name';` | a component taking `props` (`data`, `controller`) | `props.controller` — the [navigator controller](#navigator-controller) |
| [Forms window](React_windows.md#forms-window) | `EXTEND WINDOW System.forms CUSTOM 'Name';` | a component taking `props` (`data`, `controller`) | `props.controller` — the [navigator controller](#navigator-controller)'s methods plus `activateForm`, `closeForm`, `closeAllForms`, `setEditMode`, `toggleFullScreen` |
| [Log window](React_windows.md#log-window) | `EXTEND WINDOW System.log CUSTOM 'Name';` | a component taking `props` (`data`, `controller`) | `props.controller` — the [navigator controller](#navigator-controller)'s methods plus `togglePin` |
| [Window layout](React_windows.md#window-layout) | `NAVIGATOR CUSTOM 'Name';` | a component taking `props` (`data`, `controller`) | `props.controller` — the [navigator controller](#navigator-controller) |
| [Classic CUSTOM object group](Render_functions.md#object-group) | `OBJECTS g = Cls CUSTOM 'name'` | `render` / `update` callbacks | `controller.form` |
| [Classic CUSTOM property cell](Render_functions.md#property) | `PROPERTIES p CUSTOM 'name'` | `render` / `update` callbacks | `controller.form` |

In a form's React view, requests through controller members or `controller.form` return `Promise`s. The window operations `activateForm`, `closeForm`, `closeAllForms`, `setEditMode`, `toggleFullScreen`, `togglePin` and `activate` return nothing.

A **React view** renders an entire custom container, so the `controller` in its `props` is that container's own controller — its [members](React_view_controller.md#members) are called on it directly, and the form's controller is its `form`, `props.controller.form`.

A classic view's local controller exposes the form controller as `controller.form` ([object group](Render_functions.md#controller-methods), [property cell](Render_functions.md#property-controller)):

```js
const total = await controller.form.exec('recalc', orderId);
await controller.form.change('customerOrder', orderId, customerId);
```

For a classic view's rows, see [Row identity](#row-identity-contract); for its `changeProperty` delegation to the form, see [An object group's controller](Render_functions.md#controller-methods). The form controller's `change` takes no rows: it names a property, then the values of its parameters and the new value.

An [`INTERNAL CLIENT`](INTERNAL_CLIENT_functions.md) action is another entry point. The [custom value editor's controller](Edit_functions.md#editor-controller) (`CHANGE`) also exposes the form controller as its `form` field.

### The form controller's methods {#the-form-controller}

| method | what it does | returns |
| --- | --- | --- |
| `form.exec(action, ...params)` | run a named action | `Promise` |
| `form.eval(script, ...params)` | run an lsf script with a typed `run` | `Promise` |
| `form.evalAction(script, ...params)` | run an action body (`$1`, `$2`, … params) | `Promise` |
| `form.mcp` | `exec`, `eval` and `evalAction` that make their call as the MCP server's eval tool makes one: the parameters are bound as the tool's `params`, and the call resolves with what the tool answers | the three calls |
| `form.change(property, ...keyParams, value)` | set a global property | `Promise` |
| `form.startEditing(element)` | declare that the user is editing in `element` | — |
| `form.stopEditing(element)` | declare that they are not — only if `element` is the declared one | — |
| `form.isEditing(element)` | whether that declaration stands | `boolean` |
| `form.changeObject(group, row)`, `form.changeOrders(table, …)`, … | what the members do, to what another container or the platform draws, named by strings — [across containers](#across-containers) | as the member |
| `form.activate()` / `form.close()` | make the form the current one, close it — [the form, its tabs and containers](#form-tabs) | — / `Promise` |
| `form.activateTab(tab)` / `form.collapseContainer(container)` / `form.expandContainer(container)` | select a tab, collapse or expand a container — [the form, its tabs and containers](#form-tabs) | `Promise` |
| `form.state([filter])` | what the form has now, as data — [the form's state](#state) | an object |

### Server calls {#calling-the-server}

The form's `exec`, `eval`, `evalAction` and `change` — `controller.form` in a React view — each run on the server and return a `Promise`. They are subject to the [access checks](#access) and convert [the result](#result) to a JS value.

- `exec(action, ...params)` — runs a named action. Resolves to its `RETURN` value. `action` is the action's name — an entry of the form's `CUSTOMS` by the name it has there, or an action of the project by its [name](IDs.md), with the namespace and the signature in brackets when they are needed to pick one: `runReport[Order]` among overloaded actions. Not the `saveFilters()` a script would write: that syntax produces "Action was not found".
- `eval(script, ...params)` — runs an lsf script that defines its own `run` action (typed parameters).
- `evalAction(script, ...params)` — runs an action body wrapped into a `run` action, with parameters referenced as `$1`, `$2`, ….
- `mcp` — `exec`, `eval` and `evalAction` that make their call as the MCP server's eval tool makes one: `controller.form.mcp.eval(script, ...params)`. The parameters are bound as the tool binds its `params`, and the call resolves with the object the tool answers with, `{results, status}` ([described after the result table](#mcp-calls)).
- `change(property, ...keyParams, value)` — changes a global property. The last argument is the value, the preceding ones are the keys. When the property's value is an object, the value is its id, and the platform assigns the object with that id — the object picker opens only for interactive editing.

The `Promise` of a call settles once its request is over: the action done — what it waits for the user to do done —, and the form updated with what the action changed, together with what the form's events ask the user then: its [local events](../paradigm/Events.md#local), unless the form handles them asynchronously (`LOCALASYNC`), and the events of a current object that changed.

#### The result {#result}

The result is converted to a JS value:

| Server result | JS value |
| --- | --- |
| number, string, boolean, or date scalar | a number, string, boolean, or `Date` |
| `JSON` | a parsed object or array |
| `JSONTEXT`, `XML` | the raw string |
| a file — an image or a file-typed property | a download URL string |
| a result with additional parameters — a [`RETURN`](RETURN_operator.md) whose expression declares new parameters | an array of `{name, value}` objects, one for each set of the parameters' values — an array for a single value too, and an empty one when there is none: `name` is those values joined with commas, `value` is the result converted as above |
| a missing or `NULL` result | `undefined` |

#### Calls in the MCP tool format {#mcp-calls}

A call made as the [MCP server](../paradigm/MCP_server.md)'s eval tool makes one — `controller.form.mcp.eval(script, ...params)`, and `exec` and `evalAction` likewise — takes its parameters and gives its result as the tool does.

The parameters are bound as the tool binds its `params`, by the rules of an HTTP request:

- a value is taken as its string and parsed by the class of the parameter — so a numeric string is a number;
- an object that has `text` or `base64`, or says `type: 'file'`, is a file whatever the class of the parameter.

The call resolves with what the tool answers, in place of the result converted by the table: the object `{results, status}`, where:

- `status` is the HTTP status the action set, `200` when it set none;
- `results` has an entry for each value the action returned — `{value}` with the value as its string, and `name` too in each entry of a result with additional parameters.

A file is the entry `{type: 'file', fileName, extension, mimeType, size}` — `fileName` is the file's name with its extension, the name of a file that has none of its own being `file` — with `text`, `base64` or `url`:

- `text` — the text of a text file;
- `base64` — the content of any other file under 64 KiB, in base64;
- `url` — the download URL of a bigger one.

The content is named as in a file given as a parameter, so an entry that contains it can be passed to the next call as it is.

A text file over 10 MiB is given without its text, with `truncated: true`; one call returns 30 MiB of content at most, past which a text is given the same way and any other file by its `url`.

#### Parameters {#parameters}

Parameters are passed as plain JS values (a number, string, boolean, `Date`, or an object/array for a `JSON` parameter) and bound positionally. A logical parameter takes a boolean, its string — `'true'` or `'false'`, in any case, an empty string giving `NULL` — or a number, `0` for `false`; any other string, an object or an array is rejected.

A file is passed as the string of its text, or as an object: `{base64, fileName, extension}` for a file whose content is not a text, `{text, fileName, extension}` to give a text file a name or an extension; the name and the extension are optional.

An lsFusion object cannot be passed — its numeric id is passed instead. When an action parameter is typed by a class, the platform resolves the id to the object of that class — no manual lookup is needed. A row handle (`row.objects`) is not an object reference here: for a class-typed parameter the call fails, so pass the id.

That id is `row.objectValues.<object>` of the object's row, by the object's name (see [Row identity](#row-identity-contract)) — of a group in `PANEL` view, of its current object ([the form's state](#state)) —, or an id-valued property on the form. A key read out of `data.<group>.byKey` or `data.<group>.keys` is a *string*, because keys of a JS object are always strings, and it can be passed as it is: a string given for a numeric or class-typed parameter is parsed as a number, an empty string gives `NULL`, and a string that is not a number is rejected. A key of a group of several objects is none of their ids.

An error — a missing action or property, a script error, or a runtime exception — rejects the promise with its message.

```js
const total = await controller.form.exec('recalc', orderId);
const doubled = await controller.form.eval('run(INTEGER a) { RETURN a * 2; }', 21); // 42
await controller.form.change('archived', orderId, true);
```

#### Sessions {#sessions}

In a form the calls run in the form's session, so a change is visible to the following calls and is committed when the form applies. In the navigator each call runs in its own session, so a change is discarded unless the script applies it with `APPLY`, and a read sees the committed database state.

#### Access checks {#access}

By default these calls undergo the same access checks as the external HTTP API: with the default `enableAPI = 0` a call is allowed only when the target action or property has [`@@api`](Action_options.md) (which also exposes it over HTTP), or the user can run code in the interpreter. To let a specific form's controller call selected actions/properties without those checks, list them in the form's `CUSTOMS` clause — the authorization becomes "the user can open this form" plus the explicit listing:

```lsf
FORM order 'Order'
    OBJECTS o = Order
    PROPERTIES(o) number, note
    CUSTOMS round, format = formatSum, taxRate
;
```

Now `controller.form.exec("round", 3.14159)`, `controller.form.exec("format", 1990, "USD")` and `controller.form.change("taxRate", 0.2)` work on this form without `@@api` or `enableAPI` (a React view calls the same on `props.controller.form`).

Each entry may be:

- renamed with an alias (`format = formatSum`);
- prefixed with `ACTION` to force the action reading;
- fully qualified with a signature (`round[NUMERIC]`) to pick an overload.

`exec` needs an action entry and `change` a property entry. Parameters are passed positionally by the caller as plain values.

The clause changes which calls are allowed, not how parameters are bound, and does not restrict the argument values a caller passes, so list only entries safe for any argument. `eval`/`evalAction` run arbitrary script and remain subject to the access checks.

`CUSTOMS` scopes access to this form, while `@@api` also exposes the action or property over the external HTTP API.

#### A closed form {#closed-form}

A call made after the form has been closed *rejects* with a `Form is closed` error — it never waits indefinitely — so an `await` on a closed form transfers control to the `catch` branch. The form counts as closed once the server has closed it.

A call made while the close is still being processed — the client has taken the form off the page as an action that may close it was clicked, and the server has not answered yet — is sent and runs after the close's request: if the server refuses the close, the form comes back with what the call did, so input a view commits as the form closes is not lost.

### Operations across containers {#across-containers}

What another container draws, or the platform, a view changes through the form's controller, `controller.form`, by names, as strings, checked when the call is made.

Each of its methods does what a view's member does — the same arguments after the names, the same checks and refusals, a refusal quoting the form's call (`controller.form.changeOrders('i'): order 0: unknown property 'x' of object group 'i'`) — to the form's state, whoever draws it:

- a container that draws the part shows the change before the call returns, as a call of its own member would;
- the platform's table, tree, toolbar or filter panel shows it as it shows the form's own edits.

A call made in a [batch](#batch) goes with it; one that asks the server is refused there, as a member's is. Each returns what its member returns, but `getStatistics`: its `mostFrequent`, `min` and `max` are as the [form's state](#state) gives a value — a date as its ISO string, not a `Date`.

| method | does what this member does | named by |
| --- | --- | --- |
| `changeObject(group, row[, {selection}])` | `<group>.change(row[, {selection}])` | a group's SID |
| `changeColumn(group, column[, {selection}])` / `selectAll(group)` | `<group>.properties.change(column[, {selection}])` / `<group>.selectAll()` — the [selection](React_trees_sortings_selection.md#selection) of the rows another container draws, or of the platform's table | the SID of a list group not in a tree |
| `copy(group)` / `paste(group, text)` | `<group>.copy()` / `<group>.paste(text)` — the [clipboard](React_trees_sortings_selection.md#clipboard) of the rows another container draws, or of the platform's table | the SID of a list group not in a tree |
| `expand(group, row)` / `collapse(group, row)` / `expandAll(group)` / `collapseAll(group)` | `<group>.expand(row)` / `.collapse(row)` / `.expandAll()` / `.collapseAll()` | the SID of a group of a tree |
| `expandCurrent(tree)` / `expandTree(tree)` | `<tree>.expandCurrent()` / its toolbar's `expandTree()` | a tree's name |
| `changeOrders(table, order)` / `changeOrders(table, orders)` | `<table>.orders.change(…)` | a list group's SID, or a tree's name |
| `changeFilters(table, condition)` / `changeFilters(table, conditions)` | `<table>.filters.change(…)` ([user filters](React_filters_and_toolbar.md#filters)) | a list group's SID, or a tree's name |
| `changeFilter(property, value[, options])` | `<group>.filter.<property>.change(value[, options])` — the condition of the property's [filter](React_filters_and_toolbar.md#property-filters) | `'<group>.<property>'` |
| `addFilter(table)` / `applyFilters(table)` / `resetFilters(table)` | the [filter controls](React_filters_and_toolbar.md#filter-controls)' `addFilter()` / `applyFilters()` / `resetFilters()` | a list group's SID, or a tree's name |
| `changeFilterControlsVisible(table, shown)` | the [toolbar](React_filters_and_toolbar.md#toolbar)'s `filterControlsVisible.change(shown)` | a list group's SID, or a tree's name |
| `changeFilterGroup(filterGroup, index)` | `<group>.<filterGroup>.change(index)` | the filter group's name |
| `changeViewFilters(group, conditions)` | `<group>.viewFilters.change(conditions)` — the [view filters](React_filters_and_toolbar.md#view-filters) of the rows another container draws; refused where the platform draws them | the SID of a list group not in a tree |
| `getStatistics(group, type[, property])` | `<group>.getStatistics(type[, property])` — a `Promise` | a list group's SID |
| `changeManual(group, on)` / `update(group)` / `changeListView(group, name)` | `<group>.manual.change(on)` / `.update()` / `.listView.change(name)` | a list group's SID |
| `export(table)` | `<table>.export()` | a list group's SID, or a tree's name |
| `changeProperty(property[, row][, value])` | the [classic `changeProperty`](Render_functions.md#controller-methods), its arguments read the same way: the value set, or the change event run, on the current object or on the row given | `'<group>.<property>'`, a property of the empty group by its name |
| `getValues(property, value[, {row, mode, count}])` | `<group>.<property>.getValues(value[, options])`, the [suggestion list](#looking-up-values) — a `Promise`; the row a data row, its `objects` handle or its key, none for the current object, and none for a property of the empty group, which has no rows; a property the form hides is asked all the same, as `changeProperty` changes it | the same |

`changeFilter` is refused if the design removes the property's `FILTER` component or a container holding it. `changeFilters` can still state a condition on that property.

A row is named by what a view has of it: a data row, or its `objects` handle — of a row of its own data, or of a lookup's result (`getValues` in the `objects` mode) —, or by its key, as the [form's state](#state) gives it, which names the row of that key among the rows the form has of the group, whoever draws them; a key that names none of them is refused. In `changeProperty(property, x)` a key alone is the row of an action and the value of a property: name the row of a property's value before the value, `changeProperty(property, row, value)`. Given three arguments, `changeProperty` takes the second for the row whatever the third is — none runs the change event in that row.

A group of a tree has no sortings, user filters or toolbar of its own: they are the tree's, named by the tree's name, each property in its sortings and conditions as `<group>.<property>`.

The filter controls' commands go to the table's filter input, whoever draws the conditions and wherever the controls are, if anywhere; where the platform makes none — it draws the conditions, and its toolbar turns its filters off —, the apply and the reset go to the table's user filters themselves, and the add, with no row to add to, is refused. `changeFilterControlsVisible` works where the toolbar's button shows and hides the platform's controls.

A current object chosen where the platform draws the rows is the form's current one at once — what the form is asked next is asked of that row —, and the platform's table moves to it with the server's answer.

```js
// a side panel sorting, filtering and choosing in the rows another container draws
controller.form.changeOrders('i', {property: 'price', desc: true});
controller.form.changeFilter('i.price', 100, {compare: '>='});
controller.form.changeFilterGroup('stock', 0);
controller.form.changeObject('i', found.objects);   // a row found by a lookup
```

### The form, its tabs and containers {#form-tabs}

What the user does with the form itself, and with the tabs and the collapsible containers the platform draws, a view does through the form's controller: no view's data has them, so no member stands for them. Each call does what the user's click does:

| method | does what this click does | named by |
| --- | --- | --- |
| `activate()` | on the form's tab: the form becomes the current one | — |
| `close()` | on the close button of the form's tab | — |
| `activateTab(tab)` | on the tab's header: the tab is selected, [`ACTIVE TAB`](ACTIVE_operator.md) changes, the form's [`ON TAB`](Event_block.md) runs, and the tab's data is read — all but the changes the server defers for a group while its update is manual, which its [`update`](#across-containers) retrieves | the tab's name in the design, as the page shows it in the `lsfusion-tab` attribute of the header; of a property or a table a tabbed container has as a tab of its own, `PROPERTY(name)` or `GRID(group)`, as the page shows it in the `lsfusion-container` attribute of the property, of the table |
| `collapseContainer(container)` / `expandContainer(container)` | on the container's caption — on a popup container's button —: the container is collapsed or expanded — the popup closed or opened —, and the form's [`ON COLLAPSE` or `ON EXPAND`](Event_block.md) runs | the container's name in the design, as the page shows it in the `lsfusion-container` attribute |

`activate` and `close` act on a form docked into a [forms window](React_windows.md#forms-window), and throw for any other form — a floating one, a popup, a form in a container of another. `activate` throws if the form has not become the current one: its window is not shown, a form opened from it blocks it, or a modal window is open. `close` commits an edit under way in the form first, and throws for a form blocked by a form opened from it. Closing is a request: a form with unsaved changes asks the user first, and stays open if the answer is no. `activate` returns nothing. `close` returns a `Promise`, resolved when the server has answered the close or, if the user answers no, at the answer.

`activateTab` selects only a tab shown in its tabbed container, and throws for one the container does not show — hidden by `SHOWIF`, or with nothing in it shown —, as the [form's state](#state) says of it. It selects the tab in that container only: a tab inside another tab that is not selected is selected there and shown once the outer tab is selected, by a call of its own. `collapseContainer` and `expandContainer` take a container whose caption collapses it, or a popup container, which they close and open, and throw for any other. `expandContainer` opens only a popup container whose button is shown, as `activateTab` selects only a tab that is.

Their `Promise` is resolved when the server has answered the request the call sent. When nothing changes — the tab is already selected, the container is already collapsed or expanded —, nothing is sent, and outside a batch the `Promise` is resolved at once, whatever earlier request is still under way.

A tab or a container a React view draws or places has no tab and no collapse of the platform's: the view shows it or not, so these methods throw for it, as [`ACTIVATE TAB`, `COLLAPSE CONTAINER` and `EXPAND CONTAINER`](React_form_behavior.md#hidden-view) are an error there. A view that has to be told which of its tabs to show reads that from a property of the form.

`activateTab`, `collapseContainer` and `expandContainer` go with a [batch](#batch-request). `activate` and `close` are [refused in it](#batch-calls).

```js
await controller.form.activateTab('linesTab');   // the tab's data is read once this resolves, except the changes a manual update defers
controller.form.expandContainer('stock');
controller.form.batch(() => {                     // one request, the tab selected first
    controller.form.activateTab('paymentsTab');
    controller.form.changeProperty('paid', true);   // a property on that tab
});
```

### Value lookup {#looking-up-values}

`getValues` asks the server for a capped suggestion list for a property — a suggestion list, not a full `SELECT DISTINCT` — and returns the `Promise` of the answer, `{ data: [ { displayString, rawString, objects }, ... ] }` — an item of the `'objects'` mode has its row's `key` and `objectValues` too.

A query too short for the server to search rejects it with the message the platform's editor shows then — "String too short to search", in the user's language —, as `form.exec` and `form.eval` reject with the server's message. An answer the server gave before it was sure the form's unsaved changes do not affect it contains `more` too — the `Promise` of the final answer.

```js
controller.<group>.<property>.getValues(value[, {row, mode, count}]);
controller.form.getValues('<group>.<property>', value[, {row, mode, count}]);   // the same, by the property's name
```

- `value` — the typed query to match against, a string.
- `row` — an optional row that scopes the lookup to that row: the member of a list property takes a data row, a raw handle or the row's key; the form's controller a data row, its `objects` handle or its key, of the named group. Omit it for the current object; a property of the empty group takes none. The form's controller asks for a property the form hides too, as `changeProperty` changes it, where a member refuses while its property is hidden.
- `mode` — one of:

  | `mode` | result | `item.objects` | `item.key` |
  | --- | --- | --- | --- |
  | `'objects'` (default) | the matching `OBJECTS` for the property — an object picker | a raw `objects` handle for that object | the key of its row (below) |
  | `'values'` | the distinct values of the property | `null` (use `displayString` / `rawString`) | none |
  | `'change'` | the property's edit-time suggestions | depends on the property | none |

  `'change'` reflects how the property is *edited* — a custom `INPUT` list, a `notNull` constraint, or a custom change action — rather than the distinct values already present. For a property that cannot be changed in this context (for example, a read-only property, or a calculated property without a change action) there are no such suggestions, and the `Promise` is rejected, whereas `'values'` still returns its distinct values.

- `count` — raises the number of items requested, for paging.

A query that is not a string, an option the call does not know, or one whose value is none of the above throws at the call.

The server looks a form's values up one lookup at a time: one it is still running when a later one comes is cancelled, its `Promise` rejected with an `Error` whose `cancelled` is `true`. An answer can still come after a later lookup's, so a view that looks values up as the user types checks that an answer is for the query it shows.

Pass `item.objects` from an `'objects'` result straight back as a row, to act on the picked object: to the group's `.change`, to make it the current object, or as the `row` of a list property's `.change(value, row)` or `.exec(row)`. It is never a value: a handle passed as an FK value is refused (see [Value formats](#value-formats)), and an FK is set by the object's id.

`item.key` is the key of that row, as the [form's state](#state) gives it, and names the row as a key does: the form's controller takes it among the rows the form has of the group, a member among the rows its view draws — a lookup finds rows the client may not have. In a group of a tree below its first it has the group's own objects only, while a row of the tree is keyed by the objects of the tree's groups above it too, so it does not name its row. Of a single-object group of a custom class it is the object's id, which a property whose change takes that object — an FK — is given as its value. `item.objectValues` are the values of the row's objects by their names, as a row has them ([Row identity](#row-identity-contract)): of any group, the id of an object of a custom class. Passed on as JSON, which keeps no handle, the answer names the row by the key and its objects by their values.

### The form's state {#state}

`form.state([filter])` reads what the form has now — its groups, their rows and properties, its sortings and filters — as plain data, whoever draws the form: React views, the platform, or both. It is what a [React view](React_projection.md) is given of the parts it draws, for the whole form and as JSON: a script, or an AI agent of the browser, reads it instead of the page, and acts through the form's controller by the same names. Its tabs and the containers that collapse are in it too, by the names [`activateTab`, `collapseContainer` and `expandContainer`](#form-tabs) take.

```js
controller.form.state();
// {
//   name: 'Sales.invoice', label: '', window: 'System.forms', caption: 'Invoice', current: true,
//   properties: {
//     total: { value: 120, readOnly: true, caption: 'Total', type: 'number', askConfirm: false },
//     note: { value: 'Call back', pending: true, caption: 'Note', type: 'string', askConfirm: false, component: 'details' }
//   },
//   components: { main: { caption: 'Main', active: true }, lines: { caption: 'Lines', active: false }, details: { caption: 'Details', collapsed: false, parent: 'lines' } },
//   groups: {
//     l: {
//       properties: { name: { caption: 'Item', type: 'string', askConfirm: false, noSort: false, notNull: true }, ... },
//       current: { key: 17, objectValues: { l: 17 }, current: true, cells: { name: { value: 'Milk', readOnly: true }, ... } },
//       rowCount: 3,
//       rows: [{ key: 17, objectValues: { l: 17 }, current: true, cells: { ... } }, { key: 18, objectValues: { l: 18 }, cells: { ... } }, ...],
//       orders: [],
//       filters: [{ property: 'quantity', compare: '>', value: 1, negation: false, or: false }],
//       ...
//     }
//   },
//   trees: {}
// }
```

| Field | What it holds |
| --- | --- |
| `name`, `label`, `window` | The form's address, as a call of the page's tool names a form: its name, the label it was opened with — `''` for none —, and the `FORMS` window it is docked into, where it is |
| `caption` | Its caption |
| `current`, `blocked` | Whether it is the form the user is in — none under a modal popup —, and whether a docked modal form opened from it masks it, which `close` is refused by; each there only when it is so |
| `debugInfo` | What the form's detailed tooltip shows: `canonicalName`, its name, and `declaration`, where the form is declared, as a property's `debugInfo` gives it — its `FORM` statement; of a form a metacode makes, the one the metacode generates, by the [`@` statement](commat_statement.md) that uses it. A form declared in a [customization code](../paradigm/System_SystemEvents.md), which the database stores, has no `path` there, and a form opened with its own customization code neither: what opens is a copy that code declares. A form the platform makes has no `declaration` |
| `properties` | The properties of the empty group, by name: each its `value` and its attributes |
| `filterGroups` | The filter groups of the form level — of filters on no object —, as a group's |
| `components` | The [tabs and the containers that collapse](#form-tabs) the form's calls take, by their names in the design — none a `CUSTOM REACT` component draws or places —, a container its `caption` and its `image`, an HTML string, where it has them, as a React view is given a [component](React_projection.md#option-locations): a tab's `active`, whether its tabbed container shows it selected, and `hidden` while the container does not show it, which `activateTab` refuses; a collapsible container's `collapsed` — a popup container's while it is closed —; and `parent`, the nearest entry of `components` it is in, none at the top. A container also has `debugInfo`, what its detailed tooltip shows: `declaration`, where the design creates it — its `NEW` statement —, as a property's `debugInfo` gives one, and no `canonicalName`: its name is its key here. A property or a table a tabbed container has as a tab of its own is in it too, by `PROPERTY(name)` or `GRID(group)`, with its `active`, `hidden` and `parent` alone: a property's caption and where it is declared are in the property's entry |
| `groups` | Each object group, by its name |
| `trees` | Each tree, by its name: `groups`, the names of its groups, top down, and the tree's `orders`, `filters`, `filterProperties`, `filtersManual` and `filtersPending` |

A group has:

| Field | What it holds |
| --- | --- |
| `properties` | Its properties, by name, in the form's order: of a property shown in its rows, the attributes of the column and the property's own `readOnly` or `disabled`, which a cell has where its `READONLYIF` says nothing; of a panel property, its `value` for the current object and its attributes |
| `rows` | Its rows, in the order the form shows them, each `{key, objectValues, cells}`: `key`, which a method takes as the row; `objectValues`, the values of its objects by their names — of an object of a custom class its id —, which a server call takes for a parameter of the object ([parameters](#parameters)) — a row of a tree's lower group has the objects of the groups above it too —; `cells`, a cell of each property shown in the rows — its `value` and the attributes of the cell —; the row's own `background`, `foreground` and `selected`. A row of a tree also has `parent`, `{group, key, objectValues}` of the row it hangs under, `null` at the top, and `hasChildren` and `expanded` |
| `current` | The current row, the object a row is, wherever it is among the rows; `null` while there is none. The current row has `current: true`. Of a group in `PANEL` view, which shows its current object alone and has no rows, that object: `{key, objectValues}`, as a row has them |
| `rowCount` | How many rows the client has — not how many the filters leave, which [`getStatistics`](#across-containers) with `'count'` asks the server |
| `orders`, `filters` | Its sortings and its user filters, as `changeOrders` and `changeFilters` take them back; a group of a tree has none, the tree has them |
| `filterProperties` | What a condition can be on, as a React view is given it ([properties a condition can be on](React_filters_and_toolbar.md#filter-properties)): each property's `property`, `caption`, the `type` of a condition's value, `compares` and `defaultCompare`; a group of a tree has none, the tree has them |
| `filtersManual`, `filtersPending` | Whether the conditions wait for `applyFilters` — the manual apply mode —, and whether any does; a group of a tree has none, the tree has them |
| `filter` | The `FILTER` of each of its properties that has one, by the property's name, which `changeFilter` takes: as a React view is given it ([property filters](React_filters_and_toolbar.md#property-filters)) — `active`, whether it has a condition, its `compare`, `negation` and `or`, kept with none too, its `value`, `null` with none, the property's `caption` and the `type` of the condition's value |
| `filterGroups` | Each filter group, by its name: `value`, the index of the filter selected, `null` for none; `filters`, their captions; `canClear` |
| `manual`, `updatePending`, `listView`, `listViews` | Whether its update is manual; whether the server holds back its rows — while its update is manual or all the places on the form that need them are hidden — or anything else its manual update alone holds back; the view its rows are shown as and the views they can be shown as — none where a React view draws the rows; a group of a tree has none of them |
| `tree` | Of a group of a tree, the tree's name, which `changeOrders`, `changeFilters` and the tree's own methods take |

A group in `PANEL` view has only `properties`, `filterGroups` and `current`.

The attributes are those of a React view's [entries](React_projection.md#option-list), each there only while it has a value, and there is no `loading`: the `Promise` of a call is settled once its answer is in, and the state read then has it. The entry of an action also says `action: true`, and has no `value`: a `changeProperty` with none runs it. `changeType` is the kind of the value a change of the property takes, as `changeProperty` reads it, where it is not `type`: of a property shown by one value and changed by another — the name of an object, changed by its id —, or of an action that asks for a value. A [selection](React_projection.md#select) has none: its change takes one of its options, as its value shows them. `hidden` says the form hides the property by its `SHOWIF`, which takes its `value` away; in the platform's grid a column the user hid in the grid's settings is `hidden` too. A property in a tab that is not selected, or in a collapsed container, is not hidden, but the server does not read it: its `value` is the one the client has — the last one read, with a change made since —, and `pending` says that the server holds its values back — until what draws it is shown, or, where a group's manual update holds them, until the group is updated ([hidden components](../paradigm/Form_design.md#hidden)). `component` says where the property is: the entry of `components` it is — a property that is a tab of its own — or else the nearest it is in — a column's, its table's —, none where it is in none; and each entry of `components` has its `parent`, the nearest it is in. What hides the property is from that entry up: a tab whose `active` is `false`, a container whose `collapsed` is `true` — `activateTab` and `expandContainer` show them, the outer first, one call after another, the state read again after each, and the server then reads what it holds back, except what a group's manual update holds; a tab `hidden` there cannot be shown. A container with no name, or not the first of its name, is no entry, and what it hides the state does not say. The server holds back the same way a property where a `CUSTOM REACT` component reports it does not show the property itself or a component the property is in; what such a component hides, `components` does not give. A group's `updatePending` says that the server holds back its rows — its `rows`, `current` and `rowCount`, which no `pending` says — while its update is manual or all the places on the form that need them are hidden ([hidden components](../paradigm/Form_design.md#hidden)), an `update` bringing them only while one of those places is shown; or anything else its manual update alone holds back, the values and the attributes of the properties shown in its rows among them. Only a property's `pending` says that the server holds its values back while the user does not see it.

The entry of a property also has `debugInfo`, what the property's detailed tooltip shows — whether the user's roles show it to the user ([`showDetailedInfo`](../paradigm/System_Security.md#formSettings)) or not —, each field where it has one: `canonicalName`, its [canonical name](IDs.md); `objects`, the captions of the objects it is of; `declaration`, where it is declared — `module`; `path`, the classpath path of the file of the module, starting with `/`, by which the [File API](../paradigm/Access_from_an_external_system.md#files) and the [MCP server](../paradigm/MCP_server.md)'s `lsfusion_files_read` read the file, none of a module no file has; `line` and `column`, from 1; and `metacode: true` inside a metacode the file does not have expanded: the file has the [`@` statement](commat_statement.md), and the line counts the code the metacodes generate as if the file had it —; `sid`, its name on the form; and `formDeclaration`, where the form declares it, as `declaration` with no `module`. That of a property, not an action, also has its `table` and its signature — `class`, the caption of the class of its value, and `params`, those of the classes of its parameters, `null` for a parameter of none —; that of either has `script`, the text of the statement that declares it, its first 10000 characters.

A value is in the format the form's controller takes back ([value formats](#value-formats)): as a React view is given it, but a date as its ISO string, and a time or a date and time with its seconds and milliseconds, in the time zone the form shows it in, and a `ZDATETIME` as its moment in UTC (`'2026-11-15T07:30:15.250Z'`) — as the server writes them in integration. A file is the link to download it — `true` of a file the platform draws, which is all the client has of it —, and an image its address. `type` names the kind of a value given as a string of a format of its own — `date`, `time`, `datetime`, `zdatetime`, `interval`, `color` ([value formats](#value-formats)) —, so a value can be written into an empty cell too.

Each call builds a new object, which does not change as the form does. A read changes nothing and asks the server nothing: a closed form refuses it, a [batch](#batch) does not — in one it shows what the calls before it changed.

The filter narrows the state, which is the same otherwise:

- `groups` — the names of the groups it includes; without it, every group;
- `offset`, `count` — the window of their rows: `count` rows from `offset`; `count: 0` gives none, and `current` all the same.

```js
controller.form.state({ count: 0 });                              // every group, no rows: what the screen shows
controller.form.state({ groups: ['l'], offset: 50, count: 50 });  // the second page of the rows of l
```

A field the filter does not know, a group the form does not have and a window that is not a whole number are refused.

What the state gives a call takes back as it is, but for three things it refuses as it refuses them anyway: a sorting on a property a user may not sort by (`noSort`), a condition on a file property with its value — the link is not the file —, and a pick of a selection drawn in the rows of a table the platform draws, whose options only the table's own cells have.

What the form's controller cannot name is not in the state: a property with no name of its own in its group — one drawn twice under one name, one with `NOEXTID` — and a property grouped in columns. A sorting or a condition on such a property is not in `orders` or `filters` either, so `changeOrders` given the array back drops such a sorting, and `changeFilters` such a condition on a property drawn twice under one name.

### Batch {#batch}

`batch(fn)` runs `fn`, and sends the changes the members make in it together, when `fn` returns. A call in a batch is made when it is made, as outside one — read, checked and shown at once, so it reads the state the calls before it left: two sortings stated one at a time, or two toggles of one node, go on from each other.

#### The batch's request {#batch-request}

Only the requests wait: when `fn` returns, the members' changes and action runs all go in ONE request:

- property values;
- a group's current object and its selected rows and columns, its sortings, its user filters and view filters, its update mode and the view its rows are shown as, the filters selected in its filter groups;
- a tree's nodes;
- a tab selected, a container collapsed or expanded — by the form's controller's [`activateTab`, `collapseContainer` and `expandContainer`](#form-tabs);
- an action run with `exec()` — it runs as part of that request, which, like a property change, does not hold up the user.

The server makes them in the order the calls were made, whatever their kind, and answers once, reading the form again once for all of them.

A change of the user filters that the [manual apply mode](React_filters_and_toolbar.md#filter-controls) holds back waits for the apply, a batch's too.

Before `fn` runs, the form sends, in a request of its own, the row a user moved to in a table or a tree the platform draws, which the form sends a moment later otherwise — of every group of the form, so that it is sent whether the batch's request fails or not.

#### Calls inside `fn` {#batch-calls}

Inside `fn`, call members and the form's controller's methods only: moving the focus, changing the DOM or dispatching events to the platform's components there makes the platform send requests of its own — an editor losing the focus saves its value —, which a batch is not made for.

A batch includes changes only. Inside `fn`, these are refused:

- `getValues` and a server call of the form's controller (`form.exec`, `form.eval`, `form.evalAction`, `form.change`), their promise rejected;
- a toolbar's calls that ask the server — `getStatistics`, `export` — a tree's too — and a group's `copy` and `paste`, their `Promise` rejected with the reason;
- the form's controller's methods that stand for them;
- the form's controller's [`activate` and `close`](#form-tabs), which throw.

Make them before the batch or after it.

`filterControlsVisible.change` shows or hides the controls at once. The [filter controls](React_filters_and_toolbar.md#filter-controls)' `addFilter`, `applyFilters` and `resetFilters` go with the batch, as `filters.change` does. The editor of a condition `filterControlsVisible.change` starts on the platform's empty panel, or `addFilter` on its panel, opens, and takes the focus, once the batch is sent.

A tree's `expandCurrent` — and over the platform's tree its toolbar's `expandTree` — open its nodes, going with the batch as `expandAll` does: the row a `change(row)` made current earlier in the batch is the node `expandCurrent` opens.

`props.data` does not change inside `fn`: what the batch changes shows when it ends.

#### Exceptions and nested batches {#batch-throws}

A mistake in the arguments throws where it is made, in a batch and on a closed form too, and a throw inside `fn` — a refused call or the view's own — ends the batch: what was made before the throw is sent, as it would have gone outside a batch, and the throw reaches the view.

`fn` is run at once: a function returning a Promise — an `async` one, whose calls after an `await` would come when the batch is over — is refused, what it made before the `await` sent; await first, then begin the batch. The batch's own `Promise`, which a call made in `fn` returns, is not refused, so `fn` can be written as that call: `controller.batch(() => controller.o.note.change('checked'))`.

A batch is the form's, whichever controller begins it — a React view's `batch`, the form's `form.batch`, a classic view's: a batch begun inside another is a part of it, sent when the outer one ends — what it made before a throw too —, and a member of another view, or a method of the form's controller, called in `fn` goes with it.

#### An error while running the batch {#batch-failed-changes}

A batch is no transaction either: its changes are made in the form's session, as a user's edits are, and on the server one after another — a change that fails stops the rest, those made before it staying in the session; they reach the database when the session is applied.

When a change fails, the property values the batch changed are shown as they were before the batch, and those the server made before the failing change come with its next answer.

The rest of what the batch changed stays as the batch showed it, whether the server made it or not:

- a group's current object, its current column and selected columns, its sortings, user filters and view filters, its update mode and the view its rows are shown as, the filters selected in its filter groups;
- the nodes of a tree it opened or closed;
- the tab it selected, the containers it collapsed or expanded.

The server sends these only when it changes them itself, so after a failure set them again where it matters — the user filters as another list than the batch's, the update mode, the view and a tab by way of another one, a container by way of the opposite state: what the batch set is taken for what was sent, and is not sent again.

#### The batch's `Promise` {#batch-promise}

`batch(fn)` returns the `Promise` of its one request, and a mutating member's call made in `fn` returns that same `Promise`, so a failure rejects one `Promise`, not one per call. A batch that makes no request resolves at once. On a closed form it is rejected with `Form is closed`, and `fn` is not run.

`batch(fn)` sends several changes together. Each is a member's own call, as it is outside a batch:

```js
await controller.batch(() => {
    controller.o.note.change('checked');
    controller.o.qty.change(5, row);
});   // the Promise of the one request: both changes made and answered
```

### Value formats {#value-formats}

A property's `.change` behaves the same way in a batch and out of one, and the format depends on what is set as the value:

| value | how it is passed |
| --- | --- |
| a primitive | directly: a number for numeric types — or its string (`'21'`), an empty string clearing the value; a fraction is taken as the class holds a number, `1.25` for an `INTEGER` as `1` —, a string, a JS `Date` or the string a date input of the class has for its value (`'2026-11-15'`, `'10:30'`, `'2026-11-15T10:30'`), or that string with its seconds and milliseconds (`'10:30:15.250'`, `'2026-11-15T10:30:15.250'`) — a `ZDATETIME`'s as its moment, with an offset of at most 18 hours (`'2026-11-15T07:30:15.250Z'`, `'2026-11-15T10:30:15.250+03:00'`) —, for `DATE` / `TIME` / `DATETIME` / `ZDATETIME`, a boolean — or its string, `'true'` or `'false'` in any case, or a number, `0` for `false` —, `null` to clear |
| an interval, a `COLOR` | in the same string format [received by the view](React_projection.md#values): `<from>.<to>` with the bounds in milliseconds, `#rrggbb`. A value of any other shape is refused |
| `JSON` | a JS object or array, serialized as JSON |
| an object (FK value) | the target object's id — `row.objectValues.<object>` of its row, or an id-valued property on the form (e.g. `LONG(obj)`) — not a handle |

A value received by a view can be passed back to a member's `change` or as a condition's `value` without conversion, except for a file: a download link is not the file. A date or time string has no time zone, but a `ZDATETIME`'s offset, and must use a format of its class, as in the table. Any other string is refused, and so is a day its month does not have. A value of another kind is refused for a number or a logical as well: `true`, `[1]` or `'many'` for a number, `'yes'`, `[]` or an object for a logical.

:::info
Passing a handle (`otherRow.objects`) as an FK value is refused: it is not a number. A handle is only for the row argument of a member's call and for `<group>.change`. To set an FK, pass the target object's id.
:::

The format is the same in the read direction: an object property's value arrives in the data row as this same numeric id, so it can be compared with the target row's `row.objectValues.<object>` or passed back as an FK value without conversion.

```js
// move an object to another parent and edit a primitive together:
// the FK value is the target object's id (the target row's objectValues, by its object's name), the primitive value
// is passed directly
controller.batch(() => {
    controller.i.parent.change(targetColumn.objectValues.column, item);
    controller.i.value.change(5, item);
});
```

### Editing declaration {#editing}

While a form is editing, a binding whose `editing` scope is the default does not fire for an event that came from inside the element being edited: `ENTER` does not move the focus to the next component, `ESCAPE` does not close a modal window, and a shortcut bound with [`CHANGEKEY`](Property_options.md) does not run. A binding declared with `editing=all` fires regardless.

The form tracks the editors it created itself. It does not track a field a view drew for itself, so the view declares it, on the form's controller:

- `startEditing(element)` — from now on the user is editing in `element`;
- `stopEditing(element)` — the user is no longer editing in `element`, and the declaration is cleared only when `element` is the declared one;
- `isEditing(element)` — whether `element` is the declared one.

There is one declaration per form: declaring another element replaces the previous one. While the form's own editor is open it takes precedence over the declaration, which is read again once that editing ends.

While the declaration stands, the bindings above do not fire for events from `element` or from anything inside it. A view that declares nothing keeps the behaviour it had before: `ENTER` moves the focus to the next component and `ESCAPE` closes the window, from a field the view drew as from anywhere else.

A property's own editor starts editing on the first character typed, not on focus.

Declaring on a containing element applies to every field inside it — including a nested [child the platform draws](React_platform_components.md#placing) and the editor the platform renders there. Declare on a narrower element when that is not wanted.

Removing the declaration is the view's to do, and not only on blur: clear it when the element is removed or the view unmounts. A declaration left in effect keeps those bindings from firing for events inside that element for as long as the form is open.

The declaration does not start property editing: there is no value to commit or to cancel, and `ENTER` saves nothing. To edit a *property* from the view, place the property with [`<Platform name/>`](React_platform_components.md#placing) — the platform renders its own editor there, and nothing is declared.

A single key the view needs regardless of the editing state — a shortcut of its own — is a different matter: stop the event in the handler (`stopPropagation`), and the form does not receive it.

### The navigator controller {#navigator-controller}

An [`INTERNAL CLIENT`](INTERNAL_CLIENT_functions.md) action placed in [`NAVIGATOR`](NAVIGATOR_statement.md) receives a controller as well, but a navigator one: there is no form, so it has none of the form methods above.

The four server calls are `exec`, `eval`, `evalAction` and `change`, with [`mcp`](#mcp-calls) variants of the first three (`controller.mcp.eval(script, ...params)`). The calls run in the navigator's own session, a new one per call that is not applied automatically, so a standalone `change` made here is not kept. An action or script can apply its changes with `APPLY`. Each returns a `Promise`. The calls are let in as the [external API](../paradigm/Access_from_an_external_system.md) lets them, and an action or property marked `@@api` also for the UI's guest (anonymous access at [`enableUI`](../paradigm/Working_parameters.md) = 2). And it has `activate` and `state`:

- `activate(canonicalName[, event])` — does what clicking that navigator element does: selects the folder, or runs the action, opening its form the same optimistic way. `canonicalName` is the element's [canonical name](IDs.md). `event` is the event of the click, React's own or the browser's, and can be omitted when activating from code that has none.
- `state()` — what the navigator has open and shows, as plain data, as [a form's state](#state) is:
  - `forms` — every open form: its `name`, `label`, `window`, `caption`, `current` and `blocked`, as a form's state gives them. A form that has not arrived yet has the `caption` the request that opened it carried, its `name` where it opens in a `FORMS` window, and `loading: true`: it has no session to call yet;
  - `windows` — each navigator window that is given elements, by its name, as a [React view of the window](React_windows.md#navigator-window) is given them: `root`, the names of the elements at its top, and `byName`, each element by its name, which `activate` takes, with its `debugInfo` — `canonicalName` and `declaration`, where it is declared, as a form's state gives them; a React view's has none. In the mobile layout, where the navigator is a menu of all its elements, there are none;
  - `menu` — in the mobile layout only, the menu's elements, in the same shape: every element under the navigator's root, `root` its top ones. A folder opens in place there, so `activate` takes none.

The React components of a [navigator window](React_windows.md#navigator-window), the [forms window](React_windows.md#forms-window), the [log window](React_windows.md#log-window) and the [window layout](React_windows.md#window-layout) get all six methods and `mcp` directly on `props.controller`. The forms window and the log also keep their own window operations.

Activating an element that does not exist, one hidden by a `SHOWIF` — its own or that of a folder above it —, or a folder in the mobile layout, where the navigator is a menu of all its elements, throws. `activate` returns nothing and reports no completion, just as a click does not.

```js
window.openMonthlyReport = function (controller) {
    controller.activate('Reporting.monthly');
};
```

```lsf
openMonthlyReport 'Monthly report' () { INTERNAL CLIENT 'openMonthlyReport'; }

NAVIGATOR {
    NEW openMonthlyReport WINDOW system PARENT;
}
```

### Row identity {#row-identity-contract}

A method that targets a row accepts one of:

- a data row object the view received (from the React `props` / the classic `update` list);
- a spread or `Object.assign` clone of such a row — the enumerable `objects` handle is copied with it, so the clone resolves to the same object;
- a raw `objects` handle — `row.objects`, or `item.objects` from a `getValues` `'objects'` result;
- the **key** the projection gave the row — `row.key`, or a key out of `data.<group>.keys` / `byKey` —, or `item.key` of a `getValues` `'objects'` result.

A row is taken only where its group's rows are drawn, so there is always this view's `byKey` to look the key up in: it is looked up among the rows of the member's own group, and a key naming no row there fails with an error. This is what lets a view hand back what it was handed: `byKey` is a JS object, and `Object.keys()` on it yields strings, so a key obtained that way is a string regardless of the original type of `row.key`.

A classic view has no such index, so its `changeProperty` takes the row or its handle.

A row also has `objectValues`: the values of its objects, by their names — of an object of a custom class its id, of an object of a built-in class its value, as the row's other values are given —, the objects of the groups above it too in a tree's lower group. `row.objectValues.<object>` is what a server call takes for a parameter of the object and what an FK takes as its value — no separate property for the row's own id is needed. For a group of one object of a custom class, not a tree's lower one, the value of `row.key` numerically equals that object's id as well. `objectValues` is reserved for this, as `key` and `objects` are.

If an explicit row argument is none of these, the platform does not silently fall back to the current row: the call fails with an error naming what was expected rather than acting on another row.

Nor does it accept a row of a *different* group: `controller.<group>.change(row)` and a list property member's `change(value, row)` / `exec(row)` both require a row of the member's group and a row of another group contains only that group's objects, so the rest would be taken from the current ones and the call would act on a row of this group that was not specified.

Inside a tree a row of a group BELOW is not another group's row in this sense: its key is the whole path down to it, so it names one row of every group above it, and it is accepted there — exactly as `<group>.change` accepts it.

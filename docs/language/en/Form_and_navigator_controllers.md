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

<a className="lsdoc-anchor" id="property-names"/>

Properties and actions are addressed by their integration name — the name on the form (or the alias / `NEW` / `DELETE` integration name of a button). Unless an `EXTID` gives it one of its own, that name is the property's name on the form with everything from `(` cut off, so `f(a)` and `f(b)` drawn on one group are both `f`: an integration name is not, by itself, unique.

The view uses the integration name in `props.data`, controller members, user filters and sortings. The form operators [`FILTER` and `ORDER`](FILTER_ORDER_operators.md) and the `READ` that writes their state use the property's SID on the form in both directions. For example, the SID `sum(o)` corresponds to `sum` in the view unless `EXTID` specifies another name. Convert between the names in the lsFusion code that calls the operator.

Optional arguments are bracketed.

### Controllers by view type {#how-a-view-gets-its-controller}

| view | declared | JavaScript entry point | its controller is |
| --- | --- | --- | --- |
| [React view](React_views.md) | `DESIGN c { custom = 'Name'; }` | a component taking `props` (`data`, `controller`) | `props.controller` |
| [React component in CUSTOM](React_component_views.md#form-custom) | `OBJECTS g = Cls CUSTOM 'Name'` or `PROPERTIES p CUSTOM 'Name'` | a component registered with the kind `reactView`, taking `props` (`data`, `controller`) | `props.controller.form` |
| [Navigator window](React_windows.md#navigator-window) | `EXTEND WINDOW System.toolbar CUSTOM 'Name';` | a component taking `props` (`data`, `controller`) | `props.controller` — the [navigator controller](#navigator-controller) |
| [Forms window](React_windows.md#forms-window) | `EXTEND WINDOW System.forms CUSTOM 'Name';` | a component taking `props` (`data`, `controller`) | `props.controller` — the [navigator controller](#navigator-controller) and [forms window operations](React_windows.md#open-forms) |
| [Log window](React_windows.md#log-window) | `EXTEND WINDOW System.log CUSTOM 'Name';` | a component taking `props` (`data`, `controller`) | `props.controller` — the [navigator controller](#navigator-controller) and [log window operations](React_windows.md#log-window) |
| [Window layout](React_windows.md#window-layout) | `NAVIGATOR CUSTOM 'Name';` | a component taking `props` (`data`, `controller`) | `props.controller` — the [navigator controller](#navigator-controller) |
| [Classic CUSTOM object group](Render_functions.md#object-group) | `OBJECTS g = Cls CUSTOM 'name'` | `render` / `update` callbacks | `controller.form` |
| [Classic CUSTOM property cell](Render_functions.md#property) | `PROPERTIES p CUSTOM 'name'` | `render` / `update` callbacks | `controller.form` |

In a form's React view, requests through controller members or `controller.form` return `Promise`s. For [window operations](React_windows.md#forms-window-calls), [log pinning](React_windows.md#log-window) and [navigator activation](#navigator-controller), the controller reports no completion.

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
| [`form.mcp`](#mcp-calls) | Server calls in the MCP tool format | `exec`, `eval`, `evalAction` |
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
- [`mcp`](#mcp-calls) — the MCP variants of these three calls.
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

The call resolves with what the tool answers, in place of the result converted by the table: the object `{results, status, note?}`, where:

- `status` is the HTTP status the action set, `200` when it set none;
- `results` has an entry for each value the action returned — `{value}` with the value as its string, and `name` too in each entry of a result with additional parameters;
- `note`, where the parameters are fewer than the action's, names the action's parameters given no value, which are `NULL` — one given as `null` is given.

A file is the entry `{type: 'file', fileName, extension, mimeType, size}` — `fileName` is the file's name with its extension, the name of a file that has none of its own being `file` — with `text`, `base64` or `url`:

- `text` — the text of a text file;
- `base64` — the content of any other file under 64 KiB, in base64;
- `url` — the download URL of a bigger one.

The content is named as in a file given as a parameter, so an entry that contains it can be passed to the next call as it is.

A text file over 10 MiB is given without its text, with `truncated: true`; one call returns 30 MiB of content at most, past which a text is given the same way and any other file by its `url`.

#### Parameters {#parameters}

Parameters are passed as plain JS values (a number, string, boolean, `Date`, or an object/array for a `JSON` parameter) and bound positionally. The server reads a logical parameter by the [JSON import rules](../paradigm/Structured_view.md#json-values) and rejects an object or array for it.

A file is passed as the string of its text, or as an object: `{base64, fileName, extension}` for a file whose content is not a text, `{text, fileName, extension}` to give a text file a name or an extension; the name and the extension are optional.

An lsFusion object cannot be passed — its numeric id is passed instead. When an action parameter is typed by a class, the platform resolves the id to the object of that class — no manual lookup is needed. A row handle (`row.objects`) is not an object reference here: for a class-typed parameter the call fails, so pass the id.

Use [`row.objectValues.<object>`](#row-identity-contract) or an id-valued property on the form. In `PANEL`, `TOOLBAR` or `POPUP` view the [form's state](#state) gives the object's id in `current.objectValues.<object>`. A key from `data.<group>.byKey` or `data.<group>.keys` that represents the id can be passed as a string. The server reads strings for numeric parameters and object ids by the [JSON rules for numbers](../paradigm/Structured_view.md#json-values). A key for several objects is none of their ids.

An error — a missing action or property, a script error, or a runtime exception — rejects the promise with its message.

```js
const total = await controller.form.exec('recalc', orderId);
const doubled = await controller.form.eval('run(INTEGER a) { RETURN a * 2; }', 21); // 42
await controller.form.change('archived', orderId, true);
```

#### Sessions {#sessions}

In a form the calls run in the form's session, so a change is visible to the following calls and is committed when the form applies. In the navigator each call runs in its own session, so a change is discarded unless the script applies it with `APPLY`, and a read sees the committed database state. A standalone `change` in the navigator therefore does not persist.

#### Access checks {#access}

The [external HTTP API](../paradigm/Access_from_an_external_system.md) access checks apply to server calls. With the default `enableAPI = 0`, a call requires [`@@api`](Action_options.md) on the target action or property, which the user's roles must not forbid, or permission to run code in the interpreter. On a form opened in the [read-only](../paradigm/In_an_interactive_view_SHOW_DIALOG.md#extra) mode changes are forbidden, unless a role of the user explicitly permits them: the permission to run code in the interpreter does not count, and `@@api` opens neither an action that changes data nor a property that is not local, unless it is annotated `@@nopolicy` too. A user who can open the form may also call the actions and properties listed in its [`CUSTOMS` block](FORM_statement.md#customs) through that form's controller.

```lsf
FORM order 'Order'
    OBJECTS o = Order
    PROPERTIES(o) number, note
    CUSTOMS round, format = formatSum, taxRate
;
```

Now `controller.form.exec("round", 3.14159)`, `controller.form.exec("format", 1990, "USD")` and `controller.form.change("taxRate", 0.2)` work on this form without `@@api` or `enableAPI` (a React view calls the same on `props.controller.form`).

`exec` requires an action entry and `change` a property entry. Both take [positional parameters](#parameters).

The clause changes which calls are allowed, not how parameters are bound, and does not restrict the argument values a caller passes, so list only entries safe for any argument. `eval`/`evalAction` run arbitrary script and remain subject to the access checks.

`CUSTOMS` scopes access to this form, while `@@api` opens the action or property to every controller, and the action to the external HTTP API as well.

#### A closed form {#closed-form}

A call made after the form has been closed *rejects* with a `Form is closed` error — it never waits indefinitely — so an `await` on a closed form transfers control to the `catch` branch. The form counts as closed once the server has closed it.

A call made while the close is still being processed — the client has taken the form off the page as an action that may close it was clicked, and the server has not answered yet — is sent and runs after the close's request: if the server refuses the close, the form comes back with what the call did, so input a view commits as the form closes is not lost.

### Operations across containers {#across-containers}

To change what another container or the platform draws outside the view's [projection](React_projection.md#container-projection), use the form controller, `controller.form`. It checks the names passed as strings at the time of the call.

Where a method corresponds to a view's member, it does what that member does — the same arguments after the names, the same checks and refusals, a refusal quoting the form's call (`controller.form.changeOrders('i'): order 0: unknown property 'x' of object group 'i'`) — to the form's state, whoever draws it:

- a container that draws the part shows the change before the call returns, as a call of its own member would;
- the platform's table, tree, toolbar or filter panel shows it as it shows the form's own edits.

A call made in a [batch](#batch) goes with it; one that asks the server is refused there, as a member's is. A method with a corresponding member returns what that member returns, except for `getStatistics`: its `mostFrequent`, `min` and `max` are as the [form's state](#state) gives a value — a date as its ISO string, not a `Date`.

| method | corresponding member or effect | named by |
| --- | --- | --- |
| `changeObject(group, row[, {selection}])` | `<group>.change(row[, {selection}])` | a group's SID |
| `changeColumn(group, column[, {selection}])` / `selectAll(group)` | `<group>.properties.change(column[, {selection}])` / `<group>.selectAll()` — the [selection](React_trees_sortings_selection.md#selection) of the rows another container draws, or of the platform's table | the SID of a list group not in a tree |
| `copy(group)` / `paste(group, text)` | `<group>.copy()` / `<group>.paste(text)` — the [clipboard](React_trees_sortings_selection.md#clipboard) of the rows another container draws, or of the platform's table | the SID of a list group not in a tree |
| `expand(group, row)` / `collapse(group, row)` / `expandAll(group)` / `collapseAll(group)` | `<group>.expand(row)` / `.collapse(row)` / `.expandAll()` / `.collapseAll()` | the SID of a group of a tree |
| `expandCurrent(tree)` / `expandTree(tree)` | `<tree>.expandCurrent()` / its toolbar's `expandTree()` | a tree's name |
| `changeOrders(table, order)` / `changeOrders(table, orders)` | [`<table>.orders.change(…)`](React_trees_sortings_selection.md#orders-change) — an array replaces only the sortings the view can list, in priority order within each group | a list group's SID, or a tree's name |
| `resetOrders(table)` | remove all user sortings, including those the view cannot list. Returns the request's `Promise` | a list group's SID, or a tree's name |
| `changeFilters(table, condition)` / `changeFilters(table, conditions)` | `<table>.filters.change(…)` ([user filters](React_filters_and_toolbar.md#filters)) | a list group's SID, or a tree's name |
| `changeFilter(property, value[, options])` | `<group>.filter.<property>.change(value[, options])` — the condition of the property's [filter](React_filters_and_toolbar.md#property-filters) | `'<group>.<property>'`, or `'<property>'` where one group alone has it |
| `addFilter(table)` / `applyFilters(table)` / `resetFilters(table)` | the [filter controls](React_filters_and_toolbar.md#filter-controls)' `addFilter()` / `applyFilters()` / `resetFilters()` | a list group's SID, or a tree's name |
| `changeFilterControlsVisible(table, shown)` | the [toolbar](React_filters_and_toolbar.md#toolbar)'s `filterControlsVisible.change(shown)` | a list group's SID, or a tree's name |
| `changeFilterGroup(filterGroup, index)` | `<group>.<filterGroup>.change(index)` | the filter group's name |
| `changeViewFilters(group, conditions)` | `<group>.viewFilters.change(conditions)` — the [view filters](React_filters_and_toolbar.md#view-filters) of the rows another container draws; refused where the platform draws them | the SID of a list group not in a tree |
| `getStatistics(group, type[, property[, column]])` | [`<group>.getStatistics(type[, property[, column]])`](React_filters_and_toolbar.md#toolbar) — a `Promise` | a list group's SID |
| `changeManual(group, on)` / `update(group)` / `changeListView(group, name)` | `<group>.manual.change(on)` / `.update()` / `.listView.change(name)` | a list group's SID |
| `export(table)` | `<table>.export()` | a list group's SID, or a tree's name |
| `changeProperty(property[, row][, value])` | the [classic `changeProperty`](Render_functions.md#controller-methods), its arguments read the same way: the value set, or the change event run, on the current object or on the row given. | `'<group>.<property>'`, a property of the empty group by its name. A name with no group that the empty group does not have is that of the one object group that has it |
| `getValues(name, value[, {row, mode, count, column}])` | `<group>.<property>.getValues(value[, options])`, the [suggestion list](#looking-up-values) — a `Promise`. The [row](#row-identity-contract) belongs to the named group | the same |

A name with no group that several object groups have, and the empty group does not, is refused. A name with a dot is always read as one with its group. Another module can extend the form: a property of the same name added to a second object group makes a call by that name refused, and one added to the empty group is the one the call then names.

`changeProperty`, `getValues` and `getStatistics` are refused for a property the form [hides](../paradigm/Form_design.md#hidden) by a `SHOWIF`.

`changeFilter` is refused if the design removes the property's `FILTER` component or a container holding it. `changeFilters` can still state a condition on that property.

In `changeProperty(property, x)` a key alone identifies the [row](#row-identity-contract) for an action and supplies the value for a property. To set a property's value for a specific row, use `changeProperty(property, row, value)`. Given three arguments, `changeProperty` takes the second for the row whatever the third is — none runs the change event in that row.

A property grouped in columns has a cell in each row and column, so `changeProperty` takes its [column](React_trees_sortings_selection.md#columns) with its name, `{property, column}`. From the [form state](#state), pass its `key` or `objectValues`. The column is one the form has of the property; the arguments after it are read as with a name. The value of a [selection](React_projection.md#select) is refused in a column the form does not show, its options not being on the page.

```js
const items = controller.form.state().groups.i, column = items.properties.qty.columns[1];
controller.form.changeProperty({property: 'i.qty', column: column.key}, items.rows[0].key, 5);  // the first row, the second column
controller.form.changeProperty({property: 'i.qty', column: column.objectValues}, 5);            // the same column, the current row
```

If `INPUT` finds no matching object in the [filtered list](../paradigm/Primitive_input_INPUT.md#list) for the value passed to `changeProperty` or a member's `change`, the input is cancelled and the call's `Promise` rejects with `cancelled: true`. It rejects the same way when the change or the action is not allowed: the property or action is read-only there, the one `changeProperty` names is hidden by a `SHOWIF`, the user has no permission for it, or the property is not defined for that object's class.

A group of a tree has no sortings, user filters or toolbar of its own: they are the tree's, named by the tree's name, each property in its sortings and conditions as `<group>.<property>`. A group's name can contain dots, so the names of several groups, each followed by a dot, can start such a name. The longest of them is the group: `i.u.x` is the property `x` of the group `i.u`, not the property `u.x` of the group `i`. `changeFilter` reads its `<group>.<property>` in the same way.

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
| `activateTab(tab)` | on the tab's header: the tab is selected, [`ACTIVE TAB`](ACTIVE_operator.md) changes, the form's [`ON TAB`](Event_block.md) runs, and the tab's data is read — all but the changes the server defers for a group while its update is manual, which its [`update`](#across-containers) retrieves | the [tab’s name in the design](CSS_view_styles.md#selector-attributes), `PROPERTY(name)` for a property or `GRID(group)` for a table used as a tab |
| `collapseContainer(container)` / `expandContainer(container)` | on the container's caption — on a popup container's button —: the container is collapsed or expanded — the popup closed or opened —, and the form's [`ON COLLAPSE` or `ON EXPAND`](Event_block.md) runs | the [container’s name in the design](CSS_view_styles.md#selector-attributes) |

`activate` and `close` act on a form docked into a [forms window](React_windows.md#forms-window), and throw for any other form — a floating one, a popup, a form in a container of another. `activate` throws if the form has not become the current one: its window is not shown, a form opened from it blocks it, or a modal window is open. `close` commits an edit under way in the form first, and throws for a form blocked by a form opened from it. Closing is a request: a form with unsaved changes asks the user first, and stays open if the answer is no. `activate` returns nothing. `close` returns a `Promise`, resolved when the server has answered the close or, if the user answers no, at the answer.

`activateTab` selects only a tab shown in its tabbed container, and throws for one the container does not show — hidden by `SHOWIF`, or with nothing in it shown —, as the [form's state](#state) says of it. It selects the tab in that container only: a tab inside another tab that is not selected is selected there and shown once the outer tab is selected, by a call of its own. `collapseContainer` and `expandContainer` take a container whose caption collapses it, or a popup container, which they close and open, and throw for any other. `expandContainer` opens only a popup container whose button is shown, as `activateTab` selects only a tab that is.

Their `Promise` is resolved when the server has answered the request the call sent. When nothing changes — the tab is already selected, the container is already collapsed or expanded —, nothing is sent, and outside a batch the `Promise` is resolved at once, whatever earlier request is still under way.

These methods throw for a tab or container whose [visibility the React view controls](React_platform_components.md#visibility). A view that has to be told which of its tabs to show reads that from a property of the form.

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

`getValues` asks the server for a capped suggestion list for a property — a suggestion list, not a full `SELECT DISTINCT` — and returns the `Promise` of the answer, `{ data: [ { displayString, rawString, objects }, ... ] }` — an item of the `'objects'` mode has [`key` and `objectValues`](#row-identity-contract) too.

A query too short for the server to search rejects it with the message the platform's editor shows then — "String too short to search", in the user's language —, as `form.exec` and `form.eval` reject with the server's message. An answer the server gave before it was sure the form's unsaved changes do not affect it contains `more` too — the `Promise` of the final answer.

```js
controller.<group>.<property>.getValues(value[, {row, mode, count, column}]);
controller.form.getValues('<group>.<property>', value[, {row, mode, count, column}]);   // the same, by the property's name
```

- `value` — the typed query to match against, a string. Numbers and dates are not searched by it: where the list consists of them, a query that is not empty rejects the `Promise`, and the group's rows with a given number or date are found with a [filter](React_filters_and_toolbar.md#filters).
- `row` — the optional [row](#row-identity-contract) to restrict the lookup to. A list property's member and the form controller use the current object if it is omitted. A property of the empty group takes no row.
- `mode` — one of:

  | `mode` | result | `item.objects` | `item.key` |
  | --- | --- | --- | --- |
  | `'objects'` (default) | the rows of the property's group whose value matches — not the options of its change | a raw `objects` handle for that object | the [key of the group's objects](#row-identity-contract) |
  | `'values'` | the distinct values of the property | `null` (use `displayString` / `rawString`) | none |
  | `'change'` | the property's edit-time suggestions | depends on the property | none |

  `'change'` reflects how the property is *edited* — a custom `INPUT` list, a `notNull` constraint, or a custom change action — rather than the distinct values already present. For a property that cannot be changed in this context (for example, a read-only property, or a calculated property without a change action) there are no such suggestions, and the `Promise` is rejected, whereas `'values'` still returns its distinct values. A property with a [selection](React_projection.md#select) and no change of its own given in the form is changed by its options, which its entry holds in `select.list` — all of them, but of one the platform draws as an input only those picked, as [the state](#state) says —: `'change'` is refused at the call there, the change taking an option or the value to set. A property instead of whose value the platform shows substitute characters ([`echoSymbols`](React_projection.md#option-list), a password) has no values looked up: every mode is refused at the call, as the platform's own editors suggest none.

- `count` — raises the number of items requested, for paging.
- `column` — the required [column](React_trees_sortings_selection.md#columns) of a property grouped in columns. From the [form state](#state), pass its `key` or `objectValues`.

A query that is not a string, an option the call does not know, or one whose value is none of the above throws at the call.

The server looks a form's values up one lookup at a time: one it is still running when a later one comes is cancelled, its `Promise` rejected with an `Error` whose `cancelled` is `true`. An answer can still come after a later lookup's, so a view that looks values up as the user types checks that an answer is for the query it shows.

When `item.objects` from an `'objects'` result identifies a [row](#row-identity-contract), pass it to the group's `.change` to make that row current, or as the `row` of a list property's `.change(value, row)` or `.exec(row)`. An FK takes the [object's id](#value-formats).

In JSON, which preserves no handle, the result retains [`item.key` and `item.objectValues`](#row-identity-contract).

### The form's state {#state}

`form.state([filter])` reads what the form has now — its groups, their rows and properties, its sortings and filters — as plain data, whoever draws the form: React views, the platform, or both. It is what a [React view](React_projection.md) is given of the parts it draws, for the whole form and as JSON: a script, or an AI agent of the browser, reads it instead of the page, and acts through the form's controller by the same names. Its tabs and the containers that collapse are in it too, by the names [`activateTab`, `collapseContainer` and `expandContainer`](#form-tabs) take.

```js
controller.form.state();
// {
//   name: 'Sales.invoice', label: '', window: 'System.forms', caption: 'Invoice', current: true,
//   properties: {
//     total: { value: 120, readOnly: true, caption: 'Total', kind: 'panel', type: 'number' },
//     note: { value: 'Call back', pending: true, caption: 'Note', kind: 'panel', type: 'string', component: 'details' }
//   },
//   components: { main: { caption: 'Main', active: true }, lines: { caption: 'Lines', active: false }, details: { caption: 'Details', collapsed: false, parent: 'lines' } },
//   groups: {
//     l: {
//       properties: { name: { caption: 'Item', kind: 'column', type: 'string', notNull: true }, ... },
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
| `trees` | Each tree, by its name: `groups`, the names of its groups, top down, and the tree's `orders`, `orderProperties`, `filters`, `filterProperties`, `filtersManual`, `filtersPending` and `filterControlsVisible` |

A group has:

| Field | What it holds |
| --- | --- |
| `properties` | Its properties, by name, in the form's order: of a property shown in its rows, the attributes of the column and the property's own `readOnly` or `disabled`, which a cell has where its `READONLYIF` says nothing; of a panel property, its `value` for the current object and its attributes. For a property [grouped in columns](React_trees_sortings_selection.md#columns), `columns` holds the same information for each column |
| `rows` | The group's rows in display order. Each has [`key` and `objectValues`](#row-identity-contract), `cells` (a cell with its `value` and attributes for each property shown in the rows) and the row's own `background`, `foreground` and `selected`. For example, the cell for `qty` is `row.cells.qty`. If `qty` is [grouped in columns](React_trees_sortings_selection.md#columns), the cell for each column is `row.cells.qty[column.key]`. A row of a tree also has `parent`, `{group, key, objectValues}` of the row it hangs under, `null` at the top, and `hasChildren` and `expanded` |
| `current` | For a group with rows, the current row, marked `current: true` and identical to the entry in `rows` when included there. For a group in `PANEL`, `TOOLBAR` or `POPUP` view, the current object `{key, objectValues}`. In both cases `null` if there is none |
| `rowCount` | How many rows the client has — not how many the filters leave, which [`getStatistics`](#across-containers) with `'count'` asks the server |
| `orders`, `filters` | Its sortings and its user filters, as `changeOrders` and `changeFilters` take them back; a group of a tree has none, the tree has them |
| `orderProperties` | The [properties the user can sort by](React_trees_sortings_selection.md#orders), each `{property, caption}`. `property` is the name used in `orders` and `caption` is as in `filterProperties`. For a tree, the list belongs to the tree and includes the group name in each `property`, as in `i.price`. A property grouped in columns has `columns` in place of `caption`, each `{key, objectValues, caption}` |
| `filterProperties` | What a condition can be on, as a React view is given it ([properties a condition can be on](React_filters_and_toolbar.md#filter-properties)): each property's `property`, `caption`, the `type` of a condition's value, `compares`, `defaultCompare` and `echoSymbols`; a group of a tree has none, the tree has them. A property grouped in columns has `columns` in place of `caption`, as in `orderProperties`, those its `SHOWIF` hides too |
| `filtersManual`, `filtersPending` | Whether the conditions wait for `applyFilters` — the manual apply mode —, and whether any does; a group of a tree has none, the tree has them |
| `filterControlsVisible` | Whether the platform's filter controls are shown, which `changeFilterControlsVisible` changes — `false` where the platform has none, as on a React view's [toolbar](React_filters_and_toolbar.md#toolbar); a group of a tree has none, the tree has it |
| `viewFilters` | Where a React view draws its rows — a group's React `CUSTOM` too —, the [view filters](React_filters_and_toolbar.md#view-filters) stated of them, each as a condition of `filters`: those of a grid's rows `changeViewFilters` takes back, a `CUSTOM`'s only its own member; none where the platform draws the rows |
| `filter` | The `FILTER` of each of its properties that has one, by the property's name, which `changeFilter` takes: as a React view is given it ([property filters](React_filters_and_toolbar.md#property-filters)) — `active`, whether it has a condition, its `compare`, `negation` and `or`, kept with none too, its `value`, `null` with none, the property's `caption`, the `type` of the condition's value and `echoSymbols`. The filter of a property [grouped in columns](React_trees_sortings_selection.md#columns), which a React view draws none of, is on one column, with a condition and without: `column` names it as a condition's [`column`](React_filters_and_toolbar.md#filters) does, an empty one (`''`) being the current objects of the column groups, and `caption` is that column's, or the one in the design where the table has no such column. `changeFilter` changes the condition on that column, `changeFilters` sets one on another |
| `filterGroups` | Each filter group, by its name: `value`, the index of the filter selected, `null` for none; `filters`, their captions; `conditions`, the condition of each, by the same index, as the form's code writes it — its first 10000 characters, `null` of a filter no code declares; `canClear` |
| `manual`, `updatePending`, `listView`, `listViews` | Whether its update is manual; whether the server holds back its rows — while its update is manual or all the places on the form that need them are hidden — or anything else its manual update alone holds back; the view its rows are shown as and the views they can be shown as — none where a React view draws the rows; a group of a tree has none of them |
| `tree` | Of a group of a tree, the tree's name, which `changeOrders`, `changeFilters` and the tree's own methods take |

A group in `PANEL`, `TOOLBAR` or `POPUP` view has only `properties`, `filterGroups` and `current`.

For an object parameter of `lsfusion_eval` or `lsfusion_exec`, use the object's [value in `objectValues`](#row-identity-contract). A composite row key cannot serve as that parameter.

The attributes are those of a React view's [entries](React_projection.md#option-list), each there only while it has a value, and there is no `loading`: the `Promise` of a call is settled once its answer is in, and the state read then has it. `notNull: true` marks a required property. The entry of an action, which says `action: true`, has no `value`: a `changeProperty` with none runs it. `changeType` is the kind of the value a change of the property takes, as `changeProperty` reads it, where it is not `type`: of a property shown by one value and changed by another — the name of an object, changed by its id —, as a React view's entry gives it, and, in the state alone, of an action that asks for a value, which `changeProperty` gives it and a view's `exec` cannot. A [selection](React_projection.md#select) has none: its change takes one of its options, as its value shows them. A selection of several values the platform draws as an input — `SELECT 'input'`, or one with more options than a dropdown takes — lists only the options picked in `select.list`: the server sends that input no others, while a React view is given all of them. `hidden` says the form hides the property by its `SHOWIF`, which takes its `value` away; in the platform's grid a column the user hid in the grid's settings is `hidden` too. A property with `echoSymbols: true`, a password, has no `value` — a selection no `select` —, whether it is set or not: the state has what the user sees, while a React view, which draws the property, is given the value. This is no protection: `copy`, `export`, `getStatistics`, the conditions of the filters and a script still give it, and a password held as an object of the form is in its `key` and `objectValues`. A property in a tab that is not selected, or in a collapsed container, is not hidden, but the server does not read it: its `value` is the one the client has — the last one read, with a change made since —, and `pending` says that the server holds its values back — until what draws it is shown, or, where a group's manual update holds them, until the group is updated ([hidden components](../paradigm/Form_design.md#hidden)). Each cell of such a property has `pending` as well, beside its `value`. `component` says where the property is: the entry of `components` it is — a property that is a tab of its own — or else the nearest it is in — a column's, its table's —, none where it is in none; and each entry of `components` has its `parent`, the nearest it is in. What hides the property is from that entry up: a tab whose `active` is `false`, a container whose `collapsed` is `true`. Showing the property makes the server read the values it held back, except those held by a group's manual update. A tab marked `hidden` cannot be shown. A container with no name, or not the first of its name, is no entry, and what it hides the state does not say. The server holds back the same way a property where a `CUSTOM REACT` component reports it does not show the property itself or a component the property is in; what such a component hides, `components` does not give. A group's `updatePending` says that the server holds back its rows — its `rows`, `current` and `rowCount`, which no `pending` says — while its update is manual or all the places on the form that need them are hidden ([hidden components](../paradigm/Form_design.md#hidden)), an `update` bringing them only while one of those places is shown; or anything else its manual update alone holds back, the values and the attributes of the properties shown in its rows among them. Only a property's `pending` says that the server holds its values back while the user does not see it.

A property grouped in columns has its columns in `columns`, in the order the form shows them, each named as a row is: `key` and `objectValues`, the values of the objects of its column groups, either of which a call takes as the column. A column the form does not show — the property's `SHOWIF` hides it, or the form does not show the property itself — is `hidden: true`, with no `value` in it or in its cells; a React view's entry has no such column.

The entry of a property also has `debugInfo`, what the property's detailed tooltip shows — whether the user's roles show it to the user ([`showDetailedInfo`](../paradigm/System_Security.md#formSettings)) or not —, each field where it has one: `canonicalName`, its [canonical name](IDs.md); `objects`, the captions of the objects it is of; `declaration`, where it is declared — `module`; `path`, the classpath path of the file of the module, starting with `/`, by which the [File API](../paradigm/Access_from_an_external_system.md#files) and the [MCP server](../paradigm/MCP_server.md)'s `lsfusion_files_read` read the file, none of a module no file has; `line` and `column`, from 1; and `metacode: true` inside a metacode the file does not have expanded: the file has the [`@` statement](commat_statement.md), and the line counts the code the metacodes generate as if the file had it —; `sid`, its name on the form; and `formDeclaration`, where the form declares it, as `declaration` with no `module`. That of a property, not an action, also has its `table` and its signature — `class`, the caption of the class of its value, and `params`, those of the classes of its parameters, `null` for a parameter of none —; that of either has `script`, the text of the statement that declares it, its first 10000 characters.

When passing a value back, follow the [value formats](#value-formats), including `changeType`. The state gives values as a React view receives them, but a date as its ISO string, and a time or a date and time with its seconds and milliseconds, in the time zone the form shows it in, and a `ZDATETIME` as its moment in UTC (`'2026-11-15T07:30:15.250Z'`); an interval by its bounds, each written so (`'2026-12-01 - 2026-12-22'`) — as the server writes them in integration. A file is the link to download it — `true` of a file the platform draws, which is all the client has of it —, and an image its address. `type` names the kind of a value given as a string of a format of its own — `date`, `time`, `datetime`, `zdatetime`, `interval`, `color` —, so a value can be written into an empty cell too.

Each call builds a new object, which does not change as the form does. A read changes nothing and asks the server nothing: a closed form refuses it, a [batch](#batch) does not — in one it shows what the calls before it changed.

The filter narrows the state, which is the same otherwise:

- `groups` — the names of the groups it includes; without it, every group;
- `offset`, `count` — the window of their rows: `count` rows from `offset`; `count: 0` gives none, and `current` all the same.

```js
controller.form.state({ count: 0 });                              // every group, no rows: what the screen shows
controller.form.state({ groups: ['l'], offset: 50, count: 50 });  // the second page of the rows of l
```

A field the filter does not know, a group the form does not have and a window that is not a whole number are refused.

In addition to the [value format requirements](#value-formats), three restrictions apply. A call refuses a sorting on a property a user may not sort by (`noSort`), a condition on a file property with its value, and a pick of a selection drawn in the rows of a table the platform draws, whose options only the table's own cells have.

What the form's controller cannot name is not in the state — properties with `NOEXTID` and properties whose integration name is empty, contains a dot or occurs twice in their group. Its `orders` and `filters`, as a React view's, omit only the sortings and conditions on properties with `NOEXTID`, with an integration name that occurs twice in their group or, in a tree, with a name that is read as a property of another group, and the conditions on actions, and passing them back to `changeOrders` or `changeFilters` keeps those in place.

When passing back [sortings and conditions on columns](React_trees_sortings_selection.md#columns), remove entries for columns that are gone. Keep entries with `column: ''` for the current objects of the column groups.

### Batch {#batch}

`batch(fn)` runs `fn`, and sends the changes the members make in it together, when `fn` returns. A call in a batch is made when it is made, as outside one — read, checked and shown at once, so it reads the state the calls before it left: two sortings stated one at a time, or two toggles of one node, go on from each other.

#### The batch's request {#batch-request}

Only the requests wait: when `fn` returns, the members' changes and action runs all go in ONE request:

- property values;
- a group's current object and its selected rows and columns, its sortings, its user filters and view filters, its update mode and the view its rows are shown as, the filters selected in its filter groups;
- a tree's nodes;
- a tab selected, a container collapsed or expanded — by the form's controller's [`activateTab`, `collapseContainer` and `expandContainer`](#form-tabs);
- an action run with `exec()` — it runs as part of that request, which, like a property change, does not hold up the user.

The server makes them in the order the calls were made, whatever their kind, and answers once, reading the form again once for all of them. An action in the batch reads the filters and orders set by the calls before it, while the displayed rows are still [the previous ones](Object_group_operator.md#update).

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

When a change fails, the property values the batch changed and the rows it selected or deselected are shown as they were before the batch, and what the server made before the failing change comes with its next answer. Until then one value a view pastes (`paste`) into the rows shown as selected goes by the rows the server has selected, and into the current row alone if it has none selected.

The rest of what the batch changed stays as the batch showed it, whether the server made it or not:

- a group's current object, its current column and selected columns, its sortings, user filters and view filters, its update mode and the view its rows are shown as, the filters selected in its filter groups;
- the nodes of a tree it opened or closed;
- the tab it selected, the containers it collapsed or expanded.

The server sends these only when it changes them itself, so after a failure set them again where it matters — the user filters as another list than the batch's, the update mode, the view and a tab by way of another one, a container by way of the opposite state: what the batch set is taken for what was sent, and is not sent again.

#### The batch's `Promise` {#batch-promise}

`batch(fn)` returns the `Promise` of its one request, and a mutating member's call made in `fn` returns that same `Promise`, so a failure rejects one `Promise`, not one per call. A batch that makes no request resolves at once. On a closed form it is rejected with `Form is closed`, and `fn` is not run.

If the server refuses a request in the batch, it still makes the others. The `Promise` rejects with an `Error` whose `refusals` array lists the refusals in order as `{batchIndex, message, cancelled}`. `batchIndex` is the zero-based index of the refused request among those sent together. One call can send several requests or none. The `Error` itself has the last refusal's `message` and `cancelled`. A change, a [server call](#calling-the-server) or a group's `paste` outside a batch that the server refuses has its refusals in `refusals` too: `batchIndex` is the index of the request among those a change sends — `0` for a change of one request —, and `null` for the others.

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
| a primitive | For numeric types, a finite number or its string (`'21'`). `''` clears the value. The class determines how a fraction is stored (`1.25` becomes `1` for `INTEGER`). For other types, a string, a JS `Date` or the string a date input of the class has for its value (`'2026-11-15'`, `'10:30'`, `'2026-11-15T10:30'`), or that string with its seconds, and milliseconds (`'10:30:15'`, `'10:30:15.250'`, `'2026-11-15T10:30:15.250'`) — of a `DATETIME` its date alone too, the start of that day; a `ZDATETIME`'s in the form's time zone, its date alone too, or as its moment, with an offset of at most 18 hours (`'2026-11-15T07:30:15.250Z'`, `'2026-11-15T10:30:15.250+03:00'`) —, for `DATE` / `TIME` / `DATETIME` / `ZDATETIME`, a logical value as in [JSON](../paradigm/Structured_view.md#json-values) (`''` clears it), `null` to clear |
| an interval, a `COLOR` | in the same string format [received by the view](React_projection.md#values): `<from>.<to>` with the bounds in milliseconds, `#rrggbb`. An interval is also taken as the [form's state](#state) gives it, `<from> - <to>` with each bound in a string format of its class, as above (`'2026-12-01 - 2026-12-22'`), or with `/` between them, as in ISO 8601 (`'2026-12-01/2026-12-22'`), the start not after the end. A value of any other shape is refused |
| `JSON` | a JS object or array, serialized as JSON |
| an object (FK value) | the target object's id — `row.objectValues.<object>` of its row, or an id-valued property on the form (e.g. `LONG(obj)`) — not a handle |

A value from a view or the [form's state](#state) can be passed back unchanged to a member's `change`, to `form.changeProperty` or as a condition's `value`, except for a file and for a change that requires a different type. A download link does not supply the file. When the property's entry — a view's or the state's — has `changeType`, the change takes a value of that type. A date or time string has no time zone, but a `ZDATETIME`'s offset, and must use a format of its class, as in the table. Any other string is refused, and so is a day its month does not have. For a number, the client refuses `NaN` and infinities, including their string representations. A value of another kind is refused for a number or a logical as well: `true`, `[1]` or `'many'` for a number, `'yes'`, `[]` or an object for a logical.

:::info
A [row handle](#row-identity-contract) such as `otherRow.objects` identifies a row. Passing it as an FK value is refused because the value must be the target object's numeric id. The same applies to `column.objects`, which identifies a [column](React_trees_sortings_selection.md#columns).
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

The four server calls are `exec`, `eval`, `evalAction` and `change`, with [`mcp`](#mcp-calls) variants of the first three (`controller.mcp.eval(script, ...params)`). Each returns a `Promise` and runs in a [navigator session](#sessions). The calls are let in as the [external API](../paradigm/Access_from_an_external_system.md) lets them, and an action or property marked `@@api` also for the UI's guest (anonymous access at [`enableUI`](../paradigm/Working_parameters.md) = 2), with the same check of the guest's roles. And it has `activate` and `state`:

- `activate(canonicalName[, event])` — does what clicking that navigator element does: selects the folder, or runs the action, opening its form the same optimistic way. `canonicalName` is the element's [canonical name](IDs.md). `event` is the event of the click, React's own or the browser's, and can be omitted when activating from code that has none.
- `state()` — what the navigator has open and shows, as plain data, as [a form's state](#state) is:
  - `forms` — every open form: its `name`, `label`, `window`, `caption`, `current` and `blocked`, as a form's state gives them. A form that has not arrived yet has the `caption` the request that opened it carried, its `name` where it opens in a `FORMS` window, and `loading: true`: it has no session to call yet;
  - `windows` — each navigator window that is given elements, by its name, as a [React view of the window](React_windows.md#navigator-window) is given them: `root`, the names of the elements at its top, and `byName`, each element by its name, which `activate` takes, with its `debugInfo` — `canonicalName` and `declaration`, where it is declared, as a form's state gives them; a React view's has none. In the mobile layout, where the navigator is a menu of all its elements, there are none;
  - `menu` — in the mobile layout only, the menu's elements, in the same shape: every element under the navigator's root, `root` its top ones. A folder opens in place there, so `activate` takes none.

The React components of a [navigator window](React_windows.md#navigator-window), the [forms window](React_windows.md#forms-window), the [log window](React_windows.md#log-window) and the [window layout](React_windows.md#window-layout) get all six methods and `mcp` directly on `props.controller`. The forms window and the log also keep their own window operations.

Activating an element that does not exist, one hidden by a `SHOWIF` — its own or that of a folder above it —, or a folder in the mobile layout, where the navigator is a menu of all its elements, throws. If activation sends a request, `activate` returns a `Promise` that resolves once the action has finished and any form it opens has loaded, or rejects if the action fails. Without a request, as when selecting a folder, `activate` returns nothing.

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

A row argument to a React view's controller member or to a form controller method can take any of these forms.

- a data row object the view received (from the React `props` / the classic `update` list);
- a spread or `Object.assign` clone of such a row — the enumerable `objects` handle is copied with it, so the clone resolves to the same object;
- a raw `objects` handle — `row.objects`, or `item.objects` from a `getValues` `'objects'` result;
- a **key** — `row.key`, a key from `data.<group>.keys` or `byKey`, or `item.key` from a `getValues` `'objects'` result, subject to the lookup rules below.

A row or its `objects` handle supplies the objects directly. A member looks up a key in its group's `byKey` in the view that draws the rows. The form controller looks it up among all rows the form has for the named group, whoever draws them. Both reject a key that names no row there. Both also accept the string form of a numeric key returned by `Object.keys(byKey)` or `data.<group>.keys`.

For a classic view's own columns, `changeProperty` takes a row or its handle. For other properties it [delegates to the form controller](Render_functions.md#property-changes).

A row also has `objectValues`: the values of its objects, by their names — of an object of a custom class its id, of an object of a built-in class its value, as the row's other values are given —, the objects of the groups above it too in a tree's lower group. `row.objectValues.<object>` is what a server call takes for a parameter of the object and what an FK takes as its value — no separate property for the row's own id is needed. For a group of one object of a custom class, not a tree's lower one, the value of `row.key` numerically equals that object's id as well. `objectValues` is reserved for this, as `key` and `objects` are.

A [lookup](#looking-up-values) in `'objects'` mode can find objects outside the rows the client has. Its `item.key` and `item.objectValues` cover only the group's own objects. For a single object of a custom class, `item.key` is its id. Below the first group of a tree the lookup omits the objects of the groups above, so its key cannot identify a tree row.

If an explicit row argument is none of these, the platform does not silently fall back to the current row: the call fails with an error naming what was expected rather than acting on another row.

Nor does it accept a row of a *different* group: `controller.<group>.change(row)` and a list property member's `change(value, row)` / `exec(row)` both require a row of the member's group and a row of another group contains only that group's objects, so the rest would be taken from the current ones and the call would act on a row of this group that was not specified.

Inside a tree a row of a group BELOW is not another group's row in this sense: its key is the whole path down to it, so it names one row of every group above it, and it is accepted there — exactly as `<group>.change` accepts it.

---
slug: "/React_view_controller"
title: 'React view controller'
---

The component of a [React view](React_views.md) works with the form open in the [interactive view](../paradigm/Interactive_view.md) through its controller, `props.controller`: it sets current objects and property values, runs actions, and changes sortings, filters and tree nodes.

There is one controller **per projection**. A React view's `props.controller` belongs to its container.

The object a classic view and a custom cell editor are given as `controller.form`, an `INTERNAL CLIENT` action as its argument and a React view as `props.controller.form` is the FORM's: it projects no data, so it has none of the members below — a member indicates that `data.<group>.<property>` is there —, and it receives the name of the element to operate on as a string, which the platform checks when it is called.

The members of a view's controller **follow the structure of `props.data`**. Each member is created once when the form opens and has the same path as its data. The view changes `data.o.qty` through `controller.o.qty` and `data.total` through `controller.total`.

- each object group a part of which this view draws is a member of the controller under its group SID;
- each property whose VALUE this view includes is a member of that group under its integration name;
- each property of the empty group (the form level) is a member of the controller itself.

A member's [unique name](React_projection.md#columns) is its address. The view controller has no separate set of methods that take the name as a string. A misspelling refers to a nonexistent member.

A view reads only [its own container's parts](React_projection.md#container-projection), and its controller's members change what its `props.data` contains. For [operations across containers](Form_and_navigator_controllers.md#across-containers) it uses `controller.form`.

### Members {#members}

Optional arguments are bracketed.

| member | what it does | returns |
| --- | --- | --- |
| `<group>.change(row[, {selection}])` | set the group's current object — only where the group's rows are drawn. For a group not in a tree, it also takes the first or last row of the whole list, and changes the [selected rows](React_trees_sortings_selection.md#selection) | `Promise` |
| `<group>.properties.change(column[, {selection}])` | set the current column and change the selected columns — only where the rows of a group not in a tree are drawn | `Promise` |
| `<group>.properties.onActivate(handler)` | give the view's handler of [`ACTIVATE PROPERTY`](ACTIVATE_operator.md) of a column, called with the column's name, by which the view moves its focus there ([column activation](React_trees_sortings_selection.md#activate)) — only where the rows of a group not in a tree are drawn. For a property grouped in columns, the handler also gets the column's key | the function that takes the handler back |
| `<group>.selectAll()` | select all the rows and columns — only where the rows of a group not in a tree are drawn | `Promise` |
| `<group>.copy()` | the text of the selected cells, for the [clipboard](React_trees_sortings_selection.md#clipboard) — only where the rows of a group not in a tree are drawn | `Promise` |
| `<group>.paste(text)` | paste a text into the selected cells — only where the rows of a group not in a tree are drawn | `Promise` |
| `<group>.orders.change(order)` | change one of the group's [sortings](React_trees_sortings_selection.md#orders), preserving the others and their priority. The member is available where the view draws `ORDERS(<group>)`, or with the rows by default. For a tree, use `<tree>.orders.change(order)` and name properties as `<group>.<property>` | `Promise` |
| `<group>.orders.change(orders)` | an array [replaces the listed sortings](React_trees_sortings_selection.md#orders-change) in priority order within each group. Unlisted sortings keep their places | `Promise` |
| `<group>.<property>.change(value[, row[, column]])` | set the value — on the current object, or on a given row | `Promise` |
| `<group>.<property>.exec([row[, {event}]])` | run the property's change event, or the action — on the current object, or on a given row; with `event`, another event of the property: one of its [`contextMenu`](React_projection.md#option-list) — `groupChange`, `editObject`, its actions — or `change`. For a property grouped in columns, use `exec(row, column[, {event}])` | `Promise` |
| `<group>.<property>.getValues(value[, {row, mode, count, column}])` | a capped server suggestion list | `Promise` |
| `<group>.<property>.format(value[, row[, column]])` / `.parse(text[, row[, column]])` | the text the platform's grid shows for a value, and the value a text is read as — by the class of the value, the cell's `pattern` and the user's formats ([Column layout](React_projection.md#column-layout)) | string / value |
| `<property>.change(value)` / `.exec()` / `.getValues(...)` / `.format(value)` / `.parse(text)` | the same, for a property of the empty group — with no row | the same |
| `<group>.expand(row)` / `.collapse(row)` / `.toggle(row)` | open or close one node of a [tree](React_trees_sortings_selection.md#trees) — a node is a row of a group; only where the tree's rows are drawn | `Promise` |
| `<group>.expandAll()` / `.collapseAll()` | open every node of the group and of the groups below it — the whole tree on its top group — or close them; where the tree's rows are drawn | `Promise` |
| `<group>.filters.change(condition)` | change one of the group's user filter conditions, leaving the rest: the first on its property, what it does not state kept, as a property's filter does — where `FILTERS(<group>)` is. A tree's are `<tree>.filters`, where `FILTERS(TREE <tree>)` is, each property named `<group>.<property>` ([Filters](React_filters_and_toolbar.md#filters)). For a property grouped in columns, the call changes the first condition on that property and column | `Promise` |
| `<group>.filters.change(conditions)` | an array states all the conditions it can name: replace the condition list — one on a property it names none by keeps its place —, a condition with no value comparing with `NULL` | `Promise` |
| `<group>.addFilter()` / `.applyFilters()` / `.resetFilters()` | the [filter controls](React_filters_and_toolbar.md#filter-controls)' add, apply and reset, as the platform's buttons — where `FILTERCONTROLS(<group>)` is. A tree's are `<tree>.addFilter()` and so on, where `FILTERCONTROLS(TREE <tree>)` is | `Promise` |
| `<group>.<filterGroup>.change(index)` | select one of a [filter group](React_filters_and_toolbar.md#filter-groups)'s filters by its index, `null` for none — where `FILTERGROUP(<filterGroup>)` is | `Promise` |
| `<group>.filter.<property>.change(value[, {compare, negation, or}])` | state the value of a [property's filter](React_filters_and_toolbar.md#property-filters) — in its condition, the first on the property, or, with none, in the filter's own place, with the comparison, the negation and the junction the options state; `null` takes that one off — where `FILTER(<property>)` is drawn | `Promise` |
| `<group>.viewFilters.change(conditions)` | state the group's [view filters](React_filters_and_toolbar.md#view-filters), the view's own conditions the server filters its rows by beside the user filters: an array states them all, an empty one none — only where the rows of a group not in a tree are drawn | `Promise` |
| `<group>.getStatistics(type[, property[, column]])` | the [statistics](React_filters_and_toolbar.md#column-statistics) of the group's rows, those `type` names — their number, the sum of a column of them or all the column's statistics —, of the marked rows only where the user has marked any — where `TOOLBARSYSTEM(<group>)` is, whatever the design's `show…` flags say — its [buttons](React_filters_and_toolbar.md#toolbar). For a property grouped in columns, pass `column` after `property` | `Promise` |
| `<group>.export()` / `.update()` / `.manual.change(on)` / `.filterControlsVisible.change(shown)` / `.listView.change(name)` | export the rows, retrieve the changes the server defers, turn the manual update on or off, show or hide the platform's filter controls, show the rows in another view type — where `TOOLBARSYSTEM(<group>)` is, whatever the design's `show…` flags say | `Promise` |
| `<tree>.expandCurrent()` | open the [tree](React_trees_sortings_selection.md#trees)'s current node and every node under it — the tree's own, on the tree's node where its rows are drawn; over the platform's tree, its toolbar's, where `TOOLBARSYSTEM(TREE <tree>)` is | `Promise` |
| `<tree>.export()` / `.filterControlsVisible.change(shown)` / `.expandTree()` | export the tree, show or hide the platform's filter controls of the tree — on the tree's node, where `TOOLBARSYSTEM(TREE <tree>)` is ([its toolbar](React_filters_and_toolbar.md#tree-toolbar)); over the platform's tree also open it from the selected node's group down | `Promise` |
| `batch(fn)` | run `fn`, the member changes it makes shown at once and sent together in one request when it returns, in the order made — the form's [batch](Form_and_navigator_controllers.md#batch), also `form.batch(fn)` | `Promise` |

```js
controller.o.note.change('checked');   // the current row of group `o`
controller.o.sum.change(100, row);     // ... a given row
controller.o.edit.exec(row);           // an action: run it on that row
controller.o.change(row);              // the group's current object
controller.o.orders.change([]);        // remove the sortings listed in data.o.orders
controller.o.filters.change({property: 'name', value: 'an'});   // one condition — data.o.filters is where it lands
controller.o.customer.getValues(text, {mode: 'objects'});   // the Promise of its suggestions
controller.total.change(500);          // a property of the empty group
```

Beside its members and `batch`, the controller includes `form`, the [form's controller](Form_and_navigator_controllers.md#the-form-controller).

<a className="lsdoc-anchor" id="confirmation"/>

A member's `change` and `exec` do not ask the confirmation a property's design asks for (`CONFIRM` on an action, `askConfirm` in the design): the platform's own editor and button ask it, a view's call goes straight to the server. The property's entry says the question where the design asks one — `askConfirm` ([display options](React_projection.md#display-options)) —, so a view that wants it asks it before it calls.

#### Members and entries {#members-and-entries}

The members are **what this view can change** - the entries it includes, minus what the PLATFORM draws. What the platform draws in this view's part has an entry but no member:

- a property declared `NOCUSTOM` - or given a `CUSTOM` render function in the `FORM` - has an entry (an ordinary column entry, so the view can draw the column header) and no member, because its value is drawn and edited by its own renderer, which this view places with [`<Platform name row/>`](React_platform_components.md#live-editor). For a list property grouped in columns, add `column`;
- any other child the platform draws has only the entry that labels it - an action the platform draws, panel or drawn per row, only its entry, with no caption and no image - the platform displays them on its button; the platform's button runs it.

So a group is a member of the controller of every container that has `data.<group>` - an empty one where the container only places what the platform draws of the group -, and a property is a member there when THAT container includes its value: a grid property where the rows are drawn, a panel property where the property itself stands.

A member is there as long as its entry is — from the start, `hidden` or not: a `SHOWIF` that hides the property leaves the member in place, and a call through it is refused while the entry is `hidden`, with an error indicating the property is not shown by the form now. A property's change event is the one a user fires by editing the cell, so the user cannot trigger that event by editing a property the form is not showing.

`<group>.change(row)` is available only where the group's rows are drawn, since the current object is chosen among them. See [Row argument](#row-argument) for which members take a row.

What a view cannot see it has no member for either: the rest of the form is reached through the form's controller, `form` — its [methods across containers](Form_and_navigator_controllers.md#across-containers), and `change` / `exec` / `eval` / `evalAction`, which take lsf names and code rather than projection names.

#### Property names in states and calls {#property-names}

A sorting or a user filter condition can refer to a property with no member, such as a column the platform draws, by its [integration name](Form_and_navigator_controllers.md#property-names).

Both a [sorting](React_trees_sortings_selection.md#orders) such as `{property: 'sum', desc: true}` and a [condition](React_filters_and_toolbar.md#filters) such as `{property: 'sum', compare: '>', value: 100}` refer to a property of the whole group, wherever it is drawn.

A call, by contrast, names what it changes by its member. (The classic `changeProperty` — a CUSTOM object group's, and the form's controller's, `form.changeProperty` — is another interface, older than this one, and still accepts names from the whole form.) All columns of a [grouped property](React_trees_sortings_selection.md#columns) share one [controller member](#property-values).

#### Call results {#call-results}

The mutating members — a property's `change` and `exec`, and those that change a group's current object, selection, sortings, user filters, view filters or filter group, or a tree's nodes, the filter controls' too — return the `Promise` of their request: the new state arrives with the next form update. See also [toolbar call results](React_filters_and_toolbar.md#toolbar).

The form's server calls (`form.exec` / `form.eval` / `form.evalAction` / `form.change`) return a `Promise`, and so do a property's `getValues()` — and the form's controller's `getValues` —, which ask the server for suggestions. A toolbar's `getStatistics()` — and the form's controller's `getStatistics` —, which asks the server for the statistics, also returns a `Promise`.

The `Promise` of a mutating member's call is resolved once its request is over — the server has run it to its end, any dialog it opened answered, and the form has taken in its answer — and rejected with an `Error` with the reason the request failed, which the platform shows the user, as it shows a failed edit, so a call whose `Promise` the view does not wait for reports nothing more. A [`change` or `exec` that is not allowed](Form_and_navigator_controllers.md#across-containers) is rejected with `cancelled: true`, and the user is shown nothing.

After the form has been closed, the `Promise` of a mutating member's call is rejected with `Form is closed`. A call made while the close is still being processed is sent — see [Server calls](Form_and_navigator_controllers.md#calling-the-server).

A property's `change` or `exec` the platform makes no request for — a delete with no row to delete, a closing of the form the user does not confirm — resolves its `Promise` at once outside a batch; when the server fails to give a new object its id, the `Promise` is rejected with the reason, as a failed request's is.

Calls on the user filters — including a change the [manual apply mode](React_filters_and_toolbar.md#filter-controls) defers and an `applyFilters` with nothing waiting — wait for the table's latest filter request still being processed. A tree's `expandCurrent` and `expandTree` likewise wait for its latest expansion request still being processed. With no request still being processed they resolve at once, as do other calls that make no request outside a batch.

### Member names {#member-names}

A name that is not a JavaScript identifier is addressed with brackets: a property with `EXTID 'unit price'` is `controller.o['unit price'].change(v)`. A [group SID](React_projection.md#reserved-names) is always an identifier.

The [tree's node](React_trees_sortings_selection.md#trees) contains the current row and `expandCurrent` where the view draws the rows. The [sortings](React_trees_sortings_selection.md#tree-orders), user filters, toolbar and filter controls each appear on this node in the view that draws them. Properties belong to the groups of the tree.

### Form edits and server calls {#edits-and-server-calls}

Running an action through its member — `controller.o.edit.exec(row)`, outside a `batch` — is the same request as clicking it on the form: synchronous, blocking input until it completes and showing the [busy indicator](../paradigm/Interactive_view.md#busy) after its delay, unless the action is drawn with `NOWAIT` (the `syncType` [property option](Property_options.md)). The form's `exec`, `eval`, `evalAction` and `change` go as asynchronous requests. So a refresh on a timer is not made through the controller — see [Scheduled refresh](React_form_behavior.md#live-data).

Editing the form and calling the server also differ in two more respects — whether they require access checks, and how an object is addressed in them:

| group | methods | [server call access checks](Form_and_navigator_controllers.md#access) | how an object is passed |
| --- | --- | --- | --- |
| editing the form | `<group>.change` / `<property>.change` / `<property>.exec`; on the form's controller, `changeObject` / `changeOrders` / … ([across containers](Form_and_navigator_controllers.md#across-containers)) | none | the [target row](Form_and_navigator_controllers.md#row-identity-contract) for the edit, the object's id for an FK value |
| calling the server | `exec` / `eval` / `evalAction` / `change` on the form controller, `form` | yes | the [numeric id](Form_and_navigator_controllers.md#parameters) |

A custom view normally reads state from `props.data` and changes it through the form-edit members — including running an action drawn on the form with `controller.<action>.exec()`. Its members change what the view draws — rows, their current row and the selected ones, sortings, filters, tree nodes and the toolbar. For tabs and collapsible containers the platform draws, a view uses the [form controller](Form_and_navigator_controllers.md#form-tabs) or runs a [form action](React_form_behavior.md#hidden-view) through its member.

The form's server calls (`exec` / `eval` / `evalAction` / `change`) are used only for what the form does not express — ad-hoc server computation, a global write, or creating an object.

### Changes to the current object and property values {#changing-values}

#### Current object {#current-object}

`controller.<group>.change(row)` sets the current object of that group. It is there only in the container that draws the group's rows — another container sets it through the form's controller, `controller.form.changeObject('<group>', row)` ([across containers](Form_and_navigator_controllers.md#across-containers)). Both calls take a [row of the group](Form_and_navigator_controllers.md#row-identity-contract).

Where the view draws the rows of a group not in a tree, `change` also takes the first or last row of the whole list in place of a row and says what happens to the selected rows, and `properties.change` and `selectAll` change the current column and the selection ([selected rows and columns](React_trees_sortings_selection.md#selection)).

<a className="lsdoc-anchor" id="first-last-row"/>

For the [move to the first or last row](../paradigm/Interactive_view.md#objects), pass the group's `change` an edge of the list instead of a row — `{to: 'home'}` or `{to: 'end'}`, which the form's controller also has as `form.HOME` and `form.END`:

```jsx
<>
    <button onClick={() => controller.o.change(controller.form.HOME)}>First</button>
    <button onClick={() => controller.o.change(controller.form.END)}>Last</button>
</>
```

The rows read by the move replace `list`. The same call can change the [selected rows](React_trees_sortings_selection.md#selection). An action with [`ACTIVATE FIRST` / `LAST`](ACTIVATE_operator.md) placed in the view's container and run through its member performs the same move.

The server determines the first or last row when it reads the group after all changes in the request. A subsequent call in the same [batch](Form_and_navigator_controllers.md#batch) still acts on the previously current row.

A group of an [object tree](React_trees_sortings_selection.md#trees) takes no edge, and its `list` contains all rows under open nodes without paging ([object search in a tree](../paradigm/Activation_ACTIVATE.md#search)). To move to the first or last node, call `controller.<group>.change(row)` through the member of that node's group, passing the row of the first or last node the view draws in its own order — parent then children — rather than the first or last element of one group's `list`.

A built-in primitive-class object group — a `DATE` navigator, for instance — is moved to a value by writing the object's value (`controller.<g>.VALUE.change(d)`), by `controller.<g>.change(row)` with a row from `props.data.<g>.list` (which contains the `objects` handle), or, when the group is filtered by a data property, by changing that filter property.

A date is given as a JS `Date` (`new Date(year, month - 1, day)`) or as the string a date input of the class has for its value (`'2026-11-18'` for a `DATE`), as for any date property (see [value formats](Form_and_navigator_controllers.md#value-formats)); any other value — a timestamp, the string `Date.toISOString()` gives, a day its month does not have — is refused: `change` throws `<value> is not a date: …`.

#### Property values {#property-values}

`controller.<group>.<property>.change(value)` changes the property for the group's current object, and `.change(value, row)` for the given row. The arguments come in this order, and nothing is guessed from them: the value first — it is required, and `null` clears it — then the row, which is optional. A [selection](React_projection.md#select) is changed by what is picked — the forms are given there.

`.exec()` runs the property's change event, the one a user fires by editing the cell, on the current object — for an action, it runs the action — and `.exec(row)` does it on the given row. `.exec(row, {event})` runs another event of the property, the ones a user fires on the platform's cell by other gestures: one of the entry's [`contextMenu`](React_projection.md#option-list), by its `event` — `'groupChange'`, the [`GROUPCHANGE`](../paradigm/Form_events.md#property) event, and `'editObject'`, the [`EDIT`](../paradigm/Form_events.md#property) event, where the platform's menu offers them, and the actions of its context menu —, or `'change'`; any other is refused. A panel property's or an empty-group property's member takes `null` for the row: `.exec(null, {event})`. An event that asks for a value first is refused, as `.exec()` is. An action has no value to set, so `.change` on one is refused: call `exec`.

For a property grouped in columns, the column is required. Pass it after the row in `.change(value, row, column)`, `.format(value, row, column)`, `.parse(text, row, column)` and `.exec(row, column[, {event}])`. Pass `null` for `row` to address the current object. A panel property or a property of the empty group always takes `null` in that position, as in `.change(value, null, column)` and `.exec(null, column[, {event}])`. In `getValues`, pass `column` in the options, for example `.getValues(value, {row, column})`.

See [Row argument](#row-argument) for which property members take a row.

<a className="lsdoc-anchor" id="row-argument"/>

In the view that draws the group's rows, `<group>.change(row)` and the members of list properties accept a [row argument](Form_and_navigator_controllers.md#row-identity-contract). Members of panel properties and of the empty group take no row and act on the current objects.

For `controller.<g>.<p>.exec(row)`, `.change(value, row)` or `.getValues(query, {row})`, the property or action must be in `GRID` view, in a group in `GRID` view. Add a row action as `PROPERTIES(i) addToCart GRID`: actions default to `PANEL`. `PANEL`, `TOOLBAR` and `POPUP` properties refer to the current object, have no cells in `list` / `byKey`, and refuse member calls naming a row at runtime with `'<p>' is a panel property`. [Per-row editors](React_platform_components.md#live-editor) placed with `<Platform name row/>` or `usePlatform(name, {row})` also require a `GRID` property.

#### Value request {#value-request}

A value passed to `change` reaches a property's change handler only when it requests a value from the user — the [default handler](../paradigm/Form_events.md#default), or a handler with a [value request](../paradigm/Value_request_REQUEST.md): the passed value is taken instead of the user's input. `null` is a value like any other. When the handler requests an object of a custom class, `null` clears the value. For a numeric id, the client converts `''` to `null`. For a list of strings, the [input](INPUT_operator.md) looks up `''` like any other string. On [cancellation by the input](../paradigm/Primitive_input_INPUT.md#list), the call’s `Promise` still resolves, but for an object the input's list does not offer: then it is rejected, with `cancelled: true`. With the default handler, the view gets the stored value back when the server answers, unless the server [defers reading it](../paradigm/Form_design.md#hidden). An action has no value to set: its member's `change` is refused, and it is run with `exec`, which passes none — `controller.o.edit.exec(row)` — so an action that asks the user for a value cannot be given one through its member.

Where the platform asks the user for the value before it runs the change handler — the [asynchronous input](../paradigm/Value_request_REQUEST.md) of the default handler, for one — the member's `exec` is refused: the view gives a property's value itself, with `change(value)`, and no member can give an action one.

A value the handler requests only as it runs — an input in one branch of it, say — is entered by the user in a modal dialog with the editor of the requested class. If the class has no editor (for example, `TSVECTOR` or `TSQUERY`), the input is cancelled and the handler goes on as when the user cancels it.

#### Change session {#change-session}

Like a user edit in the standard table, the change is made in the form's [change session](../paradigm/Change_sessions.md): the view sees the new value in `props.data` at once, while it reaches the database when the session is applied — with the Save button or an action with the [`APPLY`](APPLY_operator.md) operator.

If the edited property is marked with the [`APPLY` option](Properties_and_actions_block.md#options) on the form, its standard change handler applies the change at once (by default, by committing the whole form session), so `.change` needs no separate save. The details are described with the option. For a simple edit from a view — a move, a resize, an in-place value edit — this is preferable to a separate server action. The server action (`controller.form.exec`) stays for what a property change cannot express: creating an object (`NEW`), multi-step logic, opening a form.

When a view sets a property's value with its member's `change` several times without waiting for the server's answers, `props.data` shows the last value set while the answers to the earlier changes arrive: the server's answer replaces it only when the server stored something else or refused the change.

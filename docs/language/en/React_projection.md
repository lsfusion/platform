---
slug: "/React_projection"
title: 'Form projection'
---

The form projection is the state of a form open in the [interactive view](../paradigm/Interactive_view.md), as a [React view](React_views.md) receives it: object groups, properties and design components, as JS objects.

<a className="lsdoc-anchor" id="container-projection"/>

`props.data` is the form projection — its own for each React custom container, holding only what that container draws or places, so a second React container on the form gets a separate one, and a [controller](React_view_controller.md) of its own with it.

A view reads only its own container's parts. The containers share the form's current objects, sortings, filters and session, so a change of filter or current object in one container is visible in the others. A view changes its own parts through its controller's members and uses the form controller for [operations across containers](Form_and_navigator_controllers.md#across-containers).

A page may be built of several React containers laid out by ordinary `DESIGN` containers, and another module can still add to such a page from `DESIGN`. A change re-renders only the containers whose projections changed. A container in an inactive tab or in a collapsed container is not read until it is shown, unless a part of the form that is shown reads the same ([A hidden view](React_form_behavior.md#hidden-view)).

### Entries, parts and nodes {#parts}

Every property, group and container the projection includes is an object in `data`: read a value as `.value` and its attributes as sibling fields, and read a list property's column attributes at `data.<group>.<prop>`. A container's entries for properties and components are design data: each of them is there from the start, and whether the form shows it now is its [`hidden`](#display-options) field, never whether it is there.

`data` contains a group when the view draws a part of that group. The node of a group or [tree](React_trees_sortings_selection.md#trees) contains the data for each part the view draws. The view's controller has the members for the parts it can change.

| Component | Part | Node |
| --- | --- | --- |
| The group's grid, `GRID(<group>)`, or its tree, `GRID(TREE <tree>)` | The rows and the current object | `data.<group>` |
| `ORDERS(<group>)` or `ORDERS(TREE <tree>)`, by default the corresponding `GRID` | The [sortings](React_trees_sortings_selection.md#orders) in priority order (`orders`) and the names and captions of sortable properties (`orderProperties`) | `data.<group>` or `data.<tree>` |
| A panel property — one the platform draws where the view places it | The property — one the platform draws as the [entry that labels it](React_platform_components.md#placing) (the entry of an action the platform draws only indicates its `kind` and whether the form shows it: the platform displays its caption and image on its button) | `data.<group>`, or `data` itself for the empty group |
| What `FILTERS(<group>)` holds | The [user filters](React_filters_and_toolbar.md#filters) | `data.<group>` |
| `FILTERCONTROLS(<group>)` | The [filter controls](React_filters_and_toolbar.md#filter-controls) | `data.<group>` |
| `FILTERGROUP(<filterGroup>)` | A [filter group](React_filters_and_toolbar.md#filter-groups) | `data.<group>` |
| A property's filter, `FILTER(<property>)` | The [filter](React_filters_and_toolbar.md#property-filters)'s condition | `data.<group>`, under `filter` |
| `TOOLBARSYSTEM(<group>)` | The [toolbar](React_filters_and_toolbar.md#toolbar) | `data.<group>` |
| The tree, `GRID(TREE <tree>)` | The [tree](React_trees_sortings_selection.md#trees)'s current row and the command to open its current node | `data.<tree>` |
| What `FILTERS(TREE <tree>)` holds, `FILTERCONTROLS(TREE <tree>)`, `TOOLBARSYSTEM(TREE <tree>)` | A [tree](React_trees_sortings_selection.md#trees)'s user filters, its [filter controls and toolbar](React_filters_and_toolbar.md#tree-toolbar) | `data.<tree>` |

Only the view that receives `orders` and `orderProperties` has the [`orders.change(...)` member](React_trees_sortings_selection.md#orders-change).

A group in `PANEL`, `TOOLBAR` or `POPUP` view has [a node without rows](#node-without-rows). The platform shows no sortings, user filters, filter controls or toolbar for it.

`data.<group>.properties` names every PROPERTY entry this node contains, shown or not, in the form's order — not everything on the node, which also holds what the projection itself defines (`list`, `byKey`, `keys`, `options`) and is known by name rather than discovered.

#### A component's place {#component-place}

A component's place is found by walking up from its container: a React custom container is the answer, and a container with a view of its own — `custom = NULL`, or a custom of its own — ends the walk, since that view draws everything under it. Whether the component itself has one decides only which entry it has there — its content, or the [entry that labels it](React_platform_components.md#placing) — never where.

So a `MOVE` of a panel property is what decides which engine draws it: inside a custom container React draws it from `data`, outside one the platform draws it where it now stands and it leaves `data`.

A property's component is in one container only, so a form-level property two containers show is added twice, under two aliases, one in each container.

A container with a `custom` of its own inside what a React component draws — another React component, an HTML template, `''` — is not drawn by that component: it is drawn by its own view, and the outer component places it like any other [child the platform draws](React_platform_components.md#placing). So is a table, a toolbar, filter controls, a sorting editor, a filter group or a property's filter with a [React component of its own](React_component_views.md#component-views).

#### A node with rows {#node-with-rows}

When a view draws the rows of group `g`, `props.data.<g>` contains `properties` and the following fields. This happens when the grid is inside the React container and neither the grid nor an intervening container has its own view.

- `list` is the array of rows in display order. The number of rows is `list.length`.
- `byKey` maps a row's key string to the same row object. `byKey` is keyed by application data, so it is built with NO prototype: a row whose key is the string `__proto__` is an ordinary entry in it, and `byKey.hasOwnProperty` and the other `Object.prototype` methods are not there to call — read it as `byKey[k]`, and test with `k in byKey` or `Object.keys(byKey)`.
- `keys` is the array of those key strings in the same order.
- `options` is the group's own [display options](#display-options).

Wherever the view draws the rows, `list`, `byKey` and `keys` are all present: they are empty while the group has no rows — before its first rows arrive, say — so the view reads `props.data.<g>.list` directly without guarding a missing field.

For [row rendering](React_rendering.md#rendering-rows), the grid's `SHOWIF` is reflected in `data['GRID(g)'].hidden`. A tree has one [entry](#option-locations) for all its groups, `data['GRID(TREE t)']`.

Each row contains:

| Field | Meaning |
| --- | --- |
| `key` | A stable public id for the row — use it as the React key |
| `current` | `true` in the current row of the group; absent in the others |
| `<integrationSID>` | Each list property, an object `{ value, ...cell attributes }` keyed by the property's integration SID — read its value as `.value`. For a property [grouped in columns](React_trees_sortings_selection.md#columns), the field holds one cell per column, keyed by `column.key` |
| `objects` | An opaque row handle the controller uses to address the row |
| `objectValues` | [Values of the row's objects](Form_and_navigator_controllers.md#row-identity-contract) |
| `background`, `foreground`, `selected` | The row's own [display options](#display-options): its background and text colors and whether it is selected |

#### A node without rows {#node-without-rows}

Where the view does not draw the rows, a panel property can use `list`, `byKey`, `keys` or `options`. Where the view does not draw the sortings, a property can use `orders` or `orderProperties`, even in the grid if another view draws `ORDERS(g)`.

In `PANEL`, `TOOLBAR` or `POPUP` view the server sends only the group's current object. Wherever the group's node appears, even in the container holding its grid, it has no `change(row)`. Alongside the panel properties and filter groups, `current` holds the current object with the fields of a row — `key`, `objects` and `objectValues` — or `null` if there is none.

A group **no part of which** the view draws is absent from `props.data` altogether (`props.data.<g>` is `undefined`): a container merely standing beside a platform-drawn grid gets nothing, and neither does one that only frames it (`MOVE GRID(g) { custom = NULL; }` — there the platform draws the rows, so the container gets the [entry that labels what it places](React_platform_components.md#placing) and no rows; one that holds `FILTERS(g)` as well gets the group's [user filters](React_filters_and_toolbar.md#filters)).

Asking [`<List>`](React_rendering.md#rendering-rows) for rows that are not there is a mistake in the view, and it throws: the view shows the reason in its place and in the console.

#### Properties and actions {#properties-and-actions}

A group's panel properties are members of the group node in the container each property itself is in, keyed by integration SID. The top level of `props.data` is the node of the empty group (the form level): each property of the empty group is a member of `props.data` directly, under its integration SID. A list property's column attributes are a member of the group too, at `data.<g>.<prop>` — one entry per column — while its per-row value and cell attributes are on each row. For a list property grouped in columns, the group node has one entry for the property, with its columns in `columns`. A group's node holds both kinds of entry, so each says which it is in `kind`: `column` for a list property's column entry, `panel` for a panel or empty-group one — whoever draws the property, React or the platform. A component that reads a node's entries tells its columns by it.

Actions React draws are projected the same way as properties — an action drawn on a group is a field of each row (a list action) or of the group node (a panel action), an object of its attributes like a property, so `controller.<group>.<action>.exec(row)` runs it (a panel action's `.exec()` takes no row). It has no value: its cells and its entry carry no `value`, and its entry no `type`. What says it is an action is `action: true` — on the column entry `data.<g>.<action>` of a list action, on the entry itself of a panel one. An action the platform draws has only its entry, and the platform's button runs it.

#### `COLUMNS` and coinciding names {#columns}

A property [grouped in columns](React_trees_sortings_selection.md#columns) (`COLUMNS`) is projected under one integration SID.

A form that projects a property grouped in columns in the rows of a tree group is rejected when built. The error identifies the property. One in the panel of a tree group is projected as any panel property. A form that projects a property grouped in columns by a lower group of a tree is rejected too: a row of such a group is identified together with the rows of the groups above it, and a column does not name them.

Where a name does not single out one property in a view, the form is rejected the same way: two properties of a projected group may share an integration name only when their entries are in different containers, and each view then means the one its own node contains. Within one container they may not, because one entry and one member cannot stand for two properties; nor anywhere, one drawn by the platform included, when a view draws a part that names a property of the group ([Reserved names](#reserved-names)). Give one of them an explicit `EXTID`.

#### Paged reading {#paged-reading}

`list` contains the rows read — [up to three pages](Object_blocks.md#pagesize), not necessarily all rows of the group. The view type of a group rendered by a React container remains the table, and the group is read page by page, but since the table itself is not displayed, the page size is not adjusted to the visible rows — the server default page size (50 objects) applies, so `list` holds up to 150 rows.

For a view that shows all rows of the group — a calendar, a board, a map — specify the `PAGESIZE 0` option (read all objects) in the [`OBJECTS`](Object_blocks.md) block. With any other page size, `list` can contain all rows when the form opens and only some of them later, for example after the changes are applied.

The number of rows read is `list.length`, not how many rows the group's filters admit, so under paged reading the projection alone does not give that number.

### Values {#values}

A property's `value` is converted to a JS value depending on the property's class:

| Property class | JS value |
| --- | --- |
| `BOOLEAN` | `true` / `false` (`false` instead of `NULL`) |
| `TBOOLEAN` | `true` / `false` / `null` |
| numeric classes | number |
| user classes | number — the object's internal id |
| date and time classes | `Date` |
| interval classes | string `<from>.<to>` |
| `COLOR` | string `#rrggbb` |
| `JSON` | parsed JSON value |
| file classes | string with a download link |
| images | string with the image address or HTML |
| other classes | string |

A string property whose integration SID is `image` is given as the HTML of the image its value names (an icon class, an application image file, or an HTTP(S) URL), as in other custom views. A property with a [selection](#select) — given with `SELECT` or built by the platform by itself — is given its options instead.

Except for `BOOLEAN`, a `NULL` value is converted to `null`.

An interval's bounds are milliseconds since 1970: a bound of an `INTERVAL[ZDATETIME]` is the moment itself, while the other interval classes keep their date and time as those of UTC — `new Date(from).getUTCDate()` is the day an `INTERVAL[DATE]` starts on, and the times of an `INTERVAL[TIME]` are on 1 January 1990. [Values passed back to the platform](Form_and_navigator_controllers.md#value-formats).

### Reserved names {#reserved-names}

The reservation depends on what a row or a node contains:

| Where | Reserved |
| --- | --- |
| A row | `key`, `current`, `objects`, `objectValues`, `background`, `foreground`, `selected` — on a row of a [tree](React_trees_sortings_selection.md#trees) also `parent`, `hasChildren`, `expanded`, `loading` |
| A group's node, wherever it is | `properties`, `change` |
| The node of a group in `PANEL`, `TOOLBAR` or `POPUP` view, wherever it is | `current` |
| A group's node where its rows are drawn | `list`, `byKey`, `keys`, `options`. Outside a tree also `viewFilters`, `selectAll`, `copy`, `paste`. In a tree also `expand`, `collapse`, `toggle`, `expandAll`, `collapseAll` |
| The node of a group outside a tree where `ORDERS(<group>)` is drawn, by default where `GRID(<group>)` is drawn | `orders`, `orderProperties` |
| The node of a group in `LIST` view where `FILTERS(<group>)` is | `filters`, `filterProperties` |
| The node of a group in `LIST` view where `FILTERCONTROLS(<group>)` is | The names of the [filter controls](React_filters_and_toolbar.md#filter-controls): `addFilter`, `applyFilters`, `resetFilters`, `filtersPending`, `filtersManual` |
| The node of a group in `LIST` view where `TOOLBARSYSTEM(<group>)` is, unless the design hides it (`visible = FALSE`) | The names of all the [toolbar](React_filters_and_toolbar.md#toolbar)'s buttons, whatever the design's `show…` flags say: `manual`, `updatePending`, `update`, `filterControlsVisible`, `listView`, `listViews`, `getStatistics`, `export` |
| A group's node where `FILTERGROUP(<filterGroup>)` is | The [filter group](React_filters_and_toolbar.md#filter-groups)'s own name, as a property's |
| A group's node where a property's filter, `FILTER(<property>)`, is drawn | `filter` |
| The top level, where the node of the empty group is the controller itself as well | What the [controller](React_view_controller.md) includes beside its members: `form`, `batch` |

The [tree's own node](React_trees_sortings_selection.md#trees) reserves `current` and `expandCurrent` where the view draws the rows. It reserves `orders` and `orderProperties` where the view draws `ORDERS(TREE t)`, by default where it draws `GRID(TREE t)`. The user filters, filter controls and toolbar of the tree also reserve their names on this node where the view draws them.

`__proto__` is reserved as a field name on every row and node. Assigning to it replaces the object's prototype. For a property grouped in columns, `__proto__` can be a column key. There is no `meta` object anywhere.

The form fails to build if a projected integration SID is reserved or two items have the same name at one level of the projection. If React draws a group's rows, `ORDERS`, user filters or toolbar with statistics, property names must also be unique across that group, including properties the platform draws. [Sortings](React_trees_sortings_selection.md#orders), [conditions](React_filters_and_toolbar.md#filters) and the [toolbar](React_filters_and_toolbar.md#toolbar)'s `getStatistics` identify a property by its name in the group. Rename the property or give it an explicit `EXTID`.

At the top level, group SIDs, names of trees with a projected part and properties of the empty group share the controller's namespace. For example, a group and a form-level property can both be named `total` only in separate projections. Within a group a property cannot take the name of a member reserved on that node.

A property such a container draws or places has to have a name at all - the view reaches it by that name alone, its entry and its `<Platform>` alike: one declared `NOEXTID` is rejected the same way - give it an `EXTID`.

A name that is empty or contains a dot is rejected too — a qualified name, `o.note`, is split at its last dot —, and so is a group of several objects with no name of its own, `OBJECTS (d = X, t = Y)`, wherever the view includes a part of it: its SID joins the objects' names with dots, so name it, `OBJECTS pair = (d = X, t = Y)`.

A property or action the platform draws is named as any other, and all of this holds for it.

### Projection reading {#reading}

The component reads the projection in one of two ways, and the choice is about who re-renders when data changes.

`props.data` is the whole snapshot. The component re-renders — with a new `data` — whenever anything in its scope changes, and renders everything it draws from the new snapshot. For a small view this is sufficient: no hooks, a plain function of the data, and [`OrderBoard`](React_views.md#the-component) is written this way. It is also how the scope is read as a whole — its top-level entries enumerated, the containers read. `useData()` with no selector returns the same snapshot.

`useData(selector)` subscribes the component to part of the projection: it re-renders only when the reference of `selector(data)` changes — so the selector must return something the projection already holds (a group node, a row, an entry, a value), never a new object or array built inside it, which would differ on every read and re-render without end.

Because of structural sharing — an unchanged node, row or entry keeps its previous reference — this is what lets a component re-render only when what it reads changes: a component subscribed to a group node (`useData(s => s.o)`) does not re-render on changes to the rest of the scope, a row component subscribed to its own row (`useData(s => s.o.byKey[rowKey])`) does not re-render on changes to the other rows.

The root is the exception: the platform passes it a new `props.data` on every change, so it re-renders whatever it subscribes to, and what it renders below it skips the render only when it is memoized (`React.memo`) and does not receive `data`.

`useController()` returns the same `controller` the root receives as a prop — its identity never changes throughout the root's lifetime, so it is safe in dependencies and closures, and passing it down as a prop is equally fine.

`useData` and `useController` read whatever root the component is mounted under, regardless of whether that root belongs to a form. `Platform` and `usePlatform` place a view the platform draws itself, so they serve a form container and a [navigator window](React_windows.md#navigator-window) alike. [Row rendering helpers](React_rendering.md#row-helpers) require a form projection with rows.

### Display options {#display-options}

For every property drawn on a form the platform computes semantic options that determine how it is shown — its caption, image, background and text colors, whether it is read-only or disabled, its comment, the text shown in an empty cell, its tooltip. They come from the property's design and from the data-dependent options of the [properties and actions block](Properties_and_actions_block.md) (`HEADER`, `IMAGE`, `BACKGROUND`, `FOREGROUND`, `READONLYIF`, `OPTIONS` and the rest), so an option that depends on the data is recomputed per row.

Native element classes and fonts are not projected: a React component owns its CSS. A table property's column carries how the platform's grid lays it out — its [width and alignment](#column-layout) —, so a view that draws a table need not state them again. `background` and `foreground` are projected — they are `BACKGROUND` / `FOREGROUND` highlighting, a data-dependent business signal, not a theme the component's own CSS should own.

Nor is what only the platform's own editor and layout use: the wrapping and clipping of text (`wrap`, `ellipsis`, `collapse` and their caption counterparts), heights (`valueHeight`, `charHeight`), the layout of a panel property's caption and comment, the editor's options (`inputType`, `changeOnSingleClick`, `notSelectAll`, `clearText`) and a grid's `quickSearch`. A view that needs one of them states it itself.

#### Option locations {#option-locations}

For a property the React container draws itself, the semantic result is projected into `data` as sibling fields of the property's value, so the view does not have to recompute it.

The projection follows what an option describes — a whole column, one cell, or the row:

| Where | What it holds |
| --- | --- |
| `data.<g>.<integrationSID>` | For a property shown in the table — its column attributes, one entry for the whole column: `caption`, `image`, `footer`, `comment`, `tooltip`, `defaultValue`, and `hidden` while the form hides it |
| `data.<g>.list[i].<integrationSID>` | One cell of a table property — its `value` for that row and the cell attributes computed for that row: `readOnly`, `disabled`, `background`, `foreground` and the rest |
| `data.<g>.list[i]` | The row's own options, direct on the row: `background`, `foreground`, `selected` |
| `data.<g>` | `options` — the group's custom options, where the view draws its rows; `properties` — the property entries this node contains, shown or not |
| `data.<integrationSID>` | A property of the empty group — its `value`, its attributes, and `hidden` while the form hides it; one the platform draws — the entry that labels it, with no `value` |
| `data.<componentSID>` | The entry of every other component this view draws or places: its `caption` and `image` when it has them, and `hidden` while the form hides it, keyed by its design component identifier, always at the top level, whatever it is nested in |

`data.<g>.<integrationSID>` holds, for a panel property of the group, the property's `value` and its attributes, read for the current object, and `hidden` while the form hides it. While the group has no current object the `value` is empty and the entry stays, as in the platform's own panel. For a property the platform draws, it holds [the entry that labels it](React_platform_components.md#placing), with no `value`.

When the view [places](React_platform_components.md#child-entry) a panel or form-level property, its entry can contain only `kind`, `caption`, `image`, `comment` and `hidden`. The entry has only `kind` while the property is shown without a caption, image or comment. For a placed action in either location, the only fields are `kind` and `hidden`, since the platform displays the caption and image on the button. In a table the [per-row renderer](React_platform_components.md#live-editor) retains the whole column entry. A placed action column has no caption or image.

`data.<componentSID>` holds the entry of:

- a container, declared with `NEW` or generated like `PANEL(o)` or `TOOLBAR(o)`;
- a grid, like `GRID(o)`, or a tree, like `GRID(TREE t)`;
- a toolbar, like `TOOLBARSYSTEM(o)`;
- a property's filter, like `FILTER(name(o))`;
- any component the platform draws other than a property.

The entry is always there; a shown component with neither a caption nor an image has an empty one.

Each attribute is delivered at one point, already resolved: a property's static design value and its per-row `BACKGROUND` / `READONLYIF` / … result are combined into a single effective value before the view receives it, so the view reads an attribute directly from its entry and never merges a column base with a row override. A list property's whole-column attributes — `caption`, `image`, `footer`, `comment`, `tooltip`, `defaultValue` — are on its column node `data.<g>.<prop>`, while its per-row value and the cell attributes that can vary by row are on the cell `data.<g>.list[i].<prop>`:

```jsx
const caption = props.data.o.sum.caption;   // a column attribute, once for the column
const cell = row.sum;                        // { value, background, readOnly, ... } for this row
```

The server computes a dynamic `IMAGE` for a property once at the column key (using the current object), while an action's dynamic `IMAGE` is computed for every row. The projection preserves that distinction: a property's image is on its column node `data.<g>.<prop>`, while an action's image is on its row cell `data.<g>.list[i].<action>`.

For a list property [grouped in columns](React_trees_sortings_selection.md#columns), the column attributes are in `data.<g>.<prop>.columns` and the row's cell is `data.<g>.list[i].<prop>[column.key]`. For a panel property or a property of the empty group the view draws, each entry in `columns` holds its own value and cell attributes.

An option the platform computed nothing for is absent — a property with no `BACKGROUND` has no `background` in its cell entry — and a row the platform computed no row options for has no `background`, `foreground` or `selected`.

#### Hidden properties {#hidden-properties}

`SHOWIF` controls the property itself, and what it changes is the entry's `hidden`, never whether the entry is there. When it hides a table column, the column entry says `hidden: true`, and the column's cells stay on the rows without a `value`. When it hides a panel property or a property of the empty group, its entry says `hidden: true` and has no `value`. For a property [grouped in columns](React_trees_sortings_selection.md#columns), the projection omits a column hidden by `SHOWIF` from `columns` and its cells from the rows.

A property the form hides when it opens is `hidden` until it is first sent. Read `hidden` when a hidden property must be distinguished from one whose `value` is `null`. An entry the form shows has no `hidden` at all, as any option the platform computed nothing for is absent.

#### Option list {#option-list}

A view written for one form reads the values and what the platform computes for them: the cell attributes, `loading`, `pending`, `hidden`, `contextMenu`, `askConfirm`, `highlightDuplicate`. The other fields describe the property as the form's code does — `kind`, `type`, `action`, `valueType`, `notNull`, `echoSymbols`, `change`, `changeType`, the [column layout](#column-layout), `quickFilter` and the node's `properties` —, so such a view can leave them alone. They are there for a component that knows no form — a group's or a property's [own view](React_component_views.md#component-views), one component shared by several forms, a table drawn from whatever its entries say — and for the page's agent.

| Option | What it is | JS value |
| --- | --- | --- |
| `kind` | Which entry of its group it is: a column of the group's rows, drawn in each row, or one of the group's own, drawn once — a panel property, a toolbar's, a property of the empty group. It is on the property's entry | `column` / `panel` |
| `type` | The kind the value was converted by — `number`, `boolean`, `string`, `date`, or `json` (parsed, so the value is whatever the JSON held) | string; absent for an action |
| `action` | Whether it is an action, which the platform draws as a button. It is on the property's entry | `true`; absent for a property |
| `askConfirm` | The question to ask before a change or before running an action, where the design requests [confirmation](React_view_controller.md#confirmation) (`CONFIRM` or `askConfirm = TRUE`): the design's `askConfirmMessage`, or the platform's own. A view asks where the field is there, an empty question too. It is on the property's entry, but not on that of a column the platform draws, which has no member to call | string; absent where no confirmation is requested |
| `notNull` | Whether the form marks the property as required — the design's [`notNull`](DESIGN_statement.md#propertyprops), or a property declared with [`NONULL`](Property_options.md) —, as the platform marks its column's header and, while it can be changed, its field. It is on the property's entry | `true`; absent otherwise |
| `echoSymbols` | Whether the platform shows substitute characters instead of the value — the design's [`echoSymbols`](DESIGN_statement.md#propertyprops), for a password. A view is given the value all the same and has to hide it itself. The platform suggests no values for such a property: its `change` is never `list`, and `getValues` is refused in every mode. It is on the property's entry, but not on that of a column the platform draws, whose cells hide the value themselves; [`filterProperties`](React_filters_and_toolbar.md#filter-properties) and a [property's filter](React_filters_and_toolbar.md#property-filters) say it too | `true`; absent otherwise |
| `valueType` | The class of the property's value, as the language spells it: `NUMERIC[14,2]`, `DATE`, `DATETIME`, `TIME`, `TBOOLEAN`, `COLOR`, `HTMLTEXT`, `LINK`, the name of a custom class, and so on — what `type` does not tell apart: the scale of a number, the kind of a date, a three-state logical, a color, a link, a file. It is on the property's entry | string; absent for an action |
| `change` | What a change of the property is — the call a view makes for what the platform's cell does on it: `input` — a value given with `change(value)`; `list` — a value typed against the list of values the platform suggests, looked up with `getValues(text, {mode: 'change'})` and given with `change(value)`; `exec` — the change run with no value, `exec()`: a form opened, an action run (including one that asks for a value, which the user enters in a modal dialog). For a property [grouped in columns](React_trees_sortings_selection.md#columns), `change` and `exec` take `column` after the row, and `getValues` takes it in the options. A property edited with `WAIT` whose change takes a value says `input`, as its list is not sent in advance. It is on the property's entry, but not on that of a column the platform draws, which has no member to call | string; absent for a property with no change |
| `changeType` | The kind of the value `change` takes where it is not the property's `type`, named as `type` names it: of a property shown by one value and changed by another — the name of an object, changed by its id (`number`). It is on the property's entry, but not on that of a column the platform draws, which has no member to call | string; absent where `change` takes a value of the property's `type`, for a [selection](#select), whose `change` takes its options, and for an action |
| `contextMenu` | The events of the property's context menu, in their order: each `{event, caption}`, run by `exec(row, {event})` — its actions (`ON CONTEXTMENU`), and the platform's own `groupChange` and `editObject` where the platform's menu offers them. A value the event asks the user for is entered in a modal dialog, as for `exec`. It is on the entry of a property the view draws. For a property [grouped in columns](React_trees_sortings_selection.md#columns), run the event with `exec(row, column, {event})` | array; absent where there are none |
| `hidden` | Whether the form hides the property now — by its `SHOWIF`, or by the `SHOWIF` of a container above it. It is on the property's entry — the column entry of a table property, the entry itself of a panel or empty-group one — and never on a cell | `true`; absent while the form shows it |
| `loading` | Whether a change of the cell still waits for the server's answer, whoever sent it — this view, through the property's member (`change` or `exec`, in a batch or outside one), or another part of the form | `true`; absent otherwise |
| `pending` | Whether the server holds the property's values back: it does not read them while the form does not show what draws them, or while the group's manual update defers its changes. The values the view has — none before the first reading, a change of its own included — stay until the server reads them, and may not be current. It is on the property's entry — the column entry of a table property, the entry itself of a panel or empty-group one — and never on a cell | `true`; absent otherwise |
| `caption` | The property's caption | string |
| `image` | The property's image | string with the image HTML |
| `footer` | The column's footer value | converted like a cell value of the footer's own type, which may differ from the column's: `type` and `valueType` describe the column, not its footer |
| `readOnly` | The cell is read-only: as delivered by `READONLYIF`, and where it delivers nothing, for a property that is `READONLY` on the form or has no change at all. Absent otherwise | `true` / absent |
| `disabled` | The cell is disabled: as delivered by `DISABLEIF`, and where it delivers nothing, for a property that is `DISABLE` on the form. Absent otherwise. One cell never contains both `readOnly` and `disabled` | `true` / absent |
| `background`, `foreground` | The background and text colors of the cell | string with a color |
| `comment` | The comment shown next to the value | string |
| `placeholder` | The text shown in an empty cell | string |
| `pattern` | The pattern the value is displayed with | string |
| `regexp`, `regexpMessage` | The regular expression the entered value is checked against, and the message shown when it does not match | string |
| `tooltip`, `valueTooltip` | The tooltips of the property and of its value | string |
| `options` | The property's custom options | parsed JSON value |
| `defaultValue` | The value editing starts with | string |
| `select` | What a [selection](#select) adds — its options and how it selects. It is on the cell of a table property, and on the entry itself of a panel or empty-group one | object |

`type` describes the property rather than one of its values, so it is with the column attributes, on the property's entry: `data.<g>.<prop>.type` for a table property, and the entry itself for a panel or empty-group one. A cell does not contain it, nor do the other fields that describe the property — `kind`, `action`, `valueType`, `notNull`, `echoSymbols`, `change`, `changeType`, `askConfirm`, `contextMenu`. Of a [selection](#select), `type` is `string`: its `value` is made of the views of its options, which are text, as the platform's own element shows them.

`loading` is on the cell of a table property, and on the entry itself of a panel or empty-group one. An action's cell says `loading` while the action runs, and the entry of the form's Refresh button while the [form waits for the server](React_form_behavior.md#form-loading).

Of these options, `caption`, `image`, `footer`, `comment`, `tooltip`, `defaultValue` and `pending` are the column's own attributes, on the column node `data.<g>.<prop>` — one per column, beside `type`. The rest (`background`, `foreground`, `readOnly`, `disabled`, `placeholder`, `pattern`, `regexp`, `regexpMessage`, `valueTooltip`, `options`, `select`, `loading`) are cell attributes, on each row's cell `data.<g>.list[i].<prop>` next to its `value`. The row itself contains `background` and `foreground` — the colors of the row as a whole — and `selected`, which is `true` while the row belongs to the selected range and absent otherwise — directly, not inside any property entry.

```jsx
function Row(props) {
    const r = props.row;
    const sum = r.sum;              // { value, readOnly, disabled, background, foreground, ... }
    return (
        <div className="order" style={{ background: r.background }}>
            <span>{r.number.value}</span>
            <input value={sum.value} readOnly={!!sum.readOnly} disabled={!!sum.disabled}
                   style={{ background: sum.background, color: sum.foreground }} />
        </div>
    );
}
```

#### Column layout {#column-layout}

The column entry of a table property `data.<g>.<prop>` also carries how the platform's grid lays the column out — its design resolved as the grid resolves it:

| Option | What it is | JS value |
| --- | --- | --- |
| `width` | The width of a value: `valueWidth`, else `charWidth` characters, else the default of its type | string, a CSS length that follows the font, as the grid's does |
| `flex` | The share of the free width the column takes (`flex`) | number; absent where it takes none |
| `sticky` | The column stays in sight while the table is scrolled sideways (`sticky`) | `true`; absent otherwise |
| `align` | The alignment of the value: the design's `valueAlignmentHorz`, else its type's — a number to the end, a logical to the center | `center` / `end` / `stretch`; absent for `start` |
| `focusable` | The grid's keys skip the column (`focusable = FALSE`) | `false`; absent otherwise |

```jsx
function HeaderCell({ column }) {
    return <div className="header-cell"
                style={{ width: column.width, flexGrow: column.flex || 0, display: 'flex', justifyContent: column.align }}>
        {column.caption}
    </div>;
}
```

A panel property's entry carries none of them: a panel is laid out by its containers. The entry of a column the platform draws in each row ([`NOCUSTOM`](React_platform_components.md#live-editor)) carries all of them but `focusable`: the view lays out the cell the platform's editor is placed in, and its keys do not stop on that column.

The column entry of a table property the view draws also says what the platform's grid does on the column:

| Option | What it is | JS value |
| --- | --- | --- |
| `quickFilter` | What typing on the column filters by, where it is not the column itself: the property the design names for it (`QUICKFILTER`), as the table's [`filters`](React_filters_and_toolbar.md#filters) name it — a grid's by its integration SID, a tree's by its group's name and its own | string; absent where typing filters by the column, or where `filters` cannot name the property |
| `highlightDuplicate` | The grid shows a cell apart where its value is the one of the row above: the property's design, else the user's setting, as the server resolves it. The platform compares the values as the server sends them; a view compares the values it is given | `true`; absent otherwise, and on a tree's column, as the platform's tree shows none |

A value is written as text and read back from it as the platform's grid does by the property's member: `format(value[, row[, column]])` returns the text the grid shows for a value — by the class of the value, the cell's `pattern` and the user's date, time and number formats —, `parse(text[, row[, column]])` the value a text is read as for a change of the cell — by the class a change of the property takes and the cell's `pattern`, as a pasted text is read —, in the shape `change` takes, an empty text being `null`. A text that class cannot read is refused, and so is `parse` of a property with no change. Neither is there for an action, for a [selection](#select), whose value is already the text of its options, nor for a file, which the grid shows as no text. Without a row they take the cell of the current object:

```jsx
const text = controller.o.sum.format(row.sum.value, row);   // '1,234.50', as the grid shows it
controller.o.sum.change(controller.o.sum.parse(input, row), row);
```

For a property [grouped in columns](React_trees_sortings_selection.md#columns), pass the column after the row, as in `change`.

### A selection {#select}

A property given `SELECT` in the `FORM` is shown as a choice among all its possible values: the objects a link can point at, by their view (the statuses an order can have, by their names), or, for a [selection of several values](../paradigm/Interactive_view.md#multiselect), the objects that can be checked (the tags of an order). Inside a container a React component draws, the component draws such a property itself, and the property's entry contains all its options at once:

```lsf
FORM orders 'Orders'
    OBJECTS o = Order PANEL
    PROPERTIES(o) number READONLY, nameStatus SELECT, tags SELECT
;

DESIGN orders {
    NEW card FIRST { custom = 'OrderCard'; MOVE BOX(o); }
}
```

```js
data.o.nameStatus = {
    value: 'New',              // the value of the option picked
    type: 'string',
    select: {                  // what SELECT adds
        list: [                // all the options, in their order
            { key: 581, value: 'New', selected: true },
            { key: 583, value: 'Done' },
            { key: 584, value: 'Lost' }
        ]
    }
}
data.o.tags = {
    value: 'red',              // the property's own: the values of the options checked, joined
    type: 'string',
    select: {
        multi: true, separator: ', ',
        list: [{ key: 577, value: 'blue' }, { key: 576, value: 'green' },
               { key: 575, value: 'red', selected: true }]
    }
}
```

`select` is what `SELECT` adds to the entry, in one field. Each option of its `list` has:

- `key` — the id of the object it is (of an option of several objects, as a selection over a group by several objects has, a string of their ids), the same while the option is there, which keys it in React;
- `value` — the view it is shown by, a text;
- `selected` while it is picked.

Of one value, the entry's `value` is the value of the option picked; with nothing picked no option is `selected`, and `value` is `null`. The value of the option picked is the property's own value, except where an explicit change lists the options by another view than the property's: with `nameStatus(o) = name(status(o))` changed by `INPUT s = status(o) LIST code(s)`, `value` is `code(status(o))`.

Of several values, `select.multi: true`, `value` is the views of the options checked, in the list's order, joined by `select.separator`, and `null` with none checked. For the usual `tags(o) = GROUP CONCAT name(t) IF in(o, t), ', ' ORDER name(t), t` this is the property's own value; where the property is something else over the options — an expression over the `GROUP CONCAT` (`upper(tags(o))`), an `OVERRIDE` —, it is still the options checked, joined: `'green, red'` while the property has `'GREEN, RED'`.

`select.separator` is the separator of its `GROUP CONCAT` where it is a literal, not to be localized, of an `OVERRIDE` of several the one they all join by, and a comma, `', '`, otherwise — where it is computed or localized, or the `OVERRIDE` joins by different ones.

`select.notNull: true` says the value has to be there, so a view offers no way to clear it. For the selection's element type, see [`SELECT`](Properties_and_actions_block.md#options).

For a column, `select` is on each row's cell, `row.nameStatus.select`: what is picked is each row's own. The view of an option is drawn with [`<Caption>`](React_rendering.md#caption): it may be HTML.

The property is changed by what is picked, with its member's `change`:

- Of one value, `change` takes an option — an element of `select.list`, or its value: `change('Done')` —, and `null` clears the value; a value that has to be there is not cleared. The option picked already changes nothing, and nothing is sent.
- Of several values, it takes their value, as `value` has it — the views joined by `select.separator`: `change('green, red')` —, or the array of the options checked from now on, elements of `select.list` or their values: `change(['red', 'green'])`; `null` and `[]` uncheck all of them, and so does `''`.
  - A value that splits back into views more ways than one — a view with the separator in it, or one that joins with it at its edge, or an empty separator — is refused: pass the array then.
  - An option alone — an element of `select.list` — is checked or unchecked: the opposite of what the cell shows now, a pick not answered yet included.
- A value no option has is refused — the form's filters may leave an option out —, and so is a value several options have — options may share a view —: pass the option itself then.

A pick is sent as the platform's own element sends it, one option at a time, picked or no longer: the link is written — `status(o)` gets the status picked —, and for a selection of several values the condition of each option checked or unchecked, `in(o, t)`. A call that checks and unchecks several options sends them in one request, the checks first.

The view shows the pick at once — in `select.list` and in `value` —, the cell says `loading` until the answer, and the answer brings the options read again. In a [batch](Form_and_navigator_controllers.md#batch) a pick goes with the rest.

A selection's column is copied and pasted by its value, as text, as the column of a property with no selection is: the cell copied gives its `value`, and a value pasted into it — `controller.o.paste('Done')` — changes the property's own value, the status of that name, through the property's change, with no option named. F3 over the conditions a view draws compares the column with that value too ([Custom filter panel](React_filters_and_toolbar.md#custom-filter-panel)), of a selection of one value only.

Where `value` is not the property's own value, the current cell copied gives `value`, while the selected rows copied give the property's own value, and F3 compares the property's own value with `value`, so it may leave no rows. Where the property is a `COLOR` or an `INTERVAL`, F3 on a cell with an option picked fails with an error and states no condition.

The options are read and sent as a value is: when the form is opened, and again whenever what they depend on changes — their views, which objects they are, what is picked — or the current object or the rows do; each time the cell's options come whole. Where the platform's own element is given only the options picked and looks the others up by the text typed — over many options —, a view is still given all of them, except of a selection of several values given by `SELECT 'input'` in the rows of a group's [`CUSTOM`](Object_blocks.md).

The platform also builds a [selection element](../paradigm/Interactive_view.md#select) by itself, with no `SELECT` written — for a link with a unique view or a [selection of several values](../paradigm/Interactive_view.md#multiselect) —, and a property a React component draws gets that selection where the platform's own view of it would: its entry has the options as with `SELECT`, so a form is shown and changed alike whoever draws it. A selection of several values over more options than a drop-down list holds, whose options the platform's element looks up by the text typed, is the exception: a view would be given all of them, so it gets no selection there and draws the value. The rows of a group whose [`CUSTOM`](Object_blocks.md) names a React component get none: the server does not tell such a component from a JS view of the group's rows, which draws the value as it is — write `SELECT` there. `NOSELECT` gives the property no selection.

The design's `select` always names an element of the platform's, so it goes with `custom = NULL`. With `NOCUSTOM` — `PROPERTIES(o) nameStatus SELECT 'buttonGroup' NOCUSTOM` — the platform draws its own element of the selection, and the component places it with `<Platform name/>` like any [child the platform draws](React_platform_components.md#placing), per row in the rows it draws.

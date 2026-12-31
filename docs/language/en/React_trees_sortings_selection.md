---
slug: "/React_trees_sortings_selection"
title: 'Trees, sortings and selection in React'
---

A [React view](React_views.md) reads the state of the parts it draws from `props.data` and changes it through `props.controller`. The view that draws the rows can expand and collapse [tree](../paradigm/Interactive_view.md#tree) nodes, select rows and columns, and copy and paste selected cells. By default it also controls the [sortings](#orders).

### Trees {#trees}

#### Tree rows {#tree-rows}

A group of a tree is projected like any other group: what a container has of it is what its own components put there,
and where the TREE's rows are drawn that is `list`, `byKey`, `keys` and the rows themselves.
For properties grouped in columns, the [restrictions on `COLUMNS`](React_projection.md#columns) apply.
Each of those rows says where it sits in the hierarchy:

```js
{
    key, current, objects, ...cells,
    parent,       // the key of the row it hangs under
    hasChildren,  // whether it has children, loaded or not
    expanded,     // whether it is open
    loading,      // true while its children are being loaded
}
```

Each field a row of a tree adds is reserved where the tree's rows are drawn, as `key` is: a property drawn on such a
row may not take its name.

`parent` is the key of the row this one hangs under, `null` at the top of the tree; it points into whichever group that
parent belongs to (a tree's rows are keyed by the whole path down to them, so the keys of its groups do not collide). It
is written the way a `key` is, so `row.parent === parentRow.key` holds rather than merely looking alike.

Rows arrive under a loaded parent, so the parent
a row names is usually there — until something excludes it: a filter on an upper group excludes the parent row while its
children stay (the server keeps sending them), and from then on `parent` can name a row this client does not have. So a
view that indexes rows by key must decide what to do with a row whose parent it cannot find, rather than assume the
lookup succeeded.

A view finds a row's ancestors the same way, following `parent` through the `byKey` of the group
the parent belongs to, and stopping at a parent it does not have; the depth a row is indented by needs no such walk, as
it comes from drawing the tree from its roots down.

`hasChildren` is what the server reports the node has, loaded or not — not a design attribute, but the tree's current
state.

`expanded` says the node is open: its children are loaded — or a view asked to open or close it and the rows of the
answer have not arrived yet, and then it says what was asked, as a changed value is shown before the answer and as the
platform's own tree turns its expander glyph at the click. It is current state as well.

A node is closed at once, while its children stay in `list`
until the server's answer removes them, so a view that draws a node's children only under an `expanded` node hides
them at once. Only a node with children opens: one whose `hasChildren` is false stays closed, as it does in the
platform's tree.

If an expand or collapse request fails without updating the rows, `expanded` keeps the requested state until the server sends rows for the node's group or the immediately following group in the tree in response to that request or a later one.

`loading` is `true` while the node's children are being loaded: a view asked to open it, and the rows of the answer
have not arrived — as a cell's `loading` says a change of it waits for its answer. Closing a node loads nothing, and
neither does opening one whose `hasChildren` is false; the field is absent but while it is `true`.

Rows arrive as the tree is opened — past the roots, a group of a tree returns only the rows under nodes that are
currently expanded, which is why, before anything is opened, its lower groups project an empty list.

A row of a group below contains the path to its ancestors, so a row made current — through `change(row)`, or by the server —
makes the rows on that path current in their groups as well. `current` follows the path up, as the platform's tree
selects one node. The groups below it have no current row — the server clears their current objects when a row above is
chosen. No row in those groups has `current` until a row is chosen there again.

#### Expansion and collapse {#expand-collapse}

`controller.<g>.expand(row)` / `.collapse(row)` / `.toggle(row)` open and close one node: a node is a row of a group, so
they are the group's. Each takes a row (the row, its `objects` handle, or its key) and returns the `Promise` of its request: the row's
`expanded` changes at once, and its children arrive as rows. `toggle` asks for the opposite of what the row's `expanded`
says now, so two toggles before the answer open the node and close it again.

`controller.<g>.expandAll()` opens every
node of the group and of the groups below it: on the tree's top group, the whole tree; on a group below, its nodes under
the nodes open above it. `controller.<g>.collapseAll()` closes the same nodes and every node below them, so a node
opened again afterwards shows its children closed. Their rows' `expanded` changes at once too.

A group outside a tree has no such members at all: the five are
installed on a group of a tree and nowhere else, and they are reserved on that group's node, as `list` is.

These methods are members of the group's node, so a container has them exactly where it has that group's rows: the tree
React draws. A tree the platform draws is opened by the platform's own expander, and no React container has node methods
for it; a view that draws its [toolbar](React_filters_and_toolbar.md#tree-toolbar) opens it through the toolbar's two buttons.

#### The tree's own node {#tree-node}

What is a tree's, one for all its groups, is on a node of the tree's own, `data.<tree>` and `controller.<tree>`, where
`<tree>` is the tree's name in the form, the `t` of `TREE t` (a tree with no name gets a generated one, so a tree a view
draws a part of is named): at the top level, beside its groups' nodes.

```lsf
FORM catalogue
    TREE t c = Category PARENT parent(c), i = Item
    PROPERTIES(c) name
    PROPERTIES(i) name
    FILTERS category(i) == c
;
```

A view gets the tree's node when it draws the rows, [sortings](#tree-orders), [user filters](React_filters_and_toolbar.md#filters), [toolbar or filter controls](React_filters_and_toolbar.md#tree-toolbar) of the tree. The names on this node are available to properties on the group nodes.

Where a view draws any part of the tree, the tree's name is taken at
the top level there, so it may not be like a group the view includes, a container or a component it projects, a property
of the empty group or a member of the controller.

Where a view draws the tree's rows, the tree's node indicates which of them is current, and has the one method that needs to
know it — no group's rows know it alone:

| on the node | member | what it is |
| --- | --- | --- |
| `current` | | the key of the tree's current row — the current row of the group whose current object was set last, by the view or by the server, as the platform's tree has its selected row —, `null` while there is none |
| | `expandCurrent()` | the current node opened, and every node under it |

`current` is written the way `key` is, so `row.key === data.t.current` holds, as `row.parent === parentRow.key` does.
It is `null` while the tree has no current row loaded: before a row is chosen, while the current node's group is on no
row, and while its row has not arrived or has gone — never the row above it in its stead. A row is made current through
its group's `change(row)`; `current` only says which, and has no member of its own.

`controller.<tree>.expandCurrent()`
reads the current node when it is called, and does nothing while there is none or while it has no children; the nodes
it opens are `expanded` at once, and `loading` until their rows arrive. Inside a
[batch](Form_and_navigator_controllers.md#batch) it goes with the batch, so the row a `change(row)` made current earlier
in the same batch is the node it opens.

### Sortings {#orders}

As after a change of the [filters](React_filters_and_toolbar.md#filters), after a change of the sortings the server
reads rows around the current row.

#### A group's sortings {#group-orders}

For a group `g` outside a tree, the view drawing the rows gets `data.g.orders` by default. If the design places `ORDERS(g)`, only the view drawing that [editor](#orders-editor) gets the list, even when the platform draws the rows.

`orders` lists the group's sortings in priority order. The array is empty when there are no sortings. Each entry has `property` and `desc`. For a property grouped in columns it also has `column`.

| Field | Meaning |
| --- | --- |
| `property` | The sorted property's integration SID — on a [tree](#trees)'s node, with its group's name, as below |
| `desc` | Whether it sorts descending |
| `column` | The column's key, for a property [grouped in columns](#columns); its `objectValues` where the key is empty too |

[`ORDER ... FROM`](FILTER_ORDER_operators.md) applies this same structure and `ORDERS ... TO` reads it, using the [form's property naming convention](Form_and_navigator_controllers.md#property-names). Neither has `column`: `ORDER` skips a sorting by a property grouped in columns, and `ORDERS` writes such a sorting without its column.

Beside `orders`, `orderProperties` lists the properties the user can sort by. Each entry is `{property, caption}`, with the same name and caption as in [`filterProperties`](React_filters_and_toolbar.md#filter-properties). A property grouped in columns has `columns` in place of `caption`, as there, but without the columns its `SHOWIF` hides; one of them can be passed as a sorting's `column`.

The list follows the order of the table's groups and, within each group, the order of the properties on the form. It omits properties with `noSort` and properties without an integration SID. A separate editor can thus offer a property even when its own view has no entry for it. The list is replaced when the table's columns a sorting can be on, or their captions, change.

A sorting identifies a property by its [name within the group](React_projection.md#reserved-names), as a [condition](React_filters_and_toolbar.md#filters) does. Even a panel property drawn in another container or by the platform appears by name and can be named in a sorting change.

#### Sorting editor {#orders-editor}

By default, `ORDERS(g)` is in no container. To place it in a separate container, add `NEW sorting { MOVE ORDERS(g); }` in [`DESIGN`](DESIGN_statement.md).

- Give the container a React `custom` to draw the editor in that view.
- Give `ORDERS(g)` its own React `custom` to project the sortings in [the component's own view](React_component_views.md#component-views).
- Set `custom = NULL` on `ORDERS(g)` to have the platform draw the editor even inside a React container.

The [standard editor](DESIGN_statement.md#selector) shows the sorted columns as buttons. Sortings it cannot show keep their places.

Once the design places `ORDERS(g)`, only this editor shows and changes the sortings in the web client. The column headers show no sort indicators, and double-clicking a header, even with Ctrl or Shift, leaves the sortings unchanged. A pivot table's own column sorting is separate.

#### Sorting changes {#orders-change}

The view that receives `orders` also gets `controller.<group>.orders.change(...)`. If the platform draws the editor, no React view gets this member.

The [form controller](Form_and_navigator_controllers.md#across-containers) can change the sortings by name with `controller.form.changeOrders('g', …)` in any of these cases.

`controller.<group>.orders.change(order)` changes **one** sorting. A sorting by a property keeps its priority when its direction changes. A new sorting goes at the end of the list. An entry without `desc` removes the sorting it names. For a property grouped in columns, these rules apply to each column separately.

`controller.<group>.orders.change(orders)` replaces only the sortings that `orders` can list, as with [user filters](React_filters_and_toolbar.md#replacing-the-list). The other sortings keep their places. The entries in the array take the places of the listed sortings in priority order. If the array is shorter, the remaining listed sortings are removed. Extra entries go after the last sorting replaced, or at the end of the list if there were no listed sortings.

`controller.g.orders.change([])` removes the sortings listed in `data.g.orders`. To remove all the group's user sortings, including those omitted from the list, call `controller.form.resetOrders('g')`.

A list naming one property twice is refused, and so is a name the group does not contain. Use `property` alone to name a property.
For a property grouped in columns, also specify `column`. The list can name different columns of the same property.
The controller refuses an unknown column or a list that names the same property and column twice.

The controller sends the group's entire list immediately. The view updates `orders` before the sorted rows arrive. A response to an earlier request leaves the change in place.

#### A tree's sortings {#tree-orders}

By default, the view drawing `GRID(TREE t)` gets the [tree](#trees)'s sortings. If the design places `ORDERS(TREE t)`, only the view drawing that editor gets them. Both lists are on the tree's own node, as are its [user filters](React_filters_and_toolbar.md#filters).

`data.<tree>.orders` lists the groups from top to bottom, with the sortings of each group in priority order. Both `orders` and `orderProperties` qualify each property name with the group name, for example `c.name`.

`controller.<tree>.orders.change(...)` goes with `data.<tree>.orders`.

A single entry changes one sorting in its group. An array replaces each group's listed sortings with the entries for its own properties. A group with no entries in the array loses only its listed sortings. `controller.form.resetOrders('t')` clears the user sortings of all groups in tree `t`.

As with user filters, the controller sends all the groups' lists in one request. The request's `Promise` is rejected if sorting fails for any group.

#### The content of `orders` {#orders-content}

`orders` describes the sorting the user can change, whoever stated it.

A **fixed** sorting is not part of it and cannot
be: `ORDERS ... FIXED`, and an `ORDERS` entry that is an expression rather than a property drawn on the form, are
applied on the server and never sent to the client at all. Neither is the implicit ordering by the group's own objects
that makes a read stable. So the rows can be ordered by more than `orders` says, and a view cannot show an indicator for
the part it is not told about.

`orders` is what the form has: its own `ORDERS` when it opens, then every list the server reports — an
[`ORDER`](FILTER_ORDER_operators.md) action's too. It is rebuilt only when that list changes: it keeps
its identity across renders in which the sortings stay the same — a change to a property value, to the rows or to the
current object leaves it as it was — so a view can compare it across renders and memoize on it.

A sorting on a property with no integration SID (`NOEXTID`), or with one its group has twice, is omitted, with a message in the console.

Passing `data.<group>.orders` back to `orders.change` keeps such a sorting in place, with its direction.

#### Properties with `noSort` {#no-sort}

`orderProperties` omits a property with `noSort = TRUE`:

```lsf
DESIGN orders {
    PROPERTY(number(o)) { noSort = TRUE; }
}
```

A view that changes the sortings through its own headers offers a sorting only by a column whose property is in `orderProperties`.

`noSort` prevents the user from sorting by a property. The form can still sort by it through a default `ORDERS` entry or an [`ORDER`](FILTER_ORDER_operators.md) action. This sorting appears in `orders` even though `orderProperties` omits the property. To remove the sorting, pass an entry without `desc`.

### Properties grouped in columns {#columns}

A property grouped in columns (`COLUMNS (k)`) has one column for each row of its column groups.

- The property entry, `data.<g>.<prop>`, contains a `columns` array in the platform's column order. Each column has a
  `key`, `objectValues` and an `objects` handle, as a row does. With one column group shown as a list, `key` is the
  key of that group's row; a column group in `PANEL` view is in no column's key.
- A list property's column contains `caption`, `image`, `footer`, `comment`, `tooltip` and `defaultValue` where
  set. For properties the view draws in the grid's rows, the column also has [`current` and `selected`](#selection) while they are true.
  Property-level fields such as `type`, `notNull` and `hidden` are on the property entry.
- For a list property, `row.<prop>` is an object without a prototype. It contains only the cells, each keyed by
  `String(column.key)`. Keys such as `value`, `loading` and `__proto__` work like any other key. For example,
  `row.qty[column.key]` contains `value`, `readOnly`, `background`, `loading` and the other cell attributes.
- Each element of a panel property's `columns` contains its own `value` and the cell attributes of a panel property.
- `pending` is the property's own, on its entry: the server holds back the values of all its columns at once.
- Of a property the platform draws in the view's part, the rows have no cells, its `columns` no `value` and its
  entry no `pending`: the platform draws its cells ([an lsFusion editor in every row](React_platform_components.md#live-editor)).
  Its `columns` give each column what names it and the labels React draws of it — `caption`, `image`, `comment`, a
  list one's `footer`; an action's give no labels, its buttons' faces being the platform's, and a panel action,
  placed whole, has no `columns` at all.

The columns update when the rows of the column groups change. The projection omits a column hidden by its `SHOWIF`
from the entry's `columns` and omits its cells from the rows.

```jsx
export function Quantities({data, controller}) {
    const {list, qty} = data.i;                 // qty COLUMNS (k)
    return (
        <table>
            <thead><tr>{qty.columns.map(c => <th key={c.key}>{c.caption}</th>)}</tr></thead>
            <tbody>{list.map(row => <tr key={row.key}>
                {qty.columns.map(c => <td key={c.key}>
                    <input value={row.qty[c.key].value ?? ''}
                           onChange={e => controller.i.qty.change(+e.target.value, row, c)}/>
                </td>)}
            </tr>)}</tbody>
        </table>
    );
}
```

An operation on a cell of a property grouped in columns requires its column. Pass the column object from `columns`,
its `objects` handle, its `key`, or its `objectValues` — the values of its objects, `{object: value}`. A column argument
is refused for other properties.

A [sorting](#orders), a [condition](React_filters_and_toolbar.md#filters) or a [view filter](React_filters_and_toolbar.md#view-filters) can be passed back to the controller while the form still has its column. One on a column a `SHOWIF` hides is [left out](../paradigm/Form_design.md#hidden); where the group's list is without it as it was before, the server does not report the list, and `orders` or `filters` keeps the entry. Remove entries whose columns are gone before passing the list back. An empty `column` (`''`) refers to the current objects of the property's column groups, as in the form's `ORDERS`. Pass it back unchanged. A column whose `key` is empty too — of one string object whose value is empty — is listed by its `objectValues` instead.

A property's [key and mouse bindings](React_form_behavior.md#keys) run on the current row's cell in the first column
the form shows, as in the platform's grid and panel, whether React or the platform draws it in the rows.

### Selected rows and columns {#selection}

A view that draws the rows of a group not in a tree selects rows and columns as the platform's table does.

The selected rows are a range the server keeps, in the group's current order ([selection](../paradigm/Selection_SELECT.md)), so the
range also holds rows the view has not read. A row in the range has `selected` in `list`; a `change` to a row changes
the range on the rows of `list` at once, before the server answers — unless `'extend'` runs it on from a current row
`list` does not have, which the answer brings.

The columns are the list properties and actions the view draws in its rows, in the order of `properties`: an action's
column can be the current one and is in a range of columns, as in the platform's table, so the keyboard of the view
reaches a button in a row. The entry of a column — the one its caption is in — has `current: true` while the column is
the current one, and `selected: true` while the range of selected columns holds it; otherwise the field is absent. A
cell is selected where its row and its column are.

A property grouped in columns contributes each of its shown columns, in the order of `columns`.
Each column object in `columns` has its own `current` and `selected`, by the same rule.
Properties grouped under the same name with the same column groups (`COLUMNS 'name' (k)`) interleave
by column, as in the platform's table (`qty A`, `price A`, `qty B`, `price B`).

The members that change the selection are on the group's member where its rows are drawn, and only there:

| Member | What it does |
| --- | --- |
| `change(row[, {selection}])` | Makes the row current and changes the selected rows |
| `change({to: 'home'}[, {selection}])`, `change({to: 'end'}[, {selection}])` | Changes the selection on a [move to the first or last row](React_view_controller.md#first-last-row) |
| `properties.change(column[, {selection}])` | Makes the column current, named by its property, and changes the selected columns. For a property grouped in columns, pass `{property, column}`. Making a column current also makes the corresponding objects of its column groups current, as in the platform's table |
| `selectAll()` | Selects all the rows the filters leave and all the columns. The current row and the current column stay |

Each returns the `Promise` of its request. What a call does to the selection, `selection` says:

| `selection` | Rows | Columns |
| --- | --- | --- |
| `'start'`, or not given | No row is selected, and a range starts from this row | This column alone is selected, and a range starts from it |
| `'extend'` | The rows from the row the range starts from to this one are selected | The columns from the column the range starts from to this one are selected |
| `'keep'` | The selected rows stay. While no row is selected, a range starts from this row | The selected columns stay |

The two ranges are independent: a change of the row leaves the selected columns as they are, and a change of the
column leaves the selected rows. The platform's table changes both by one move of the cell; a view does it by the two
calls, which a [batch](Form_and_navigator_controllers.md#batch) sends in one request — a click on a cell, for example:

```jsx
function Cell({ row, name, controller }) {
    const select = selection => controller.batch(() => {
        controller.i.change(row, { selection });
        controller.i.properties.change(name, { selection });
    });
    return <td onClick={e => select(e.shiftKey ? 'extend' : 'start')}>{row[name].value}</td>;
}
```

The view takes the keys of the platform's table itself, as it takes [the other keys of the table](React_form_behavior.md#keys):

```jsx
function onKeyDown(e, controller) {
    const selection = e.shiftKey ? 'extend' : 'start';
    if (e.ctrlKey && e.key === 'Home')
        controller.i.change(controller.form.HOME, { selection });
    else if (e.ctrlKey && e.key === 'End')
        controller.i.change(controller.form.END, { selection });
    else if (e.ctrlKey && e.key === 'a')
        controller.i.selectAll();
}
```

The form sees this selection as it sees the selection in the platform's table: the properties of
[`SELECT`, `SELECT ACTIVE` and `SELECT PROPERTY`](Object_group_operator.md) return it, the column the view
makes current is the active property ([`ACTIVE PROPERTY`](ACTIVE_operator.md)), and the form's
[`SELECT` and `SELECT PROPERTY` events](Event_block.md) occur.
A change to the columns leaves the active property unchanged unless the current column disappears while its
property is active. In that case the property of the new current column becomes active, or none if none of the
columns that remain can take the focus.

A column the form does not show now — its entry is `hidden` — cannot be made current, nor can one the grid's keys skip —
its entry's [`focusable`](React_projection.md#column-layout) is `false` —, and a name that is not a column is refused. For a property grouped in columns, a hidden column is absent from `columns`.
A group of a tree has no selection: its `change` takes a row only, with no `selection` but `'keep'`.
`useSeekOnScroll` moves the current row with `'keep'`, as a scroll of the platform's table
leaves its selection.

The selection is the view's that draws the rows. Another container changes it through the form's controller —
`controller.form.changeObject('<group>', row, {selection})`, `changeColumn('<group>', column, {selection})` and
`selectAll('<group>')` ([across containers](Form_and_navigator_controllers.md#across-containers)).

Where the platform's table draws the rows, the same calls change the table's own selection: a column is made current where the table shows it now and lets the user move to it.
If several properties of the group share the name, the first such column is taken.
For a property grouped in columns, pass `{property, column}` with the key from [`lsfusion-column`](CSS_view_styles.md#selector-attributes). A name shared by two properties of the group is refused there. Give the properties explicit EXTIDs.

While the table shows the rows as another view — a pivot, a map, a calendar, a custom view — the calls are refused,
as they are for a group of a tree: `changeObject` takes a row there, with no `selection` but `'keep'`.

### Column activation {#activate}

[`ACTIVATE PROPERTY`](ACTIVATE_operator.md) of a column makes it the current one, and the platform's table moves its
focus to the column's cell. For a property [grouped in columns](#columns), the form activates its first shown column.
The focus in a view is the view's own, so the view moves it itself, told by the handler it
gives with one more member in the same place as the members above:

| Member | What it does |
| --- | --- |
| `properties.onActivate(handler)` | Gives the view's handler of the activation of a column, and returns the function that takes it back |

The handler is called with the column's name each time the form activates the column — the column that is current
already too —, at once, before the form is told the active property: the field the focus leaves loses it first, as in
the platform's table, so its blur does not take the active property back from the column.
For a property grouped in columns, the handler receives the property's name and, as a second argument, the key of the
column the form activates, as the entry's [`columns`](#columns) give it. A column the form does not
show now, or one whose [`focusable`](DESIGN_statement.md) is `FALSE`, is not activated, and the handler is not called.
What the handler throws is logged, and the column is made current all the same. A handler given after the activation is
not called for it: a view that the form's opening draws may give its handler only after the form's `ON INIT` activates
a column, and is then told by the column's entry alone, which says `current` — so such a view focuses the current
column's cell itself as it is drawn.

The handler given last is the one called, and the function `onActivate` returns takes back only its own handler, so
that a React effect gives and takes it back:

```jsx
function Rows({ data, controller }) {
    const rows = React.useRef(null);
    React.useEffect(() => controller.i.properties.onActivate(name =>
        rows.current.querySelector(`[data-current="true"] [data-column="${name}"]`)?.focus()), [controller]);
    return <div ref={rows}>{data.i.list.map(row =>
        <div key={row.key} data-current={row.current}>
            {['name', 'qty'].map(name => <span key={name} data-column={name} tabIndex={-1}>{row[name].value}</span>)}
        </div>)}</div>;
}
```

### Clipboard {#clipboard}

A view that draws the rows of a group not in a tree has two more members in the same place for
[copying and pasting](../paradigm/Interactive_view.md#clipboard).

| Member | What it does |
| --- | --- |
| `copy()` | Returns the `Promise` of the text of the selected cells |
| `paste(text)` | Pastes the text and returns the `Promise` of its request |

`copy` uses the platform table's value formatting: the value's type and the property's format. For a current row copied without a server request, a cell's own format takes precedence when supplied. Selected rows read from the server use the property's format. `paste` accepts this tab- and line-separated text, including text copied from the platform's table or a spreadsheet.

When [pasting a table](../paradigm/Interactive_view.md#clipboard), `paste` skips action columns. If the current column is an action, it pastes nothing. A value that the list of a cell's [input](../paradigm/Primitive_input_INPUT.md#list) of an object does not offer is not pasted into that cell, and the `Promise` rejects with `cancelled: true`.

While no row of `list` is `selected`, the row is the current one, and while no column is selected, the column is the
current one. An action's column holds no cells to copy or paste: an action has no value. `copy` returns the text of
the current row without a request to the server. With no current row in `list`
nothing is pasted, and with no column `copy` returns an empty text. `paste('')` does nothing.

`copy` and `paste` are calls of their own. A [batch](Form_and_navigator_controllers.md#batch) does not include them,
and inside one they are refused. `paste` does not ask, so a view that needs the question asks it itself.

The view takes the browser's `copy` and `paste` events itself and gives the text to the clipboard when it has it:

```jsx
<div tabIndex={0}
     onCopy={e => {
         e.preventDefault();
         controller.i.copy().then(text => navigator.clipboard.writeText(text));
     }}
     onPaste={e => {
         e.preventDefault();
         controller.i.paste(e.clipboardData.getData('text/plain'));
     }}>
    ...
</div>
```

Another container copies and pastes through the form's controller, `controller.form.copy('<group>')` and
`paste('<group>', text)`. These calls are refused where the selection's calls are. In these calls over the platform's table,
a column of an action is none of the cells, and several values are not pasted while such a column is the current one.
The calls include columns of properties grouped in columns.

---
slug: "/React_rendering"
title: 'Rendering in React'
---

A [React view](React_views.md) can draw the rows of an [object group](../paradigm/Interactive_view.md#objects), and the images and captions the platform projects, with components and hooks of the platform: they re-render only the rows that changed, lay the rows out in cells and let the page of rows follow the scroll.

<a className="lsdoc-anchor" id="row-helpers"/>

`List`, `BucketScope`, `useBucket`, `Buckets` and `useSeekOnScroll` are built on the group and row shape of a form projection — `data.<group>.list` / `.byKey` / `.keys` —, so they serve only a view of a form that draws the rows of that group, and no other kind of root ([Projection reading](React_projection.md#reading)). `Image` and `Caption` draw the value they are given under a root of any kind.

### Row rendering {#rendering-rows}

Use `window.lsfusion.List` to render the rows of a group with per-row render economy. It is a runtime global, so to write it as a JSX tag bind it to a local capitalized name first. Without an alias, call it through `React.createElement`.

The alias is read where the module runs, which for a compiled bundle and for a `.jsx` resource is before anything renders, so it can sit at the top of the module. In a resource written as `.js`, which is served as it is, read the platform's components and hooks inside the component instead — the module runs before the first view mounts, and they are installed at that mount:

```jsx
const List = window.lsfusion.List;
// ...
<List group="o" component={Row} />
// or, without an alias:
React.createElement(window.lsfusion.List, { group: 'o', component: Row })
```

`group` is the group object SID. `List` reads the group's rows out of the view's own projection by that name, the way [`BucketScope`](#bucketing) does, so it is given the name rather than the node. `keys` places some of those rows in a visual block, in the order given. For example, inside a `BucketScope` for `o` whose `bucketOf` uses a server-computed row property, each cell draws its own rows:

```jsx
function OrderCell({cellKey}) {
    const keys = window.lsfusion.useBucket(cellKey);
    return <List group="o" keys={keys} component={Row} />;
}
```

Selecting or ordering rows is done on the server, through [filters](React_filters_and_toolbar.md#filters) and [sortings](React_trees_sortings_selection.md#orders), rather than by filtering or sorting the loaded page in JavaScript.

A key the group does not hold draws nothing. A `List` given a group whose rows this view does not draw — one the view holds only a panel property of, or nothing of at all — throws: whether a view draws a group's rows is the form's design, not its data, so this is a mistake in the view, and the view shows the reason in its place and in the console.

`List` draws the rows the projection holds. A grid or tree hidden by `SHOWIF` keeps the rows last sent, as the platform's own grid does. The server may [stop refreshing them](../paradigm/Form_design.md#hidden). Render `List` only while the [grid or tree entry](React_projection.md#node-with-rows) has no `hidden` flag, for example while `props.data['GRID(o)'].hidden` is not set.

Render `List` as a component — through JSX or `React.createElement` — never by calling it as a plain function: it renders each row through a component that uses hooks, so it only works when React mounts it.

`List` keys each row by `row.key`, passes the row to the component as `props.row` — with `rowKey`, `index` and any other props given to `List` besides its own `group`, `keys` and `component` — or `children`, which names the row component when `component` is not given — and renders each row through a memoized wrapper bound to that row, so on a change only the rows that actually changed re-render. The plain alternative maps the list directly:

```jsx
props.data.o.list.map(r => <Row key={r.key} row={r} />)
```

Why per-row economy matters. When any single row changes, `props.data.<g>.list` is rebuilt as a new array reference, but the projection keeps the same object reference for every row that did not change (structural sharing) — only the rows whose contents changed get a new row object. A plain `list.map(r => <Row row={r}/>)` re-creates the `Row` element for every entry on any single-row change, so React re-renders all of them.

The React `key` does not change this: it lets React preserve each row's element identity, DOM, and component state across renders, but it does not prevent re-rendering. The React Compiler does not help either — it memoizes the `.map` as one reactive scope keyed by the array reference, which has just changed, and it does not wrap the row children in `React.memo`, so every row still re-renders.

`window.lsfusion.List` skips re-rendering unchanged rows: it renders each row through a stable memoized wrapper that tracks that one row, so a value change re-renders only the changed row. The list itself is not iterated over again when a row's value changes — only when rows are added, removed, or reordered —, so an update renders only what changed. What still grows with the number of rows is each mounted row's check of its own subscription, a lookup by its key.

To skip re-rendering unchanged rows manually without `window.lsfusion.List`, declare the memoized row component once at module level and key by `row.key`:

```jsx
const MRow = React.memo(Row);
// ...
props.data.o.list.map(r => <MRow key={r.key} row={r} />)
```

A `React.memo(Row)` created inside the component on each render is a new component type every time, which defeats the memoization and re-renders every row.

### Row bucketing {#bucketing}

When the view lays a group's rows out as a matrix rather than a list — a calendar, a kanban board, a timetable, a seating chart — each row belongs to a derived cell (day × employee, status column, and so on). `window.lsfusion.BucketScope` maintains a cell → rows index over one group, and each cell subscribes to only its own membership.

`<BucketScope group bucketOf bucketDeps>` wraps the grid markup.

- `group` is the group object SID. A group whose rows this view does not draw throws, as it does in [`List`](#rendering-rows).
- `bucketOf(row, rowKey)` computes the row's cell key from the row's property values — a string (any value is coerced to a string), an array of keys to place the row into several cells, or `null` for none.
- `bucketDeps` lists the outside values `bucketOf` closes over — like a hook dependency array, the index is rebuilt when they change. Keep the array's length constant.

`useBucket(cellKey)` returns the array of row keys currently in that cell, in the group's display order, and subscribes the component to only that cell. Call it once per cell component, with that cell's fixed key (the usual hook rules). An empty cell always returns the same frozen empty array. The cell component resolves each row key to a row component that subscribes to its own row via `useData(d => d.<g>.byKey[rowKey])`.

The view keeps the layout: it supplies the cell keys — so empty cells exist and render too, e.g. as drop targets — and the cell markup. The platform maintains the index and limits what re-renders:

- moving a row between cells re-renders only the old and the new cell;
- editing a value that does not change the row's cell re-renders only that row's own component;
- every other cell keeps its previous array reference and its `React.memo` skips.

The plain alternative — grouping `data.<g>.list` into cells by hand on each render — rebuilds every cell's array every time, so any change re-renders the whole board.

When the cells form a flat list and each cell's markup is defined in one component, the `<Buckets group cells bucketOf component/>` form does the mapping itself, the way `List` does for rows: one memoized wrapper per key in `cells`, and the cell component receives `cellKey`, `rowKeys`, `index`, and the pass-through props. Keep the explicit `<BucketScope>` + `useBucket` markup when the view itself lays out the grid — a two-axis matrix, axis headers, pinned columns:

```jsx
const { Buckets } = window.lsfusion;
const STATUSES = ['new', 'inProgress', 'done'];

// Card subscribes to its own row
const Column = ({ cellKey, rowKeys }) => (
    <div className="column">{rowKeys.map(k => <Card key={k} rowKey={k} />)}</div>
);

<Buckets group="t" cells={STATUSES} bucketOf={t => t.status.value} component={Column} />
```

Use bucketing for placing one group's rows into derived cells where only the membership matters — pivots, calendars, kanban boards, timetables, drag-and-drop grids. It does not compute per-cell aggregates: `useBucket` returns row keys, not sums or counts, and the cell component re-renders only when that cell's row-key array changes — aggregates that update as the data changes are what the [pivot table view type](../paradigm/Interactive_view.md#property) provides. For a plain one-to-one list of rows use `List`, and grouping only works over the group's own projected values.

### Scroll tracking {#seek-on-scroll}

A view that lays rows out in their own order — a sequence of cards, a scrolling list — can keep the page instead of reading all rows and change the page as the user scrolls, the way the standard table does.

`useSeekOnScroll('<group>')` returns a function that marks each row's element. The hook watches which of them are on screen as the view's own box scrolls — the nearest element that scrolls the rows, up to and including the element the view is drawn in — and follows the table's own rules:

- while the current record is on screen, scrolling changes nothing;
- when it leaves the visible area, the row at that edge becomes current, which also requests the next page; the [selection](React_trees_sortings_selection.md#selection) stays as it was;
- a current record moved from outside — a click, a programmatic seek, a `SEEK` in an action — is scrolled into view instead, as is a current row with no on-screen position to keep — one made current while the box did not scroll the rows yet, or one back after a filter that left no rows —, once the box scrolls them;
- on a page change, or when the rows read come in another order, the current row — whether the hook made it current or it was moved from outside — keeps its on-screen position, as far as the box can scroll, so the visible rows do not shift — also when a filter has left the box too few rows to scroll and the rows come back;
- when the box is resized while nothing scrolls it — a splitter, the window —, the current row is kept in view, and no other row is made current;
- while the view is hidden — in a tab that is not selected, in a collapsed container — nothing is measured, and a current record moved meanwhile is scrolled into view as soon as the view is shown.

The hook takes the group object SID as [`List`](#rendering-rows) does, throwing for a group whose rows this view does not draw; a view of a group's `CUSTOM` names no group — `useSeekOnScroll(null, { enabled: follow })` —, and the hook follows the group whose rows it is given. It moves the group's current row through the view's own controller and learns of every change of the group's rows and current record from the view's projection, so the rules hold whichever component draws the rows — the one that calls the hook, `List`, or a row component of the view's own. If the view draws a new order of the rows after the next frame — from a value deferred with `useDeferredValue`, or a copy in its own state — and keeps every row mounted, the current row is not sure to keep its position.

These rules hold under the same condition as the table's own, and meeting it is up to the developer: the page must hold more rows than the viewport can show — set `PAGESIZE` on the [`OBJECTS`](Object_blocks.md) block accordingly. The rows read then always extend a page beyond the current record, so it leaves the viewport before scrolling reaches the first or last loaded row.

```jsx
const seekRef = useSeekOnScroll('o', { enabled: follow });
...
{data.o.list.map(row => <div key={row.key} ref={seekRef(row)}>...</div>)}
```

Options:

- `enabled` (default `true`) turns the tracking on, and `false` suspends it;
- `threshold` (`0.6`) is how much of an element's height must be visible to count as on screen — visible in what the box shows: its client area without a scrollbar's strip, less the `inset`;
- `inset` (`{top, bottom}`, in pixels, none by default) is how much of the box's top and bottom the view's own sticky header and footer cover;
- `settle` (`250` ms) is how long after a row comes on screen or leaves it, or the rows scroll, the rows on screen are measured and the view seeks — counted from the first of these, so the next page is read while the scroll goes on;
- `onSeek(row)` is called for each issued seek.

Only a change of `enabled` or of the group starts the tracking anew; the other options are read as they are when they are needed.

The function the hook returns is the same from one render to the next, so it can be passed to row components memoized at module level, or through `List`, without redrawing them.

Use one `useSeekOnScroll` per scrolling element. The current row must be drawn, even by a view that draws only the rows in sight: a row says nothing of its place among the rows read, so the hook knows where the current record is only by its element.

The rows delivered for the new position replace `list`, and everything built from it — values and [placed lsFusion views](React_platform_components.md#placing) alike — follows.

The hook moves the scroll position of that box and switches off the browser's own scroll anchoring there, so it touches nothing outside the element the view is drawn in: everything there — a platform container, a box another view shares, the page, a portal's box — belongs to something else.

Rows that scroll only in such an element leave the hook doing nothing at all — no seek, and no scroll into view of a current moved out of sight — and it says so in the console, once each time it comes to that. Rows that are not taller than what shows them are not such rows: something outside has only moved the whole view out of sight — the page scrolled while the view's own box does not overflow yet —, and the hook says nothing. Give the rows a scrolling box of the view's own — a bounded height and `overflow: auto`.

### Image rendering {#image}

An image the platform projects — a property of an image class, the icon of a navigator element or of an action — is drawn by `Image`:

```jsx
const { Image } = window.lsfusion;

<Image value={e.image} className="menu-icon"/>
<Image value={row.photo.value} className="avatar"/>
```

The projected value is either an address or a ready element, since a font icon has no address at all, and `Image` draws whichever it was given. A view that wants the address itself — for a CSS background, say — still has it in the value. `Image` is there so that no view has to insert the platform's markup by hand. A missing image draws nothing.

### Caption rendering {#caption}

A caption the platform projects — a form's, a navigator element's, a message's — is drawn by `Caption`:

```jsx
const { Caption } = window.lsfusion;

<Caption value={e.caption} className="tab-caption"/>
```

A caption is either plain text or markup the platform built, and `Caption` draws whichever it was given, by the same rule the platform draws a caption of its own by: the value is markup when a tag appears anywhere in it. Printed as text, such a caption would show its own markup, so a view that prints `{e.caption}` itself is right only while the caption is plain text. A missing caption draws nothing.

### Reducing re-renders {#performance-tiers}

The two ways of [projection reading](React_projection.md#reading) combine into the following approaches, and each following one is only needed when re-rendering limits performance in the previous one:

1. a small view — `props.data`, render everything;
2. a longer list — `props.data` plus row components memoized at module level (`React.memo` skips re-rendering unchanged rows with stable references), or [`List`](#rendering-rows) which does exactly that;
3. a big board — subscriptions down the tree: the root renders memoized columns and passes them no `data`, a column subscribes to its [bucket](#bucketing), a row to itself, so one edited value re-renders the root and one card.

---
slug: "/Rules_custom"
title: 'Rules: custom views'
---

- [Choosing a custom view](#choosing-a-custom-view)
- [Data path](#data-path)
- [Projection and editing](#projection-and-editing)
- [Container sizing](#container-sizing)
- [Live data](#live-data)
- [Server calls](#server-calls)
- [Client code](#client-code)

## Choosing a custom view

1. To display data, the assistant MUST first consider
   the standard object group view types: the table,
   the pivot table with its charts (`PIVOT`), the calendar
   (`CALENDAR`), the map (`MAP`). A custom view is used when
   something beyond a simple table, a simple calendar, a
   simple chart, or a pivot table is needed: a kanban board,
   a timetable, a card feed, a seating chart, drag-and-drop
   the standard views do not provide, a nonstandard layout
   or interactivity.

2. The assistant MUST choose a [custom view](../paradigm/Custom_views.md#kinds)
   for a form according to the part of the form it draws.
   - the `CUSTOM` option of a form property — a classic render
     function or a React component registered as `reactView`,
     over ONE value of ONE object (a custom editor, a widget
     for a field);
   - the `CUSTOM` view of an object group — a classic JS
     `render` / `update` pair over the rows of ONE group,
     with the controller's `diff`, view filters and page size,
     or a React component registered as `reactView`
     ([A React component in CUSTOM](../language/React_component_views.md#form-custom));
   - a `DESIGN` container with the `custom` attribute — a
     React component (a name matching `[A-Z][A-Za-z0-9_$]*`)
     that draws the container's whole subtree from the
     `props.data` projection, or an HTML template that only
     places platform-drawn children.
   - a tree's table, a toolbar, filter controls, a filter group
     or a property's filter — a [React component of its own](../language/React_component_views.md#component-views)
     named by `custom`. For `GRID(o)` this attribute selects the
     group's `CUSTOM` view.

   For a new view, the assistant SHOULD use a React component
   named by `custom` or registered as `reactView` for `CUSTOM`.
   Classic render functions are for existing code.

   These views run in the web client only. The desktop client
   renders the standard views and the container's regular subtree.
   Before creating a React view the assistant MUST retrieve
   `React_views` (component selection, its module and
   `props`), `React_projection` (`props.data`) and
   `React_view_controller` (`props.controller`), together with
   the articles the task needs: `Form_and_navigator_controllers`
   (`controller.form` — server calls, other containers, the
   batch — and the navigator's controller), `React_rendering`
   (`List`, `Buckets`, scroll tracking, `Image`,
   `Caption`), `React_platform_components` (`<Platform>`, what
   the platform draws inside a view), `React_form_behavior`
   (focus, form loading, keys, `SCHEDULE`, a hidden view),
   `React_trees_sortings_selection` (trees, sortings, selected
   rows and columns, the clipboard), `React_filters_and_toolbar`
   (user, property and view filters, filter controls and
   groups, the toolbar), `React_component_views` (a component's
   own view, a React component in `CUSTOM`) and `React_windows`
   (the navigator, forms and log windows, the window layout) —
   all in one `lsfusion_retrieve_docs` call,
   `How-to_Custom_React_views` included for worked scenarios;
   before a classic view, `Render_functions` (the render
   function, an object group's rows and controller, a
   property's value and controller), together with the
   articles the task needs: `Edit_functions` (the edit
   function, the editor's controller),
   `Form_and_navigator_controllers` (`controller.form`,
   server calls) and `Client_JavaScript_modules` (file
   locations, files without a build, named exports and
   auto-registration) — in one call as well, the how-to of the
   task included for worked scenarios:
   `How-to_Custom_components_objects`,
   `How-to_Custom_components_properties`,
   `How-to_Custom_components_server_calls` or
   `How-to_Custom_client_JS_modules`. These rules do not
   describe the component API and MUST NOT be used instead
   of those articles.

## Data path

1. A custom view of a property — the `CUSTOM` option of a
   form property, or a `.value` the component reads from
   `props.data` — draws ONE value of ONE object. A set of
   objects MUST reach the client as an object group — the
   table (`GRID`), a `CUSTOM` object-group view, or the group's
   box nested inside a React container (`props.data.<g>.list`)
   — and MUST NOT be packed into a single `JSON` / `JSONTEXT`
   property built by `JSON FROM` over a class. Such a property
   is one value: it is re-read and resent whole whenever any
   of the data it is built from changes, its size is unbounded,
   and the platform cannot page it (`PAGESIZE`,
   `useSeekOnScroll`), filter it on the server (form `FILTERS`
   and `FILTERGROUP`, the group's user filters — including a
   property's `FILTER` — and its view filters: `filters` /
   `viewFilters` of a React view, `setBooleanViewFilter` /
   `setDateIntervalViewFilter` of a classic `CUSTOM` view) or
   apply the per-property security policy to its fields — so
   every column of every row reaches every user allowed to
   view that one property, whatever the policy on the
   properties it is built from.

   A screen made of several lists is split into several
   object groups and, where the standard views do not fit,
   into several `custom` containers — one per region, rule 3
   — not one component over one payload of the whole
   database. A group whose rows a board
   or a calendar shows all at once gets `PAGESIZE 0`; a list
   whose number of rows is unbounded keeps the page and follows
   the scroll with `useSeekOnScroll`.

   A `JSON FROM` over objects MAY be handed to a view only as
   a small, bounded payload — a chart series, a summary, the
   last N items, the axis of a board — and then it MUST be
   bounded explicitly: an explicit `WHERE`,
   `ORDER ..., <object>` with `TOP n`, only the fields the
   view renders, long text cast to `STRING[n]`, no email,
   phone, free text or other personal data the view does not
   show. It MUST NOT be the primary data path of a list the
   user browses.

2. Values MUST reach a view as separate form properties, and
   changes MUST go back through the controller property by
   property: a row of a group carries each property under its
   integration name, a property view works with its one value
   (`update(..., value)` / `controller.change(value)`), and an
   action drawn on the form is run through its member,
   `controller.<group>.<action>.exec(row)` (a React
   component), or with `controller.form.exec('<action>')` and
   the action listed in the form's `CUSTOMS` (a property view,
   whose form controller has no members). The assistant MUST
   NOT use JSON as a
   transport in either direction — neither `JSON FROM` to
   collect several values into one column, nor a JSON
   assembled in the component and taken apart on the server
   with `INPUT f = JSON DO IMPORT JSON FROM f` to dispatch
   events. When a property view has to show several values,
   the view is the wrong kind: the assistant switches to a
   React container or a React `CUSTOM` object-group view.

3. A page is split into `custom` containers by region — a
   list, a detail panel, a filter bar, a cart — and the
   regions are laid out by ordinary `DESIGN` containers. The
   assistant MUST NOT wrap a whole form into one `custom`
   container (`MOVE PANEL; MOVE OBJECTS`): a container's
   component re-renders whenever anything in its projection
   changes, and a React composition cannot be extended from
   `DESIGN` by another module. Groups that depend on one
   another (category → item → detail) are still split: the
   filters of the groups below already follow the current
   object of the group above. One root component over the
   whole page is justified only for a small form that changes
   as a whole, or when the layout itself is computed from the
   data or is dictated by a UI library, and the reason is
   stated in the code. Give each container only the
   [parts it draws](../language/React_projection.md#parts), since each
   part of a group is projected only where its component is placed.
   To show the current item's name in another container, add a panel
   property under an alias (`PROPERTIES(i) nameItem = name PANEL`)
   and move it there (`MOVE PROPERTY(nameItem)`).
   To change what another container draws, the assistant MUST use
   [the form controller](../language/Form_and_navigator_controllers.md#across-containers)
   and MUST NOT share JavaScript state between components for this purpose.

4. Selecting, ordering and totals belong to the server.
   The component MUST NOT filter, search, sort, count or sum
   the projected rows, nor compute a value from two rows of
   them. Which rows are read MUST be stated through the
   controller, by the mechanism that fits the state:
   - a record or a category chosen from a list — the current
     object of a group (`<group>.change(row)`);
   - a search the user types — by default a property declared
     `FILTER`, changed by `controller.<g>.filter.<p>.change(...)`.
     One field searching several properties MAY use one
     property combining them, declared `FILTER` (concatenation
     also matches across field boundaries), or adjacent
     property filters joined by `or` and stated together in
     one `batch` (`React_filters_and_toolbar`, `Property filters`;
     the how-to, `Search by several properties`);
   - conditions built by the view's filter editor — the group's
     user filters (`controller.<g>.filters.change(...)`);
   - a sorting the user picks — the group's sortings
     (`controller.<g>.orders.change(...)`);
   - a fixed set of named selections (active / archived,
     sections) — a `FILTERGROUP`;
   - a condition the view imposes and the user must not see or
     reset, such as the period a calendar shows — the view
     filters (`controller.<g>.viewFilters.change(...)`), which
     apply to the whole group;
   - a value other form logic reads — a property, an action,
     a constraint, ordering by rank —, an empty value that
     must select nothing, or a predicate the user filters
     cannot state — a form property (normally `DATA LOCAL`)
     changed through the controller, with `FILTERS` / `ORDERS`
     over it.

   The assistant SHOULD NOT add a `DATA LOCAL` property and
   a `FILTERS` condition over it only to carry a search text
   or a user's sorting. Which region or tab is shown MAY live
   in React state: this does not select rows. `<Platform>` /
   `useShown` tells the platform which regions are shown.
   A count or a total kept
   current over the rows that pass the filters MUST be a
   property over `[FILTER form.o]`, which includes the applied
   user filters and view filters
   (`GROUP SUM 1 IF [ FILTER orders.o](Order o)`, the how-to).
   A one-off count, sum or column statistics (the least, the
   greatest, the most frequent value, …) MAY use the group's
   `getStatistics('count')` / `getStatistics('sum', property)` /
   `getStatistics('all', property)`; these use only the marked rows
   when the user has marked any. A heading is a property, the section
   of a row in a flat list is a property of the row. Only the
   number of rows already read is `list.length`. Placing the
   rows the server selected into visual blocks by such a
   server-computed value is rendering (the `bucketOf` of
   `React_rendering`, `Row bucketing`) and is
   allowed. Presentation state — an expanded
   card, an open sheet, an input draft — MAY live in React state.

   For a view refreshed on a schedule, restrict the rows to the
   current section, search or selection with form, user or view
   filters, since `formRefresh[]` rereads the whole form each time.
   The view SHOULD use [`List`, memoized rows and `useData`](../language/React_rendering.md#performance-tiers)
   so that changing one value does not redraw every row.

## Projection and editing

1. In a container with the `custom` attribute the platform
   does not show property values but hands them to the
   component in the `props.data` projection, where an object
   value is the numeric identifier. Object links
   (`assignedTo(s)`, `customer(o)`) are needed there in exactly
   that form: by the identifier the view lays rows out into
   cells, matches a row with a row of another group — a row's
   `row.objectValues.<object>` is the identifier of its object
   of a custom class — and writes
   the link back through the property's member
   (`.change(id, row)`). So in such a
   container the assistant MAY add an object-valued property
   to the form as is — for the component's logic, not for
   display. If the link is shown to the user, its caption MUST
   be added as a separate entry — the caption composition of
   the `view` rules (`captionStatus 'Status' = caption(status(p))`).
   A property marked `NOCUSTOM` or given a `CUSTOM` render
   function in the `FORM` — a `SELECT` with it, as the
   platform's selection — is drawn by the platform, and the
   ban on showing identifiers applies to it as usual.

2. In a container with the `custom` attribute the component
   draws the values and decides itself what is edited: an edit
   goes through the controller (the property's member,
   `.change(value[, row])`). A property the view changes
   through the controller MUST NOT carry `READONLY`. The server
   refuses changes to a property marked `READONLY`. A
   property marked `NOCUSTOM` or given a `CUSTOM` render
   function in the `FORM` — a `SELECT` with it, as the
   platform's selection — is drawn by the platform with its own
   editor, and the `READONLY` rule of the `view` rules applies
   to it as usual.
   A property given `SELECT` alone is drawn by the component:
   its entry carries all its options (`select`), and its
   member's `change` takes what is picked — an option or its
   value, of several values the array of them.

3. A property or action used per row in a React view MUST be
   in `GRID` view, in an object group in `GRID` view. Actions
   default to `PANEL`; specify `GRID` for row actions.

4. A change made through the controller is made in the form's
   change session, like an edit in the standard table: the
   view sees the new value in the next projection at once,
   and it reaches the database when the form applies. In a
   classic view, a result the user must keep seeing MUST be
   put into a form property, not kept only in DOM nodes or
   component state: a classic `update` that rebuilds its elements from the new `list`
   instead of applying the change incrementally through
   `controller.diff` discards it on the next change of the
   list. In a React view the result MAY stay in component
   state; it MUST be a form property when the form's logic
   reads it.

## Container sizing

1. When the content of a `custom` container grows after the
   opening — more rows, data that arrives afterwards — and its
   form is opened as a window (`FLOAT`; the default location
   for `DIALOG`), the assistant MUST give the container a base
   size — `size = (w, h)` or the separate `width` and `height`
   attributes: the window size is computed at the moment of
   opening from the component's first drawing, of the form's
   first data, and does not change afterwards, so without it
   what the component draws later pushes the OK / Close
   buttons past the window's edge. A container whose content
   does not grow after the opening needs no base size: the
   window is measured with it. For a form with no tables and
   content of moderate height, the assistant MAY instead of
   the base size set `size = (-1, -1)` on the main container
   of the form itself: the window is then not fixed and
   follows the content (details in `Form_design`).

2. A tab (`WINDOW`) is sized by the forms window, but the
   base size bounds the height of the container itself there
   too: the assistant SHOULD give a base height (`height`)
   that fits on the form to a container whose component draws
   more than fits on the form — a card feed, a view with
   `useSeekOnScroll`: without it the container stretches the
   form, with it the container expands into the free space by
   its extension coefficient (`fill`) and scrolls its content
   inside.

## Live data

1. The assistant MUST NOT poll the server from a React component's
   own timer, which keeps polling even when the form is hidden.
   If the action is drawn without `NOWAIT`, polling through
   `controller.<action>.exec()` outside a `batch` sends a synchronous
   request on every tick, blocking input throughout the web client.
   Use [scheduled refresh](../language/React_form_behavior.md#live-data),
   which runs asynchronously only while the form is visible.

## Server calls

1. The assistant SHOULD put an action the view needs on the form and
   run it through [a React member](../language/React_view_controller.md#value-request)
   or [`changeProperty` in a classic group](../language/Render_functions.md#property-changes).
   Neither form edit requires `CUSTOMS` or `@@api`.
   When the arguments require a [server call](../language/Form_and_navigator_controllers.md#calling-the-server)
   (for example an array), the assistant MUST list the target of
   `exec` or `change` in the form's `CUSTOMS` block.

2. For calls a custom view needs, the assistant MUST prefer
   [`CUSTOMS`](../language/Form_and_navigator_controllers.md#access),
   which grants access only through this form, and reserve `@@api` for
   actions and properties to expose through the external HTTP API as well.
   `CUSTOMS` does not restrict argument values, so every listed entry
   MUST be safe for arbitrary ids and values. `eval` and `evalAction`
   run arbitrary scripts and remain subject to API access checks.

## Client code

1. With the build, use [named exports](../language/Client_JavaScript_modules.md#named-exports-and-auto-registration)
   for components and keep shared helpers in [`lib`](../language/Client_JavaScript_modules.md#where-the-files-go).
   The assistant MUST NOT bundle a copy of React or ReactDOM.
   The platform provides both libraries and resolves `react` and
   `react-dom` imports to them.

2. Without the build, scripts in [`web/init`](../language/Client_JavaScript_modules.md#automatic-loading)
   MUST be independent of load order. They all have the same loading
   priority, so use other libraries only when rendering or handling
   an event. When order matters or loading is conditional, use
   [explicit registration](../language/Client_JavaScript_modules.md#explicit-registration).
   For JSX use [a `.jsx` file](../language/Client_JavaScript_modules.md#lightweight-jsx).

3. Use [CSS modules](../language/Client_JavaScript_modules.md#styles) for a component's own styles,
   inline `style={{ ... }}` for values computed from data and prefixed
   global classes only for vendor or deliberately global styles.
   The assistant MUST NOT register the bundle's CSS again in `onWebClientInit`.
   The platform automatically loads the compiled `.css` file with the bundle.

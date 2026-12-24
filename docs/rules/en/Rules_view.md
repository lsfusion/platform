---
slug: "/Rules_view"
title: 'Rules: view logic'
---

- [Forms](#forms)
- [Form design](#form-design)
- [Navigator](#navigator)
- [Reports](#reports)
- [Internationalization](#internationalization)

## Forms

### Form rules

1. To place several objects in one table at once,
   the assistant SHOULD combine them into one object group
   using brackets.

2. For a sorting the user sees or changes, in a
   `FORM ... ORDERS` clause the assistant MUST use only form
   properties already added via a `PROPERTIES` block.

   For such a sorting, the assistant MUST specify either:
   - the form property name with its parameters, if no explicit alias was given
   - the explicit form property alias, if such an alias was specified

   An expression MAY be placed into `ORDERS` as a fixed
   sorting the user neither sees nor changes.
   [User sortings are applied before fixed ones](../paradigm/Form_structure.md#sort),
   wherever they stand in the list. So to give such an
   expression priority over a sorting by a form property of
   the same object group in one `ORDERS` block, the assistant
   MUST write the expression before that sorting and mark the
   sorting `FIXED`.

3. The assistant MUST NOT use `INPUT` inside actions
   added directly to a form through `PROPERTIES`,
   unless that action is used in an `ON CHANGE` handler:
   a built-in-class value is entered in the editor of the
   property whose change is being handled, so outside
   a change handler there is nowhere to render it.
   The exceptions are file and color values, which are
   entered through a separate dialog and MAY be requested
   from any form action.

   To request values from a button instead, the assistant
   SHOULD either place the input properties on the form
   itself (data properties, including
   [local](../paradigm/Change_sessions.md#local) ones, in a
   panel) and read them in the action, or open a dialog
   form returning the entered values (`DIALOG` with
   `INPUT`-marked objects).

4. The assistant MUST NOT display internal object identifiers
   on a form, including through object-valued properties:
   an object value is displayed as its internal identifier —
   a number that tells the user nothing.

   Meaningful primitive or derived primitive / text properties
   MUST be exposed instead.

   The most common case is a link to a static object of an
   enumeration class (`status = DATA Status (Project)`): the
   platform does NOT substitute the static object's caption
   by itself. The form exposes the caption composition —
   `captionStatus 'Status' = caption(status(p))`: a write
   through the composition goes into the link, not into the
   static object's caption (see rule 7), and with a small
   number of options, as enumerations have, the web client
   shows it as a selection element (button group / list /
   dropdown — by the number of options and the length of
   the captions).

   A many-to-many link through a logical data property
   (`in = DATA BOOLEAN (Book, Tag)`) SHOULD be exposed on the
   form as a concatenation of the views under that condition —
   `tags 'Tags' (Book b) = GROUP CONCAT name(Tag t) IF in(b, t), ', ' ORDER name(t), t`:
   the web client shows such a property as an element of
   [selection of several values](../paradigm/Interactive_view.md#multiselect)
   (separate buttons / a column of check boxes / a dropdown /
   a field with lookup by typed text — by the same length and
   option-count thresholds as above), and each toggle of an
   option writes `TRUE` / `NULL` into `in(b, t)`. The condition
   MUST be a single changeable logical property: a chain
   `name(t) IF active(t) IF in(b, t)`, a `TOP` limit or a
   condition without a write path leave an ordinary
   non-editable string. The options are all objects with a
   non-empty view. To offer not all objects of the class, the
   assistant SHOULD take the view under an additional condition
   in its own parentheses —
   `GROUP CONCAT (name(Tag t) IF active(t)) IF in(b, t), ', ' ORDER name(t), t` —
   and NOT replace the built-in editing with its own
   `ON CHANGE`, which disables the selection element.

   The rule concerns what the user sees. In a container with
   the `custom` attribute the platform does not show the
   values but hands them to the component, and an object link
   may be needed there as is — see the `custom` rules.

5. A `PANEL` object of a user-defined class
   is NOT user-selectable by default.

   If such an object is meant to be chosen by the user
   (for example, a filter parameter shown on the form),
   the assistant MUST mark a displayed property of that object
   with `SELECTOR` in the `PROPERTIES` block.

   Without `SELECTOR`, the panel cell does not open
   a selection dialog and the object cannot be changed.
   The assistant MUST NOT assume a panel cell is editable
   by analogy with grid editing.

   While a `PANEL` object of a user-defined class
   has no current value (the `NULL` default objects type
   or no matching object), the properties and actions
   that take this object are not shown on the form —
   except the `SELECTOR` property and properties with `SHOWIF`;
   properties and actions that do not take this object
   (for example, `NEW`) stay visible as usual.
   So a card whose fields must all be available at once
   MUST be opened for an already created object
   (explicitly: `NEW o = Book { SHOW book OBJECTS o = o; }`,
   or by the form operator `NEWEDIT` / `NEWSESSION NEW`,
   which creates the object and opens its edit form),
   and the assistant MUST NOT build it on an object without a value.

6. In a form `PROPERTIES` block, the parameter style on the
    property or action being added to the form MUST match
    the block header:
    - With a common-parameter header
      `PROPERTIES(p1, ..., pN)`, each entry MUST be specified
      by its ID only — the common parameters are bound
      implicitly. Writing `propName(p1, ..., pN)` after the
      ID is a parse error.
    - With no common-parameter header (just `PROPERTIES`),
      each entry MUST carry explicit parentheses,
      e.g. `propName(t)` with parameters, or `propName()` /
      `actionName()` for parameterless properties and
      actions. Parentheses are MANDATORY even when there
      are no parameters — empty parentheses MUST still be
      written. Writing the bare name without parentheses
      is a parse error.
    - Empty parentheses right after the keyword
      (`PROPERTIES()`) are a common-parameter header, not
      its absence: the entries of such a block are bare IDs
      (`PROPERTIES() total, newCustomer`), and only
      parameterless properties and actions can be added
      this way. An entry with parentheses in it is the same
      parse error as in any header block
      (`mismatched input '(' expecting ';'`), and the error
      does not point at the cause. The equivalent without
      a header is `PROPERTIES total(), newCustomer()`.

    The assistant MUST NOT mix the two styles in one block,
    and MUST NOT repeat the common parameters after the
    property name when a common-parameter header is in use.

    This rule applies only to the entry being added to the
    form. Argument lists inside option clauses such as
    `ON CHANGE actionName(...)`, `READONLYIF expr`,
    `BACKGROUND expr`, etc. are regular action calls /
    expressions and ALWAYS use explicit parameters,
    regardless of the block header.

    An entry whose expression carries a comma not enclosed in
    brackets of its own needs a form this block accepts: with
    no common-parameter header, write it as `alias = (expr)`,
    since a bare `(expr)` is a parse error. With
    `PROPERTIES(o)`, an entry is a property usage even after
    `alias =`, so no expression is accepted at all and the
    only remedy is a named property added by its ID.

7. The default `CHANGE` handling of a property shown on a form
    is derived not from what its expression looks like, but from
    the property's write path: changeable properties are data
    properties and the selection operator, and a composition
    through an object link is edited through that link. The
    write path is not visible at the usage site, so the assistant
    MUST NOT assume that a computed-looking property is
    non-editable.

    Outwardly similar entries are edited differently:
    - a composition through an object link (`name(customer(o))`) —
      the user is offered a choice of the linked object,
      and the link (`customer(o)`) is written;
      this is the usual way of entering data;
    - a composition through several links (`name(agent(listing(i)))`
      on a form with the object `i`) — the user is offered a
      choice of the object of the first link (`Listing`, displayed
      by the rest of the chain), and `listing(i)` is written. The
      further links and their objects do not change. Such an entry
      re-points the row object's own link under a caption that
      names something else, so it MUST be marked `READONLY` unless
      re-pointing that link is what the entry is for. Changing the
      object behind a further link (`agent(listing(i))`) has no
      default write path and needs its own action or the form of
      that object;
    - an attribute of the row object itself (`name(c)`) — the
      entered value is written in place, that is, the object
      is renamed;
    - a property of a static object (`caption(st)`) — the write
      goes into the stored caption of the static object and
      lasts until the next synchronization of the database with
      the code (normally at server startup), which restores
      the caption from the code.

    Every property displayed for reading only MUST be explicitly
    marked `READONLY` — in all form contexts: not only in the
    grids of list forms, but also in panels, dialogs, dashboards,
    and charts. When the whole block is displayed for reading
    only, the block SHOULD be marked as a whole
    (`PROPERTIES(o) READONLY ...`) rather than every entry;
    marking an individual entry remains for blocks where
    some entries are meant for input.
    In browsing and selection contexts every entry carries an
    explicit `READONLY` except the ones deliberately meant
    for input. The explicit mark also documents intent
    for the code reader.

    In a container with the `custom` attribute the component
    decides itself what is edited, and `READONLY` there follows
    the `custom` rules.

8. An optional filter of a list by a property (while it is
    empty, it filters nothing) SHOULD be declared with the
    `FILTER` option of that property:
    `PROPERTIES(o) READONLY date, nameCustomer FILTER`.
    In the default design the option gives both the input
    field and the condition, so the assistant SHOULD NOT add
    a `DATA LOCAL` property and the condition
    `customer(o) = filterCustomer() OR NOT filterCustomer()`
    only for this. A local property is needed when other
    logic (an action, the filter of another object group)
    also reads the selected object, when the rows of one
    specific object are needed and not of all the objects
    with a matching name, and when a user filter cannot state
    the condition. A customer that must always be selected is
    a `PANEL` object with `SELECTOR` (rule 5).

    The default value of a declared filter is set in
    `EVENTS ON INIT` with
    [`FILTER PROPERTY orders.nameCustomer(o) FROM <string>`](../language/FILTER_ORDER_operators.md).
    The assistant MUST run it only when there is a value:
    `NULL` does not clear the filter but leaves only the rows
    where the property is `NULL`. By default, case-insensitive
    strings are filtered by full-text search (`Acme` also
    leaves `Acme Retail`), and for any string a comma in the
    value separates several values unless it is escaped with
    a backslash.

9. `COLUMNS` does not affect filters: with
    `revenue(c, m) COLUMNS (m)` on the form,
    `FILTERS revenue(c, m)` is applied to one of the two
    object groups, for the current object of the other one.
    To keep the rows that have a value in any of the columns,
    the assistant MUST filter by a property that does not
    take the objects of the columns, for example by a total:
    `FILTERS totalRevenue(c)`.

### Flow rules (`WAIT`, `NOWAIT`)

1. With neither option given, the platform picks the mode
   itself: the operator works synchronously when the form
   opens in a modal location, when the form it is opened from
   is modal, or when the current session may still be used
   afterwards, and asynchronously otherwise.

   Two calls that look the same can therefore behave
   differently. Where the code after the call depends on the
   form having been closed, or must run without waiting for
   it, the assistant MUST say so explicitly — with `WAIT` or
   `NOWAIT` on `SHOW`, which is the only operator whose
   syntax takes them.

   `DIALOG` has no such option: it is synchronous whenever
   its result is consumed, and left to the same heuristic
   otherwise. When a dialog must block, the assistant makes
   it block by using what it returns.

2. In synchronous mode `WINDOW` is a tab that blocks the
   calling form, and from a form shown as a window such a
   tab is shown as a window. So `SHOW ... WINDOW` from a
   form shown as a window (`FLOAT`) without `NOWAIT` opens
   a window, not a tab: such a form is modal, so the default
   mode there is synchronous (rule 1). To open a tab from it,
   the assistant MUST specify `NOWAIT`.

3. The action of a navigator element and a client's launch
   event handler (`onDesktopClientStarted[]`,
   `onWebClientStarted[]`) run with the session taken to be
   used afterwards, so a `SHOW` there with neither option is
   synchronous (rule 1): the rest of the action, or the next
   handlers of the event, run only once the form is closed,
   and until then the desktop client does not support running
   other actions of the navigator. To open a tab there, the
   assistant MUST specify `NOWAIT`.

## Form design

1. These design rules do NOT cover the `DESIGN` layout
   model — the default container tree, the flexbox `fill` /
   alignment model, or the container idioms. They give only
   placement meta-advice.
   Before writing or modifying any `DESIGN`, the assistant MUST
   retrieve the `Form_design` documentation. It MUST NOT rely on
   these rules as if they described the layout model.

   The complete tables of the properties of components of every
   kind (containers, components of properties and actions on the
   form, toolbars, grids) live in the `DESIGN` statement
   documentation (`DESIGN_statement`). When setting a component
   property, the assistant MUST check its name and allowed values
   against those tables, and MUST NOT guess them by analogy.

2. The assistant SHOULD specify a `DESIGN`
   for all interactive forms containing more than four properties.

3. Exception:
   for a trivial form with only one or two objects in `GRID` mode
   and no other properties displayed in `PANEL` mode,
   omitting `DESIGN` is acceptable.

4. In `DESIGN`, the assistant SHOULD prefer moving `BOX(...)`
   containers for tables first.

   `GRID(...)` SHOULD be used only when absolutely necessary.
   In a `custom` container, only `GRID(<g>)` SHOULD be moved
   when React draws the rows and the platform keeps the
   filters and toolbar.

5. If possible, the assistant SHOULD avoid form designs
   with more than two tables stacked vertically
   and more than two tables placed horizontally.

6. Custom actions added to a grid form over the current object
   or the selection (status changes, document generation, bulk
   operations) MUST be given an
   explicit `TOOLBAR` view, e.g. `PROPERTIES(o) confirmDoc TOOLBAR`.
   Actions default to the `PANEL` view, so without `TOOLBAR` the
   custom button is drawn as a separate group below the table
   instead of in the grid toolbar next to the predefined
   `NEW` / `EDIT` / `DELETE`, to which the platform gives that
   same `TOOLBAR` view — so they share the `TOOLBAR` container
   with it, not the `TOOLBARSYSTEM` one, which is where a
   `MOVE` or `REMOVE` of the wrong container goes astray. The property / action views are
   `GRID`, `TOOLBAR`, `PANEL`, and `POPUP`. An action a React
   view calls for a row is in `GRID` view instead: `TOOLBAR` is a
   panel view (see projection and editing rule 3 in the
   [custom view rules](Rules_custom.md)).

7. A `TEXT`-typed property displayed as a grid column is
   rendered as a multi-line row four lines tall by default,
   degrading list density. Such columns commonly result
   from the standard string properties
   (`lpad[TEXT, INTEGER, TEXT]`,
   `substr[TEXT, INTEGER, INTEGER]`, `trim[TEXT]` and the
   rest): they, as a rule, return `TEXT` regardless of the
   argument classes, and concatenating a `TEXT` operand
   with a bounded string keeps `TEXT` as well.
   On list forms, the assistant
   SHOULD instead expose the value cast to `STRING[n]`.
   The cast entry follows the expression-entry rules:
   in a `PROPERTIES` block without a common-parameter
   header, with an explicit alias
   (`shortNote = STRING[100](note(o))`). A bare cast
   without an alias, like any expression inside a
   common-parameter header block `PROPERTIES(o)`, is a
   parse error — there, declare a named property with the
   cast and add it by its ID.

   In a panel, the assistant MUST give a `TEXT`, `RICHTEXT` or
   `HTMLTEXT` property an explicit value cell size and the caption
   above the value (`captionVertical = TRUE`): by default it is
   a four-line box that does not grow with its content, and
   a caption on the left takes width away from it. Editable text
   gets a height suited to its expected length, in lines
   (`charHeight`) or pixels (`valueHeight`), with an extension
   coefficient
   (`PROPERTY(comment(t)) { fill = 1; charHeight = 10; captionVertical = TRUE; }`),
   rendered HTML and read-only text get the height of their content (`valueHeight = -1`, in the web client).

8. To display data, the assistant MUST first consider
   the standard object group view types: the table,
   the pivot table with its charts (`PIVOT`), the calendar
   (`CALENDAR`), the map (`MAP`). When these are insufficient,
   use a [custom view](../paradigm/Custom_views.md#kinds).
   Before creating one the assistant MUST read the `custom`
   rules (`lsfusion_get_guidance(rules='custom')`).

9. `FALSE` is valid in the logical attributes of a `DESIGN`
   block — `defaultComponent`, `activated` and the like —
   because their values are literals, not expressions. The
   core rule that bans `FALSE` covers expressions only, and
   MUST NOT be applied here by rewriting it as `NULL`.

10. In `DESIGN`, the assistant MUST use the property's name on
    the form in `PROPERTY(...)`, following form rule 2:
    `PROPERTY(number(o))` after `PROPERTIES(o) number`,
    `PROPERTY(total())` after `PROPERTIES() total`, and
    `PROPERTY(number)` only after the name was assigned
    explicitly, `PROPERTIES(o) number = number`. A bare name
    without such an assignment is reported as
    `property 'number' is not found` although the property is
    on the form.

11. To keep quotes, a queue or a monitor current, the assistant MUST use
    the form's [`SCHEDULE` event](../language/React_form_behavior.md#live-data)
    (`EVENTS ON SCHEDULE PERIOD n formRefresh()`). The event runs
    asynchronously only while the form is visible, and `formRefresh[]`
    rereads the whole form each time. Keep the form small and choose
    the period according to how often the data needs updating.

## Navigator

1. A folder whose children should appear only when the folder
   is selected MUST place those children in a different window
   than the folder itself (typically `WINDOW toolbar`). In a
   horizontal toolbar such as `System.root`, a folder that keeps
   its children in its own window cannot switch anything — they
   are shown flattened next to it and selecting the folder does
   nothing. A vertical toolbar instead renders same-window
   children as a nested group under the folder, so there the
   separate window is not required.

## Reports

1. Before designing or editing JRXML report templates, or reasoning
   about report structure or template naming, the assistant MUST retrieve
   [`Report_design`](../paradigm/Report_design.md) for report hierarchy, template
   naming, and fallback, and [`JRXML_report_templates`](../language/JRXML_report_templates.md)
   for field and parameter declarations and template markup. It MUST NOT
   rely on these rules as a template-format or layout reference.

2. For a custom design, the assistant MUST check the form’s
   [report hierarchy](../paradigm/Print_view.md#buildhierarchy),
   including `SUBREPORT` in the object blocks and groups named in
   `REPORTS`, even for a single chain of dependencies. It MUST verify
   that the [set of templates](../paradigm/Report_design.md#template)
   includes a correctly named or explicitly supplied template for the
   top report and every subreport: one template missing makes the
   platform ignore all the templates it found and build the automatic
   design for the whole form.

## Internationalization

1. The assistant MUST use `*ResourceBundle.properties` files
   for UI localization.

   The value inside `{...}` MUST be treated
   as the lookup key that lsFusion resolves
   according to the current locale.

2. The assistant MUST first determine
   whether reverse translation is used
   in the current project area.

   If it is used,
   the assistant MUST continue using it
   in that area
   and MUST follow the existing project policy.

   The assistant MUST keep id selection
   consistent with the established pattern
   already used there.

   The assistant MUST NOT introduce
   a new explicit id policy
   unless the user requests it.

3. Reverse translation means
   translating in the opposite direction
   of normal UI localization:
   not `key -> localized text`,
   but `localized text -> key`,
   and then, if needed, to another locale.

   If ids are not specified explicitly in code,
   this canonical value is the source-language text itself.
   It is what the platform LOOKS UP, not what it stores as
   the key: the entry stays `id = source text`, and the
   dictionary built for the lookup is the reversed one,
   `value -> id`. An assistant writing the bundle the other
   way round produces entries reverse translation never
   matches.

4. Reverse translation is turned on by the launch parameter
   that sets the language of lsf string literals
   (`logics.lsfStrLiteralsLanguage`).
   When it is active, ANY plain `'...'` literal
   in a localizable position —
   including a constant literal in any expression —
   that matches a ResourceBundle entry value
   is silently replaced at code parse time with its key `{id}`
   and is substituted in the current locale at runtime:
   `'position'` can become `'pozycja'`.
   Leading and trailing spaces take no part in the match and
   are kept around the substitution. A literal that is empty
   or made of spaces alone is never replaced.

   The substitution also affects a literal a value is compared
   with in a condition or filter, including scripts run through
   `/eval` and `/exec`: the comparison is made against the
   substituted text and, with no error at all, can silently
   include unintended rows or drop expected ones. The assistant MUST write a comparison
   value as a raw literal `r'...'`.

   Therefore the assistant MUST write technical literals —
   JSON keys, URLs, formats, canonical names,
   external identifiers —
   as raw literals `r'...'`,
   which take part neither in localization
   nor in reverse translation.
   Plain `'...'` literals are meant
   for user-visible text.

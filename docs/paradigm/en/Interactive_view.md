---
slug: "/Interactive_view"
title: 'Interactive view'
---

A form opened in *interactive* mode is a graphical component with a certain [design](Form_design.md) in which the user can trigger various [events](Form_events.md) and thereby navigate through system objects, view and change [property](Properties.md) values, execute [actions](Actions.md), and so on. Developers can also use an [additional set of operators](Form_operators.md) with this view, making it possible to manage the open form.

### Object views {#objects}

In the interactive view, object groups can be displayed in a table. The rows in the table are object collections, and the columns are properties. The records displayed in the table and their order are determined by the current [filters](Form_structure.md#filters) and [orders](Form_structure.md#sort). In the web client, an object group can also be displayed as a [calendar](#calendar), whose events are the object collections of the group.

[Current values](Form_structure.md#currentObject) of objects can change either as a result of an action created using the special search operator [(`ACTIVATE`)](Activation_ACTIVATE.md#search), or as a result of a change to the current row, if an object group is displayed in a table.

When an object group is displayed in a table, its rows (object collections) are read page by page. The page size can be determined automatically based on the height of the visible part of the table, taken from the [table settings](User_interface.md#table-settings), or specified by the developer explicitly when creating the form.

In the web client, Ctrl+Home and Ctrl+End make the first or last row of the entire list current, under the current filters and sortings. The server finds that row and reads a portion of the list starting at the beginning or ending at the end, replacing the rows previously loaded into the table. The [object search](Activation_ACTIVATE.md#search) operation with the first or last direction and no seek objects performs the same move.

The button that exports a table to `XLSX` has a fallback for a result that would be too large. The [working parameter](Working_parameters.md) `minSizeForReportExportToCSV` turns it on: it is `-1` by default and there is no fallback, while at zero or above the platform compares the size of the collected data in bytes with it and, if the data is larger, returns the data as a `CSV` file with `;` as the separator instead of `XLSX`. In this file a property grouped in [columns](Form_structure.md#groupcolumns) takes one column, with its values for the current objects of the groups-in-columns, and none if its visibility condition is `NULL` for the current objects of the form.

The file a table or a tree is exported to has no property hidden by its visibility condition (`SHOWIF`) or removed by the [design](Form_design.md), and no property of the group displayed in the [panel](#property). A tree exports a property grouped in columns as the `CSV` file above does.

#### Copying and pasting {#clipboard}

In the web client's table, copying selected cells produces text with one line per row and tabs between cell values. The cells are the intersection of the selected rows and the selected columns the form currently shows. A selected column that becomes hidden is excluded from copying and pasting. Without a selection, the current cell is copied. The selected rows can include rows not loaded into the table: the server reads them under the current filters and sortings.

Text copied from a table or a spreadsheet is pasted as follows:

| Text | Result |
| --- | --- |
| One value | For each selected column, the current row's cell must allow the change. Otherwise the entire column is skipped. If the change is allowed, the value is pasted into the selected cells of that column, including the current row even when it is outside the selected rows. Without a selection, it is pasted into the current cell. |
| Several values separated by tabs or line breaks | The values are pasted starting at the current cell: into successive shown columns and successive rows in the group's order. If there are not enough rows, new objects are created only for an object group consisting of one object whose base class is a concrete user class. The web client asks for confirmation before pasting several values. |

Pasting uses the property's [change event](Form_events.md#property), with the [event source](Form_events.md#source) set to `PASTE`. Within the columns where pasting is allowed, cells that the form does not allow to change, including read-only cells, are skipped without shifting the other values. The pasted text is parsed for the input type requested by the change event handler, which can differ from the displayed value's type. If parsing fails, the handler receives `NULL`. For an object of a custom class, the parsed value goes through the [lookup among offered values](Primitive_input_INPUT.md#list).

### Calendar {#calendar}

In the web client, an object group can be displayed as a *calendar*. Each object collection of the group is shown as an event on its date or in its period. The user browses the dates by month and week, and also by day when the dates have a time.

The calendar uses the properties of the group in the [table column](#property) view and finds them by their [export/import names](Structured_view.md#extid). The dates of events are given by the *date properties* among them, those of the `DATE`, `DATETIME` or `ZDATETIME` class. Events are placed by the first date property, in the order of the form, named `date`, `dateTime`, `dateFrom` or `dateTimeFrom`, or by the first date property when none has any of these names. The user can switch to any other date property with a drop-down list in the calendar header. A date property named `dateFrom` or `dateTimeFrom` gives the start of a period, which ends at the date property named `dateTo` or `dateTimeTo` respectively. For `DATE` the end of a period is the last day of the event. An object collection whose date or period end is `NULL` is not shown.

A group that the form displays as a calendar must have a date property, and a property that starts a period must have its end property. Both are checked when the server starts. The user can also switch a group that the form displays as a table to the calendar, with a button in the system toolbar of the table, if the toolbar shows the view buttons and the group has a date property.

| Class of the date property | Event | Views |
| --- | --- | --- |
| `DATE` | takes whole days | month, week |
| `DATETIME`, `ZDATETIME` | has a start time, and a period also has an end time | month, week, day with a time scale |

The calendar opens in the month view, on the month that holds the date of the current object or, when there is no such date, on the current month. A week starts on Monday. A day of the month or week view that holds more events than fit shows a link to the rest.

The text of an event is:

1. the value of the property named `caption`, if it is not `NULL`;
2. otherwise, the value of the property named `name`, if the group has one;
3. otherwise, the values of the first (up to three) properties pinned in the table, except `NULL` ones, separated by a hyphen with spaces around it, if at least two properties are pinned and at least one of these values is not `NULL`;
4. otherwise, the value of the first property whose class is integer, numeric without a fractional part, or string.

A property named `image` adds the image given by its value before the text. An event takes the background and text colors set for the rows of the object group, and a property named `color` sets the background instead when its value is not `NULL`.

The user moves an event by dragging it to another day or, in the day view, to another time, and stretches a period by dragging its end: a `DATE` period in any view, a date-time period in the day view only. Moving changes the date property and, for a period, the end property as well, so that the period keeps its length. Stretching changes the end property, and the start keeps its value. The calendar passes the dates of an event to the [change events](Form_events.md#property) of their properties, both dates of a period even when one of them keeps its value, with the [event source](Form_events.md#source) set to `CUSTOM` and the new value in place of the user's input. A property that the form does not allow to change, a read-only one included, is not changed. As with the user's input, the changes go into the form's [session](Change_sessions.md) and are saved with its other changes, and [constraints](Constraints.md) check them like any other changes. If a constraint prevents saving them, the event stays where the user put it until the user moves it again or cancels the changes.

A click on an event makes its object the current one and shows the table's [record](Form_design.md#record), if the table has one, over the event.

The calendar filters the object collections by the range of dates it shows, using the date property and, for a period, the end property as well, so that a period overlapping the range passes. The filter changes when the user goes to other dates or switches the view or the date property. When the dates shown hold more object collections than the calendar reads at a time, it shows only some of them. When `1000` or more object collections have been read, a note under the calendar offers the user to show all of them, and showing all reads the rest unless the developer has specified the page size of the group explicitly.

### Object trees {#tree}

The platform also allows to display multiple object groups in one table simultaneously. This happens similarly to the [object group hierarchy](Static_view.md#hierarchy) in a static view, i.e. if we have two groups `A` and `B` then, in the "joined" table, the first object collection from `A` is displayed first, then all object collections from `B` (as filtered), then a second object collection from `A`, then again all the object collections from `B` and so on. In this case, it is highly desirable that the filters for `B` used all objects from `A`, since otherwise combining these groups into a single tree doesn't make sense. Initially, when a form is opened in the table, only objects of the topmost object group are displayed, but at the same time, a special column is created on the left of the table, using which the user can open nodes on his own and thus view only objects of interest in the lower object groups. Another function of this created column is to demonstrate the nesting of nodes by tabulating the elements inside this column (this allows the user to better understand what level of the hierarchy he is currently at).

<a className="lsdoc-anchor" id="treegroup"/>

Object trees also can be used to display hierarchical data (such as classifiers). In this case, the descendants of the object collection of a group in the tree can be not only object collections of lower groups but also object collections of the same group (such an object group shall be called *hierarchical*). To determine these child object collections in a hierarchical object group, it is necessary to define an additional filter for it – which, unlike regular filters, can refer not only to the values of the filtered object collections but also to the values of the "upper in the tree" object collection (the same approach is used in the [recursion](Recursion_RECURSION.md) operator). It is highly desirable that the hierarchical filter uses all the values of the upper object collections, since otherwise, as with filters between different groups of objects, creating such a tree doesn't make sense. Initially, it is assumed that all values of the "upper in the tree" object collection are `NULL`.


:::info
In the current platform implementation, hierarchical groups allow only trees to be displayed (not directed graphs). Accordingly, it is allowed to use only values of the upper object collections and properties that take lower (filtered) values of objects as input for a hierarchical filter (so that it is guaranteed that the same tree node cannot be reached in different ways)
:::

The properties of different object groups in the tree are arranged in columns under each other, that is, the first column displays the first properties of each object group, the second column displays the second ones, and so on. The total number of tree columns is determined by the last group of objects on the tree (all "extra" properties of the upper groups are simply ignored).

### Property views {#property}

Any property or action can be displayed on a form in one of the following *views*:

-   *Panel* (`PANEL`): a separate component that displays a property caption and this property value for the current values of the form objects.
-   *Toolbar* (`TOOLBAR`): similar to a panel, but this component has a different default location (immediately below the table), and if the table to which a toolbar belongs is hidden then the toolbar is hidden with it.
-   *Popup* (`POPUP`): similar to a panel, but placed inside a collapsed popup that the user opens with a separate button. Suitable for properties that only need to be shown on demand.
-   *table column* (`GRID`): a separate column in the table that displays the property values for all object collections (rows) in the table.

For each object group, you can specify which *default view* the properties of this group will be displayed in (by default, this view is a table column). If the property has no parameters (that is, it does not have a display group), it is displayed in a panel. Actions are always displayed in a panel by default.


:::info
For the remainder of the section, the behavior of properties and actions is exactly the same and so we will use only the term property (behavior is absolutely identical for actions).
:::

If necessary, the developer can explicitly specify which view a property should use. A property in the table column view whose display group is not shown as a table (its view is `PANEL`, `TOOLBAR` or `POPUP`) is displayed in the view of that group.

If at any point there are no properties displayed in the table for the object group, the table is automatically hidden.

By default, the caption of each property on the form is the title of the property itself. If necessary, the developer can specify a different caption, or, if you need even more flexibility, use a property as a caption. This caption property can receive [upper](Form_structure.md#groupcolumns) objects of the displayed property as input. It is also worth noting that if [groups-in-columns](Form_structure.md#groupcolumns) are defined for the property, then it is desirable to have different captions for the created columns (in order to distinguish them somehow): in this case, it is recommended to use a property that receives all (!) objects of the defined group-in-columns as input.

In addition to the captions, you can define colors (both the background color and the text color) for each property view on a form, as well as a condition that needs to be met for the property to be displayed. Like the caption, each of these parameters is defined using some property.

In the web client a value of the `HTML` or `HTMLTEXT` [class](Built-in_classes.md), and a caption, a comment, a tooltip or a message with a tag in its text, is drawn as markup. Only what shows and formats is taken from the markup: text formatting, tables, lists, links, `svg` shapes, images, CSS classes and styles. What runs or takes input (a script, an event attribute such as `onclick`, a frame, an input field) is left out, and so are a style that loads a file and an image from the application's own server other than an application's file. What is drawn does not go outside its element, whatever its position. A page is shown by a value of the `HTMLLINK` class, and markup that runs by a [custom view](Custom_views.md).

After a change made in the form's [session](Change_sessions.md), the form reads again only the views whose property depends on the changed data, together with the views of the object groups whose objects or rows changed. The other views keep the values they have.

A property whose value is an object of a [user class](User_classes.md) displays only the internal identifier of that object — a number that tells the user nothing. So instead of the object link itself, a form usually displays a [composition](Composition_JOIN.md) through it — for example, the caption of the linked object. A write through such a composition [passes](Property_change_CHANGE.md) into the link, so when editing, the user chooses the linked object. When the composition goes through several links in a row (`name(agent(listing(i)))` on a form with the object `i`), the write goes into the first link from the form object — `listing(i)`: the user is offered the objects of that link's class (`Listing`), displayed by the rest of the chain (`name(agent(l))`), and not the objects behind the further links. Those further links (`agent(...)`) and their objects are not changed.

<a className="lsdoc-anchor" id="select"/>

If such a composition through a link can be changed, and its outer part — the view of the options, for example the caption of the linked object — is unique among the matching objects, the web client shows the value as a *selection element*: the list of all the objects the choice dialog would offer, displayed by that view. The user picks one of them, and the picked object is written into the link. A stored property whose own name reads, in camelCase, as `name`, `id`, `number` or `caption` is presumed unique outright, without consulting any statistics — this covers a typical composition like the caption example above. For any other property, whether the options are unique is trusted only above `minInterfaceStatForValueUnique` matching objects (`100` by default): at that count or below, the platform doesn't trust its own row-count statistics enough to answer either way, and no selection element is built. Above that count, the kind of element is determined by the [working parameters](Working_parameters.md): if the total length of the views of all options does not exceed `maxLengthForValueButton` (`40` by default), and in a table column `maxLengthForValueButtonGrid` (`10` by default), a button group is drawn — adjacent toggle buttons with the picked option highlighted; otherwise, outside a table column, with at most `maxInterfaceStatForValueList` (`3` by default) options — a list, a column of radio buttons (in a horizontal container, the same button group); otherwise, with at most `maxInterfaceStatForValueDropdown` (`20` by default) options — a dropdown, a standard drop-down list (a `select` element) that shows the picked option and opens the others on click, without text entry; with more options no selection element is built, and ordinary editing is used. If the property can be `NULL`, the element also allows clearing the value: clicking the picked option again (in a dropdown, an empty option) writes `NULL`. For a property shown read-only, no selection element is built automatically. The kind of element can also be set explicitly or disabled in the [form design](Form_design.md).

What these thresholds are compared against is not the actual number of options but its estimate from the statistics of the condition that selects the options, and the total length estimated as that number multiplied by the average length of a value of the view's class. If the estimated number of options exceeds the dropdown limit, no element is built. The actual number and length are read instead of the estimate only if the view of the options does not depend on the form's current objects and the condition either does not depend on them either, or the estimated number of objects it selects is at least the estimated number of objects in the whole class (then the whole class is read — except for an explicitly set input without an initial value, where the estimate remains in that case). The estimate is rough and can differ noticeably from the actual number of matching objects, so the element may be built even with many actual options (all of them are then shown in it), and not built with few. A selection element is also built for a property whose change action is set explicitly as a [value input](Primitive_input_INPUT.md) of a custom-class object with a [set of offered values](Primitive_input_INPUT.md#list): the options are the objects of that set, also narrowed by the fixed filters of the class's selection form and, for an input that changes the property, by default by the [constraints](Constraints.md); the view is the displayed value given for the set — its uniqueness is not checked here; the kind of element is determined by the same thresholds. If the input has no initial value, the picked option is determined by the value of the shown property itself, so the element is built only when the class of that value is a built-in one compatible with the class of the displayed values. When no element is built, the object is entered in the editor of the displayed value's class with [suggestions](#async) from the set, or picked in the selection form. Disabling the selection element restores the ordinary execution of the change action — for such an input, entry in the field with suggestions. For the selection form to open right away, the change action itself has to open it.

The default actions of a property whose value is an object - editing that object, or choosing another one in a dialog - are built for any such property whose view can be changed. The working parameter `onlyUniqueObjectEvents` (`false` by default) restricts them to the properties whose view is unique, which can leave a great many properties without them. These actions are built and kept as the forms are prepared, so a change of the parameter takes effect only after a server restart.

<a className="lsdoc-anchor" id="multiselect"/>

A selection of several values is built for a [grouping](Grouping_GROUP.md) that concatenates strings (`CONCAT`) when the concatenated view is taken under a condition and that condition is a single changeable logical property of the grouped object and the result's parameters, most often a data one: `in = DATA BOOLEAN (Book, Tag)` and `tags(Book b) = GROUP CONCAT name(Tag t) IF in(b, t), ', ' ORDER name(t), t` (the condition can also be moved into the selection of the group's elements: `GROUP CONCAT name(Tag t), ', ' ORDER name(t), t WHERE in(b, t)`). The web client shows such a property not as a string but as a selection element over the objects whose view is not `NULL`. The user checks and unchecks options, each toggle writes `TRUE` or `NULL` into the condition for that object, and the concatenated string is merely recomputed. The condition may also be a composition with a write path (`in(b, t) AND active(t)` — the write goes into `in`), but not a chain of several conditions (`name(t) IF active(t) IF in(b, t)`) and not a property without a write path. A concatenation of only a part of the group (`TOP`) is not shown as a selection element. The kind of element is determined by the same working parameters and statistics as for a single selection: if the total length of the views does not exceed `maxLengthForValueButton` (in a table column, `maxLengthForValueButtonGrid`) — separate toggle buttons; otherwise, outside a table column, with at most `maxInterfaceStatForValueList` options — a column of check boxes (in a horizontal container, the same buttons); otherwise, with at most `maxInterfaceStatForValueDropdown` options — a dropdown in which several values are checked; with more options — a text field with a drop-down list: the options are not loaded whole but looked up by the typed text. The set of options is defined by the concatenated view itself, so to offer not all objects of the class, the view is taken under an additional condition in its own parentheses: `GROUP CONCAT (name(Tag t) IF active(t)) IF in(b, t), ', ' ORDER name(t), t` — only the matching objects are offered and concatenated (an already checked object that no longer matches stays checked in the element, but without a caption). An explicitly specified change action replaces the built-in editing: no selection of several values is built for such a property.

On the desktop client, `showNotDefinedStrings` (`false` by default) marks a genuinely absent (`NULL`) string-typed value with an explicit placeholder instead of a blank cell: "Not defined", or "Required" if the property must be filled in. An empty string value goes the other way: with the setting off, it is marked as "Empty string" so it isn't mistaken for a blank cell; turning the setting on renders it as a literal blank instead.

### Filter group {#filtergroup}

In order to provide the user with an interface for choosing filters to apply, they can be combined into *filter groups*. For each of these groups, a special component will be created on the form: the user can use it to select one filter from the group as the current active filter. If several filters in one group are applied to different object groups, then the component will be displayed for the last of them. Besides the specified filters, the component by default contains the `(All)` item, allowing the user not to apply any of the group's filters.

The developer can specify a name for each filter group which can be used to access it in the future (for example, in form design).

### Custom filters/orders {#userfilters}

The user can change existing orders or add their own, as well as add their own filters using the corresponding interfaces:

-   Orders – by double-clicking on the column heading. If the form design places the sorting editor (`ORDERS`) in a container, users of the web client see and change sortings only in that editor. The column headers then show no sort indicators.
-   Filters – by using the corresponding button under the table for each object group. By default, the filter is set to the active property in the table, and filters it for equality to the entered value (for all types except case-insensitive string types, where the filter is set to include the entered string). If necessary, the developer can specify the default filtering type explicitly by using the corresponding option.

The developer can also declare a user filter for a property of the form in advance: its condition row is then shown in the user filter component of the property's object group as soon as the form opens, with the property and the comparison set and an empty value, and it filters nothing until the user enters a value. Such a row is permanent: the user changes its value and, with the filter controls shown, its comparison, but cannot remove it, and resetting all the filters only empties its value. The row is shown only while its component is present in the [form design](Form_design.md), where it can be moved or removed.

In the web client, when the platform draws both the table and its user filters, the table's keys also control the filters:

| Key | Result |
| --- | --- |
| F3 | Opens the editor of the first condition on the current column, keeping its comparison, negation and junction with the next condition. If there is no condition, the property's declared filter is used with its last comparison, or a new condition is added at the end with the property's default comparison. The current cell's value is put into the editor when the cell displays the value used for filtering. |
| Alt+F3 | Resets the conditions and opens the editor of a new condition on the current column. |
| Shift+F3, Escape | Resets the user filters immediately, including in manual apply mode. Escape is taken for this purpose while there are conditions or pending filter changes to reset. |
| Typing in a column | Starts editing a quick filter on that column, or on the property assigned to it for quick filtering. If quick search is enabled instead, typing selects a loaded row whose text starts with the typed characters, ignoring case, in the first sorted column, or the first column if none is sorted. |

F3, Alt+F3 and quick filtering require the user filter component in the form design. A cell whose displayed value differs from the value used for filtering does not supply that value to the condition's editor.

Enter in the open filter editor confirms the value. In automatic apply mode, this also applies the filters. In manual apply mode, the change remains pending until the user chooses Apply or presses Enter again on the filter's value cell after editing has ended.

In a condition that compares a string by equality, containment or `MATCH`, the value can list several values separated by `matchSearchSeparator` (`,` by default): a condition by equality or containment holds when the property's value equals or contains any of them, and for `MATCH` they are separate [search terms](#async). A separator that belongs to a value is escaped with a backslash (`\`). Text pasted into the open filter editor has its separators escaped, and its lines become separate values, empty lines skipped, so a column copied from a table or a spreadsheet filters by any of its values. A multi-line editor, such as that of a `TEXT` property, keeps the lines in one value. Ctrl+Shift+V pastes the text as it is.

When a React component draws the filters of a platform-drawn table, F3 sets the first condition on the current column using the current cell's value, with the same comparison, negation and junction rules. Alt+F3 replaces the conditions with one condition on that column. These keys do not change conditions when the current cell displays a different value from the one used for filtering. Neither key opens a platform editor, and typing in a column does not start quick filtering. The component edits the condition's value. Manual apply mode still leaves these changes pending until Apply.

When several filters are chained together with AND/OR, by default the junction between two conditions is drawn as a separator glyph (a vertical bar). The working parameter `useTextAsFilterSeparator` draws it as a clickable "AND"/"OR" text label instead, which also switches the junction when clicked.

### Async input value list {#async}

Typing into the list of values declared for a property, into a filter's value field, or into a "type to search" completion field, runs a query against the database on every keystroke rather than filtering an already-loaded list. A family of [working parameters](Working_parameters.md) tunes how that query is built and how many rows it may read.

The typed text matches candidates by full-text `MATCH` by default. `inputListSearchInsteadOfContains` set to `false` switches it to a plain substring `CONTAINS` instead. In `MATCH` mode, the character that separates several search terms typed into one field is `matchSearchSeparator` (`,` by default). The client also shows it in the field's search hint and escapes it if the user types it literally. With no explicit `ORDER` on the input list, results are read by an incremental-`LIMIT` strategy that stops as soon as enough are found. `inputListOrderByRank` switches that off and instead runs one query that always ranks candidates by full-text relevance.

The incremental strategy itself is shaped by: `asyncValuesNeededCount` (`15` by default), how many suggestions the dropdown wants; `asyncValuesMaxReadCount` (`1000`), how far that estimate may grow before the platform gives up on limiting the read and runs the query unrestricted; and `asyncValuesExtraReadCoeff` (`1.5`), the over-read multiplier applied to the estimated hit rate, and again, geometrically, to grow the `LIMIT` on each retry if too few distinct results came back. If the underlying relation is estimated to have more rows than `asyncValuesMaxReadOrderCount` (`1000`), the query drops `ORDER BY` entirely for performance. The list of the property's own values — the completion offered when a value of a string class is entered directly, and in a filter's value field — is offered automatically once building it would cost fewer than `asyncValuesMaxReadDataCompletionCount` rows (`100000` by default) — except for a text/JSON/XML-typed property, which is left out of this automatic behavior and needs an explicit `inputlist` annotation to get one regardless of cost. At that cost or past it, every property needs the annotation. A `noinputlist` annotation turns off the list built from the values of the annotated property. The annotations do not concern the list of objects offered for a composition through a link (the search in the editor of such a property): it is turned off by the `disableInputList[Property]` flag of the [Reflection](System_Reflection.md) module, set for the composition or for the property that displays the objects and read at server start, after which editing opens the selection dialog. Set for a property whose value is entered directly, the flag turns off the completion in its editor. On a relation with an estimated size at or above `asyncValuesTooShortDataCompletionCount` rows (`100000`), typing `asyncValuesTooShortThreshold` characters or fewer (`-1` by default, meaning this guard is off) returns "String too short to search" instead of running the query, protecting large tables from a near-full scan on every keystroke.

When the user keeps typing while a previous request for the same field is still running, the platform interrupts that request's thread by default to free the resources it holds. `disableAsyncValuesInterrupt` turns this off for JDBC drivers that don't tolerate being interrupted mid-query. For a filter's own value completion, `useGroupFiltersInAsyncFilterCompletion` decides whether the object group's other currently active filters additionally narrow the candidates: `0` leaves them out and combines them in only when no list can be built without them, `1` combines them but the platform may still optimize the combination away, `2` (default) always combines them.

### Default objects selection {#defaultobject}

In the interactive form view, object group filters can change as a result of various user actions (for example, changing the upper objects of these filters, selecting filters in the filter group, etc.), after which the [current](Form_structure.md#currentObject) objects may no longer meet the conditions of the new filters. Also, when [a form is opened](Open_form.md), some objects may not be [passed](Open_form.md#params) or may be passed equal to `NULL`. In both of these cases, it is necessary to change the current objects, to some current *default objects*. The platform provides several options for selecting new current objects:

-   First (`FIRST`) - the first object collection (in accordance with the current order)
-   Last (`LAST`) – last object collection.
-   Previous (`PREV`) – the previous object collection (or as close to it as possible).
-   Undefined (`NULL`) – `NULL` values collection.

If none of these options is explicitly specified, the platform will try to determine whether the permanent filters in the group of objects are a) mutually exclusive for different values of the upper objects (if any), and/or b) the filter selects a very small percentage of the total number of objects of the specified classes. In both of these cases, it makes no sense to search for the previous object and, by default, the first object is selected (`FIRST`). In all other cases, the previous object (`PREV`).

For an object of a [built-in class](Built-in_classes.md) in a panel, whose values are not restricted by the filters of the object group, for any default objects type other than `NULL`, if the object value is not [passed](Open_form.md#params) when the form is opened and it has no previous value kept by the `PREV` type, the current value is set to the [default value](Built-in_classes.md#defaultvalue) of its class: for example, an object of the `DATE` class is initialized with the current date when the form is opened. To leave such an object equal to `NULL`, the `NULL` default objects type is set for the object group.

While a custom-class object has no current value — the *undefined* default objects type is set, or no object collection matches the active filters (in particular, there are no objects of the class yet) — the [views](#property) of the properties and actions that take this object as input are not shown on the form, wherever they are placed. This applies to views that use the object's current value: if the object's values come from the table rows or from a [group-in-columns](Form_structure.md#groupcolumns), the absence of a current value neither hides the view by itself nor removes the matching rows. Properties and actions that do not take this object — for example, the create-object action — remain. Properties with a display condition and the [selector](Form_events.md#predefined) property, through which the user picks the object, are not hidden on this ground either. But by itself this does not make ordinary changes of the missing object's properties possible — the entered value is not saved. So, for all the fields of an object card to be available from the very opening, the object is created before the card is opened rather than the card being built on an object without a current value. If the object is created by the [create action](#objectoperators) on the already open form, its fields become available after the creation.


:::info
It is worth noting that the selection of objects by default is pretty the same as the [object search](Activation_ACTIVATE.md#search) operation, where the search objects are:

-   for type `PREV`
    -   on opening a form: either the passed objects, or, if there are none, the last used objects for the form object class — the objects of that class (or of its descendants) that were current in the interactive forms of the same connection: the object this object group last had on this form, otherwise the one another group of this form last had, otherwise the one most recently current on any form.
    -   in other cases: the previous current object values
-   for other types
    -   on opening the form - passed objects
    -   in other cases – an empty object collection

[Search direction](Activation_ACTIVATE.md#direction) is determined by the object's default type (`PREV` here is equivalent to `FIRST`).
:::

### Object operators {#objectoperators}

When adding properties to a form, you can use a predefined set of operators that implement the most common scenarios for working with objects instead of using specific properties (thus avoiding the need to create and name these properties outside the form each time):

-   Object value (`VALUE`) – for a form object of [built-in class](Built-in_classes.md) , a special property with one argument will be added which displays the current object value and allows the user to change it. For [custom classes](User_classes.md), a property will be added which displays the object ID in the database. When you try to change it, it shows a dialog with a list of objects of that class. The selected value will be used as the current value of the object on the form.
-   Object interval (`INTERVAL`) – for a pair of form objects of the same [date or time class](Built-in_classes.md), a single property is added which displays the interval between them and, when both objects are displayed in a panel, lets the user edit it. When the interval is changed, the first object becomes its lower bound and the second object its upper bound.
-   Create object (`NEW`) – adds an action without arguments, which [creates](New_object_NEW.md) an object of the class of the passed form object (or the class explicitly specified by the developer), after which it automatically makes this object current. If the class has descendants, the user will be shown a dialog where he can select specific child class. If any filters are applied to the form object, for which the object is created, the system will try to [change](Property_change_CHANGE.md) the newly created object's properties so that it meets these filter conditions (as a rule, for created objects, the [default value](Built-in_classes.md#defaultvalue) of the class of each filter's value is written to that filter, and if the filter is a [conjunction](Logical_operators_AND_OR_NOT_XOR.md), each of its operands that is `NULL` gets the default value of its own class: this is the change to non-`NULL` described in [Simple constraints](Simple_constraints.md))
-   Edit object (`EDIT`) – adds an action with one argument, which calls the `System.formEdit` action (which, in turn, open the default [edit form](#edtClass) for the edited object class). 
-   Create and edit an object (`NEWEDIT`) – adds an action without arguments which creates an object of the form object class, calls the edit object action (`EDIT`), and if the input is not [canceled](Value_input.md#result), sets the added object as current.
-   Delete object (`DELETE`) – adds an action with one argument which deletes the current object.

You can also specify options for the last four operators (ignored for all other actions):

-   [New Session](New_session_NEWSESSION_NESTEDSESSION.md) (`NEWSESSION`) – in this case, the action added to the form will be executed in a new session. When opening forms in a new session, it is important to remember that changes made in the current session (form) will not be visible. Thus, this mechanism is only recommended if the form is opened from a form in which the user cannot change anything, or if the properties and actions of the two forms do not intersect in any way. Note that when the operator is used to create a new object (`NEW`) in a new session, the object is not only created but also edited (`NEWEDIT`) (otherwise, the session would immediately close and your changes would be lost).
-   Nested Session (`NESTEDSESSION`) – the action will be executed in a new nested session. As with a new session, `NEW` is replaced by `NEWEDIT`.

### Selection/editing forms {#edtClass}

For each form, you can specify that it is the default form for viewing/editing objects of a given class. In this case, this form will be opened when you call actions created using the operators for object operations (create/edit an object). The same form will be opened when the corresponding  [form selection](Open_form.md#form) option is used in the form opening operator.

If list/edit form is not defined for a class, the platform will create one automatically. This form will consist of one object of the class, along with all properties matching the class and belonging to the `System.base` [property group](Groups_of_properties_and_actions.md). Also, actions of [creating, editing and deleting](#objectoperators) an object in a [new session](#objectoperators) will be automatically added to the form, along with the [object value](#objectoperators) property if there are no properties from the `System.id` property group corresponding to the class of the object (that is, no "ID" of the object has been added to the form).

### Session owner {#owner}

Since a form is opened by default in the current session, it may not always be safe to apply/cancel changes to this session: for example, the changes made in other forms may accidentally be applied. To avoid such situations, the platform has the concept of a *session owner* – a form which is responsible for managing the life cycle of the session (for example, applying / canceling changes). By default, it is considered that a form is the session owner if the session did not have any other owner when the form was [opened](In_an_interactive_view_SHOW_DIALOG.md), the form is not opened read-only, and actions that change the session can be called on the form (in a nested session, the last condition is not required).

To implement the mechanism for working with session owners the platform uses a numerical [local](Data_properties_DATA.md#local) property called `System.sessionOwners`. Accordingly, this property is incremented by `1` when you open a form and decremented by `1` when you close it. Thus, it shows the nesting depth of the "form opening stack", and is `NULL` if the session has no owner and not `NULL` otherwise.

If necessary, the developer can explicitly specify when opening a form that this form is the owner of the session that it uses.


:::info
Session ownership only affects the display / behavior of system actions for managing the life cycle of a form / session. When using the remaining actions, it is recommended that the developer should consider the risk of applying the "wrong" changes by himself (and, for example, use the mentioned above `System.sessionOwners` property).
:::

### System actions for form/session lifecycle management {#sysactions}

The following system actions are automatically added to any form (their names are specified in brackets):

-   Refresh (`System.formRefresh`) - updates the current state of the form, re-reading all the information from the database.
-   Save (`System.formApply`) - saves the changes made on the form to the database.
-   Cancel (`System.formCancel`) - cancels all changes made on the *form*.
-   OK (`System.formOk`) – closes the current form and, if the form is the session owner, applies the changes to the database.
-   Close (`System.formClose`) - closes the current *form* and does nothing with the changes. If the form is the session owner and its session has unapplied changes to stored data (and the form is not shown as an in-place editor), the user is first asked to confirm the closing.
-   Drop (`System.formDrop`) – closes the current form and returns `NULL` as the selected object.

By default, these system actions have the following visibility conditions:

|Action|Condition|
|---|---|
|Refresh|If the form is not shown as an [embedded form or a popup](In_an_interactive_view_SHOW_DIALOG.md#location)|
|Save, Cancel|If the form is the [session owner](#owner) and is not shown as an embedded form or a popup. Cancel may not be shown if the platform determines that canceling the changes is guaranteed to lead to a change of the [initial values](Open_form.md#params) of form objects (i.e., selecting other objects)|
|OK|If the form is not shown as an embedded form or a popup and is either opened [synchronously](In_an_interactive_view_SHOW_DIALOG.md#flow) or the session owner|
|Close|If the form is not shown as an embedded form or a popup|
|Drop|If the form returns object values and `NULL` is allowed for at least one of them|

If necessary, all these actions can be shown/hidden by removing the corresponding components from the [form design](Form_design.md) and/or using the corresponding options in the [open form](Open_form.md) operator.

### Busy indicator {#busy}

While the client waits for a synchronous request to the server to return — applying changes, running an action, and so on — nothing tells the user a request is in flight until about the delay set by the working parameter `busyDialogTimeout` (`1000` ms by default) has passed, after which a busy indicator is shown. A lower configured value is not honored exactly — the desktop client never waits less than `1000` ms, and the web client subtracts about `500` ms of its own delay from it, down to a floor of `500` ms. In the web client the request is modal from the moment it is sent, not from the moment the indicator appears: input is blocked for the whole wait, and only the indicator is delayed — so a synchronous request shorter than the delay loses mouse and keyboard events with nothing on screen to explain it. The web client always shows a modal dialog. On the desktop client, `busyDialog` chooses between that same dialog — with a Cancel button and a periodically updated progress message (the default) — and, if turned off, a plain wait cursor with no way to cancel. On the desktop client, `maxRequestQueueSize` (`0`, meaning unlimited, by default) additionally caps how many of the client's own fire-and-forget asynchronous requests may be queued at once. Once the backlog reaches that size, further user-triggered requests are sent synchronously (and so become subject to the busy indicator above) instead of piling up, protecting the connection from being flooded by rapid repeated actions such as fast cell edits.

On the web client, a server log message that arrives while the Logs panel isn't the focused one is announced with a transient floating notification by default. `enableShowingRecentlyLogMessages` makes the panel briefly reveal itself instead. On the desktop client nothing marks the new message by default. The same setting makes its own Logs panel do that same brief reveal.

### Additional features {#extra}

You can specify an image file which will be displayed as the form's icon.

Also, the form can refresh itself automatically at a specified interval, by scheduling the `System.formRefresh` action to run periodically as a [form event](Form_events.md).

Hovering over a table column header, on either client, or over any other UI element on the web client, shows a detailed-info tooltip after the dwell time set by the working parameter `tooltipDelay` (`1500` ms by default; `0` disables it). On the desktop client, a non-header element still waits a fixed `1500` ms regardless of the configured value — `tooltipDelay` there only decides whether it gets a tooltip at all, not how long the wait is.

### Language

All of the above options, as well as defining the form structure, can be done using the [`FORM` statement](../language/FORM_statement.md).

The `inputlist` and `noinputlist` annotations of the asynchronous value list are written among the [property options](../language/Property_options.md) in the declaration of the property.

The page size of an object group is specified by the [`PAGESIZE`](../language/Object_blocks.md#pagesize) option of the object block.

The calendar is selected for an object group by the `CALENDAR` option of the [object block](../language/Object_blocks.md#objects).

The `CUSTOM` option of an object group or a property can name a JavaScript function that draws [the group's rows](../language/Render_functions.md#object-group) or [the property's value](../language/Render_functions.md#property), respectively. The group function uses [the object group's controller](../language/Render_functions.md#controller-methods) to change current objects and property values and ask for suggestion lists. The property function uses [the property's controller](../language/Render_functions.md#property-controller) to change its value and ask for suggestion lists. In a property's `CUSTOM` option, the JavaScript function named after `CHANGE` supplies [the property's editor](../language/Edit_functions.md#custom-editor).

### Open form

To display the form in the interactive view, the corresponding [open form](Open_form.md) operator is used in [interactive view](In_an_interactive_view_SHOW_DIALOG.md).

### Examples

```lsf
date = DATA DATE (Order);
FORM showForm
    OBJECTS dateFrom = DATE, dateTo = DATE PANEL
    PROPERTIES VALUE(dateFrom), VALUE(dateTo)

    OBJECTS o = Order
    FILTERS date(o) >= dateFrom, date(o) <= dateTo
;

testShow ()  {
    SHOW showForm OBJECTS dateFrom = 2010_01_01, dateTo = 2010_12_31;

    NEWSESSION {
        NEW s = Sku {
            SHOW sku OBJECTS s = s FLOAT;
        }
    }
}
```

```lsf
FORM selectSku
    OBJECTS s = Sku
    PROPERTIES(s) id
;

testDialog  {
    DIALOG selectSku OBJECTS s INPUT DO {
        MESSAGE 'Selected sku : ' + id(s);
    }
}

sku = DATA Sku (OrderDetail);
idSku (OrderDetail d) = id(sku(d));

changeSku (OrderDetail d)  {
    DIALOG selectSku OBJECTS s = sku(d) CHANGE;

    //equivalent to the first option
    DIALOG selectSku OBJECTS s = sku(d) INPUT NULL CONSTRAINTFILTER DO {
        sku(d) <- s;
    }
}
```

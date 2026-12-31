---
slug: "/Form_design"
title: 'Form design'
---

The *form design* defines how a [form](Forms.md) is displayed in the [interactive](Interactive_view.md) view. Parts of the form can also be drawn by the application's client code instead of the platform: these are [custom views](Custom_views.md).

As with any GUI, form design is a hierarchy whose nodes are *components*. Components, in turn, can be:

-   *containers*: components that contain other components.
-   *base components*: graphical views of the elements described in the [form structure](Form_structure.md) and the form [interactive view](Interactive_view.md).

Each component must have its own unique name within *the form*. 

### Containers {#containers}

All children of any container make an ordered list. It is necessary to determine how the child components of each container on the form should be placed. To do this, horizontal, tabbed or lines options can be specified for a container.

By default, any container being created is vertical.

A container can be given a *caption* — a fixed text or the current value of a property, in which case it depends on data and changes with it. The caption of the form's main container (`BOX` in the [default design](#defaultDesign)) is the caption of the form in the interactive view: it is shown as the caption of the form's window or tab. By default it is the caption given when the form is declared. It does not affect the caption of the form element in the [navigator](Navigator.md).

If at some point a container has no child components , or they are invisible, it is automatically hidden. In turn, if a component is not a child of any container, then it will not be shown on the form.

A container with a caption is *collapsible* by default. A toggle next to the caption collapses it, and the design can have it start collapsed. The same default applies to a popup container even without a caption. The [working parameter](Working_parameters.md) `disableCollapsibleContainers` (`false` by default) removes that default, leaving collapsible only the containers whose design asks for it explicitly. Its two halves take effect at different times: the toggle disappears as soon as the parameter is set, while the initial folded state given in the design is dropped only for a design built after that, that is, after a server restart.

#### Hidden components {#hidden}

The server does not read the contents of an unselected tab or a collapsed container. Closing a popup container stops reading its contents only if the container is collapsible. The server also skips components hidden by their own display condition or that of an enclosing container, children of a React view that the platform draws but the view does not place, and components a React view reports as hidden. A container the view draws itself counts as shown until the view reports otherwise.

The server stops reading an object group's rows only when all the places on the form that need it are hidden. Until reading resumes, the table keeps the rows last sent.

For a property hidden in an unselected tab, a collapsed container or a closed collapsible popup container, a value that changes while hidden is not read until the property is shown again. The same rule applies when a React component reports that it does not show the property itself or a component containing it, and to the values of a table's properties that change while the manual update mode of their object group holds its updates back. Until such a value is read, the clients keep showing the value they have. It is empty for a property not shown before, and it is cleared for a table's property once its object group is switched to another view, and for any property once the objects its values go by — a table's rows, the columns of a property grouped in columns — are read anew. In a table or panel of the standard view, the web client marks such a value as possibly out of date. A pivot, map or calendar view marks no single value. When a property is hidden by its own display condition or that of a container above it, the server instead removes it from the set of displayed properties and stops sending its values until it is shown again. Values needed by a visible part of the form continue to be read there.

While a property or an action is hidden by its own display condition or that of a container above it, the server refuses a client's calls of it: to change it, paste into it or run it, to look up its values or the options of its input, to count its statistics, to group by it and to copy it. The condition is taken as the form has last shown it to the client: for a property grouped in columns, by the column the call names; over the rows of a table, by the current row, whatever row the call names — to forbid a change row by row, use [`READONLYIF`](../language/Properties_and_actions_block.md). A [paste](Interactive_view.md#clipboard) skips the hidden columns, and so does a list of a table's sortings, filters or pivot columns that a client sends: it is taken without them. The same goes for a property that has such a condition of its own where the form does not evaluate it: the user has hidden the column, or the design has removed the property. With no condition, neither refuses a call. Nothing is refused because a property is in an unselected tab, a collapsed container or a closed popup one.

The first server response after a component is shown again brings current values for the contents that have become visible, except for updates held back by an object group's manual update mode. Showing the component does not apply those pending updates.

A component's caption, image and comment continue to be read when they are displayed outside its hidden contents, for example in the title of an unselected tab. An action's labels and a list property's labels follow the visibility of the action or property itself. Hiding the whole form on screen, for example by switching to another form's tab, does not by itself stop the server from reading the form.

### Base components

When defining the form design, the developer can use the following base components, which are created automatically based on the form structure:

*Object groups / trees*:

-   *Table/Tree* (`GRID`): a component consisting of rows and columns in which the rows correspond to object collections of the corresponding [group of objects](Form_structure.md) and columns correspond to [properties](Properties.md) and [actions](Actions.md).
-   *System toolbar* (`TOOLBARSYSTEM`): a panel consisting of buttons with which the user can execute various system actions on the rows in the table. Automatically hidden if the table becomes invisible.
-   *User filter* (`FILTERS`): a component with which the user can create and apply their own filters to a table.
-   *Sorting editor* (`ORDERS`) – a component that lets the user change the [sortings](Interactive_view.md#userfilters) of a table or tree in the web client. By default, the editor is not placed in any container.
-   *Calculations* (`CALCULATIONS`): a component that shows the results of aggregate calculations over the table columns (for example, column sums).

*Filter groups*

-   *Filter group* (`FILTERGROUP`): a component with which the user can activate the filters they need in a form's [filter groups](Interactive_view.md#filtergroup).

*Properties / Actions*

-   *Property panel* (`PROPERTY`): a component that displays the title and current value of a property. The caption can be either to the left of the value cell or at the top. Not shown if the property is displayed in the table.

#### Table record {#record}

The components the design adds to the table of an object group — `MOVE` or `NEW` inside `GRID(<object group>) { ... }` — make up the table's *record*: the card of the current object, which the map and the calendar [views](Interactive_view.md#objects) show over the marker or the event the user clicks, and a custom view next to an element of its own that it specifies when changing the current object, if anything in it is shown. The table and the pivot table do not show the record. A tree has no record.

### Value cell rendering {#cellrender}

In the web client, a property value cell is normally an ordinary block that turns into an editor when the user starts editing. A property of a text-based class shown in a panel can instead be drawn as a real input field right away, which is what the [working parameter](Working_parameters.md) `useInputTagForTextBasedInPanel` (`1` by default) decides: `0` draws it as an input field in every theme, `1` only in a bootstrap theme, `2` never. The property still has to be editable and its class has to have a matching input type. HTML, rich text and links are never drawn this way, while a `BOOLEAN` always is, regardless of this parameter.

Over the value cell the client draws a *cell toolbar*: the loading indicator of the property, and the buttons of the actions moved into the cell for quick access. Three parameters remove it: `noToolbarForInputTagInPanel` (`false` by default) for a panel property drawn as an input field, `noToolbarForBoolean` (`true`, so on out of the box) for every `BOOLEAN` in a panel and in a table alike, and `noToolbarForSelectDropdownInPanel` (`false`) for a property whose values are chosen from a dropdown, which is then drawn as a native selection element. Despite its name that last one is not limited to a panel, and since such a property has no quick-access buttons anyway, what it removes in practice is the loading indicator over it. The `toolbar` option of the [form design](#defaultDesign) wins over all three.

### Dimensions and components layout {#components}

The developer can control how the platform distributes the available container sizes between its internal components, as well as how these components will be located relative to each other.

First of all, for each component you can specify the *base* size that this component will receive in any case, regardless of the algorithm for placing its container.

A container rendered by a React component without a base height grows with what the component draws, as do the containers above it. If the content exceeds the form, the whole form scrolls — in a tab, its main container. With a base height, the container expands from it into the available space by its extension coefficient, and content that does not fit scrolls inside it by default. It stretches the form only when its own size does not fit.

To determine the final size of the components and their location inside the container, the following algorithm is used:

For each container, one of the directions is considered to be *dynamic*, and the other *static*. The dynamic direction is determined from the name of the container, for example, for a vertical container, the dynamic direction will be vertical; for a horizontal splitter it will be horizontal. For a columned or scrollable container, as well as a tab panel, the dynamic direction is considered to be the vertical. Further, depending on the direction:

-   Dynamic: all components are placed one after another, in the order they are added to the container. Also, *extension coefficient* (`flex`) can be specified for each component. In this case, the space remaining in the container (that is, minus the basic dimensions of all internal components) is divided between all components in proportion to their extension coefficients.

-   Static: *alignment* can be specified for each component (`alignment`). Its values can be *At the start* (`START`), *Center* (`CENTER`), *At the end* (`END`), or *Stretch* (`STRETCH`). In the first three cases, the component gets its base size as the final size, and is positioned in accordance with the specified type of alignment (that is, at the beginning, center, or end). If Stretch is used as the type of alignment, the final size of the component will be the size of the top container (but not less than the base size), and it will be located exactly in the center. 


:::info
For example, in the case of a vertical upper container, if the component is set to align at the start then it will be located on the maximum left of the container. If it is set to Stretch, the component will occupy all the space from the left to the right border.
:::

The column container breaks its static (horizontal) direction into `N` identical parts (where `N` is the number of columns): each part then has its own components, as if this part were a separate vertical container.

For base components, instead of a base size in pixels, you can specify the *automatic size* (the base size `-1`): the base size is then not fixed but follows the content of the component — for a table, its base height encloses the rows it has loaded plus the header. For a property the automatic size is specified for the [value cell](#valueWidth) (in the web client; the desktop client always sizes the cell by the value class): its height, and in a panel also its width, then follow the content instead of being determined by the value class. The width of a table column is still determined by the value class.

The properties layout in a table (or rather, the columns that display their values) is done the same way as if the table were a horizontal container, and the columns of the table were internal components of this container. 


:::info
In the web client, a table column with an extension coefficient of `0` keeps its base width. A stretchable column can have an explicit coefficient. For columns sized by the platform, see [default dimensions and layout](#defaultSizes).
:::

The caption and the value cell are placed inside the property panel in the same way as if the panel were a container (horizontal if the caption is on the left, vertical if at the top), in which the cell has an extension coefficient of `1`, the caption is `0` and the alignment of both is set to  `STRETCH` 

#### Property value cell sizes {#valueWidth}

When displaying properties, you can explicitly specify dimensions of the entire container (together with the caption, if the property is in a panel) and also the dimensions of the *value cell* itself. To do this, add the prefix `value` to the size name, e.g. `valueWidth`). Also, it is worth noting that these dimensions (those of the value cells, and not the entire container) are also used to determine the column widths if the property is displayed in a table.

For property value cells, it is also possible to specify the base width not in pixels, but using a *sample value* (`widthValue`) In this case, the platform takes into account the user's font/mask/locale to calculate and set the width in pixels so that the user can see exactly the specified sample value (no more, no less). It is assumed that the sample value must be either a string or of a class equal to the class of the property value.

In addition, cell widths can be specified in *characters* (`charWidth`), which is equivalent to giving a string sample value consisting of the given number of zeros.

In the last two cases (that is, when specifying the width as a sample value or in characters), if the property value class implies the presence of buttons on the right during [input](Primitive_input_INPUT.md) (for example, `DATE` class), then the width of this button (21 pixels) is added to the width of the property value cell.

### Default dimensions and layout {#defaultSizes}

By default, the extension coefficient and alignment for components are determined as follows:

|Component|Extension coefficient|Alignment|
|---|---|---|
|Table / Tree|`1`|`STRETCH`|
|Component inside scrollable containers, splitters and tabbed panel|`1`|`STRETCH`|
|Property panel inside a horizontal container or property in a table. The property values are objects of [built-in classes](Built-in_classes.md) of dynamic length (i.e. strings and numbers)|With of the value cell|`START`|
|Property panel inside a vertical container. The property values are objects of [built-in classes](Built-in_classes.md) of dynamic length (i.e. strings and numbers)|`0`|`STRETCH`|
|All others|`0`|`START`|

The `0` of the last row is not quite `0` for a column of a table. While the [working parameter](Working_parameters.md) `defaultFlexInGrid` (`true` by default) is on, a column whose values are of a fixed size - `BOOLEAN`, a date, a colour, a file, an object of a user class, an action - gets a tiny extension coefficient of `0.001` instead, so that it takes its share of the free width only after the columns of dynamic length have taken theirs. With the parameter off such a column keeps `0`: it never grows past its base size, and the width the user drags it to is not remembered either, since a saved width applies only to a column whose extension coefficient is not zero.

The base container size (except the tab panel) is equal by default to the sum of the base sizes of all its child components for the dynamic direction, and the maximum for the static direction. The base height of the tab panel is the sum of the base height of its current tab and the height of the tab title bar, the base width is the same as the base width of the current tab.

The base size of a table or tree is computed by default from its content: the height encloses `lineHeight` rows (`5` by default) of the base row height — the tallest value cell of its columns by its explicit height, `charHeight` or class — plus the header, the width — `lineWidth` columns of the average base column width (by default all the columns when there are at most three, otherwise from three to six, growing with the number of columns), for a tree plus its hierarchical column (by default its width is the sum over the object groups of the tree: `20` pixels per ordinary group and `80` per hierarchical group). The base size of the property panel is determined in the same way as if the panel was a container (horizontal if the caption is on the left, vertical if it is at the top) consisting of the caption and the value cell. The base size of the remaining base components (as well as the caption in the property panel) is determined in such a way as to enclose all the text contained in them.

#### Property value cell dimensions

The following formulas are used by default to determine the width of a property value cell:

|Property value class|Width unit   |Width/Value|
|--------------------|-------------|-----------|
|Strings             |In characters|`IF length <= 12 result = length ELSE IF length = INFINITE result = 15 ELSE result = 12 + (length - 12) ^ 0.7`|
|Numbers             |In characters|`IF length <= 6 result = length ELSE IF this = DOUBLE result = 10 ELSE result = MIN(6 + (length - 6) ^ 0.7, 10)`<br/>Where `length = integerPart + precision`|
|`COLOR`             |In pixels    |`40`|
|Files and file links|In pixels    |`18`|
|`BOOLEAN`           |In pixels    |`30`|
|`DATE`              |Sample value |`1991_11_21`|
|`DATETIME`          |Sample value |`1991_11_21_10:55:55`|
|`TIME`              |Sample value |`10:55:55`|
|User classes        |In characters|`13`|

The default height of a property value cell is equal to the height of the font used, except properties whose values belong to the `TEXT`, `RICHTEXT` and `HTMLTEXT` classes (in this case, the height is four times the font height, and the width is that of a string of unlimited length). In a panel this height is the base size of the cell, which does not change with the content: text longer than four lines scrolls inside the input field or the rich text editor, while the content of a cell shown as is - HTML, read-only text - is clipped by default.

### Window size {#windowSize}

If the form opens in [window](In_an_interactive_view_SHOW_DIALOG.md#location) mode it does not have an upper container, so you need to determine this window's initial size. This size is determined similarly to the default base size, the only difference is that for tables/trees the default size is determined not as the default base size but by the rows loaded at opening (similar to the automatic size), within the screen size.

The size is computed from the content present at the moment the window opens and does not change afterwards (only the user can resize the window). In the web client, a container rendered by a React component is measured as the component first draws it, from the form's first data, before the window size is computed; what the component draws later — more rows, data that arrives afterwards — is not measured, so content that grows after the opening does not fit the window and pushes the components below it, including the system buttons, past its edge. A component's base size is taken as the minimum when the window size is computed, so a container whose content grows after the opening is given a base size. Content that does not fit in it scrolls inside the container by default.

Measuring and fixing the size at opening is the default mode of the form's main container. If the form's design explicitly gives the main container the base size `-1` — in both directions or only in height — the window is not measured and not fixed in that direction but follows the content, including content drawn later. The window is then centered only at opening, by the content present at that moment, its height is not capped at the screen height — a window taller than the screen scrolls as a whole — and tables on such a form do not fit their height to their rows, keeping their base height with their own scrolling.

A form opened as a tab is sized by the forms window, so a base size is not needed to determine its outer size.

### Default design {#defaultDesign}

An automatic design can be created for each form, based on the form's structure. The developer can modify the automatic design or create a design from scratch.

The automatic design is generated as follows:

-   `BOX`: contains all the components of this form. Vertical container. Extension coefficient: `1`, alignment: `STRETCH`.
    -   `PANEL`: contains components of the properties that are displayed in `PANEL` [view](Interactive_view.md#property)  and [display group](Form_structure.md#drawgroup) of which is undefined (the property has no parameters). The internal structure and layout are similar to the internal structure and layout of the object group container. 
        -   `GROUP...`
    -   `OBJECTS`: contains all the components that are created for object groups/trees on this form. Vertical container. Extension coefficient: `1`, alignment: `STRETCH`.
        -   `BOX(<object group/tree>)`:  contains all the components of this group of objects. Vertical container. Extension coefficient: `1` (`0` for an object group in `PANEL`, `TOOLBAR` or `POPUP` view, which shows no table), alignment: `STRETCH`.
            -   `FILTERBOX(<group of objects / tree>)`: contains the user filter of the object group together with its controls. Horizontal container.
                -   `FILTERS(<group of objects / tree>)`: base component of the User filter. Alignment: `STRETCH`.
                -   `FILTERCONTROLS(<group of objects / tree>)`: base component of the user filter controls. Alignment: `CENTER`.
            -   `GRID(<group of objects / tree>)`: the base component of a Table.
            -   `TOOLBARBOX(<group of objects / tree>)`: contains all the components of a toolbar (responsible for layout inside the toolbar). Horizontal container. Alignment: `STRETCH`
                -   `TOOLBARLEFT(<group of objects / tree>)`: the left side of a toolbar. Horizontal container. Alignment: `CENTER`.  
                    -   `TOOLBARSYSTEM(<group of objects / tree>)`: the base component of the System toolbar. Alignment: `CENTER`.
                    -   `POPUP(<group of objects / tree>)`: a collapsed popup container (shown as a "⋮" menu) that contains the components of the properties displayed in the `POPUP` [view](Interactive_view.md#property) and [display group](Form_structure.md#drawgroup) equal to the specified one, and the components moved into it.
                -   `TOOLBARRIGHT(<group of objects / tree>)`: the right side of a toolbar. Horizontal container. Extension coefficient: `1`, alignment: `CENTER`.
                    -   `CALCULATIONS(<group of objects / tree>)`: base component of the table calculations. Extension coefficient: `1`.
                    -   `FILTERGROUPS(<group of filters>)`: contains all the components that are created for filter groups corresponding to a object group. Horizontal container. Alignment: `CENTER`.
                        -   `FILTERGROUP`: base component of a Filter group. Alignment: `CENTER`.
                    -   `TOOLBAR(<group of objects / tree>)`:  contains the components of the properties displayed in the `TOOLBAR` [view](Interactive_view.md#property) and [display group](Form_structure.md#drawgroup) equal to the specified one. Horizontal container. Alignment: `CENTER`.
                        -   `PROPERTY(<property>)`: base component of the Property Panel.
            -   `PANEL(<group of objects / tree>)`: contains the components of the properties displayed in the `PANEL` [view](Interactive_view.md#property). Vertical container. Alignment: `STRETCH`. If several properties belong to [groups](Groups_of_properties_and_actions.md) for which it is necessary to create separate containers, then a corresponding hierarchy of containers is created for them and the components of these properties are placed in it:
                -   `GROUP(<property group>, <group of objects / tree>)`: contains components of properties that belong to the specified object group and property group (or do not belong to any property group: in this case the property group is not specified, for example `GROUP(,a))`. Vertical container with three lines: the children are laid out in three columns, or, when there are no more than three of them, in a single horizontal line.
                    -   `PROPERTY(<property>)`: base component of the Property Panel.
    -   `TOOLBARBOX`: contains property components that are displayed in `TOOLBAR` [view](Interactive_view.md#property) and have no [display group](Form_structure.md#drawgroup) (for example, the property has no parameters). The internal structure and layout are similar to the corresponding internal structure and layout of an object group (except for `FILTERGROUPS`, which does not make sense when there is no object group, and therefore is not present in this container). This container is added to the end of `BOX`, and components that the form design adds to `BOX` in the order of insertion are placed above it.
        -   `TOOLBARLEFT, TOOLBARRIGHT, TOOLBAR...`

Two [working parameters](Working_parameters.md) change this automatic design. Both are read while it is being built, so changing either of them takes effect only after the server is restarted.

`verticalColumnsFiltersContainer` (`true` by default) lays the conditions inside `FILTERS` out in three columns, the way a `GROUP` container does, except that with one or two conditions it keeps the three columns instead of folding into a single line. With the parameter off, `FILTERS` is a plain horizontal container and all the conditions go in one row.

`toolbarTopLeft` (`false` by default) puts `TOOLBARBOX` above the user filter and the table instead of below them, and swaps the two halves inside it: `TOOLBARRIGHT` with the calculations, the filter groups and the toolbar properties comes first, and `TOOLBARLEFT` with the system toolbar and the `POPUP` menu goes to the right, each half taking the free width and aligning its own children the other way round as well. In the form's own toolbar the order of the system buttons changes too: Refresh moves to the end of them, OK and Close to the front. For a tree only the vertical move applies - the halves keep their order there.

### Default design example

```lsf

FORM myForm 'myForm'
    OBJECTS myObject = myClass
    PROPERTIES(myObject) myProperty1, myProperty2 PANEL
    FILTERGROUP myFilter
        FILTER 'myFilter' myProperty1(myObject)
;
```

The hierarchy of containers and components in the default design will look like this:

![](../images/Form_design_default_hierachy.png)

  

### Language

To set up the design of the form, use the [`DESIGN` statement](../language/DESIGN_statement.md). Its article also gives the complete tables of the properties of components of every kind (containers, components of properties and actions on the form, toolbars, grids) set by this statement.

The [CSS layout reference](../language/CSS_view_styles.md#layout) shows which CSS properties the web client uses to lay out form components. The [CSS classes for property values](../language/CSS_view_styles.md#property-value-classes) include `pending-cell`, which marks values that may be out of date.

A JavaScript function named in an object group's `CUSTOM` option draws the group's rows and can [show the table's record next to an element it supplies when changing the current object](../language/Render_functions.md#controller-methods).

### Examples

```lsf
DESIGN order { // customizing the design of the form, starting with the default design
    // marking that all changes to the hierarchy will occur for the topmost container
    // creating a new container as the very first one before the system buttons, in which we 
    // put two containers - header and specifications
    NEW orderPane FIRST { 
        fill = 1; // specifying that the container should occupy all the space available to it
        MOVE BOX(o) { // moving everything related to the object o to the new container
            PANEL(o) { // configuring how properties are displayed in the object o panel
                horizontal = FALSE; // making all descendants go from top to bottom
                NEW headerRow1 { // creating a container - the first row
                    horizontal = TRUE;
                    MOVE PROPERTY(date(o)) { // moving the order date property
                        // "override" the property caption in the form design (instead of the standard one)
                        caption = 'Date of the edited order'; 
                        //setting a hint for the order date property
                        tooltip = 'Input here the date the order was made'; 
                        background = #FF0000; // making the background red
                    }
                    MOVE PROPERTY(time(o)) { // moving the order time property
                        foreground = #00FF00; // making the color green
                    }
                    MOVE PROPERTY(number(o)) { // moving the order number property
                        // setting that the user should preferably be shown 5 characters
                        charWidth = 5; 
                    }
                    MOVE PROPERTY(series(o)); // moving the order series property
                }
                NEW headerRow2 {
                    horizontal = FALSE; // descendants - from top to bottom
                }
                MOVE PROPERTY(note(o));
            }

            size = (400, 300); //specifying that the container o.box should have a base size of 400x300 pixels
        }
        // creating a container that will store various specifications for the order
        NEW detailPane { 
            // marking that this container should be a tab panel, where its descendats are tabs
            tabbed = TRUE;
            fill = 1; // giving the tab panel all the remaining height
            alignment = STRETCH; // and stretching it to the full width of the container
            MOVE BOX(d) { // adding a container with order lines as one of the tabs in the top panel
                caption = 'Lines'; // setting the caption of the tab panel
                // making the row number column never have focus
                PROPERTY(index(d)) { focusable = FALSE; } 
                GRID(d) {
                    // making sure that by default the focus when opening the form is set to the row table
                    defaultComponent = TRUE; 
                }
            }
            MOVE BOX(s) { // adding a container with sku totals as one of the detailPane tabs
                caption = 'Selection';
            }
        }
    }
}

// splitting the form definition into two statements (the second statement can be transferred to another module)
DESIGN order {
    // removing from the hierarchy the container with the print and export buttons to xls,
    // thereby making them invisible
    REMOVE TOOLBARLEFT; 
}
```

The output is the following form:

![](../images/Form_design_example.png)

---
slug: "/DESIGN_statement"
title: 'DESIGN statement'
---

The `DESIGN` statement changes [form design](../paradigm/Form_design.md).

## Syntax

The syntax consists of nested blocks of *design statements*. The outer block, beginning with the keyword `DESIGN`, defines a [form](../paradigm/Forms.md) whose design will change: 

```
DESIGN formName [caption] [CUSTOM] {
    designStatement1
    ...
    designStatementN
}
```

Each `designStatement` describes one design statement. Design statements are of the following types: 

```
NEW name [insertPos] [{...}];
MOVE selector [insertPos] [{...}];  
selector [{...}];   
REMOVE selector;
propertyName = value;
```

The first three statements – *create* (`NEW`), *move* (`MOVE`), and *modify* – may in turn contain nested blocks of design statements. The design statements *remove* (`REMOVE`) and *change property value* (`=`) are simple single statements. Each design statement must end with a semicolon if it does not contain a nested statement block.

<a className="lsdoc-anchor" id="selector"/>

Each `selector` can be one of the following types:

```
componentName
PROPERTY(formPropertyName)
FILTER(filterName)
FILTERGROUP(filterGroupName)
PARENT(selector)
GROUP([propertyGroupSelector][,groupObjectTreeSelector])
noGroupObjectTreeContainerType
groupObjectTreeContainerType(groupObjectTreeSelector)
```

In turn, `groupObjectTreeSelector` can be one of two types:

```
groupObjectSelector
TREE treeSelector
```

## Description

Using the `DESIGN` statement the developer can manage the [design](../paradigm/Form_design.md) of the [interactive form view](../paradigm/Interactive_view.md) by creating, moving, and deleting containers and components, as well as changing their certain properties. By default, a [default design](../paradigm/Form_design.md#defaultDesign)  is created for each form, along with appropriate containers. If necessary, you can recreate the design without the default containers and previously configured settings. This is done using the keyword `CUSTOM`.  

Each block of design statements enclosed in braces alows to modify a particular component and its descendants. Let's call this component the *current component* or the *current container* if we know that the component should be a container in our case. In the external block following the `DESIGN` keyword, the form's main container `BOX` is the current component. There are the following design statements:

- The *create statement* (`NEW`) allows to create a new container, making it a descendant of the current one. The newly-created container will be the current component in the design statements block contained in this statement.
- The *move statement* (`MOVE`)  allows to make an existing component a direct descendant of the current container. This component is first removed from the previous parent container. The component being moved becomes the current component in the design statements block contained in this statement. 
- The *modify* statement allows to modify the specified component which must be a descendant (not necessarily a child) of the current container. The specified element will be the current component in the design statements block contained in this statement.
- The *remove statement* (`REMOVE`) allows to remove a specified component from the component hierarchy. The component to be removed has to be a descendant of the current container. 
- The *change property value statement* (`=`) allows to change the value of the specified property of the current component.

The component hierarchy described in this statement can have an arbitrary number of nesting levels and describe any number of components and their properties at each level.

To access design components, you can use their names or address property components on the form (`PROPERTY`), the parent component (`PARENT`), property group components (`GROUP`), and other base components/default design components. A property component created by a predefined [object operator](../paradigm/Interactive_view.md#objectoperators) is addressed by the operator name with its object mapping, for example `PROPERTY(NEW(o))`, `PROPERTY(NEW[Order](o))`, `PROPERTY(EDIT(o))`, or `PROPERTY(DELETE(o))`, unless the property was given an explicit name on the form.

## Parameters

### Common parameters

- `formName`

    The name of the form being changed. [Composite ID](IDs.md#cid).

- `caption`

    The new form caption in the interactive view mode — the caption of the main container `BOX`, which is shown as the caption of the form's window or tab. [String literal](Literals.md#strliteral). A data-dependent caption is set not here but by the `caption` property of the main container in the outer statement block (see [container properties](#containerprops)). The form caption doesn't change in the [navigator](../paradigm/Navigator.md).

- `name`

    The name of the container being created. [Simple ID](IDs.md#id).

- `insertPos`

    Specifying the insertion position of the component. It can be specified in one of the following ways:

    - `BEFORE selector`
    - `AFTER selector` 

        Specifying that the component must be added or moved just before (keyword `BEFORE`) or after (keyword `AFTER`) the specified component. The specified component must be a child of the current container. 

    - `FIRST`

        Keyword indicating that the component should be added or moved to the beginning of the list of child components of the current container.
  
    - `LAST`

        Keyword indicating that the component should be added or moved to the end of the list of child components of the current container. Unlike default addition, components inserted using `LAST` will always be positioned after all components added in the order of insertion.

    - `DEFAULT`

        Keyword indicating that the component should be added or moved in the order of insertion to the list of child components of the current container. This is the default value.

        The `TOOLBARBOX` container of the form is added to the form `BOX` with `LAST` semantics, so components added to that `BOX` in the order of insertion are placed above the toolbar. To place a component below the toolbar, use `LAST` or `AFTER TOOLBARBOX`.


- `propertyName`

    The name of the component property. The list of existing properties is provided in the tables below.

- `value`

    The value assigned to the corresponding container property. Acceptable value types are provided in the tables below.

    Where an expression is accepted, a literal given after it, in an extension of the form's design for example, replaces it. `background`, `foreground`, `font`, `placeholder`, `pattern`, `regexp`, `regexpMessage`, `valueTooltip` and `valueClass` of a property and its `class` in a table keep both, whichever is given first: the literal is the value where the expression returns `NULL`. `custom` of a container has a rule of its own (see [container properties](#containerprops)).

### Component properties {#component-properties}

|Property name|Description|Value type|Default value|Examples|
|---|---|---|---|---|
|`span`|Number of line cells the component occupies in a container laid out in several `lines` (or as a `grid`)|[Integer literal](Literals.md#intliteral)|`1`|`2`|
|`defaultComponent`|Specifying that this component should get the focus when the form is initialized. Can only be set for one component on the entire form|Extended [Logical literal](Literals.md#booleanliteral)|`FALSE`|`TRUE`<br/>`FALSE`|
|`activated`|Marks the component (a tab page) as the one initially selected in its tabbed container when the form opens|[Logical literal](Literals.md#booleanliteral)|`FALSE`|`TRUE`<br/>`FALSE`|
|`custom`|The view the component is drawn with: given as `NULL`, the platform's standard view rather than a custom one. A component that is not a container takes `NULL` or the name of a [React component](React_component_views.md#component-views) — a string literal matching `[A-Z][A-Za-z0-9_$]*` —; a container takes a design of its own too (see the container properties below), and a property its [render function](Render_functions.md) (below). A React component given to the table of a tree (`GRID(TREE t)`), a system toolbar (`TOOLBARSYSTEM`), filter controls (`FILTERCONTROLS`), a sorting editor (`ORDERS`), a filter group (`FILTERGROUP`) or a property's filter (`FILTER`) draws in the component's place what the component shows of its object group or tree — its rows, its buttons, its sortings, the filter selected in it, the filter's condition — (web client only), the rest of the form drawn as it is. Such a component that shows nothing there — a toolbar, filter controls or a sorting editor of a group in `PANEL` view, which has no rows, or a filter of its property, which has no user filters to be among; a toolbar hidden with `visible = FALSE`; a filter group with no filters or of no object — is an error when the form is built. A component with a view of its own — `NULL` or a custom one — keeps that view inside a React `custom` container ([child placement](React_platform_components.md#placing)). Anywhere else a component given `NULL` is drawn where it stands, with the standard view: a container without the custom view given to it before, a property without its custom render and editing functions. On the table of an object group, `GRID(o)`, a string literal says what `CUSTOM` with the render function of that name says in the [object block](Object_blocks.md#objects) — the rows of the group are shown in the *custom* view type by that function —, and `NULL` says that the table is the platform's, in the view type the object group has. On a property, `custom = NULL` says what the `NOCUSTOM` option of the [properties block](Properties_and_actions_block.md) says, and a string literal what `CUSTOM` with the render function of that name says|`NULL` or [string literal](Literals.md#strliteral)|not given|`NULL`<br/>`'OrderGrid'`|
|`fill`|Similar to the `flex` property, the only difference being that if a zero value is set, the `align` property is set to `START`, otherwise `align` is set to `STRETCH`|`NUMERIC` type literal|`0`|`1.5`|
|`size`|The base component size in pixels. `-1` means that the base size is not set and the component is sized by its content ([automatic size](../paradigm/Form_design.md#components)): a table or tree then takes the height of the rows it has loaded plus the header instead of its default base size|A pair of [integer literals](Literals.md#intliteral) (width, height)|`(-1, -1)`; a table or tree — its [default size](../paradigm/Form_design.md#defaultSizes) from `lineHeight` rows and `lineWidth` columns; the main container of a form opened as a window — measured at opening (see [window size](../paradigm/Form_design.md#windowSize))|`(100, 20)`|
|`height`|The base component height in pixels (`-1` — the height of the content, see `size`)|Integer literal|`-1`; a table or tree — its [default height](../paradigm/Form_design.md#defaultSizes) of `lineHeight` rows; the main container of a form opened as a window — measured at opening (see [window size](../paradigm/Form_design.md#windowSize))|`50`|
|`width`|The base component width in pixels (`-1` — the width of the content, see `size`)|Integer literal|`-1`; a table or tree — its [default width](../paradigm/Form_design.md#defaultSizes) of `lineWidth` columns; the main container of a form opened as a window — measured at opening (see [window size](../paradigm/Form_design.md#windowSize))|`20`|
|`flex`|[Extension coefficient](CSS_view_styles.md#layout). Defines how much the component grows relative to other components.|[`NUMERIC` type literal](Literals.md#numericliteral)|`0`|`0.25`|
|`shrink`|[Allows the component to shrink](CSS_view_styles.md#layout) below its base size along the container's main direction|Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`alignShrink`|Allows the component to shrink below its base size along the cross (alignment) direction|Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`align`<br/>`alignment`|Component alignment inside the container. Acceptable values: `START` (at the beginning), `CENTER` (in the center), `END` (at the end), `STRETCH` (stretched).|Alignment type|`START`|`STRETCH`|
|`alignCaption`|When the container aligns captions (`alignCaptions`), draws this component's caption in the shared caption column|Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`overflowHorz`|[Overflow behavior](CSS_view_styles.md#layout) when the content exceeds the component width. The value `auto` scrolls when needed, `clip` clips the content, and `visible` shows it|String literal|`auto`|`clip`<br/>`visible`<br/>`auto`|
|`overflowVert`|[Overflow behavior](CSS_view_styles.md#layout) when the content exceeds the component height (`auto`, `clip`, or `visible`)|String literal|`auto`|`clip`<br/>`visible`<br/>`auto`|
|`marginTop`|Top margin|Integer literal|`0`|`3`|
|`marginBottom`|Bottom margin|Integer literal|`0`|`4`|
|`marginLeft`|Left margin|Integer literal|`0`|`1`|
|`marginRight`|Right margin|Integer literal|`0`|`1`|
|`margin`|Margin. Sets the same value to the following properties: `marginTop`, `marginRight`, `marginBottom`, `marginLeft`|Integer literal|`0`|`5`|
|`captionFont`|The font to be used for displaying caption of the component|String literal|depends on the component|`'Tahoma bold 16'`<br/>`'Times 12'`|
|`font`|The font to be used for displaying the component text — for example, property value, action caption, table text|[Expression](Expression.md)(string value)|depends on the component|`'Tahoma bold 16'`<br/>`'Times 12'`|
|`class`|[CSS classes](CSS_view_styles.md#classes) of the component|Expression (string value)|`NULL`|`some-class-one some-class-two`|
|`fontSize`|The size of the font to be used for displaying the component text|Numeric literal|depends on the component|`10`|
|`fontStyle`|The style of the font to be used for the component text May contain the words `'bold'` and/or `'italic'`, or an empty string|String literal|`''`|`'bold'`<br/>`'bold italic'`|
|`background`|The color to be used for the component background|Expression ([COLOR](Literals.md#colorliteral) value)|`NULL`|`#FFFFCC`<br/>`RGB(255, 0, 0)`|
|`foreground`|The color to be used for the component text|Expression (COLOR value)|`NULL`|`#FFFFCC`<br/>`RGB(255, 0, 0)`|
|`panelCaptionVertical`|**deprecated since version 6, use `captionVertical`**|Logical literal|`TRUE`|`TRUE`<br/>`FALSE`|
|`captionVertical`|Indicates that the captions of property or action components should be drawn above the value on the panel, and the caption of a container above its content|Logical literal|`FALSE` for a property or action, `TRUE` for a container|`TRUE`<br/>`FALSE`|
|`panelCaptionLast`|**deprecated since version 6, use `captionLast`**|Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`captionLast`|Indicates that the value should be drawn on the panel prior to the property caption|Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`panelCaptionAlignment`|**deprecated since version 6, use `captionAlignmentHorz`**|Alignment type|`START`|`STRETCH`|
|`captionAlignmentHorz`|Component caption horizontal alignment. Acceptable values: `START` (at the beginning), `CENTER` (in the center), `END` (at the end), `STRETCH` (stretched).|Alignment type|`START`|`STRETCH`|
|`captionAlignmentVert`|Component caption alignment. Acceptable values: `START` (at the beginning), `CENTER` (in the center), `END` (at the end), `STRETCH` (stretched).|Alignment type|`CENTER`|`STRETCH`|
|`showIf`|Specifies a condition under which the component will be displayed. While it is not met, a client's calls of the properties and actions it hides are [refused](../paradigm/Form_design.md#hidden).|Expression (logical value)|`NULL`|`isLeapYear(date)`<br/>`hasComplexity(a, b)`|

### Container properties {#containerprops}

|Property name|Description|Value type|Default value|Examples|
|---|---|---|---|---|
|`caption`|Container header. For the main container `BOX` — the caption of the form itself (of its window or tab) in the interactive view; an expression whose value depends on data updates it when the data changes, the form caption in the [navigator](../paradigm/Navigator.md) does not change. An empty string is equivalent to `NULL`: no header is created (and the container, unless a popup one, stops being `collapsible` by default)|Expression (string value)|`NULL`|`'Caption'`<br/>`'Order ' + number(o)`|
|`captionClass`|[CSS classes](CSS_view_styles.md#classes) of the container caption|Expression (string value)|`NULL`|`'some-caption-class'`|
|`valueClass`|[CSS classes](CSS_view_styles.md#classes) of the container content|Expression (string value)|`NULL`|`'some-value-class'`|
|`image`|Image shown in the container caption. The string can be a path relative to the `images` folder, [icon font classes](../paradigm/Icons.md#manual), an HTTP(S) URL, a keyword looked up in the `Icon.lsf` module, `'auto'` for explicit automatic selection, or `'null'` to disable the icon (including an automatically assigned one)|Expression (string value)|`NULL`|`'image.png'`<br/>`'bi bi-box'`<br/>`'null'`|
|`collapsible`|Lets the user collapse and expand the container; when collapsed, only its caption is shown, and a popup container is closed|Logical literal|`TRUE` for a container with a caption and a popup container|`TRUE`<br/>`FALSE`|
|`popup`|Shows the container's content in a popup opened from its caption instead of inline (the container starts collapsed). In the web client, the popup closes when its button is no longer shown|Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`border`|Draws a border around the container|Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`collapsed`|Makes a collapsible container start collapsed|Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`horizontal`|Container is horizontal|Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`tabbed`|Container is tabbed. See `custom` for the restriction on custom views. An enclosing React component lays out the containers it draws itself, so `tabbed` is ignored for them|Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`childrenAlignment`|Alignment of child components inside a container. Acceptable values: `START`, `CENTER`, `END`|Alignment type|`START`|`CENTER`|
|`alignCaptions`|Aligns child property captions into a shared column so their values line up. Ignored in a container with a custom view (`custom`)|Logical literal|depends on the container|`TRUE`<br/>`FALSE`|
|`grid`|Lays children out as a grid (using `lines` as the number of tracks and each child's `span`) instead of a plain linear flow|Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`wrap`|Allows children to wrap onto several lines when they do not fit in one. The default is `TRUE` if the container is horizontal or has several lines (both characteristics account for the `reversed` option), otherwise `FALSE`|Logical literal|depends on the container|`TRUE`<br/>`FALSE`|
|`resizeOverflow`|Allows the container to grow beyond the available space when its content overflows (acts as a maximum size)|Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`custom`|Renders the container with a custom client-side view (web client only). A string literal matching `[A-Z][A-Za-z0-9_$]*` (a bare identifier starting with an uppercase letter) names a [React component](React_views.md). An empty string `''` lays the children out in order like a plain panel. An [HTML template](HTML_templates.md#form-container-places) can be given as a string literal or computed by a property. When both are given, the container starts with the literal and the property replaces it from its first value on. A React component draws the container itself and cannot be paired with a property. `NULL` selects the platform's standard view and clears any previously assigned custom view (see [component properties](#component-properties)). See [child placement](React_platform_components.md#placing) inside a React container. An invalid literal or combining a custom view with `tabbed = TRUE` causes an error when the form is built|Expression (string value)|`NULL`|`'OrderBoard'`<br/>`'<div><Platform:gridWrap></div>'`|
|`lines`|Number of lines the children are laid out in: columns in a vertical container, rows in a horizontal one. The children are distributed over the lines in turn, in their order: the first goes to the first line, the second to the second, …, child number `lines + 1` to the first line again. With `lines = 1` all the children form a single column (in a vertical container) or a single row (in a horizontal one). The `GROUP(...)` containers of the [default design](../paradigm/Form_design.md#defaultDesign) are created with `lines = 3`, so the default `1` does not apply to them: a single column in such a container requires an explicit `lines = 1`|Integer literal|`1` (`3` for the `GROUP(...)` containers of the default design)|`3`|
|`lineSize`|Base size of each line track in a multi-line or grid container, in pixels|Integer literal|`NULL`|`60`|
|`captionLineSize`|Base size of the shared caption-column track when captions are aligned, in pixels|Integer literal|`NULL`|`60`|
|`reversed`|Lays the children out in a single line in the direction opposite to the one set by the `horizontal` option (the `lines` value is not applied then). The default is `TRUE` if there are several lines, no more children than lines, and the container is not a `grid`: each child would take a line of its own, so instead of lines the children are simply placed in one row (in a vertical container) or one column (in a horizontal one); otherwise `FALSE`|Logical literal|depends on the container|`TRUE`<br/>`FALSE`|
|`lineShrink`|Allows the line tracks of a multi-line container to shrink below their base size|Logical literal|depends on the container|`TRUE`<br/>`FALSE`|

### Properties of actions and properties on the form {#propertyprops}

|Property name|Description|Value type|Default value|Examples|
|---|---|---|---|---|
|`changeOnSingleClick`|Specifying whether the change event is triggered by a single click (`TRUE`) or requires a double click (`FALSE`) on the property component|Extended Logical literal|depends on the property|`TRUE`<br/>`FALSE`|
|`hide`|Specifying that the property (action) component should be always hidden|Extended Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`maxValue`|The maximum numerical value that the property component can have|Integer literal|`NULL`|`1000000`<br/>`5000000000L`|
|`echoSymbols`|Specifying that substitute characters will be displayed instead of the property value. Used for passwords, for example|Extended Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`noSort`|No sorting|Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`defaultCompare`|Default filter. Allowed values: `=`, `>`, `<`, `>=`, `<=`, `!=`, `=*` (contains), `=@` (fuzzy search).|String literal|depends on the property|`>`|
|`valueSize`|Width and height of the property value cell in pixels. `-1` means that in that direction the cell is sized by its content instead of the value class ([automatic size](../paradigm/Form_design.md#components); web client only, the desktop client always sizes the cell by the value class): multi-line text (`TEXT`, `RICHTEXT`, `HTMLTEXT`) gets its height from the content instead of the default four lines. The width of a table column is still determined by the value class|A pair of Integer literals (width, height)|see `valueWidth` and `valueHeight`|`(100, 20)`|
|`valueHeight`|Height of the property value cell in pixels (`-1` — the height of the content, see `valueSize`)|Integer literal|`-1`; with `charHeight` — that many lines; unless the value has a custom view (`CUSTOM`): multi-line text (`TEXT`, `RICHTEXT`, `HTMLTEXT`, `JSON`, `JSONTEXT`, `XML`) — [four lines](../paradigm/Form_design.md#defaultSizes), an image, PDF or video in a table — from the value class|`100`|
|`valueWidth`|Width of the property value cell in pixels (`-1` — the width of the content, see `valueSize`)|Integer literal|from the [value class](../paradigm/Form_design.md#defaultSizes), or `charWidth` when given; for an action, a `BOOLEAN` / `TBOOLEAN` or file value and a value with a custom view (`CUSTOM`) without `charWidth` — `-1`|`100`|
|`captionHeight`|Height of the property caption in pixels|Integer literal|`-1`|`100`|
|`captionCharHeight`|Height of the property caption in chars|Integer literal|`-1`|`5`|
|`captionWidth`|Width of the property caption in pixels|Integer literal|`-1`|`100`|
|`charHeight`|Height of the property value cell in characters (rows); `-1` means the height is derived from the property value type|Integer literal|`-1`|`2`|
|`charWidth`|Width of the property value cell in characters; `-1` means the width is derived from the property value type|Integer literal|`-1`|`10`|
|`valueFlex`|Forces the value cell to grow and fill the available width, overriding the type-derived default|Logical literal|depends on the property|`TRUE`<br/>`FALSE`|
|`resizeShrink`|Allows the user to drag a table column narrower than its width (`charWidth`, `valueWidth` or the one derived from the value class), down to a small minimum. Applies only to stretchable columns (with a positive `flex`); overrides `resizeShrink` of the table|Logical literal|`resizeShrink` of the table|`TRUE`<br/>`FALSE`|
|`changeKey`|The key that will trigger the property change event. The definition principle is similar to specifying a parameter in [Keystroke.getKeystroke(String)](https://docs.oracle.com/javase/8/docs/api/javax/swing/KeyStroke.html#getKeyStroke-java.lang.String-). In the web client, a `changeKey` or `changeMouse` value supplied by a property replaces the corresponding binding for the entire property on the form. For a property grouped into columns, the first value read from the server update that is not `NULL` is used for all columns, regardless of their order on screen. If all values in the update are `NULL`, the corresponding binding is disabled, including a statically defined one.|Expression (string value)|`NULL`|`'ctrl F6'`<br/>`'BACK_SPACE'`<br/>`'alt shift X'`|
|`showChangeKey`|Specifying that the property caption will include that name of the key shortcut that will trigger the change event|Extended Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`changeMouse`|The mouse action that will trigger the property change event. A value supplied by a property follows the same rule as `changeKey`.|Expression (string value)|`NULL`|`'DBLCLK'`|
|`showChangeMouse`|Specifying that the property caption will include that name of the mouse action that will trigger the change event|Extended Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`focusable`|Specifying that the property (action) component or a table column can get focus|Extended Logical literal|`NULL`|`TRUE`<br/>`FALSE`|
|`inline`|Renders the property inline within its container's flow rather than as a separate layout box. Ignored in a container that gives each child a cell or a tab of its own — laid out in several `lines` (or as a `grid`), with captions aligned (`alignCaptions`), `tabbed` — and for an action or a property with groups-in-columns. A property that a React component places is never laid out inline|Extended Logical literal|`NULL` (inline in a container drawn by an HTML template or with `custom = ''`, separate elsewhere)|`TRUE`<br/>`FALSE`|
|`panelColumnVertical`|In a panel, stacks the property's column-group columns vertically instead of horizontally|Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`class`|[CSS classes](CSS_view_styles.md#classes) of the property|Expression (string value)|`NULL`|`some-class-one some-class-two`|
|`footerClass`|[CSS classes](CSS_view_styles.md#classes) of the property footer|Expression (string value)|`NULL`|`some-footer-class`|
|`valueClass`|[CSS classes](CSS_view_styles.md#property-value-classes) of the property value|Expression (string value)|`NULL`|`some-value-class`|
|`captionClass`|[CSS classes](CSS_view_styles.md#classes) of a property caption or an aligned caption of a panel action|Expression (string value)|`NULL`|`some-caption-class`|
|`caption`|Caption of a property or action. Replaces the header given by `HEADER` in the [properties block](Properties_and_actions_block.md)|Expression (string value)|caption of a property or action|`'Caption'`|
|`tag`|HTML tag of the value element (for example `input`, `a`, `button`, `select`). It overrides the [tag chosen by the platform](CSS_view_styles.md#property-value-elements). The empty string `''` leaves the value without an explicit tag.|String literal|`NULL`|`'a'`|
|`inputType`|HTML input type used when editing the value (for example `password`, `range`); overrides the type-derived default|String literal|`NULL`|`'password'`|
|`image`|Image displayed as a property or action icon. The string can be a path relative to the `images` folder, [icon font classes](../paradigm/Icons.md#manual), an HTTP(S) URL, a keyword looked up in the `Icon.lsf` module, `'auto'` for explicit automatic selection, or `'null'` to disable the icon (including an automatically assigned one)|Expression (string value)|`NULL`|`'image.png'`<br/>`'bi bi-box'`<br/>`'null'`|
|`imagePath`|**deprecated since version 6, use `image`**|String literal|`NULL`|`'image.png'`|
|`comment`|Comment of a property or action|Expression (string value)|`NULL`|`'Comment'`|
|`commentClass`|[CSS classes](CSS_view_styles.md#classes) of the comment of a property in a panel or a panel action with an aligned caption|Expression (string value)|`NULL`|`'comment-class'`|
|`panelCommentVertical`|Indicates that the comment of property or action should be drawn above or below the value on the panel|Extended Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`panelCommentFirst`|Indicates that the comment should be drawn on the panel before property value|Extended Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`panelCommentAlignment`|Comment component alignment inside the container. Acceptable values: `START` (at the beginning), `CENTER` (in the center), `END` (at the end), `STRETCH` (stretched).|Alignment type|`CENTER`|`STRETCH`|
|`placeholder`|Text shown in place of a `NULL` value. An explicit placeholder takes precedence over the default|Expression (string value)|The property’s or action’s placeholder. For a string property with tag `a` and no placeholder of its own, the localized message `Not defined`|`'Placeholder'`|
|`pattern`|Property value formatting template. The syntax of template definition is similar to the [DecimalFormat](https://docs.oracle.com/javase/8/docs/api/java/text/DecimalFormat.html) or [SimpleDateFormat](https://docs.oracle.com/javase/8/docs/api/java/text/SimpleDateFormat.html) syntax, depending on the value type|Expression (string value)|`NULL`|`#,##0.00`|
|`regexp`|The regular expression that the property value must match during input|Expression (string value)|`NULL`|`'^((8\|\\+7)[\\- ]?)?(\\(?\\d\{3\}\\)?[\\- ]?)?[\\d\\- ]\{7,10\}$'`|
|`regexpMessage`|The message to be shown to the user if they enter a value that does not match the regular expression|Expression (string value)|default message|`'Incorrect phone number format'`|
|`tooltip`|The tip to be shown when the cursor hovers over the caption of a property or action|Expression (string value)|Default tooltip|`'Tip'`|
|`valueTooltip`|The tip to be shown when the cursor hovers over the value of a property|Expression (string value)|Default tooltip|`'Tip'`|
|`valueAlignment`|Component value alignment. Acceptable values: `START` (at the beginning), `CENTER` (in the center), `END` (at the end), `STRETCH` (stretched).<br/>**deprecated since version 6, use `valueAlignmentHorz`**|Alignment type|`START`|`STRETCH`|
|`valueAlignmentHorz`|Component value alignment horizontal. Acceptable values: `START` (at the beginning), `CENTER` (in the center), `END` (at the end), `STRETCH` (stretched).|Alignment type|depends on the property|`STRETCH`|
|`valueAlignmentVert`|Component value alignment vertical. Acceptable values: `START` (at the beginning), `CENTER` (in the center), `END` (at the end), `STRETCH` (stretched).|Alignment type|depends on the property|`STRETCH`|
|`panelCustom`|Uses a custom layout for the property in a panel instead of the standard caption-and-value layout|Logical literal|depends on the property|`TRUE`<br/>`FALSE`|
|`valueOverflowHorz`|[Overflow behavior](CSS_view_styles.md#layout) when the value content exceeds the cell width (`auto`, `clip`, or `visible`)|String literal|depends on the property|`auto`<br/>`clip`<br/>`visible`|
|`valueOverflowVert`|[Overflow behavior](CSS_view_styles.md#layout) when the value content exceeds the cell height (`auto`, `clip`, or `visible`)|String literal|`clip`|`auto`<br/>`clip`<br/>`visible`|
|`valueShrinkHorz`|Allows the value cell to shrink below its base width|Logical literal|depends on the property|`TRUE`<br/>`FALSE`|
|`valueShrinkVert`|Allows the value cell to shrink below its base height|Logical literal|depends on the property|`TRUE`<br/>`FALSE`|
|`highlightDuplicate`|Highlights cells whose value repeats another cell's value in the same column|Logical literal|depends on the table|`TRUE`<br/>`FALSE`|
|`wrapWordBreak`|When the value wraps, allows breaking inside long words rather than only at spaces|Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`ellipsis`|Truncates overflowing value text with an ellipsis|Logical literal|depends on the property|`TRUE`<br/>`FALSE`|
|`collapse`|Collapses the value cell to a single line, without expanding for multi-line content|Logical literal|depends on the property|`TRUE`<br/>`FALSE`|
|`captionWrap`|Allows the property caption text to wrap onto several lines|Logical literal|depends on the property|`TRUE`<br/>`FALSE`|
|`captionWrapWordBreak`|When the caption wraps, allows breaking inside long words|Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`captionEllipsis`|Truncates an overflowing caption with an ellipsis|Logical literal|`TRUE`|`TRUE`<br/>`FALSE`|
|`captionCollapse`|Collapses the caption to a single line|Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`clearText`|Specifying that the current text should be reset when input starts|Extended Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`notSelectAll`|Specifying that the text is not selected at the start of editing|Extended Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`askConfirm`|Specifies that an attempt to change the property (execute an action) will show a confirmation request|Extended Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`askConfirmMessage`|Text of the confirmation request shown when an attempt to change the property (execute the action) is made|String literal|default message|`'Are you sure you want to modify this property?'`|
|`toolbar`|Whether the value cell shows its own small control toolbar|Extended Logical literal|depends on the property|`TRUE`<br/>`FALSE`|
|`toolbarActions`|Whether the value cell's toolbar includes the property's action buttons|Extended Logical literal|depends on the property|`TRUE`<br/>`FALSE`|
|`notNull`|Specifies that in case of a `NULL` property value, the component of this property should be highlighted|Extended Logical literal|the property's `notNull`|`TRUE`<br/>`FALSE`|
|`select`|Renders the value as a [selection element](../paradigm/Interactive_view.md#property) over its possible values; a string chooses the kind of element: `'buttonGroup'` — adjacent toggle buttons with the picked option highlighted, `'button'` — the same buttons standing apart, `'list'` — a column of radio buttons (check boxes for a selection of several values), `'dropdown'` — a standard drop-down list (a `select` element), `'input'` — a text field with a drop-down list of the options matching the typed text (only for a selection of several values); `NULL` disables the element. The selection is apart from the property's `custom`, which says who draws it: `custom = NULL` — the platform's element, a render function's name — that function. The kind is the platform's element's, so it is taken only where that element draws: the form is refused with one beside a render function and where a React component draws the property; see the [properties block](Properties_and_actions_block.md)|String literal|`NULL`|`'dropdown'`|
|`defaultValue`|Default value (on start editing, only for custom interpreter)|Expression (string value)|`NULL`|`default value`<br/>`defaultValue(a, b)`|

### Toolbar properties

|Property name|Description|Value type|Default value|Examples|
|---|---|---|---|---|
|`visible`|Specifying the visibility of the component|Logical literal|`TRUE`|`TRUE`<br/>`FALSE`|
|`showViews`|Show the view buttons|Extended Logical literal|`TRUE`|`TRUE`<br/>`FALSE`|
|`showFilters`|Show the filters setting button|Extended Logical literal|`TRUE`|`TRUE`<br/>`FALSE`|
|`showSettings`|Show the table setting button|Extended Logical literal|`TRUE`|`TRUE`<br/>`FALSE`|
|`showCountQuantity`|Show the row quantity calculation button. If the user has marked rows, only they are counted|Extended Logical literal|`TRUE`|`TRUE`<br/>`FALSE`|
|`showCalculateSum`|Show the column sum calculation button. If the user has marked rows, the sum is calculated only for them|Extended Logical literal|`TRUE`|`TRUE`<br/>`FALSE`|
|`showCalculateStatistics`|Show the column statistics calculation button (web client): the number of rows, the number and the share of the rows with a value and, as the class of the column allows, the number of different values, the most frequent, the least and the greatest value, the range, the sum, the average, the median. If the user has marked rows, the statistics are calculated only for them|Extended Logical literal|`TRUE`|`TRUE`<br/>`FALSE`|
|`showPrintGroupXls`|Show the XLS export button|Extended Logical literal|`TRUE`|`TRUE`<br/>`FALSE`|
|`showManualUpdate`|Show the manual update button|Extended Logical literal|`TRUE`|`TRUE`<br/>`FALSE`|

### Grid properties

|Property name|Description|Value type|Default value|Examples|
|---|---|---|---|---|
|`tabVertical`|Specifying that focus will be moved from top to bottom (not from left to right)|Extended Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`quickSearch`|Specifying that the table will support quick element search|Extended Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`headerHeight`|Header height in pixels**deprecated since version 6, use `captionHeight`**|Integer literal|`NULL`|`60`|
|`captionHeight`|Header height in pixels|Integer literal|`NULL`|`60`|
|`captionCharHeight`|Header height in chars|Integer literal|`NULL`|`5`|
|`resizeOverflow`|Allows the table to grow beyond its allotted space when rows overflow (acts as a maximum height)|Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`resizeShrink`|Allows the user to drag the table columns narrower than their widths (`charWidth`, `valueWidth` or the ones derived from the value classes), down to a small minimum. Can be overridden for a column by the property's `resizeShrink`|Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`lineWidth`|Number of columns the [default base width](../paradigm/Form_design.md#defaultSizes) of the table is computed from|Integer literal|all the columns when there are at most three, otherwise from three to six by the number of columns|`4`|
|`lineHeight`|Number of rows the [default base height](../paradigm/Form_design.md#defaultSizes) of the table is computed from|Integer literal|`5`|`10`|
|`enableManualUpdate`|Enables the manual update mode by default|Extended Logical literal|`FALSE`|`TRUE`<br/>`FALSE`|
|`hierarchicalWidth`|Width of the hierarchical (first) column of the tree in pixels. A positive value is applied. In the web client the column does not take part in the distribution of the table's free width, and a node of level `L` (the top level is `0`) is drawn with `L + 1` indent blocks of `16` pixels each, which may wrap onto a second line of the cell when the column is narrower than their total width|Integer literal|without a positive value, the sum over the object groups of the tree: `20` per ordinary group, `80` per [hierarchical](../paradigm/Interactive_view.md#treegroup) group|`100`|
|`hierarchicalCaption`|Caption of first tree column|Expression (string value)|'Tree'|`Tree caption`|

### Other properties

|Property name|Applies to|Description|Value type|Default value|Examples|
|---|---|---|---|---|---|
|`visible`|custom filter, class tree|Specifying the visibility of the component for setting custom filters (class tree)|Extended Logical literal|`TRUE`|`TRUE`<br/>`FALSE`|

### `selector` parameters

- `componentName`

    Name of a design component. [Simple ID](IDs.md#id).

- `formPropertyName`

    [Property/action name on the form](Properties_and_actions_block.md#name). The selector matches this name in full: for a property added as `PROPERTIES(o) number` it is `number(o)`, for `PROPERTIES() total` it is `total()`, and `number` only if that name was given explicitly when the property was added to the form: `PROPERTIES(o) number = number`.

- `filterName`

    The name on the form of the property for which a [user filter](../paradigm/Interactive_view.md#userfilters) is declared - with the `FILTER` option of the [property and action block](Properties_and_actions_block.md) or in the [fixed filters block](Filters_and_sortings_block.md#fixedfilters) with the `USER` type - written as `formPropertyName`. The selector addresses the component of that filter, and the selector itself - `FILTER(number(o))` - is that component's identifier. A filter cannot be declared in the design.

- `filterGroupName`

    The name of [a filter group](Filters_and_sortings_block.md#filterName). [Simple ID](IDs.md#id).

- `propertyGroupSelector`

    The name of a [property group](../paradigm/Groups_of_properties_and_actions.md). [Simple ID](IDs.md#id).

- `groupObjectSelector`

    The name of an [object group on the form](Object_blocks.md#groupName). [Simple ID](IDs.md#id).

- `treeSelector`

    The name of [an object tree on the form](Object_blocks.md#treeName). [Simple ID](IDs.md#id).

- `noGroupObjectTreeContainerType`

    Type of form container:  

    - `BOX` – a common form container
    - `OBJECTS` – contains the components of all object groups / trees on the form
    - `PANEL` – contains components of properties that are displayed in `PANEL` view and display group of which is undefined.
    - `TOOLBARBOX` – a common toolbar container with property components that are displayed in the panel, marked for placement on the `TOOLBAR`, and for which no object group is defined.
    - `TOOLBARLEFT `- the left part of the toolbar
    - `TOOLBARRIGHT` - the right part of the toolbar
    - `TOOLBAR` contains components of properties that are displayed in `TOOLBAR` view and display group of which is undefined.
    - `POPUP` – the collapsed popup container (the "⋮" overflow menu)

- `groupObjectTreeContainerType`

    The type of an object group / tree container.

    - All types of containers of the `noGroupObjectTreeContainerType` form except `OBJECTS` (identical semantics)
    - `GRID` - a table component
    - `TOOLBARSYSTEM` - a system toolbar (number of records, group change, etc.).
    - `FILTERGROUPS` - contains filter group components
    - `FILTERBOX` - contains the user filter and its controls
    - `FILTERS` - a component that displays custom filters
    - `FILTERCONTROLS` - the user filter controls
    - `ORDERS` - the sorting editor for a table (`ORDERS(g)`) or tree (`ORDERS(TREE t)`).

        By default, `ORDERS` is in no container. Column headers show the sort indicators and the user sorts by double-clicking a header. If the design places `ORDERS` in a container, only the editor shows and changes the sortings in the web client. Headers no longer show sort indicators or respond to double-clicks for sorting, whether the platform or React draws the editor.

        The standard editor lists the sorted columns in priority order. Click a column in the list to reverse the direction, `×` to remove the sorting or `+` to add a visible column that allows sorting. The editor respects `noSort`.

        The desktop client does not draw the editor. Users still sort by double-clicking column headers.

## Examples

```lsf
DESIGN order { // customizing the design of the form, starting with the default design
               // marking that all changes to the hierarchy will occur for the topmost container
    // setting a data-dependent form caption (of its window or tab) - the caption of the main container
    caption = 'Order ' + number(o);
    // creating a new container as the very first one before the system buttons, 
    // in which we put two containers - header and specifications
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
                        // setting a hint for the order date property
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
        NEW sorting {
            MOVE ORDERS(d);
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
    // removing the container with print and export to xls buttons from the hierarchy, thereby making them invisible
    REMOVE TOOLBARLEFT; 
}
```

The output is the following form:

![](../images/DESIGN_instruction.png)

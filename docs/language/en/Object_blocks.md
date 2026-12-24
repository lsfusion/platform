---
slug: "/Object_blocks"
title: 'Object blocks'
---

Object blocks of the [`FORM` statement](FORM_statement.md) - adding [object groups](../paradigm/Form_structure.md#objects) to the form structure, and [object trees](../paradigm/Interactive_view.md#tree) to the interactive form view.
    
## Object block {#objects}

### Syntax

```
OBJECTS groupDeclaration1 [groupOptions1], ...., groupDeclarationN [groupOptionsN]
```

Each `groupDeclaration` is a declaration of an object group consisting of several objects:

```
[groupName =] (objectDeclaration1, ..., objectDeclarationK)
```

or an object group consisting of a single object:

```
objectDeclaration
```

Each `objectDeclaration` declaring an object has the following syntax:

```
[[name] [caption] =] classId objectOptions
```

Object options `objectOptions` can be listed one after another in any order. The following set of options is supported:

```
ON CHANGE actionId(param1, ..., paramM)
ON CHANGE actionOperator 
EXTID objectExtID
```

After the declaration of each object group, the group options `groupOptions` can be listed in any order:

```
viewType [OPTIONS optionsExpr]
insertPosition
defaultObjectsType
PAGESIZE pageSize 
IN propertyGroup
EXTID extID
EXTKEY
SUBREPORT [subReportExpression]
BACKGROUND backgroundExpr
FOREGROUND foregroundExpr
```

### Description

A single `OBJECTS` block can contain several comma-delimited declarations of [object groups](../paradigm/Interactive_view.md#objects). An object group can contain just one object or several ones. In case of a single object, you can use simplified syntax without specifying the name of an object group and parentheses.

### Parameters

<a className="lsdoc-anchor" id="groupName"/>

- `groupName`

    Name of an object group. [Simple ID](IDs.md#id). Must be specified if you need to access an object group consisting of several objects. If an object group consists of a single object, the name of the object group will be equal to the name of the object and doesn't need to be specified.

- `name`

    Object name. Simple ID. Must be specified if the object class is a [built-in class](../paradigm/Built-in_classes.md). If the object class is a [custom class](../paradigm/User_classes.md), the name can be omitted, but an object declared without a name cannot be referenced by name anywhere on the form (for example, in `PROPERTIES`, `FILTERS`, or the `PARENT` expression).

- `classId`

    [Object class ID](IDs.md#classid). An object of a [built-in class](../paradigm/Built-in_classes.md) can be shown in the interactive view only when the set of its values is bounded — for example, by form filters over properties whose values are filled in the session (as in staging forms for import) or over a property enumerating a finite range, or by displaying the object in the panel with its value entered by the user (as in the turnover form example below). Reading the table of a built-in class object group without such a bound causes a runtime error, since all values of a built-in class cannot be enumerated.

- `caption`

    Caption of the object being added. [String literal](Literals.md#strliteral). If the caption is not specified, the class caption will become the object caption.

### Object options

- `ON CHANGE actionId(param1, ..., paramM)`

    Specifying an [action](../paradigm/Actions.md) that will be called when the current value of the object changes.

    - `actionId`

        [Action ID](IDs.md#propertyid).

    - `param1, ..., paramM`
    
        A list of object names on the form that will be used as action parameters. The number of these objects must be equal to the number of action parameters. The name of the object is defined with a simple ID.

- `ON CHANGE actionOperator`

    Creating an [action](../paradigm/Actions.md) that will be called when the current value of the object changes.

    - `actionOperator`

        [Context-dependent action operator](Action_operators.md#contextdependent). You can use the names of already declared objects on the form as parameters.

- `EXTID objectExtID`

    Specifying the name that will be used for [export/import](../paradigm/Structured_view.md#extid) of this form object. Used only in the [structured](../paradigm/Structured_view.md) view.

    - `objectExtID`

        String literal.

### Object group options

- `viewType`

    The [default view](../paradigm/Interactive_view.md#property) for properties of this object group. Specified by one of the following ways:

    - `PANEL`

        Keyword that, when specified, selects the *panel* view type
  
    - `TOOLBAR`

        Keyword that, when specified, selects the *toolbar* view type

    - `POPUP`

        Keyword that, when specified, selects the *popup* view type.

    - `GRID`

        Keyword that, when specified, selects the *table column* view type. Used by default.

    - `PIVOT [pivotOptions]`

        When the `PIVOT` keyword is specified, the *pivot table* view type is selected. Options for this view type `pivotOptions` can be specified one after another in any order.

        - `pivotType`

            [String literal](Literals.md#strliteral) that defines the initial display mode of the pivot table. Can be equal to one of the following values:
      
            - `'Table'` (default value)
            - `'Table Bar Chart'`
            - `'Table Heatmap'`
            - `'Table Row Heatmap'`
            - `'Table Col Heatmap'`
            - `'Bar Chart'`
            - `'Stacked Bar Chart'`
            - `'Line Chart'`
            - `'Area Chart'`
            - `'Scatter Chart'`
            - `'Multiple Pie Chart'`
            - `'Horizontal Bar Chart'`
            - `'Horizontal Stacked Bar Chart'`

        - `calcType`

            Specifying the initial aggregation function. It can be set using one of the keywords:

            - `SUM` - sum of values (default value)
            - `MAX` - maximum of values
            - `MIN` - minimum of values
          
        - `settingsType`

            Specifying whether the pivot table settings are shown to the user. It can be specified by one of the keywords:

            - `SETTINGS` - settings are shown (default value)
            - `NOSETTINGS` - settings are not shown

        - `CONFIG configFunction`

            Specifying the name of a client JavaScript function that overrides the pivot table display options. `configFunction` is a [string literal](Literals.md#strliteral). Similar to the same option in the [pivot block](Pivot_block.md).

        The same options can also be specified for the group in the [pivot table settings block](Pivot_block.md). The two specifications are combined option by option, and if the same option is specified in both, the later one takes effect.
 
    - `MAP [tileProvider]`

        When the `MAP` keyword is specified, the *map* view type is selected. A click on a marker makes its object the current one and shows the table's [record](../paradigm/Form_design.md#record) over the marker. By default, this view uses OpenStreetMap maps. It is possible to use Google, Yandex or 2GIS maps. To do this you need to include the `Geo.lsf` module in the project, then obtain an API key for the corresponding map source and specify it in `Administration > Application > Settings > Navigation`.

        - `tileProvider`
      
            String literal that specifies the map source. Possible options:
      
            - `'openStreetMap'` (default value)
            - `'google'`
            - `'yandex'`
            - `'twoGis'`
         
    - `CALENDAR`

        Keyword that, when specified, selects the *[calendar](../paradigm/Interactive_view.md#calendar)* view type. The object collections of the group are displayed as calendar events:

        - The event date is given by one of the group's properties of the `DATE`, `DATETIME` or `ZDATETIME` class added to the form as table columns. At least one such property must be present on the form. By default, the property with the integration SID `date`, `dateTime`, `dateFrom` or `dateTimeFrom` is selected, otherwise — the first suitable property in the order of adding to the form. The selected property can be switched with a drop-down list in the calendar header.
        - A property with the integration SID `dateFrom` or `dateTimeFrom` gives the start of the event period, while the end of the period is given by the paired property with the SID `dateTo` or `dateTimeTo` respectively, which in this case must also be present on the form as a suitable property — regardless of other suitable properties (this requirement, like the presence of at least one date property, is checked at server startup). A property with the SID `dateTo` or `dateTimeTo` without the paired period start is treated as a regular event date property. Object collections whose value of the selected date property or of its paired period end is not set are not displayed in the calendar.
        - For a property of the `DATE` class the event takes the whole day, and the calendar shows the month and week views. For `DATETIME` / `ZDATETIME` the day view with a time scale is additionally available.
        - The event text is taken from the value of the property with the integration SID `caption`, if it is not `NULL`, and otherwise from the value of the property with the integration SID `name`, if the group has one. Otherwise, if at least two properties are pinned in the table (`STICKY`, explicitly or by default) and at least one of the first (up to three) of them is not `NULL`, the text is made of their non-`NULL` values, separated by a hyphen with spaces around it, and in all other cases it is taken from the value of the first property of an integer class, a numeric class without a fractional part, or a string class. A property with the integration SID `image` adds the image given by its value before the text.
        - Dragging an event writes the new date into the selected property and, for a period, the new end into the period end property, so the length of the period is kept. Resizing (for a `DATETIME` / `ZDATETIME` period, in the day view) writes the new end into the period end property and the unchanged start into the selected property. The write is performed only if the corresponding property is changeable.
        - A click on an event makes its object the current one and shows the table's [record](../paradigm/Form_design.md#record) over the event, if the table has one.
        - The event color is given by the `BACKGROUND` / `FOREGROUND` options of the object group. A property with the integration SID `color` gives the background color instead, if its value is not `NULL`.
        - The calendar reads the object collections with a filter by the visible date range, applied automatically on the selected property and, for a period, on its end property, with a page size of `1000` unless `PAGESIZE` is specified.

    - `CUSTOM renderFunction`

        When the `CUSTOM` keyword is specified, the custom view type is selected. 

        - `renderFunction`

            A string literal naming the [render function](Render_functions.md#render-function) or [React component](React_component_views.md#form-custom) that displays the group's data.

- `OPTIONS optionsExpr`

    Specifying additional settings of the view type. The option is specified after the view type `viewType`. The value is used by the *custom* view type ([render function](Render_functions.md#object-group) or [React component](React_component_views.md#form-custom)) and the *map* view type (map settings).

    - `optionsExpr`

        Expression whose value must be an object of the JSON class. It is used to pass data that does not depend on the values of the described object group.

<a className="lsdoc-anchor" id="insertPosition"/>

- `insertPosition`

    Specifying the insertion position of the object group within the list of object groups. Most often used together with the [form extension mechanism](../paradigm/Form_extension.md). It can be specified in one of the following ways:

    - `AFTER groupName`
    - `BEFORE groupName`

      The object group will be added to the form structure directly before (keyword `BEFORE`) or after (keyword `AFTER`) the specified object group. If the group before (after) which it is to be added is in the tree, it must be the first (last) in that tree.

        - `groupName`

            Object group name. Simple ID.
      
    - `FIRST`

        Keyword indicating that the object group will be added to the beginning of the list.
  
    - `LAST`

        Keyword indicating that the object group will be added to the end of the list. Unlike default addition, object groups inserted using `LAST` will always be positioned after all object groups added in the order of declaration.

    - `DEFAULT`

        Keyword indicating that the object group is added in the order of declaration. This is the default value.
  
- `defaultObjectsType`

    Specifying which object collection from the added object group will be current after the active filters are changed. Specified by one of the keywords:

    - `FIRST`– specifies that the first object collection (according to the current order) will be the [default objects](../paradigm/Interactive_view.md#defaultobject)
    - `LAST` - last object collection
    - `PREV` - the previous (or closest possible) object collection
    - `NULL` - none (reset)

    If this option is not specified, the platform determines the option to be used depending on the current filters.

<a className="lsdoc-anchor" id="pagesize"/>

- `PAGESIZE pageSize`

    Specification of the page size with which the interactive view reads the list of object collections of the group. A value of `0` means that the entire list is read. Otherwise it is read in parts, each replacing the previous one:

    - from the beginning or the end of the list — up to `3 * pageSize` object collections, for example when the form opens without passed or last used objects, or when Ctrl+Home or Ctrl+End is pressed;
    - around the current object collection — up to `1.5 * pageSize` object collections in each direction (the current one is counted in one of them), for example after a change in the data by which the group is filtered or sorted, after the changes are applied, or when the form opens with a passed or last used object;
    - with a shift in the direction of scrolling — up to `3 * pageSize` object collections, when there may be more of them in that direction and fewer than `pageSize` read ones remain beyond the current one.

    So a list longer than `1.5 * pageSize` object collections can be read whole when the form opens and only in part after a change.

    A pivot table reads all object collections if there are fewer than `pageSize` of them, and otherwise up to `pageSize` groups by its rows and columns. The option does not affect the object groups of a tree, nor a table for which [`quickSearch`](DESIGN_statement.md) is set in `DESIGN`: such a table reads all object collections.

    By default, the page size is determined dynamically depending on the size of the component in the user interface and equals `<height of the visible part of the table> / <row height> + 1`, with the quotient rounded down. For `PIVOT`, `MAP` and `CUSTOM` it is `1000` by default. The calendar reads object collections with a filter by the visible date range and, by default, a page size of `1000`. A page size specified explicitly is changed neither by the client nor by the [table settings](../paradigm/User_interface.md#table-settings).

    - `pageSize`

        Page size. [Integer literal](Literals.md#intliteral).

- `IN propertyGroup`

    Specifying the [property and action group](../paradigm/Groups_of_properties_and_actions.md) that the object group belongs to. Used only in the [hierarchical](../paradigm/Structured_view.md#hierarchy) view.

    - `propertyGroup`
    
        The property and action group name. [Composite ID](IDs.md#cid).

- `EXTID extID`

    Specifying the name to be used for [export/import](../paradigm/Structured_view.md#extid) of this object group. Used only in the structured view.

    - `extId`

        String literal.

- `EXTKEY`

    When this keyword is specified, the object collections of this object group are determined in the [structured view](../paradigm/Structured_view.md#extkey) by the values of their objects: on export these values are written to the file, on import they are read from it. In the hierarchical view, such an object group is represented as key-value pairs, where the key is the value of the object and the value is the property values. By default, object collections are determined by their position, and the values of the objects are not written to the file.

    In the hierarchical view, an object group with this option must consist of exactly one object of a [built-in class](../paradigm/Built-in_classes.md).

- `SUBREPORT [subReportExpression]`

    Specifies that you need to generate a separate [report](../paradigm/Print_view.md) file for this object group while [building the report hierarchy](../paradigm/Print_view.md#buildhierarchy).

    - `subReportExpression`

        An [expression](Expression.md) whose value is the [template](../paradigm/Report_design.md#template) file name or the template file itself for this object group’s [report](../paradigm/Print_view.md). You can use the names of already declared objects on the form as parameters. It is assumed that the values of these objects will be [passed](../paradigm/Open_form.md#params) when the form is opened [in the print view](../paradigm/In_a_print_view_PRINT.md) (if it's not done, they will be considered equal `NULL`).

- `BACKGROUND backgroundExpr`

    Specifying the background color of property cells belonging to this object group.
    
    - `backgroundExpr`

        Expression whose value determines the background color.

- `FOREGROUND foregroundExpr`

    Specifying the foreground color of property cells belonging to this object group.

    - `foregroundExpr`

        Expression whose value determines the foreground color.

### Examples

```lsf
CLASS Shipment;
// declaring the delivery form
FORM shipments 'Deliveries'
    OBJECTS s = Shipment // adding one object of the shipment class
                        PAGESIZE 100 // setting the page size of the table to 100 rows

    // ... adding properties and filters to the form
;

// Declaring a form that will display the turnover of the product for a specified interval
name = DATA STRING[100] (Item);
revenue = DATA NUMERIC[16,2] (Item, DATE, DATE);

FORM revenues 'Product turnovers'
    // declaring a group of objects, consisting of 2 objects of the Date class with the appropriate captions,
    // which will always be displayed as a panel
    OBJECTS interval = (dateFrom 'Date (from)' = DATE, dateTo 'Date (to)' = DATE) PANEL, 
            i = Item // adding a list of products
    // adding to the form the properties of the date objects values, with which the user can select dates
    PROPERTIES VALUE(dateFrom), VALUE(dateTo) 
    // adding the product name and the property with the product turnover for the date interval
    PROPERTIES name(i), revenue(i, dateFrom, dateTo) 
;
```


```lsf
// creating a form for printing a price tag for a product
labelFile = DATA STRING[100] (Item);
printLabelFile (Item i)= OVERRIDE labelFile(i), 'MyModule_printLabel_i.jrxml' IF i IS Item;
FORM printLabel 'Price tag printing'
    OBJECTS i = Item  // adding the product for which the price tag will be printed
    // marking that a file whose name is stored in the printLabelFile property should be used as a template 
    // (it is assumed that the i value will be passed in the OBJECTS block)
    REPORT printLabelFile(i)       
    // for example, the user can input myLabel1.jrxml there, then the system will use a file named myLabel1.jrxml
    //  ... other properties required for printing
;
```
  

## Object extension block {#extendobjects}

### Syntax

```
EXTEND OBJECTS extObjectDecl1, ..., extObjectDeclN
```

Where each `extObjectDecl` has the following syntax:

```
[caption =] name objectOptions groupOptions
```

The object options `objectOptions` and the object group options `groupOptions` are the same as in the [object block](#objects) and are written in the same way.

### Description

The object extension block changes [object groups](../paradigm/Form_structure.md#objects) already added to the form. The specified options are applied to the existing object group in the same way as if they were specified when it was added. In particular, the [`insertPosition`](#insertPosition) option can be used to move an object group within the list of object groups of the form.

### Parameters

- `caption`

    The new caption of the object. [String literal](Literals.md#strliteral). The caption and the object options `objectOptions` are applied only if the object group consists of a single object.

- `name`

    The name of an object or the name of an object group already added to the form. [Simple ID](IDs.md#id).

### Examples

```lsf
EXTEND FORM items
    // changing the caption of the object g and moving its group after the products
    EXTEND OBJECTS 'Product group' = g AFTER i
;
```

## Object tree block {#tree}

### Syntax

```
TREE [name] groupDeclaration1, ...., groupDeclarationN [insertPosition]
```

Each `groupDeclaration` is a declaration of an object group that is fully analogous to the [declaration in the object block](#objects) described above. In addition, the `PARENT` option can be specified for each object of the group among its object options `objectOptions`:

```
PARENT parentExpr
```


### Description

*Object tree block* lets you create an [object tree](../paradigm/Interactive_view.md#tree). The first specified object group will form a list of top-level objects, each of which will have a child list of objects of the second specified object group and so  on.

Use the `PARENT` option to create [hierarchical object groups](../paradigm/Interactive_view.md#treegroup). To do that, specify a property that will define the parent element for an object (or several objects if an object group contains several ones). If an object group consists of several objects, the `PARENT` option is specified for each object inside the parentheses of the group declaration.

### Parameters

<a className="lsdoc-anchor" id="treeName"/>

- `name`

    The name of the object tree being created. [Simple ID](IDs.md#id). 

- `parentExpr`

    Expression that defines a hierarchy. For an object group consisting of a single object, this expression must create a property that has exactly one parameter and returns the parent object for the object passed as input (or `NULL` if the passed object is at the top level). For an object group consisting of multiple objects, the expressions in the `PARENT` options must create properties with a number of parameters equal to the number of objects in the group. Each of these properties must return one of the parent objects for the object collection passed as input (or `NULL` if the passed object collection is at the top level). The property of the first object must return the first object of the parent object collection, the property of the second object - the second object, and so on.

- `insertPosition`

    Specifying the insertion position of tree object groups in the list of object groups. It has syntax fully analogous to the [same option in the object block](#insertPosition).

### Examples

```lsf
CLASS SkuGroup;
name = DATA ISTRING[100] (SkuGroup);
active = DATA BOOLEAN (SkuGroup);
parent = DATA SkuGroup (SkuGroup) AUTOSET;

CLASS Sku;
name = DATA ISTRING[100] (Sku);
skuGroup = DATA SkuGroup (Sku);


FORM skus 'Sku'
    TREE groupTree g=SkuGroup PARENT parent(g)
    PROPERTIES READONLY name(g)
    FILTERS active(g)

    OBJECTS s = Sku
    PROPERTIES(s) name
    FILTERS skuGroup(s) = g
;

CLASS Group1;
name = DATA STRING[100] (Group1);

CLASS Group2;
name = DATA STRING[100] (Group2);

CLASS Group3;
name = DATA STRING[100] (Group3);

in = DATA BOOLEAN (Group1, Group2);
in = DATA BOOLEAN (Group2, Group3);

FORM groups
    TREE groups g1 = Group1, g2 = Group2, g3 = Group3
    PROPERTIES READONLY name(g1), name(g2), name(g3)
    FILTERS in(g1, g2), in(g2, g3)
;
```

## Object tree extension block {#extendtree}

### Syntax

```
EXTEND TREE name [insertPosition]
```

### Description

The object tree extension block moves an [object tree](../paradigm/Interactive_view.md#tree) already added to the form within the list of object groups of the form. New object groups cannot be added to an existing tree.

### Parameters

- `name`

    The name of the object tree [specified at its declaration](#treeName). [Simple ID](IDs.md#id).

- `insertPosition`

    Specifying the position of the tree in the list of object groups. It has syntax fully analogous to the [same option in the object block](#insertPosition).

### Examples

```lsf
EXTEND FORM skus
    EXTEND TREE groupTree LAST // moving the groupTree tree to the end of the object group list
;
```

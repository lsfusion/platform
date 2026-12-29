---
slug: "/Property_options"
title: 'Property options'
---

When a [property](../paradigm/Properties.md) is declared in the [`=` statement](=_statement.md) a set of *property options* can be specified at the end of the declaration 

## Syntax

Options are listed one after another in arbitrary order, separated by spaces or line feeds:

```
propertyOption1 ... propertyOptionN
```

The following set of options is supported (the syntax of each option is indicated on a separate line):

```
IN groupName
viewType
customView
ON eventType { actionOperator }
CHANGEKEY key [SHOW | HIDE]
CHANGEMOUSE key [SHOW | HIDE]
STICKY | NOSTICKY
syncType
MATERIALIZED [dbName]
TABLE tableName
INDEXED [dbName] [indexType]
COMPLEX | NOCOMPLEX
PREREAD
HINT | NOHINT
NONULL [DELETE] eventClause
AGGR
AUTOSET
CHARWIDTH width [FLEX | NOFLEX]
PATTERN patternStr
REGEXP rexpr [message] 
ECHO
DEFAULTCOMPARE compare
EVENTID eventId
LAZY [WEAK | STRONG] [WAIT | NOWAIT]
EXTID extId
imageSetting
annotationSetting
```

## Description and parameters

- `IN groupName`

    Specifying the [group of properties and actions](../paradigm/Groups_of_properties_and_actions.md) to which the property belongs. If the option is not specified, then the property will belong by default to the group `System.private`.

    - `groupName`

        Group name. [Compound ID](IDs.md#cid).

<a className="lsdoc-anchor" id="persistent"/>

- `MATERIALIZED [dbName]`

    Keyword marking the property as [materialized](../paradigm/Materializations.md). These properties will be stored in the database's [table](../paradigm/Tables.md) fields.

    - `dbName`

        [String literal](Literals.md#strliteral) that specifies the physical field (column) name in the database. If omitted, the name is generated automatically.

- `TABLE tableName`

    Specifies the [table](../paradigm/Tables.md) where the property will be stored. The number of table keys must be equal to the number of property arguments, and the argument classes must match the table key classes. If no table is specified, the property will automatically be placed in the "nearest" existing table in the system.

    - `tableName`
    
        Table name. Composite ID. 

<a className="lsdoc-anchor" id="indexed"/>

- `INDEXED`

    Keyword. If specified, an [index](../paradigm/Indexes.md) by this property is created. It can be used only for a [materialized](../paradigm/Materializations.md) property. Similar to using the [`INDEX` statement](INDEX_statement.md).

    - `dbName`

        String literal that specifies the physical index name in the database. If omitted, the name is generated automatically.

    - `indexType`

        Optional choice of a special index type. If omitted, a usual index is created.

        - `LIKE`

            Keyword. For string properties, keeps the usual index and additionally tries to create a specialized GIN index for `LIKE` operations.

        - `MATCH`

            Keyword. Creates an index for `MATCH` operations.

            - for a single field of type `TSVECTOR`, only the specialized GIN index by that field is created
            - for string properties, the usual index is kept and specialized indexes for `MATCH` and `LIKE` are additionally attempted
            - the string `MATCH` index is built on `to_tsvector` with the current full-text search language

            Specialized `LIKE` / `MATCH` indexes are created only when the current DB adapter has the corresponding trigram/full-text support enabled. The usual index is created regardless of that support.

- `COMPLEX | NOCOMPLEX`

    Keywords marking the property's calculation as complex (`COMPLEX`) or explicitly not (`NOCOMPLEX`). If neither is specified, the property is complex only when it depends on a complex property, so the mark is inherited along a chain of dependencies up to a property marked `NOCOMPLEX`. For a complex property the platform itself does not turn on the automatic caching of changes (see `HINT` below) while the value of at least one of its parameters is known in advance (see `limitHintIncrementValueComplexity` in the [working parameters](../paradigm/Working_parameters.md)). An explicit `HINT` still forces it.

    A property marked `COMPLEX` is, in addition, read in advance, as with the `PREREAD` option (see below). Such a property is computed by a separate subquery of the query that reads it as soon as its complexity exceeds the working parameter `limitComplexWrapComplexity` instead of the general `limitWrapComplexity`. A condition or an order by the value of the property is then applied to the result of the subquery, and the definition of the property is not expanded into them. As with a grouping, the platform can move the condition by which the query selects the arguments of the property inside this subquery when the restricted subquery is estimated as cheaper.

- `PREREAD`

    Keyword that makes the property's value be read in advance: the value that a query needs for known values of all the property's parameters is read separately, before that query, and is put into it as a constant. Only a property for which the classes of all the parameters can be inferred from its definition is read in advance. For such a property with neither this option nor `COMPLEX` the value is read separately only when its complexity exceeds the working parameter `limitHintPrereadComplexity`. The `disablePrereadValues` parameter turns reading in advance off, with this option as well.

- `HINT | NOHINT`

    Keywords controlling automatic incremental caching of a property's changes. `HINT` forces this caching for the property when applicable, while `NOHINT` disables it for the property and the properties depending on it. Without either, the platform decides automatically (heuristically). The cached values only supplement the definition of the property in the queries that read it: even with the caching, the property is not computed in a separate query - that is what [materialization](../paradigm/Materializations.md) does.

- `NONULL [DELETE] eventClause`

    Adds a [definiteness](../paradigm/Simple_constraints.md) constraint. If this constraint is violated as a result of some changes for some objects, either the corresponding message will be displayed, or, if `DELETE` is specified, such objects will be deleted.

    - `DELETE`

        Keyword. If specified, then when the value of the property changes to `NULL`, the object that is the argument of the property is deleted. `DELETE` can be specified only for a property with one parameter of a [custom class](../paradigm/User_classes.md).

    - `eventClause`

        [Event type description block](Event_description_block.md). Describes the event by which the property will be checked for `NULL`.

- `AGGR`

    Keyword marking the property as an [aggregation](../paradigm/Aggregations.md) property. It is intended for a property that takes a single parameter of a [user-defined class](../paradigm/Classes.md) and returns the object into which that parameter is aggregated. Only such a property is registered as an aggregation property of that class. The platform then treats it like the property that the [`AGGR` operator](AGGR_operator.md) creates automatically to look up the aggregated object from its parameters: for a given parameter object it finds the existing aggregated object, which lets the platform check the aggregation's consistency and reuse that object instead of creating a duplicate. This is a property option and must not be confused with the `AGGR` operator, which is a property definition.

- `AUTOSET`

    Keyword marking a [data property](../paradigm/Data_properties_DATA.md) with an object parameter and an object value for automatic setting on object creation. When an object is created with the `AUTOSET` option (for example, `NEW ... AUTOSET`) and its class matches the property's parameter class or a subclass, the platform sets this property for it to the current object of the value class, if one is available. The current object is looked up first on the form on which the object is created, and only then among the objects of that class the user worked with most recently.

### Interactive view block

- `viewType`

    Specifying the type of [property view](../paradigm/Interactive_view.md#property) when added to the form.

    - `GRID` - table column
    - `TOOLBAR` - toolbar
    - `PANEL` - panel

  It is similar to specifying the `viewType` option in the [property block](Properties_and_actions_block.md) of the [`FORM` statement](FORM_statement.md). Thus, if this option is not specified either in the property options or in the property block directly on the form, the [default view](../paradigm/Interactive_view.md#property) of the property display group on the form is used.

- `customView`

    Specifying a custom view of the property value when the property is added to the form. It uses the `customView` syntax of the [property block](Properties_and_actions_block.md) of the [`FORM` statement](FORM_statement.md), including `CUSTOM`, `SELECT` and `NOSELECT`, and is described there. The rendering and editing settings specified in the property block override the corresponding settings of the declaration, and the omitted ones stay inherited.

- `ON eventType { actionOperator }`

    Specifying an action that will be the default handler of a certain [form event](../paradigm/Form_events.md) for all the interactive views of this property. Can be overridden in the property block of the `FORM` statement.

    - `eventType`

        Type of form event. Specified by one of the following options:

        - `CHANGE` - occurs when the user tries to change the value of a property.
        - `GROUPCHANGE` - occurs when the user tries to change the property value for all objects in the table (group editing).  
        - `EDIT` - occurs when the user tries to edit the object behind the specified property: its value or an object the property is computed for (see the [default handler](../paradigm/Form_events.md#default) of this event). 
        - `CONTEXTMENU [caption]` - the user has selected the specified item in the property context menu on the form. If necessary, you can also define the `caption` of this menu item ([string literal](Literals.md#strliteral)). If it is not specified, then, by default, it will be the same as the action caption.

    - `actionOperator`

        [Context-dependent action operator](Action_operators.md#contextdependent). An operator that defines the action executed on an event. You can use the parameters of the property itself as operator parameters.

- `imageSetting`

    Icon settings for the property. This option allows you to configure the icon manually. It can have one of the following forms:

    - `IMAGE [imageLiteral]`

        [Manual icon specification](../paradigm/Icons.md#manual) for the property. If `imageLiteral` is not provided, the [automatic assignment](../paradigm/Icons.md#auto) mode is enabled.

        - `imageLiteral`

            String literal whose value defines the icon.

    - `NOIMAGE`

        Keyword indicating that the property should have no icon.

- `annotationSetting`

    Property annotation. Begins with `@@`. The following annotations are supported:

    - `@@inputlist`
    - `@@noinputlist`

        Turn the [value completion list](../paradigm/Interactive_view.md#async) built from the values of the annotated property on (`@@inputlist`) or off (`@@noinputlist`): the list of its existing values that is read from the database as the user types, offered in the editor of the property itself when its value is of a string class and in the value field of a filter by this property. Without an annotation the list is offered when the estimated number of rows to read is below the working parameter `asyncValuesMaxReadDataCompletionCount`, except for properties of the text, JSON and XML classes, which get it only with `@@inputlist`. The annotations do not affect the choice of a linked object offered for a composition through a link (a composition of `name[Item]` with `item[Line]`): that list consists of the objects of the class, not of the values of the property.

    - `@@api`

        When `enableAPI=0`, allows an authenticated user to [change the property through the controller](Form_and_navigator_controllers.md#calling-the-server) of a form or of the navigator, unless the user's roles forbid it by the `View` or `Change` [status](../paradigm/Security_policy.md). A user who can run code in the [interpreter](../paradigm/Interpreter.md) needs no annotation.

    - `@@nopolicy`

        Together with `@@api`, opens the change whatever the user's roles forbid. It opens nothing without `@@api`, and to the property shown on a form the statuses apply as usual.

    - `@@deprecated`
    - `@@deprecated(since)`
    - `@@deprecated(since, message)`

        Marks the property as deprecated and not recommended for use.
        The plugin displays such properties as strikethrough.

      - `since`
          String literal indicating the platform version since which the property is considered deprecated.

      - `message`
          String literal providing an explanation of why the property is marked as deprecated.

### `DESIGN` statement default values block

- `CHARWIDTH width [FLEX | NOFLEX]`

    Specifying the [number of characters](../paradigm/Form_design.md#valueWidth) of the property value that should be visible to the user. Sets the value for the default design, can be overridden in a `DESIGN` statement.

    - `width`

        Number of characters. Integer literal. 

    - `FLEX`  

        Keyword. If specified, the extension coefficient of the property value is automatically set equal to its base size.

    - `NOFLEX`

        Keyword. If specified, the extension coefficient of the property value is automatically set equal to zero.

- `PATTERN patternStr`

    Specifies the formatting pattern for the property value. The syntax for defining the pattern is similar to [DecimalFormat](https://docs.oracle.com/javase/8/docs/api/java/text/DecimalFormat.html) or [SimpleDateFormat](https://docs.oracle.com/javase/8/docs/api/java/text/SimpleDateFormat.html) depending on the value type.

    - `patternStr`

      String literal defining the formatting pattern. May be a [localizable](../paradigm/Internationalization.md) string.

- `REGEXP rexpr [message]`

    Specifying a regular expression to which the property value should correspond after editing. Sets the value for the default design and can be overridden in the `DESIGN` statement.

    - `rexpr`

        String literal that describes the regular expression. Rules are similar to the rules [accepted in Java](http://docs.oracle.com/javase/7/docs/api/java/util/regex/Pattern.html). May be a localizable string.

    - `message`

        String literal describing the message that will be shown to the user if they enter a value that does not match the regular expression. May be a localizable string. If not specified, a default message will be displayed.

- `ECHO`

    A keyword that causes substitute characters to be displayed instead of a property value. Used, for example, for passwords. Can be overridden in the `DESIGN` statement. 

- `CHANGEKEY key [SHOW | HIDE]`

    Specifies a [key combination](../paradigm/Form_events.md#keyboard) which triggers editing of this property. Sets the value for the default design and can be overridden in the `DESIGN` statement.

    - `key`

        [String literal](Literals.md#strliteral) describing the key combination. Syntax:
          ```
          keyStroke [;(modeKey=modeValue;)*]
          ```
    
          - `keyStroke`
              String representation of a key combination. The definition principle is similar to the way the parameter is specified in the Java class method KeyStroke.getKeyStroke(String). (http://docs.oracle.com/javase/7/docs/api/javax/swing/KeyStroke.html#getKeyStroke(java.lang.String)).
    
          - `(modeKey=modeValue;)*`
              Options specifying the execution conditions for keyStroke. The following options are supported:
    
              - `priority = priorityValue`
                  Priority, an integer value. If multiple properties meet the CHANGEKEY conditions, the one with the higher priority will be executed.
                  If the priority is not set, the web client uses [the binding order fixed when the form opens](../paradigm/Form_events.md#keyboard). In the desktop client, an omitted or zero priority is replaced by the number of bindings already registered for the same keyboard shortcut. Additionally, in any case, 1000 is added to the priority value if the object group matches.
    
              - `preview = previewValue`
                  All events are checked for execution twice: first with isPreview = true, then with isPreview = false. Supported `previewValue` values:
                  - `auto`, `only` -> isPreview
                  - `no` -> !isPreview
                  - `all` -> true
    
              - `dialog = dialogValue`
                  Checks whether CHANGEKEY should be executed in a dialog window. Supported `dialogValue` values:
                  - `auto`, `all` -> true
                  - `only` -> isDialog
                  - `no` -> !isDialog
    
              - `window = windowValue`
                  Checks whether CHANGEKEY should be executed in a modal window. Supported `windowValue` values:
                  - `auto`, `all` -> true
                  - `only` -> isWindow
                  - `no` -> !isWindow
    
              - `group = groupValue`
                  Checks whether the object group matches. Supported `groupValue` values:
                  - `auto`, `all` -> true
                  - `only` -> equalGroup
                  - `no` -> !equalGroup
    
              - `editing = editingValue`
                  Checks whether CHANGEKEY should be executed in property editing mode. Supported `editingValue` values:
                  - `auto` -> !(isEditing() && getEditElement().isOrHasChild(Element.as(event.getEventTarget())))
                  - `all` -> true
                  - `only` -> isEditing
                  - `no` -> !isEditing
    
              - `showing = showingValue`
                  Checks whether the property is currently visible on the form (for properties with `hide` in design). Supported `showingValue` values:
                  - `auto`, `only` -> isShowing
                  - `all` -> true
                  - `no` -> !isShowing
    
              - `panel = panelValue`
                  Checks whether the property is located in a panel. Supported `panelValue` values:
                  - `auto` -> !isMouse || !isPanel
                  - `all` -> true
                  - `only` -> isPanel
                  - `no` -> !isPanel
    
              - `cell = cellValue`
                  Checks whether the property is located in a table cell. Supported `cellValue` values:
                   - `auto` -> !isMouse || isCell
                   - `all` -> true
                   - `only` -> isCell
                   - `no` -> !isCell
    
    
              For all options except `priority`, the default value is `auto`.

    - `SHOW`

        Keyword. When specified, the key combination will be displayed in the property caption. Used by default.

    - `HIDE`

        Keyword. When specified, the key combination will not be displayed in the property caption. 

- `CHANGEMOUSE key [SHOW | HIDE]`

    Specifies the mouse key combination that triggers the start of property editing. Sets the default value for the design, which can be overridden in the `DESIGN` instruction.

    - `key`

    [String literal](Literals.md#strliteral), describing a mouse key combination. Syntax:
        ```
        keyStroke [;(modeKey=modeValue;)*]
        ```

  	    - `keyStroke`
  		    String representation of a mouse key combination. Currently, the only supported value is `DBLCLK` — double click.
  		
  	    - `(modeKey=modeValue;)*`
  		    The syntax is identical to that of `CHANGEKEY`.		

    - `SHOW`

        Keyword indicating that the mouse key combination should be displayed in the property header. This is the default behavior.

    - `HIDE`

        Keyword indicating that the mouse key combination should not be displayed in the property header.

- `STICKY` | `NOSTICKY`

    Keywords. `STICKY` indicates that the property in the table will be pinned to the left and remain visible when scrolling to the right. `NOSTICKY` removes this pinning. By default, `STICKY` or `NOSTICKY` is determined heuristically: a property (but not an action) is pinned if it belongs to the `System.id` [group](../paradigm/Groups_of_properties_and_actions.md). Other properties are pinned if the classes of their parameters not fixed by form objects outside the object group of the table are inferable and, in addition, either its name contains the word `name`, `id`, `number` or `caption` and it is a [data property](../paradigm/Data_properties_DATA.md) itself or is obtained from data properties by string addition or concatenation, a class cast, parameter reordering or a selection, or, according to the table statistics, one property value corresponds to one row of the object group (with a row count estimate not above `minInterfaceStatForValueUnique`, `100` by default, the statistics are not consulted).

    In the web client the pinned columns are limited to the share of the table width set by the `maxStickyLeft` server setting (`0.33` by default): the columns are pinned from left to right as long as their total width fits into that share. The column with which the total would exceed it, and every `STICKY` column to the right of it, are not pinned and scroll with the rest. So a wide `STICKY` column can stay unpinned in a narrow window. Room for it is freed by `NOSTICKY` on the columns to its left that are pinned by the heuristic.

- `syncType`

    Determines whether the property's actions are executed asynchronously:

    - `WAIT` — asynchronous execution is disabled.
    - `NOWAIT` — asynchronous execution is enabled.

    If omitted, the actions are executed synchronously.

- `DEFAULTCOMPARE compare`

    Specifies a [default filter](../paradigm/Interactive_view.md#userfilters) type for the property.

    - `compare`

        Default filter type. [String literal](Literals.md#strliteral). Can be one the following values: `=`, `>`, `<`, `>=`, `<=`, `!=`, `=*`, `=@`. The default value is `=` for all data types except case-insensitive string types, for which the default value is `=@` or `=*` (if `System.defaultCompareForStringContains` is enabled, then except all string types regardless of case sensitivity). Default value `=@` or `=*` depends on `System.defaultCompareSearchInsteadOfContains` (true - `=@`, false - `=*`, true is by default). Can be overridden in the `DESIGN` statement.

- `EVENTID eventId`

    Specifies special input mode for the property.
  
    - `eventId`
        
        String literal. Now only `SCANNER` value is supported. Enables special keydown handling mode to detect GS (group separator) input.

- `LAZY [WEAK | STRONG] [WAIT | NOWAIT]`

	Specifies the caching level of a property (the property value is cached on the application server if reading is done for all fixed parameters). 
	`WEAK` and `STRONG` specify what is evicted from the cache when the property changes.
	`WEAK` means that upon any change the property depends on, all its cached values are evicted.
	`STRONG` means that the cache will not be entirely cleared upon any property change, but instead, an event will be triggered, and specific values will be cleared. It requires the set of changed values to be enumerable.
	Default value is `WEAK`.
	`WAIT` and `NOWAIT` specify when the cache is invalidated.
	With `WAIT` the invalidation is synchronous with applying the change: after the change is applied, no read will return the previous value from the cache. Use it for properties whose values the logic makes decisions on (for example, checking the existence of an object by a unique value).
	With `NOWAIT` the invalidation is deferred and performed periodically (the period is set by the `flushAsyncValuesCaches` setting, 1 second by default), so for a short time after the change reads can still return the previous value. Use it where such short staleness is harmless.
	Default value is `NOWAIT`. For `STRONG` the invalidation is always synchronous, so `NOWAIT` cannot be specified with it.

- `EXTID extId`

    Specifying the name to be used for [export/import](../paradigm/Structured_view.md#extid) of the property when it is added to the form. It is similar to specifying the `EXTID` option in the [property block](Properties_and_actions_block.md) of the [`FORM` statement](FORM_statement.md), which can override it.

    - `extId`

        String literal.

## Examples

```lsf
// property defined by the context-independent DATA property operator
cost 'Cost' (i) = DATA NUMERIC[12,3] (Item);

// property defined by expression
weightedSum 'Weighted amount' (a, b) = 2*a + 3*b;

// the caption of this property will be 'diff' and the parameters will be (a, b)
diff = a - b;

// property defined by DATA operator with additional property options
teamName 'Team name' = DATA BPSTRING[30](Team) IN baseGroup TABLE team; 
```

---
slug: "/NAVIGATOR_statement"
title: 'NAVIGATOR statement'
---

The `NAVIGATOR` statement - managing and configuring the [navigator](../paradigm/Navigator.md).

### Syntax

The syntax consists of nested blocks of *navigator statements*. The outer statement block is described after the keyword `NAVIGATOR`:

```
NAVIGATOR [CUSTOM customExpr] {
    navigatorStatement1 
    ...
    navigatorStatementN
}
NAVIGATOR CUSTOM customExpr;
```

A statement that only gives the `CUSTOM` option may end with a semicolon instead of the block.

Each `navigatorStatement` describes a single navigator statement, and at the end it may contain a nested block of navigator statements. There are three types of navigator statements:  

```
NEW elementDescription [options] [{ ... }];
MOVE name [caption] [options] [{ ... }];
name [caption] [options] [{ ... }];
SCHEDULE PERIOD intPeriod [FIXED] actionOperator;
```

where `elementDescription` in the `NEW` statement describes the type of element to be created, and can be in one of three types:

```
FOLDER name [caption] 
FORM [[name] [caption] =] formName
ACTION [[name] [caption] =] actionName
[[name] [caption] =] formElseActionName
```

A navigator statement must end with a semicolon if it does not contain a nested block of additional statements.

Navigator element options (`options`) can be listed one after the other in arbitrary order. The following set of options is supported:

```
WINDOW windowName [PARENT]
insertPosition
imageSetting
CLASS classExpr
HEADER headerExpr
SHOWIF showIfExpr
NOCUSTOM
CHANGEKEY key [showSetting]
CHANGEMOUSE key [showSetting]
```

### Description {#description}

The `NAVIGATOR` statement allows to modify the navigator. Each navigator statement block enclosed in braces allows to change the descendants of a particular [navigator element](../paradigm/Navigator.md), which we will call the *current element*. In the outer block that follows the `NAVIGATOR` keyword, the current element is the root system folder `System.root`. There are three types of navigator statements:

-   The *create statement* (`NEW`) allows to create a new navigator element, making it a child of the current element. The created navigator elements can be of three types: folder, form element, and action element. The type of element to be created is specified by the keywords `FOLDER`, `FORM`, and `ACTION`. If the type is not specified, a form with the given name is searched first. If no form is found, the action is searched. The navigator statement block contained in this statement (if any) describes the descendants of the element being created.
-   The *move statement* (`MOVE`) allows to move an existing element to the current navigator element, making it a child element. Prior to this, the navigator element being moved is deleted from its previous location. The navigator statement block contained in this statement describes the descendants of the element being added. 
-   The *modify statement* allows to change the specified navigator element, which must be a descendant (not necessarily a child) of the current element. The navigator statement block contained in this statement describes the descendants of the specified element.

The move and modify statements allow to change the caption and options of a navigator item.

The hierarchy described within a single `NAVIGATOR` statement can have an arbitrary nesting level and describe any number of elements at each level.

The `CUSTOM` option gives the [windows](../paradigm/Navigator_design.md) a [React component](React_windows.md#window-layout) that lays them out on the desktop instead of the standard layout. The component decides where each window goes and how large it is, and the platform draws the content of each window as it does without the component - the window's navigator elements, the forms open in it, the messages logged in it - in the place the component gives the window. The windows' positions and `AUTOSIZE` are then not used. When several `NAVIGATOR` statements give the option, the last one is used. Only the desktop web client draws the component: the mobile web client keeps its own page — `System.forms` and the navigation menu — and the desktop client keeps its own layout of the windows.

### Parameters

- `customExpr`

    A [string literal](Literals.md#strliteral) matching `[A-Z][A-Za-z0-9_$]*` - the name of a React component. Neither an HTML template nor a property is accepted: the windows exist only on the client, so a template would have no windows to name and a property nothing to compute.

- `name`

    Navigator element name. In the create statement, it is [a simple ID](IDs.md#id) and must be unique within the current [namespace](../paradigm/Naming.md#namespace), while in the rest of the statements it is a [composite ID](IDs.md#cid). The name does not have to be specified when creating a form element or action element. Here the form name or action name is used as the element name. The element is created in the current namespace in either case, so its [canonical name](../paradigm/Naming.md#canonicalname) is that namespace and the element name — not the namespace of the form or action it was created from.

- `caption`

    Navigator element caption. [String literal](Literals.md#strliteral). In the create statement, if the caption is not specified, the caption will be the name of the created element. In the rest of the statements it modifies the existing caption.

- `actionName`

    The [action ID](IDs.md#propertyid) for which the navigator element will be created. The action must not take any parameters.

- `formName`

    The form name for which the navigator element will be created. Composite ID.

- `formElseActionName`

    The form name or action ID for which the navigator element will be created. The platform will first attempt to find a form with that name, and if that fails, it will search for an action with that ID. The action must not take any parameters.

- `SCHEDULE PERIOD intPeriod [FIXED] actionOperator`

    Creates a scheduler that executes an action every `intPeriod` seconds. `FIXED` indicates that the period to the next action is counted from the start of the current action. By default, the period is counted from the end of the current action. Schedulers with the same period and `FIXED` execute their actions together: one after another, each in a session of its own, in the order the modules declaring them are [initialized](../paradigm/Projects.md) in (within one module, in the order of its statements).

    - `actionOperator`

        [Action operator](Action_operators.md) specifying the action to execute. No parameters are available in it.

### Options

- `WINDOW windowName [PARENT]`

    Specifying the [window](../paradigm/Navigator_design.md) in which the descendants of this navigator element will be displayed (unless another window is specified for them), and the element itself, if the keyword `PARENT` is specified.

    - `windowName`

        Window name. Composite ID.

    - `PARENT`

        Keyword indicating that the current element will also be displayed in the specified window.

- `insertPosition`
 
    Specifying the insertion position of the navigator element. It can be specified in one of the following ways:

    - `BEFORE elementName`
    - `AFTER elementName`

        Specifying that the element must be added or moved just before (keyword `BEFORE`) or after (keyword `AFTER`) the specified navigator element. The specified element must be a child of the current element. 

        - `elementName`

            Navigator element name. Composite ID.

    - `FIRST`

        Keyword indicating that the navigator element should be added or moved to the beginning of the list of child elements of the current element.
       
    - `LAST`

        Keyword indicating that the navigator element should be added or moved to the end of the list of child elements of the current element. Unlike default addition, elements inserted using `LAST` will always be positioned after all elements added in the order of insertion.

    - `DEFAULT`

        Keyword indicating that the navigator element should be added or moved in the order of insertion to the list of child elements of the current element. This is the default value.

    If the option is specified in the modify statement, then the element itself must also be a direct child of the current element. Otherwise, the `MOVE` statement should be used.

- `imageSetting`

    Icon settings for the navigator element. This option allows you to configure the icon manually. It can have one of the following forms:
 
    - `IMAGE [imageExpr]`

        [Manual icon specification](../paradigm/Icons.md#manual) for the navigator element. If `imageExpr` is not provided, the [automatic assignment](../paradigm/Icons.md#auto) mode is enabled.

        - `imageExpr`

            [Expression](Expression.md) whose string value defines the icon.

    - `NOIMAGE`

        Keyword indicating that the navigator element should have no icon.

- `CLASS cssClassExpr`

    [CSS classes](CSS_view_styles.md#classes) of the navigator element. By default the option supplies no classes.

    - `cssClassExpr`

        [Expression](Expression.md) with a string value.

- `HEADER headerExpr`

    Specifying a property that determines the dynamic header of the navigator element. If the return value of this property is `NULL`, the title of the navigator element will be automatically hidden.
 
    - `headerExpr`

        Expression whose value determines the dynamic header of the navigator element.
        
- `SHOWIF showIfExpr`

    Specifying a property that determines visibility of the navigator element. If the return value of this navigator element is `NULL`, then navigator element will not be displayed. The `SHOWIF` of a folder also hides what is in it, in whichever window that is displayed. The `SHOWIF` of `System.root` hides every element of the navigator.

    - `showIfExpr`

        Expression whose value determines visibility of the navigator element.

<a className="lsdoc-anchor" id="nocustom"/>

- `NOCUSTOM`

    Keyword specifying that the element is drawn with the platform's standard button rather than by a custom view: in a window a React component draws, the component places that button with `<Platform name/>` rather than drawing the element itself. The component chooses where the button goes, so an element it places nowhere is not shown. In any other window the platform draws every element with its standard button anyway.

- `CHANGEKEY key [showSetting]`

    Specifying the [key combination](../paradigm/Form_events.md#keyboard) that selects this navigator element when pressed.

    - `key`

        [String literal](Literals.md#strliteral) describing the key combination. The mode parameters (`editing=`, `showing=`, etc.) allowed after `;` in the combinations of [properties and actions](Property_options.md) are not applied to navigator elements in the web client. The combination is handled globally, but after the handlers of the open form: an identical combination of a form property or action takes priority.

    - `showSetting`

        Display of the combination in the navigator element's caption. Specified by one of the keywords:

        - `SHOW` - the combination is shown in the navigator element's caption.
        - `HIDE` - the combination is not shown (default value).

- `CHANGEMOUSE key [showSetting]`

    Specifying the mouse key combination that selects this navigator element when pressed.

    - `key`

        String literal describing the mouse key combination.

    - `showSetting`

        Display of the combination in the navigator element's caption. Specified by one of the keywords:

        - `SHOW` - the combination is shown in the navigator element's caption.
        - `HIDE` - the combination is not shown (default value).

### Examples

```lsf
FORM items;
FORM stocks;
FORM legalEntities;
FORM shipments;
hello()  { MESSAGE 'Hello world'; }
hi()  { MESSAGE 'Hi'; }

NAVIGATOR {
    // creating a new navigator folder and making all its descendants appear in a window with a vertical toolbar
    NEW FOLDER catalogs 'Directories' WINDOW toolbar { 
        // creating a form element for the items form in the folder, the default element name is the form name
        NEW items; 
    }
    catalogs {  // navigator element editing statement
        // creating a stocksNavigator form element for the stocks form and adding the last element
        // to the catalogs folder
        NEW FORM stocksNavigator 'Warehouses' = stocks; 
        // creating a form element named legalEntities in the catalogs folder right after the items element
        NEW legalEntities AFTER items; 
        NEW shipments;
    }
    // creating another folder, the elements of which will also be displayed in a window with a vertical toolbar
    NEW FOLDER documents 'Documents' WINDOW toolbar { 
        // the folders themselves will be displayed in the root window, and when the user selects one of them
        // in a window with a vertical toolbar the descendants of this particular folder will be shown
        NEW ACTION hi CHANGEKEY 'ctrl I' SHOW;   // an action element with a hot key shown in its caption
        NEW ACTION h=hello CHANGEMOUSE 'DBLCLK' SHOW;   // an action element triggered by a double mouse click
        // the statement to move the shipments element from the catalogs folder to the document folder
        // before the hello element
        MOVE shipments BEFORE h; 
    }
    // scheduler: the hello action is executed every 10 minutes
    SCHEDULE PERIOD 600 hello();
}

// the windows laid out on the desktop by the application's React component AppLayout instead of the standard layout
NAVIGATOR CUSTOM 'AppLayout';
```



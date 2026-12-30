---
slug: "/Filters_and_sortings_block"
title: 'Filter and sorting blocks'
---

The filter and order blocks of the [`FORM` statement](FORM_statement.md) – adding [filters](../paradigm/Form_structure.md#filters) and [orderings](../paradigm/Form_structure.md#sort) to the form structure, as well as [filter groups](../paradigm/Interactive_view.md#filtergroup) and [user filters](../paradigm/Interactive_view.md#userfilters) to the interactive form view.

## Fixed filters block {#fixedfilters}

### Syntax

```
FILTERS expression1 [filterType1], ..., expressionN [filterTypeN]
```

Options `filterType` can be listed after each expression. The following set of options is supported:

```
USER | FIXED
```

### Description

The fixed filters block adds filters that will be automatically applied when any form data is read (a filter of the `USER` type is instead shown to the user as a condition row and applied once its value is entered). One block can list an arbitrary number of filters separated by a comma.

Each filter is defined with an [expression](Expression.md) that defines the filtering condition. In all expressions you can use the names of the objects already declared on the form as parameters. An object of the form on its own cannot be a filter, and neither can a condition that uses no object of the form, as `allowed()`: the platform reports an error for them. To filter an object group by such a condition, add an object of the group: `allowed() AND o IS Order`.

A user filter for a property being added to the form can also be defined with the `FILTER` option in the [property and action block](Properties_and_actions_block.md).

### Parameters

- `expression1, ..., expressionN`

    List of filter expressions.

- `filterType1, ..., filterTypeN`

    Optional filter types for corresponding expressions.

- `USER | FIXED`

    Keywords defining the filter type:
    `FIXED` is a fixed filter (default);
    `USER` is a [user filter](../paradigm/Interactive_view.md#userfilters): the condition row of the property is shown as soon as the form opens if its `FILTER` component and every container holding it remain in the form design. The expression must be the [name of a property on the form](Properties_and_actions_block.md#name), so the property must be added to the form in advance, and it must be drawn in an object group: that is the group whose rows the filter selects.

### Examples

```lsf
CLASS Stock;
name = DATA ISTRING[100] (Stock);
region = DATA Region (Stock);

CLASS Group;
name = DATA ISTRING[100] (Group);

group = DATA Group(Sku);
nameGroup (Sku s) = name(group(s));

active = DATA BOOLEAN (Sku);

onStock = DATA NUMERIC[10,2] (Stock, Sku);

FORM onStock 'Balances' // creating a form in which the balances of products can be viewed
    OBJECTS r = Region PANEL // adding a region object
    // adding the property name of the region, when clicking on which the user can select it
    PROPERTIES name(r) SELECTOR 

    OBJECTS st = Stock // adding the warehouse object
    PROPERTIES name(st) READONLY // adding the warehouse name
    // adding a filter so that only warehouses of the selected region are shown
    FILTERS region(st) = r 

    OBJECTS s = Sku // adding products
    // adding the name of the group of products, assigning it groupName as the name of the property on the form, 
    // as well as the name and balance of the product
    PROPERTIES READONLY groupName = nameGroup(s), name(s), onStock(st, s) 
    FILTERS active(s) // turning it on to show only active products
;
```

## Filter group block {#filtergroup}

### Syntax

```
[EXTEND] FILTERGROUP groupName [nullType]
    FILTER caption1 expression1 [binding1 ... bindingK] [DEFAULT]
    ...
    FILTER captionN expressionN [binding1 ... bindingK] [DEFAULT]
```

Where each `binding` has the following syntax:

```
[bindingType] bindingLiteral [showType]
```

### Description

The filter group block adds a set of filters to the form. A special UI component is then created for them, making it possible to apply one filter at a time. If the keyword `EXTEND` is specified, the component is not created, but used for extension. In one block, you can define a single group of filters consisting of an arbitrary number of filters that will be shown to the user in the order of listing.

Each filter is defined with an [expression](Expression.md) that defines the filtering condition. In all expressions you can use the names of the objects already declared on the form as parameters. A filter is applied to the lowest object group among those its expression uses, so each filter of a group must use at least one object of the form; one that uses none is an error.

### Parameters

<a className="lsdoc-anchor" id="filterName"/>

- `groupName` 

    Internal name of a filter group. [Simple ID](IDs.md#id). If the `EXTEND` keyword is specified, the platform will search the form for the created filter group with the specified name — otherwise a new filter group with the specified name will be created.

- `nullType`

    Whether the group contains the `(All)` filter, which allows no filters to be applied. It is specified by one of the keywords:

    - `NULL` - the `(All)` filter is added to the group (default value)
    - `NONULL` - the `(All)` filter is not added to the group. When the group is declared, the first filter becomes selected by default (unless the `DEFAULT` option specifies another one)

    Since the `(All)` filter is present in the group by default, a separate filter with an always-true condition should not be added to the group — it would only duplicate the `(All)` filter.

- `caption1, ..., captionN`

    Captions that will be shown in the user interface for the corresponding filter being added. Each caption is defined with a [string literal](Literals.md#strliteral).

- `expression1, ..., expressionN`

    Expressions describing filters.

- `binding1 ... bindingK`

    Bindings whose triggering by the user selects the corresponding filter in the group. Bindings can be specified in any number and order.

    - `bindingType`

        Binding kind. It is specified by one of the keywords:

        - `KEY` - a keyboard shortcut (default value)
        - `MOUSE` - a mouse event

    - `bindingLiteral`

        String literal defining the binding. For a keyboard shortcut the definition method is similar to that for a parameter in the Java class method [Keystroke.getKeystroke(String)](http://docs.oracle.com/javase/7/docs/api/javax/swing/KeyStroke.html#getKeyStroke(java.lang.String)). The string format and additional options are the same as for the `CHANGEKEY` and `CHANGEMOUSE` options in [action options](Action_options.md).

    - `showType`

        Whether the binding is shown in the filter caption in the user interface. It is specified by one of the keywords:

        - `SHOW` - shown (default value)
        - `HIDE` - not shown

- `DEFAULT`

    A keyword specifying that the filter being added must be selected automatically when the form is opened. Can be specified for one filter in the group only.


### Examples

```lsf
active = DATA BOOLEAN (Stock);

EXTEND FORM onStock // extending the previously created form with balances
    // creating a group of filters with one filter, which will be shown as a checkbox by which 
    // the user can enable/disable the filter
    FILTERGROUP stockActive 
        // adding filter for active warehouses only, which will be applied by pressing F11
        FILTER 'Active' active(st) 'F11' 
    // creating a new filter group in which the user can select one of the filters using the drop-down list
    FILTERGROUP skuAvailability 
        // adding a filter that will display only products on stock, which will be selected by pressing F10 
        // and will be automatically selected when the form is opened
        FILTER 'Is on stock' onStock (st, s) 'F10' DEFAULT 
;

// ...

EXTEND FORM onStock
    EXTEND FILTERGROUP skuAvailability
        FILTER 'Negative balances' onStock (st, s) < 0 'F9' // adding filter by expression
;
```


## Order block {#sort}

### Syntax

```
ORDERS [FIRST] expression1 [orderType1] [DESC], ..., expressionN [orderTypeN] [DESC]
```

Options `orderType` can be listed after each expression. The following set of options is supported:

```
USER | FIXED
```

### Description

An order block adds sorts to the form that will be automatically applied when any data are read on it. One block can list an arbitrary number of sorts separated by a comma.

For each object group, user sorts are applied before fixed sorts, wherever they are written. Sorts of the same type written in one block are applied in the order in which they are written. A sort the form already has, given again with the same type, takes the direction given last and keeps its place, or goes to the beginning with `FIRST`.

After all the sorts, the object collections of a group are ordered by the objects of the group (see [orderings](../paradigm/Form_structure.md#sort)), so an object of the group does not need to be listed as the last sort to make the order unique.

A sort has to use at least one object of the form: the value of a property or an expression that uses none is the same for all the rows, so such a sort is rejected.

A sort for a property being added to the form can also be defined with the `ORDER` option in the [property and action block](Properties_and_actions_block.md).

### Parameters

- `FIRST`

    Keyword. Without `FIRST`, the sorts of the block are added after the sorts of the same type added to the form earlier. With `FIRST`, they are added before them: user sorts before the user ones, fixed sorts before the fixed ones.

- `expression1, ..., expressionN`

    List of order expressions. As a rule, the [name of a property or action on the form](Properties_and_actions_block.md#name) specifying the order is used as the expression. An arbitrary [expression](Expression.md) can only define a fixed order. An object of the form on its own is such an expression too: it defines a fixed sort by the value of the object (an object of a [user class](../paradigm/User_classes.md) is compared by its internal identifier).

- `orderType1, ..., orderTypeN`

    Sort options for the corresponding expression.

- `DESC`

    Keyword. Specifies reverse order. By default, ascending order is used.

- `USER | FIXED`

    Keywords that define the sort type:
    `USER` is a user sort (default for names of properties on the form) that can be overridden from the UI. Property must be added to the form in advance.
    `FIXED` is a fixed sort defined only in form code (default for other expressions): it is not shown to the user, and the user cannot change it.

### Examples

```lsf
EXTEND FORM onStock // extending the previously created form with balances
    ORDERS name(st) // enabling a sort by warehouse name in the warehouse list
    // Enabling a sort in ascending order of the group name, and inside in descending order of the balance
    // in the warehouse. The form gives nameGroup(s) the name groupName, and the sort by this name is a user sort.
    // If nameGroup(s) were written here, the sort by the group name would be fixed and the balance would come first
    ORDERS groupName, onStock(st, s) DESC
    ORDERS name(s) FIXED // fixed sort that is not replaced by user sorting
;

priority 'Priority' = DATA INTEGER (Group);

FORM skuList 'Products' // creating a form with a list of products
    OBJECTS s = Sku
    PROPERTIES(s) READONLY groupName = nameGroup, name
    // Enabling a fixed composite sort: by the priority of the group, then by the group name and the product name.
    // The priority of the group is not on the form, so its expression defines a fixed sort. The properties on the form
    // are marked FIXED: without it they would be user sorts and would be applied before the priority
    // of the group, as in the block ORDERS groupName, name(s), priority(group(s))
    ORDERS priority(group(s)), groupName FIXED, name(s) FIXED
;

EXTEND FORM skuList
    // Adding a sort before the fixed sorts added earlier.
    // While there are no user sorts, active products come first. If the user sorts the products by the group name,
    // active products come first among the products with the same group name
    ORDERS FIRST active(s) DESC
;
```

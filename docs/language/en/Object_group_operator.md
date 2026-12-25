---
slug: "/Object_group_operator"
title: 'Object group operator'
---

[Object group](../paradigm/Form_structure.md) operators are used for creating [properties](../paradigm/Properties.md) working with the [current state](../paradigm/Object_group_operators.md) of the object group and its properties on the [form](../paradigm/Forms.md).

### Syntax

```
FILTER groupObjectId
VIEW groupObjectId
ORDER groupObjectId
SELECT groupObjectId
SELECT ACTIVE groupObjectId
VIEWTYPE groupObjectId
SELECT PROPERTY formPropertyId
```

### Description

The `FILTER`, `VIEW`, `ORDER`, and `SELECT` operators create properties that accept the same number of parameters as the number of objects in the object group. Object group operators cannot be used inside [expressions](Expression.md).

The `FILTER` operator creates a property which value is `TRUE` when the object collection passed as parameters meets all the [filtering](../paradigm/Form_structure.md#filters) conditions on the form, otherwise the property value will be `NULL`. It accounts for the form's filters and class restrictions, the filters selected in its filter groups, the user filters and the view filters. Only applied conditions are included: changes waiting for the manual filter apply are not.

The `VIEW` operator creates a property which value is `TRUE` if the object collection passed as parameters is currently displayed on the form, otherwise, the property value will be `NULL`.

The `ORDER` operator creates a property which value determines the relative order of the object collection on the form passed as a parameter. The value of this property is usually used in `ORDER` blocks of the other properties, for example, [`PARTITION`](PARTITION_operator.md), [`FOR`](FOR_operator.md), etc.

The `SELECT` operator creates a property which value is `TRUE` if the object collection passed as parameters is currently selected (checked) by the user in the object group, otherwise the property value will be `NULL`.

The `SELECT ACTIVE` operator creates a parameterless property which value is `TRUE` if rows are selected in the object group, otherwise `NULL`. The selection counts from the moment the user starts it, even if a single row is selected. While this property is `NULL`, the property created by the `SELECT` operator returns the current row.

The `VIEWTYPE` operator creates a parameterless property whose value is the current view type of the object group — an object of the `ListViewType` system class (`grid`, `pivot`, `map`, `custom`, or `calendar`).

The `SELECT PROPERTY` operator creates a property whose value is `TRUE` if the specified form property is currently selected by the user, otherwise `NULL`. It accepts as parameters the objects by which the property is shown across columns. A property shown as a single column has no parameters.

#### Values before the form is updated {#update}

A form is updated at the end of the client's request, once the action it called has ended, and for a [batch](Form_and_navigator_controllers.md#batch) after all its calls. An action that has changed the form and reads its state before this update gets:

| What | Value |
| --- | --- |
| `FILTER`, `ORDER`, the selected rows in `SELECT` | New: the changes of filters, orders, selection, data and the current objects of other groups are taken into account |
| The current object [`ACTIVATE`](ACTIVATE_operator.md) has set to a value | New: the `ON CHANGE` handlers of this object have already been executed |
| The current object the form itself chooses: the previous one does not pass the filter, or `ACTIVATE` has set no value | Previous, also in `SELECT` without a selection |
| `VIEW` | Previous: the rows displayed before the change |

In `ON INIT`, before the group is first read, and also in another session (`NEWSESSION`, `NESTEDSESSION`) and in an `APPLY` block, the `FILTER` and `ORDER` operators return `NULL`.

The `SHOWIF` conditions are calculated and the `ON FILTER`, `ON ORDER` and `ON SELECT` events are executed when the form is updated. The object groups are then read one after another, in their order on the form. If an event handler changes data that the filter of a group already read depends on, its previous rows stay on the screen until the next change that affects it.

### Parameters

- `groupObjectId`

    Global [object group ID](IDs.md#groupobjectid).

- `formPropertyId`

    Global [ID of a property or action on a form](IDs.md#formpropertyid).

### Examples

```lsf
CLASS Store;
name = DATA STRING[100] (Store);

FORM stores
    OBJECTS s = Store
    PROPERTIES(s) name
;
countF 'Number of filtered warehouses' = GROUP SUM 1 IF [ VIEW stores.s](Store s);
orderF 'Order in an object group' (Store s) = PARTITION SUM 1 IF [ FILTER stores.s](s) ORDER [ ORDER stores.s](s), s;
isPivot 'Stores shown as pivot' () = [ VIEWTYPE stores.s]() = ListViewType.pivot;
selectedCount 'Number of selected stores' () = GROUP SUM 1 IF [ SELECT stores.s](Store s);
selectActive 'The selection is set' () = [ SELECT ACTIVE stores.s]();
nameSelected 'Name property is selected' () = [ SELECT PROPERTY stores.name(s)]();
setNameX 'Add X to name'()  {
    LOCAL k = INTEGER ();
    k() <- 0;
    FOR [ FILTER stores.s](Store s) ORDER [ ORDER stores.s](s) DO {
        k() <- k() + 1;
        name(s) <- 'X' + k() + name(s);
    }
}
```

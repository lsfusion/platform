---
slug: "/Primitive_input_INPUT"
title: 'Value input (INPUT)'
---

The *value input* operator creates an [action](Actions.md) that requests the user to [input a value](Value_input.md). The requested value can be an object of a [built-in class](Built-in_classes.md) (for example, a string, a number, a date, or a file) or an object of a custom class. The user can [cancel the input](Value_input.md#result), for example by pressing the `Esc` key on the keyboard.

Interactive input of a built-in class value runs in the editor of the form property whose change is being handled. When there is no cell to enter the value in — for example, when the action is called from the navigator, from a form event, or from [client code](Custom_views.md) — the web client opens a modal dialog with the editor of the requested class. In the desktop client, outside a property [change event](Form_events.md#property) handler, input is supported only for file classes and colors, which are entered through a separate dialog.

### Requested value {#value}

If an object of a built-in class is requested, the platform shows the user an [input control](Value_input.md#execution) matching that class, and the user enters it directly.

If an object of a custom class is requested, the user does not enter it directly but selects it: from the class's [selection form](Interactive_view.md#edtClass) or, when a [set of offered values](#list) is given, from that set.

### Offered values {#list}

The values offered to the user can be limited to a specific set, and that set can be narrowed further by a condition. For a built-in class, such a set — the distinct values of the given property over all object collections for which it is not `NULL` — is shown to the user as a list of suggestions when a string value is entered and the property returns strings, while for a custom class, it limits the objects available for selection. When such an input serves as the change action of a property on a form, the web client may show the offered objects right in the field as a [selection element](Interactive_view.md#select) — under the conditions and thresholds described there. Otherwise the object is entered in the editor of the displayed value's class with suggestions from the set, or picked in the selection form.

In addition, if the input is used to [change](Value_input.md#initial) a property, the offered values are by default further limited to those whose selection will not break any [constraint](Constraints.md) existing in the system — the same way as in the [dialog form](In_an_interactive_view_SHOW_DIALOG.md#dialog) of form opening. This limitation can be disabled if needed.

When the client supplies a value for an object of a custom class without opening the selection form (for example, on paste or from a custom component), the platform looks up the object among the offered values, applying the condition and any constraint filter. If the lookup returns `NULL`, the platform [cancels the input](Value_input.md#result) and the default change action leaves the property unchanged. An explicit `NULL` bypasses the lookup. The default change action uses it to clear the value.

### Common input capabilities

As with other value input operators, this operator allows to:

-   specify [initial object values](Value_input.md#initial)
-   specify [main and alternative](Value_input.md#result) actions. The first is called if the input was successfully completed, the second if not (i.e. if the input was canceled).
-   [change](Value_input.md#initial) a specified property

### Language

The syntax of the value input operator is described by the [`INPUT` operator](../language/INPUT_operator.md).

A JavaScript function named in `INPUT … CUSTOM` can [draw a custom value editor](../language/Edit_functions.md) for the input, extending the standard input, opening a separate window or replacing the cell content.

### Examples

```lsf
changeCustomer (Order o)  {
    INPUT s = STRING[100] DO {
        customer(o) <- s;
        IF s THEN
            MESSAGE 'Customer changed to ' + s;
        ELSE
            MESSAGE 'Customer dropped';
    }
}

FORM order
    OBJECTS o = Order
    PROPERTIES(o) customer ON CHANGE changeCustomer(o)
;

testFile()  {
    INPUT f = FILE DO { // requesting a dialog to select a file
        open(f); // opening the selected file
    }
}

sku = DATA Sku (OrderDetail);

// selecting an object of a custom class: offering skus by their name and keeping only those in stock
changeSku (OrderDetail d)  {
    INPUT s = sku(d) CHANGE LIST name(s) WHERE inStock(s);
}

// string input with suggestions: the distinct values of the property over its own parameter are offered
changeCustomerFromList (Order o)  {
    INPUT s = customer(o) CHANGE LIST customer(Order oo);
}
```

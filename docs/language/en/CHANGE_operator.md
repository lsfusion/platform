---
slug: "/CHANGE_operator"
title: 'CHANGE operator'
---

The `CHANGE` operator creates an [action](../paradigm/Actions.md) that [changes properties](../paradigm/Property_change_CHANGE.md).

### Syntax

```
[CHANGE] propertyId(expr1, ..., exprN) <- valueExpr [WHERE whereExpr]
```

### Description

The `CHANGE` operator creates an action that writes the value of `valueExpr` into the property at the arguments `expr1, ..., exprN` for every set of arguments where `whereExpr` is not `NULL`. The argument list may introduce new local parameters. Such parameters correspond to objects being iterated and are not parameters of the created action.

### Parameters

- `propertyId`

    [ID](IDs.md#propertyid) of the property whose value is changed. The property must be [mutable](../paradigm/Property_change_CHANGE.md#changeable). Otherwise the platform reports an error when the module is loaded.

- `expr1, ..., exprN`

    A list of [expressions](Expression.md) or [typed parameters](IDs.md#paramid) defining arguments of the property being changed. When using typed parameters, you can both reference already declared parameters and declare new local parameters. When using expressions, new local parameters cannot be added. A new parameter is declared in this list as a separate argument (`discount(Customer c) <- 15`), while an argument expression can use only parameters declared already — parameters of the action or of an enclosing operator, or typed parameters declared to the left in the same list (`discount(customer(o)) <- 15`): writing into a computed key such as `byId(LONG(Item i)) <- ...` is rejected when the module is loaded, and such a parameter is introduced outside — for example, by the [`FOR` operator](FOR_operator.md) (see the `fillInById[]` example). The number of items in this list must equal the number of parameters of the property being changed.

- `valueExpr`

    Expression whose value is written into the property.

- `whereExpr`

    Expression whose value is the condition under which the value is written. If not specified, it is considered equal to `TRUE`. The `WHERE` keyword belongs to the nearest preceding operator with a `WHERE` block of its own: when `valueExpr` ends with a [`GROUP`](GROUP_operator.md) operator written without parentheses and without a `WHERE` block of its own, the condition is read as the `WHERE` block of that operator and the assignment is left without a condition — for `SUM`, `MAX`, `MIN`, `EQUAL`, which have no such block, the module fails to load, and for `AGGR`, `NAGGR`, `CONCAT`, `LAST` the condition silently filters the aggregated object collections instead. To make it the condition of the assignment, enclose `valueExpr` in parentheses: `count(x) <- (GROUP SUM 1 IF f(Y y, x)) WHERE active(x)`.

### Examples

```lsf
// set a 15 percent discount for all customers who have an order amount over 100
CLASS Customer;
discount = DATA NUMERIC[5,2] (Customer);
totalOrders = DATA NUMERIC[14,2] (Customer);
setDiscount()  {
    discount(Customer c) <- 15 WHERE totalOrders(c) > 100;
}

CLASS Item;
discount = DATA NUMERIC[5,2] (Customer, Item);
in = DATA BOOLEAN (Item);
// change the discount for selected products for a customer
setDiscount (Customer c)  {
    discount(c, Item i) <- 15 WHERE in(i);
}

// copy property g to property f
f = DATA INTEGER (INTEGER);
g = DATA INTEGER (INTEGER);
copyFG()  {
    f(a) <- g(a);
}

// an argument expression over the action's parameter: the discount for the order's customer
CLASS Order;
customer = DATA Customer (Order);
setOrderDiscount (Order o)  {
    discount(customer(o)) <- 15;
}

// the key is an expression over a new parameter: it cannot be declared in the argument list, so i is introduced by the FOR operator
inById = DATA LOCAL BOOLEAN (LONG);
fillInById()  {
    FOR in(Item i) DO inById(LONG(i)) <- TRUE;
}

// every block of the value expression, BY included, is written before WHERE: the WHERE condition ends the expression
CLASS Task;
category = DATA INTEGER (Task);
priority = DATA INTEGER (Task);
rowNum = DATA LOCAL INTEGER (Task);
numberTasks()  {
    rowNum(Task t) <- PARTITION SUM 1 ORDER priority(t), t BY category(t) WHERE priority(t);
}
```

---
slug: "/Property_change_CHANGE"
title: 'Property change (CHANGE)'
---

The *property change* operator creates an [action](Actions.md) that writes the value of an expression (*source*) into a property (*destination*) for every set of arguments where a third expression (*condition*) is not `NULL`. The condition may be omitted, in which case it is considered to always hold.

The source and the condition share the same arguments as the destination property. If the source evaluates to `NULL` for a set of arguments matched by the condition, `NULL` is written for that set, which erases the previously stored value.

The change is performed as one [set operation](Set_operations.md): the source and the condition are computed for all argument sets at once, over the values before the write, after which the write happens — the value written for one argument set does not affect the values computed for the others.

A part of the source that does not depend on the arguments — a constant, a property without parameters, an argument of the action performing the change — can be computed by a query of its own before the argument sets are selected, so an empty selection does not guarantee that a computation failing on such a value (for example, a date read from a text that is not a date) is skipped. Moving the condition into the source does not guarantee that either. The source is computed only for the selected argument sets when the change is made row by row in a [loop](Loop_FOR.md) that is not merged into a set operation. Alternatively, an outer [branch](Branching_CASE_IF_MULTI.md) can guard the change with a condition that explicitly checks that at least one matching argument set exists.

### Changeable properties {#changeable}

The destination property must be a *mutable* property: an attempt to change any other one is an error, reported when the module is loaded. Mutable properties are:

-   [data properties](Data_properties_DATA.md), including local data properties;
-   properties created by the [selection operator](Selection_CASE_IF_MULTI_OVERRIDE_EXCLUSIVE.md) with at least one mutable result — the write is distributed over the conditions in the order they are listed: each result property receives the part of the write for which its condition holds, and the untaken remainder passes to the following conditions. For the [polymorphic form](Selection_CASE_IF_MULTI_OVERRIDE_EXCLUSIVE.md#poly) in which the condition is the result property itself, the condition of the write is the result's ability to accept the write as a mutable property, not its current value: a non-mutable result (for example, a constant) accepts nothing. So for a selection property with a mutable result and a constant as the default value, the write goes to the mutable result even while the current value comes from the constant;
-   [abstract properties](Property_extension.md), whether they have implementations or not, as these are not known yet when a module is loaded (a script run later needs at least one mutable implementation) — the write is distributed over the implementations by the same rules as for the corresponding selection operator: in the explicit conditional form by the conditions of the implementations, in the signature-based polymorphic form by the classes of their parameters. In these two forms the part of the write that falls to a non-mutable implementation (for example, a constant) is lost — nothing changes and no error is reported. In the value-based form the write is distributed by the implementations' ability to accept it, as described above;
-   [composition](Composition_JOIN.md) of a mutable property whose arguments are only its own parameters, each used exactly once — a renaming or reordering of parameters (`h(a, b) = f(b, a)`): the write goes into the main property at the rearranged arguments. A composition through another property (`nameCustomer(o) = name(customer(o))`) is not mutable for this operator. On a form such a property is nevertheless editable — the write goes into the link: see the [interactive view](Interactive_view.md).

:::info
In addition to the above, mutable properties are also properties created using the [logical operators](Logical_operators_AND_OR_NOT_XOR.md) of disjunction and exclusive disjunction and the equality [comparison](Comparison_operators_=_etc.md) (`number(i) = 1`), if at least one of their operands is mutable, and of conjunction, if its first operand is. A write into a conjunction `a(i) AND b(i)` is a write into `a(i)` where `b(i)` holds, as in the [single form](Selection_CASE_IF_MULTI_OVERRIDE_EXCLUSIVE.md#single) of the selection operator `a(i) IF b(i)`: the condition itself is not changed, so `TRUE IF ready(i)` is not mutable. An operand of a logical operator whose class is not `BOOLEAN` is such a condition too: in `number(i) OR ready(i)` only `ready(i)` is changed. A negation, an [extremum](Extremum_MAX_MIN.md), an arithmetic expression, a [grouping](Grouping_GROUP.md) and a selection of constants are not mutable.
:::

### Language

To declare an action that implements property change, use the [`CHANGE` operator](../language/CHANGE_operator.md).

### Examples

```lsf
// set a 15 percent discount for all customers who have an order amount over 100
CLASS Customer;
discount = DATA NUMERIC[5,2] (Customer);
totalOrders = DATA NUMERIC[14,2] (Customer);
setDiscount  {
    discount(Customer c) <- 15 WHERE totalOrders(c) > 100;
}

discount = DATA NUMERIC[5,2] (Customer, Item);
in = DATA BOOLEAN (Item);
// change the discount for selected products for a customer
setDiscount (Customer c)  {
    discount(c, Item i) <- 15 WHERE in(i);
}

// copy property g to property f
f = DATA INTEGER (INTEGER);
g = DATA INTEGER (INTEGER);
copyFG  {
    f(a) <- g(a);
}
```

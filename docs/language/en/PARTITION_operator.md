---
slug: "/PARTITION_operator"
title: 'PARTITION operator'
---

The `PARTITION` operator creates a [property](../paradigm/Properties.md) that implements [partition/order](../paradigm/Partitioning_sorting_PARTITION_..._ORDER.md) or [simple distribution](../paradigm/Distribution_UNGROUP.md).

### Syntax

```
PARTITION 
type [expr1, ..., exprN]
[ORDER [DESC] orderExpr1, ..., orderExprK]
[TOP topExpr] [OFFSET offsetExpr]
[BY groupExpr1, ..., groupExprM]
```

Where `type` is defined as:

```
SUM
PREV
LAST
UNGROUP propertyId distributionType
CUSTOM [NULL] [className] aggrFunc
```

And `distributionType` is defined as:

```
PROPORTION [STRICT] ROUND(digits)
LIMIT [STRICT]
```

### Description

The `PARTITION` operator creates a property that, for each object collection, either computes an [aggregate function](../paradigm/Set_operations.md#func) over the partition window (`SUM`, `PREV`, `LAST`, `CUSTOM`) or distributes a value among the object collections of the group (`UNGROUP`).

The window of a group consists of the object collections for which all main expressions and all group expressions are non-`NULL`. The window does not depend on where the property is used: the `WHERE` of an assignment of its value or a filter on a form selects among the computed values, and the collections outside that condition still take part in the window. A collection whose main expression is `NULL` neither receives a value nor takes a position in the order. With an order unique within the group, `PARTITION SUM 1 IF cond ORDER x` numbers the collections where `cond` holds consecutively from 1.

The `BY` block describes the groups into which object collections are split. If the `BY` block is not specified, all object collections are considered to belong to the same group. A parameter of the created property does not split the groups by itself: only the values of the `BY` expressions do, so object collections that differ only in a parameter absent from `BY` fall into one window. The same applies to a parameter of the upper context used in a main or order expression — for example, a parameter of the action or of the loop in which the operator is used: it becomes a parameter of the created property, so its fixed outer value selects among the computed values instead of restricting the window. To split the groups by its value, the parameter is specified in `BY`. A parameter of the upper context used in a main, group or order expression also needs a [source to iterate over](../paradigm/Set_operations.md#correct) inside the operator, since the operator iterates over it as a parameter of the created property: a fixed outer value is not such a source. If the parameter itself is one of the `BY` expressions and has a fixed outer value, the operator uses that value without iterating over the parameter and computes only the groups with that value. Where a `WHERE` condition follows the expression — in the [`CHANGE`](CHANGE_operator.md) and [`EXPORT`](EXPORT_operator.md) operators — the `BY` block, like the other blocks of the operator, is written before `WHERE`.

The `ORDER` block defines the order in which the aggregate function will be calculated or the distribution will take place; `UNGROUP ... PROPORTION` without `STRICT` does not use it. If this function is [non-commutative](../paradigm/Set_operations.md), the specified order must be uniquely determined. If the expressions defining the order use a parameter (including one of the upper context) that the main and group expressions do not use, the condition of non-`NULL`ness of all the expressions defining the order is automatically added when calculating the resulting value. A main or group expression that is a parameter itself does not count as using it.

The `TOP` and `OFFSET` blocks restrict the subset of records selected inside each partition: first `OFFSET` skips the leading records, then the next `TOP` records are taken in the specified order. Either block may be specified independently.

### Parameters

- `type`

    Type of operation. Can be one of: `SUM`, `PREV`, `LAST`, `UNGROUP`, `CUSTOM`.

- `propertyId`

    [ID](IDs.md#propertyid) of the distributed property. The value of this property must be numeric, and the number of parameters must be equal to the number of groups in the `BY` block. Objects identifying a group are passed to this property as input.

- `distributionType`

    Distribution strategy. One of:

    - `PROPORTION` — proportional distribution: the value of `propertyId` is split among the object collections of the group in proportion to the main expression and rounded to `digits` decimal places.
    - `LIMIT` — limit-based distribution: the value of `propertyId` is assigned to the first (in the `ORDER`) object collection up to the limit given by the main expression. The remainder is then assigned to the next collection, and so on. The limits are given in the same units as the distributed value.

- `STRICT`

    The value of `propertyId` must be split exactly (without remainder) across the object collections of the group. If a remainder remains (which may be negative for `PROPORTION`), it is added to the first object collection in the `ORDER` for `PROPORTION` and to the last object collection in the `ORDER` for `LIMIT`.

- `digits`

    [Integer literal](Literals.md#intliteral) specifying the number of decimal places used by `PROPORTION` rounding.

- `NULL`

    Specifies that the aggregate may return `NULL` even when all parameter values are non-`NULL`.

- `className`

    Name of the [built-in class](../paradigm/Built-in_classes.md) of the value returned by `CUSTOM`. If omitted, the result class is inferred from the first main expression (or from the first `ORDER` expression when the main expression list is empty).

- `aggrFunc`

    [String literal](Literals.md#strliteral) containing the name of a user-defined or DBMS built-in aggregate function.

- `expr1, ..., exprN`

    Main expressions. For `SUM`, `PREV`, `LAST`, and `UNGROUP` the list contains exactly one expression: for `SUM` it is summed cumulatively over the partition window; for `PREV` and `LAST` it is taken from the previous-row and current-row respectively (`NULL` for the first row in the case of `PREV`); for `UNGROUP` it defines the proportion (with `PROPORTION`) or the limit (with `LIMIT`). With `UNGROUP`, an object collection whose value of this expression is `NULL` is excluded from the distribution — the created property returns `NULL` for it — unlike a collection with the value `0`, which participates in the distribution. The `STRICT` remainder is likewise assigned only among the participating collections. If every collection must participate, convert the possible `NULL` of this expression to `0` (for example, with the [`OVERRIDE` operator](OVERRIDE_operator.md)). For `CUSTOM`, the list contains the operands passed to `aggrFunc`; it may be empty, but then the `ORDER` block is mandatory.

- `groupExpr1, ..., groupExprM`

    List of group expressions.

- `DESC`

    Keyword. Specifies a reverse iteration order for object collections: the direction is reversed for every order expression of the list.

- `orderExpr1, ..., orderExprK`

    A list of expressions that define the order in which object collections will be iterated. To determine the order, first the value of the first expression is used; then, if equal, the value of the second is used, etc.

- `TOP topExpr`

    Within each partition, only the first `n` records in the partition order will participate in the calculation, where `n` is the value of the expression `topExpr`.

- `OFFSET offsetExpr`

    Within each partition, the first `m` records in the partition order will be skipped, where `m` is the value of the expression `offsetExpr`.

### Examples

```lsf
// determines the place of the team in the conference
CLASS Conference;
CLASS Team;
conference = DATA Conference (Team);
points = DATA INTEGER (Team);
gamesWon = DATA INTEGER (Team);
place 'Place' (Team team) = PARTITION SUM 1 ORDER DESC points(team), gamesWon(team) BY conference(team);

// building ordinal indexes of objects in the database in ascending order of their internal IDs (i.e., in the order of creation)
index 'Number' (Object o) = PARTITION SUM 1 IF o IS Object ORDER o;

// finds the team next in the conference standings
prevTeam (Team team) = PARTITION PREV team ORDER place(team), team BY conference(team);

// proportional distribution example
CLASS Order;
transportSum 'Freight costs' = DATA NUMERIC[10,2] (Order);

CLASS OrderDetail;
order = DATA Order (OrderDetail) NONULL DELETE;
sum = DATA NUMERIC[14,2] (OrderDetail);

// with transportSum equal to 100 and three lines with sum 1, 1, 1 the lines get 33.34, 33.33 and 33.33
transportSum 'Freight costs by line' (OrderDetail d) = PARTITION UNGROUP transportSum
                                    PROPORTION STRICT ROUND(2) sum(d)
                                    ORDER d
                                    BY order(d);

// example of distribution with limits
// with discountSum equal to 60 and lines with sum 100 and 300 the first line in the ORDER gets 60, the second — NULL;
// with discountSum equal to 500 the lines get 100 and 400 (300 up to the limit plus the remainder of 100 due to STRICT)
discountSum 'Discount' = DATA NUMERIC[10,2] (Order);
discountSum 'Discount by line' (OrderDetail d) =
    PARTITION UNGROUP discountSum
                LIMIT STRICT sum(d)
                ORDER sum(d), d
                BY order(d);
;

// numbering the lines of the order passed to the action: the parameter o is specified in BY.
// Without it the numbering would run across the lines of all orders
lineIndex = DATA LOCAL INTEGER (OrderDetail);
numberLines (Order o) {
    lineIndex(OrderDetail d) <- PARTITION SUM 1 IF order(d) = o ORDER d BY o WHERE order(d) = o;
}

// numbering the orders placed on or before the date passed to the action: the parameter dt is specified in BY,
// so only the group of its value is computed. Without BY dt the action would fail with the 'Set operation is incorrect' error:
// the comparison date(o) <= dt is not a source to iterate over for dt
date = DATA DATE (Order);
orderIndex = DATA LOCAL INTEGER (Order);
numberOrders (DATE dt) {
    orderIndex(Order o) <- PARTITION SUM 1 IF date(o) <= dt ORDER date(o), o BY dt;
}
```

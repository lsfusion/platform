---
slug: "/Comparison_operators_=_etc"
title: 'Comparison operators (=, >, <, ...)'
---

*Comparison operators* create [properties](Properties.md) which return the result of the comparison operation. The values of the created properties belong to the [built-in class](Built-in_classes.md) `BOOLEAN`.

The platform currently supports the following comparison operators:

| Operator    | Name                      | Description                                                                           |Example            |Result|
|-------------|---------------------------|---------------------------------------------------------------------------------------|-------------------|------|
| `=` or `==` | Equality                  | Takes two operands and returns `TRUE` if the operands are equal                       |`5 = 5` or `5 == 5`|`TRUE`|
| `!=`        | Inequality                | Accepts two operands and returns `TRUE` if the operands are not equal                 |`3 != 5`           |`TRUE`|
| `>`, `<`    | Strict comparison         | Accepts two operands and returns `TRUE` if the strict comparison condition is met     |`3 > 5`            |`NULL`|
| `>=`, `<=`  | Non-strict comparison     | Accepts two operands and returns `TRUE` if the non-strict comparison condition is met |`4 <= 5`           |`TRUE`|
| `LIKE`      | Comparison with a pattern | Accepts two operands: a string and a pattern. Returns `TRUE` if the string matches the pattern |`'abc' LIKE 'a%'`|`TRUE`|
| `MATCH`     | Full-text search          | Takes a string or `TSVECTOR` on the left and a string or `TSQUERY` on the right. For string operands it performs full-text search and an additional substring inclusion check, while prepared `TSVECTOR` / `TSQUERY` values are used directly |`'abc def' MATCH 'abc'`|`TRUE`|

A comparison result is always either `TRUE` or `NULL`, never `FALSE`: when the comparison condition does not hold, the result is `NULL`. If one of the operands is `NULL`, all operators will return `NULL` as a result. This includes the `NULL` literal itself: `a = NULL` and `a != NULL` are `NULL` for any `a`, so such a comparison can never serve as a condition. The server reports a warning for it when the module is loaded. Whether a value is `NULL` is checked by using the value itself as the condition (`IF a THEN ...`, `NOT a`).

For equality and ordering comparisons, the two operands must belong to compatible classes — built-in classes of the same family, or user classes related by inheritance.

For a comparison with a pattern, both operands must belong to [string classes](Built-in_classes.md), and values of other classes must be converted to a string first. The class of the string determines whether the comparison is case-sensitive, while the class of the pattern does not affect it.

Values of the `JSON` class are compared as JSON documents, in the [normalized form](Built-in_classes.md) in which they are stored: two values with the same keys and values are equal whatever the order of their keys and the formatting of their text, so `JSON(r'{"a":1,"b":2}') = JSON(r'{"b": 2, "a": 1}')` is `TRUE`. Values of the `JSONTEXT` class are stored and compared as text.

### Language

Description of common [comparison operators](../language/Comparison_operators.md).  
To create a property that compares a string with a pattern, use the [`LIKE` operator](../language/LIKE_operator.md). For full-text search, use the [`MATCH` operator](../language/MATCH_operator.md).

### Examples

```lsf
equalBarcodes = barcode(a) = barcode(b);
outOfIntervalValue1(value, left, right) = value < left OR value > right;
outOfIntervalValue2(value, left, right) = NOT (value >= left AND value <= right);
isPhoneNumber(value) = value LIKE '(___) ___-____';
```

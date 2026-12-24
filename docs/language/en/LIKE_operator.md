---
slug: "/LIKE_operator"
title: 'LIKE operator'
---

The `LIKE` operator creates a [property](../paradigm/Properties.md) that implements [string comparison with a pattern](../paradigm/Comparison_operators_=_etc.md). For full-text search, use the separate [`MATCH` operator](MATCH_operator.md).

### Syntax

```
searchExpr LIKE compareExpr
```

### Description

The `LIKE` operator creates a property that returns `TRUE` if the specified string matches the given pattern, following the [comparison-operator](../paradigm/Comparison_operators_=_etc.md) result rule (`TRUE` or `NULL`, never `FALSE`). The pattern can include the following wildcard characters:

- `%` (percent sign) - replaces any number of characters, including zero characters. This wildcard is used when the exact content or number of characters in a part of the string is unknown.
- `_` (underscore) - replaces exactly one character. It is used when the exact location of a single character is required, but the character itself can be anything.

To include the `%`, `_` or `\` characters in the pattern as regular characters, they must be escaped using the backslash `\` character. Remember, when specifying the pattern using a [string literal](Literals.md), to represent the backslash itself, it needs to be doubled: `\\`. For example, in a plain literal an escaped `%` is written as `\\%`, and an escaped `\` as `\\\\`. To include a whole string in the pattern as regular text, it can be escaped using the `escapeLIKEValue[TEXT]` property of the system module [`Utils`](../paradigm/System_Utils.md#strings).

How the string is compared with the pattern depends on the [class](../paradigm/Built-in_classes.md) of `searchExpr`:

| Class of `searchExpr` | Comparison |
|-----------------------|------------|
| `STRING`, `STRING[n]`, `BPSTRING` | case-sensitive |
| `ISTRING`, `ISTRING[n]`, `BPISTRING`, `TEXT`, `RICHTEXT`, `HTMLTEXT` | case-insensitive |
| `BPSTRING[n]` | case-sensitive, the value is compared together with the spaces that pad it to `n` characters |
| `BPISTRING[n]` | case-insensitive, the value is compared together with the spaces that pad it to `n` characters |

The class of `compareExpr` does not affect the comparison. If `searchExpr` is a parameter, the class of the value passed to it is used, not the class specified for the parameter.

To compare a string in a different way, convert it to another class: `ISTRING(code(o)) LIKE 'ab%'` is case-insensitive even if `code` is a `STRING`, and `STRING(name(o)) LIKE 'Ab%'` is case-sensitive even if `name` is an `ISTRING`. Conversion to `STRING` or `ISTRING` also removes the spaces that pad a value of `BPSTRING[n]` or `BPISTRING[n]`, so `STRING(code(o)) LIKE '%5'` finds the values that end with `5` whatever their length is.

If `searchExpr` is the result of another property, the class of this result matters. For example, `left[TEXT, INTEGER]` of the `Utils` module returns `TEXT`, so `left(code(o), 3) LIKE 'ab%'` is case-insensitive even if `code` is a `STRING`.

Both operands must be strings, so an operand of another class, such as a number or a date, must first be converted to a string: `STRING(number(o)) LIKE '12%'`, `code(o) LIKE STRING(number(o)) + '%'`.

A condition with this operator can use an [index](../paradigm/Indexes.md) of the `LIKE` type on the property in `searchExpr`.

### Parameters

- `searchExpr`

    [Expression](Expression.md) whose value determines the string being compared.

    The value of the expression must belong to one of the [string classes](../paradigm/Built-in_classes.md).

- `compareExpr`

    Expression whose value determines the pattern.

    The value of the expression must belong to one of the string classes.

### Examples

```lsf
isReportDocument(Document doc) = name(doc) LIKE '%report%'; // checks if the name contains the word 'report'
isPhoneNumber(STRING str) = str LIKE '(___) ___-____'; // checks if the phone number matches the format

hasPrefix(STRING str, STRING prefix) = str LIKE prefix + '%'; // checks the beginning of the string
hasSuffix(STRING str, STRING suffix) = str LIKE '%' + suffix; // checks the end of the string
contains(STRING content, STRING str) = content LIKE '%' + str + '%'; // checks if the string contains the substring
containsNew(STRING content, STRING str) = content LIKE '%${str}%'; // same as above, but with string interpolation
containsIgnoreCase(STRING content, STRING str) = ISTRING(content) LIKE '%' + str + '%'; // same as above, but case-insensitive for a string of any class

escapingExample(STRING str) = str LIKE '__\\%'; // Escaping example. Checks for any two characters followed by a percent sign.
containsLiteral(STRING content, STRING str) = content LIKE '%' + escapeLIKEValue(str) + '%'; // checks if the string contains the substring, in which %, _ and \ are regular characters
```

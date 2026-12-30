---
slug: "/JSON_operator"
title: 'JSON operator'
---

The `JSON` and `JSONTEXT` operators create a [property](../paradigm/Properties.md) that builds JSON from a list of [specified properties](../paradigm/Data_export_EXPORT.md) or, in the general case, from a [form](../paradigm/In_a_structured_view_EXPORT_IMPORT.md).

### Syntax

The operator has two forms, both starting with the `jsonKeyword` choice. The form that builds JSON from a list of properties:

```
jsonKeyword FROM [columnId1 =] propertyExpr1, ..., [columnIdN =] propertyExprN
  [WHERE whereExpr]
  [ORDER orderExpr1 [DESC], ..., orderExprL [DESC]]
  [TOP topExpr] [OFFSET offsetExpr]
```

The form that builds JSON from a form:

```
jsonKeyword ( formName [OBJECTS objName1 = expr1, ..., objNameK = exprK]
  [FILTERS filterExpr1, ..., filterExprP]
  [TOP topSelect] [OFFSET offsetSelect] )
```

Where `jsonKeyword` is defined as:

```
JSON
JSONTEXT
```

And `topSelect` and `offsetSelect` are each defined either as a single expression or as a per-group-object map:

```
topExpr
topGroupId1 = topPropertyExpr1, ..., topGroupIdT = topPropertyExprT
```

```
offsetExpr
offsetGroupId1 = offsetPropertyExpr1, ..., offsetGroupIdF = offsetPropertyExprF
```

### Description

The `JSON` and `JSONTEXT` operators create a property that builds JSON either from a list of properties (the `FROM` form) or from a form. The result is produced [in a structured view](../paradigm/In_a_structured_view_EXPORT_IMPORT.md): building JSON from a list of properties is a special case of building JSON from a form, so the meaning of column names, the object group hierarchy, and the resulting structure follow the [form export](../paradigm/Structured_view.md) behavior. Unlike the [`EXPORT` operator](EXPORT_operator.md), which is an action that writes the result to a file, this operator is an expression: it returns the built JSON as the property value.

The difference between the two keywords is the class of the returned value. `JSON` returns a value of the `JSON` class (a file holding the JSON document), while `JSONTEXT` returns a value of the `JSONTEXT` class (the JSON document as text).

A property value of the `JSON` or `JSONTEXT` class (for example, one built by another property with this operator) is embedded into the resulting JSON as JSON rather than as a string: it can be a nested object or array, or a single string, number, logical value, or `null`; every `null` inside it is kept. This allows assembling a document with nested structures from separate JSON properties. The `FROM` form can also be written directly as a column of another `FROM` form or of `EXPORT ... FROM`. A column or a `WHERE`, `ORDER`, `TOP` or `OFFSET` block of the enclosing operator written after such a nested form goes to the innermost operator whose syntax still has a place for it at that point, even if that operator then rejects it. A column continues the list of columns or the `ORDER` list the nested form ends with, and the nested form takes a block if its syntax still allows it, but an operator its last column ends with, such as an inline `GROUP`, takes them first when it can. Parentheses around the nested form leave them to the enclosing operator.

A value of a string class is written to JSON as a string even if its text is itself JSON: such strings are [embedded](../paradigm/Structured_view.md#innerjson) only by an export to a file with the `EXPORT` operator. So the `:escapeInnerJSON` postfix is not needed here: in a column ID or an export name it is not recognized and stays part of the key. To embed a ready-made JSON text as an object or array, it is [converted](Type_conversion_operator.md) to the `JSON` or `JSONTEXT` class.

Empty arrays and objects do not get into the result: an object group for which no object collection is found is skipped together with its key, just like a `NULL` value. If no value is left in the JSON (there is no object collection, or all values are `NULL`), the property value is `NULL` rather than an empty array or object. A `NULL` that the [`SHOWIF` or `EXTNULL`](Properties_and_actions_block.md#options) option of a form property writes as `null` is a value here.

Date and time class values are written to JSON as strings, by default in ISO 8601 formats (for example, `2026-08-17`, `2026-08-17T12:34:56`, and `ZDATETIME` values — the instant in UTC with the `Z` suffix). This behavior is defined by the `useISOTimeFormatsInIntegration` [working parameter](../paradigm/Working_parameters.md): when it is off, the formats of the current locale are used.

When building JSON from a form, the `OBJECTS` block fixes form objects to given values: each such object is constrained to equal [the value passed](../paradigm/Open_form.md#params) and [does not participate](../paradigm/Structured_view.md#objects) in building the object group hierarchy. The `FILTERS` block adds further filter conditions to the form before the build.

### Parameters

- `jsonKeyword`

    The keyword choice selecting the class of the result. `JSON` builds a value of the `JSON` class (a file), `JSONTEXT` builds a value of the `JSONTEXT` class (text).

- `propertyExpr1, ..., propertyExprN`

    A non-empty list of [expressions](Expression.md) from whose values the JSON is built. Each expression corresponds to a column of the result.

- `columnId1, ..., columnIdN`

    A list of column IDs in the resulting JSON into which data from the corresponding property will be written. Each list element is either [a simple ID](IDs.md#id) or a [string literal](Literals.md#strliteral). If no ID is specified, the ID is the name of the property or action if the expression is a named one all of whose arguments are parameters, `obj<parameter number>` if it is a parameter (the parameters used in the columns, `WHERE` and `ORDER` are numbered from 1, those of the context first), otherwise `expr<column number>` (numbered from 1 too). The only column gets the ID `value` instead of `obj<parameter number>` or `expr<column number>`.

- `whereExpr`

    An [expression](Expression.md) whose value is the condition of the build. If not specified, it is considered equal to the [disjunction](../paradigm/Logical_operators_AND_OR_NOT_XOR.md) of all the listed properties (that is, at least one of the properties must be non-`NULL`).

- `orderExpr1, ..., orderExprL`

    A list of [expressions](Expression.md) by which the built data is sorted. The expressions are arbitrary: they do not have to be present in the list `propertyExpr1, ..., propertyExprN`. A sort expression is added to the internal query as a hidden column and does not appear in the resulting JSON. An expression that is a single [simple ID](IDs.md#id), and not the name of an already declared parameter, refers to the column explicitly given this ID: `JSON FROM n = number(Order o) ORDER n`. In `whereExpr` and inside a larger expression column IDs are not recognized.

- `DESC`

    Keyword. Specifies the reverse sort order for the preceding expression. By default, ascending sort is used.

- `formName`

    The name of the form from which the JSON is built. [Composite ID](IDs.md#cid).

- `objName1 ... objNameK`

    Names of form objects for which fixed values are specified. [Simple IDs](IDs.md#id).

- `expr1 ... exprK`

    [Expressions](Expression.md) whose values determine the fixed values for the form objects.

- `filterExpr1, ..., filterExprP`

    A list of [expressions](Expression.md) used as extra filters added to the form before the build. Each expression has to use at least one object of the form. If a parameter of the calling context has the same name as an object of the form, the name means the parameter.

- `topExpr`

    [Expression](Expression.md) whose value limits the build to its first records.

- `topGroupId1 ... topGroupIdT`

    Form object group [simple IDs](IDs.md#id) for which the limit is set per group object instead of for the whole build.

- `topPropertyExpr1 ... topPropertyExprT`

    Expressions whose values limit the records of the corresponding group objects.

- `offsetExpr`

    Expression whose value skips that many leading records of the build.

- `offsetGroupId1 ... offsetGroupIdF`

    Form object group simple IDs for which the offset is set per group object instead of for the whole build.

- `offsetPropertyExpr1 ... offsetPropertyExprF`

    Expressions whose values set the offset of the corresponding group objects.

### Examples

```lsf
// builds JSON from a list of properties
MESSAGE JSON FROM code = '1', message = 'OK';
```

```lsf
// the itemsJson property value is embedded into the result as a nested array:
// {"count":3,"items":[{"id":1,"name":"Item 1"},{"id":2,"name":"Item 2"},{"id":3,"name":"Item 3"}]}
itemsJson () = JSON FROM id = i, name = 'Item ' + i WHERE iterate(i, 1, 3) ORDER i;
MESSAGE JSON FROM count = 3, items = itemsJson();
```

```lsf
// a string value stays a string, while a JSON class value is embedded as an array:
// {"text":"[1,2]","list":[1,2]}
MESSAGE JSONTEXT FROM text = '[1,2]', list = JSON('[1,2]');
```

```lsf
// the nested FROM form is enclosed in parentheses because another column follows it:
// {"lead":{"name":"A","phone":"1"},"offer":"X"}
// without them offer would become a column of lead: {"lead":{"name":"A","phone":"1","offer":"X"}}
MESSAGE JSONTEXT FROM lead = (JSONTEXT FROM name = 'A', phone = '1'), offer = 'X';
```

```lsf
FORM testF
      OBJECTS j = INTEGER
      PROPERTIES ab = '34'
      OBJECTS i = INTEGER
      PROPERTIES name = 'Name ' + (i AS INTEGER)
;

run() {
    // builds JSON from a form, fixing object j and adding a filter on object i
    MESSAGE JSON (testF OBJECTS j = 4 FILTERS mod(i, 2) = 0);
}
```

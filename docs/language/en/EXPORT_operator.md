---
slug: "/EXPORT_operator"
title: 'EXPORT operator'
---

The `EXPORT` operator: creates an [action](../paradigm/Actions.md) that exports [specified properties](../paradigm/Data_export_EXPORT.md) to a file, or, in common case, that [opens a form](../paradigm/In_a_structured_view_EXPORT_IMPORT.md) in a structured view. 

## Syntax

```
EXPORT [exportFormat] FROM [columnId1 =] propertyExpr1, ..., [columnIdN = ] propertyExprN 
  [WHERE whereExpr] [ORDER orderExpr1 [DESC], ..., orderExprL [DESC]]
  [TOP topExpr] [OFFSET offsetExpr] [TO propertyId]
EXPORT formName [OBJECTS objName1 = expr1, ..., objNameK = exprK]
  [FILTERS filterExpr1, ..., filterExprP]
  [exportFormat] 
  [TOP topSelect]
  [OFFSET offsetSelect]
  [TO exportTo]
```

Where `topSelect` and `offsetSelect` are defined either as a single expression or as a mapping by object groups:

```
topExpr
topGroupId1 = topPropertyExpr1, ..., topGroupIdT = topPropertyExprT
```

```
offsetExpr
offsetGroupId1 = offsetPropertyExpr1, ..., offsetGroupIdF = offsetPropertyExprF
```

And `exportTo` — either as a single destination property or as a mapping by object groups:

```
propertyId
groupId1 = propertyId1, ..., groupIdM = propertyIdM
```

`exportFormat` can be specified by one of the following options:

```
JSON [CHARSET charsetExpr]
XML [HEADER | NOHEADER] [ROOT rootExpr] [TAG tagExpr] [ATTR] [CHARSET charsetExpr]
CSV [separatorExpr] [HEADER | NOHEADER] [ESCAPE | NOESCAPE] [CHARSET charsetExpr]
XLS [SHEET sheetExpr] [HEADER | NOHEADER]
XLSX [SHEET sheetExpr] [HEADER | NOHEADER]
DBF [CHARSET charsetExpr]
TABLE
```

## Description

The `EXPORT` operator creates an action that exports data from the specified properties or form to a file. The following file formats are supported: **XML**, **JSON**, **CSV**, **XLS**, **XLSX**, **DBF**, **TABLE**. 

If no export file format is specified, it is considered to be `JSON`.

If the property to which the data is exported is of class `FILE`, then the extension of the resulting file is determined depending on the format as follows:

|Format|Extension|
|---------|-----|
|**JSON** |json |
|**XML**  |xml  |
|**CSV**  |csv  |
|**XLS**  |xls  |
|**XLSX** |xlsx |
|**DBF**  |dbf  |
|**TABLE**|table|

When exporting a form in an `OBJECTS` block, it is possible to add extra filters to check for the equality of the objects on the form with [the values passed](../paradigm/Open_form.md#params). These objects [will not participate](../paradigm/Structured_view.md#objects) in building the object group hierarchy.

When a form is exported to a hierarchical format (**JSON**, **XML**), a single file is generated and written to the `propertyId` property. For flat formats (**CSV**, **XLS**, **XLSX**, **DBF**, **TABLE**) each object group is exported to its own file, so the destinations are specified as a list per object group (`groupId = propertyId`) — not necessarily for all groups: groups not listed are not exported. A form cannot be exported to a single file in a flat format.

Date and time class values in text formats (**JSON**, **XML**, **CSV**) are written as strings, by default in ISO 8601 formats (for example, `2026-08-17`, `2026-08-17T12:34:56`, and `ZDATETIME` values — the instant in UTC with the `Z` suffix). This behavior is defined by the `useISOTimeFormatsInIntegration` [working parameter](../paradigm/Working_parameters.md): when it is off, the formats of the current locale are used. In the **XLS** and **XLSX** formats such values are written as typed date/time values, not as strings. In the **DBF** format, `DATE` and `DATETIME` values are written to a date field (the time part of `DATETIME` is lost), while `TIME` is written as an `HH:mm:ss` string.

When exporting to **JSON**, a value of the `JSON` or `JSONTEXT` class is [embedded](../paradigm/Structured_view.md#innerjson) into the result as JSON rather than as a string. A string value that starts and ends with a square or curly bracket is embedded too, as a nested object or array, if it can be parsed as JSON. When exporting to **XML**, a string value that contains XML tags and is written to a tag, not to an attribute, is [embedded](../paradigm/Structured_view.md#innerxml) into the result as nested tags rather than as text, if it can be parsed as XML.

## Parameters

### Source of export

- `formName`

    The name of the form from which you want to export data. [Composite ID](IDs.md#cid).

- `objName1 ... objNameK`

    Names of form objects for which filtered (fixed) values are specified. [Simple IDs](IDs.md#id).

- `expr1 ... exprK`

    [Expressions](Expression.md) whose values determine the filtered (fixed) values for form objects.

- `filterExpr1, ..., filterExprP`

    A list of [expressions](Expression.md) used as extra filters added to the form. Each expression has to use at least one object of the form. If a parameter of the calling context has the same name as an object of the form, the name means the parameter.

- `propertyExpr1, ..., propertyExprN`

    List of [expressions](Expression.md) from whose values the data is exported. Each property is mapped to a table column of the result file. An inline [`GROUP`](GROUP_operator.md) operator that ends with one of its comma-separated lists is enclosed in parentheses when another column follows it, otherwise that column is read as one more element of that list.

- `columnId1, ..., columnIdN`

    A list of column IDs in the resulting file into which data from the corresponding property will be exported. Each list element is either [a simple ID](IDs.md#id) or a [string literal](Literals.md#strliteral). If no ID is specified, the ID is the name of the property or action if the expression is a named one all of whose arguments are parameters, `obj<parameter number>` if it is a parameter (the parameters used in the columns, `WHERE` and `ORDER` are numbered from 1, those of the context first), otherwise `expr<column number>` (numbered from 1 too). The only column gets the ID `value` instead of `obj<parameter number>` or `expr<column number>`. When exporting to **JSON**, an ID given by a string literal can end with the `:escapeInnerJSON` [postfix](../paradigm/Structured_view.md#extid): it does not get into the key and disables the embedding of JSON values for this column. When exporting to **XML**, the `:escapeInnerXML` postfix works the same way: it does not get into the name of the tag or attribute and disables the embedding of XML values.

- `whereExpr`

    An expression whose value is a condition for the export. If not specified, it is considered equal to the [disjunction](../paradigm/Logical_operators_AND_OR_NOT_XOR.md) of all exported properties (that is, at least one of the properties must be non-`NULL`).

- `orderExpr1, ..., orderExprL`

    List of [expressions](Expression.md) by which the exported data is sorted. The expressions are arbitrary: they do not have to be present in the list `propertyExpr1, ..., propertyExprN`. A sort expression is added to the internal query as a hidden column and does not appear in the export result. An expression that is a single [simple ID](IDs.md#id), and not the name of an already declared parameter, refers to the column explicitly given this ID: `EXPORT FROM n = number(Order o) ORDER n`. In `whereExpr` and inside a larger expression column IDs are not recognized.

- `DESC`

    Keyword. Specifies the reverse sort order for the preceding expression. By default, ascending sort is used.

- `topExpr`

    Expression whose value limits the export to its first records.

- `topGroupId1 ... topGroupIdT`

    Form object group simple IDs for which the limit is set per group object instead of for the whole export.

- `topPropertyExpr1 ... topPropertyExprT`

    Expressions whose values limit the records of the corresponding group objects.

- `offsetExpr`

    Expression whose value skips that many leading records of the export.

- `offsetGroupId1 ... offsetGroupIdF`

    Form object group simple IDs for which the offset is set per group object instead of for the whole export.

- `offsetPropertyExpr1 ... offsetPropertyExprF`

    Expressions whose values set the offset of the corresponding group objects.

### Export format

- `rootExpr`

    [Expression](Expression.md) whose value is used as the name of the root XML element. The value of the expression must be of a string class. If not specified, `export` is used. Only applicable for export to **XML**, and not supported when exporting a form: the name of its root element is set by [`FORMEXTID`](FORM_statement.md#blocks) (by default, the name of the form).

- `tagExpr`

    Expression whose value is used as the name of the XML element that wraps each exported record. The value of the expression must be of a string class. If not specified, `value` is used. Only applicable for export to **XML**, and not supported when exporting a form: each record's element is named by the object group's [`EXTID`](Object_blocks.md#objects) option (by default, the name of the object group).

- `ATTR`

    A keyword that specifies that values should be exported to the attributes of the parent tag. If not specified, the values are exported to child tags. Only applicable for export to **XML**, and not supported when exporting a form: on a form, the [`ATTR`](Properties_and_actions_block.md#options) option is specified for the properties.

- `separatorExpr`

    [Expression](Expression.md) of a string class whose value is the delimiter in a **CSV** file. It is evaluated when the action is executed. If it is not specified or its value is `NULL`, the delimiter `;` is used.

- `HEADER | NOHEADER`

    Keywords specifying the presence (`HEADER`) or absence (`NOHEADER`) of a header string in a **CSV**, **XLS**, or **XLSX** file. The default is `NOHEADER`.

    When using the `NOHEADER` option if the column name is one of the predefined names (`A`, `B`, ..., `Z`, `AA`, ..., `AE`), it is exported to the column with the corresponding number, and the following columns are exported to the columns next in order after this column.

    Has other meaning for **XML**: with `HEADER` result file contains first string like `<?xml version="1.0" encoding="UTF-8"?>`. Export with `NOHEADER` exports without this string. The default is `HEADER`.

- `ESCAPE | NOESCAPE`

    Keywords specifying the presence (`ESCAPE`) or absence (`NOESCAPE`) of escaping for special characters (`\r`, `\n`, `"` (double quotes) and the specified delimiter (`separatorExpr`) in a **CSV** file. It makes sense to use `NOESCAPE` only in cases where the specified delimiter is guaranteed not to occur in the data. The default is `ESCAPE`.

- `CHARSET charsetExpr`

    An option specifying the encoding used for export.

    - `charsetExpr`
     
        [Expression](Expression.md) of a string class whose value is the name of the encoding. It is evaluated when the action is executed; an unsupported encoding name fails the action. If its value is `NULL`, the default is used: `UTF-8` for `JSON`, `XML`, `CSV`, `CP1251` for `DBF`.

- `sheetExpr`

  Expression whose value is used as the name of the sheet in the exported file. It is used for `XLS` and `XLSX` export formats.

### Export destination

- `propertyId`

    [Property ID](IDs.md#propertyid) to which the generated file will be written. This property must not have parameters and its value must be of a file class (`FILE`, `RAWFILE`, `JSONFILE`, etc.). If this property is not specified, the `System.exportFile` property is used by default. When exporting a form, applicable only for hierarchical formats (**JSON**, **XML**).

- `groupId1, ..., groupIdM`

    Names of object groups from the exported form for which you want to export data. [Simple IDs](IDs.md#id). Used only for exporting forms to flat formats. For the [empty group](../paradigm/Static_view.md#empty), the keyword `ROOT` is specified instead of a name.

- `propertyId1 , ..., propertyIdM`

    [Property IDs](IDs.md#propertyid) to which the generated files for specified object groups will be written. These properties must not have parameters and their value must be of file classes (`FILE`, `RAWFILE`, `JSONFILE`, etc.). Used only for exporting forms to flat formats.

## Examples

```lsf
CLASS Store;

name = DATA STRING[20] (Sku);
weight = DATA NUMERIC[10,2] (Sku);

in = DATA BOOLEAN (Store, Sku);

csvSeparator = DATA STRING (Store);
csvCharset = DATA STRING (Store);

exportSkus (Store store)  {
    // uploading to DBF all Sku for which in (Store, Sku) is specified for the desired warehouse
    EXPORT DBF CHARSET 'CP866' FROM id(Sku s), name(s), weight(s) WHERE in(store, s); 
    // uploads to CSV without header line and escaping special characters
    EXPORT CSV NOHEADER NOESCAPE FROM id(Sku s), name(s), weight(s) WHERE in(store, s); 
    // uploads to CSV with the delimiter and the encoding of the warehouse, the default ones are used when they are not set
    EXPORT CSV csvSeparator(store) HEADER CHARSET csvCharset(store) FROM id(Sku s), name(s), weight(s) WHERE in(store, s);
    // uploads JSON, sorting by property name[Sku] in descending order
    EXPORT FROM id(Sku s), name(s), weight(s) WHERE in(store, s) ORDER name(s) DESC; 
    // uploads JSON {"ff":"HI"}, as by default it gets the name value, and the platform
    // gets the object {"value":"HI"} to "HI"
    EXPORT FROM ff='HI'; 
    // uploads JSON "HI", as by default it gets the name value, and the platform
    // automatically converts the object {"value": "HI"} to "HI"
    EXPORT FROM 'HI'; 
    // uploads JSON {"list":[1,2],"text":"[0-9]"}: a string in brackets is embedded as an array
    // unless the column ID has the :escapeInnerJSON postfix
    EXPORT JSON FROM list = '[1,2]', 'text:escapeInnerJSON' = '[0-9]';
}
```

```lsf
FORM exportSku
    OBJECTS st = Store

    OBJECTS s = Sku
    PROPERTIES(s) id, name, weight
    FILTERS in(st, s)
;

exportSku (Store store)  {
    // uploading to DBF all Sku for which in (Store, Sku) is specified for the desired warehouse
    // flat format: the file is specified for the object group s
    EXPORT exportSku OBJECTS st = store DBF CHARSET 'CP866' TO s = exportFile;
    EXPORT exportSku XML;
    EXPORT exportSku OBJECTS st = store CSV ',' TO s = exportFile;
}
```

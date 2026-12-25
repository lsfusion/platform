---
slug: "/IMPORT_operator"
title: 'IMPORT operator'
---

The `IMPORT` operator creates an [action](../paradigm/Actions.md) that imports data from a specified file into [specified properties (parameters)](../paradigm/Data_import_IMPORT.md) or, in general, into a [specified form](../paradigm/In_a_structured_view_EXPORT_IMPORT.md#importForm).

## Syntax

```
IMPORT [importFormat] FROM fileExpr importDestination
IMPORT formName [importFormat] [FROM (fileExpr | groupId1 = fileExpr1 [, ..., groupIdM = fileExprM])]
```

`importFormat` can be specified by one of the following options:

```
JSON [ROOT rootExpr] [WHERE whereExpr] [CHARSET charsetExpr]
XML [ROOT rootExpr] [ATTR] [WHERE whereExpr] [CHARSET charsetExpr]
CSV [separatorExpr] [HEADER | NOHEADER] [ESCAPE | NOESCAPE] [STRICT] [WHERE whereExpr] [CHARSET charsetExpr]
XLS [HEADER | NOHEADER] [STRICT] [SHEET (sheetExpr | ALL)] [WHERE whereExpr]
DBF [STRICT] [MEMO memoExpr] [WHERE whereExpr] [CHARSET charsetExpr]
TABLE [STRICT] [WHERE whereExpr]
```

`importDestination` can be specified by one of the following options:

```
TO [(objClassId1, objClassId2, ..., objClassIdK)] propertyId1 [= columnId1], ..., propertyIdN [= columnIdN] [WHERE whereId]
FIELDS [(objClassId1 objAlias1, objClassId2 objAlias2, ..., objClassIdK objAliasK)] propClassId1 [propAlias1 =] columnId1 [NULL], ..., propClassIdN [propAliasN =] columnIdN [NULL] [DO actionOperator [ELSE elseActionOperator]]
```

## Description

The `IMPORT` operator creates an action that imports data from a specified file into the values of specified properties or into a specified form. 

If the format of the imported file is not specified, it is determined automatically depending on the class of the imported file (or on the extension, if the class is `FILE`), in the following way:

|Format   |Extension  |Class      |
|---------|-----------|-----------|
|**JSON** |json       |`JSONFILE` |
|**XML**  |xml        |`XMLFILE`  |
|**CSV**  |csv        |`CSVFILE`  |
|**XLS**  |xls or xlsx|`EXCELFILE`|
|**DBF**  |dbf        |`DBFFILE`  |
|**TABLE**|table      |`TABLEFILE`|


:::info
The first passed file is used to automatically determine a flat file format by its extension
:::

## Parameters

### Source of import

- `fileExpr`

[Expression](Expression.md) whose value is the imported file. The value of the expression must be an object of a file class (`FILE`, `RAWFILE`, `JSONFILE` etc. ). If this expression is not specified when importing a form, then the default expression is `System.importFile()`.

- `groupId1, ..., groupIdM`

    Names of object groups of the imported form for which you want to import data. [Simple IDs](IDs.md#id). Used only for importing a form from flat formats. For the [empty group](../paradigm/Static_view.md#empty), the keyword `ROOT` is specified instead of a name.

- `fileExpr1, ..., fileExprM`

    Expressions whose values are files that need to be imported for the specified object groups. The value of each expression must be an object of a file class (`FILE`, `RAWFILE`, `JSONFILE` etc. ). Used only to import forms from flat formats.

### Import format

- `rootExpr`

    [Expression](Expression.md) of a string class specifying the name of the element treated as the root on import. The source file is searched recursively for the first element (for **JSON** — key) with that name. Processing of nested records starts from the found element (for **JSON** — from the value of the found key). For **JSON**, if that value is an array, it is processed the same way as a [root-level array](../paradigm/Structured_view.md#value). For **XML**, the name is specified without a namespace prefix: only the local name of a tag is compared with it, and no [namespaces](../paradigm/Structured_view.md#namespaces) are taken from `rootExpr`. If no element with the specified name is found, the import fails with an error. Only applicable for import from **JSON** and **XML**.

- `ATTR`

    A keyword that specifies that values should be read from the attributes of an element. If not specified, then reading happens from child elements. Only applicable for import from **XML**, and not supported when importing a form: on a form, the [`ATTR`](Properties_and_actions_block.md#options) option is specified for the properties.

- `separatorExpr`

    [Expression](Expression.md) of a string class whose value is the delimiter in a **CSV** file. It is evaluated when the action is executed. If it is not specified or its value is `NULL`, the delimiter `;` is used.

- `HEADER` | `NOHEADER`

    Keywords specifying the presence (`HEADER`) or absence (`NOHEADER`) of a header string in a **CSV**, or **XLS** file. The default is `NOHEADER`.

    When using the `NOHEADER` option:

    - column names are considered to be: `A`, `B`, ..., `Z`, `AA`, ...,  `AE`, ...
    - if a column is not found / does not match the type of the destination property, the value of this column is considered to be `NULL` (in other import formats, in the platform throws an error in these cases).

    When using the `HEADER` option, the column names are the values of the header row (the first row of the file), and the generated names `A`, `B`, ... are not used: a column ID that does not occur in the header is treated as the ID of a nonexistent column (see `columnId1, ..., columnIdN`). If a **CSV** record has fewer fields than the header, the missing fields are considered to be `NULL`. Empty lines of a **CSV** file are skipped and are not counted in the row index.

- `ESCAPE` | `NOESCAPE`

    Keyword specifying the presence (`ESCAPE`) or absence (`NOESCAPE`) of escaping for special characters (`\r`, `\n`, `"` (double quotes)) and the specified delimiter `separatorExpr` in a **CSV** file. It makes sense to use `NOESCAPE` only in cases where the specified delimiter is guaranteed not to occur in the data. The default is `ESCAPE`.

- `STRICT`

    Keyword. If specified, the platform throws an error when a column whose ID is explicitly specified in the `TO` or `FIELDS` block is not found in the file. If not specified, another column is used instead of the missing one (see the description of `columnId1, ..., columnIdN`). Only applicable for import from flat formats (**CSV**, **XLS**, **DBF**, **TABLE**), and not supported when importing a form.

    In the `FIELDS` block a column ID is always specified, so all the columns of this block must be in the file. When using the `NOHEADER` option, only an ID that is not a column name (`A`, `B`, ...) results in an error, and the value of a column that is absent from the file is still considered to be `NULL`. When importing all the sheets of an Excel file (`SHEET ALL`) with the `HEADER` option, if at least one column ID is specified, the columns are determined and checked by the header of each sheet; otherwise, and without `STRICT`, they are determined by the header of the first sheet. Sheets without rows are skipped, so the first sheet here is the first one that has rows.

- `SHEET (sheetExpr | ALL)`

    An option specifying the import of a specific sheet from an Excel file. If the option is not specified, then sheet number `1` is taken.

    - `sheetExpr`
    
        An expression whose value determines the number of the sheet imported from the Excel file. The value of the expression must be of class `INTEGER` or `LONG`. Numbering starts from `1`.

    - `ALL`
    
        A keyword that means that import will be from all sheets of the excel file.

- `CHARSET charsetExpr`

    An option specifying the encoding used for import.

    - `charsetExpr`
    
        [Expression](Expression.md) of a string class whose value is the name of the encoding. It is evaluated when the action is executed; an unsupported encoding name fails the action. If its value is `NULL`, the default is used: `UTF-8` for `JSON`, `CSV`, `CP1251` for `DBF`. For `XML` the encoding specified in the header is used by default. If it is absent, `UTF-8` is default.

- `whereExpr`

    [Expression](Expression.md) of a string class specifying a textual row-filter condition. The condition is a chain of `field sign value` triplets joined with ` AND ` or ` OR ` (each optionally prefixed with `NOT `), where `field` is the imported column (field) name, `sign` is one of `=`, `<`, `>`, `<=`, `>=`, ` IN `, and `value` is a literal of the same type as the column (spaces inside `value` are not allowed). Only rows for which the condition holds are imported. Applicable for all formats, but not supported when importing a whole form.

- `memoExpr`

    Expression whose value is used as the file with DBF MEMO data (external `.dbt` / `.fpt`). The value of the expression must be of a file class. Only applicable for import from **DBF**, and not supported when importing a form.

- `actionOperator`

    [Context-dependent action operator](Action_operators.md#contextdependent) describing the action that is executed for each imported record.

- `elseActionOperator`

    A context-dependent action operator describing the action that is executed if no records have been imported. Parameters into which data is imported cannot be used as parameters of this action.

### Import destination

- `formName`

    The name of the form into which data has to be imported. [Composite ID](IDs.md#cid).

- `objClassId1, ..., objClassIdK`

    Classes of the [imported](../paradigm/Data_import_IMPORT.md) objects. Specified by [class IDs](IDs.md#classid). `K <= 1`. By default, it is assumed that what is being imported is one object of class `INTEGER`.

- `objAlias1, ..., objAliasK`

    Names of local parameters into which imported objects are written. [Simple IDs](IDs.md#id). `K <= 1`. By default, it is assumed that one object is being imported with the name `row`.

- `propertyId1, ..., propertyIdN`

    List [property IDs](IDs.md#propertyid) into which columns (fields) of data are imported. Property parameters and their classes must match the imported objects and their classes.

- `columnId1, ..., columnIdN`

    A list of column IDs in the source file from which data will be imported to the corresponding property. Each element of the list is specified either by a simple ID or by a string literal. When the ID of a nonexistent column is specified, or in the absence of an ID, the column corresponding to the property is the column that follows the column specified for the previous property in the list, or the first if the first property is specified. With the `STRICT` option, specifying the ID of a nonexistent column results in an error, while in the absence of an ID the column is determined the same way as without this option. For **DBF** files, column IDs are case-insensitive. 

- `whereId`

    Property ID to which [a default value](../paradigm/Built-in_classes.md#defaultvalue) of the class of this property value will be written for each imported object. Property parameters and classes must match the imported objects and their classes. If the property is not specified and the number of imported objects is greater than `0`, a property with the name `imported` and classes of imported objects (e.g. `System.imported[INTEGER]`) is used. This default applies to the `TO` option only: with `FIELDS`, `System.imported[INTEGER]` is not filled, and when a form is imported, the objects read are marked only by the [filters of the form](../paradigm/In_a_structured_view_EXPORT_IMPORT.md#importForm), so it is filled only if the form has a filter with it.

- `propClassId1, ..., propClassIdN`

    List of names of [builtin classes](../paradigm/Built-in_classes.md) of the imported columns.

- `propAlias1, ..., propAliasN`

    Names of local parameters into which columns (fields) of data are imported. Simple IDs. If the name is not specified, then the name of the column (field) in the source file will be used as the parameter name.

- `NULL`

    Keyword. Specifies that `NULL` values during import (if the imported format supports them) will not be replaced with default values (for example, `0` for numbers, the empty string for strings, etc. ).

## Examples

```lsf
import()  {

    LOCAL xlsFile = EXCELFILE ();

    LOCAL field1 = BPSTRING[50] (INTEGER);
    LOCAL field2 = BPSTRING[50] (INTEGER);
    LOCAL field3 = BPSTRING[50] (INTEGER);
    LOCAL field4 = BPSTRING[50] (INTEGER);

    LOCAL headField1 = BPSTRING[50] ();
    LOCAL headField2 = BPSTRING[50] ();

    LOCAL csvSeparator = STRING ();
    LOCAL csvCharset = STRING ();

    INPUT f = EXCELFILE DO {
        IMPORT XLS SHEET 2 FROM f TO field1 = C, field2, field3 = F, field4 = A;
        IMPORT XLS SHEET ALL FROM f TO field1 = C, field2, field3 = F, field4 = A;

        FOR imported(INTEGER i) DO { // imported property - a system property for iterating data
            MESSAGE 'field1 value = ' + field1(i);
            MESSAGE 'field2 value = ' + field2(i);
            MESSAGE 'field3 value = ' + field3(i);
            MESSAGE 'field4 value = ' + field4(i);
       }
    }

    LOCAL t = FILE ();
    EXTERNAL SQL 'jdbc:postgresql://localhost/test?user=postgres&password=12345' EXEC 'SELECT x.a,x.b,x.c,x.d FROM orders x WHERE x.id = $1;' PARAMS '4553' TO t;
    // import with FIELDS option
    IMPORT FROM t() FIELDS INTEGER a, DATE b, BPSTRING[50] c, BPSTRING[50] d DO        
        NEW o = Order {
            number(o) <- a;
            date(o) <- b;
            customer(o) <- c;
            // finding currency with this name
            currency(o) <- GROUP MAX Currency currency IF name(currency) = d; 
        }


    // without a header the columns are named A, B, C, ... No column ID is given for field2, so it receives column D, the one after C
    INPUT f = FILE DO
        IMPORT CSV '*' NOHEADER CHARSET 'utf-8' FROM f TO field1 = C, field2, field3 = F, field4 = A;
    // the delimiter and the encoding are calculated when importing, NULL means the default ones
    INPUT f = FILE DO
        IMPORT CSV csvSeparator() NOHEADER CHARSET csvCharset() FROM f TO field1 = C, field2, field3 = F, field4 = A;
    // with a header the column IDs are the names from the header row. No column ID is given for field2, so it receives the column after 'Product name'
    INPUT f = FILE DO
        IMPORT CSV ';' HEADER FROM f TO field1 = 'Product name', field2, field3 = quantity;
    INPUT f = FILE DO
        IMPORT XML ATTR FROM f TO field1, field2;
    INPUT f = FILE DO
        IMPORT XML ROOT 'element' ATTR FROM f TO field1, field2;
    INPUT f = FILE DO
        IMPORT XML ATTR FROM f TO() headField1, headField2;

    INPUT f = FILE DO
        INPUT memo = FILE DO
            IMPORT DBF MEMO memo FROM f TO field1 = 'DBFField1', field2 = 'DBFField2';
}
```

```lsf

date = DATA DATE (INTEGER);
sku = DATA BPSTRING[50] (INTEGER);
price = DATA NUMERIC[14,2] (INTEGER);
order = DATA INTEGER (INTEGER);
FORM import
    OBJECTS o = INTEGER // orders
    OBJECTS od = INTEGER // order lines
    PROPERTIES (o) dateOrder = date // importing the date from the dateOrder field
    PROPERTIES (od) sku = sku, price = price // importing product quantity from sku and price fields
    FILTERS order(od) = o // writing the top order to order

;

importForm()  {
    INPUT f = FILE DO {
        IMPORT import JSON FROM f;
        SHOW import; // showing what was imported

        // creating objects in the database
        FOR DATE date = date(INTEGER io) NEW o = Order DO {
            date(o) <- date;
            FOR order(INTEGER iod) = io NEW od = OrderDetail DO {
                price(od) <- price(iod);
                sku(od) <- GROUP MAX Sku sku IF name(sku) = sku(iod); // finding sku with this name
            }
        }
    }
}
```

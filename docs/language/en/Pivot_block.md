---
slug: "/Pivot_block"
title: 'Pivot table settings block'
---

Pivot table settings block of the [`FORM` statement](FORM_statement.md) manages the initial settings of the [*pivot table* view type](../paradigm/Interactive_view.md#property) in the interactive view of the form.

### Syntax

```
PIVOT 
    pivotSettingsBlock1
    ... 
    pivotSettingsBlockN
```

Where each `pivotSettingsBlocki` is a settings block. These blocks can be listed in any order. Each block can have one of the following syntaxes:

```
COLUMNS colFormPropertyList1, ..., colFormPropertyListM 
ROWS rowFormPropertyList1, ..., rowFormPropertyListK 
MEASURES measureFormPropertyName1, ..., measureFormPropertyNameL
objectGroupId pivotOptions 
```

Each of `colFormPropertyListi` and `rowFormPropertyListj` can describe either a single property or a group of properties:

```
formProperty
(formProperty1, ..., formPropertyX)
```

Each `formProperty` describes either a property on form, or special property on form `(column)`.

```
formPropertyName | MEASURES(groupObject)
```

The `pivotOptions` options can be listed one after another in any order. The following set of options is supported:

```
pivotType
calcType
settingsType
CONFIG configFunction
```

### Description

Pivot table settings block allows you to set the initial settings for the form's pivot tables. It can be used to add properties on the form to the corresponding lists of columns (`COLUMNS` block), rows (`ROWS` block), and measures (`MEASURES` block) of the pivot table, as well as to specify initial values for some pivot table options.

The block only sets these settings — it does not change the view type of the object group. For the group's properties to be displayed as a pivot table right away, the *pivot table* view type must be selected by the `PIVOT` [object group option](Object_blocks.md#objects). If this view type is not the initial one, the specified settings, except `settingsType`, take effect when the user first switches the group to it.

An `objectGroupId pivotOptions` entry specifies only the options listed in it. The rest keep the values specified in the `PIVOT` object group option or in an earlier settings block. If the same option is specified several times, the last one declared takes effect.

The values of a property in the rows and columns go in ascending order, unless the property has the [`PIVOT ORDER` option](Properties_and_actions_block.md).

### Parameters

- `formPropertyName`

    [Name of the property on a form](Properties_and_actions_block.md#name). 

- `MEASURES(groupObject)`

  Keyword `MEASURES` with a parenthesised group object id denotes the special pivot column `(column)` that holds its measures. By default this column is placed first. Specifying `MEASURES(groupObject)` in the `COLUMNS` or `ROWS` list lets you put it at an arbitrary position among the columns or move it to the rows.

- `measureFormPropertyName1, ..., measureFormPropertyNameL`

    List of property on a form names. Defines the properties on the form that are added to the measures lists of the corresponding pivot tables.

- `objectGroupId`

    [Object group ID](IDs.md#groupobjectid), to which the options from the described settings block apply.

- `pivotType`

    [String literal](Literals.md#strliteral) that defines the initial display mode of the pivot table. Can be equal to one of the following values:
    
    - `'Table'` (default value)
    - `'Table Bar Chart'`
    - `'Table Heatmap'`
    - `'Table Row Heatmap'`
    - `'Table Col Heatmap'`
    - `'Bar Chart'`
    - `'Stacked Bar Chart'`
    - `'Line Chart'`
    - `'Area Chart'`
    - `'Scatter Chart'`
    - `'Multiple Pie Chart'`
    - `'Horizontal Bar Chart'`
    - `'Horizontal Stacked Bar Chart'`
  
- `calcType`

    Specifying the initial aggregation function. It can be set using one of the keywords:

    - `SUM` - sum of values (default value)
    - `MAX` - maximum of values
    - `MIN` - minimum of values
         
- `settingsType`

    Specifying whether the pivot table settings are shown to the user. It can be specified by one of the keywords:

    - `SETTINGS` - settings are shown (default value)
    - `NOSETTINGS` - settings are not shown

- `configFunction`

    A [string literal](Literals.md#strliteral) with the name of a client-side JavaScript function that overrides the pivot table renderer options. By default, no function is applied.

### Example

```lsf
FORM PivotTest 
    OBJECTS s = Store
    PROPERTIES(s) name, storeSizeCode, storeSizeName PIVOT ORDER (storeSizeCode(s)), storeSizeFullName
    PIVOT s 'Bar Chart' NOSETTINGS MAX
        ROWS (name(s), MEASURES(s)) COLUMNS storeSizeName(s), storeSizeFullName(s) MEASURES storeSizeCode(s)    
;
```
---
slug: "/JRXML_report_templates"
title: 'JRXML report templates'
---

A JRXML report template is a JasperReports template that the platform fills with the data of a form's [report](../paradigm/Report_design.md).

### Fields {#fields}

The `class` attribute of a `field` element specifies the Java class in which the platform supplies the field value.

| Property class | Field class |
|---|---|
| `INTEGER`, `YEAR` | `java.lang.Integer` |
| `LONG` | `java.lang.Long` |
| `DOUBLE` | `java.lang.Double` |
| `NUMERIC` | `java.math.BigDecimal` |
| `BOOLEAN`, `TBOOLEAN` | `java.lang.Boolean` |
| `STRING`, `ISTRING`, `BPSTRING`, `BPISTRING`, `TEXT`, `RICHTEXT`, `HTMLTEXT`, `JSON`, `JSONTEXT`, `XML`, `HTML`, `TSVECTOR`, `TSQUERY`, `LINK` and the links to files of a specific type | `java.lang.String` |
| `DATE` | `java.time.LocalDate` |
| `TIME` | `java.time.LocalTime` |
| `DATETIME` | `java.time.LocalDateTime` |
| `ZDATETIME` | `java.time.Instant` |
| `INTERVAL[DATE]`, `INTERVAL[DATETIME]`, `INTERVAL[TIME]`, `INTERVAL[ZDATETIME]` | `lsfusion.interop.form.property.cell.IntervalValue` |
| `COLOR` | `java.awt.Color` |
| `IMAGEFILE` | `java.io.InputStream` |
| `FILE` | `lsfusion.base.file.FileData` |
| `NAMEDFILE` | `lsfusion.base.file.NamedFileData` |
| `RAWFILE` and the other files of a specific type (`PDFFILE`, `JSONFILE`, ...) | `lsfusion.base.file.RawFileData` |
| a user class, including the `<object name>.object` field of an object of a user class | `java.lang.Long` with the id of the object |
| the `<object name>.object` field of an object of a built-in class | the field class of that class by the rows above |

For dates and times, JasperReports applies the text field's `pattern` attribute to `java.util.Date` values. The automatic design converts values from `java.time` in text field expressions.

| Property class | Expression in the automatic design |
|---|---|
| `DATE` | `java.sql.Date.valueOf($F{date})` |
| `TIME` | `java.sql.Time.valueOf($F{time})` |
| `DATETIME` | `java.sql.Timestamp.valueOf($F{dateTime})` |
| `ZDATETIME` | `java.sql.Timestamp.from($F{zDateTime})` |

A custom template can declare the field as `java.util.Date` for any of these four classes, as `java.sql.Time` for `TIME`, or as `java.sql.Timestamp` for `DATETIME` and `ZDATETIME`. The platform converts the value to the declared class.

An image field declared as `<field name="photo" class="java.io.InputStream"/>` receives an image stream or `NULL` when there is no image. Use `$F{photo}` as the image expression. Declaring `<field name="photo" class="lsfusion.base.file.RawFileData"/>` gives the template the file itself. Use `$F{photo} == null ? null : $F{photo}.getInputStream()` to get its stream.

The platform removes trailing spaces from string values.

In a text field with `markup="html"`, which the automatic design creates for the `HTML` and `HTMLTEXT` classes, only the text is printed, without images: neither `<img>` nor the files embedded in the value with `$R{...}` and `$M{...}` of a [string literal](String_literal.md) or by converting a file to `HTML`. To print an image, use a property of the `IMAGEFILE` class.

### Subreports {#subreports}

Declare three parameters in the parent template for each subreport. The `<subreport ID>` is the name of the subreport's first object group, which is also the postfix of its default template name. Reference each parameter with `$P{...}` in the corresponding element of `subreport`.

| Parameter name | Class | Value | Expression element |
|---|---|---|---|
| `<subreport ID>_report` | `net.sf.jasperreports.engine.JasperReport` | Compiled subreport | `subreportExpression` |
| `<subreport ID>_source` | `net.sf.jasperreports.engine.JRDataSource` | Subreport data source | `dataSourceExpression` |
| `<subreport ID>_params` | `java.util.Map` | Map of subreport parameters | `parametersMapExpression` |

### Properties in columns {#columns}

In a text field or an image for a property with the [`COLUMNS` option](Properties_and_actions_block.md#options), write the field reference without an index. The platform appends the zero-based column index in the expressions of the [element's copies](../paradigm/Report_design.md#columns). For example, it converts `$F{price}` to `$F{price[0]}`, `$F{price[1]}`, and so on.

To lay out several text fields and images as a block, set the same `key` on their `reportElement` elements. For example, set `key="prices"` on text fields that show `$F{price.header}` and `$F{price}` in the same band.

### Additional fields {#auxiliary-fields}

Each of these form options supplies the value of its property in an additional field. Choose the Java class of the field from the [class table](#fields) using the option property's class.

| Form option | Field name |
|---|---|
| `HEADER` | `<field name>.header` |
| `FOOTER` | `<field name>.footer` |
| `BACKGROUND` | `<field name>.background` |
| `FOREGROUND` | `<field name>.foreground` |
| `IMAGE` | `<field name>.image` |

### Property visibility {#showif}

The automatic design declares the `<field name>.showif` field for a property with the `SHOWIF` option. In a custom template, declare that field to use the option and choose its Java class from the [class table](#fields) using the visibility property's class.

The [visibility rule](../paradigm/Report_design.md#showif) cuts no strip for an element whose expression also refers to the visibility field, so such an expression can determine what to print in place of a hidden property: `$F{note.showif} == null ? "" : $F{note}`.

The `lsfusion.row` property, a `property` in the `reportElement` of an element, limits this rule: it applies separately to the elements with each value of the property, in all the bands, and to all the elements without it. In a saved automatic design, the captions, values and footers of a row have the name of the row in it, and the row separators have `separator`. If the properties of the object group that supplies the detail rows take one row, their elements do not have `lsfusion.row`.

### Fonts {#fonts}

In PDF, a font that is not in the platform, the project, or the operating system is replaced by the font specified in the `pdfFontName` attribute, by default `DejaVu Sans`. This attribute must name a font that is found there too, a standard PDF font such as `Helvetica`, or the path to a font file; otherwise, printing fails with an error.

### XLS and XLSX {#xls}

When the document is exported to [XLS or XLSX](../paradigm/Report_design.md#xls), the elements of all bands are laid out on the cells of the sheet:

- Columns. The left and right edges of the printed elements of all bands divide the sheet into columns, each lying between two neighbouring edges. An element takes all the columns between its edges, merged into one cell, so when an edge of another element, even one of another band, falls inside it, the element spans several merged columns. To keep one column per field, put each edge of the other elements, the title and the headers included, on an edge of a field: a header then takes the column of its field, and a title wider than a field takes several whole columns. By default, the width of a column is the distance between its edges.
- Rows. The top and bottom edges of the elements, as they are printed, divide the sheet into rows in the same way. An element can grow when printed: a text field with `textAdjust="StretchHeight"` grows with its text, and an element with `stretchType="ContainerHeight"` grows as much as its band. When the elements of a band end at different heights, each bottom edge adds a row, so a header in which only one element grows takes several rows, and the data starts lower. To keep a band in one row, make each of its elements span the whole height of the band and, if any of them can grow, set `stretchType="ContainerHeight"` on all of them.
- Overlap. A cell holds one element. The elements of a band are written starting from the one listed last, and an element that overlaps, as printed, an element already written is dropped together with its text and borders, so of two overlapping elements, the one listed later in the band is written. Within a band, an element with the default `positionType="FixRelativeToTop"` keeps its place when an element above it grows, so the grown element can overlap it. To keep an element below a growing one, set `positionType="Float"` on the lower element, so that it moves down below the grown elements above it that overlap it horizontally, or put it in another band: a band that grows moves the next bands down.
- Text. A `staticText` element, or a text field that does not grow, keeps only as many lines of its text, wrapped to the width of the element, as fit its height, and the rest is not written to the cell: in an element one line high, even the text after a line break is lost. A text field whose value is a number or a `java.util.Date` writes the whole value to the cell, as a number or a date, but a value of a `java.time` class, in which dates and times are supplied [by default](#fields), is written as text.

While the `jasperReportsIgnorePageMargins` [working parameter](../paradigm/Print_view.md#generation) is on (the default), the empty edges of the page, its margins included, add no columns or rows.

The copies of a [property in columns](#columns) are laid out like any other elements. They are [added to the band or its element group](../paradigm/Report_design.md#columns) after all the other elements there, so a copy is written instead of any element of the template it overlaps, except one that comes after the copy's element group in the band. Of two overlapping copies, the one added later is written. A copy inside which no edge of another element falls takes one column, by default as wide as the copy.

The template can set the following JasperReports properties in the `property` elements of `reportElement` or of `jasperReport`:

| JasperReports property | Set on | Effect |
|---|---|---|
| `net.sf.jasperreports.export.xls.column.width` | an element | The width of the column where the element starts, in the same units as the width of the elements. If several elements starting in one column set it, the largest value is used. The copies of a text field or an image keep its properties, so the width applies to the columns of all of them. Which part of the text is kept still depends on the size of the element, not of the column. |
| `net.sf.jasperreports.print.keep.full.text` | a text field, a `staticText` or `jasperReport` | `true` writes the whole text to the cell, including the part that does not fit the element. |
| `net.sf.jasperreports.export.xls.auto.filter` | an element | `Start` marks the cell where the element starts as the first cell of the sheet's autofilter, `End` as the last one. If several cells get the same mark, the last of them, row by row, is used: `End` on a field of the `detail` band marks its last cell, and on a text field or an image of a property in columns, the cell of its last copy. With only one of the two marks, the autofilter covers that cell alone. |

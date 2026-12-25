---
slug: "/FORM_statement"
title: 'FORM statement'
---

The `FORM` statement creates a [form](../paradigm/Forms.md). 

## Syntax

```
FORM name [caption] formOptions
    formBlock1
    ...
    formBlockN
;
```

After specifying the form name and caption, form options `formOptions` are specified in an arbitrary order

```
imageSetting
LOCALASYNC
```

After the form options, the blocks of the form `formBlock1 ... formBlockN` are described in the arbitrary order: 

```
[EXTEND] FORMS formItem1, ..., formItemN
OBJECTS ... 
EXTEND OBJECTS ...
TREE ...
EXTEND TREE ...
PROPERTIES ...
EXTEND PROPERTIES ...
FILTERS ...
[EXTEND] FILTERGROUP ...
ORDERS ...
PIVOT ...
[EVENTS] ...
HINTNOUPDATE LIST propertyId1, ..., propertyIdN
HINTTABLE LIST propertyId1, ..., propertyIdN
REPORT propertyExpression
REPORTS reportPath1, ..., reportPathN
FORMEXTID extID
EDIT className OBJECT objectName
LIST className OBJECT objectName 
CUSTOMS apiItem1, ..., apiItemN
```

Where each `formItem` has the following syntax:

```
[alias =] formName [(mappingBlock1 ... mappingBlockM)]
```

Where each `mappingBlock` has the following syntax:

```
mappingType [newName1 = oldName1, ..., newNameK = oldNameK]
```

Where each `reportPath` has one of the following syntaxes:

```
TOP propertyExpression
groupObjectName propertyExpression
```

Where each `apiItem` has the following syntax:

```
[apiName =] [ACTION] propertyId
```

## Description

The `FORM` statement declares a new form and adds it to the current [module](../paradigm/Modules.md). In addition, this statement is used to describe [the form structure](../paradigm/Form_structure.md), as well as its [static](../paradigm/Static_view.md) and partially [interactive](../paradigm/Interactive_view.md) (except [form design](../paradigm/Form_design.md)) views. At the beginning of the statement, name and captions are specified, followed by form options and the declaration containing an arbitrary number of blocks describing the structure of the form. They can be used in any order, provided that each block is declared after the blocks whose elements it uses. Each block can be used any number of times.

## Parameters

- `name`

    Form name. [Simple ID](IDs.md#id). The name must be unique within the current [namespace](../paradigm/Naming.md#namespace).

- `caption`

    Form caption. [String literal](Literals.md#strliteral). If the caption is not defined, the form's name will be its caption. In the interactive view the caption of the form (of its window or tab) is the caption of its main container `BOX`, to which this literal is assigned. A data-dependent caption is set on that container in the [`DESIGN` statement](DESIGN_statement.md#containerprops).

### Form options (`formOptions`)

- `imageSetting`

    Icon settings for the form. This option allows you to configure the icon manually. It can have one of the following forms:

    - `IMAGE [imageLiteral]`

        [Manual icon specification](../paradigm/Icons.md#manual) for the form. If `imageLiteral` is not provided, the [automatic assignment](../paradigm/Icons.md#auto) mode is enabled.

        - `imageLiteral`

            String literal whose value defines the icon.

    - `NOIMAGE`

        Keyword indicating that the form should have no icon.

- `LOCALASYNC`

    Keyword indicating that [local events](../paradigm/Events.md#type) handling will be performed after changes are displayed on the form.

### Form blocks (`formBlock1 ... formBlockN`) {#blocks}

- `[EXTEND] FORMS formItem1, ..., formItemN`

    Embeds into the form the contents of the listed previously declared forms: their objects, object groups and trees, properties and actions, filters and filter groups, orderings, events, hints (`HINTNOUPDATE`, `HINTTABLE`), and the design. The embedded elements keep their names and can be accessed in the subsequent blocks of this form, as well as in the [`EXTEND FORM`](EXTEND_FORM_statement.md) and [`DESIGN`](DESIGN_statement.md) statements, in the same way as the explicitly declared ones.

    Without the `EXTEND` keyword, all elements of the embedded form are added as new ones, and its design is added as a separate block to the `OBJECTS` container of the [default design](../paradigm/Form_design.md#defaultDesign) of the current form. The default design containers of the embedded form then get names with the `(FORM f)` suffix, where `f` is the `alias`, or, if it is not specified, the name of the embedded form. Such containers can be accessed in the `DESIGN` statement (for example `BOX(FORM f)`).

    With the `EXTEND` keyword, the elements of the embedded form for which the current form already has elements with the same names are not added as new ones but are identified with them: the contents and settings of the embedded form's element are transferred to the existing element, and the references to it from the other embedded elements are redirected. Name matching is performed for objects, properties and actions, filter groups, and design containers. Automatically created elements (for example, the containers of an object group) follow the elements they belong to. The design is then merged with the design of the current form. The caption and the icon specified in the same `FORM` statement remain, unless the design of the embedded form sets them with an expression; where they are not specified, the ones of the embedded form are used. The export/import name (`FORMEXTID`) of the embedded form, if it is specified, is transferred to the current form and replaces the name specified before the `EXTEND FORMS` block. A name specified after this block takes precedence.

    - `alias`

        The name used instead of the name of the embedded form in the suffix of its design container names (in particular, it allows distinguishing the containers when the same form is embedded several times). [Simple ID](IDs.md#id). Taken into account only without the `EXTEND` keyword.

    - `formName`

        Name of the embedded form. [Composite ID](IDs.md#cid).

    - `mappingType`

        The type of the elements being mapped in the `mappingBlock` mapping block. Specified with one of the keywords:

        - `OBJECTS` - objects
        - `PROPERTIES` - properties and actions on the form
        - `FILTERGROUPS` - filter groups
        - `DESIGN` - design components

        With the `EXTEND` keyword, the elements of the types for which no mapping block is specified are mapped automatically by name matching. An explicitly specified block disables the automatic mapping for the elements of its type.

    - `newName1 = oldName1, ..., newNameK = oldNameK`

        List of mapping pairs. The names are specified with [simple IDs](IDs.md#id). `oldName` is the name of an element on the embedded form, `newName` is the name on the current form. If an element named `newName` already exists on the current form, the element of the embedded form is identified with it. Otherwise it is embedded under the name `newName`.

- `OBJECTS ...`

    Adds objects to the form. [Object block syntax](Object_blocks.md) .

- `EXTEND OBJECTS ...`

    Modifies the object groups already added to the form (in particular, moves them in the list of object groups). [Syntax of the object extension block](Object_blocks.md#extendobjects).

- `TREE ...`

    Adds an object tree to the form. [Syntax of the object tree block](Object_blocks.md#tree).

- `EXTEND TREE ...`

    Moves an object tree already added to the form in the list of object groups. [Syntax of the object tree extension block](Object_blocks.md#extendtree).

- `PROPERTIES ...`

    Adds [properties](../paradigm/Properties.md) and [actions](../paradigm/Actions.md) to the form. [Syntax of the property and action block](Properties_and_actions_block.md).

- `EXTEND PROPERTIES ...`

    Modifies the properties and actions already added to the form. [Syntax of the property and action extension block](Properties_and_actions_block.md#extendproperties).

- `FILTERS ...`

    Adds fixed filters to the form. [Syntax of the fixed filters block](Filters_and_sortings_block.md#fixedfilters).

- `[EXTEND] FILTERGROUP ...`

    Adds a group of filters to the form or extends an existing one. [Syntax of a filter group block](Filters_and_sortings_block.md#filtergroup).

- `ORDERS ...`

    Adds sorting options to the form. [Syntax of the order block](Filters_and_sortings_block.md#sort).

- `PIVOT ...`

    Defines the initial settings for the [pivot table view type](../paradigm/Interactive_view.md#property). [Syntax of the pivot block](Pivot_block.md).

- `[EVENTS] ...`

    Defines actions that are executed on specific events. [Syntax of the event block](Event_block.md).

- `HINTNOUPDATE LIST propertyId1, ..., propertyIdN`

    Marks that the cached values of the listed properties should not be updated on changes in the session of this form.

    - `propertyId1, ..., propertyIdN`

        List of [property IDs](IDs.md#propertyid).

- `HINTTABLE LIST propertyId1, ..., propertyIdN`

    Marks that the changes of the listed properties should be materialized into a temporary table when the form reads its data. The list is defined in the same way as in the `HINTNOUPDATE` block.

- `FORMEXTID extID`

    Specifying the name to be used to [export/import](../paradigm/Structured_view.md#extid) this form. Used only in the [structured](../paradigm/Structured_view.md) view.

    - `extId`

        String literal.

- `REPORT propertyExpression`

    Specifies a property whose value is the [template](../paradigm/Report_design.md#template) file name or the template file itself for the [report](../paradigm/Print_view.md) of [an empty](../paradigm/Static_view.md#empty) group. You can use the names of already declared objects on the form as parameters. It is assumed that the values of these objects will be [passed](../paradigm/Open_form.md) when the form is opened [in the print view](../paradigm/In_a_print_view_PRINT.md) (if it doesn't happen, they will be considered equal to `NULL`).

    - `propertyExpression`

        [Expression](Expression.md).

- `REPORTS reportPath1, ..., reportPathN`

    Specifies properties whose values are the template file name or the template file itself for the respective object groups of the form. The keyword `REPORTFILES` can be used as a synonym of `REPORTS`. A template given this way is used only together with the templates of all the other reports of the form (see [report design](../paradigm/Report_design.md#template)).

    - `TOP`

        Keyword. When specified, the property is set for the empty group. Fully equivalent to the `REPORT` block.

    - `groupObjectName`

        The name of the object group for which the property is set. Defined with a [simple ID](IDs.md#id). The object group is then marked as a separate report. Fully equivalent to the `SUBREPORT` option of the [object block](Object_blocks.md).

    - `propertyExpression`

        [Expression](Expression.md).

- `EDIT className OBJECT objectName`

    Sets the current form as the [edit](../paradigm/Interactive_view.md#edtClass) form for all objects of the specified class.

    - `className`
    
        The name of the [custom](../paradigm/User_classes.md) class. When editing objects of this class, the created form will be opened. Defined with a [composite ID](IDs.md#cid).

    - `objectName`
    
        The name of the form object that will be used for editing. Defined with a [simple ID](IDs.md#id).

- `LIST className OBJECT objectName`

    Sets the current form as the [list form](../paradigm/Interactive_view.md#edtClass) for the object of the specified class. 

    - `className`
    
        The name of the [custom](../paradigm/User_classes.md) class whose objects will be listed using the created form. Defined with a composite ID.

    - `objectName`
    
        The name of the form object whose current value will be used as the object being selected. Defined with a simple ID.

<a className="lsdoc-anchor" id="customs"/>

- `CUSTOMS apiItem1, ..., apiItemN`

    Lists the properties and actions [available to the form's JavaScript code](Form_and_navigator_controllers.md#access). Each entry has the name `apiName` or, by default, the property's or action's own name without the namespace. Names must be unique within the form.

    - `apiName`

        The name under which the property (action) will be available in the client code. [Simple ID](IDs.md#id). For example, `format = formatSum` gives `formatSum` the name `format`.

    - `ACTION`

        Keyword. When specified, it is considered that an action is specified in `propertyId`. When not specified, it is initially considered that a property is specified, and only if it is not found, an action.

    - `propertyId`

        [ID of the property or action](IDs.md#propertyid). A signature selects an overload, for example `round[NUMERIC]`.

## Examples

```lsf
CLASS Document;

// declaring the Documents form
FORM documents 'Documents'
    // Adding one object of the Document class. The object will be available by this name 
    // in the DESIGN, SHOW, EXPORT, DIALOG, etc. operators.
    OBJECTS d = Document 


    // ... adding properties and filters to the form

    // marking that this form should be used when it is necessary to select a document, 
    // while the d object should be used as a return value
    LIST Document OBJECT d 
;

CLASS Item;

// declaring the Product form
FORM item 'Product'
    // adding an object of the Item class and marking that it should be displayed
    // in the panel (i.e., only one value is visible)
    OBJECTS i = Item PANEL 

    // ... adding properties and filters to the form

    // marking that this form should be used when it is necessary to add or edit a product
    EDIT Item OBJECT i 
;

// declaring a form with a list of Products
FORM items 'Products'
    OBJECTS i = Item

    // ... adding properties and filters to the form

    // adding buttons that will create and edit the product using the item form
    PROPERTIES(i) NEWSESSION NEW, EDIT 
;

CLASS Invoice;
CLASS InvoiceDetail;

// declaring the invoice print form
FORM printInvoice
    OBJECTS i = Invoice // adding an object of the invoice class for which printing will be executed

    // ... adding properties and filters to the form
;

// splitting the form definition into two statements (the second statement can be transferred to another module)
EXTEND FORM printInvoice
    // adding invoice lines, each of which will be used in the report as a detail
    OBJECTS d = InvoiceDetail 

    // ... adding properties and filters to the form

    // setting the report file for the object group d, marking it as a separate report
    REPORTS d 'printInvoiceDetail.jrxml'
;
// declaring an action that will open the invoice print form
print (Invoice invoice)  { PRINT printInvoice OBJECTS i = invoice; } 
```

```lsf
CLASS Customer;
name = DATA ISTRING[100] (Customer);

FORM customers 'Customers'
    OBJECTS c = Customer
    PROPERTIES(c) name
;

// embedding the customer list into another form
FORM customerBoard 'Customers and orders'
    FORMS cust = customers
;

// declaring an extended copy of the customers form
FORM customersExt 'Customers (extended)'
    EXTEND FORMS customers
    // the object c is inherited from the customers form
    PROPERTIES(c) NEWSESSION NEW, DELETE
;
```

---
slug: "/Form_structure"
title: 'Form structure'
---

The [form](Forms.md) structure is a complex of *objects*, [properties](Properties.md), [actions](Actions.md) and relations between them.

### Objects {#objects}

When creating a form, first you must define which objects it will display. For each form object you need to specify its [class](Classes.md).

It is possible to combine objects into *object groups*. In this case, the table will show a "Cartesian product" of these objects (i.e., for two objects - all pairs, three objects - triples, etc.). 

In accordance with the order of adding object groups to the form, an ordered *list* of object groups is formed. Accordingly, the group with the maximum number for a certain set of object groups shall be called the *last* group for this set (i.e., the latest). The *last* group for a set of objects is determined similarly: first, a set of object groups into which these objects are included is built, then the last group is determined for the obtained set of object groups.

#### Current object {#currentObject}

Each object on the form has a *current value* at any time. It changes either as a result of [corresponding user actions](Interactive_view.md#objects) in [interactive](Interactive_view.md) view or "virtually" while reading data in [static](Static_view.md) view.

### Properties and actions {#properties}

After defining objects, you can add properties and actions to the form, passing these objects to them as arguments.


:::info
Adding actions is relevant only for [interactive](Interactive_view.md) view. In [static](Static_view.md) view added actions are ignored.
:::


:::info
The behavior of properties and actions in the context of their display on the form is absolutely identical, therefore, in the rest of this section, we will use only the term property (the behavior for actions is completely similar).
:::

  
#### Display group {#drawgroup}

Each property is displayed exactly in one of the object groups on the form (this group shall be called a *display group* of this property). By default, the display group is the last group for the set of objects which this property receives as an input. If necessary, the developer can specify the display group explicitly (with certain [constraints](Structured_view.md#drawgroup) when used in a structured view)

#### Groups-in-columns {#groupcolumns}

By default, a property is displayed in its display group exactly once. In this case, the values of objects which are not in the display group of this property (these objects shall be called *upper*) are used as their current values. However, it is also possible to display one property multiple times so that all object collections are used as the values of certain upper objects (not their current values). With this display of the property, a kind of "matrix" is formed - upper objects x objects of the display group. Thus, to create such a matrix, when adding a property to the form you must specify which *upper* objects (specifically, object groups) must be used to create columns (these object groups shall be called *groups-in-columns*).

By default, all the columns of one property are displayed first, then all the columns of the next one. For properties with the same groups-in-columns, you can specify that their columns alternate: the columns of these properties for each object collection are then displayed side by side, at the place of the first of these properties.

When determining the [display group](#drawgroup) of a property, its groups-in-columns are ignored.

#### Property groups {#propertygroup}

Properties on the form can be combined into [groups](Groups_of_properties_and_actions.md) which, in turn, are used in the interactive ([default design](Form_design.md#defaultDesign)) and [hierarchical](Structured_view.md#hierarchy) form views. By default, a property is included in a group globally (i.e., this inclusion is defined for a property for all forms at once), however, this inclusion can be redefined for particular forms.

#### Default settings

Properties on the form have a large number of display settings in various [views](Form_views.md), most of which can be set not only directly for the property on the form, but also for the property itself (when creating it). These settings will be the default settings, i.e., if the setting is not explicitly set for a specific property on the form, then the setting of the property itself is used. In addition, these default settings are "inherited" when using [composition](Composition_JOIN.md), [single-form selection](Selection_CASE_IF_MULTI_OVERRIDE_EXCLUSIVE.md#single) without an alternative result, and [previous value](Previous_value_PREV.md) operators (i.e., if property `f(a)` has the default width of `10`, then the property `g(a) = f(a) IF h(a)` will also have a width of `10` by default).

### Filters {#filters}

For each form, the developer can create *filters* which will limit the list of object collections available for viewing/selection on the form.

To define a filter, you must specify a property that will be used as a filter condition. The filter will be applied to the table of the object group that is the last for the set of objects which this property takes as input (i.e., similar to the definition of the property *display group*). In this case, only those object collections (rows) for which property values are not `NULL` will be shown. A filter has to use at least one object of the form: one that uses none would have no object group to be applied to, so the platform reports an error for it. A filter has no [groups-in-columns](#groupcolumns): the objects of the other groups are taken by their current values, even if the form displays the same property in columns for all of them. To keep the rows that have a value in at least one column, the filter is given by a property that does not take the objects of the columns, for example by a total over them.

### Orders {#sort}

By default, the object collections of a group are read in ascending order of the objects of the group, taken in the order in which they are listed in the group. An object of a [user class](User_classes.md) is compared by its internal identifier. If necessary, the developer can define the order explicitly by specifying a list of properties that will be used as *orders*. At the same time, for each property in this list, you can specify whether the order should be ascending or descending (by default, the ascending option is used). Object collections with equal values of all the orders are then read in ascending order of the objects of the group, as without orders.

There are two types of orders: *user* orders and *fixed* orders. Only a property on the form can be a user order. In the [interactive view](Interactive_view.md#userfilters) it is applied to the [display group](#drawgroup) of this property, and the user can change the user orders of an object group and add their own. A fixed order can also be a property that is not added to the form. A fixed order, and in the [static view](Static_view.md) a user order as well, is applied to the object group that is the last for the set of objects which the property of the order takes as input, that is, in the same way as a [filter](#filters). A fixed order is not shown to the user, and the user cannot change it.

The object collections of a group are ordered by its user orders first, then by its fixed orders (the orders of each type form a separate list and are applied in its order), and finally by the objects of the group, as when there are no orders. A change of the user orders does not affect the fixed orders, which are still applied after the user ones. Thus the order in which the object collections of a group are read is always uniquely determined.

`NULL` value is always considered to be the smallest value. 

### Language

To create a new form and define its structure, the [`FORM` statement](../language/FORM_statement.md) is used.

### Examples

 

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
;
// declaring an action that will open the invoice print form
print (Invoice invoice)  { PRINT printInvoice OBJECTS i = invoice; } 
```

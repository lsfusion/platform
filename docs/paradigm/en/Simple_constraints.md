---
slug: "/Simple_constraints"
title: 'Simple constraints'
---

The platform currently supports four types of *simple constraints*: *consequence*, *exception*, *equality*, and *definiteness*. For all simple constraints, an *automatic resolution* mechanism is supported. When this is enabled, instead of throwing an error the platform itself restores system integrity.

||Consequence|Exception|Equality|Definiteness|
|---|---|---|---|---|
|Number of properties|`2`|`2...N`|`2`|`1`|
|Description|If the value of one property (the *premise*) is non-`NULL`, the value of the second property (the *consequence*) must also be non-`NULL`|Only one of the values of the specified properties must be non-`NULL`|If the value of one property is non-`NULL` and the value of the second property is non-`NULL`, they must be equal|If all property parameters match specified classes, a non-`NULL` value must be specified for them|
|Implementation|Implemented|**Not yet implemented**|**Not yet implemented**|Implemented|
|Auto-resolution|Two modes are supported:<br/><br/>`LEFT` - if the premise changes to non-`NULL`, change\* the consequence to non-`NULL`<br/><br/>`RIGHT` - if the consequence changes to `NULL`, change the premise to `NULL`<br/>|If one of the properties changes to non-`NULL`, change the rest to `NULL`|If one of the properties changes to a non-`NULL` value, change the second to the same value|`DELETE` - if the value of a property with one parameter of a custom class changes to `NULL`, delete the object that is this parameter.<br/><br/>`DEFAULT` value - if objects whose classes match the parameters classes are added/reclassified, change the property value for these objects to the default value.|

\* A change to `NULL`/non-`NULL` is the following:

-   For [data](Data_properties_DATA.md) properties and the other [mutable](Property_change_CHANGE.md#changeable) ones, except those below - [input](Property_change_CHANGE.md) `NULL` or the [default value](Built-in_classes.md#defaultvalue) for this property value class.
-   For a [conjunction](Logical_operators_AND_OR_NOT_XOR.md) and a selection `a IF b` - input of `NULL`, which goes to the first operand only / a change to non-`NULL` of each operand that is `NULL`.
-   For [membership](Classification_IS_AS.md) to a class - deleting an object / adding an object of a class for which belonging to the class is checked.
-   For an [aggregation](Grouping_GROUP.md) constraint - (only if changing to non-`NULL`) create an object of the base class (`System.Object`), change to non-`NULL` conditions of the aggregation constraint, write the values of the corresponding parameters to all grouping values.

Just as for a basic [constraint](Constraints.md), for each simple constraint, a base event must be defined, which determines when the specified constraint will be checked. 

Note that the definiteness constraint is a special case of the consequence, in which the consequence is a property that must be defined, and the premise is its signature (a property obtained from it using the corresponding operator).

There is also an implicit fifth kind of simple constraint, *uniqueness*, but it is combined with an aggregation operator (which returns this most unique value), and therefore it is not considered here. Together with consequences, this type of constraint allows to implement the [aggregation](Aggregations.md) mechanism. 

### Language

The consequence constraint is created using the [`=>` statement](../language/=gt_statement.md). The definiteness constraint is set with the [`NONULL` option](../language/Property_options.md) specified when a property is declared.

### Examples

```lsf
is(Sku s) = s IS Sku;
// the product must have a barcode and name specified
is(Sku s) => barcode(s);
is(Sku s) => name(s);


CLASS Invoice;
CLASS InvoiceLine;
invoice = DATA Invoice (InvoiceLine);
is(InvoiceLine l) = l IS InvoiceLine;
// for a document line, a document must be specified, and when deleting a document, the lines of this document should be deleted
is(InvoiceLine l) => invoice(l) RESOLVE RIGHT;
// is equivalent to declaring document = DATA Invoice (InvoiceLine) NONULL DELETE;

// aggregation for f(a, b) create an object of class x, whose property a(x) equals a, and property b(x) equals b
CLASS A;
CLASS B;
f = DATA BOOLEAN (A, B);

CLASS X;
a = DATA A(X);
b = DATA B(X);
is (X x) = x IS X;

f(a,b) => [ GROUP AGGR X x WHERE x IS X BY a(x), b(x)](a,b) RESOLVE LEFT;
is(X x) => f(a(x), b(x)) RESOLVE RIGHT;
```

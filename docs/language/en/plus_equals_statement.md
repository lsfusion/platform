---
slug: "/plus_equals_statement"
title: '+= statement'
---

The `+=` statement adds an implementation to an [abstract property](../paradigm/Property_extension.md).

### Syntax

```lsf
abstractProperty(param1, ..., paramN) +=
    [WHEN conditionExpr THEN]
    implementationExpr;
```

### Description

The `+=` statement does not create a new property. It adds another implementation to an already declared abstract property.

For an abstract property of type `CASE`, the `WHEN conditionExpr THEN` block is required. For abstract properties of types `MULTI` and `VALUE`, the `WHEN ... THEN` block is not used and the implementation expression appears directly after `+=`.

The `+=` statement applies to properties only. An implementation of an abstract action is added by the [`ACTION+` statement](ACTION_plus_statement.md): an action body, not an expression, is written after the `+` sign.

The position of the added implementation in the abstract property's [implementation list](../paradigm/Property_extension.md#poly) is determined by the abstract property's `OVERRIDE FIRST` / `OVERRIDE LAST` setting. See the [`ABSTRACT` operator](ABSTRACT_operator.md) for the available modes.

For an abstract property in the [mutually exclusive](../paradigm/Property_extension.md#exclusive) mode (the default for `MULTI`) the platform checks at module finalization, when the server starts, that the conditions of the implementations do not intersect. For the `MULTI` form these are the signatures of the implementations, and an intersection stops the start with the error `signature intersection of property ... for abstract property ...`. In particular, an abstract property without parameters in this mode admits at most one implementation: a second `+=`, even from another module, is such an intersection. A property meant to take several simultaneously applicable implementations, or a default one and an override, is declared in the `OVERRIDE` mode, which is written after the form: `ABSTRACT VALUE` has it by default and applies the implementation added later when it returns a value, falling back to the earlier one. `ABSTRACT MULTI OVERRIDE` applies the more specific signature and, for equal signatures, the implementation added later.

### Parameters

- `abstractProperty`

    [ID](IDs.md#propertyid) of the abstract property being extended.

- `param1, ..., paramN`

    List of [typed parameters](IDs.md#paramid) of the implementation being added. For the `MULTI` and `VALUE` forms, their classes are the signature of the implementation. For the `CASE` form, they type the parameters in the expressions and add no class restriction to the selection condition: the classes for which the implementation is selected follow from `conditionExpr` alone. The list may be empty. The number of parameters must be the same as in the abstract property, and the class of each parameter must be the class of the corresponding parameter of the abstract property or its descendant (see the [inheritance rules for built-in classes](../paradigm/Built-in_classes.md#inheritance)). For a parameter written without a class, each class [inferred](../paradigm/Properties.md#type) for it from `conditionExpr` alone in the `CASE` form, or from `implementationExpr` in the `MULTI` and `VALUE` forms, has to meet this requirement, and a parameter for which no class is inferred does not meet it. These parameters can be used in `implementationExpr` and, for the `CASE` form, in `conditionExpr`.

    If `abstractProperty` is written without a signature in square brackets, a class written in the list is also used to [find](../paradigm/Search_.md) the abstract property, so a written class that does not meet the requirement causes server startup to fail with the error `property '...' is not found`, unless both classes are built-in classes of the same [family](../paradigm/Built-in_classes.md#inheritance). In the other cases, a parameter that does not meet the requirement causes server startup to fail with the error `wrong signature of implementation ... for abstract property ...`. Its `specified` line lists the classes of the parameters of the implementation, and its `expected` line the classes of the parameters of the abstract property: `I/0`, `I/1`, ... are the parameters in their order, counting from zero, and `null` is a parameter without a class. For example, in the `CASE` form a parameter written without a class and not used in `conditionExpr` gives this error, with `null` in its place in the `specified` line. The error for a parameter written without a class is fixed by writing its class in the list, which in the `CASE` form adds no class restriction to the selection condition. Where the implementation has to be selected only for objects of this class, the condition is written as `p IS Class AND (conditionExpr)` with the [`IS` operator](IS_AS_operators.md), which also gives the parameter its class.

- `conditionExpr`

    [Expression](Expression.md) for the selection condition of this implementation. Used only for an abstract property of type `CASE`.

- `implementationExpr`

    Expression for the implementation. Its result class must be compatible with the result class of the abstract property.

### Examples

```lsf
CLASS ABSTRACT AClass;
CLASS BClass : AClass;
CLASS CClass : AClass;
CLASS DClass : AClass;

name(AClass a) = ABSTRACT BPSTRING[50] (AClass);
innerName(BClass b) = DATA BPSTRING[50] (BClass);
innerName(CClass c) = DATA BPSTRING[50] (CClass);
innerName(DClass d) = DATA BPSTRING[50] (DClass);

name(BClass b) = 'B' + innerName(b);
name(CClass c) = 'C' + innerName(c);

name[AClass](BClass b) += name(b);
name(CClass c) += name(c);
name(DClass d) += 'DClass' + innerName(d) IF d IS DClass;
```

```lsf
CLASS Person;
CLASS PersonDocumentType;
name = DATA ISTRING[64] (PersonDocumentType);

caption = ABSTRACT CASE ISTRING[100] (Person, PersonDocumentType);

caption(Person p, PersonDocumentType t) +=
    WHEN p IS Person AND name(t) = 'Passport' THEN 'Passport';
```

```lsf
CLASS Order;
CLASS Sku;
CLASS Stock;
wholesale = DATA BOOLEAN (Order);
wholesalePrice = DATA NUMERIC[14,2] (Sku, Stock);

price = ABSTRACT CASE NUMERIC[14,2] (Order, Sku, Stock);

// the condition uses neither s nor t, so their classes have to be written in the list of parameters,
// and without them the server would fail to start:
// price(o, s, t) += WHEN wholesale(o) THEN wholesalePrice(s, t);
price(Order o, Sku s, Stock t) += WHEN wholesale(o) THEN wholesalePrice(s, t);
```

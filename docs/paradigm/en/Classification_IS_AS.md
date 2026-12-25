---
slug: "/Classification_IS_AS"
title: 'Classification (IS/AS)'
---

*Classification* operators create [properties](Properties.md) that determine whether an object belongs to the [class](Classes.md) specified, which can be a [user class](User_classes.md) or a [built-in class](Built-in_classes.md). The value of the created property depends on whether the object belongs to that class:

| Operator | Object belongs to the class | Object does not belong |
|----------|-----------------------------|------------------------|
| `IS`     | the logical value `TRUE`    | `NULL`                 |
| `AS`     | the object itself, of the class specified | `NULL`    |

The object must be able to belong to the class specified: an object of a built-in class belongs only to classes of the same [family](Built-in_classes.md#inheritance), and an object of a user class only to user classes. If the class of the object is known when the module is loaded, a check for any other class is an error, except for an expression on a parameter whose class is not specified, and for the code of a [metacode](Metaprogramming.md#metacode), where a parameter may be replaced with a value of any class. Classification operators do not convert the object. To convert it to a built-in class, use [type conversion](Type_conversion.md).

### Language

To implement classification operators, [`IS` and `AS` operators](../language/IS_AS_operators.md) are used. 

### Examples 

```lsf
asOrder(object) = object AS Order;

person = DATA Human (Order);
isMale (Order o) = person(o) IS Male;
```

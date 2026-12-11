---
slug: "/New_object_NEW"
title: 'New object (NEW)'
---

The *new object* operator creates an [action](Actions.md) that creates objects of a specified [custom class](User_classes.md) and optionally writes each created object to a [data property](Data_properties_DATA.md). The target class must be a concrete custom class — an object cannot be added to the system without a known concrete class.

The operator has two forms.

-   In the *bulk* form, an object is created for every object collection for which some property (the *condition*) is not `NULL`. The created object can be written to a specified target data property with objects of that collection as its arguments. Each set of argument values of that property must correspond to exactly one created object. The created objects can then be filled by a [loop](Loop_FOR.md#atonce) over all the values of the target property, which iterates them together with the arguments they are written at. The parts of the loop's main action are executed for all of them at once where this is possible. If no target is specified, the created object is not written anywhere.
-   In the *block* form, exactly one object is created and a body that follows the action has read access to the new object through a local name. This form is the natural way to create one object and initialize its properties in the same action. To retain a reference to the created object for subsequent actions, it can be written inside the block to a property, for example a local property.

Objects can also be created inside the [loop](Loop_FOR.md) action, which creates one object per loop iteration and exposes it to the loop body — see the [loop](Loop_FOR.md#addobject) article for the corresponding option. Such a loop creates the objects for all iterations [at once](Loop_FOR.md#atonce) where this is possible.

### Language

To declare an action that creates objects, use the [`NEW` operator](../language/NEW_operator.md). For loop-driven creation, see the `NEW` option of the [`FOR` operator](../language/FOR_operator.md).

### Examples

```lsf
// bulk form: create three Sku objects and write each one into addedSkus(i).
// The loop then fills them, executing each assignment for all of them at once, and reads i in its body
newSkus ()  {
    LOCAL addedSkus = Sku (INTEGER);
    NEW Sku WHERE iterate(i, 1, 3) TO addedSkus(i);
    FOR Sku s = addedSkus(i) DO {
        id(s) <- 425 + i;
        name(s) <- 'New Sku ' + i;
    }
}

// block form: create one Sku and initialize its properties
newSku ()  {
    NEW s = Sku {
        id(s) <- 425;
        name(s) <- 'New Sku';
    }
}

// block form: create a copy of a Sku, sharing the same id and name
copy (Sku old)  {
    NEW new = Sku {
        id(new) <- id(old);
        name(new) <- name(old);
    }
}

// loop-driven creation: one OrderDetail per Sku where in(s) holds
createDetails (Order o)  {
    FOR in(Sku s) NEW d = OrderDetail DO {
        order(d) <- o;
        sku(d) <- s;
    }
}
```

---
slug: "/FOR_operator"
title: 'FOR operator'
---

The `FOR` operator creates an [action](../paradigm/Actions.md) that implements [loop](../paradigm/Loop_FOR.md).

### Syntax

```
FOR expression [ORDER [DESC] orderExpr1, ..., orderExprN]
[TOP topExpr] [OFFSET offsetExpr]
[NOINLINE [([param1, ..., paramN])]] [INLINE]
[NEW [alias =] className]
DO action
[ELSE alternativeAction]
```

It is possible to include a `NEW` block in the operator but not to specify a condition (considered equal to `TRUE`). In this case, the syntax is as follows:

```
NEW [alias =] className
action
```

### Description

The `FOR` operator creates an action that implements a loop. This operator can add its local parameters when defining a condition. These parameters correspond to the objects being iterated and are not parameters of the created action. You can also use a `NEW` block to specify the [class](../paradigm/Classes.md) of the object that will be created for each object collection that meets the condition. The created object is bound to the local parameter named by `alias` (or `added` by default), which can be used in the main action.

The object iteration order in the `FOR` operator can be specified with an `ORDER` block. If a new parameter is declared in the expressions that define the order (a parameter not previously encountered in the `FOR` clause or in the upper context), the condition that all these expressions are non-`NULL` is automatically added.

The main action is specified after the keyword `DO`, and an alternative may be specified after the keyword `ELSE`.

The platform executes the parts of the main action for all iterated object collections at once instead of once per collection where the [loop](../paradigm/Loop_FOR.md#atonce) abstraction allows it. The `NOINLINE` block forbids this for all or for the listed local parameters, and the `INLINE` block lifts the condition that the parts do not depend on one another or on themselves.

In the case when the operator contains a `NEW` block, and no condition is specified, the main action will be called for the created object.

### Parameters

- `expression`

    [Expression](Expression.md) defining a condition. In this expression, you can both access already declared parameters and declare new local parameters.

- `DESC`

    Keyword. Specifies a reverse iteration order for object collections: the direction is reversed for every order expression of the list.

- `orderExpr1, ..., orderExprN`

    A list of expressions that define the order in which object collections will be iterated over. To determine the order, first the value of the first expression is used; then, if equal, the value of the second is used, etc. If the list is undefined, iteration is performed in an arbitrary order.

- `TOP topExpr`

    Only first `n` records will participate in the iteration, where `n` is value of expression `topExpr`.

- `OFFSET offsetExpr`

    Only records with offset `m` will participate in the iteration, where `m` is value of expression `offsetExpr`.

- `NOINLINE`

    Keyword. The main action is executed once per object collection, as the loop is written, instead of its parts being executed for all object collections at once.

- `param1, ..., paramN`

    Local parameters declared in the condition or in the `ORDER` expressions to which `NOINLINE` applies. The loop is executed once per combination of their values, and the remaining parameters are iterated inside it, with the parts executed at once where the conditions allow. With `ORDER` the list is treated as the full one. With `TOP` or `OFFSET` but without `ORDER`, a partial list has no effect on a loop without a `NEW` block, while in a loop with it the objects are created as in a loop without `NOINLINE`, and the main action is then executed once per created object. A full list still applies. The list can be empty: `NOINLINE ()` has no effect.

- `INLINE`

    Keyword. The condition that the parts of the main action do not depend on one another or on themselves is not checked: every part that can be executed at once is executed for all object collections at once, before the other parts, even when it depends on them or on itself. Inside a branching operator, the block form of the [`NEW` operator](NEW_operator.md) or a nested `FOR` without its own `INLINE` the condition is still checked. This can change the result, for example when the main action reads the values it writes for other object collections, as described in the loop abstraction. The other conditions still apply. With `NOINLINE`, `INLINE` applies only where `NOINLINE` still allows execution at once, as described for the parameter list, so with a full list it has no effect.

- `alias`

    The name of the local parameter that will correspond to the object being created. [Simple ID](IDs.md#id). If omitted, the parameter is named `added`.

- `className`

    The name of the class of the object to create. Defined by a [class ID](IDs.md#classid).

- `action`

    [Context-dependent action operator](Action_operators.md#contextdependent) describing the main action.

- `alternativeAction`

    Context-dependent action operator defining an alternative action. Parameters added when defining the condition/creating the object cannot be used as parameters of this action.

### Examples

```lsf
name = DATA STRING[100] (Store);

testFor()  {
    LOCAL sum = INTEGER ();
    FOR iterate(i, 1, 100) DO {
        sum() <- sum() (+) i;
    }

    FOR in(Sku s) DO {
        MESSAGE 'Sku ' + id(s) + ' was selected';
    }

    FOR Store st IS Store DO { // iterating over all objects of the Store class
        FOR in(st, Sku s) DO { // iterating over all Sku for which in is set
            MESSAGE 'There is Sku ' + id(s) + ' in store ' + name(st);
        }

    }
}

newSku ()  {
    NEW s = Sku {
        id(s) <- 425;
        name(s) <- 'New Sku';
    }
}

copy (Sku old)  {
    NEW new = Sku {
        id(new) <- id(old);
        name(new) <- name(old);
    }
}

createDetails (Order o)  {
    FOR in(Sku s) TOP 100 NEW d = OrderDetail DO {
        order(d) <- o;
        sku(d) <- s;
    }
}

showLastSkus ()  {
    // DESC is written once, before the order expressions, and reverses the order by each of them:
    // by id descending, then by the Sku itself descending. A DESC after an expression
    // (ORDER id(s) DESC, s) is not accepted here
    FOR in(Sku s) ORDER DESC id(s), s TOP 3 DO {
        MESSAGE 'Sku ' + id(s);
    }
}

createSkus (INTEGER n)  {
    // both assignments read only the loop parameter i, so each of them is executed for all the created Sku at once.
    // With name(s) <- 'Sku ' + id(s) the second one would read what the first one changes,
    // and both would be executed once per Sku
    FOR iterate(INTEGER i, 1, n) NEW s = Sku DO {
        id(s) <- i;
        name(s) <- 'Sku ' + i;
    }
}

copySkus ()  {
    // each assignment reads the property it changes, at the source Sku, so without INLINE
    // the loop would be executed once per Sku. INLINE is safe here, since each copy reads only
    // the values of its own source, which the loop does not change. With id(c) <- (GROUP MAX id(Sku x)) + 1
    // it would change the result: every copy would get the same id
    FOR in(Sku s) INLINE NEW c = Sku DO {
        id(c) <- id(s) + 1000;
        name(c) <- name(s);
    }
}
```

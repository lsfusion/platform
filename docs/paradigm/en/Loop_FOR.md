---
slug: "/Loop_FOR"
title: 'Loop (FOR)'
---

The *loop* operator creates an [action](Actions.md) that iterates all object collections for which the defined *condition* is met, and executes a defined action for each such object collection (let's call it the *main one*). You can also define an *alternative action* that will be executed only if no object collections have been found that meet the condition. The condition itself is defined as a certain [property](Properties.md). Let's say that the condition is *satisfied* if the value of this property is not `NULL`. 

The set of iterated object collections is fixed before the loop starts: the condition is evaluated once, the matching object collections are read, and the main action is then executed once per collection in that set. Changes made by the main action — even to the data underlying the condition — do not affect the set being iterated. Parts of the main action can be [executed for all the collections at once](#atonce).

By default, object collections are iterated in arbitrary order. The developer can explicitly define this order by specifying a list of properties used as sort keys: object collections are compared by the value of the first property, ties are broken by the second property, and so on. The whole list is used in ascending order by default. The developer can request descending order, in which case it applies to the entire list.

If several iterated object collections write a value into the same property for the same arguments, the value written for the last of them in the iteration order remains, `NULL` included.

As for other [set operations](Set_operations.md), the condition must be such that the operation is [correct](Set_operations.md#correct).

Inside the main action, the [interruption operator](Interruption_BREAK.md) exits this loop, the [next iteration operator](Next_iteration_CONTINUE.md) moves to the next object collection in the same set, and the [exit operator](Exit_RETURN.md) propagates outward, exiting the surrounding action call.

### Adding an object {#addobject}

This operator also allows you to create an object of a specified concrete [custom class](User_classes.md) for each iterated object collection. This object can then be used in the main action as a parameter.

### Execution for all object collections at once {#atonce}

The platform can execute a part of the main action for all the iterated object collections at once, as one operation over the whole set, instead of once per collection. The result is the same as when the main action is executed once per collection, only the execution differs, with the following exceptions:

- a change over a set of objects does not guarantee cutting a string longer than the length of the string class of the property it is written to (see [type conversion](Type_conversion.md));
- a computation that does not depend on the iterated collections, such as reading a date from a text that is not a date, can be performed and fail even if the main action does not reach it for any collection (see [property change](Property_change_CHANGE.md)), and one that depends on them can fail for collections that the condition of the loop excludes, since a part executed at once computes it together with that condition (see [type conversion](Type_conversion.md));
- an operation over the whole set reads the [current time](System_Time.md) once for all the collections, so it is the same for all of them;
- in a part executed at once, an action that changes no properties but, for example, [writes a file](Write_file_WRITE.md), is executed for all the collections before the remaining parts, so such actions can be executed in a different order;
- if the main action fails with an error, the changes made before the error can differ, since each part executed at once is executed for all the collections before the next part;
- the objects that the loop creates are all created before the main action is executed, as described below.

The main action is divided into parts: the actions of a [sequence](Sequence.md), including the actions of a nested sequence and of a [called](Call_EXEC.md) action whose arguments, if any, are all different parameters, unless the called action contains an [exit](Exit_RETURN.md) operator. A main action that is not a sequence is divided as a sequence of this one action. A part is executed at once if it is one of the following and does not depend on the other parts:

- a [property change](Property_change_CHANGE.md);
- a [class change](Class_change_CHANGECLASS_DELETE.md), the deletion of objects included;
- a [branching](Branching_CASE_IF_MULTI.md) with one condition and no alternative action;
- a nested loop with no alternative action that iterates all object collections satisfying its condition, without limiting their number or skipping the first of them, a loop that creates objects included;
- the block form of the [new object](New_object_NEW.md) operator, which is executed as such a nested loop that creates one object for each collection (with auto-filling of links to parent objects, it is executed one collection at a time, but still before the remaining parts).

A part does not depend on the other parts if no other part reads a property it changes, it reads no property another part changes, no other part changes the same property, and it does not read a property it changes itself. For a branching or a nested loop, only its condition counts in the last check, and the actions inside it are divided into parts by the same rules. A property also counts as read when a property calculated from it is read: a part that changes a property and reads, for example, its maximum over all objects depends on itself.

The parts executed at once go first, in the order they are written, each for the whole set. The remaining parts are then executed once per object collection, in the iteration order: the parts that depend on other parts or on themselves, a [recursive loop](Recursive_loop_WHILE.md), a branching with several conditions or an alternative action, a nested loop with an alternative action, a limited number of iterated collections or skipped first collections, and actions of other kinds. Since the parts executed at once neither read what the remaining parts change nor change what they read, this order gives the same result as executing the whole main action once per collection, with the exceptions listed above.

The whole main action, including the parts that could be executed at once, is executed once per object collection when:

- it contains, directly or in an action it calls, an operator that [interrupts](Interruption_BREAK.md) this loop, [moves](Next_iteration_CONTINUE.md) this loop or a loop nested in it to the next iteration, [exits](Exit_RETURN.md) the action containing the loop, [applies](Apply_changes_APPLY.md) the changes of the session in which the loop is executed, [cancels](Cancel_changes_CANCEL.md) the changes of this or a new session, [shows a message](Show_message_MESSAGE_ASK.md), [opens a form](Open_form.md), [exports data](Data_export_EXPORT.md), [sends an email](Send_mail_EMAIL.md), [evaluates lsFusion code](Eval_EVAL.md) or [executes Java code](Internal_call_INTERNAL.md#java), even if this operator is never executed (an operator in an action executed in a [new thread](New_threads_NEWTHREAD_NEWEXECUTOR.md) does not count);
- none of its parts can be executed at once;
- the loop does not create objects, the iteration order depends on a property that a part executed at once changes, and the main action consists of several parts or the loop limits the number of iterated collections or skips the first of them.

When the loop [creates objects](#addobject), they are created for all the collections at once, in the iteration order, before the main action is executed, so the main action sees all of them, for example when it counts the objects of their class. The main action is then executed for the created objects, in the order of their creation, by the same rules. The objects are created at once even if no part of the main action can be executed at once, and they are created one per iteration if the main action contains one of the operators listed above or the developer forbids execution at once for all the loop's parameters.

The developer can forbid execution at once for all the loop's parameters or, in a loop with no iteration order, no limit on the number of iterated collections and no skipped collections, for some of them: the loop is then executed once per combination of their values, and the other parameters are iterated inside it by the same rules. If such a loop creates objects, they are created separately for each combination: at once for all its collections, unless the main action contains one of the operators listed above. Of the objects that the loop creates, the main action then sees only those created so far. The developer can also lift the condition that a part does not depend on the other parts: every part of the kinds listed above is then executed at once, before the remaining parts, unless the whole main action is executed once per collection. Inside a branching or a nested loop, the parts are still checked by the usual rules, unless the nested loop lifts this condition itself. The result stays the same if no two parts change the same property and, of the properties that the loop changes, the main action reads only those that the parts executed at once change, only values that it does not write for other collections, and only in the part that changes them or in the parts after it. Otherwise it can change, for example when the main action reads the values it writes for other collections, such as the maximum of a changed property over all objects or a sum accumulated over the collections, or the values that a part executed once per collection computes: that part is executed after the parts executed at once, so they read the values from before the loop.

### Language

The syntax of the loop operator is described by the [`FOR` operator](../language/FOR_operator.md).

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
    FOR in(Sku s) NEW d = OrderDetail DO {
        order(d) <- o;
        sku(d) <- s;
    }
}
```

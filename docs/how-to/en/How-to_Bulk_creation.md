---
slug: "/How-to_Bulk_creation"
title: 'How-to: Bulk creation of objects'
---

Generating test or demo data, migrating data and importing it often mean creating many objects and filling their properties: a bulk insert. Such an action is usually fast when the platform executes each of its operations for all the objects at once instead of once per object: the number of queries it sends to the database then hardly depends on the number of objects. A [loop](../paradigm/Loop_FOR.md) that creates and fills objects can create them for all the iterations at once and execute the same way each part of its body that does not depend on the other parts (see [execution at once](../paradigm/Loop_FOR.md#atonce)). The examples below show loops that are executed this way.

The examples use books and orders, as well as the `iterate[INTEGER, INTEGER, INTEGER]` and `mod[…, …]` properties of the [`Utils`](../paradigm/System_Utils.md) system module. `iterate(i, 1, n)` is not `NULL` for the integers from 1 to `n`, and for 1 also when `n` is less than 1, so the actions below expect positive counts:

```lsf
REQUIRE Utils;

CLASS Book 'Book';
name 'Name' = DATA ISTRING[50] (Book);
number 'Number' = DATA INTEGER (Book);
price 'Price' = DATA NUMERIC[14,2] (Book);

CLASS Order 'Order';
number 'Number' = DATA INTEGER (Order);
date 'Date' = DATA DATE (Order);

CLASS OrderDetail 'Order line';
order 'Order' = DATA Order (OrderDetail) NONULL DELETE;
book 'Book' = DATA Book (OrderDetail);
quantity 'Quantity' = DATA NUMERIC[15,3] (OrderDetail);
price 'Price' = DATA NUMERIC[14,2] (OrderDetail);
```

## Example 1 {#example-1}

### Task

We need an action that creates a given number of books with generated names and prices, for example as test data.

### Solution

```lsf
generateBooks 'Generate books' (INTEGER count)  {
    FOR iterate(INTEGER i, 1, count) NEW b = Book DO {
        name(b) <- 'Book ' + i;
        price(b) <- 10 + mod(i, 90);
    }
}
```

The loop creates all the books at once and then executes each assignment for all of them at once: the assignments read the number `i`, which is available in the loop body, and no property that the loop changes.

## Example 2

### Task

We need an action that creates a given number of books numbered after the largest number of the existing books, with the number of a book in its name.

### Solution

```lsf
lastNumber 'Last number' = GROUP MAX number(Book b);

// Option 1
addBooks 'Add books' (INTEGER count)  {
    LOCAL start = INTEGER ();
    start() <- OVERRIDE lastNumber(), 0;
    FOR iterate(INTEGER i, 1, count) NEW b = Book DO {
        number(b) <- start() + i;
        name(b) <- 'Book ' + (start() + i);
    }
}

// Option 2
addBooksThenName 'Add books' (INTEGER count)  {
    LOCAL start = INTEGER ();
    LOCAL added = BOOLEAN (Book);
    start() <- OVERRIDE lastNumber(), 0;
    FOR iterate(INTEGER i, 1, count) NEW b = Book DO {
        number(b) <- start() + i;
        added(b) <- TRUE;
    }
    name(Book b) <- 'Book ' + number(b) WHERE added(b);
}
```

Both options give the same result, and both are executed for all the new books at once. The largest number is read into the local property `start[]` before the loop. Had the loop body read `lastNumber[]` itself — `number(b) <- (OVERRIDE lastNumber(), 0) + 1` — the assignment would read the maximum of the property it changes and would be executed once per book. The same holds when one assignment reads a property that another one changes: with `name(b) <- 'Book ' + number(b)` in the loop of the first option both assignments would be executed once per book. Such a value is therefore computed from what is known before the loop, as in the first option, or by a separate statement after the loop, as in the second one, which marks the books it creates in the local property `added[Book]` so that this statement changes only them.

The largest number is read when the action is executed, so if two sessions execute it before either of them saves its changes, they give their books the same numbers. Numbering that handles the simultaneous creation of objects is shown in [Numbering](How-to_Numbering.md).

## Example 3 {#example-3}

### Task

We need an action that creates a given number of orders with a given number of lines in each of them, for example as test data.

### Solution

```lsf
generateOrders 'Generate orders' (INTEGER orders, INTEGER lines)  {
    FOR iterate(INTEGER i, 1, orders) NEW o = Order DO {
        number(o) <- i;
        date(o) <- currentDate();
        FOR iterate(INTEGER j, 1, lines) NEW d = OrderDetail DO {
            order(d) <- o;
            quantity(d) <- j;
            price(d) <- 10 * j;
        }
    }
}
```

The nested loop is executed for all the orders at once as well: the lines of all the orders are created at once, and each assignment is executed for all the lines at once. The order `o` is available in the nested loop as its parameter.

## Example 4

### Task

Similar to [**Example 3**](#example-3), but each book has a mark, and a line for each marked book must be added to every order of a given date.

```lsf
selected 'Selected' = DATA BOOLEAN (Book);
```

### Solution

```lsf
// Option 1
addSelectedBooks 'Add selected books' (DATE dt)  {
    FOR date(Order o) = dt AND selected(Book b) NEW d = OrderDetail DO {
        order(d) <- o;
        book(d) <- b;
        price(d) <- price(b);
    }
}

// Option 2
addSelectedBooksTo 'Add selected books' (DATE dt)  {
    LOCAL detail = OrderDetail (Order, Book);
    NEW OrderDetail WHERE date(Order o) = dt AND selected(Book b) TO detail(o, b);
    FOR OrderDetail d = detail(Order o, Book b) DO {
        order(d) <- o;
        book(d) <- b;
        price(d) <- price(b);
    }
}
```

Both options create a line for each pair of an order and a book at once and then execute each assignment for all the lines at once. In the second option the [`NEW` operator](../language/NEW_operator.md) writes each line to the local property `detail[Order, Book]`. The loop over this property reads the order and the book the line was created for as its parameters, so no search for them is needed, and after the loop the action can still find the line of each pair in `detail[Order, Book]`.

## Example 5 {#example-5}

### Task

Similar to [**Example 1**](#example-1), but a large number of books is created, and the changes are to be saved in batches of a given size, so that each batch is saved in a transaction of its own.

### Solution

```lsf
generateBooksInBatches 'Generate books in batches' (INTEGER batches, INTEGER size)  {
    FOR iterate(INTEGER k, 1, batches) ORDER k DO NEWSESSION {
        FOR iterate(INTEGER i, (k - 1) * size + 1, k * size) NEW b = Book DO {
            name(b) <- 'Book ' + i;
            price(b) <- 10 + mod(i, 90);
        }
        APPLY;
    }
}
```

The outer loop is executed once per batch, as intended: its main action, a [new change session](../language/NEWSESSION_operator.md), is not a part that can be executed for all the batches at once. Each batch is created in a session of its own and saved by the [`APPLY` operator](../language/APPLY_operator.md), and the inner loop creates and fills all the books of the batch at once. If the apply of a batch is canceled, for example because a [constraint](../paradigm/Constraints.md) is violated, the loop goes on with the next batch, and whether a batch was saved is shown after `APPLY` by the [`canceled[]`](../paradigm/Apply_changes_APPLY.md) property of its session. An error while saving a batch stops the action. In both cases the batches saved before it stay saved. If the action is executed during an apply transaction, for example in a global event handler, no new sessions are created, and all the batches are saved in that transaction (see [new session](../paradigm/New_session_NEWSESSION_NESTEDSESSION.md)).

## Example 6

### Task

We need to check that the loop of an action creating objects is executed for all the objects at once.

### Solution

Turn on the `EXPLAIN ANALYZE` mode for the user (`Service.explainAnalyzeMode[User]`) and set the time threshold `explainThreshold` of the [`explain` log](../paradigm/Journals_and_logs.md#logsettings) to `0`: the log then receives the queries of the action whatever their time. Run the action for some number of objects of the loop being checked and for ten times as many, with its other parameters unchanged (in [**Example 5**](#example-5), change the size of the batches, not their number), and compare the number of the queries of this loop recorded in the log (the lsFusion stack of each record shows which action sent the query), without the queries of the [event](../paradigm/Events.md) handlers executed when the action saves its changes: it hardly changes when the loop is executed for all the objects at once, and grows in proportion to the number of objects when the loop is executed once per object and the log receives queries for each of them. The time of the action shows this only roughly: a set operation over ten times as many objects can also take much longer.

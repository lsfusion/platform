---
slug: "/How-to_FOR"
title: 'How-to: FOR'
---

## Example 1

### Task

We have a list of books with titles.

```lsf
CLASS Book 'Book';
name 'Name' = DATA ISTRING[50] (Book);

FORM books 'Books'
    OBJECTS b = Book
    PROPERTIES(b) name, NEW, DELETE
;

NAVIGATOR {
    NEW books;
}
```

We need to find all the books containing a given line and display a message with their names and internal codes.

### Task

```lsf
findNemo 'Find book' ()  {
    FOR name(Book b) LIKE '%Nemo%' DO {
        MESSAGE 'Found book ' + name (b) + ' with internal code ' + b;
    }
}
EXTEND FORM books
    PROPERTIES() findNemo
;
```

Use the [`LIKE` operator](../language/LIKE_operator.md) to identify whether a given line contains another line: `%` in its pattern stands for any number of characters. The comparison is case-insensitive, since `name[Book]` is of the `ISTRING[50]` class.

## Example 2

### Task

Similar to [**Example 1**](#example-1).

We need to create an action that creates 100 new books with certain titles.

### Solution

```lsf
add100Books 'Add 100 books' ()  {
    // Option 1
    FOR iterate(INTEGER i, 1, 100) NEW b = Book DO {
        name(b) <- 'Book ' + i;
    }

    // Option 2
    FOR iterate(INTEGER i, 1, 100) DO {
        NEW b = Book {
            name(b) <- 'Book ' + i;
        }
    }
}

EXTEND FORM books
    PROPERTIES() add100Books
;
```

Both these implementations will provide the same result.

To solve this task, use the `iterate` property (defined in the `Utils` system module) which returns `TRUE` for all integers in the range.

## Example 3

### Task

Similar to [**Example 1**](#example-1), but with the order logic. Each order contains lines where books and discount prices are specified.

```lsf
CLASS Order 'Order';

CLASS OrderDetail 'Order line';
order 'Order' = DATA Order (OrderDetail) NONULL DELETE;
book 'Book' = DATA Book (OrderDetail);
nameBook 'Book' (OrderDetail d) = name(book(d));

price 'Price' = DATA NUMERIC[14,2] (OrderDetail);

discount 'Discount, %' = DATA NUMERIC[8,2] (OrderDetail);
discountPrice 'Discount price' = DATA NUMERIC[14,2] (OrderDetail);
```

We need to create an action that applies a discount to all the lines with prices above 100.

### Solution

```lsf
makeDiscount 'Make discount' (Order o)  {
    // Option 1
    FOR order(OrderDetail d) = o AND price(d) > 100 DO {
        discount(d) <- 10;
        discountPrice(d) <- price(d) * (100.0 - discount(d)) / 100.0;
    }

    // Option 2
    discount(OrderDetail d) <- 10 WHERE order(d) = o AND price(d) > 100;
    discountPrice(OrderDetail d) <- price(d) * (100.0 - discount(d)) / 100.0 WHERE order(d) = o AND price(d) > 100;
}
```

Both these implementations will provide the same result. They can, however, differ greatly in cost. The loop of Option 1 is executed row by row because its second assignment reads `discount[OrderDetail]`, which the first one changes (see [execution at once](../paradigm/Loop_FOR.md#atonce)). If the second assignment did not read it — for example, `discountPrice(d) <- price(d) * 0.9` — the loop would execute both assignments for all the lines at once, as Option 2 does. Besides executing row by row, the loop may pay query compilation on every iteration: when the assigned expression contains aggregate subqueries, the compiled query is not always reused between iterations, and even on small data an iteration can take seconds. The set-based variant compiles its query once. A large branching assignment is better split into several simple set-based assignments, which compile faster still. When an action is slow because of compilation, the profiling log shows app time far exceeding SQL time.

The opposite case is also possible, where the row-by-row variant wins. If the assigned value is a `GROUP` aggregate with bounds correlated to the updated row (for example, a sum over a time window derived from the row's own timestamp), and both the updated set and the aggregated class are large, the set-based variant can compile to a query that materializes an updated-rows × whole-class intermediate: multi-minute execution and heavy temporary-file spill instead of per-row index lookups. Such an assignment should be rewritten row by row — `FOR <condition over the updated rows> NOINLINE DO prop(row) <- <aggregate>`: with a suitable [index](../paradigm/Indexes.md) on the aggregated class the single-row aggregate can execute as an index lookup with bounded memory. The `NOINLINE` option is needed so that the compiler does not merge a loop with a single assignment back into a set-based query. When the compiler merges the loop into a set-based assignment, a value independent of the row can be computed even when no row matches, so a computation that fails on its input (a date parsed from arbitrary text) can fail the action with nothing selected; `NOINLINE` keeps that computation inside the iterations (see [property change](../paradigm/Property_change_CHANGE.md)).

## Example 4

### Task

Similar to [**Example 3**](#example-3), but a default price was added for each book.

```lsf
price 'Price' = DATA NUMERIC[14,2] (Book);
```

We need to create an action that adds all the books with prices above 100 to the order.

### Solution

```lsf
addSelectedBooks 'Add marked books' (Order o)  {
    // Option 1
    FOR price(Book b) > 100 NEW d = OrderDetail DO {
        order(d) <- o;
        book(d) <- b;
        price(d) <- price(b);
    }

    // Option 2
    FOR price(Book b) = NUMERIC[14,2] p AND p > 100 NEW d = OrderDetail DO {
        order(d) <- o;
        book(d) <- b;
        price(d) <- p;
    }
}
```

Both these implementations will provide the same result.

## Example 5

### Task

Similar to [**Example 3**](#example-3).

We need to create an action that shows the total price of the order lines for each book of the order.

### Solution

```lsf
showBookTotals 'Show totals by book' (Order o)  {
    FOR NUMERIC[14,2] total = [GROUP SUM price(OrderDetail d) IF order(d) = o BY book(d)](Book b) DO {
        MESSAGE name(b) + ': ' + total;
    }
}
```

The groups to iterate over are defined by the `BY` block, so the [`GROUP` operator](../language/GROUP_operator.md) is written as an inline definition in the brackets of the [`JOIN` operator](../language/JOIN_operator.md), and its argument declares the new parameter `b`: the loop iterates over the books that have lines in the order. The order `o` is used inside the brackets, so it is passed automatically and is not listed among the arguments. The parameter `d` declared inside the brackets belongs to the `GROUP` operator and is not available in the loop.

---
slug: "/How-to_Events"
title: 'How-to: Events'
---

## Example 1

### Task

We have an order with a date, a number and a marker of whether it is closed.

```lsf
CLASS Order 'Order';
isClosed 'Closed' = DATA BOOLEAN (Order);
date 'Date' = DATA DATE (Order);
number 'Number' = DATA INTEGER (Order);
```

We need to make it so that orders are closed automatically at the end of the day.

### Solution

```lsf
// Option 1
WHEN SET(date(Order o) < currentDate()) DO
    isClosed(o) <- TRUE;

// Option 2
WHEN CHANGED(currentDate()) AND date(Order o) < currentDate() DO
    isClosed(o) <- TRUE;
```

In the first case, the event will only be executed in one transaction at the time the expression inside the [`SET` operator](../paradigm/Change_operators_SET_CHANGED_etc.md) operator changes. That is, at the moment when the order date becomes smaller than the current date. However, if the user manually changes the order date to one greater than the current date and saves, the system will automatically execute this event and close the order. Therefore, the second option is preferable, since it will only come into effect when the current date changes at midnight.

## Example 2

### Task

Similar to [**Example 1**](#example-1), but the order contains lines for the quantity, price and total.

```lsf
CLASS OrderDetail 'Order line';
order 'Order' = DATA Order (OrderDetail) NONULL DELETE;

quantity 'Qty' = DATA NUMERIC[15,3] (OrderDetail);
price 'Price' = DATA NUMERIC[14,2] (OrderDetail);
sum 'Amount' = DATA NUMERIC[16,2] (OrderDetail);
```

We need to make it so that when the price or quantity changes, their product is automatically recorded as the total amount.

### Solution

```lsf
WHEN LOCAL (CHANGED(quantity(OrderDetail d)) OR CHANGED(price(d)))
            AND NOT CHANGED(sum(d)) DO {
    sum(d) <- NUMERIC[16,2](quantity(d) * price(d));
}
```

Events of type `LOCAL` count all property changes relative not to the state of the database but to the values at the end of the previous execution of local events in the session (after each change on a form, when a form is opened, at the start of applying changes), whether or not this event fired then. We need to check that `sum[OrderDetail]` has not changed since then, to avoid erasing an amount set together with the quantity or price. For example, if order lines have been imported from a file, in which the quantity, price and amount are recorded, then this event does not overwrite the imported amount. An amount entered earlier, before the previous execution of local events, no longer counts as changed, so it is recalculated.

## Example 3 {#example-3}

### Task

Similar to [**Example 2**](#example-2), but a book is specified for the order line. Each book also has a default price.

```lsf
CLASS Book 'Book';
name 'Name' = DATA ISTRING[50] (Book);
price 'Price' = DATA NUMERIC[14,2] (Book);

book 'Book' = DATA Book (OrderDetail);
nameBook 'Book' (OrderDetail d) = name(book(d));

FORM order
    OBJECTS o = Order PANEL
    PROPERTIES(o) date, number

    OBJECTS d = OrderDetail
    PROPERTIES(d) nameBook, quantity, price, sum
    FILTERS order(d) = o
;
```

We need to make sure that when the book is changed, the price is automatically appended to the order line. This event should only work on the order edit form.

### Solution

```lsf
WHEN LOCAL FORMS order SETCHANGED(book(OrderDetail d)) DO {
    price(d) <- price(book(d));
}
```

In this case, the event will be triggered only when the book is changed or set. When a book is dropped, the price will not change.

Without the `FORMS` block, this event would be triggered by any change to the order line book. For example, when an order was imported in any other form.

## Example 4

### Task

Similar to [**Example 1**](#example-1).

We need to organize logging of the deletion of orders

### Solution

```lsf
CLASS OrderLog 'Order deletion log';
date 'Order date' = DATA DATE (OrderLog);
number 'Order number' = DATA INTEGER (OrderLog);

dateTime 'Date' = DATA DATETIME (OrderLog);
user 'User' = DATA User (OrderLog);

WHEN DROPPED(Order o IS Order) DO {
    NEW l = OrderLog {
        date(l) <- PREV(date(o));
        number(l) <- PREV(number(o));

        dateTime(l) <- currentDateTime();
        user(l) <- currentUser();
    }
}
```

When deleting an order and triggering an event with the `DROPPED` modifier, it is important to remember that the object no longer exists and all properties that take it as input will give `NULL` values. Therefore, we need to access them not directly, but through the `PREV` operator.

## Example 5

### Task

Similar to [**Example 1**](#example-1). The order has a status.

```lsf
status 'Status' = DATA ISTRING[20] (Order);

CLASS OrderStatusLog 'Order status history';
order 'Order' = DATA Order (OrderStatusLog) NONULL;
status 'Status' = DATA ISTRING[20] (OrderStatusLog);
dateTime 'Date' = DATA DATETIME (OrderStatusLog);
```

We need to log every change of the order status.

### Solution

```lsf
WHEN CHANGED(status(Order o)) AND o IS Order DO {
    NEW l = OrderStatusLog {
        order(l) <- o;
        status(l) <- status(o);
        dateTime(l) <- currentDateTime();
    }
}
```

[The condition of a simple event is also checked on objects deleted in the session](../paradigm/Simple_event.md): when an order is deleted, its data properties are reset to `NULL`, so without `o IS Order` the event would also fire on deletion — a history record would be created for the already deleted order. Its `order(l)` link would also be reset to `NULL` at apply (the value is no longer valid for the deleted object), and the `NONULL` would block the deletion of the order even though no deletion prohibition is declared anywhere. For the deleted order `o IS Order` returns `NULL`, and the event does not occur. When, on the contrary, deletion itself must be logged, an event with the `DROPPED` modifier reading the old values via `PREV` is used, as in [**Example 4**](#example-4).

## Example 6

### Task

Similar to [**Example 3**](#example-3), but each book also has a retail price, which follows the price of the book: when the price is changed, the retail price takes the new value, and when the price is dropped, the retail price stays. The prices of many books can be imported at once.

```lsf
retailPrice 'Retail price' = DATA NUMERIC[14,2] (Book);
```

### Solution

```lsf
// Option 1
WHEN CHANGED(price(Book b)) INLINE DO
    retailPrice(b) <- OVERRIDE price(b), retailPrice(b);

// Option 2
WHEN SETCHANGED(price(Book b)) DO
    retailPrice(b) <- price(b);
```

Without `INLINE`, the handler of a simple event, like the main action of a [loop](../paradigm/Loop_FOR.md#atonce), is executed for all the books at once only where its parts do not read what they change. In the first option the handler reads `retailPrice[Book]`, which it changes, so without `INLINE` it would be executed once per book, and an import of the prices of many books would send the database a number of queries proportional to the number of books. With `INLINE` it is executed for all the books at once, which is safe here: each book reads only its own retail price. The second option does not read the retail price at all: the event occurs only when the price is changed to a non-`NULL` value, so the handler simply copies it.

---
slug: "/How-to_Filtering_and_ordering"
title: 'How-to: Filtering and ordering'
---

## Example 1

### Task

There are remaining books in stock.

```lsf
CLASS Book 'Book';
name 'Name' = DATA ISTRING[100] (Book);

CLASS Stock 'Warehouse';
name 'Name' = DATA ISTRING[100] (Stock);

// for example it is made a data property, although usually it is calculated
balance 'Balance' = DATA INTEGER (Book, Stock); 
```

We need to create a form to display the balances of books in a given stock in alphabetical order.

### Solution

```lsf
FORM onStockObject 'Balances'
    OBJECTS s = Stock PANEL
    PROPERTIES(s) name SELECTOR

    OBJECTS b = Book
    PROPERTIES READONLY name(b), balance(b, s)
    ORDERS name(b)

    // Option 1
    FILTERS balance(b, s)

    // Option 2
    FILTERGROUP bal
        FILTER 'With positive balance' balance(b, s) > 0 'F10'
        FILTER 'With negative balance' balance(b, s) < 0 'F9'
        FILTER 'With balance' balance(b, s) 'F8' DEFAULT
        FILTER 'No remainder' NOT balance (b, s) 'F7'
;
```

Option 1 sets up a fixed filter that the user cannot remove. Option 2 allows the user to choose between predefined criteria (by default the one for which the `DEFAULT` option is set).

## Example 2

### Task

Similar to [**Example 1**](#example-1).

We need to create a form to display remaining books in several warehouses, with the possibility of filtering by a specific warehouse. Ordering should be first by warehouse, and within that by book title.

### Solution

If only this list needs the filter and the rows can be filtered by the warehouse's name, it is enough to add the `FILTER` option to the property: `name(s) FILTER`, as in [**Example 4**](#example-4). The solution below, with a local property, is needed when the list must show the balances of one specific warehouse and not of all the warehouses with a matching name, or when other logic also reads the selected warehouse, such as an action or the filter of another object group.

```lsf
filterStock = DATA LOCAL Stock ();
nameFilterStock 'Warehouse' = name(filterStock());

FORM onStockLocal 'Balances'
    PROPERTIES() nameFilterStock

    OBJECTS sb = (s = Stock, b = Book)
    PROPERTIES READONLY name(s), name(b), balance(b, s)
    ORDERS name(s), name(b)

    FILTERS s = filterStock() OR NOT filterStock()
;
```

In this case a warehouse cannot be declared via the `OBJECTS` block, because then not specifying a warehouse for filtering will not be an option.

The condition `s = filterStock() OR NOT filterStock()` makes the filter *optional*: while the filter value is empty (`filterStock()` is `NULL`), the `OR NOT` branch is true for every row and the form shows all records. Once a warehouse is selected, only its rows remain.

## Example 3

### Task

There is a list of orders for certain customers

```lsf
CLASS Customer 'Customer';
name 'Name' = DATA ISTRING[100] (Customer);

CLASS Order 'Order';
date 'Date' = DATA DATE (Order);

customer 'Customer' = DATA Customer (Order);
nameCustomer 'Customer' (Order o) = name(customer(o));
```

We need to create a form to display the list of orders allowing to filter by date and/or customer. By default, orders should be in descending date order.

### Solution

```lsf
filterCustomer = DATA LOCAL Customer ();
nameFilterCustomer 'Customer' = name(filterCustomer());

FORM orders 'Orders'
    PROPERTIES() nameFilterCustomer

    OBJECTS dates = (dateFrom = DATE, dateTo = DATE) PANEL
    PROPERTIES df = VALUE(dateFrom), dt = VALUE(dateTo)

    OBJECTS o = Order
    PROPERTIES(o) READONLY do = date, nameCustomer
    ORDERS do DESC
    FILTERS date(o) >= dateFrom, date(o) <= dateTo,
            customer(o) = filterCustomer() OR NOT filterCustomer()
;
```

It should be noted that the dates in this case should always be selected (by default, the current date will be set when the form is opened). But it is possible not to select a customer. If only this list needs the filter by customer and the orders can be filtered by the customer's name, `nameCustomer FILTER` is enough instead of the local property, its field in the panel and its condition in `FILTERS`, as in [**Example 4**](#example-4).

Also, note that in `ORDERS do DESC` the date is specified by its name on the form, so the sort is a [user sort](../language/Filters_and_sortings_block.md#sort) and the user can change it. The block `ORDERS date(o) DESC` would give the same initial order with a fixed sort, since `date(o)` is not the name of a property on this form. A fixed sort can also be defined by a property that is not added to the form. The user cannot change a fixed sort, and user sorts are applied before it: if the user sorts the orders by the customer column on a form with such a sort, the orders with the same customer name still go from the latest to the earliest.

## Example 4

### Task

Similar to [**Example 3**](#example-3).

We need the orders form to have an optional filter by customer without a separate property in a panel: the filter row should be shown above the table as soon as the form opens, and while its value is empty, the form should show all the orders.

### Solution

```lsf
FORM ordersFiltered 'Orders'
    OBJECTS o = Order
    PROPERTIES(o) READONLY date, nameCustomer FILTER
    ORDERS date(o) DESC
;
```

The `FILTER` option declares a [user filter](../paradigm/Interactive_view.md#userfilters) for the customer property. When the form opens, its condition row is already shown with an empty value and filters nothing. Once the user enters a customer's name, only the orders of the customers with a matching name remain.

By default, case-insensitive strings are filtered by full-text search, so for the value `Acme` the orders of the customer `Acme Retail` remain too. To compare the names for equality by default, the option [`DEFAULTCOMPARE '='`](../language/Property_options.md) is added to the declaration of the property `nameCustomer[Order]`. If the orders of one specific customer are needed and not of all the customers with a matching name, the local property of [**Example 3**](#example-3) is used.

The user cannot remove the row - resetting the filters only clears its value - but, unlike the local property of [**Example 3**](#example-3), with the filter controls shown the user can change the comparison, and no property outside the form is needed. To open the form with a value already set, see [**Example 5**](#example-5).

## Example 5

### Task

Similar to [**Example 4**](#example-4).

The orders form should open with the value of the filter by customer already set: by default, it is the name of a customer chosen in advance, and the list is filtered by it from the start. The user should be able to change or clear the value. If there is no default value, the form should show all the orders.

### Solution

```lsf
defaultCustomer 'Default customer' = DATA Customer ();

FORM ordersDefaultCustomer 'Orders'
    OBJECTS o = Order
    PROPERTIES(o) READONLY date, nameCustomer FILTER
    ORDERS date(o) DESC

    EVENTS ON INIT {
        IF name(defaultCustomer()) THEN
            FILTER PROPERTY ordersDefaultCustomer.nameCustomer(o) FROM name(defaultCustomer());
    }
;
```

The [`FILTER PROPERTY`](../language/FILTER_ORDER_operators.md) operator sets the value of the property's filter. The [`ON INIT`](../language/Event_block.md) event occurs before the form reads the list for the first time, so when there is a default value, the list opens already filtered and the filter row shows that value.

The `IF` check is needed because `NULL` does not clear the filter: with no default value, the operator would leave only the orders whose customer name is `NULL`.

The value is the text of the name and is matched as in [**Example 4**](#example-4). By default, a comma in it [separates several values](../paradigm/Interactive_view.md#userfilters), so if names can contain commas, `FROM` is given `replace(name(defaultCustomer()), ',', '\\,')` (from the [`Utils`](../paradigm/System_Utils.md) module), which escapes them with a backslash. If the orders of one specific customer are needed, the local property of [**Example 3**](#example-3) is used, and the default customer is assigned to it in `ON INIT`.

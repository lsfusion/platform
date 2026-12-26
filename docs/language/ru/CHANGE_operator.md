---
slug: "/CHANGE_operator"
title: 'Оператор CHANGE'
---

Оператор `CHANGE` создает [действие](../paradigm/Actions.md), которое [изменяет свойство](../paradigm/Property_change_CHANGE.md).

### Синтаксис

```
[CHANGE] propertyId(expr1, ..., exprN) <- valueExpr [WHERE whereExpr]
```

### Описание

Оператор `CHANGE` создает действие, которое записывает значение `valueExpr` в свойство при аргументах `expr1, ..., exprN` для каждого набора аргументов, для которого `whereExpr` не равно `NULL`. Список аргументов может вводить новые локальные параметры. Такие параметры соответствуют перебираемым объектам и не являются параметрами создаваемого действия.

### Параметры

- `propertyId`

    [Идентификатор](IDs.md#propertyid) свойства, значение которого изменяется. Свойство должно быть [изменяемым](../paradigm/Property_change_CHANGE.md#changeable). Иначе платформа выдаёт ошибку при загрузке модуля.

- `expr1, ..., exprN`

    Список [выражений](Expression.md) или [типизированных параметров](IDs.md#paramid), задающих аргументы изменяемого свойства. При использовании типизированных параметров можно обращаться как к уже объявленным параметрам, так и объявлять новые локальные параметры. При использовании выражений добавлять новые локальные параметры нельзя. Новый параметр объявляется в этом списке отдельным аргументом (`discount(Customer c) <- 15`), а внутри выражения-аргумента используются только уже объявленные параметры — параметры действия или объемлющего оператора либо типизированные параметры, объявленные левее в этом же списке (`discount(customer(o)) <- 15`): запись по вычисляемому ключу вида `byId(LONG(Item i)) <- ...` отклоняется при загрузке модуля, и такой параметр вводят снаружи — например, [оператором `FOR`](FOR_operator.md) (см. пример `fillInById[]`). Количество элементов в этом списке должно совпадать с количеством параметров изменяемого свойства.

- `valueExpr`

    Выражение, значение которого записывается в свойство.

- `whereExpr`

    Выражение, значение которого является условием, при котором значение записывается. Если не задано, считается равным `TRUE`. Ключевое слово `WHERE` относится к ближайшему слева оператору с собственным блоком `WHERE`: если `valueExpr` заканчивается оператором [`GROUP`](GROUP_operator.md) без скобок и без собственного блока `WHERE`, условие читается как блок `WHERE` этого оператора, а присваивание остается без условия. Для `SUM`, `MAX`, `MIN`, `EQUAL`, у которых такого блока нет, модуль не загружается, а для `AGGR`, `NAGGR`, `CONCAT`, `LAST` условие молча фильтрует группируемые наборы объектов. Чтобы условие относилось к присваиванию, `valueExpr` заключают в скобки: `count(x) <- (GROUP SUM 1 IF f(Y y, x)) WHERE active(x)`.

### Примеры

```lsf
// установить всем клиентам у кого сумма заказа больше 100 скидку в размере 15 процентов
CLASS Customer;
discount = DATA NUMERIC[5,2] (Customer);
totalOrders = DATA NUMERIC[14,2] (Customer);
setDiscount()  {
    discount(Customer c) <- 15 WHERE totalOrders(c) > 100;
}

CLASS Item;
discount = DATA NUMERIC[5,2] (Customer, Item);
in = DATA BOOLEAN (Item);
// изменить скидку для выбранных товаров для клиента
setDiscount (Customer c)  {
    discount(c, Item i) <- 15 WHERE in(i);
}

// скопировать свойство g в свойство f
f = DATA INTEGER (INTEGER);
g = DATA INTEGER (INTEGER);
copyFG()  {
    f(a) <- g(a);
}

// аргумент-выражение от параметра действия: скидка клиенту заказа
CLASS Order;
customer = DATA Customer (Order);
setOrderDiscount (Order o)  {
    discount(customer(o)) <- 15;
}

// ключ — выражение от нового параметра: в списке аргументов его объявить нельзя, поэтому параметр i вводится оператором FOR
inById = DATA LOCAL BOOLEAN (LONG);
fillInById()  {
    FOR in(Item i) DO inById(LONG(i)) <- TRUE;
}

// все блоки выражения-значения, включая BY, записаны до WHERE: условие WHERE завершает выражение
CLASS Task;
category = DATA INTEGER (Task);
priority = DATA INTEGER (Task);
rowNum = DATA LOCAL INTEGER (Task);
numberTasks()  {
    rowNum(Task t) <- PARTITION SUM 1 ORDER priority(t), t BY category(t) WHERE priority(t);
}
```

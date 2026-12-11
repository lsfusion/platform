---
slug: "/WHEN_statement"
title: 'Инструкция WHEN'
---

Инструкция `WHEN` - добавление обработчика [простого события](../paradigm/Simple_event.md).

### Синтаксис 

```
WHEN eventClause eventExpr [ORDER [DESC] orderExpr1, ..., orderExprN] [NOINLINE [([param1, ..., paramN])]] [INLINE] DO eventAction;
```

### Описание

Инструкция `WHEN` добавляет обработчик простого события. В выражении условия можно неявно объявлять локальные параметры, которые затем могут быть использованы в обработчике события.

Также с помощью блока `ORDER` можно установить порядок, в котором будет вызываться обработчик для наборов объектов, для которых выполнилось условие простого события. 

Если в условии объявлены локальные параметры, обработчик выполняется как основное действие [цикла](../paradigm/Loop_FOR.md#atonce) по этим наборам объектов: где это возможно, его части выполняются сразу для всех них.


:::info
Использование инструкции `WHEN` во многом аналогично следующей инструкции:

```
ON eventClause FOR eventExpr [ORDER [DESC] orderExpr1, ..., orderExprN] [NOINLINE [([param1, ..., paramN])]] [INLINE] DO eventAction;
```

но при этом имеет [ряд преимуществ](../paradigm/Simple_event.md).
:::

### Параметры

- `eventClause`

    [Блок описания события](Event_description_block.md). Описывает [базовое событие](../paradigm/Events.md) для создаваемого обработчика.

- `eventExpr`

    [Выражение](Expression.md), значение которого используется в качестве условия создаваемого простого события. Если полученное свойство не содержит внутри [оператора `PREV`](../paradigm/Previous_value_PREV.md), то платформа автоматически оборачивает его в [оператор `SET`](../paradigm/Change_operators_SET_CHANGED_etc.md).

- `eventAction`

    [Контекстно-зависимый оператор](Action_operators.md#contextdependent), описывающий действие, которое будет добавлено в качестве обработчика события.

- `DESC`

    Ключевое слово. Указывает на обратный порядок просмотра наборов объектов: направление меняется на обратное для каждого выражения порядка из списка.

- `orderExpr1, ..., orderExprM`

    Список выражений, определяющих порядок, в котором будут вызываться обработки для наборов объектов, для которых выполнилось условие события. Для определения порядка сначала используется значение первого выражения, затем при равенстве используется значение второго и т.д. 

- `NOINLINE`

    Ключевое слово. Как в [операторе `FOR`](FOR_operator.md): обработчик выполняется по одному разу для каждого набора объектов, а не его части сразу для всех наборов объектов.

- `param1, ..., paramN`

    Параметры, объявленные в условии события, к которым относится `NOINLINE`, как в операторе `FOR`.

- `INLINE`

    Ключевое слово. Как в операторе `FOR`: условие независимости частей обработчика друг от друга и от самих себя не проверяется.

### Примеры

```lsf
CLASS Stock;
name = DATA STRING[50] (Stock);

balance = DATA INTEGER (Sku, Stock);

// отправить email, когда остаток в результате применения изменений сессии стал меньше 0
WHEN balance(Sku s, Stock st) < 0 DO
      EMAIL SUBJECT 'Остаток стал отрицательным по товару ' + name(s) + ' на складе ' + name(st)
          TO 'manager@company.com';

CLASS OrderDetail;
order = DATA Order (OrderDetail) NONULL DELETE;
discount = DATA NUMERIC[6,2] (OrderDetail);

WHEN LOCAL CHANGED(customer(Order o)) AND name(customer(o)) = 'Best customer' DO
    discount(OrderDetail d) <- 50 WHERE order(d) = o;

defaultPrice = DATA NUMERIC[14,2] (Sku);
price = DATA NUMERIC[14,2] (Sku);

// обработчик читает изменяемое им свойство price(s), поэтому без INLINE выполнялся бы по одному разу для каждого Sku.
// INLINE выполняет его сразу для всех Sku, и это безопасно: каждый Sku читает только свою цену
WHEN CHANGED(defaultPrice(Sku s)) INLINE DO
    price(s) <- OVERRIDE defaultPrice(s), price(s);
```


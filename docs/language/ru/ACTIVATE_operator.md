---
slug: "/ACTIVATE_operator"
title: 'Оператор ACTIVATE'
---

Оператор `ACTIVATE` - создание [действия](../paradigm/Actions.md), которое [активирует](../paradigm/Activation_ACTIVATE.md) один из элементов формы: указанную [форму](../paradigm/Forms.md), закладку, свойство (или действие) на форме либо набор [объектов](../paradigm/Activation_ACTIVATE.md#search) в группе объектов формы.

### Синтаксис 

```
ACTIVATE FORM formAddress
ACTIVATE TAB formName.componentSelector
ACTIVATE PROPERTY formPropertyId

ACTIVATE [seekDirection] formObjectId = expr
ACTIVATE [seekDirection] formGroupObjectId [OBJECTS formObject1 = expr1, ..., formObjectK = exprK]
```

Где `formAddress` - одно из:

```
[formLabel =] formName [WINDOW windowName]
formLabel [WINDOW windowName]
WINDOW windowName
```

### Описание

Синтаксис оператора `ACTIVATE` зависит от вида активируемого элемента.

#### Активация формы, закладки или свойства

Формы `ACTIVATE FORM`, `ACTIVATE TAB` и `ACTIVATE PROPERTY` создают действие, которое активизирует форму, закладку или свойство (действие) на форме. Действие не имеет параметров и не использует [контекст](Action_operators.md#contextdependent). Поведение определяется ключевым словом:

- `FORM` — активирует у пользователя первую форму, названную адресом, среди форм, открытых в [окнах `FORMS`](WINDOW_statement.md) (в виде запроса клиенту). Адрес называет форму любым сочетанием метки, с которой она была открыта, её имени и окна, в которое она была открыта. Хотя бы одно из трёх должно быть указано, а неуказанная часть адрес не сужает. Если подходит несколько форм, окна перебираются по очереди, `System.forms` первым, а внутри окна формы - в порядке открытия. Если адрес не называет ни одной открытой формы, действие не имеет эффекта.
- `TAB` — делает указанную закладку активной в соответствующей панели закладок. Активация закладки выполняется, только если закладка находится на форме, выполняющей действие (у кастомизированной копии формы — своя закладка); иначе действие не имеет эффекта. Закладка не активируется, если она является пустым контейнером (без дочерних элементов). [Событие формы](../paradigm/Form_events.md) `TAB` при этом не возникает: оно возникает, когда закладку выбирает пользователь. Закладка, которая не показана — скрыта своим `showIf` или в ней ничего не показано, — не выбирается: активной становится закладка, которую панель закладок показывает вместо неё, как если бы её выбрал пользователь, вместе с её событием `TAB`.
- `PROPERTY` — переводит фокус на указанное свойство или действие, отображаемое на текущей активной форме. Фокус переводится, только если свойство находится на форме, выполняющей действие. Иначе, а также без формы в контексте действия, действие не имеет эффекта.

#### Активация объектов в группе

Формы `ACTIVATE ... formObjectId = expr` и `ACTIVATE ... formGroupObjectId [OBJECTS ...]` создают действие, выполняющее [активацию объектов в группе](../paradigm/Activation_ACTIVATE.md#search). В первом варианте указывается искомое значение одиночного объекта на форме (этот объект может находиться в составе некоторой группы объектов), во втором — конкретная группа объектов и искомые значения для некоторых её объектов (будем называть их *объектами поиска*).

### Параметры

- `formLabel`

    [Строковый литерал](Literals.md#strliteral) - метка, с которой форма была открыта [оператором `SHOW`](SHOW_operator.md). Пустая метка `''` называет форму, открытую без метки. Если не указана, активируется форма с любой меткой.

- `formName`

    Имя формы. [Составной идентификатор](IDs.md#cid). Внутри `formAddress`, если не указано, активируется форма с любым именем.

- `windowName`

    Имя [окна `FORMS`](WINDOW_statement.md), в которое была открыта форма. [Составной идентификатор](IDs.md#cid). Если не указано, форма ищется во всех окнах. Мобильный веб-клиент и десктоп-клиент, которые рисуют одно окно `System.forms`, эту часть не учитывают.

- `componentSelector`

    [Селектор](DESIGN_statement.md#selector) компонента дизайна. Компонент должен быть закладкой панели вкладок (то есть находиться внутри контейнера со свойством `tabbed = TRUE`).

- `formPropertyId`

    Глобальный [идентификатор свойства или действия на форме](IDs.md#formpropertyid), на которое должен перейти фокус.

- `seekDirection`

    Опция. Задаёт [направление поиска](../paradigm/Activation_ACTIVATE.md#direction). Возможные значения:

    - `FIRST` - для дополнительных объектов выбирается **первый** подходящий набор. Для объектов поиска, если искомый набор не найден, выбирается **следующий** ближайший.
    - `LAST` - для дополнительных объектов выбирается **последний** подходящий набор. Для объектов поиска, если искомый набор не найден, выбирается **предыдущий** ближайший.
    - `NULL` - текущие значения объектов указанной группы сбрасываются в `NULL`. Для формы с одиночным объектом и для формы с блоком `OBJECTS` сбрасываются все объекты группы, не указанные явно в операторе (в том числе *дополнительные*). Явно указанным объектам присваиваются переданные выражения.

    В дереве объектов `FIRST` и `LAST` без объектов поиска не меняют текущие объекты.

    Если опция не указана, используется [тип объектов по умолчанию](Object_blocks.md), заданный у группы объектов (значение `PREV` явно в операторе не указывается).

- `formObjectId`

    Глобальный [идентификатор объекта на форме](IDs.md#groupobjectid), для которого указывается искомое значение.

- `expr`

    [Выражение](Expression.md), значением которого является искомое значение объекта на форме.

- `formGroupObjectId`

    Глобальный [идентификатор группы объектов](IDs.md#groupobjectid), для объектов которой указываются искомые значения.

- `formObject1 ... formObjectK`

    Список имён объектов на форме. Может содержать только часть объектов указанной группы объектов. Имя объекта задаётся [простым идентификатором](IDs.md#id).

- `expr1 ... exprK`

    Список выражений, значения которых являются искомыми значениями соответствующих объектов в указанной группе объектов.

### Примеры

```lsf
//Форма с двумя закладками
FORM myForm 'Моя форма'
    OBJECTS u = CustomUser
    PROPERTIES(u) name

    OBJECTS c = Chat
    PROPERTIES(c) name
;

DESIGN myForm {
    NEW tabbedPane FIRST {
        tabbed = TRUE;
        NEW contacts {
            caption = 'Контакты';
            MOVE BOX(u);
        }
        NEW recent {
            caption = 'Последние';
            MOVE BOX(c);
        }
    }
}

testAction()  {
    ACTIVATE FORM myForm;
    ACTIVATE TAB myForm.recent;
}

WINDOW workspace FORMS;

showOrders()  { SHOW 'main' = orders WINDOW workspace NOWAIT; }
// одна и та же форма может быть открыта не один раз, и метка говорит, какая из них нужна
backToMain()  { ACTIVATE FORM 'main' = orders WINDOW workspace; }

CLASS ReceiptDetail;
barcode = DATA STRING[30] (ReceiptDetail);
quantity = DATA STRING[30] (ReceiptDetail);

FORM POS
    OBJECTS d = ReceiptDetail
    PROPERTIES(d) barcode, quantityGrid = quantity
;

createReceiptDetail 'Добавить строку продажи'(STRING[30] barcode)  {
    NEW d = ReceiptDetail {
        barcode(d) <- barcode;
        ACTIVATE PROPERTY POS.quantityGrid;
    }
}
```

```lsf
number = DATA INTEGER (Order);
FORM orders
    OBJECTS o = Order
    PROPERTIES(o) READONLY number, currency, customer
;
newOrder  {
    NEW new = Order {
        number(new) <- (GROUP MAX number(Order o)) (+) 1;
        ACTIVATE orders.o = new;
    }
}
activateFirst  { ACTIVATE FIRST orders.o; }
activateLast  { ACTIVATE LAST orders.o; }

EXTEND FORM orders
    PROPERTIES(o) newOrder, activateFirst, activateLast
;
```

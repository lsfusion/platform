---
slug: "/plus_equals_statement"
title: 'Инструкция +='
---

Инструкция `+=` добавляет реализацию к [абстрактному свойству](../paradigm/Property_extension.md).

### Синтаксис

```lsf
abstractProperty(param1, ..., paramN) +=
    [WHEN conditionExpr THEN]
    implementationExpr;
```

### Описание

Инструкция `+=` не создает новое свойство. Она добавляет еще одну реализацию к уже объявленному абстрактному свойству.

Для абстрактного свойства типа `CASE` блок `WHEN conditionExpr THEN` обязателен. Для абстрактных свойств типов `MULTI` и `VALUE` блок `WHEN ... THEN` не используется, и выражение реализации записывается сразу после `+=`.

Инструкция `+=` относится только к свойствам. Реализация абстрактного действия добавляется [инструкцией `ACTION+`](ACTION_plus_statement.md): после знака `+` записывается тело действия, а не выражение.

Позиция добавляемой реализации в [списке реализаций](../paradigm/Property_extension.md#poly) абстрактного свойства определяется его настройкой `OVERRIDE FIRST` / `OVERRIDE LAST`. Доступные режимы — в статье об [операторе `ABSTRACT`](ABSTRACT_operator.md).

Для абстрактного свойства во [взаимоисключающем](../paradigm/Property_extension.md#exclusive) режиме (по умолчанию для `MULTI`) платформа при финализации модулей на старте сервера проверяет, что условия реализаций не пересекаются. Для формы `MULTI` это сигнатуры реализаций, и пересечение останавливает запуск с ошибкой `signature intersection of property ... for abstract property ...`. В частности, абстрактное свойство без параметров в этом режиме допускает не более одной реализации: второй `+=`, даже из другого модуля, — такое пересечение. Свойство, которое должно принимать несколько одновременно подходящих реализаций либо реализацию по умолчанию и переопределяющую её, объявляется в режиме `OVERRIDE`, который записывается после формы: у `ABSTRACT VALUE` он действует по умолчанию — применяется добавленная позже реализация, когда она возвращает значение, иначе более ранняя. `ABSTRACT MULTI OVERRIDE` применяет более конкретную сигнатуру, а при равных сигнатурах — добавленную позже.

### Параметры

- `abstractProperty`

    [Идентификатор](IDs.md#propertyid) расширяемого абстрактного свойства.

- `param1, ..., paramN`

    Список [типизированных параметров](IDs.md#paramid) добавляемой реализации. Для форм `MULTI` и `VALUE` классы этих параметров — сигнатура реализации. Для формы `CASE` они типизируют параметры в выражениях и не добавляют ограничения по классам к условию выбора: классы, для которых реализация выбирается, следуют только из `conditionExpr`. Список может быть пустым. Количество параметров должно быть таким же, как у абстрактного свойства, а класс каждого параметра должен быть классом соответствующего параметра абстрактного свойства или его потомком (см. [правила наследования встроенных классов](../paradigm/Built-in_classes.md#inheritance)). Для параметра, записанного без класса, этому требованию должен отвечать каждый класс, [выведенный](../paradigm/Properties.md#type) для него только из `conditionExpr` в форме `CASE` или из `implementationExpr` в формах `MULTI` и `VALUE`, а параметр, для которого класс не выведен, ему не отвечает. Эти параметры можно использовать в `implementationExpr` и, для формы `CASE`, в `conditionExpr`.

    Если `abstractProperty` записан без сигнатуры в квадратных скобках, класс, указанный в списке, используется ещё и для [поиска](../paradigm/Search_.md) абстрактного свойства, поэтому указанный класс, который не отвечает требованию, останавливает запуск сервера с ошибкой `property '...' is not found`, если только оба класса не встроенные классы одного [семейства](../paradigm/Built-in_classes.md#inheritance). В остальных случаях параметр, который не отвечает требованию, останавливает запуск сервера с ошибкой `wrong signature of implementation ... for abstract property ...`. В её строке `specified` перечислены классы параметров реализации, а в строке `expected` — классы параметров абстрактного свойства: `I/0`, `I/1`, ... — параметры по порядку, начиная с нуля, а `null` — параметр без класса. Например, в форме `CASE` эту ошибку даёт параметр, который записан без класса и не используется в `conditionExpr`: в строке `specified` на его месте стоит `null`. Ошибку для параметра, записанного без класса, исправляют, указывая его класс в списке: в форме `CASE` это не добавляет ограничения по классам к условию выбора. Если реализация должна выбираться только для объектов этого класса, условие записывают как `p IS Class AND (conditionExpr)` с [оператором `IS`](IS_AS_operators.md) — оно заодно задаёт параметру класс.

- `conditionExpr`

    [Выражение](Expression.md) для условия выбора этой реализации. Используется только для абстрактного свойства типа `CASE`.

- `implementationExpr`

    Выражение для реализации. Его класс результата должен быть совместим с классом результата абстрактного свойства.

### Примеры

```lsf
CLASS ABSTRACT AClass;
CLASS BClass : AClass;
CLASS CClass : AClass;
CLASS DClass : AClass;

name(AClass a) = ABSTRACT BPSTRING[50] (AClass);
innerName(BClass b) = DATA BPSTRING[50] (BClass);
innerName(CClass c) = DATA BPSTRING[50] (CClass);
innerName(DClass d) = DATA BPSTRING[50] (DClass);

name(BClass b) = 'B' + innerName(b);
name(CClass c) = 'C' + innerName(c);

name[AClass](BClass b) += name(b);
name(CClass c) += name(c);
name(DClass d) += 'DClass' + innerName(d) IF d IS DClass;
```

```lsf
CLASS Person;
CLASS PersonDocumentType;
name = DATA ISTRING[64] (PersonDocumentType);

caption = ABSTRACT CASE ISTRING[100] (Person, PersonDocumentType);

caption(Person p, PersonDocumentType t) +=
    WHEN p IS Person AND name(t) = 'Passport' THEN 'Паспорт';
```

```lsf
CLASS Order;
CLASS Sku;
CLASS Stock;
wholesale = DATA BOOLEAN (Order);
wholesalePrice = DATA NUMERIC[14,2] (Sku, Stock);

price = ABSTRACT CASE NUMERIC[14,2] (Order, Sku, Stock);

// условие не использует ни s, ни t, поэтому их классы нужно указать в списке параметров,
// а без них сервер не запустился бы:
// price(o, s, t) += WHEN wholesale(o) THEN wholesalePrice(s, t);
price(Order o, Sku s, Stock t) += WHEN wholesale(o) THEN wholesalePrice(s, t);
```

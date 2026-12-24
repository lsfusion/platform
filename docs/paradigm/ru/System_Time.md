---
slug: "/System_Time"
title: 'Time'
---

`Time` — [системный модуль](System_modules.md), собирающий свойства, действия и классы для работы со временем: получение текущей даты-времени, преобразования между классами времени, извлечение компонентов даты, арифметика над датами и временем, интервалы, календарные классы (месяцы, дни недели). Подключается через `REQUIRE Time` (`System` тянется автоматически).

В сигнатурах ниже используются встроенные классы времени `DATE`, `TIME`, `DATETIME` (без часового пояса) и `ZDATETIME` (с часовым поясом), а также `INTEGER` / `LONG` для счёта дней, секунд, миллисекунд и т. п. Большинство свойств — тонкие обёртки над соответствующими функциями даты-времени PostgreSQL. В строках, где свойство напрямую соответствует одной такой функции, приведено исходное выражение PostgreSQL (`$1`, `$2`, … — аргументы в перечисленном порядке). Остальные свойства — композиции других свойств `Time`, и тогда вместо выражения названа сама композиция.

### Текущее значение

`currentDateTime[]`, `currentDateTime[INTEGER]`, `currentDateTimeMillis[]`, `currentTime[]`, `currentTime[INTEGER]`, `currentTimeText[]` и вычисляемые из них свойства возвращают значения в часовом поясе [текущей локали](Internationalization.md#current): в часовом поясе пользователя, когда действие выполняется в клиенте или вызовом из внешней системы, и в часовом поясе сервера, когда оно инициировано системой, например задачей планировщика. Поэтому в один и тот же момент сессии с разными часовыми поясами могут получить разные значения. `currentZDateTime[]` и `currentZDateTime[INTEGER]` возвращают сам момент времени, который от часового пояса не зависит. `currentDate[]` и `currentDateTimeSnapshot[]` сервер записывает в своём часовом поясе, и во всех сессиях их значения одинаковы. Текущие дату и время заданного часового пояса возвращают `currentDateTime[STRING]` и `currentDate[STRING]` из раздела [Часовые пояса](#timezone).

| Свойство                                                  | Что возвращает                                                                                                                                              |
|-----------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `currentDateTime[]`                                       | текущие `DATETIME` — местные дата и время в часовом поясе текущей локали, усечённые до целых секунд; PG `date_trunc('second', LOCALTIMESTAMP)`             |
| `currentDateTime[INTEGER]`                                | то же с сохранением указанного числа долей секунды (аргумент — эта точность); PG `LOCALTIMESTAMP($1)`                                                        |
| `currentDateTimeMillis[]`                                 | текущие `DATETIME` в часовом поясе текущей локали, усечённые до миллисекунды; PG `date_trunc('milliseconds', LOCALTIMESTAMP)`                                                             |
| `currentZDateTime[]`                                      | текущие `ZDATETIME` (с часовым поясом), усечённые до целых секунд; PG `date_trunc('second', CURRENT_TIMESTAMP)`                                            |
| `currentZDateTime[INTEGER]`                               | то же с сохранением указанного числа долей секунды; PG `CURRENT_TIMESTAMP($1)`                                                                               |
| `currentDate[]`                                           | текущая `DATE` в часовом поясе сервера; хранимый снимок, а не прямое чтение часов: сервер записывает его при старте, перед обработчиками [`onStarted[]`](Launch_events.md), а затем системное задание каждые `checkCurrentDate` секунд ([рабочие параметры](Working_parameters.md), по умолчанию 30) проверяет, не сменился ли день |
| `currentTime[]`                                           | текущее `TIME` в часовом поясе текущей локали — временная часть `currentDateTime[]`                                                                          |
| `currentTime[INTEGER]`                                    | текущее `TIME` в часовом поясе текущей локали с сохранением указанного числа долей секунды; PG `LOCALTIME($1)`                                               |
| `currentDay[]` / `currentMonth[]` / `currentYear[]`       | день месяца / номер месяца от `currentDate[]` как `INTEGER`, год как `YEAR` (`extractDay[DATE]` / `extractMonthNumber[DATE]` / `extractYear[DATE]` от `currentDate[]`)  |
| `currentHour[]` / `currentMinute[]` / `currentSecond[]`   | час / минута / секунда от `currentTime[]` как `INTEGER` (`extractHour[TIME]` / `extractMinute[TIME]` / `extractSecond[TIME]` от `currentTime[]`)             |
| `currentDateTimeSnapshot[]` / `currentZDateTimeSnapshot[]`| хранимый снимок текущего момента `DATETIME` / `ZDATETIME`, читаемый как обычное хранимое значение, для `DATETIME` — в часовом поясе сервера: сервер записывает его при старте, перед обработчиками [`onStarted[]`](Launch_events.md), а затем системное задание каждые `checkCurrentDataDateTime` секунд ([рабочие параметры](Working_parameters.md), по умолчанию 1800) |
| `currentTimeText[]`                                       | текущая дата-время в часовом поясе текущей локали как `TEXT` в формате `YYYYMMDDHH24MISSMS`; PG `to_char(now(), 'YYYYMMDDHH24MISSMS')`                         |
| `dateDiffersCurrent[DATE]`                                | принимает `DATE`; возвращает `TRUE`, когда это непустая дата, отличная от `currentDate[]`, иначе `NULL`                                                       |

### Преобразование

[Оператор преобразования типа](Type_conversion.md) позволяет получить `DATE`, `DATETIME` или `TIME` из `ZDATETIME`.

| Свойство                                          | Что делает                                                                                                                                                  |
|---------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `toDate[DATETIME]` / `toTime[DATETIME]`           | принимают `DATETIME`, возвращают его дату как `DATE` / его время как `TIME`; встроенные приведения класса `DATE(...)` / `TIME(...)`                          |
| `toDateTime[DATE]` / `toZDateTime[DATE]`          | принимают `DATE`, возвращают `DATETIME` / `ZDATETIME` на полночь этой даты, для `ZDATETIME` — в часовом поясе текущей локали; встроенные приведения класса `DATETIME(...)` / `ZDATETIME(...)` |
| `toDateTime[DATE, TIME]`                          | собирает `DATETIME` из `DATE` и `TIME`; PG `$1 + $2` (дата плюс время)                                                                                       |
| `toSeconds[TIME]`                                 | принимает `TIME`, возвращает число секунд от полуночи как `LONG`, целое число секунд с отбрасыванием дробной части; PG `trunc(extract(epoch from $1))`                                                             |
| `toTime[INTEGER]`                                 | принимает счёт секунд, возвращает `TIME` через столько секунд после полуночи; PG `TIME '00:00' + INTERVAL '1 second' * $1` (счёт от 86400 и больше, а также отрицательный, заворачивается по 24-часовому циферблату) |
| `toDateTime[LONG]` / `toZDateTime[LONG]`          | принимают Unix-время в секундах, возвращают его дату и время в UTC как `DATETIME` / момент времени как `ZDATETIME`, независимо от часового пояса пользователя; PG `to_timestamp(CAST($1 AS NUMERIC))`, для `DATETIME` — с `AT TIME ZONE 'Etc/UTC'` |
| `toDateFormat[STRING, STRING]`                    | разбирает `DATE` из первой строки по шаблону формата во второй; PG `to_date($1, $2)`                                                                         |
| `toDateTimeFormat[STRING, STRING]`                | разбирает `DATETIME` из первой строки по шаблону формата во второй; PG `to_timestamp($1, $2)`                                                                |
| `toDateISO[DATE]`                                 | форматирует `DATE` как строку `'YYYY-MM-DD'`; PG `to_char($1, 'YYYY-MM-DD')`                                                                                 |
| `toDateDDMMYY[DATE]` / `toDateDDMMYYYY[DATE]`     | форматируют `DATE` как `'DD.MM.YY'` / `'DD.MM.YYYY'`; PG `to_char($1, 'DD.MM.YY')` / `to_char($1, 'DD.MM.YYYY')`                                              |
| `toMilliseconds[DATETIME]` → `resultMilliseconds[]`| встроенное java-действие: принимает `DATETIME` и записывает его Unix-время в миллисекундах (`LONG`) в локальное свойство `resultMilliseconds[]`, которое читается затем |
| `getMilliSeconds[ZDATETIME]` / `getSeconds[ZDATETIME]` | принимают `ZDATETIME`, возвращают Unix-время в миллисекундах / секундах как `LONG`; PG `trunc(extract(epoch from $1) * 1000)`, причём `getSeconds` делит это на 1000 |

### Часовые пояса {#timezone}

Свойства этого раздела принимают имя часового пояса и работают в этом поясе, а не в часовом поясе текущей локали. Они возвращают местные дату и время филиала, склада или другого места, часовой пояс которого хранит приложение, и превращают такие местные дату и время обратно в момент времени.

| Свойство                          | Что делает                                                                                                                                                                |
|-----------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `toDateTime[ZDATETIME, STRING]`   | принимает `ZDATETIME` и имя часового пояса, возвращает местные дату и время этого момента в поясе как `DATETIME`; PG `CAST($1 AS timestamptz) AT TIME ZONE $2`            |
| `toZDateTime[DATETIME, STRING]`   | принимает `DATETIME` и имя часового пояса, возвращает как `ZDATETIME` момент времени, в который в поясе такие местные дата и время; PG `CAST($1 AS timestamp) AT TIME ZONE $2` |
| `toZDateTime[DATE, STRING]`       | принимает `DATE` и имя часового пояса, возвращает как `ZDATETIME` момент времени, в который эта дата начинается в поясе; PG `LEAST(CAST($1 AS timestamp) AT TIME ZONE $2, (CAST($1 AS timestamp) - INTERVAL '1 second') AT TIME ZONE $2 + INTERVAL '1 second')` |
| `currentDateTime[STRING]`         | принимает имя часового пояса, возвращает текущие `DATETIME` пояса, усечённые до целых секунд; PG `date_trunc('second', CURRENT_TIMESTAMP AT TIME ZONE $1)`               |
| `currentDate[STRING]`             | принимает имя часового пояса, возвращает текущую `DATE` пояса: дату от `currentDateTime[STRING]`, а не хранимый снимок, как `currentDate[]`; PG `CAST(CURRENT_TIMESTAMP AT TIME ZONE $1 AS date)` |

Имя часового пояса читает СУБД. Имя из базы часовых поясов IANA, например `Europe/Berlin` или `Asia/Tokyo`, несёт правила пояса, включая летнее время. Сокращение, например `CET` или `CST`, его не заменяет: смещение, которое СУБД ему сопоставляет, может зависеть от её настроек, от часового пояса сессии и от даты. Смещение PostgreSQL читает по правилам POSIX, `UTC+5` — как пять часов к западу от Гринвича, тогда как в часовом поясе пользователя платформа читает `UTC+5` как пять часов к востоку. При имени, которого СУБД не знает, запрос завершается ошибкой, когда вычисляет значение.

Там, где часы пояса переводят вперёд, местного времени между старым и новым показанием не существует, и `toZDateTime[DATETIME, STRING]` сдвигает его вперёд на длину разрыва: когда `02:00` становится `03:00`, для `02:30` возвращается момент `03:30`. Там, где часы переводят назад, местное время повторяется дважды, и свойство возвращает более поздний из двух моментов. `toZDateTime[DATE, STRING]` по этим правилам находит моменты двух местных времён, `00:00:00` даты и `23:59:59` предыдущей даты, прибавляет ко второму секунду и возвращает более ранний из двух моментов. Это первый момент даты и там, где полуночи не существует или она повторяется дважды: момент, в который часы переводят вперёд с `00:00`, и первая из двух полуночей, когда их переводят назад на `00:00`.

### Извлечение компонентов

| Свойство                                                            | Что возвращает                                                                                                                                  |
|---------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------|
| `extractYear[DATE]`                                                 | год от `DATE` как `INTEGER`; PG `extract(year from $1)`                                                                                         |
| `extractMonthNumber[DATE]`                                          | номер месяца 1–12 от `DATE` как `INTEGER`; PG `extract(month from $1)`                                                                          |
| `extractDay[DATE]`                                                  | день месяца 1–31 от `DATE` как `INTEGER`; PG `extract(day from $1)`                                                                             |
| `extractDOY[DATE]`                                                  | день года 1–366 от `DATE` как `INTEGER`; PG `extract(doy from $1)`                                                                              |
| `extractHour[TIME]` / `extractMinute[TIME]` / `extractSecond[TIME]` | час / минута / секунда от `TIME` как `INTEGER`; PG `extract(hour from $1)` / `extract(minute from $1)` / `extract(second from $1)`              |
| `extractWeek[DATE]`                                                 | номер недели по ISO 8601 от `DATE` (неделя 1 — та, что содержит 4 января); PG `extract(week from $1)`                                           |
| `extractWeekZeroBased[DATE]`                                        | то же, что `extractWeek[DATE]`, но возвращает 0 для первых дней января, которые ISO 8601 относит ещё к последней неделе предыдущего года (когда `extractWeek[DATE] > 50` и месяц — январь) |
| `extractDOWNumber[DATE]`                                            | номер дня недели от `DATE` в стиле PostgreSQL 0–6, где 0 = воскресенье; PG `extract(dow from $1)`                                               |
| `extractDOW[DATE]` / `extractDOWName[DATE]`                         | день недели от `DATE` как объект `DOW` (`DOW[INTEGER]` от `extractDOWNumber[DATE]`) / его название как текст (`name[DOW]` этого объекта)         |
| `extractMonth[DATE]` / `extractMonthName[DATE]`                     | месяц от `DATE` как объект `Month` (`month[INTEGER]` от `extractMonthNumber[DATE]`) / его название как текст (`name[Month]` этого объекта)       |

### Арифметика

| Свойство                                                  | Что делает                                                                                                                                                  |
|-----------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `sum[DATE, INTEGER]`                                      | прибавляет к `DATE` указанное число дней (отрицательное число сдвигает дату назад), возвращает `DATE`; PG `$1 + $2`                                                                                    |
| `subtract[DATE, LONG]`                                    | вычитает из `DATE` указанное число дней, возвращает `DATE`; PG `$1 - $2::integer`                                                                                     |
| `sumMonth[DATE, INTEGER]` / `sumYear[DATE, INTEGER]`      | прибавляют к `DATE` указанное число месяцев / лет, возвращают `DATE`; PG `($1 + $2 * interval '1 month')::date` / `($1 + $2 * interval '1 year')::date`      |
| `firstDayOfMonth[DATE]` / `lastDayOfMonth[DATE]`          | первый / последний день месяца от `DATE`, возвращают `DATE`; PG `date_trunc('month', $1)::date` / `(date_trunc('month', $1) + interval '1 month - 1 day')::date` |
| `sumWeekFrom[DATE, INTEGER]` / `sumWeekTo[DATE, INTEGER]` | сдвигают `DATE` на `n` полных недель, **без привязки к началу или концу недели**: `sumWeekFrom` прибавляет `n*7` дней (`sum[DATE, INTEGER]` на `n*7`), `sumWeekTo` прибавляет `n*7 + 6` дней. Оба сохраняют исходный день недели — `sumWeekFrom(d, 0) = d`, `sumWeekTo(d, 0) = d + 6` — и всегда различаются ровно на 6 дней, поэтому ни одно не возвращает понедельник или воскресенье недели. Чтобы получить само начало или конец недели, см. рецепты ниже |
| `sumDay[DATETIME, LONG]` / `subtractDay[DATETIME, LONG]`  | прибавляют / вычитают целые дни к `DATETIME` или `ZDATETIME` (перегружены для обоих), возвращают тот же класс; PG `$1 + $2 * interval '1 day'` / `$1 - $2 * interval '1 day'` |
| `sumMinutes[…]`                                           | прибавляет указанное число минут; перегружено для `TIME`, `DATETIME`, `ZDATETIME`, возвращает тот же класс; PG `$1 + $2 * interval '1 minute'`. Для `TIME` результат ведётся по 24-часовому циферблату и заворачивается через полночь (например, `23:30` + 60 → `00:30`, а отрицательный счёт уводит назад за `00:00`); для `DATETIME` / `ZDATETIME` переходит в соседние сутки, сдвигая дату |
| `sumSeconds[…]`                                           | прибавляет указанное число секунд; те же перегрузки и тот же заворот по 24 часам для `TIME`, что и у `sumMinutes[…]`; PG `$1 + $2 * interval '1 second'`      |
| `subtractSeconds[DATETIME, LONG]` / `subtractSeconds[ZDATETIME, LONG]` | вычитают указанное число секунд из `DATETIME` / `ZDATETIME`, возвращают тот же класс; PG `$1 - $2 * interval '1 second'`                         |
| `daysBetweenDates[DATE, DATE]`                            | разность двух дат в днях как `INTEGER`, считается как **первый** аргумент минус **второй** (`daysBetweenDates(a, b) = a - b`, положительно, когда `a` — более поздняя дата); PG `$1 - $2` |
| `daysBetweenDatesIncl[DATE, DATE]`                        | число дней между двумя датами с учётом обоих концов: **первый** аргумент минус **второй**, плюс 1 (`daysBetweenDatesIncl(a, b) = a - b + 1`) — тот же порядок операндов, что у `daysBetweenDates[DATE, DATE]` |
| `secondsBetweenDates[TIME, TIME]` / `secondsBetweenDates[DATETIME, DATETIME]` / `secondsBetweenDates[ZDATETIME, ZDATETIME]` | разность двух значений одного класса в целых секундах как `LONG` (дробная часть отбрасывается), считается как **первый** аргумент минус **второй** (`secondsBetweenDates(a, b) = a - b`, неотрицательно, когда `a` — более поздняя величина); PG `trunc(extract(epoch from $1) - extract(epoch from $2))` |
| `dateTimeToDateTime[DATE, TIME]`                          | собирает `DATETIME` из `DATE` и `TIME` через приведение текста; PG `to_timestamp(<дата> \|\| <время>, 'YYYY-MM-DDHH24:MI:SS.MS')::timestamp`                    |
| `dateFromYearWeekDay[INTEGER, INTEGER, INTEGER]`          | собирает `DATE` по году, номеру недели ISO 8601 и дню недели ISO (1 = понедельник … 7 = воскресенье); PG `to_date($1 \|\| ' ' \|\| $2 \|\| ' ' \|\| $3, 'IYYY IW ID')` |
| `distanceDOWDOW[DOW, DOW]`                                | расстояние вперёд в днях от первого дня недели до второго, с заворотом по неделе 0–6: `number[DOW]` второго минус `number[DOW]` первого, плюс 7, когда результат был бы отрицательным |

### Итерация и интервалы

| Свойство                                          | Что делает                                                                                                                                            |
|---------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------|
| `iterate[DATE, DATE, DATE]`                       | рекурсивная развёртка диапазона дат: первый параметр пробегает все `DATE` от второго (`from`) до третьего (`to`) включительно, шагая по одному дню через `sum[DATE, INTEGER]` |
| `iterate[DATE, INTERVAL[DATE]]`                   | та же развёртка по интервалу дат, по его границам `from[INTERVAL[DATE]]` и `to[INTERVAL[DATE]]`                                                          |
| `interval[DATE, DATE]`                            | собирает `INTERVAL[DATE]` из начальной и конечной даты, упаковывая обе границы как Unix-эпохи в миллисекундах в одно числовое значение                   |
| `from[INTERVAL[DATE]]` / `to[INTERVAL[DATE]]`     | начальная / конечная `DATE`, распакованная из `INTERVAL[DATE]`; PG `to_timestamp(...)` над хранимой эпохой                                               |
| `interval[…]` / `from[…]` / `to[…]` для `TIME`, `DATETIME`, `ZDATETIME` | та же упаковка и распаковка для соответствующих классов `INTERVAL[TIME]`, `INTERVAL[DATETIME]`, `INTERVAL[ZDATETIME]`; время в `INTERVAL[TIME]` упаковывается как время 1 января 1990 года |

### Календарные классы и формы

`Month` и `DOW` — классы, [статические объекты](Static_objects.md) которых описывают месяцы (12 объектов) и дни недели (7 объектов). Содержат следующие свойства:

| Свойство        | Что возвращает                                                                                              |
|-----------------|------------------------------------------------------------------------------------------------------------|
| `number[Month]` | номер месяца 1–12 (январь = 1 … декабрь = 12)                                                              |
| `name[Month]`   | название месяца как текст                                                                                  |
| `number[DOW]`   | номер дня недели 0–6 в стиле PostgreSQL, где воскресенье = 0 (воскресенье = 0, понедельник = 1, … суббота = 6) — та же нумерация, что у `extractDOWNumber[DATE]` |
| `numberM[DOW]`  | номер дня недели 0–6 с отсчётом от понедельника (понедельник = 0, вторник = 1, … воскресенье = 6)           |
| `name[DOW]`     | название дня недели как текст                                                                              |

Поиск по номеру идёт в обратную сторону: `month[INTEGER]`, `DOW[INTEGER]`. Формы `months` и `DOWs` показывают эти классы как справочники.

`DateTimePickerRanges` и `DateTimeIntervalPickerRanges` — классы, [статические объекты](Static_objects.md) которых — готовые шорткаты (`rangeToday`, `rangeYesterday`, `rangeLast7Days` и т. п.) для выбора в UI-пикерах одиночной даты и интервала.

### Рецепты

Самые частые в расписаниях вычисления дат — это композиции свойств выше. Счёт дней везде целый. `d` — любая `DATE`, `t` — любой `DATETIME`, а `z` — любой `ZDATETIME`.

```lsf
// сегодня плюс N дней (N может быть отрицательным)
sum(currentDate(), N)

// понедельник — начало недели, содержащей d
sum(d, -numberM(extractDOW(d)))

// воскресенье — конец этой недели
sum(d, 6 - numberM(extractDOW(d)))

// день недели d: как объект DOW, как текст, как номер 0–6 от понедельника
extractDOW(d)
extractDOWName(d)
numberM(extractDOW(d))

// первый и последний день месяца d
firstDayOfMonth(d)
lastDayOfMonth(d)

// число секунд, прошедших с момента t, неотрицательно, пока t в прошлом:
// более поздний момент — первый аргумент
secondsBetweenDates(currentDateTime(), t)

// местные дата и время момента z в часовом поясе и его дата там
toDateTime(z, 'Europe/Berlin')
toDate(toDateTime(z, 'Europe/Berlin'))

// моменты, в которые в этом часовом поясе начинаются дата d и следующая за ней
toZDateTime(d, 'Europe/Berlin')
toZDateTime(sum(d, 1), 'Europe/Berlin')
```

### Связано

- [`System modules`](System_modules.md) — общий список модулей платформы.
- [`Built-in classes`](Built-in_classes.md) — описание классов `DATE`, `TIME`, `DATETIME`, `ZDATETIME`, `INTERVAL[…]`.
- [`Scheduler`](Scheduler.md) — запуск действий по расписанию.

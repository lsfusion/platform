---
slug: "/Projects"
title: 'Проекты'
---

*Проект* - это совокупность [модулей](Modules.md) и дополнительной информации (картинок, файлов дизайнов отчетов и т.п.), которые полностью описывают функциональность создаваемой информационной системы.

Проекты, как и модули, могут зависеть друг от друга. Граф проектов при этом должен "включать" в себя граф модулей, то есть если модуль `A` [зависит](Modules.md#depends) от модуля `B`, то и проект модуля `A` должен зависеть от проекта модуля `B`.

Также, как правило, для проектов существуют возможности версионирования и автоматизации сборки (например, формирование одного исполняемого файла со всеми зависимостями).

### Подключение модулей

С технической точки зрения проект - это не более чем множество файлов, поэтому поддержка проектов не является непосредственно частью платформы. Предполагается, что для этого используются внешние инструменты: начиная от простых встроенных в IDE, и заканчивая сложными универсальными фреймворками (вроде [Maven](https://maven.apache.org/)).

По умолчанию при запуске платформа ищет все файлы с расширением **lsf** в [classpath](Launch_parameters.md#appjava) стартуемого сервера приложений и считает их подключаемыми модулями. Модули подключаются в порядке их [зависимостей](Modules.md#depends), так если `A` зависит от `B` и от `C`, то по умолчанию сначала инициализируется `B`, потом `C`, и только потом `A`.

Если несколько модулей задают одну и ту же настройку одного элемента - например, вычисляемое событие свойства, применение [ограничения](Constraints.md) для фильтрации значений, предлагаемых для свойства, обработчик события формы для свойства, опцию элемента навигатора, способ отрисовки окна, - действует настройка модуля, инициализируемого позже. Пункты, которые несколько модулей добавляют в контекстное меню свойства, идут в том же порядке (пункт, добавленный повторно, остается таким, каким его добавили впервые), и в нем же выполняются аспекты, которые они добавляют для выполнения до или после одного действия, и действия, которые они планируют для [навигатора](Navigator.md) с одним периодом. Это верно и для модулей, не зависящих друг от друга: они упорядочиваются так, как описано здесь, и результат не зависит от того, в каком порядке сервер их прочитает.

Впрочем, вышеописанное поведение можно изменять при помощи соответствующих lsFusion параметров запуска сервера приложений:

-   [`logics.includePaths`, `logics.excludePaths`](Launch_parameters.md#project) - пути (относительно classpath), в которых платформа будет искать lsf-файлы. При задании этих параметров можно использовать как пути к конкретным файлам (например `A/B/C.lsf`), так и шаблоны путей (например `A/*` - все lsf-файлы в папке `A` и всех ее подпапках). Кроме того в этих параметрах можно указывать сразу несколько путей (шаблонов путей) через точку с запятой, например `A.lsf;dirB/*`. Имя jar-файла в пути не учитывается (то есть файл лежащий в `b.jar/C/x.lsf` считается имеет путь `C/x.lsf`). По умолчанию `includePaths` равен `*` (то есть все файлы), `excludedPaths` - пустой.
-   [logics.topModule](Launch_parameters.md#project) - имя верхнего модуля, или список верхних модулей через запятую. Если этот параметр задан (не пустой), будут подключаться не все найденные lsf-файлы, а только заданный модуль(и) и все их [зависимости](Modules.md#depends) (объединение, если указано несколько), а также модули, от которых зависит код модуля [`LogicsExtendCode`](System_SystemEvents.md), со всеми их зависимостями. По умолчанию этот параметр считается не заданным (пустым). В сочетании с [dryRun](Working_parameters.md) позволяет быстро проверить несколько модулей, не загружая весь проект (код модуля `LogicsExtendCode` при этом не читается, и модули, которые подключает только он, не загружаются).
-   [logics.orderDependencies](Launch_parameters.md#project) - переопределение порядка зависимостей (задается как имена модулей через запятую). Так если `A` зависит от `B` и `C`, а этом параметре присутствует `B` и `C`, причем `C` идет раньше `B`, то `C` будет инициализирован до `B`. По умолчанию этот параметр считается не заданным (пустым), то есть используется порядок `REQUIRE` в самих lsf файлах.

Вне зависимости от описанных выше параметров, платформа всегда автоматически загружает следующие системные модули: [`System`](https://github.com/lsfusion/platform/blob/master/server/src/main/lsfusion/system/System.lsf), [`Service`](https://github.com/lsfusion/platform/blob/master/server/src/main/lsfusion/system/Service.lsf), [`Reflection`](https://github.com/lsfusion/platform/blob/master/server/src/main/lsfusion/system/Reflection.lsf), [`Authentication`](https://github.com/lsfusion/platform/blob/master/server/src/main/lsfusion/system/Authentication.lsf), [`Security`](https://github.com/lsfusion/platform/blob/master/server/src/main/lsfusion/system/Security.lsf), [`SystemEvents`](https://github.com/lsfusion/platform/blob/master/server/src/main/lsfusion/system/SystemEvents.lsf), [`Email`](https://github.com/lsfusion/platform/blob/master/server/src/main/lsfusion/system/Email.lsf), [`Icon`](https://github.com/lsfusion/platform/blob/master/server/src/main/lsfusion/system/Icon.lsf), [`Scheduler`](https://github.com/lsfusion/platform/blob/master/server/src/main/lsfusion/system/Scheduler.lsf), [`Time`](https://github.com/lsfusion/platform/blob/master/server/src/main/lsfusion/system/Time.lsf), [`Utils`](https://github.com/lsfusion/platform/blob/master/server/src/main/lsfusion/system/Utils.lsf) и [`UserEvents`](https://github.com/lsfusion/platform/blob/master/server/src/main/lsfusion/system/UserEvents.lsf). Сама по себе загрузка не делает их объявления доступными в других модулях: чтобы использовать любой из этих [системных модулей](System_modules.md), кроме `System`, модуль должен [зависеть](Modules.md#depends) от него (`REQUIRE`), непосредственно или через другие модули.

### Язык

[Опция `CHECKED` инструкции `CONSTRAINT`](../language/CONSTRAINT_statement.md) применяет ограничение для фильтрации значений, предлагаемых для свойства.

Инструкции [`BEFORE`](../language/BEFORE_statement.md) и [`AFTER`](../language/AFTER_statement.md) добавляют аспекты, выполняемые соответственно до и после действия.

В [инструкции `NAVIGATOR`](../language/NAVIGATOR_statement.md) можно запланировать периодические действия с помощью `SCHEDULE`.

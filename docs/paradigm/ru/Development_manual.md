---
slug: "/Development_manual"
title: 'Для разработки'
---


:::info
Для установки сервера приложений, IDE и клиента на компьютере должна быть предварительно установлена Java версии не ниже 8u272.
:::


:::info
Для работы сервера приложений должен быть открыт доступ к серверу управления базами данных PostgreSQL версии не ниже 9.6. PostgreSQL сервер должен принимать подключения, используя авторизацию по паролю методом md5 или trust. Настроить авторизацию можно, отредактировав файл `pg_hba.conf`, как это описано в [документации](http://www.postgresql.org/docs/9.2/static/auth-pg-hba-conf.html) PostgreSQL.
:::

### Установка плагина к IDE


:::info
Для установки плагина на компьютере должна быть установлена IntelliJ IDEA не ниже 2025.2 версии.
:::

<iframe width="245px" height="48px" src="https://plugins.jetbrains.com/embeddable/install/7601"></iframe>

### Установка сервера приложений через IDE

-   При [создании нового lsFusion проекта](IDE.md#newproject) напротив `lsFusion library` нажать кнопку `Download`: IDEA автоматически скачает jar-файл последней (не beta) версии сервера lsFusion с [центрального сервера](https://download.lsfusion.org/java/) и установит этот файл в качестве зависимости этого проекта (а точнее единственного его модуля: `File > Project Structure > Modules > имя проекта > вкладка Dependencies`). Также, при необходимости, можно скачать другую (отличную от последней) версию сервера или выбрать уже скачанный jar-файл сервера на локальном диске.  


:::info
Отметим, что IDEA запоминает скачанный / указанный файл сервера приложений в своих настройках и автоматически подставляет его при создании других lsFusion проектов. 
:::

### Установка десктоп-клиента

-   После старта сервера в логе старта одной из последних строк будет строка со ссылкой на jnlp-файл (например, https://download.lsfusion.org/java/lsfusion-client-6.2.jnlp), запуск которого приведёт к автоматической установке клиента при помощи технологии Java Web Start.
-   В Maven проектах десктоп-клиент также можно [запускать прямо из IDE](#mavenclient).

### Установка веб-клиента

-   Установить [Apache Tomcat](https://tomcat.apache.org/download-90.cgi) 9й версии.
-   Добавить `--add-opens=java.base/java.util=ALL-UNNAMED` в параметры запуска Apache Tomcat, если используется версия Java выше 11. 
-   Скачать [веб-клиента](https://download.lsfusion.org/java/lsfusion-client-6.2.war) платформы lsFusion.
-   Поместить war-файл в папку webapps Apache Tomcat, например, с именем lsfusion.war.
-   Веб-клиент будет доступен по адресу http://localhost:8080/lsfusion.

## Установка в существующих Java-проектах

### Установка сервера приложений через IDE {#existingide}

-   Скачать файл `lsfusion-server-<version>.jar` нужной версии (например `lsfusion-server-6.2.jar`) с [центрального сервера](https://download.lsfusion.org/java/) в папку нужного модуля проекта (далее будем называть эту папку `$FUSION_DIR$`).
-   Если сервер БД находится на другом компьютере, а также если на сервере БД включена авторизация (например, для Postgres, по методу md5 и пароль postgres не пустой), задать [параметры подключения к серверу БД](Launch_parameters.md#connectdb) (например, создав [файл настроек](Launch_parameters.md#filesettings) запуска в папке проекта)
-   Добавить скачанный файл в качестве зависимости нужного модуля проекта (`File > Project Structure > Modules > имя модуля > вкладка Dependencies > +`) 
-   Создать [конфигурацию запуска](IDE.md#configuration) (при создании нового lsFusion проекта этот и верхние два пункта выполняются автоматически). Если платформа подключается в качестве библиотеки, вместо создания конфигурации можно использовать Spring bean c идентификатором `logicsInstance` из конфигурационного файл `lsfusion.xml`, и его методы `start()` и `stop()` отвечающий за старт и остановку сервера приложений соответственно.


:::info
Для существующего maven-проекта установку и подключение сервера можно (и нужно) делать по другому (см. ниже). 
:::

### Установка сервера приложений через Maven (только для Maven проектов) {#maven}

-   Прописать в `pom.xml` или в качестве parent `lsfusion.platform.build:logics`, или в качестве dependency `lsfusion.platform:server` (на данный момент эти артефакты не находятся в центральном репозитарии, поэтому дополнительно необходимо прописать путь к lsFusion-репозитарию), например:
    ```xml
    <repositories>
        <repository>
            <id>lsfusion</id>
            <name>lsFusion Public Repository</name>
            <url>https://repo.lsfusion.org</url>
        </repository>
    </repositories>

    <parent>
        <groupId>lsfusion.platform.build</groupId>
        <artifactId>logics</artifactId>
        <version>6.2</version>
    </parent>
    ```
    Первый вариант (с parent) хорош тем, что:

    -   Maven автоматически настроит сборку uber-jar (то есть один файл, содержащий все файлы проекта). Запустить эту сборку можно используя maven-профиль `assemble` - при его включении на фазе package дополнительно формируется jar-файл `lsfusion-server-<версия проекта>.jar` в папке `target`, который содержит не только файлы этого проекта, но и файлы всех зависимостей проекта. В сформированном jar-файле не будет только файлов сервера приложений. Это удобно в тех случаях, когда сервер приложений устанавливается отдельно от самого приложения (например, при [автоматической установке](Execution_auto.md)), и включение сервера приложения в результирующий uber-jar нежелательно. Сам по себе такой jar-файл не запускается: в его манифесте указан главный класс сервера приложений, которого в нём нет, поэтому `java -jar` завершается ошибкой `Could not find or load main class lsfusion.server.logics.BusinessLogicsBootstrap`. Его запускают [с jar-файлом сервера приложений в classpath](Execution_manual.md#command) либо помещают в classpath [установленного сервера](Execution_auto.md). Помимо `assemble`, в платформе также поддерживается maven-профиль `embed-server`, при включении которого (вместе с `assemble`) при формировании этого jar-файла туда будут включаться и файлы сервера приложений (пример команды: `mvn package -P assemble,embed-server`).

    -   Maven и IDE автоматически определят source и resources директории (например таким по умолчанию является `src/main/lsfusion`)

    -   Maven автоматически настроит weav'инг аспектов сервера приложений. Впрочем, это необходимо в достаточно редких случаях: если в проекте есть прикладные rmi-сервера (то есть объекты наследующие `lsfusion.interop.server.RmiServerInterface`, доступ которыми осуществляется удаленно через RMI) или используются различные системные аннотации сервера приложений (например `lsfusion.server.base.caches.IdentityLazy` для кэширования результатов выполнения).

    По втором варианте все вышеперечисленное необходимо настраивать вручную непосредственно разработчику.

    Также как и для других проектов, не созданных при помощи операции создания нового lsFusion проекта, для maven-проекта необходимо вручную создать [файл настроек](Launch_parameters.md#filesettings) и [конфигурацию запуска](IDE.md#configuration) (или если платформу необходимо подключить в качестве библиотеки использовать [специальный Spring bean](#existingide))

### Проверка логики через Maven (только для Maven проектов с parent `logics`) {#mavendryrun}

Если в качестве parent прописан `lsfusion.platform.build:logics`, логику проекта можно проверить без подключения к базе данных. Для этого выполните в папке модуля проекта команду:

```bash
mvn compile exec:exec@dry-run
```

Команда компилирует Java-классы проекта и запускает сервер приложений с [параметром](Working_parameters.md) `dryRun` и [настройками](Launch_parameters.md#filesettings) из этой папки. Дополнительные [Java-параметры запуска](Launch_parameters.md#appjava) сервера передаются через свойство `dryRun.args`, например `-DdryRun.args=-Dlogics.topModule=MyModule`. Если в логике найдены ошибки, они выводятся в лог, а команда завершается с ошибкой.

Логика проверяется на той версии платформы, которая указана в `pom.xml`. Если в профиле `assemble` проекта задана другая версия (зависимостей `lsfusion.platform:api` и `lsfusion.platform:server`), то при включении этого профиля логика проверяется на ней. Это нужно, когда проект разрабатывается на одной версии платформы, а поставляется для другой:

```bash
mvn compile exec:exec@dry-run -P assemble
```

В IDE эта команда (без `mvn`) задается в Maven-конфигурации запуска. Если проект зависит от других модулей, открытых в IDE, в конфигурации нужно включить `Resolve Workspace artifacts`, иначе они берутся из локального репозитария Maven.

### Запуск десктоп-клиента через Maven (только для Maven проектов с parent `logics`) {#mavenclient}

Если в качестве parent прописан `lsfusion.platform.build:logics`, десктоп-клиент можно запускать прямо из IDE при помощи maven-профиля `exec-client`. Клиент той же версии платформы, что указана в `pom.xml`, подключается как Maven-зависимость, поэтому его не нужно отдельно скачивать и устанавливать.

-   Создать Maven-конфигурацию запуска (`Run > Edit Configurations > + > Maven`):
    -   `Working directory` - папка модуля проекта
    -   `Command line`:
        ```
        antrun:run --non-recursive -Dlsfusion.client.hostname=localhost -Dlsfusion.client.hostport=7652
        ```
    -   `Profiles` - `exec-client`
    -   `JRE` (в разделе `Java`) - Java, на которой будет запускаться клиент

    Клиент запускается Maven'ом в отдельном Java-процессе, поэтому запуск этой конфигурации в режиме Debug отлаживает Maven, а не клиент.
-   Клиент настраивается системными свойствами в `Command line`:

    |Свойство|Описание|
    |---|---|
    |`lsfusion.client.hostname`|Хост сервера приложений|
    |`lsfusion.client.hostport`|Порт сервера приложений (обычно `7652`), задается вместе с `lsfusion.client.hostname`|
    |`lsfusion.client.exportname`|Имя экспорта сервера приложений (по умолчанию `default`)|
    |`lsfusion.client.user`, `lsfusion.client.password`|Логин и пароль, с которыми клиент входит без диалога авторизации, если задан также `lsfusion.client.hostname` (диалог показывается, только если авторизация не прошла)|
    |`lsfusion.client.autologin`|Если `true`, клиент подключается анонимно без диалога авторизации. На сервере должен быть разрешен анонимный доступ к UI ([параметр](Working_parameters.md) `enableUI` или [режим разработки](Launch_parameters.md#devmode))|

:::info
Если используется Java 16 и выше, клиенту нужен доступ к внутренним пакетам модуля `java.desktop`. Так как клиент запускается в отдельном Java-процессе, `VM options` конфигурации на него не действуют, поэтому параметры нужно передать через переменную окружения `JDK_JAVA_OPTIONS` (поле `Environment variables` конфигурации):
```
JDK_JAVA_OPTIONS=--add-opens=java.desktop/sun.swing=ALL-UNNAMED --add-opens=java.desktop/sun.font=ALL-UNNAMED --add-opens=java.desktop/javax.swing=ALL-UNNAMED --add-opens=java.desktop/javax.swing.text=ALL-UNNAMED --add-opens=java.desktop/javax.swing.plaf.basic=ALL-UNNAMED --add-exports=java.desktop/sun.swing=ALL-UNNAMED --add-exports=java.desktop/sun.awt=ALL-UNNAMED
```
:::


:::info
Если работа идет с большим проектом и в нем активно используются [метакоды](Metaprogramming.md) (например [ERP](https://github.com/lsfusion-solutions/erp)), рекомендуется в параметрах запуска IDEA (`idea.exe.vmoptions` или `idea64.exe.vmoptions`) увеличить `Xmx` хотя бы до 2gb.
:::

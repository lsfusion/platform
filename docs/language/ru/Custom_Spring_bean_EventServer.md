---
slug: "/Custom_Spring_bean_EventServer"
title: 'Свой Spring bean (EventServer)'
---

`EventServer` — базовый класс компонентов Spring, которые обращаются к lsFusion из кода на Java на сервере приложений. Такие компоненты могут запускать фоновые задачи и интеграционные серверы, обрабатывать потоки событий и предоставлять сервисы по RMI.

Это второй из двух способов [обращения из внутренней системы](../paradigm/Access_from_an_internal_system.md), параллельный пути через [`InternalAction`](../paradigm/Internal_call_INTERNAL.md#java).

### Базовый класс

Выбор базового класса зависит от назначения компонента.

- `MonitorServer` — для большинства компонентов, в том числе планировщиков, обработчиков подключений, получателей сообщений из очередей и периодических задач.
- `RmiServer` — для сервиса, который внешние клиенты вызывают по RMI.

Реализуйте [`getEventName()` и `getLogicsInstance()`](Java_integration_API.md#eventserver-hierarchy) и переопределите нужные методы жизненного цикла.

От [контекста потока](Java_integration_API.md#working-with-threads-correctly) зависит, какой стек выполнения доступен компоненту.

### Экспорт по RMI

Компонент на основе `RmiServer` реализует [интерфейс удалённого вызова](Java_integration_API.md#rmi-export), например `MyRemoteInterface`.

```java
public interface MyRemoteInterface extends RmiServerInterface {
    String doSomething(String arg) throws RemoteException;
}
```

Если компонент часто обращается к `RmiManager`, можно добавить вспомогательный метод, как `EquipmentServer.getRmiManager()` в ERP.

`createSession()` бросает `SQLException`, методы `LP` / `LA` / `applyException` — `SQLException` и `SQLHandledException`. В RMI-методе это обычно ловится одним блоком и заворачивается в `RemoteException`:

```java
@Override
public String doSomething(String arg) throws RemoteException {
    BusinessLogics BL = getLogicsInstance().getBusinessLogics();
    try (DataSession session = createSession()) {
        String result = "..."; // читать/писать свойства, выполнять действия — getStack() валиден
        session.applyException(BL, getStack()); // обязательно, если что-то писали
        return result;
    } catch (SQLException | SQLHandledException e) {
        throw new RemoteException("doSomething failed", e);
    }
}
```

### Жизненный цикл

Bean инжектируется через Spring (минимально достаточно `logicsInstance` (`LogicsInstance`); через него доступны `getBusinessLogics()`, `getDbManager()`, `getRmiManager()`). Стандартные методы жизненного цикла вызываются на разных этапах запуска и остановки.

- `afterPropertiesSet()` (когда bean реализует `InitializingBean`) — сразу после Spring DI. Здесь только `Assert.notNull(...)` для проверки инжекции. Runtime платформы ещё не готов, открывать сессии нельзя.
- `onInit(LifecycleEvent)` — платформа начала инициализацию. Здесь резолвят [модуль](../paradigm/Modules.md) (`getLogicsInstance().getBusinessLogics().getModule("MyModule")`) и сохраняют `LP` / `LA`-обёртки в полях через `LM.findProperty(...)` / `LM.findAction(...)`.
- `onStarted(LifecycleEvent)` — после запуска платформы запустите фоновые потоки и обработчики событий. Для `RmiServer` явно экспортируйте компонент вызовом `getLogicsInstance().getRmiManager().bindAndExport(name, this)`.
- `onStopping(LifecycleEvent)` — остановите потоки компонента. Для `RmiServer` вызовите `getLogicsInstance().getRmiManager().unbindAndUnexport(name, this)`.

Если компонент должен подняться после основной платформы, в конструкторе передают `super(DAEMON_ORDER)`.

### Чтение, запись и выполнение

Для [работы со свойствами и выполнения действий](Java_integration_API.md#properties-and-actions) компонент использует `DataSession` и `ExecutionStack`. В примере для краткости `LP` и `LA` получены в месте вызова.

```java
BusinessLogics BL = getLogicsInstance().getBusinessLogics();
LP<?> someProperty = BL.findProperty("MyModule.name[MyModule.Class]");
LA<?> someAction = BL.findAction("MyModule.name[MyModule.Class]");
ExecutionStack stack = getStack();

DataObject keyObject = new DataObject(keyValue, (ConcreteCustomClass) BL.findClass("MyModule.Class"));

try (DataSession session = createSession()) {
    Object value = someProperty.read(session, keyObject);
    someProperty.change(newJavaValue, session, keyObject);
    someAction.execute(session, stack, keyObject);
    session.applyException(BL, stack);
}
```

В примере для [применения изменений сессии](Java_integration_API.md#change-session) вызывается `applyException`.

### Подключение в Spring

Чтобы подключить свой bean, проектный модуль кладёт `lsfusion-bootstrap.xml` в `src/main/resources` (он перекрывает платформенный одноимённый файл). В нём импортируется `lsfusion.xml`, объявляется bean и регистрируется в `customLifecycleListeners`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<beans xmlns="http://www.springframework.org/schema/beans"
       xmlns:util="http://www.springframework.org/schema/util"
       xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
       xsi:schemaLocation="http://www.springframework.org/schema/beans http://www.springframework.org/schema/beans/spring-beans.xsd
                           http://www.springframework.org/schema/util http://www.springframework.org/schema/util/spring-util.xsd"
       default-lazy-init="true">

    <import resource="classpath:lsfusion.xml"/>

    <bean id="dataSyncServer" class="myapp.controller.DataSyncServer">
        <property name="logicsInstance" ref="logicsInstance"/>
    </bean>

    <util:list id="customLifecycleListeners">
        <ref bean="dataSyncServer"/>
    </util:list>

</beans>
```

`<util:list id="customLifecycleListeners">` подменяет одноимённый пустой список из платформенного `lsfusion.xml` и перечисляет bean-ы, которые должны получать `onInit` / `onStarted` / `onStopping`.

:::info
Если bean дополнительно нужно делать доступным через `getLogicsInstance().getCustomObject(MyClass.class)` из произвольного места кода, его перечисляют ещё и в `<util:list id="customObjects">` — это сервисный реестр платформы (карта `Class → Object`). На практике такие bean-ы часто регистрируются сразу в обоих списках.
:::

### Пример

`DataSyncServer` — periodic-задача, которая раз в минуту опрашивает внешнюю систему и обновляет статистику в lsFusion-свойствах. Резолвит свойства в `onInit`, запускает executor в `onStarted`, гасит executor в `onStopping`, применяет изменения в `DataSession`.

```java
package myapp.controller;

import lsfusion.server.base.controller.lifecycle.LifecycleEvent;
import lsfusion.server.base.controller.manager.MonitorServer;
import lsfusion.server.base.controller.thread.ExecutorFactory;
import lsfusion.server.language.ScriptingErrorLog;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.language.property.LP;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.logics.LogicsInstance;
import lsfusion.server.logics.action.session.DataSession;
import lsfusion.server.physics.admin.log.ServerLoggers;
import org.apache.log4j.Logger;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.util.Assert;

import java.time.LocalDateTime;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class DataSyncServer extends MonitorServer implements InitializingBean {

    private static final Logger logger = ServerLoggers.startLogger;

    private LogicsInstance logicsInstance;
    private ScheduledExecutorService executor;

    private LP<?> lastSyncedAt;
    private LP<?> totalRecordCount;

    public DataSyncServer() {
        super(DAEMON_ORDER);
    }

    public void setLogicsInstance(LogicsInstance logicsInstance) { this.logicsInstance = logicsInstance; }

    @Override public LogicsInstance getLogicsInstance() { return logicsInstance; }
    @Override public String getEventName() { return "data-sync"; }

    @Override
    public void afterPropertiesSet() {
        Assert.notNull(logicsInstance, "logicsInstance must be specified");
    }

    @Override
    protected void onInit(LifecycleEvent event) {
        ScriptingLogicsModule LM = getLogicsInstance().getBusinessLogics().getModule("DataSync");
        Assert.notNull(LM, "DataSync module not found");
        try {
            lastSyncedAt = LM.findProperty("lastSyncedAt[]");
            totalRecordCount = LM.findProperty("totalRecordCount[]");
        } catch (ScriptingErrorLog.SemanticErrorException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    protected void onStarted(LifecycleEvent event) {
        executor = ExecutorFactory.createMonitorScheduledThreadService(1, this);
        executor.scheduleAtFixedRate(this::syncOnce, 0, 1, TimeUnit.MINUTES);
    }

    @Override
    protected void onStopping(LifecycleEvent event) {
        if (executor != null) executor.shutdownNow();
    }

    private void syncOnce() {
        BusinessLogics BL = getLogicsInstance().getBusinessLogics();
        try (DataSession session = createSession()) {
            int recordCount = fetchExternalCount();
            lastSyncedAt.change(LocalDateTime.now(), session);
            totalRecordCount.change(recordCount, session);
            session.applyException(BL, getStack());
        } catch (Exception e) {
            // periodic task: log and let the next tick retry
            // (any uncaught exception, including runtime ones from fetchExternalCount,
            //  would suppress further runs of scheduleAtFixedRate)
            logger.error("data sync failed", e);
        }
    }

    private int fetchExternalCount() {
        // call external system
        return 0;
    }
}
```

Метод `syncOnce` записывает ошибки в журнал, чтобы [периодическая задача](Java_integration_API.md#working-with-threads-correctly) могла выполниться снова через минуту.

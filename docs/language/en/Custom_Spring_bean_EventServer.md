---
slug: "/Custom_Spring_bean_EventServer"
title: 'Custom Spring bean (EventServer)'
---

`EventServer` is the base class for Spring beans that access lsFusion from Java code in the application server. Such beans can run background jobs, host integration servers, process event streams or expose RMI services.

This is the second of the two ways of [accessing lsFusion from an internal system](../paradigm/Access_from_an_internal_system.md), parallel to the [`InternalAction`](../paradigm/Internal_call_INTERNAL.md#java) path.

### Base class

Choose the base class for the component.

- `MonitorServer` — for most components, including schedulers, socket listeners, message queue consumers and periodic jobs.
- `RmiServer` — for a service that external clients call over RMI.

Implement [`getEventName()` and `getLogicsInstance()`](Java_integration_API.md#eventserver-hierarchy) and override the lifecycle methods the bean needs.

The [thread context](Java_integration_API.md#working-with-threads-correctly) determines which execution stack the bean can use.

### RMI export

The `RmiServer` bean implements a [remote interface](Java_integration_API.md#rmi-export) such as `MyRemoteInterface`.

```java
public interface MyRemoteInterface extends RmiServerInterface {
    String doSomething(String arg) throws RemoteException;
}
```

A bean that uses `RmiManager` frequently can define a helper such as `EquipmentServer.getRmiManager()` in ERP.

`createSession()` throws `SQLException`, and the `LP` / `LA` / `applyException` calls throw `SQLException` and `SQLHandledException`. In a remote method these are usually caught in one block and wrapped in `RemoteException`:

```java
@Override
public String doSomething(String arg) throws RemoteException {
    BusinessLogics BL = getLogicsInstance().getBusinessLogics();
    try (DataSession session = createSession()) {
        String result = "..."; // read/write properties, execute actions — getStack() is valid
        session.applyException(BL, getStack()); // required if anything was written
        return result;
    } catch (SQLException | SQLHandledException e) {
        throw new RemoteException("doSomething failed", e);
    }
}
```

### Lifecycle

The bean is injected via Spring (the minimum is `logicsInstance` (`LogicsInstance`), through which the bean reaches `getBusinessLogics()`, `getDbManager()`, `getRmiManager()`). The standard hooks are used as follows:

- `afterPropertiesSet()` (when the bean implements `InitializingBean`) — fires right after Spring DI. Only the injection check goes here (`Assert.notNull(...)`). The platform runtime is not ready yet, sessions cannot be opened.
- `onInit(LifecycleEvent)` — platform initialisation has started. This is where the [module](../paradigm/Modules.md) is resolved (`getLogicsInstance().getBusinessLogics().getModule("MyModule")`) and `LP` / `LA` wrappers are stored in fields via `LM.findProperty(...)` / `LM.findAction(...)`.
- `onStarted(LifecycleEvent)` — once the platform is running, start background threads and listeners. For `RmiServer`, explicitly export the bean with `getLogicsInstance().getRmiManager().bindAndExport(name, this)`.
- `onStopping(LifecycleEvent)` — stop the bean’s threads. For `RmiServer`, call `getLogicsInstance().getRmiManager().unbindAndUnexport(name, this)`.

If the component must come up after the main platform, pass `super(DAEMON_ORDER)` in the constructor.

### Reading, writing and executing

The bean uses a `DataSession` and an `ExecutionStack` to [access properties and run actions](Java_integration_API.md#properties-and-actions). For brevity, the example looks up `LP` and `LA` at the call site.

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

The example [applies the session’s changes](Java_integration_API.md#change-session) with `applyException`.

### Wiring up in Spring

To plug the bean in, the project module places its `lsfusion-bootstrap.xml` into `src/main/resources` (it shadows the platform file with the same name). It imports `lsfusion.xml`, declares the bean, and registers it in `customLifecycleListeners`:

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

`<util:list id="customLifecycleListeners">` overrides the same empty list from the platform's `lsfusion.xml` and lists the beans that should receive `onInit` / `onStarted` / `onStopping`.

:::info
If the bean must also be reachable from arbitrary code via `getLogicsInstance().getCustomObject(MyClass.class)`, list it additionally under `<util:list id="customObjects">` — the platform's service registry (a `Class → Object` map). In practice such beans are commonly registered in both lists at once.
:::

### Example

`DataSyncServer` is a periodic job that polls an external system once a minute and updates statistics in lsFusion properties. It resolves properties in `onInit`, starts an executor in `onStarted`, shuts the executor down in `onStopping`, and applies changes in `DataSession`.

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
            // (any uncaught exception — including runtime ones from fetchExternalCount —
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

`syncOnce` logs failures so that [the periodic task](Java_integration_API.md#working-with-threads-correctly) can run again the next minute.

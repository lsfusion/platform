---
slug: "/Java_integration_API"
title: 'Java API for integrations'
---

The Java integration API provides classes and methods for accessing lsFusion from Java code in the application server. The API is available in `InternalAction` subclasses (see [internal call (`INTERNAL`)](../paradigm/Internal_call_INTERNAL.md)) and in [Spring beans based on `EventServer`](Custom_Spring_bean_EventServer.md).

### Fully qualified names of the key classes

JDK and framework / infrastructure types (`java.rmi.RemoteException`, `java.sql.SQLException`, `org.springframework.beans.factory.InitializingBean`, etc.) are not listed.

```
lsfusion.server.logics.LogicsInstance
lsfusion.server.logics.BusinessLogics
lsfusion.server.language.ScriptingLogicsModule
lsfusion.server.language.ScriptingErrorLog
lsfusion.server.language.property.LP
lsfusion.server.language.action.LA
lsfusion.server.data.value.ObjectValue
lsfusion.server.data.value.DataObject
lsfusion.server.data.value.NullValue
lsfusion.server.data.sql.exception.SQLHandledException
lsfusion.server.logics.action.session.DataSession
lsfusion.server.logics.property.data.SessionDataProperty
lsfusion.base.lambda.set.FunctionSet
lsfusion.server.logics.action.controller.context.ExecutionContext
lsfusion.server.logics.action.controller.stack.ExecutionStack
lsfusion.server.logics.classes.ValueClass
lsfusion.server.logics.classes.ConcreteClass
lsfusion.server.logics.classes.data.time.DateClass
lsfusion.server.logics.classes.user.CustomClass
lsfusion.server.logics.classes.user.ConcreteCustomClass
lsfusion.server.logics.property.classes.ClassPropertyInterface
lsfusion.server.logics.form.struct.group.Group
lsfusion.server.logics.form.struct.FormEntity
lsfusion.server.physics.dev.integration.internal.to.InternalAction
lsfusion.server.base.controller.lifecycle.LifecycleAdapter
lsfusion.server.base.controller.lifecycle.LifecycleEvent
lsfusion.server.base.controller.lifecycle.LifecycleListener
lsfusion.server.base.controller.manager.EventServer
lsfusion.server.base.controller.manager.MonitorServer
lsfusion.server.base.controller.remote.manager.RmiServer
lsfusion.server.base.controller.remote.RmiManager
lsfusion.server.base.controller.thread.ExecutorFactory
lsfusion.server.base.controller.thread.ThreadLocalContext
lsfusion.server.physics.exec.db.controller.manager.DBManager
lsfusion.interop.server.RmiServerInterface
```

`ScriptingErrorLog.SemanticErrorException` is an inner class of `ScriptingErrorLog`. Thrown by the resolving methods (`findProperty` / `findAction` / `findClass` / `findGroup` / `findForm`), so subclass constructors of `InternalAction` that call them usually declare `throws ScriptingErrorLog.SemanticErrorException`. The base `InternalAction(LM, classes...)` itself declares no checked exceptions. In bean lifecycle methods (which also declare no checked exceptions) `SemanticErrorException` is commonly caught and wrapped in a `RuntimeException`.

### Root objects

`LogicsInstance` — root platform object, injected into a Spring bean via DI (or reached through `context.getLogicsInstance()` inside an `InternalAction`).
- `getBusinessLogics()` → `BusinessLogics`
- `getDbManager()` → `DBManager`
- `getRmiManager()` → `RmiManager`
- `getCustomObject(Class<T>)` → bean from `<util:list id="customObjects">`

`BusinessLogics` (commonly `BL`) — root of business logic. Its lookup methods take canonical names with a namespace, including the namespaces of user-defined classes in signatures.
- `findProperty(canonicalName)` → `LP<?>`
- `findAction(canonicalName)` → `LA<?>`
- `findClass(canonicalName)` → `CustomClass`
- `getModule(name)` → `ScriptingLogicsModule` for the module by name

`ScriptingLogicsModule` (commonly `LM`) — a specific [module](../paradigm/Modules.md).
- `findProperty(localName)` → `LP<?>` / `findAction(localName)` → `LA<?>` — module-scoped resolution
- `findClass(localName)` → `ValueClass` (a more general type than `BusinessLogics.findClass`'s; covers built-in classes — for user-defined classes a cast to `ConcreteCustomClass` is needed).
- `findGroup(localName)` → `Group` / `findForm(localName)` → `FormEntity`

### Properties and actions {#properties-and-actions}

`LP<?>` — Java wrapper over a [property](../paradigm/Properties.md).
- `read(session, ObjectValue... params)` → `Object` — current value (a Java value for scalar properties; a `Long` id for object-class properties)
- `read(context, ObjectValue... params)` → `Object`
- `readClasses(session, ObjectValue... params)` → `ObjectValue` — for object-class properties returns a `DataObject` with the concrete class set (or `NullValue`). Convenient when the value has to be passed straight into `LP.change` / `LA.execute` without rebuilding the class manually
- `readClasses(context, ObjectValue... params)` → `ObjectValue`
- `change(value, session, DataObject... params)` — write a Java value into the session
- `change(value, context, DataObject... params)` — write a Java value into the current change session
- `change(ObjectValue value, session, DataObject... params)` — write an object value (useful when copying a value read through `readClasses`)
- `change(ObjectValue value, context, DataObject... params)`

`LA<?>` — Java wrapper over an [action](../paradigm/Actions.md).
- `execute(session, stack, ObjectValue... params)` — run with own session+stack
- `execute(context, ObjectValue... params)` — run from inside an `InternalAction` in the current change session

### Object parameters

In `executeInternal`, arguments of user-defined classes are passed directly as `ObjectValue`. This is the common base type for a `DataObject` (non-`NULL`) or a `NullValue` (`NullValue.instance`).

`DataObject(Object value, ConcreteClass cls)` — non-`NULL` parameter constructor with an explicit class (needed for instance for dates and user-defined classes). Neither `BusinessLogics.findClass(name)` (returns `CustomClass`) nor `LM.findClass(name)` (returns `ValueClass`) gives a `ConcreteClass` directly — for a user-defined class a cast to `ConcreteCustomClass` is required: `new DataObject(userId, (ConcreteCustomClass) BL.findClass("Authentication.CustomUser"))`. For built-in classes use the `instance` field: `new DataObject(LocalDate.of(...), DateClass.instance)`. For a few built-in scalar types convenience one-arg constructors exist: `String`, `Integer`, `Long`, `Boolean`, `Double`.

### Change session {#change-session}

`DataSession` — change [session](../paradigm/Change_sessions.md), accumulates changes until applied. Opened through `EventServer.createSession()` or `dbManager.createSession()`. Implements `AutoCloseable` — properly used in try-with-resources, an unapplied session is rolled back.
- `applyException(BL, stack)` — apply, throwing on failure
- `applyMessage(BL, stack)` → `String` — apply, returning the error message or `null`
- `void setNoCancelInTransaction(boolean noCancelInTransaction)` — pass `true` to suppress cancellation during a transaction that applies the session's changes

### `InternalAction` {#internalaction}

`InternalAction extends ExplicitAction` (`lsfusion.server.physics.dev.integration.internal.to.InternalAction`) — base class for an `INTERNAL` Java target. Constructor: `(ScriptingLogicsModule LM, ValueClass... classes)`.

The action's constructor must be public. Its first parameter must have the exact runtime class of the module that declares the action with `INTERNAL`. This is usually `ScriptingLogicsModule`. If the module has its own Java subclass, use that subclass. For an action with no parameters, the platform first looks for a constructor taking just the module. If that constructor is absent or the action has parameters, the platform looks for a constructor taking the module and a `ValueClass[]`.

- `protected abstract void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException` — implement the Java action in this method.
- `findProperty(name)` / `findAction(name)` / `findClass(name)` / `findGroup(name)` / `findForm(name)` — resolution through `LM`.
- `getParam(int i, context)` → `Object` — parameter value at zero-based index `i`.
- `getParamValue(int i, context)` → `ObjectValue` — positional `ObjectValue`.
- `getParamInterface(int i)` → `ClassPropertyInterface` — positional parameter interface.
- `allowNulls()` — returns `false` by default. Override it to return `true` to run the action with `NULL` arguments even without the [`NULL` option](INTERNAL_operator.md#null).
- Field `interfaces` — the unordered set of the action's `ClassPropertyInterface`s. Use `getParamInterface(i)` to access a parameter by position or `getOrderInterfaces()` for all interfaces in parameter order.

### `ExecutionContext` {#executioncontext}

`ExecutionContext<P>` provides the execution context for a call to `InternalAction.executeInternal`. In an inline Java fragment, `context` has the type `lsfusion.server.logics.action.controller.context.ExecutionContext<ClassPropertyInterface>`.
- `getKeyObject(P key)` → `Object` — raw value, may be `null`
- `getKeyValue(P key)` → `ObjectValue` — `DataObject` or `NullValue`
- `getDataKeyValue(P key)` → `DataObject` — use for actions that do not run if any argument is `NULL`
- `getBL()` → `BusinessLogics`
- `getSession()` → current `DataSession`
- `boolean apply() throws SQLException, SQLHandledException` — apply the current change session and return whether the apply succeeded
- `void cancel(FunctionSet<SessionDataProperty> keep) throws SQLException, SQLHandledException` — cancel changes in the current session. Outside an apply transaction, `keep` selects additional session-local properties whose values are retained
- field `stack` → current `ExecutionStack` (`context.stack`, public field)
- `messageSuccess(message, header)` / `messageError(message)` / `messageError(message, header)` — user-facing messages
- `delayUserInteraction(ClientAction)` — deferred client action (runs after the current stack completes)
- `requestUserInteraction(ClientAction)` → `Object` — synchronous client action that waits for a result (e.g. a confirmation dialog)

### `EventServer` hierarchy {#eventserver-hierarchy}

`LifecycleAdapter implements LifecycleListener` — base class with lifecycle hooks:
- `onInit(LifecycleEvent)`, `onStarted(LifecycleEvent)`, `onStopping(LifecycleEvent)`, `onStopped(LifecycleEvent)`, `onError(LifecycleEvent)` — overridable
- `getOrder()` — lifecycle traversal order. Standard values are constants on `LifecycleListener`: `LOGICS_ORDER` (100), `DBMANAGER_ORDER` (300), `SECURITYMANAGER_ORDER` (400), `RMIMANAGER_ORDER` (500), `BLLOADER_ORDER` (600), `DAEMON_ORDER` (8000), `REFLECTION_ORDER` (9000).

`EventServer extends LifecycleAdapter` (abstract) — base for Spring beans.
- `getEventName()` (abstract) — name used for logging. **Return a constant**, typically a string literal. An `EventServer` field initializer calls this method before the subclass fields are initialized, the subclass constructor body runs or Spring injects dependencies.
- `getLogicsInstance()` (abstract) — the bean's `LogicsInstance`.
- `createSession()` → `DataSession` through `getLogicsInstance().getDbManager()`.
- `getTopStack()` → top-level `NewThreadExecutionStack` (a single instance per bean).

`MonitorServer extends EventServer` — `getStack()` via `ThreadLocalContext.assureMonitor(this)`. Used for most Spring bean components.

`RmiServer extends EventServer` — `getStack()` via `ThreadLocalContext.assureRmi(this)`. Used for beans [exported over RMI](#rmi-export).

### Threads

`ExecutorFactory` — thread pool factories that bring up threads in the right thread context. Tasks in these pools can call `getStack()`.
- `createMonitorThreadService(Integer threads, MonitorServer monitor)` → `ExecutorService`
- `createMonitorScheduledThreadService(Integer threads, MonitorServer monitor)` → `ScheduledExecutorService`
- `createRMIThreadService(Integer threads, RmiServer rmi)` → `ExecutorService`

`ThreadLocalContext` — manual thread-context setup for callback threads not created through `ExecutorFactory`:
- `aspectBeforeMonitorHTTP(MonitorServer)` / `aspectAfterMonitorHTTP(MonitorServer)` — wrap a block in monitor context (`MyServer.this` inside an anonymous class).
- `assureRmi(RmiServer)` — defensive call inside remote methods (usually unnecessary, since the RMI aspect sets up the context automatically).

### Working with threads correctly {#working-with-threads-correctly}

Every thread that is going to reach the lsFusion system through `getStack()`, `LP.read`/`LP.change`, `LA.execute`, `createSession()` must be in the right *thread context* — a `ThreadLocal` marker set by the platform: *monitor* for `MonitorServer` beans, *RMI* for `RmiServer`, *lifecycle* for platform init phases. Without it, `getStack()` fails on an assertion, and a session may end up without an environment.

**Where the context is set up automatically:**

1. RMI inbound calls — wrapped by `RemoteContextAspect` (Spring AOP).
2. Tasks running in threads from `ExecutorFactory.createMonitorThreadService(...)` / `createMonitorScheduledThreadService(...)` / `createRMIThreadService(...)` — every thread of such pools enters and leaves the context via `aspectBefore...` / `aspectAfter...` without user intervention.
3. `EventServer` lifecycle methods (`onInit`, `onStarted`, `onStopping`) — run in *lifecycle* context. `getTopStack()` works there, but `getStack()` does not.
4. Inside `InternalAction.executeInternal` — the context is already set (the call comes through the platform's action flow).

**When the context has to be set up manually** — on callback threads of external libraries (RabbitMQ client, MINA, WebSocket provider, etc.), on threads from `Executors.newFixedThreadPool` (not from `ExecutorFactory`), on hand-rolled `new Thread(...)`. Pairing is mandatory, always `try`/`finally`:

```java
try {
    ThreadLocalContext.aspectBeforeMonitorHTTP(MyServer.this);
    try (DataSession session = createSession()) {
        // getStack() is valid here; LP / LA can be used
    }
} finally {
    ThreadLocalContext.aspectAfterMonitorHTTP(MyServer.this);
}
```

Skipping the `aspectAfter...` is not an option: the ThreadLocal stays dirty, and the next task on this thread (especially in a shared pool) ends up in the wrong context.

**Handing work over to another thread.** `ExecutionContext` is bound to the thread that produced it (its `stack`, `getSession()`, active aspects) — you cannot just pass `context` into `executor.submit(...)` and keep working there. The right patterns are:

- In lsFusion code, use [`NEWTHREAD`](NEWTHREAD_operator.md) to run the action in another thread and [`NEWEXECUTOR`](NEWEXECUTOR_operator.md) to choose the execution service. The platform creates an `ExecutionContext` for the new thread.
- In Java code — `context.override(stack)` / `context.override(env, stack, ...)` to swap the stack within the same thread, and `RemoteNavigator.pushNotification(Notification)` to deliver work to a specific navigator on its own thread context.

**Anti-patterns:**

- **`new Thread(() -> lp.read(session, ...)).start()`** — the thread is not in the monitor context, `getStack()` fails.
- **`Executors.newFixedThreadPool(N)` or `newScheduledThreadPool(N)` without `ExecutorFactory`** — same problem, no aspects.
- **`aspectBefore...` without a paired `aspectAfter...`** — the next task on this thread inherits foreign ThreadLocal state.
- **Passing `ExecutionContext` into a background thread as-is** — once the parent action returns, its session may be closed. Further work on it breaks invariants.
- **`getStack()` inside `onInit` / `onStarted` / `onStopping`** — that is lifecycle context, not monitor. Use `getTopStack()`.
- **`DataSession` shared across threads** — `DataSession` is not thread-safe. Always open and close it in the same thread (try-with-resources).
- **Touching `RemoteForm` / client structures from an arbitrary thread without `pushNotification`** — client structures are not thread-safe, delivery must go through the notification channel.

**Multiple concurrent threads inside one bean** — a fixed pool with monitor context:

```java
@Override
protected void onStarted(LifecycleEvent event) {
    workers = ExecutorFactory.createMonitorThreadService(N, this);
    // submit tasks...
}

private void handleMessage(byte[] body) {
    workers.submit(() -> {
        try (DataSession session = createSession()) {
            // getStack() is valid here — the thread is in monitor context
            ...
        } catch (Exception e) {
            logger.error("worker failed", e); // do not propagate into a shared executor
        }
    });
}
```

Each task gets its own `DataSession` (do not share). Always catch and log exceptions inside a submitted task. In `scheduleAtFixedRate` an uncaught exception **suppresses further runs**, in a plain `submit` it is silently lost.

### RMI export {#rmi-export}

`RmiManager` (obtained via `getLogicsInstance().getRmiManager()`):
- `bindAndExport(String name, Remote remote)` — exports the object and registers it under `<exportName>/<name>`, the name the client looks up in the RMI registry. `exportName` is configured on `rmiManager` and `name` is the service identifier, e.g. `"EquipmentServer"`.
- `unbindAndUnexport(String name, Remote remote)` — removes the registry entry and stops exporting the object.
- `export(Remote)` / `unexport(Remote)` / `bind(name, Remote)` / `unbind(name)` — lower-level

The remote interface extends `lsfusion.interop.server.RmiServerInterface`. Remote methods declare `throws RemoteException`.

---
slug: "/How-to_INTERNAL"
title: 'How-to: INTERNAL'
---

## Example 1

### Task

We need to implement an action that will display a message with the server's name and IP address.

### Solution

```lsf
ip = DATA LOCAL TEXT();
getIPJava INTERNAL 'GetIP';
showIPJava 'Show computer name (Java)' {
    getIPJava();
    MESSAGE ip();
}

FORM info 'Information'
    PROPERTIES() showIPJava
;

NAVIGATOR {
    NEW info;
}
```

To solve the task, create an action using the [`INTERNAL` operator](../language/INTERNAL_operator.md) which will generate an object of the `GetIP` class (if the class has a package, then you must also specify "package" in the class name) and will call the `executeInternal` method. The source code for this class will be as follows:

#### GetIP.java

```java
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.language.ScriptingErrorLog;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.sql.SQLException;

public class GetIP extends InternalAction {

    public GetIP(ScriptingLogicsModule LM) {
        super(LM);
    }

    @Override
    protected void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        try {
            findProperty("ip").change(InetAddress.getLocalHost().toString(), context);
        } catch (UnknownHostException | ScriptingErrorLog.SemanticErrorException ignored) {
        }
    }
}
```

First, the action reads the server parameters using the built-in `InetAddress` class. Then it finds the local property `ip` declared in the same module as an action and writes the resulting value to it using the `change` method.

There is also an alternative way to set this property:

```lsf
getIPFusion INTERNAL <{ findProperty("ip").change(java.net.InetAddress.getLocalHost().toString(), context); }>;
showIPFusion 'Show computer name (Fusion)' {
    getIPFusion();
    MESSAGE ip();
}

EXTEND FORM info
    PROPERTIES() showIPFusion
;
```

For this parameterless action, use an [inline Java fragment](../language/INTERNAL_operator.md#anytokens) to avoid writing a separate class.

## Example 2

### Task

We need to implement an action that calculates the maximum common divisor of the two integers.

### Solution

```lsf
gcd = DATA LOCAL INTEGER();
calculateGCD 'Calculate GCD' INTERNAL 'CalculateGCD' (INTEGER, INTEGER);

FORM gcd 'GCD'
    OBJECTS (a = INTEGER, b = INTEGER) PANEL
    PROPERTIES 'A' = VALUE(a), 'B' = VALUE(b)

    PROPERTIES gcd(), calculateGCD(a, b)
;

NAVIGATOR {
    NEW gcd;
}
```

The key difference from the previous example is that the action has two `INTEGER` arguments. Keep this in mind when writing your own `CalculateGCD` class. Here is the source code:

#### CalculateGCD.java

```java
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.language.ScriptingErrorLog;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

import java.math.BigInteger;
import java.sql.SQLException;

public class CalculateGCD extends InternalAction {

    public CalculateGCD(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    protected void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        BigInteger b1 = BigInteger.valueOf((Integer)getParam(0, context));
        BigInteger b2 = BigInteger.valueOf((Integer)getParam(1, context));
        BigInteger gcd = b1.gcd(b2);
        try {
            findProperty("gcd[]").change(gcd.intValue(), context);
        } catch (ScriptingErrorLog.SemanticErrorException ignored) {
        }
    }
}
```

For `BigInteger.valueOf`, cast the values from [`getParam`](../language/Java_integration_API.md#internalaction) at indices `0` and `1` to `Integer`.

To [compile the class when the module loads](../language/INTERNAL_operator.md#classname), place `CalculateGCD.java` in the application resources.

## Example 3

### Task

We need to implement an action that calculates the greatest common divisor of two integers, but they are specified as properties for an object.

### Solution

```lsf
CLASS Calculation;
a = DATA INTEGER (Calculation);
b = DATA INTEGER (Calculation);
gcd = DATA INTEGER (Calculation);
calculateGCD 'Calculate GCD' INTERNAL 'CalculateGCDObject' (Calculation);

EXTEND FORM gcd
    OBJECTS c = Calculation
    PROPERTIES(c) a, b, gcd, calculateGCD GRID, NEW, DELETE
;
```

In this example we first need to read the values of the properties for the passed object, and then to write the result to a property with one input. This is done as follows:

#### CalculateGCDObject.java
```java
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.value.DataObject;
import lsfusion.server.language.ScriptingErrorLog;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

import java.math.BigInteger;
import java.sql.SQLException;

public class CalculateGCDObject extends InternalAction {

    public CalculateGCDObject(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    protected void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        try {
            DataObject calculation = (DataObject)getParamValue(0, context);
            BigInteger a = BigInteger.valueOf((Integer)findProperty("a").read(context, calculation));
            BigInteger b = BigInteger.valueOf((Integer)findProperty("b").read(context, calculation));
            BigInteger gcd = a.gcd(b);
            findProperty("gcd[Calculation]").change(gcd.intValue(), context, calculation);
        } catch (ScriptingErrorLog.SemanticErrorException ignored) {
        }
    }
}
```

[`getParamValue`](../language/Java_integration_API.md#internalaction) returns an `ObjectValue`. Here we can cast it to `DataObject` because `calculateGCD` does not run with a `NULL` argument. We pass `calculation`, which holds the object’s ID and class, to `read` for `a` and `b` and to `change` for `gcd`.

[`findProperty`](../language/Java_integration_API.md#internalaction) resolves `gcd` in the context of the action’s module. The signature in `gcd[Calculation]` distinguishes this property from `gcd[]` in the previous example. With both declarations, the name `gcd` alone is ambiguous.

## Example 4

### Task

We need to implement an action that will generate a sound signal 5 times on the client machine.

### Solution

```lsf
beep INTERNAL 'Beep';
FORM beep 'Signal'
    PROPERTIES() beep
;

NAVIGATOR {
    NEW beep;
}
```

To sound the signal on the desktop client, `Beep` creates a `ClientBeep` instance on the server and passes it to [`requestUserInteraction`](../language/Java_integration_API.md#executioncontext). `ClientBeep` implements the `ClientAction` interface.

#### Beep.java
```java
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

import java.sql.SQLException;

public class Beep extends InternalAction {

    public Beep(ScriptingLogicsModule LM) {
        super(LM);
    }

    @Override
    protected void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        String result = (String) context.requestUserInteraction(new ClientBeep(5));
        System.out.println(result);
    }
}
```

The server waits while the desktop client receives the serialized instance and calls its `dispatch` method. The `times` field holds the value `5` passed to the constructor on the server.

#### ClientBeep.java
```java
import lsfusion.interop.action.ClientAction;
import lsfusion.interop.action.ClientActionDispatcher;

import java.awt.*;
import java.io.IOException;

public class ClientBeep implements ClientAction {
    
    int times;

    public ClientBeep(int times) {
        this.times = times;
    }

    @Override
    public Object dispatch(ClientActionDispatcher dispatcher) throws IOException {
        for (int i = 0; i < times; i++) {
            try {
                Thread.sleep(1000);
                Toolkit.getDefaultToolkit().beep();
            } catch (InterruptedException ignored) {
            }
        }
        return "succeed";
    }
}
```
The object returned by the `dispatch` method is returned to the server as the result of executing the `requestUserInteraction` method. In this example, the message `succeed` will be displayed on the server's standard console. Thus, results of code execution on the client can be read on the server.

Since java code cannot be executed directly in the browser, this action will only work with a desktop client.

## Example 5

### Task

We need to implement an action that will listen to a specific port and call the appropriate action when a new message is received.

:::info
The canonical pattern for a long-lived server component is a bean registered in Spring and hooked into the platform lifecycle; see [custom Spring bean (`EventServer`)](../language/Custom_Spring_bean_EventServer.md). The solution below creates a `MonitorServer` from inside an `InternalAction` without Spring registration — a working but less canonical alternative.
:::

### Solution

```lsf
MODULE MessageListener;

REQUIRE SystemEvents;

CLASS Message;
text 'Text' = DATA STRING (Message);
receivedMessage (STRING str) {
    NEW m = Message {
        text(m) <- str;
    }
    APPLY;
}

listenPort INTERNAL 'ListenPort' (STRING, INTEGER);
onStarted() + {
    listenPort('localhost', 9999);
}
```

To implement the task we will use the [Apache Mina](https://mina.apache.org/) library. It should be added to the _classpath_ of the server.

#### ListenPort.java
```java
import lsfusion.server.base.controller.manager.MonitorServer;
import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.value.DataObject;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.LogicsInstance;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.action.session.DataSession;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.classes.data.StringClass;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;
import org.apache.mina.core.service.IoAcceptor;
import org.apache.mina.core.service.IoHandlerAdapter;
import org.apache.mina.core.session.IoSession;
import org.apache.mina.filter.codec.ProtocolCodecFilter;
import org.apache.mina.filter.codec.textline.TextLineCodecFactory;
import org.apache.mina.filter.logging.LoggingFilter;
import org.apache.mina.transport.socket.nio.NioSocketAcceptor;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.Charset;
import java.sql.SQLException;

public class ListenPort extends InternalAction {

    public ListenPort(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    ListenPortServer server;

    @Override
    protected void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        String host = (String) ((DataObject) getParamValue(0, context)).getValue();
        Integer port = (Integer) ((DataObject) getParamValue(1, context)).getValue();

        server = new ListenPortServer(context.getLogicsInstance(), host, port);
    }

    private class ListenPortServer extends MonitorServer {

        LogicsInstance logicsInstance;

        public ListenPortServer(LogicsInstance logicsInstance, String host, Integer port) {
            this.logicsInstance = logicsInstance;

            try {
                IoAcceptor acceptor = new NioSocketAcceptor();

                acceptor.getFilterChain().addLast( "logger", new LoggingFilter() );
                acceptor.getFilterChain().addLast( "codec", new ProtocolCodecFilter( new TextLineCodecFactory( Charset.forName( "UTF-8" ))));

                acceptor.setHandler(new ListenPortHandler());

                acceptor.bind(new InetSocketAddress(host, port));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

        @Override
        public String getEventName() {
            return "listenPort";
        }

        @Override
        public LogicsInstance getLogicsInstance() {
            return logicsInstance;
        }

        private class ListenPortHandler extends IoHandlerAdapter {

            @Override
            public void messageReceived(IoSession session, Object message) throws Exception {
                String str = message.toString();
                // monitor context is set up and torn down inside the callback:
                // MINA may dispatch messageReceived on any IoProcessor-pool thread,
                // so before/after must be in the same callback block.
                try {
                    ThreadLocalContext.aspectBeforeMonitorHTTP(ListenPortServer.this);
                    try (DataSession dataSession = ListenPortServer.this.createSession()) {
                        LM.findAction("receivedMessage[STRING]").execute(dataSession, getStack(), new DataObject(str, StringClass.instance));
                    }
                } finally {
                    ThreadLocalContext.aspectAfterMonitorHTTP(ListenPortServer.this);
                }
            }
        }
    }
}
```

The `listenPort` action creates an object of the `ListenPortServer` class, which starts listening to the specified port using `NioSocketAcceptor`, and processes messages through the `ListenPortHandler` handler.
Since `TextLineCodecFactory` is used as a codec, the handler receives all messages as a string.
For each such message it calls the `receivedMessage` action, passing the received string as a parameter.
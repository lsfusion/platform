package lsfusion.server.base.controller.remote;

import lsfusion.base.col.MapFact;
import lsfusion.base.col.SetFact;
import lsfusion.base.col.interfaces.immutable.ImOrderMap;
import lsfusion.base.col.interfaces.immutable.ImSet;
import lsfusion.interop.action.ClientAction;
import lsfusion.interop.action.ServerResponse;
import lsfusion.interop.base.exception.RemoteMessageException;
import lsfusion.server.base.controller.context.Context;
import lsfusion.server.base.controller.thread.EventThreadInfo;
import lsfusion.server.base.controller.thread.SyncType;
import lsfusion.server.base.controller.thread.ThreadInfo;
import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.logics.LogicsInstanceContext;
import lsfusion.server.data.QueryEnvironment;
import lsfusion.server.language.EvalScriptingLogicsModule;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.logics.LogicsInstance;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.action.controller.stack.ExecutionStack;
import lsfusion.server.logics.action.controller.stack.TopExecutionStack;
import lsfusion.server.logics.form.interactive.action.input.InputContext;
import lsfusion.server.logics.form.interactive.action.input.InputValueList;
import lsfusion.server.logics.form.interactive.controller.remote.serialization.ConnectionContext;
import lsfusion.server.logics.form.interactive.instance.FormEnvironment;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.interactive.property.Async;
import lsfusion.server.logics.form.interactive.property.AsyncMode;
import lsfusion.server.logics.form.interactive.property.PropertyAsync;
import lsfusion.server.logics.property.Property;
import lsfusion.server.logics.property.implement.PropertyInterfaceImplement;
import lsfusion.server.logics.property.oraction.ActionOrProperty;
import lsfusion.server.logics.property.oraction.PropertyInterface;
import lsfusion.server.physics.admin.Settings;
import lsfusion.server.physics.admin.authentication.security.policy.SecurityPolicy;
import lsfusion.server.physics.exec.db.controller.manager.DBManager;
import org.junit.Test;

import java.lang.reflect.Proxy;
import java.rmi.RemoteException;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

// Tests the shared RemoteRequestObject.executeAsyncValues, Async.serialize(ConnectionContext, ...), and
// FormInstance.getInputAsyncValues used by both RemoteForm and RemoteNavigator.
public class RemoteAsyncValuesTest {

    private static final ConnectionContext CONTEXT = new ConnectionContext(true, false, false, false);

    private static final byte[] CANCELED = Async.serialize(CONTEXT, new Async[] {Async.CANCELED});

    static class TestRemote extends RemoteRequestObject {
        InputContext<?> inputContext;
        int lockCount;
        int unlockCount;
        DBManager dbManager = new DBManager();

        TestRemote() throws RemoteException {
            super(-1, new TopExecutionStack("test"), "test", SyncType.NOSYNC);
        }

        byte[] lookup(String value, int index, AsyncValuesCall call) throws RemoteException {
            return executeAsyncValues(-1, 0, value, index, call);
        }

        @Override protected Context createContext() {
            LogicsInstance logics = new LogicsInstance() {
                @Override public DBManager getDbManager() { return dbManager; }
            };
            logics.setSettings(new Settings());
            return new LogicsInstanceContext(logics) {
                @Override public InputContext lockInputContext() { lockCount++; return inputContext; }
                @Override public void unlockInputContext() { unlockCount++; }
            };
        }
        @Override protected ServerResponse prepareResponse(long requestIndex, List<ClientAction> pendingActions, ExecutionStack stack, boolean forceLocalEvents, boolean paused) { return null; }
        @Override protected BusinessLogics getControllerBL() { return null; }
        @Override protected EvalScriptingLogicsModule getCustomizeLM() { return null; }
        @Override protected SecurityPolicy getSecurityPolicy() { return null; }
        @Override protected void controllerGate(boolean apiAnnotation) {}
        @Override protected ClientAction runControllerRequest(ExecutionStack stack, ControllerBody body) { return null; }
        @Override public Set<Thread> getAllContextThreads() { return Collections.emptySet(); }
        @Override public Object getProfiledObject() { return "test"; }
    }

    @Test
    public void executeAsyncValuesSequencesSerializesAndHandlesCancel() throws Exception {
        TestRemote remote = new TestRemote();
        AtomicInteger calls = new AtomicInteger();

        byte[] first = remote.lookup("al", 0, (value, optimistic, optimisticRun) -> {
            calls.incrementAndGet();
            assertEquals("al", value);
            assertTrue(optimistic);
            assertTrue(optimisticRun.get());
            return new Async[] { new Async("<b>al</b>pha", "alpha", null), new Async("<b>al</b>to", "alto", null) };
        });
        assertEquals(1, calls.get());
        assertArrayEquals(Async.serialize(CONTEXT, new Async[] {new Async("<b>al</b>pha", "alpha", null), new Async("<b>al</b>to", "alto", null)}), first);

        // value == null cancels without running the query
        byte[] canceled = remote.lookup(null, 1, (value, optimistic, optimisticRun) -> {
            calls.incrementAndGet();
            return new Async[0];
        });
        assertEquals(1, calls.get());
        assertArrayEquals(CANCELED, canceled);

        // stale index (< asyncLastIndex) cancels without running the query
        byte[] stale = remote.lookup("al", 0, (value, optimistic, optimisticRun) -> {
            calls.incrementAndGet();
            return new Async[0];
        });
        assertEquals(1, calls.get());
        assertArrayEquals(CANCELED, stale);

        // RemoteMessageException propagates
        try {
            remote.lookup("bad", 2, (value, optimistic, optimisticRun) -> {
                throw new RemoteMessageException("refused");
            });
            fail("RemoteMessageException must propagate");
        } catch (RemoteMessageException e) {
            assertEquals("refused", e.getMessage());
        }

        // other Throwables (e.g. interrupted query) yield CANCELED and clear the thread's interrupted flag
        byte[] failed = remote.lookup("err", 3, (value, optimistic, optimisticRun) -> {
            Thread.currentThread().interrupt();
            throw new RuntimeException("interrupted");
        });
        assertFalse(Thread.currentThread().isInterrupted());
        assertArrayEquals(CANCELED, failed);
    }

    // a lookup that has replaced another interrupts its thread, once: a third one that came while the second had not come
    // to read its list interrupted that thread again, whatever it was doing by then
    @Test
    public void anOvertakenLookupIsInterruptedOnce() throws Exception {
        TestRemote remote = new TestRemote();
        CountDownLatch firstReads = new CountDownLatch(1), firstOver = new CountDownLatch(1), secondWaits = new CountDownLatch(1), thirdOver = new CountDownLatch(1);
        ExecutorService threads = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> first = threads.submit(() -> {
                assertArrayEquals(CANCELED, remote.lookup("a", 0, (value, optimistic, optimisticRun) -> {
                    assertTrue(optimisticRun.get());
                    firstReads.countDown();
                    return readUntil(new CountDownLatch(1));
                }));
                firstOver.countDown();
                return thirdOver.await(30, TimeUnit.SECONDS) && !Thread.currentThread().isInterrupted(); // what the thread does next, broken off by an interrupt
            });
            assertTrue(firstReads.await(30, TimeUnit.SECONDS));

            Future<byte[]> second = threads.submit(() -> asRmi(remote, () -> remote.lookup("ab", 1, (value, optimistic, optimisticRun) -> {
                secondWaits.countDown();
                readUntil(thirdOver);
                assertFalse(optimisticRun.get());
                return new Async[] {Async.CANCELED};
            })));
            assertTrue(secondWaits.await(30, TimeUnit.SECONDS));

            assertTrue(firstOver.await(30, TimeUnit.SECONDS));
            assertArrayEquals(CANCELED, asRmi(remote, () -> remote.lookup(null, 2, (value, optimistic, optimisticRun) -> new Async[0])));
            thirdOver.countDown();

            assertTrue(first.get(30, TimeUnit.SECONDS));
            assertArrayEquals(CANCELED, second.get(30, TimeUnit.SECONDS));
        } finally {
            threads.shutdownNow();
        }
    }

    // ... a list being read, till the latch is let go or, as a query is, broken off by an interrupt
    private static Async[] readUntil(CountDownLatch over) {
        try {
            assertTrue(over.await(30, TimeUnit.SECONDS));
            return new Async[0];
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
    }

    // ... and a request made as rmi makes it: what interrupts another reads the settings
    private static byte[] asRmi(TestRemote remote, Callable<byte[]> request) throws Exception {
        ThreadInfo info = EventThreadInfo.RMI(remote);
        ThreadLocalContext.AspectState prev = ThreadLocalContext.aspectBeforeRmi(remote, false, info);
        try {
            return request.call();
        } finally {
            ThreadLocalContext.aspectAfterRmi(prev, false, info);
        }
    }

    @Test
    public void getInputAsyncValuesReadsTheWaitingInputAndHandlesMissingOne() throws Exception {
        TestRemote remote = new TestRemote();
        ThreadInfo info = EventThreadInfo.RMI(remote);
        ThreadLocalContext.AspectState prev = ThreadLocalContext.aspectBeforeRmi(remote, false, info);
        try {
            // No waiting INPUT -> CANCELED
            byte[] noInput = remote.lookup("a", 0, (value, optimistic, optimisticRun) ->
                    FormInstance.getInputAsyncValues(value, 10, optimisticRun, null, null));
            assertArrayEquals(CANCELED, noInput);
            assertEquals(1, remote.lockCount);
            assertEquals(1, remote.unlockCount);

            AtomicBoolean lockedWhenReadingEnv = new AtomicBoolean();
            QueryEnvironment inputQueryEnv = (QueryEnvironment) Proxy.newProxyInstance(QueryEnvironment.class.getClassLoader(), new Class<?>[] {QueryEnvironment.class}, (proxy, method, args) -> null); // only told apart
            ExecutionContext<PropertyInterface> context = new ExecutionContext<PropertyInterface>(MapFact.EMPTY(), null, new TopExecutionStack("input")) {
                @Override
                public QueryEnvironment getQueryEnv() {
                    lockedWhenReadingEnv.set(remote.lockCount > remote.unlockCount);
                    return inputQueryEnv;
                }
            };
            InputValueList<PropertyInterface> list = new InputValueList<PropertyInterface>(MapFact.EMPTY()) {
                @Override public ImSet<Property> getChangeProps() { return SetFact.EMPTY(); }
                @Override public ActionOrProperty<?> getCacheKey() { return null; }
                @Override protected ImOrderMap<PropertyInterfaceImplement<PropertyInterface>, Boolean> getCacheOrders() { return MapFact.EMPTYORDER(); }
            };
            remote.inputContext = new InputContext<>(list, false, context, true);

            AtomicReference<QueryEnvironment> seenEnv = new AtomicReference<>();
            AtomicReference<FormEnvironment> seenFormEnv = new AtomicReference<>();
            AtomicReference<AsyncMode> seenMode = new AtomicReference<>();
            AtomicBoolean unlockedBeforeQuery = new AtomicBoolean();
            remote.dbManager = new DBManager() {
                @Override
                public <P extends PropertyInterface> PropertyAsync<P>[] getAsyncValues(InputValueList<P> l, QueryEnvironment env, ExecutionStack stack, FormEnvironment formEnv, String value, int neededCount, AsyncMode mode) {
                    assertSame(list, l);
                    assertEquals("be", value);
                    assertEquals(15, neededCount);
                    seenEnv.set(env);
                    seenFormEnv.set(formEnv);
                    seenMode.set(mode);
                    unlockedBeforeQuery.set(remote.unlockCount == remote.lockCount);
                    return new PropertyAsync[] { new PropertyAsync<>("<b>be</b>ta", "beta", null) };
                }
            };

            // Navigator caller: reads inputContext's QueryEnvironment under the lock, unlocks before DB query, formEnv=null
            byte[] navResult = remote.lookup("be", 1, (value, optimistic, optimisticRun) ->
                    FormInstance.getInputAsyncValues(value, 15, optimisticRun, null, null));
            assertArrayEquals(Async.serialize(CONTEXT, new Async[] {new Async("<b>be</b>ta", "beta", null)}), navResult);
            assertTrue(lockedWhenReadingEnv.get());
            assertSame(inputQueryEnv, seenEnv.get());
            assertNull(seenFormEnv.get());
            assertEquals(AsyncMode.OBJECTVALUES, seenMode.get());
            assertTrue(unlockedBeforeQuery.get());
            assertEquals(2, remote.lockCount);
            assertEquals(2, remote.unlockCount);
        } finally {
            ThreadLocalContext.aspectAfterRmi(prev, false, info);
        }
    }
}

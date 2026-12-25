package lsfusion.server.base.controller.remote;

import lsfusion.interop.action.ClientAction;
import lsfusion.interop.action.ServerResponse;
import lsfusion.server.base.controller.remote.ui.RemotePausableInvocation;
import lsfusion.server.base.controller.thread.EventThreadInfo;
import lsfusion.server.base.controller.thread.ThreadInfo;
import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.logics.action.controller.stack.ExecutionStack;
import org.junit.Test;

import java.rmi.RemoteException;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

// Tests what a RemoteRequestObject whose requests are not synchronized, as RemoteNavigator is, keeps for a retry of a
// request while another one waits for the client.
public class RemoteRequestsTest {

    private static class TestNavigator extends RemoteAsyncValuesTest.TestRemote {
        TestNavigator() throws RemoteException {
            createPausablesExecutor();
        }

        ServerResponse request(long requestIndex, long lastReceivedRequestIndex, Runnable run) throws RemoteException {
            return processPausableRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> run.run());
        }

        @Override public boolean isLocal() { return false; } // a client's, though not exported here
        @Override protected boolean synchronizeRequests() { return false; }
        @Override protected ServerResponse prepareResponse(long requestIndex, List<ClientAction> pendingActions, ExecutionStack stack, boolean forceLocalEvents, boolean paused) {
            return new ServerResponse(requestIndex, new ClientAction[0], paused);
        }
    }

    // a request that waited goes on after later ones are received, and keeps its answer for a retry: it says that only the
    // requests before it are received. That was taken for all that is, and a later one that came once more, delayed on its
    // way, ran again
    @Test
    public void aRequestThatWaitedKeepsItsAnswerAndLetsNoReceivedOneRunAgain() throws Exception {
        TestNavigator navigator = new TestNavigator();
        ThreadInfo info = EventThreadInfo.RMI(navigator);
        ThreadLocalContext.AspectState prev = ThreadLocalContext.aspectBeforeRmi(navigator, false, info);
        try {
            AtomicInteger runs = new AtomicInteger();
            assertNotNull(navigator.request(0, -1, runs::incrementAndGet));
            assertTrue(navigator.request(1, 0, () -> RemotePausableInvocation.runUserInteraction(invocation -> invocation.pauseForUserInteraction(null))).resumeInvocation);
            for (int i = 2; i <= 4; i++)
                assertNotNull(navigator.request(i, i - 1, runs::incrementAndGet));

            ServerResponse answer = navigator.continueServerInvocation(1, 0, 0, null);
            assertFalse(answer.resumeInvocation);
            assertSame(answer, navigator.continueServerInvocation(1, 0, 0, null));

            assertNull(navigator.request(2, 1, runs::incrementAndGet));
            assertEquals(4, runs.get());

            assertNotNull(navigator.request(5, 4, runs::incrementAndGet));
            assertNull(navigator.request(1, 4, runs::incrementAndGet)); // received, so no more kept
            assertEquals(5, runs.get());
        } finally {
            ThreadLocalContext.aspectAfterRmi(prev, false, info);
        }
    }
}

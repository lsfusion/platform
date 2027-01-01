package lsfusion.server.logics.navigator.controller.manager;

import lsfusion.base.ReflectionUtils;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;

// A notification that found no client waits for one to open, for ten minutes: the client it is for runs it once, an
// expired one is dropped and not run, whoever it is for. The navigators are null, as the checks here do not look at them
public class NavigatorsManagerTest {

    private final NavigatorsManager manager = new NavigatorsManager();
    private final List<String> run = new ArrayList<>();
    private String opened; // whose client opens

    @Test
    public void waitingNotificationIsRunOnceByItsClient() {
        pend("first");
        pend("second");
        open("first");
        open("second");
        open("first");
        assertEquals(Arrays.asList("first", "second"), run);
    }

    @Test
    public void expiredNotificationIsDropped() {
        pend("first");
        pend("second");
        for (Object notification : pending())
            ReflectionUtils.setPrivateFieldValue(notification.getClass(), notification, "started", System.currentTimeMillis() - 11 * 60 * 1000);
        open("first");
        assertEquals(Collections.emptyList(), run);
        assertEquals(Collections.emptyList(), pending());
    }

    private void pend(String client) {
        manager.pushNotification(navigator -> client.equals(opened) ? 1L : 0L, navigator -> run.add(client), true);
    }

    private void open(String client) {
        opened = client;
        manager.navigatorInitialized(null);
    }

    private List<?> pending() {
        return (List<?>) ReflectionUtils.getPrivateFieldValue(NavigatorsManager.class, manager, "pendingNotifications");
    }
}

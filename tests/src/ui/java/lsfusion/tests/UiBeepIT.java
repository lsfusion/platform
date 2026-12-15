package lsfusion.tests;

import org.junit.Test;

import static org.junit.Assert.assertTrue;

// a beep the client plays (UiBeep.lsf): one that is not async is waited for until its sound ends, an async one is not.
// Every beep was played without waiting, async or not
public class UiBeepIT extends UiTest {

    @Test
    public void aBeepIsWaitedForUntilItsSoundEndsUnlessAsync() {
        long waited = millisToMessage("UiBeep.uiBeepWait");
        assertTrue("a beep of two seconds was waited for " + waited + " ms", waited >= 2000);

        long async = millisToMessage("UiBeep.uiBeepAsync");
        assertTrue("an async beep of two seconds was waited for " + async + " ms", async < 2000);
    }

    // from the click on the action to the message it shows after the beep
    private long millisToMessage(String action) {
        long start = System.nanoTime();
        open("UiBeep.uiBeep", page.locator("[lsfusion-container='System.toolbar'] [lsfusion-container='" + action + "']"));
        dialog("uiBeep: ended").waitFor();
        long millis = (System.nanoTime() - start) / 1000000;
        closeDialog("uiBeep: ended");
        return millis;
    }
}

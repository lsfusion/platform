package lsfusion.client.controller.dispatch;

import lsfusion.base.file.RawFileData;
import lsfusion.client.controller.remote.RmiQueue;
import lsfusion.interop.action.BeepClientAction;
import lsfusion.interop.base.remote.PendingRemoteInterface;
import lsfusion.interop.base.remote.RemoteRequestInterface;
import org.junit.Test;

import javax.sound.sampled.*;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;
import static org.junit.Assume.assumeNoException;

// The server's beep in the desktop client. Skipped where there is no sound device
public class BeepTest {

    private static class Dispatcher extends SwingClientActionDispatcher {
        private final CountDownLatch continued = new CountDownLatch(1);

        Dispatcher() {
            super(null);
        }

        @Override
        public void continueDispatching() {
            continued.countDown();
        }

        protected RmiQueue getRmiQueue() {
            return null;
        }

        protected RemoteRequestInterface getRemoteRequestInterface() {
            return null;
        }

        protected PendingRemoteInterface getRemote() {
            return null;
        }
    }

    // silence of so many frames, 8000 a second
    private static RawFileData sound(int frames) throws Exception {
        try {
            AudioSystem.getClip().close();
        } catch (LineUnavailableException | IllegalArgumentException e) {
            assumeNoException(e);
        }

        AudioFormat format = new AudioFormat(8000, 8, 1, false, false);
        byte[] silence = new byte[frames];
        Arrays.fill(silence, (byte) 0x80);
        ByteArrayOutputStream wav = new ByteArrayOutputStream();
        AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(silence), format, silence.length), AudioFileFormat.Type.WAVE, wav);
        return new RawFileData(wav);
    }

    // a beep that is not async holds the dispatching of the server's actions until its sound ends, an async one does not
    // (#2061): every beep went on at once
    @Test
    public void aBeepThatIsNotAsyncHoldsTheDispatchingUntilItsSoundEnds() throws Exception {
        RawFileData sound = sound(4000);
        Dispatcher dispatcher = new Dispatcher();

        long start = System.nanoTime();
        dispatcher.execute(new BeepClientAction(sound, false));
        assertTrue("the dispatching is held", dispatcher.isDispatchingPaused());
        assertTrue("the dispatching goes on within 5 s", dispatcher.continued.await(5, TimeUnit.SECONDS));
        long millis = (System.nanoTime() - start) / 1000000;
        assertTrue("a beep of 0.5 s held the dispatching for " + millis + " ms", millis >= 500);
    }

    @Test
    public void anAsyncBeepDoesNotHoldTheDispatching() throws Exception {
        Dispatcher dispatcher = new Dispatcher();
        dispatcher.execute(new BeepClientAction(sound(4000), true));
        assertFalse(dispatcher.isDispatchingPaused());
    }

    // a clip with no frames never stops
    @Test
    public void aBeepOfNoSoundDoesNotHoldTheDispatching() throws Exception {
        Dispatcher dispatcher = new Dispatcher();
        dispatcher.execute(new BeepClientAction(sound(0), false));
        assertTrue("the dispatching goes on within 5 s", dispatcher.continued.await(5, TimeUnit.SECONDS));
    }

    private static int openLines() {
        int lines = 0;
        for (Mixer.Info info : AudioSystem.getMixerInfo())
            lines += AudioSystem.getMixer(info).getSourceLines().length;
        return lines;
    }

    // waits up to 5 s for the open audio lines to be so many at most
    private static int awaitLines(int lines) throws InterruptedException {
        long end = System.currentTimeMillis() + 5000;
        while (openLines() > lines && System.currentTimeMillis() < end)
            Thread.sleep(100);
        return openLines();
    }

    // a beep frees the audio line of its sound once the sound ends: each one used to keep its line open, until the client
    // closed
    @Test
    public void aBeepClosesItsLineWhenItsSoundEnds() throws Exception {
        RawFileData sound = sound(1600);
        int linesBefore = awaitLines(0); // the sounds of the tests before played out
        new Dispatcher().execute(new BeepClientAction(sound, true));
        assertEquals("open audio lines 5 s after a beep of 0.2 s", linesBefore, awaitLines(linesBefore));
    }
}

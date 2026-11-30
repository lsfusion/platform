package lsfusion.tests;

import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.http.HttpResponse;

/** The values of LAZY NOWAIT properties the server keeps, on the server of DefaultApiIT : it flushes them as it starts,
 *  then an hour later (flushAsyncValuesCaches=3600), not every second, so a test sees them before a flush it does not
 *  make itself. */
public class LazyNoWaitIT {

    @BeforeClass
    public static void startServer() throws Exception {
        DefaultApiIT.start();
    }

    // a change back to the value the cache has from before a change applied is made before the flush, see LazyFlush.lfChangeBack
    @Test
    public void aChangeBackBeforeTheFlushIsMade() throws Exception {
        HttpResponse<String> response = TestServer.post(DefaultApiIT.httpPort, "/exec?action=LazyFlush.lfChangeBack", "", "text/plain");
        Assert.assertEquals(response.body(), 200, response.statusCode());
    }
}

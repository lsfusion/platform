package lsfusion.tests;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.http.HttpResponse;

/** The mails EMAIL sends, on the server of DefaultApiIT, by an account of their own and to a mail server of the test's
 *  own. */
public class EmailIT {

    private static MailServer mails;

    @BeforeClass
    public static void startServer() throws Exception {
        mails = new MailServer();
        DefaultApiIT.start();
        call("emlMailBy&p=" + mails.port());
    }

    @AfterClass
    public static void stopMails() throws Exception {
        if (mails != null)
            mails.close();
    }

    // a request gives the session only the parts of it the action uses, and EMAIL did not name what it reads itself : it
    // had no recipient, and the mail was not sent
    @Test
    public void aMailSeesTheRequest() throws Exception {
        call("emlToOfRequest&to=request@example.com&subject=asked");
        Assert.assertTrue(mails.take("request@example.com").startsWith("asked\n"));
    }

    // so does NEWSESSION NESTED LOCAL, with the local properties : every expression of EMAIL is a local's here
    @Test
    public void aMailSeesTheLocalsOfTheOuterSession() throws Exception {
        call("emlLocals");
        String mail = mails.take("locals@example.com");
        Assert.assertTrue(mail, mail.startsWith("local subject\n") && mail.contains("local body"));
        Assert.assertTrue(mail, mail.contains("[localName.json") && mail.contains("local file"));
        Assert.assertTrue(mail, mail.contains("[localListName.json") && mail.contains("local list"));
    }

    // an event that sends a mail runs after the one that changes what the mail reads, wherever each is declared
    @Test
    public void anEventMailsWhatAnotherEventWrites() throws Exception {
        call("emlOrder&p=ordered");
        mails.take("ordered@example.com");
    }

    private static void call(String action) throws Exception {
        HttpResponse<String> response = TestServer.post(DefaultApiIT.httpPort, "/exec?action=HttpEmail." + action, "", "text/plain");
        Assert.assertEquals(action + ": " + response.body(), 200, response.statusCode());
    }
}

package lsfusion.tests;

import lsfusion.base.BaseUtils;
import lsfusion.interop.action.ClientAction;
import lsfusion.interop.action.ControllerResultClientAction;
import lsfusion.interop.action.RequestUserInputClientAction;
import lsfusion.interop.action.ServerResponse;
import lsfusion.interop.connection.AuthenticationToken;
import lsfusion.interop.form.property.cell.UserInputResult;
import lsfusion.interop.navigator.remote.RemoteNavigatorInterface;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;

/** RemoteNavigator.getAsyncValues for an INPUT ... LIST waiting on the navigator, on the server of DefaultApiIT:
 *  both the global DBManager path (using the input context's query environment, with no form) for committed options
 *  and the local-session path for uncommitted changes, plus cancel/stale-index/no-input CANCELED handling. */
public class NavigatorAsyncValuesIT {

    @BeforeClass
    public static void startServer() throws Exception {
        DefaultApiIT.start();
    }

    @Test
    public void navigatorGetAsyncValuesSuggestsForWaitingInput() throws Exception {
        String tag = "nav" + System.nanoTime();
        HttpResponse<String> tokenResponse = TestServer.post(DefaultApiIT.httpPort, "/exec?action=HttpRoleSettings.hrsInterpreterUser&p=" + tag, "", "text/plain");
        Assert.assertEquals(tokenResponse.body(), 200, tokenResponse.statusCode());
        String token = tokenResponse.body();
        RemoteNavigatorInterface navigator = TestServer.navigator(DefaultApiIT.rmiPort, new AuthenticationToken(token));

        String alpha = tag + " alpha";
        String beta = tag + " beta";
        String local = tag + " local";

        try {
            // Seed committed options in a separate session before the strict object INPUT waits
            String committedScript =
                    "NEWSESSION { " +
                    "  NEW o = UiNavigatorInput.UiNavigatorInputOption { UiNavigatorInput.uiNavigatorInputOptionName(o) <- '" + alpha + "'; } " +
                    "  NEW o = UiNavigatorInput.UiNavigatorInputOption { UiNavigatorInput.uiNavigatorInputOptionName(o) <- '" + beta + "'; } " +
                    "  APPLY; " +
                    "} " +
                    "LOCAL res = STRING[100] (); " +
                    "INPUT o = UiNavigatorInput.UiNavigatorInputOption LIST UiNavigatorInput.uiNavigatorInputOptionName(o) DO " +
                    "  res() <- UiNavigatorInput.uiNavigatorInputOptionName(o); " +
                    "ELSE res() <- 'cancelled'; " +
                    "RETURN res();";

            ServerResponse paused = navigator.eval(0, -1, committedScript, true, new Object[0], null);
            Assert.assertTrue(paused.resumeInvocation);
            RequestUserInputClientAction inputAction = (RequestUserInputClientAction) paused.actions[paused.actions.length - 1];
            Assert.assertNotNull(inputAction.inputList);

            Assert.assertEquals(List.of(alpha), readRawStrings(navigator.getAsyncValues(tag + " alp", 0)));
            Assert.assertEquals(List.of("CANCELED"), readRawStrings(navigator.getAsyncValues(null, 1)));
            Assert.assertEquals(List.of("CANCELED"), readRawStrings(navigator.getAsyncValues(tag + " alp", 0))); // stale index
            Assert.assertEquals(List.of(beta), readRawStrings(navigator.getAsyncValues(tag + " bet", 2)));

            ServerResponse done = navigator.continueServerInvocation(paused.requestIndex, -1, 0, UserInputResult.singleValue(beta));
            Assert.assertFalse(done.resumeInvocation);
            Assert.assertEquals(beta, readControllerStringResult(done));

            // No waiting INPUT anymore -> CANCELED
            Assert.assertEquals(List.of("CANCELED"), readRawStrings(navigator.getAsyncValues(tag, 3)));

            // Uncommitted session change before INPUT -> local-session branch sees it
            String localScript =
                    "NEW o = UiNavigatorInput.UiNavigatorInputOption { UiNavigatorInput.uiNavigatorInputOptionName(o) <- '" + local + "'; } " +
                    "LOCAL res = STRING[100] (); " +
                    "INPUT s = STRING[100] LIST UiNavigatorInput.uiNavigatorInputOptionName(UiNavigatorInput.UiNavigatorInputOption o) DO " +
                    "  res() <- s; " +
                    "ELSE res() <- 'cancelled'; " +
                    "RETURN res();";

            ServerResponse localPaused = navigator.eval(1, 0, localScript, true, new Object[0], null);
            Assert.assertTrue(localPaused.resumeInvocation);
            Assert.assertEquals(List.of(local), readRawStrings(navigator.getAsyncValues(tag + " loc", 4)));

            ServerResponse localDone = navigator.continueServerInvocation(localPaused.requestIndex, 0, 0, UserInputResult.canceled);
            Assert.assertFalse(localDone.resumeInvocation);
            Assert.assertEquals("cancelled", readControllerStringResult(localDone));
        } finally {
            navigator.close();
        }
    }

    private static List<String> readRawStrings(byte[] bytes) throws IOException {
        Assert.assertNotNull(bytes);
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
        int count = in.readInt();
        List<String> result = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            BaseUtils.deserializeObject(in); // displayString
            result.add((String) BaseUtils.deserializeObject(in)); // rawString
            Assert.assertEquals(0, in.readByte()); // key is null for INPUT
        }
        return result;
    }

    private static String readControllerStringResult(ServerResponse response) throws IOException {
        for (ClientAction action : response.actions)
            if (action instanceof ControllerResultClientAction)
                return (String) BaseUtils.deserializeObject(((ControllerResultClientAction) action).values[0]);
        Assert.fail("no ControllerResultClientAction in response");
        return null;
    }
}

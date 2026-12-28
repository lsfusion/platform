package lsfusion.http.controller;

import org.junit.Test;

import javax.servlet.RequestDispatcher;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.PrintWriter;
import java.io.StringWriter;

import static lsfusion.http.Fakes.fake;
import static org.junit.Assert.assertEquals;

// what a request that failed with an unhandled exception is answered with; that the container gives it to the servlet
// is checked by UiLoginPagesIT
public class ErrorServletTest {

    @Test
    public void exceptionAnsweredWithItsMessageAlone() throws Exception {
        assertEquals("text/plain; charset=UTF-8 java.lang.IllegalStateException no <b>server</b>",
                answer(new RuntimeException(new IllegalStateException("no <b>server</b>")), false));
    }

    @Test
    public void addressItselfIsNotFound() throws Exception {
        assertEquals("404", answer(null, false));
    }

    @Test
    public void nothingAddedToAnAnswerThatHasBegun() throws Exception {
        assertEquals("", answer(new IllegalStateException(), true));
    }

    private static String answer(Throwable exception, boolean committed) throws Exception {
        StringWriter answer = new StringWriter();
        HttpServletRequest request = fake(HttpServletRequest.class, (method, args) ->
                method.equals("getAttribute") && args[0].equals(RequestDispatcher.ERROR_EXCEPTION) ? exception : null);
        HttpServletResponse response = fake(HttpServletResponse.class, (method, args) -> {
            switch (method) {
                case "sendError": answer.write(args[0].toString()); return null;
                case "setContentType": answer.write(args[0] + " "); return null;
                case "getWriter": return new PrintWriter(answer, true);
                case "isCommitted": return committed;
                default: return null;
            }
        });
        new ErrorServlet().service(request, response);
        return answer.toString();
    }
}

package lsfusion.http.controller;

import lsfusion.base.ExceptionUtils;
import lsfusion.interop.session.ExternalUtils;
import org.apache.log4j.Logger;

import javax.servlet.RequestDispatcher;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

// the error page of web.xml: answers a request that failed with an exception nothing in the web client handled, with
// the message alone; the stacks, which the container's own page has, are logged
public class ErrorServlet extends HttpServlet {

    private final static Logger logger = Logger.getLogger(ErrorServlet.class);

    @Override
    protected void service(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Throwable exception = (Throwable) request.getAttribute(RequestDispatcher.ERROR_EXCEPTION);
        if (exception == null) { // the address itself is requested
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        logger.error("Unhandled error of " + request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI) + ": ", exception); // Jetty logs some errors without the stack
        if (response.isCommitted()) // Tomcat includes the page into an answer that has begun
            return;
        response.setContentType(ExternalUtils.getStringContentType(ExternalUtils.javaCharset).toString());
        response.getWriter().print(ExceptionUtils.copyMessage(exception));
    }
}

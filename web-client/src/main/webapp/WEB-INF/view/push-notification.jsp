<%@ page import="lsfusion.base.ServerMessages" %>
<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<html>
<head>
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta http-equiv="Content-Type" content="text/html; charset=UTF-8"/>
    <title>${fn:escapeXml(title)}</title>
    <link rel="shortcut icon" href="${fn:escapeXml(logicsIcon)}"/>
    <link rel="stylesheet" media="only screen and (min-device-width: 601px)" href="static/noauth/css/login.css"/>
    <link rel="stylesheet" media="only screen and (max-device-width: 600px)" href="static/noauth/css/mobile_login.css"/>

    <%-- with no id there is no action to pass to an open tab - the server has given it to the tab itself -, the page only shows its text --%>
    <c:if test="${not empty id}">
    <script>
        function init() {
            try {
                navigator.serviceWorker.addEventListener("message", (event) => {
                    if (event.data === 'close') {
                        window.close();
                        document.getElementById("push-notification").style.display = 'block'
                    }
                });
                navigator.serviceWorker.register('service-worker.js');
                navigator.serviceWorker.ready.then((registration) => {
                    registration.active.postMessage({
                        type: 'pushNotification',
                        actionId: ${id},
                        push: {
                            query: ${query}
                        }
                    });
                });
            } catch (error) {
                console.warn(error)
            }
        }
    </script>
    </c:if>
</head>
<body id="push-notification" <c:if test="${not empty id}">onload="init();" style="display: none"</c:if>>
    <div class="main">
        <div class="header">
            <img id="logo" class="logo" src="${fn:escapeXml(logicsLogo)}" alt="LSFusion">
            <div class="title">
                <%= ServerMessages.getString(request, "push.notification.title") %>
            </div>
        </div>
        <div class="content">
            <div class="tab-already-opened"> <%= ServerMessages.getString(request, "push.notification.tab.already.opened") %> </div>
            <div class="tab-already-opened can-close-tab"> <%= ServerMessages.getString(request, "push.notification.can.close.tab") %> </div>
        </div>
        <div class="footer"></div>
    </div>
</body>
</html>

<%@ page import="lsfusion.base.ServerMessages" %>
<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<html>
<head>
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta http-equiv="Content-Type" content="text/html; charset=UTF-8"/>
    <title>${fn:escapeXml(title)}</title>
    <link rel="shortcut icon" href="${fn:escapeXml(logicsIcon)}"/>
    <link rel="stylesheet" media="only screen and (min-device-width: 601px)" href="static/noauth/css/login.css"/>
    <link rel="stylesheet" media="only screen and (max-device-width: 600px)" href="static/noauth/css/mobile_login.css"/>

    <script>
        let timeToReconnect = 5;
        let interval;

        function init() {
            invertIntervalState();
        }

        function invertIntervalState() {
            let button = document.getElementById("timerAction");
            if (interval == null) {
                button.innerHTML = <%= ServerMessages.getScriptString(request, "app.server.unavailable.timer.stop") %>;
                interval = setInterval(() => {
                    if (timeToReconnect > 0) {
                        timeToReconnect = timeToReconnect - 1;
                    } else {
                        timeToReconnect = 5;
                        window.location.href = ${redirectURL};
                        clear();
                    }

                    document.getElementById("reconnectTime").innerHTML = timeToReconnect;
                }, 1000);
            } else {
                button.innerHTML = <%= ServerMessages.getScriptString(request, "app.server.unavailable.timer.start") %>;
                clear();
            }
        }

        function clear() {
            clearInterval(interval);
            interval = null;
        }
    </script>
</head>
<body onload="init()">
    <div class="main">
        <div class="header">
            <img id="logo" class="logo" src="${fn:escapeXml(logicsLogo)}" alt="LSFusion">
            <div class="title">
                <%= ServerMessages.getString(request, "app.server.unavailable") %>
            </div>
        </div>
        <div class="content">
            <div class="appNotAvailable"> ${fn:escapeXml(errorMessage)} </div>
            <div class="appNotAvailable appNotAvailableReconnect"><%= ServerMessages.getString(request, "app.server.unavailable.reconnect.after") %> <span id="reconnectTime">5</span> <%= ServerMessages.getString(request, "app.server.unavailable.reconnect.after.seconds") %> <button id="startStopButton" onclick="invertIntervalState()"><span id="timerAction"><%= ServerMessages.getString(request, "app.server.unavailable.timer.stop") %></span> <%= ServerMessages.getString(request, "app.server.unavailable.timer") %></button></div>
        </div>
        <div class="footer">
            <a class="main-page-link link" href="${fn:escapeXml(loginPage)}"><%= ServerMessages.getString(request, "login.page") %></a>
            <div class="client-version">
                ${fn:escapeXml(apiVersion)}
            </div>
        </div>
    </div>
</body>
</html>

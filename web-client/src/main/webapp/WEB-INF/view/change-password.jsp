<%@ page import="lsfusion.base.ServerMessages" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page isELIgnored="false" %>
<%@ taglib prefix="lsf" uri="writeResources" %>

<!DOCTYPE html>
<html>
    <head>
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8"/>
        <title>${fn:escapeXml(title)}</title>
        <lsf:writeResources resources="${resourcesBeforeSystem}"/>
        <link rel="shortcut icon" href="${fn:escapeXml(logicsIcon)}"/>
        <link rel="stylesheet" media="only screen and (min-device-width: 601px)" href="static/noauth/css/login.css"/>
        <link rel="stylesheet" media="only screen and (max-device-width: 600px)" href="static/noauth/css/mobile_login.css"/>
        <lsf:writeResources resources="${resourcesAfterSystem}"/>
        <script>
            const check = function () {
                if (document.getElementById('newPassword').value !==
                    document.getElementById('repeatPassword').value) {
                    document.getElementById('message').style.color = 'red';
                    document.getElementById('message').innerHTML = <%= ServerMessages.getScriptString(request, "password.not.match") %>;
                    document.getElementById('submit').disabled = true;
                } else {
                    document.getElementById('submit').disabled = false;
                    document.getElementById('message').innerHTML = '';
                }
            };
        </script>
    </head>
    <body onload="document.setNewPassword.newPassword.focus();">
        <div class="main">
            <div class="header">
                <img id="logo" class="logo" src="${fn:escapeXml(logicsLogo)}" alt="LSFusion">
                <div class="title">
                    <%= ServerMessages.getString(request, "password.new") %>
                </div>
            </div>
            <div class="content">

                <%
                    String query = request.getQueryString();
                    pageContext.setAttribute("queryString", query == null || query.isEmpty() ? "" : ("?" + query));
                %>

                <form id="new-password-form"
                      name="setNewPassword"
                      action="change-password${fn:escapeXml(queryString)}"
                      method="POST">
                    <fieldset>
                        <div class="label-and-field">
                            <label for="newPassword"><%= ServerMessages.getString(request, "password") %></label>
                            <input type="password" id="newPassword" name="newPassword" class="round full-width-box"
                                   required onkeyup='check();'/>
                        </div>
                        <div class="label-and-field">
                            <label for="repeatPassword"><%= ServerMessages.getString(request, "password.repeat") %></label>
                            <input type="password" id="repeatPassword" name="repeatPassword" class="round full-width-box"
                                   required onkeyup='check();'/>
                            <span id='message'></span>
                        </div>
                        <input name="submit" type="submit" class="action-button round blue" id="submit" disabled
                               value="<%= ServerMessages.getString(request, "password.new.confirm") %>"/>
                    </fieldset>
                </form>
                <c:if test="${not empty SPRING_SECURITY_LAST_EXCEPTION}">
                    <div class="error-block round">
                            ${fn:escapeXml(SPRING_SECURITY_LAST_EXCEPTION)}
                    </div>
                    <c:remove var="SPRING_SECURITY_LAST_EXCEPTION" scope="session"/>
                </c:if>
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
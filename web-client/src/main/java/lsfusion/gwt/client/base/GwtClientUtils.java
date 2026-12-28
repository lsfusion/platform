package lsfusion.gwt.client.base;

import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.core.client.*;
import com.google.gwt.dom.client.*;
import com.google.gwt.event.dom.client.DomEvent;
import com.google.gwt.i18n.client.Dictionary;
import com.google.gwt.i18n.client.LocaleInfo;
import com.google.gwt.user.client.DOM;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.ui.RootPanel;
import com.google.gwt.user.client.ui.SimplePanel;
import com.google.gwt.user.client.ui.UIObject;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.ClientMessages;
import lsfusion.gwt.client.base.lambda.EFunction;
import lsfusion.gwt.client.base.size.GSize;
import lsfusion.gwt.client.base.view.DialogBoxHelper;
import lsfusion.gwt.client.base.view.PopupOwner;
import lsfusion.gwt.client.form.filter.user.GCompare;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.view.MainFrame;

import java.util.*;
import java.util.function.*;

import static lsfusion.gwt.client.base.GwtSharedUtils.isRedundantString;
import static lsfusion.gwt.client.base.GwtSharedUtils.replicate;
import static lsfusion.gwt.client.view.MainFrame.*;

public class GwtClientUtils {

    private static native JavaScriptObject createUndefined()/*-{
        return { name : "UNDEFINED" };
    }-*/;
    public static final JavaScriptObject UNDEFINED = createUndefined();
    public static boolean isUndefined(JavaScriptObject object) { // can be wrapped, todo: check
        return object == UNDEFINED;
    }
    // null/undefined test on the RAW JS value: a JS primitive 0 / false / "" carried in a JavaScriptObject reference
    // reads as null under a Java `== null` (GWT collapses falsy primitives), so any raw-JS value/key that may be a
    // primitive must be null-checked through here, never with Java `== null`
    public static native boolean isUndefinedOrNull(JavaScriptObject value) /*-{ return value === undefined || value === null; }-*/;

    private static final ClientMessages messages = ClientMessages.Instance.get();
    public static final com.google.gwt.user.client.Element rootElement = RootPanel.get().getElement();

    public final static String UNBREAKABLE_SPACE = "\u00a0";

    public static void removeLoaderFromHostedPage() {
        RootPanel p = RootPanel.get("loadingWrapper");
        if (p != null) {
            RootPanel.getBodyElement().removeChild(p.getElement());
        }
    }

    public static native boolean isPrefetching()/*-{
        return $doc.prerendering;
    }-*/;

    public static native boolean addPrefetchCompleteListener(Runnable runnable)/*-{
        $doc.addEventListener('prerenderingchange', function () {
            runnable.@java.lang.Runnable::run()();
        }, { once: true });
    }-*/;

    // browsers stop firing unload (Chrome disables it by default), while pagehide is fired whenever the page is closed, reloaded or left
    // persisted is true when the page goes to the back/forward cache and can be shown again
    public static native void addPageHideListener(Consumer<Boolean> listener)/*-{
        $wnd.addEventListener('pagehide', function (event) {
            listener.@java.util.function.Consumer::accept(*)(event.persisted);
        });
    }-*/;

    public static String getPageUrlPreservingParameters(String pageUrl) {
        return getWebAppBaseURL() + pageUrl + Window.Location.getQueryString();
    }

    public static String getLogoutUrl() {
        return getPageUrlPreservingParameters("logout");
    }

    public static void reconnect() {
        MainFrame.disableConfirmDialog = true;
        Window.Location.reload();
    }

    // GWT utility methods
    public native static void init() /*-{
        $wnd.lsfUtils = {
            setFocusElement: function (element, focusElement) {
                return @lsfusion.gwt.client.form.property.cell.view.CellRenderer::setFocusElement(*)(element, focusElement);
            },
            addDropDownPartner: function (element, partner) {
                return @lsfusion.gwt.client.base.GwtClientUtils::addDropDownPartner(*)(element, partner);
            },
            setOnFocusOut: function (element, onFocusOut) {
                return @lsfusion.gwt.client.base.FocusUtils::setOnFocusOutFnc(*)(element, onFocusOut);
            },
            setOnFocusOutWithDropDownPartner: function (element, partner, onFocusOut) {
                return @lsfusion.gwt.client.base.FocusUtils::setOnFocusOutWithDropDownPartner(*)(element, partner, onFocusOut);
            },
            removeOnFocusOut: function (element) {
                return @lsfusion.gwt.client.base.FocusUtils::removeOnFocusOutFnc(*)(element);
            },
            isSuppressOnFocusChange: function (element) {
                return @lsfusion.gwt.client.base.FocusUtils::isSuppressOnFocusChange(*)(element);
            },
            clearFocusElement: function (element) {
                return @lsfusion.gwt.client.form.property.cell.view.CellRenderer::clearFocusElement(*)(element);
            },
            setReadonlyFnc: function (element, readonlyFnc) {
                return @lsfusion.gwt.client.form.property.cell.view.CellRenderer::setReadonlyFnc(*)(element, readonlyFnc);
            },
            clearReadonlyFnc: function (element) {
                return @lsfusion.gwt.client.form.property.cell.view.CellRenderer::clearReadonlyFnc(*)(element);
            },
            removeAllPMB: function (element, controlElement) {
                return @lsfusion.gwt.client.form.property.cell.view.CellRenderer::removeAllPMB(*)(element, controlElement);
            },
            setIsEditing: function (element, controlElement, set) {
                return @lsfusion.gwt.client.form.property.cell.view.CellRenderer::setIsEditing(*)(element, controlElement, set);
            },
            isEditing: function (element, controlElement) {
                return @lsfusion.gwt.client.form.property.cell.view.CellRenderer::isEditing(*)(element, controlElement);
            },
            useBootstrap: function() {
                return @lsfusion.gwt.client.view.MainFrame::useBootstrap;
            },
            isTDorTH: function(element) {
                return @lsfusion.gwt.client.base.GwtClientUtils::isTDorTH(*)(element);
            }
        }

        var isFlutter = $wnd.Flutter !== undefined;
        var isWindowsFlutter = $wnd.chrome !== undefined && $wnd.chrome.webview !== undefined && $wnd.chrome.webview.postMessage !== undefined;
        if(isFlutter || isWindowsFlutter) {
            $wnd.flutterCallback = function (command, data, id) {
                @lsfusion.gwt.client.base.GwtClientUtils::onFlutterCallback(*)(data, id);
            };
        }
    }-*/;

    public static InputElement createInputElement(String type) {
        Element input;
        if(type.equals("textarea")) {
            input = createFocusElement("textarea");
        } else {
            input = createFocusElement("input");
            //change to type="text" to disable validation of entered values at the mobile browser level
            // for example, a separator that does not match the device locale causes errors
            if (mobile && type.equals("number")) {
                input.setAttribute("type", "text");
                input.setAttribute("inputmode", "decimal");
            } else {
                input.setAttribute("type", type);
            }
        }
        return (InputElement) input;
    }

    public static InputElement createImageElement(String type) {
        Element element = Document.get().createElement(type);
        if (type.equals("video")) {
            //show controls
            element.setAttribute("controls", "");
        } else if(type.equals("iframe")) {
            //need for the pdf controls to work
            element.getStyle().setPosition(Style.Position.RELATIVE);
        }
        return (InputElement) element;
    }

    public native static Element createFocusElement(String tag) /*-{
        return $wnd.createFocusElement(tag);
    }-*/;
    public native static Element createFocusElementType(String tag) /*-{
        return $wnd.createFocusElementType(tag);
    }-*/;

    public static void logout() {
        logout(false);
    }

    public static void logout(boolean connectionLost) {
        MainFrame.disableConfirmDialog = true;
        //CloseNavigator should be called before logout, because logout removes authentication
        MainFrame.cleanRemote(() -> Window.open(GwtClientUtils.getLogoutUrl(), "_self", null), connectionLost);
    }

    public static void openFile(String name, boolean autoPrint, Integer autoPrintTimeout) {
        if (name != null) {
            JavaScriptObject window = openWindow(getAppDownloadURL(name));
            // no window came back: the popup was refused - the click that led here is
            // several async hops back - or the host, a webview or a sandboxed frame,
            // gives none at all; either way there is nothing to print or to close
            if (window == null)
                DialogBoxHelper.showMessageBox(messages.error(), messages.cannotOpenFileWindow(), PopupOwner.GLOBAL, null);
            else if (autoPrint)
                print(window, autoPrintTimeout);
        }
    }

    // Both bridges send the same JSON envelope, and a boxed java.lang.Integer is an
    // object here, which JSON.stringify writes out as GWT keeps it ({"a":29101})
    // instead of as a number; its toString is the number itself, so that is what goes
    // into the envelope. Strings and booleans are already what JSON.stringify wants,
    // and go through untouched - and so does an array, an object here as well, whose
    // toString is its elements' and would send [5] as 5 and [] as 0.
    private static native JavaScriptObject convertArguments(Object[] args) /*-{
        var convertedArgs = [];
        for (var i = 0; i < args.length; i++) {
            var arg = args[i];
            if (typeof arg === 'object' && arg !== null && !Array.isArray(arg)
                    && arg.toString && !isNaN(Number(arg.toString())))
                arg = Number(arg.toString());
            convertedArgs.push(arg);
        }
        return convertedArgs;
    }-*/;

    /*--- flutter methods ---*/

    public static native JavaScriptObject getFlutterObject() /*-{
        if ($wnd.chrome !== undefined && $wnd.chrome.webview !== undefined)
            return $wnd.chrome.webview; //windows
        else if ($wnd.Flutter !== undefined)
            return $wnd.Flutter; //android, macos, ios
        return null;
    }-*/;

    public static void onFlutterCallback(JavaScriptObject data, String id) {
        AsyncCallback<JavaScriptObject> callback = flutterCallbacks.remove(id);
        if (callback != null) {
            callback.done(data);
        }
    }

    private static final Map<String, AsyncCallback<JavaScriptObject>> flutterCallbacks = new HashMap<>();

    public interface AsyncCallback<T> {
        void done(T result);
    }

    // a time, but a later one than any given before: two calls in a millisecond would share the callback
    private static long lastFlutterCallbackId;
    public static void executeFlutter(JavaScriptObject flutter, String command, Object[] arguments, AsyncCallback<JavaScriptObject> callback) {
        lastFlutterCallbackId = Math.max(System.currentTimeMillis(), lastFlutterCallbackId + 1);
        String id = String.valueOf(lastFlutterCallbackId);
        flutterCallbacks.put(id, callback);
        executeFlutterNative(flutter, command, arguments, id);
    }

    private static native void executeFlutterNative(JavaScriptObject flutter, String command, Object[] arguments, String id) /*-{
        var convertedArgs = @lsfusion.gwt.client.base.GwtClientUtils::convertArguments([Ljava/lang/Object;)(arguments);
        flutter.postMessage(JSON.stringify({command: command, arguments: convertedArgs, id: id}));
    }-*/;

    public static native String getFullUrl(String url) /*-{
        return window.location.origin + url;
    }-*/;

    /*--- flutter methods end ---*/

    /*--- web-agent methods ---*/
    // Local helper process (see github.com/lsfusion/web-agent) that handles
    // ClientActions which can't run in a plain browser — print, file ops,
    // sockets, COM ports, etc. Same JSON envelope as the flutter bridge
    // ({command, arguments, id}), so handlers in GwtActionDispatcher fall
    // through to it whenever there is no Flutter object on the window.

    public static native void setWebAgentToken(String token) /*-{
        $wnd.lsfWebAgentToken = token || null;
    }-*/;

    // Finds the agent on first use and hands it to the callback, or null when there
    // is none. Deliberately not done at startup: a page served from a public host
    // must be granted the browser's local network permission, and the browser asks
    // the moment the first request is made. Asked on load, that question reaches a
    // person who has just logged in and done nothing — asked when they press Print,
    // it explains itself. The answer is the browser's to keep; ours is the descriptor,
    // and one probe per page load serves every command that follows.
    public static native void withWebAgent(AsyncCallback<JavaScriptObject> callback) /*-{
        if ($wnd.lsfWebAgent) { callback.@lsfusion.gwt.client.base.GwtClientUtils.AsyncCallback::done(Ljava/lang/Object;)($wnd.lsfWebAgent); return; }
        if ($wnd.lsfWebAgentMissing) { callback.@lsfusion.gwt.client.base.GwtClientUtils.AsyncCallback::done(Ljava/lang/Object;)(null); return; }
        // a probe is already on its way (the permission prompt can hold it for a
        // while); everything asked meanwhile waits for that same answer
        if ($wnd.lsfWebAgentWaiting) { $wnd.lsfWebAgentWaiting.push(callback); return; }
        $wnd.lsfWebAgentWaiting = [callback];

        var finish = function(agent) {
            if (agent) $wnd.lsfWebAgent = agent; else $wnd.lsfWebAgentMissing = true;
            var waiting = $wnd.lsfWebAgentWaiting;
            $wnd.lsfWebAgentWaiting = null;
            // every one is told, though one told before throws (a print in a form's final answer throws its failure on):
            // one never told would wait for good. What the first one throws is thrown on once all are told
            var thrown = null;
            for (var i = 0; i < waiting.length; i++)
                try {
                    waiting[i].@lsfusion.gwt.client.base.GwtClientUtils.AsyncCallback::done(Ljava/lang/Object;)(agent);
                } catch (e) {
                    if (thrown === null)
                        thrown = e;
                }
            if (thrown !== null)
                throw thrown;
        };
        // Always the loopback address: the agent runs on the machine the browser
        // runs on, whatever machine the application server is on. Its port is not
        // configurable — a page can only look where it was built to look — so it
        // takes the first of these it can, and they are tried in that same order.
        var ports = [21652, 24652, 27652];
        var probe = function(i) {
            if (i === ports.length) { finish(null); return; }
            var url = 'http://127.0.0.1:' + ports[i];
            try {
                var xhr = new XMLHttpRequest();
                xhr.open('GET', url + '/ping', true);
                // the request hangs while the user reads the permission prompt, so this
                // waits for a person rather than for a server
                xhr.timeout = 120000;
                xhr.onreadystatechange = function() {
                    if (xhr.readyState !== 4) return;
                    var info = null;
                    if (xhr.status === 200) {
                        try { info = JSON.parse(xhr.responseText); } catch (e) {}
                    }
                    // another program may hold the port and answer something of its own
                    if (info && info.name === 'web-agent')
                        finish({ url: url, token: $wnd.lsfWebAgentToken || null, info: info });
                    else
                        probe(i + 1);
                };
                xhr.send();
            } catch (e) {
                probe(i + 1);
            }
        };
        probe(0);
    }-*/;

    public static native void executeAgent(JavaScriptObject agent, String command, Object[] arguments,
                                           AsyncCallback<JavaScriptObject> callback) /*-{
        var xhr = new XMLHttpRequest();
        xhr.open('POST', agent.url + '/execute', true);
        xhr.setRequestHeader('Content-Type', 'application/json');
        if (agent.token) xhr.setRequestHeader('X-WebAgent-Token', agent.token);
        xhr.onreadystatechange = function() {
            if (xhr.readyState !== 4) return;
            var data;
            try {
                data = xhr.responseText ? JSON.parse(xhr.responseText) : {};
            } catch (e) {
                data = { error: 'web-agent: invalid response (HTTP ' + xhr.status + ')' };
            }
            if (xhr.status === 0) {
                // Transport failed — agent likely stopped mid-session. Clearing the
                // descriptor sends the next command looking for it again: it may
                // have been restarted, and if it is really gone the probe costs
                // three refused connections.
                $wnd.lsfWebAgent = null;
                data = { error: 'web-agent: not reachable' };
            } else if (xhr.status >= 400 && data.error === undefined) {
                data = { error: 'web-agent: HTTP ' + xhr.status };
            }
            callback.@lsfusion.gwt.client.base.GwtClientUtils.AsyncCallback::done(Ljava/lang/Object;)(data);
        };
        xhr.send(JSON.stringify({ command: command, arguments: @lsfusion.gwt.client.base.GwtClientUtils::convertArguments([Ljava/lang/Object;)(arguments) }));
    }-*/;

    /*--- web-agent methods end ---*/

    public static native JavaScriptObject openWindow(String url)/*-{
        return $wnd.open(url);
    }-*/;

    //js does not allow to download files. use the solution from https://stackoverflow.com/questions/3916191/download-data-url-file
    public static native void fileDownload(String url)/*-{
        var document = $wnd.document;
        var downloadLink = document.createElement("a");
        downloadLink.setAttribute("download", "");
        downloadLink.href = url;
        document.body.appendChild(downloadLink);
        downloadLink.click();
        document.body.removeChild(downloadLink);
    }-*/;

    public static native void print(JavaScriptObject window, Integer timeout)/*-{
        window.onload = function () {
            window.print();

            //We can not append any script to the PDF window because it is from MIME type "application/pdf" and detect the print events only for HTML-documents
            if (timeout != null)
                setTimeout(function closeWindow() { window.close(); }, timeout);
        }
        window.onafterprint = function () {
            window.close();
        }
    }-*/;

    private static String getURL(String url) {
        return url == null ? null : getWebAppBaseURL() + url;
    }

    // the one that is in gwt(main)/public/static/images
    // FileUtils.STATIC_IMAGE_FOLDER_PATH
    public static String getStaticImageURL(String imagePath) {
        return getURL(imagePath != null ? MainFrame.staticImagesURL + imagePath : null); // myapp/imagepath
//        return imagePath == null ? null : GWT.getModuleBaseURL() + "static/images/" + imagePath; // myapp/main/static/images/myimage/imagepath
    }
    // the on that is in the app server resources
    public static String getAppStaticImageURL(String imagePath) {
        assert imagePath != null;
        if(isImageURL(imagePath))
            return imagePath;
        return getURL(imagePath);
    }

    // should match AppImage.isImageURL
    private static boolean isImageURL(String imagePath) {
        return imagePath != null && (imagePath.regionMatches(true, 0, "http://", 0, 7) || imagePath.regionMatches(true, 0, "https://", 0, 8));
    }

    public static String getAppStaticWebURL(String filePath) {
        return getURL(filePath);
    }
    // FileUtils.APP_DOWNLOAD_FOLDER_PATH
    public static String getAppDownloadURL(String url) {
        assert url != null;
        return getURL(url);
    }

    // FileUtils.APP_UPLOAD_FOLDER_PATH
    public static String getUploadURL(String fileName) {
        return getURL("uploadFile" + (fileName != null ? "?sid=" + fileName : ""));
    }

    public static final String LSF_CLASSES_ATTRIBUTE = "lsf_classes_attribute";

    public static void setThemeImage(String imagePath, Consumer<String> modifier) {
        assert imagePath != null;
        modifier.accept(getThemeImage(imagePath));
    }

    public static String getThemeImage(String imagePath) {
        return getStaticImageURL(!colorTheme.isDefault() ? colorTheme.getImagePath(imagePath) : imagePath);
    }

    public static Map<String, String> getPageParameters() {
        Map<String, String> params = new HashMap<>();
        try {
            Dictionary dict = Dictionary.getDictionary("parameters");
            if (dict != null) {
                for (String param : dict.keySet()) {
                    params.put(param, dict.get(param));
                }
                return params;
            }
        } catch (Exception ignored) {
        }

        try {
            Map<String, List<String>> paramMap = Window.Location.getParameterMap();
            for (String param : paramMap.keySet()) {
                params.put(param, paramMap.get(param).isEmpty() ? null : paramMap.get(param).get(0));
            }
        } catch (Exception ignored) {
        }

        return params;
    }

    public static void addClassNames(UIObject element, String... classNames) {
        for(String className : classNames) {
            addClassName(element, className);
        }
    }

    public static void addClassName(UIObject element, String className) {
        addClassName(element, className, null, -1);
    }

    public static void addClassName(UIObject element, String className, String backwardCompatibilityClassName, double backwardCompatibilityLevel) {
        addClassName(element.getElement(), className, backwardCompatibilityClassName, backwardCompatibilityLevel);
    }

    public static void addClassNames(Element element, String... classNames) {
        for(String className : classNames) {
            addClassName(element, className);
        }
    }

    public static void addClassName(Element element, String className) {
        addClassName(element, className, null, -1);
    }

    public static void addClassName(Element element, String className, String backwardCompatibilityClassName, double backwardLevel) {
        addClassNameNative(element, className);

        if(backwardCompatibilityClassName != null && MainFrame.cssBackwardCompatibilityLevel > 0.0 && backwardLevel >= MainFrame.cssBackwardCompatibilityLevel) {
            addClassNameNative(element, backwardCompatibilityClassName);
        }
    }

    private static native void addClassNameNative(Element element, String className)/*-{
        element.classList.add(className);
    }-*/;

    public static void removeClassName(UIObject element, String className) {
        removeClassName(element, className, null, -1);
    }

    public static void removeClassName(UIObject element, String className, String backwardCompatibilityClassName, double backwardLevel) {
        removeClassName(element.getElement(), className, backwardCompatibilityClassName, backwardLevel);
    }

    public static void removeClassName(Element element, String className) {
        removeClassName(element, className, null, -1);
    }

    public static void removeClassName(Element element, String className, String backwardCompatibilityClassName, double backwardLevel) {
        removeClassNameNative(element, className);

        if(backwardCompatibilityClassName != null && MainFrame.cssBackwardCompatibilityLevel != -1 && backwardLevel >= MainFrame.cssBackwardCompatibilityLevel) {
            removeClassNameNative(element, backwardCompatibilityClassName);
        }
    }

    private static native void removeClassNameNative(Element element, String className)/*-{
        element.classList.remove(className);
    }-*/;

    public static String removeClassName(String classNames, String removeClassName, Result<Boolean> removed) {
        removed.set(false);

        String result = classNames;
        if(classNames != null && classNames.contains(removeClassName)) { // optimization
            String[] aClassNames = classNames.split(" ");
            result = "";
            for(int i = 0; i <aClassNames.length ;i++) {
                String className = aClassNames[i];
                if(className.equals(removeClassName))
                    removed.set(true);
                else
                    result += (i != 0 ? " " : "") + className;
            }
        }
        return result;
    }

    public static boolean hasClassNamePrefix(String classNames, String classNamePrefix) {
        if(classNames != null && classNames.contains(classNamePrefix)) { // optimization
            String[] aClassNames = classNames.split(" ");
            for(int i = 0; i <aClassNames.length ;i++) {
                String className = aClassNames[i];
                if(className.startsWith(classNamePrefix))
                    return true;
            }
        }
        return false;
    }

    public static String getPageParameter(String parameterName) {
        return getPageParameters().get(parameterName);
    }

    public static int getIntPageParameter(String parameterName) {
        return getIntPageParameter(parameterName, -1);
    }

    public static int getIntPageParameter(String parameterName, int defaultValue) {
        try {
            return Integer.parseInt(getPageParameters().get(parameterName));
        } catch (Exception e) {
            return defaultValue;
        }
    }

    /**
     * Возвращает значение аргумента на странице, которое можно настроить на сервере.
     * Делается через определение статического javascript объекта на странице с предопределённым именем: pageSetup
     */
    public static String getPageSetupArgument(String argumentName) {
        Dictionary setupDict = Dictionary.getDictionary("pageSetup");
        try {
            return setupDict != null ? setupDict.get(argumentName) : null;
        } catch (MissingResourceException e) {
            //если аргумент не найден, то возвращаем null
            return null;
        }
    }

    public static void setAttemptCount(int attemptCount) {
        RootPanel p = RootPanel.get("loadingMsg");
        if (p != null) {
            p.getElement().setInnerHTML(attemptCount == 1 ? messages.rmiConnectionLostMessage(attemptCount) : messages.rmiConnectionLostMessageUnavailable(attemptCount));
        }
    }

    public static String getWebAppBaseURL() {
        String webAppRoot = getPageSetupArgument("webAppRoot");
        return webAppRoot != null ? webAppRoot : GWT.getHostPageBaseURL();
    }

    public static String getLogicsName() {
        String logicsName = getPageSetupArgument("logicsName");
        return logicsName != null ? logicsName : "default";
    }

    public static void stopPropagation(NativeEvent event) {
        stopPropagation(event, false, false);
    }

    public static void stopPropagation(NativeEvent event, boolean propagateToNative, boolean propagateToUpper) {
        if(!propagateToUpper)
            event.stopPropagation();
        if(!propagateToNative)
            event.preventDefault();
    }

    public static void stopPropagation(DomEvent event) {
        event.stopPropagation();
        event.preventDefault();
    }

    public static void removeAllChildren(Element parent) {
        parent.setInnerText("");
    }

    public static final native TableSectionElement createTBody(TableElement element) /*-{
        return element.createTBody();
    }-*/;

    public static boolean isString(JavaScriptObject object, String string) {
        return object != null && object.toString().equals(string);
    }

    public static Widget createVerticalStrut(int size) {
        SimplePanel strut = new SimplePanel();
        strut.setHeight(size + "px");
        return strut;
    }

    public static Widget createVerticalStretchSeparator() {
        SimplePanel separator = new SimplePanel();
        addClassName(separator, "vertical-stretch-separator", "verticalStretchSeparator", v5);
        return separator;
    }

    public static Widget createHorizontalSeparator() {
        SimplePanel separator = new SimplePanel();
        addClassName(separator, "horizontal-separator", "horizontalSeparator", v5);
        return separator;
    }

    public static String createTooltipHorizontalSeparator() {
        return createHorizontalSeparator().toString();
    }

    public static String getUserAgent() {
        return Window.Navigator.getUserAgent().toLowerCase();
    }

    // true when the page is driven by a browser automation tool (Playwright / Selenium / WebDriver, incl. headless)
    // navigator.webdriver covers WebDriver-based drivers and Chrome launched with --enable-automation, but plain
    // headless Chrome driven over raw CDP leaves it false while still reporting a "HeadlessChrome" user agent, so
    // we also match that - otherwise headless auto-screenshots wouldn't get the artifact suppression in RecentlyEventClassHandler / TooltipManager
    public static native boolean isAutomated() /*-{
        var nav = $wnd.navigator;
        return !!(nav && (nav.webdriver || (nav.userAgent && nav.userAgent.indexOf("HeadlessChrome") !== -1)));
    }-*/;

    // whether the page currently has transient user activation (a recent trusted click or key, ~5 s in browsers),
    // which browsers require for HTMLInputElement.click() on <input type="file"> to open the chooser instead of
    // silently doing nothing
    public static native boolean hasUserActivation() /*-{
        var nav = $wnd.navigator;
        return !!(nav && nav.userActivation && nav.userActivation.isActive);
    }-*/;

    public static boolean isIEUserAgent() {
        String userAgent = getUserAgent();
        // надо бы как-то покрасивее определять браузер
        return userAgent.contains("msie") ||
                (userAgent.contains("rv:11.0") && !userAgent.contains("firefox")) ||
                userAgent.contains("edge");
    }

    public static boolean isFirefoxUserAgent() {
        String userAgent = getUserAgent();
        return userAgent.contains("firefox");
    }

    public static boolean isChromeUserAgent() {
        String userAgent = getUserAgent();
        //chrome, opera, edge contains "chrome"; opera contains "opr" edge contains "edg"
        return userAgent.contains("chrome") && !userAgent.contains("opr") && !userAgent.contains("edg");
    }

    public static boolean isSafariUserAgent() {
        String userAgent = getUserAgent();
        return userAgent.contains("safari") && !userAgent.contains("chrome") && !userAgent.contains("chromium")
                && !userAgent.contains("crios") && !userAgent.contains("opr") && !userAgent.contains("edg");
    }

    public static boolean isShowing(Widget widget) {
        if (widget == null) {
            return false;
        }
        return isShowing(widget.getElement());
    }
    // whether it is on the page and nothing hides it: neither the platform, which hides with display none, nor a React
    // view, whose <Platform> hides the host it places a view of the platform's in with the `hidden` attribute, while
    // the entry of what it holds says `hidden` (usePlatform) - the platform does not hide what a React view places
    public static boolean isShowing(Element el) {
        if (el == null) {
            return false;
        }
        while (el != null && el != rootElement) {
            if (!UIObject.isVisible(el) || el.hasAttribute("hidden")) {
                return false;
            }

            el = el.getParentElement();
        }

        return el == rootElement;
    }

    public static void setupEdgeCenteredParent(Element child, boolean horz, boolean start) {
        Element parentElement = child.getParentElement();
        setupFillParentElement(parentElement);

        Style childStyle = child.getStyle();
        childStyle.setPosition(Style.Position.ABSOLUTE);
        if(horz) {
            if(start)
                childStyle.setLeft(0, Style.Unit.PX);
            else
                childStyle.setRight(0, Style.Unit.PX);

            childStyle.setTop(50, Style.Unit.PCT);
            childStyle.setProperty("transform", "translateY(-50%)");
        } else {
            if(start)
                childStyle.setTop(0, Style.Unit.PX);
            else
                childStyle.setBottom(0, Style.Unit.PX);

            childStyle.setLeft(50, Style.Unit.PCT);
            childStyle.setProperty("transform", "translateX(-50%)");
        }
    }

    public static void setupEdgeStretchParent(Element child, boolean horz, boolean start) {
        Element parentElement = child.getParentElement();
        setupFillParentElement(parentElement);

        Style childStyle = child.getStyle();
        childStyle.setPosition(Style.Position.ABSOLUTE);
        if(horz) {
            if(start)
                childStyle.setLeft(0, Style.Unit.PX);
            else
                childStyle.setRight(0, Style.Unit.PX);

            childStyle.setTop(0, Style.Unit.PX);
            childStyle.setBottom(0, Style.Unit.PX);
        } else {
            if(start)
                childStyle.setTop(0, Style.Unit.PX);
            else
                childStyle.setBottom(0, Style.Unit.PX);

            childStyle.setLeft(0, Style.Unit.PX);
            childStyle.setRight(0, Style.Unit.PX);
        }
    }

    // using absolute positioning, but because in that case it is positioned relative to first not static element, will have to set position to relative (if it's static)
    public static void setupFillParent(Element child) {
        setupFillParentElement(child.getParentElement());
        addClassName(child, "fill-parent-absolute");
    }

    private static void setupFillParentElement(Element parentElement) {
        String parentPosition = parentElement.getStyle().getPosition();
        if (parentPosition == null || parentPosition.isEmpty() || parentPosition.equals(Style.Position.STATIC.getCssName()))
            addClassName(parentElement, "fill-parent-position");
    }

    public static void clearFillParent(Element child) {
        clearFillParentElement(child.getParentElement());
        removeClassName(child, "fill-parent-absolute");
    }

    public static void clearFillParentElement(Element parentElement) {
        String parentPosition = parentElement.getStyle().getPosition();
        if (parentPosition != null && parentPosition.equals(Style.Position.RELATIVE.getCssName()))
            removeClassName(parentElement, "fill-parent-position");
    }

    public static void setupFlexParentElement(Element parentElement) {
        assert !GwtClientUtils.isTDorTH(parentElement);
        addClassName(parentElement, "fill-parent-flex-cont");
    }

    public static void clearFlexParentElement(Element parentElement) {
        assert !GwtClientUtils.isTDorTH(parentElement);
        removeClassName(parentElement, "fill-parent-flex-cont");
    }

    public static void setupFlexParent(Element element) {
        setupFlexParentElement(element.getParentElement());

        addClassName(element, "fill-parent-flex");
    }

    public static void setupPercentParent(Element element) {
        addClassName(element, "fill-parent-perc");
//        element.getStyle().setWidth(100, Style.Unit.PCT);
//        element.getStyle().setHeight(100, Style.Unit.PCT);
////        addXClassName(inputElement, "box-sized", "boxSized");
//        element.getStyle().setProperty("boxSizing", "border-box");
    }

    public static void clearPercentParent(Element element) {
        removeClassName(element, "fill-parent-perc");
//        element.getStyle().clearWidth();
//        element.getStyle().clearHeight();
//        element.getStyle().clearProperty("boxSizing");
    }

    public static void renderValueOverflow(Element element, String overflowHorz, String overflowVert) {
        if (overflowHorz != null) {
            switch (overflowHorz) {
                case "auto":
                    addClassName(element, "prop-value-overflow-horz-auto");
                    break;
                case "clip":
                    addClassName(element, "prop-value-overflow-horz-clip");
                    break;
                case "visible":
                    addClassName(element, "prop-value-overflow-horz-visible");
                    break;
            }
        }

        if (overflowVert != null) {
            switch (overflowVert) {
                case "auto":
                    addClassName(element, "prop-value-overflow-vert-auto");
                    break;
                case "clip":
                    addClassName(element, "prop-value-overflow-vert-clip");
                    break;
                case "visible":
                    addClassName(element, "prop-value-overflow-vert-visible");
                    break;
            }
        }
    }

    public static void clearValueOverflow(Element element, String overflowHorz, String overflowVert) {
        if (overflowHorz != null) {
            switch (overflowHorz) {
                case "auto":
                    GwtClientUtils.removeClassName(element, "prop-value-overflow-horz-auto");
                    break;
                case "clip":
                    GwtClientUtils.removeClassName(element, "prop-value-overflow-horz-clip");
                    break;
                case "visible":
                    GwtClientUtils.removeClassName(element, "prop-value-overflow-horz-visible");
                    break;
            }
        }

        if (overflowVert != null) {
            switch (overflowVert) {
                case "auto":
                    GwtClientUtils.removeClassName(element, "prop-value-overflow-vert-auto");
                    break;
                case "clip":
                    GwtClientUtils.removeClassName(element, "prop-value-overflow-vert-clip");
                    break;
                case "visible":
                    GwtClientUtils.removeClassName(element, "prop-value-overflow-vert-visible");
                    break;
            }
        }
    }

    public static void renderValueShrinkHorz(Element element, boolean shrinkHorz, boolean shrinkVert) {
        if (shrinkHorz) {
            addClassName(element, "prop-value-shrink-horz");
        }
        if (shrinkVert) {
            addClassName(element, "prop-value-shrink-vert");
        }
    }

    public static void clearValueShrinkHorz(Element element, boolean shrinkHorz, boolean shrinkVert) {
        if (shrinkHorz) {
            GwtClientUtils.removeClassName(element, "prop-value-shrink-horz");
        }
        if (shrinkVert) {
            GwtClientUtils.removeClassName(element, "prop-value-shrink-vert");
        }
    }

    public static void setupOverflowHorz(Element element, String overflowHorz) {
        if(overflowHorz != null) {
            switch (overflowHorz) { //visible is default value
                case "auto":
                    addClassName(element, "comp-shrink-horz-auto");
                    break;
                case "clip":
                    addClassName(element, "comp-shrink-horz-clip");
                    break;
            }
        }
    }

    public static void setupOverflowVert(Element element, String overflowVert) {
        if(overflowVert != null) {
            switch (overflowVert) { //visible is default value
                case "auto":
                    addClassName(element, "comp-shrink-vert-auto");
                    break;
                case "clip":
                    addClassName(element, "comp-shrink-vert-clip");
                    break;
            }
        }
    }


    /*--- tippy methods ---*/

    public static JavaScriptObject showTippyPopup(Widget widget, Widget popupWidget) {
        return showTippyPopup(new PopupOwner(widget), popupWidget);
    }

    public static JavaScriptObject showTippyPopup(PopupOwner popupOwner, Widget popupWidget) {
        return showTippyPopup(popupOwner, popupWidget, null);
    }

    // the widget goes into the root panel for its GWT half - attach, its event listener, sizing - and tippy then moves
    // its ELEMENT into the popper it keeps under the body, so the two trees disagree from that moment on and only the
    // popup itself knows the widget is still logically there. It is remembered on the popup for exactly that: a popup
    // built from a widget is one-shot (every place that opens one builds a new widget), so when it goes the widget has
    // to go with it, or the root panel keeps it - and with it whatever its handlers hold - for the life of the page
    public static JavaScriptObject showTippyPopup(PopupOwner popupOwner, Widget popupWidget, Runnable onHideAction) {
        RootPanel.get().add(popupWidget);
        JavaScriptObject tippy = showTippyPopup(popupOwner, popupWidget.getElement(), onHideAction);
        setOwnedWidget(tippy, popupWidget);
        return tippy;
    }

    private static native void setOwnedWidget(JavaScriptObject tippy, Widget widget)/*-{
        tippy.__lsfOwnedWidget = widget;
    }-*/;
    private static native void setOwnedHandler(JavaScriptObject tippy, HandlerRegistration handler)/*-{
        tippy.__lsfOwnedHandler = handler;
    }-*/;
    private static native HandlerRegistration getOwnedHandler(JavaScriptObject tippy)/*-{
        return tippy.__lsfOwnedHandler || null;
    }-*/;
    private static native Widget getOwnedWidget(JavaScriptObject tippy)/*-{
        return tippy.__lsfOwnedWidget || null;
    }-*/;
    private static native boolean isTippyDestroyed(JavaScriptObject tippy)/*-{
        return !tippy || !tippy.state || !!tippy.state.isDestroyed;
    }-*/;

    // takes the widget back out of the root panel and then destroys the popup, in that order: removing a widget takes
    // its element out of whatever DOM parent it actually has, which while the popup lives is the popper's content -
    // and after the popup is destroyed is nothing at all. Idempotent: a popup is destroyed by whoever gets there
    // first, an explicit close or the hide that follows a click away
    public static void destroyTippyPopup(JavaScriptObject popup) {
        // what the popup owns is released FIRST and unconditionally - whoever destroyed the popup, the widget and the
        // handler are still ours to take back, and returning early on an already destroyed popup would leave them
        Widget ownedWidget = getOwnedWidget(popup);
        if (ownedWidget != null) {
            setOwnedWidget(popup, null);
            if (ownedWidget.getParent() == RootPanel.get())
                RootPanel.get().remove(ownedWidget);
        }
        HandlerRegistration ownedHandler = getOwnedHandler(popup);
        if (ownedHandler != null) {
            setOwnedHandler(popup, null);
            ownedHandler.removeHandler();
        }

        if (!isTippyDestroyed(popup))
            destroyTippy(popup);
    }

    public static JavaScriptObject showTippyPopup(PopupOwner popupOwner, Element popupElement, Runnable onHideAction) {
        return showTippyPopup(popupOwner, popupElement, onHideAction, null);
    }

    public static JavaScriptObject showTippyPopup(PopupOwner popupOwner, Element popupElement, Runnable onHideAction, Supplier<Element> referenceElementSupplier) {
        JavaScriptObject tippy = initTippyPopup(popupOwner, popupElement, "manual", onHideAction, null, referenceElementSupplier);
        showTippy(tippy);
        return tippy;
    }

    public static JavaScriptObject initTippyPopup(PopupOwner popupOwner, Element popupElement, String trigger, Runnable onHideAction, Runnable onShowAction, Supplier<Element> referenceElementSupplier) {
        JavaScriptObject tippy = initTippy(popupOwner, 0, trigger, onHideAction, onShowAction, referenceElementSupplier);
        updateTippyContent(tippy, popupElement);
        return tippy;
    }

    // the partner with other inner lsf components ("recursive" partner)
    public static void addPopupPartner(PopupOwner owner, Element popup) {
        addClassName(popup, "popup-partner");
        FocusUtils.addFocusPartner(owner.element, popup);
    }
    //  the "deadend" partner
    // focus problems are handled by edit mechanism or custom elements themselves
    public static void addDropDownPartner(Element owner, Element dropdown) {
        addClassName(dropdown, "dropdown-partner");
        FocusUtils.addFocusPartner(owner, dropdown);
    }

    // Make a <body>-portaled popup follow its anchor. capture=true because scroll doesn't bubble: a nested overflow
    // container's scroll is only seen capturing. onScroll re-glues (translate); onResize re-runs full placement.
    // runs after the next paint: two animation frames, so whatever React commits in reaction to what was just done -
    // its refs, its effects - is over by then
    public static native void afterNextPaint(Runnable action) /*-{
        $wnd.requestAnimationFrame(function () {
            $wnd.requestAnimationFrame(function () {
                action.@java.lang.Runnable::run()();
            });
        });
    }-*/;

    // Scrolls inside the popup itself are ignored. rAF-coalesced. Returns the fns so they can be detached.
    public static native JavaScriptObject addScrollFollowListener(Element popup, Runnable onScroll, Runnable onResize) /*-{
        var scrollPending = false, resizePending = false;
        var scrollFn = function (e) {
            if (e && e.target && e.target.nodeType && popup.contains(e.target)) return;
            if (scrollPending) return;
            scrollPending = true;
            $wnd.requestAnimationFrame(function () {
                scrollPending = false;
                onScroll.@java.lang.Runnable::run()();
            });
        };
        var resizeFn = function () {
            if (resizePending) return;
            resizePending = true;
            $wnd.requestAnimationFrame(function () {
                resizePending = false;
                onResize.@java.lang.Runnable::run()();
            });
        };
        $wnd.addEventListener('scroll', scrollFn, true);
        $wnd.addEventListener('resize', resizeFn, true);
        $wnd.addEventListener('orientationchange', resizeFn, true);
        return { scrollFn: scrollFn, resizeFn: resizeFn };
    }-*/;

    public static native void removeScrollFollowListener(JavaScriptObject handle) /*-{
        $wnd.removeEventListener('scroll', handle.scrollFn, true);
        $wnd.removeEventListener('resize', handle.resizeFn, true);
        $wnd.removeEventListener('orientationchange', handle.resizeFn, true);
    }-*/;

    // The field's form pane (lsFusion GFormLayout, class 'form-shrink-padded-container'): the box that vertically
    // bounds/clips a <body>-portaled popup so it hides behind the form's tab bar(s) — its edges sit at the chrome
    // whether or not the form scrolls. A class lookup, not an overflow walk: the real scroll container varies (an
    // inner grid / caption-panel scroller, or none for a short form), so walking overflow picks the wrong box.
    // null if the field isn't in a form (toolbar/login) -> popup falls back to window bounds.
    public static native Element getFormViewport(Element element) /*-{
        var el = element.parentElement;
        while (el && el !== $doc.body && el !== $doc.documentElement) {
            if (el.classList && el.classList.contains('form-shrink-padded-container')) {
                return el;
            }
            el = el.parentElement;
        }
        return null;
    }-*/;
    public static void removePopupPartner(PopupOwner owner, Element popup, boolean blurred) {
        if(!blurred)
            FocusUtils.focusInOut(owner.element, FocusUtils.Reason.RESTOREFOCUS);
    }

    public static JavaScriptObject initTippy(PopupOwner popupOwner, int delay, String trigger, Runnable onHideAction, Runnable onShowAction, Supplier<Element> referenceElementSupplier) {
        assert popupOwner.element != null;
        JavaScriptObject tippy = initTippy(popupOwner.element, delay, trigger,
        (instance) -> {
            removePopupPartner(popupOwner, getPopup(instance), blurredTippy);
            if(onHideAction != null && !silentTippy)
                onHideAction.run();
            // hiding IS the end for a popup built from a widget, whichever way it was hidden - a menu item, or the
            // click away that only hides. Nothing shows that widget again, so it and the popup are let go here;
            // deferred, because destroying a popup from inside its own hide is not something tippy expects
            if(getOwnedWidget(instance) != null)
                Scheduler.get().scheduleDeferred(() -> destroyTippyPopup(instance));
        },
        (instance) -> {
            addPopupPartner(popupOwner, getPopup(instance));
            if(onShowAction != null && !silentTippy)
                onShowAction.run();
        }, referenceElementSupplier);
        Widget ownerWidget = popupOwner.widget;
        if(ownerWidget != null) {
            // taken back when the popup is destroyed, and that is the whole point: the owner outlives the popup - a
            // grid cell, a toolbar button - so a handler left on it holds this popup, and through it everything the
            // popup draws, for as long as the owner lives. One popup opened per click then piles up one per click
            setOwnedHandler(tippy, ownerWidget.addAttachHandler(attachEvent -> {
                if(!attachEvent.isAttached()) {
                    Scheduler.get().scheduleDeferred(() -> {
                        // hidden, with a show waiting for its delay dropped, but not destroyed: an owner taken off the
                        // page may come back - a tab SHOWIF hides and shows again puts back the same widgets -, and a
                        // popup its owner opens, a popup container's button, a tooltip, has to open there again. A popup
                        // that ends as it hides, one built from a widget, ends all the same; any other is let go by
                        // whoever made it, or with its owner
                        if (!ownerWidget.isAttached()){
                            clearTippyDelay(tippy);
                            hideTippy(tippy, true, false);
                        }
                    });
                }
            }));
        }
        return tippy;
    }

    public static void hideAndDestroyTippyPopup(JavaScriptObject popup) {
        hideAndDestroyTippyPopup(popup, false);
    }
    private static boolean silentTippy;
    private static boolean blurredTippy;
    public static void hideTippy(JavaScriptObject popup, boolean silent, boolean blurred) {
        boolean prevSilentTippy = silentTippy;
        boolean prevBlurredTippy = blurredTippy;
        silentTippy = silent;
        blurredTippy = blurred;
        try {
            hideTippy(popup);
        } finally {
            silentTippy = prevSilentTippy;
            blurredTippy = prevBlurredTippy;
        }
    };
    // ... and shown, silently as well: with no show action run
    public static void showTippy(JavaScriptObject popup, boolean silent) {
        boolean prevSilentTippy = silentTippy;
        silentTippy = silent;
        try {
            showTippy(popup);
        } finally {
            silentTippy = prevSilentTippy;
        }
    }

    public static native void enableTippy(JavaScriptObject tippy)/*-{
        tippy.enable();
    }-*/;

    public static native void disableTippy(JavaScriptObject tippy)/*-{
        tippy.disable();
    }-*/;

    public static native void updateTippyContent(JavaScriptObject tippy, Element content)/*-{
        tippy.setContent(content);
        if(content == null)
            tippy.disable();
        else
            tippy.enable();
    }-*/;

    // a popup is placed when it is shown or given new content, not when the content it has changes its size
    public static native void updateTippyPosition(JavaScriptObject tippy)/*-{
        if (tippy.popperInstance)
            tippy.popperInstance.forceUpdate();
    }-*/;

    public static native void showTippy(JavaScriptObject tippy)/*-{
        tippy.show();
    }-*/;
    // whether a tippy is shown, from its show() on till its hide()
    public static native boolean isTippyVisible(JavaScriptObject tippy)/*-{
        return tippy.state.isVisible;
    }-*/;
    public static void hideAndDestroyTippyPopup(JavaScriptObject popup, boolean silent) {
        hideTippy(popup, silent, false);
        destroyTippyPopup(popup);
    };
    private static native void hideTippy(JavaScriptObject tippy)/*-{
        tippy.hide();
    }-*/;
    public static native void destroyTippy(JavaScriptObject tippy)/*-{
        tippy.destroy();
    }-*/;
    public static native void clearTippyDelay(JavaScriptObject tippy)/*-{
        if (tippy != null && tippy.clearDelayTimeouts != null)
            tippy.clearDelayTimeouts();
    }-*/;
    public static native Element getPopup(JavaScriptObject tippy)/*-{
        return tippy.popper;
    }-*/;
    public static void setHideOnBlur(JavaScriptObject tippy) {
        // set once per tippy (onCreate), while the same popup is also made a focus partner on every showing, hence the
        // separate name - both handlers have to stay on the popup element
        FocusUtils.setOnFocusOut(getPopup(tippy), FocusUtils.HIDE_ON_BLUR_FOCUS_OUT, nativeEvent -> hideTippy(tippy, false, true));
    }

    private static native JavaScriptObject initTippy(Element element, int delay, String trigger, Consumer<JavaScriptObject> onHideAction, Consumer<JavaScriptObject> onShowAction, Supplier<Element> referenceElementSupplier)/*-{
        return $wnd.tippy(element, {
            appendTo: function() {
                return $doc.body;
            },
            //content: contentElement,
            trigger: trigger,
            interactive: true,
            allowHTML: true,
            placement: 'auto',
            maxWidth: 'none', // default maxWidth is 350px and content does not fit in tooltip
            popperOptions: {
                strategy: 'fixed',
                modifiers: [
                    {
                        name: 'flip',
                        options: {
                            fallbackPlacements: ['top', 'bottom', 'left', 'right']
                        }
                    },
                    {
                        name: 'preventOverflow',
                        options: {
                            altAxis: true,
                            tether: false
                        }
                    }
                ]
            },
            getReferenceClientRect: function() {
                var referenceElement = null;
                // changing reference element to the inner one if needed (this.contextElement.getBoundingClientRect() seems to be the default implementation)
                if(referenceElementSupplier != null)
                    referenceElement = referenceElementSupplier.@Supplier::get()();
                if(referenceElement == null)
                    referenceElement = this.contextElement;
                return referenceElement.getBoundingClientRect();
            },
            silent: false,

            // we're changing document mousedown scheme to the focus / blur (as in all the other places)
            hideOnClick: false,
            onCreate: function(instance) { // copy of hideOnPopperBlur (with a isFakeBlur emulation)
                @GwtClientUtils::setHideOnBlur(*)(instance);
            },
            onShown: function(instance) {
                // we need to set focus inside to make focusOut work - unless it is there already, or in a popup opened
                // from it: a click into the popup as it fades in, a property the form focuses in it
                if (@lsfusion.gwt.client.base.FocusUtils::getFocusedChild(*)(instance.popper) == null)
                    instance.popper.firstChild.focus();
            },

            onShow: function(instance) {
                onShowAction.@java.util.function.Consumer::accept(*)(instance);
            },
            onHide: function(instance) { // we need on hide to have focus on tooltip and thus be able to move it before it goes to the body
                onHideAction.@java.util.function.Consumer::accept(*)(instance);
            },
            delay: [delay, null]
        });
    }-*/;

    /*--- end of tippy methods ---*/

    public static GSize getOffsetWidth(Element element) {
        final int width = element.getOffsetWidth();

        return GSize.getOffsetSize((int) Math.round((double) width));
    }
    public static GSize getOffsetHeight(Element element) {
        final int height = element.getOffsetHeight();

        return GSize.getOffsetSize((int) Math.round((double) height));
    }

    public static GSize getClientWidth(Element element) {
        final int width = element.getClientWidth();

        return GSize.getOffsetSize((int) Math.round((double) width));
    }
    public static GSize getClientHeight(Element element) {
        final int height = element.getClientHeight();

        return GSize.getOffsetSize((int) Math.round((double) height));
    }
    public static native double getDoubleOffsetWidth(Element element) /*-{
        return element.getBoundingClientRect().width;
    }-*/;
    public static native double getDoubleOffsetHeight(Element element) /*-{
        return element.getBoundingClientRect().height;
    }-*/;
    public static native double getDoubleOffsetLeft(Element element) /*-{
        return element.getBoundingClientRect().left;
    }-*/;


    /**
     * should always be consistent with lsfusion.client.form.property.table.view.TableTransferHandler#getClipboardTable(java.lang.String)
     */
    public static List<List<String>> getClipboardTable(String line) {
        List<List<String>> table = new ArrayList<>();
        List<String> row = new ArrayList<>();

        StringBuilder cell = new StringBuilder();
        boolean inQuotes = false;
        boolean cellStarted = false;
        boolean quotedCell = false;
        boolean quotedCellClosed = false;
        boolean separatorInsideQuotes = false;
        boolean escapedQuote = false;

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);

            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        cell.append('"');
                        escapedQuote = true;
                        i++;
                    } else {
                        inQuotes = false;
                        quotedCellClosed = true;
                    }
                } else {
                    if (ch == '\t' || ch == '\n' || ch == '\r') {
                        separatorInsideQuotes = true;
                    }
                    cell.append(ch);
                }
                cellStarted = true;
            } else if (!cellStarted && ch == '"') {
                inQuotes = true;
                cellStarted = true;
                quotedCell = true;
            } else if (ch == '\t') {
                addClipboardCell(row, cell, quotedCell, quotedCellClosed, separatorInsideQuotes, escapedQuote);
                cellStarted = false;
                quotedCell = false;
                quotedCellClosed = false;
                separatorInsideQuotes = false;
                escapedQuote = false;
            } else if (ch == '\n') {
                addClipboardCell(row, cell, quotedCell, quotedCellClosed, separatorInsideQuotes, escapedQuote);
                table.add(row);
                row = new ArrayList<>();
                cellStarted = false;
                quotedCell = false;
                quotedCellClosed = false;
                separatorInsideQuotes = false;
                escapedQuote = false;
            } else if (ch == '\r') {
                addClipboardCell(row, cell, quotedCell, quotedCellClosed, separatorInsideQuotes, escapedQuote);
                table.add(row);
                row = new ArrayList<>();
                cellStarted = false;
                quotedCell = false;
                quotedCellClosed = false;
                separatorInsideQuotes = false;
                escapedQuote = false;
                if (i + 1 < line.length() && line.charAt(i + 1) == '\n') {
                    i++;
                }
            } else {
                cell.append(ch);
                cellStarted = true;
            }
        }

        if (cellStarted || !row.isEmpty()) {
            addClipboardCell(row, cell, quotedCell, quotedCellClosed, separatorInsideQuotes, escapedQuote);
            table.add(row);
        } else if (table.isEmpty()) {
            row.add(null);
            table.add(row);
        }

        return table;
    }

    private static void addClipboardCell(List<String> row, StringBuilder cell, boolean quotedCell, boolean quotedCellClosed,
                                         boolean separatorInsideQuotes, boolean escapedQuote) {
        row.add(GwtSharedUtils.nullEmpty(getClipboardCellValue(cell, quotedCell, quotedCellClosed, separatorInsideQuotes, escapedQuote)));
        cell.setLength(0);
    }

    private static String getClipboardCellValue(StringBuilder cell, boolean quotedCell, boolean quotedCellClosed,
                                                boolean separatorInsideQuotes, boolean escapedQuote) {
        String value = cell.toString();
        if (!quotedCell) {
            return value;
        }
        if (quotedCellClosed && (separatorInsideQuotes || escapedQuote)) {
            return value;
        }
        return quotedCellClosed ? "\"" + value + "\"" : "\"" + value;
    }

    /**
     * Converts table to tab/newline separated clipboard string with Excel-style quoting for multiline cells.
     */
    public static String getClipboardTable(List<List<String>> table) {
        if (table == null || table.isEmpty()) {
            return "";
        }

        StringBuilder result = new StringBuilder();
        for (int i = 0; i < table.size(); i++) {
            List<String> row = table.get(i);
            if (row != null) {
                for (int j = 0; j < row.size(); j++) {
                    String cell = row.get(j);
                    if (cell != null) {
                        if (cell.contains("\t") || cell.contains("\n") || cell.contains("\r")) {
                            result.append("\"").append(cell.replace("\"", "\"\"")).append("\"");
                        } else {
                            result.append(cell);
                        }
                    }
                    if (j < row.size() - 1) {
                        result.append("\t");
                    }
                }
            }
            if (i < table.size() - 1) {
                result.append("\n");
            }
        }
        return result.toString();
    }

    // возвращает новую flexWidth
    private static double reducePrefsToBase(double prevFlexWidth, int column, double[] prefs, double[] flexes, int[] basePrefs) {
        double reduce = prefs[column] - basePrefs[column];
        // Dynamic auto bases can be recalculated above the current user-resized pref.
        // There is no positive pref part to convert to flex in that case.
        if (!greater(reduce, 0.0))
            return prevFlexWidth;

        double newFlexWidth = prevFlexWidth + reduce;
        double newTotalFlexes = 0.0;
        double prevTotalFlexes = 0.0;
        for (int i = 0; i < prefs.length; i++) {
            if (i != column) {
                double prevFlex = flexes[i];
                double newFlex = prevFlex * prevFlexWidth / newFlexWidth;
                flexes[i] = newFlex;
                newTotalFlexes += newFlex;
                prevTotalFlexes += prevFlex;
            }
        }
        assert greaterEquals(prevTotalFlexes, newTotalFlexes);
        flexes[column] += prevTotalFlexes - newTotalFlexes;
        prefs[column] = basePrefs[column];
        return newFlexWidth;
    }

    public static boolean greater(double a, double b) {
        return a - b > 0.001;
    }

    private static boolean greaterEquals(double a, double b) {
        return a - b > -0.001;
    }

    public static boolean equals(double a, double b) {
        return Math.abs(a - b) < 0.001;
    }

    // this algorithm assumes that all prefs are known and can be changed
    // prefs на double'ах чтобы не "дрожало", из-за преобразований в разные стороны (строго говоря наверное без adjustTableFixed и overflow дрожать не будет)
    // viewfixed if view is fixed we can convert flex to pref, otherwise we can't
    public static double calculateNewFlexes(int column, double delta, int viewWidth, double[] prefs, double[] flexes, int[] basePrefs, double[] baseFlexes, boolean[] flexPrefs, boolean noParentFlex, Boolean resizeOverflow, int margins, boolean wrap) {
        // ищем первую динамическую компоненту слева (она должна получить +delta, соответственно правая часть -delta)
        // тут есть варианты -delta идет одной правой колонке, или всем правых колонок, но так как
        // a) так как выравнивание по умолчанию левое, интуитивно при перемещении изменяют именно размер левой колонки, б) так как есть де-факто ограничение Preferred, вероятность получить нужный размер уменьшая все колонки куда выше
        // будем распределять между всеми правыми колонками

        // находим левую flex
        int flexColumn = column;
        while (flexColumn >= 0 && baseFlexes[flexColumn] == 0)
            flexColumn--;

        // считаем общий текущий preferred
        double totalPref = 0;
        for (double pref : prefs) {
            totalPref += pref;
        }

        if (flexColumn < 0) {
            double restDelta = 0.0;
            if(resizeOverflow != null && !resizeOverflow) { // we shouldn't exceed viewWidth, but only if it is set explicitly (otherwise behaviour is pretty normal)
                double restWidth = viewWidth - totalPref - margins;
                if(delta > restWidth) {
                    restDelta = delta - restWidth;
                    delta = restWidth;
                }
            }

            return restDelta + (-reducePrefs(-delta, column, prefs, basePrefs, flexPrefs));
        }
        column = flexColumn;

        // сначала списываем delta справа налево pref (но не меньше basePref), ПОКА сумма pref > viewWidth !!! ( то есть flex не работает, работает ширина контейнера или minTableWidth в таблице)
        // тут можно было бы если идет расширение - delta > 0.0, viewWidth приравнять totalPref (соответственно запретить adjust, то есть pref'ы остались такими же) и reduce'ить остальные, но это пойдет в разрез с уменьшением (когда нужно уменьшать pref'ы иначе в исходное состояние не вернешься), поэтому логичнее исходить из концепции когда если есть scroll тогда просто расширяем колонки, если нет scroll'а пытаемся уместить все без скролла
        double exceedPrefWidth = totalPref - viewWidth;
        if (greaterEquals(exceedPrefWidth, 0.0)) {
            double prefReduceDelta = Math.min(-delta, exceedPrefWidth);
            delta += prefReduceDelta - reducePrefs(prefReduceDelta, column, prefs, basePrefs, null);

            assert greaterEquals(0.0, delta);

            exceedPrefWidth = 0;
        }

        if (equals(delta, 0.0)) // все расписали
            return delta;

        double flexWidth = -exceedPrefWidth;
        assert greaterEquals(flexWidth, 0.0);

        // можно переходить на basePref - flex (с учетом того что viewWidth может измениться, pref'ы могут быть как равны viewWidth в результате предыдущего шага, так и меньше)
        for (int i = 0; i < prefs.length; i++)
            flexWidth = reducePrefsToBase(flexWidth, i, prefs, flexes, basePrefs);

        //если flexWidth все еще равно 0 - вываливаемся (так как нельзя меньше preferred опускаться)
        if (equals(flexWidth, 0.0))
            return delta; // or maybe 0.0

        // запускаем изменение flex'а (пропорциональное)
        double totalFlex = 0;
        double totalRightFlexes = 0.0;
        double totalRightBaseFlexes = 0.0;
        for (int i = 0; i < flexes.length; i++) {
            double flex = flexes[i];
            double baseFlex = baseFlexes[i];
            if (i > column) {
                totalRightFlexes += flex;
                totalRightBaseFlexes += baseFlex;
            }
            totalFlex += flex;
        }

        // flex колонки увеличиваем на нужную величину, соответственно остальные flex'ы надо уменьшить на эту величину
        double toAddFlex = delta * totalFlex / flexWidth;

        double shrinkedFlex = 0.0;
        if (greater(0.0, toAddFlex + flexes[column])) { // не shrink'аем, но и левые столбцы не уменьшаются (то есть removeLeftFlex false)
            shrinkedFlex = toAddFlex + flexes[column];
            toAddFlex = -flexes[column];
        }

        double restFlex = 0.0; // flex that wasn't added to the right flexes
        double toAddRightFlex = toAddFlex;
        if(equals(totalRightBaseFlexes, 0.0)) { // if there are no right flex columns, we don't change flexes
            restFlex = toAddRightFlex;
        } else {
            if (toAddRightFlex > totalRightFlexes) { // we don't want to have negative flexes
                restFlex = toAddRightFlex - totalRightFlexes;
                toAddRightFlex = totalRightFlexes;
            }
            for (int i = column + 1; i < flexes.length; i++) {
                if (greater(totalRightFlexes, 0.0))
                    flexes[i] -= flexes[i] * toAddRightFlex / totalRightFlexes;
                else {
                    assert equals(flexes[i], 0.0);
                    flexes[i] = -baseFlexes[i] * toAddRightFlex / totalRightBaseFlexes;
                }
            }
        }

        flexes[column] += toAddFlex - restFlex;

        // если и так осталась, то придется давать preferred (соответственно flex не имеет смысла) и "здравствуй" scroll
        if (!equals(restFlex, 0.0) && noParentFlex && (resizeOverflow != null ? resizeOverflow : !wrap)) {
            // we can't increase / decrease right part using flexes (we're out of it they are zero already, since restflex is not zero), so we have to use prefs instead
            // assert that right flexes are zero (so moving flex width to prefs in left part won't change anything)
            for (int i = 0; i <= column; i++)
                prefs[i] += flexWidth * flexes[i] / totalFlex;
            prefs[column] += flexWidth * restFlex / totalFlex;
            restFlex = 0.0;
        }

        if(equals(totalFlex, 0.0)) {
            assert equals(restFlex + shrinkedFlex, 0.0);
            return 0.0;
        }

        return (restFlex + shrinkedFlex) * flexWidth / totalFlex;
    }

    private static double reducePrefs(double delta, int column, double[] prefs, int[] basePrefs, boolean[] filterColumns) {
        for (int i = column; i >= 0; i--) {
            if(filterColumns == null || filterColumns[i]) {
                double maxReduce = prefs[i] - basePrefs[i];
                double reduce = delta > 0.0 ? Math.min(delta, Math.max(maxReduce, 0.0)) : delta;
                prefs[i] -= reduce;
                delta -= reduce;
                if (equals(delta, 0.0))
                    break;
            }
        }
        return delta;
    }

    private static void adjustFlexesToFixedTableLayout(int viewWidth, double[] prefs, boolean[] flexes, double[] flexValues) {
        double minRatio = Double.MAX_VALUE;
        double totalPref = 0;
        double totalFlexValues = 0.0;
        for (int i = 0; i < prefs.length; i++) {
            if (flexes[i]) {
                double ratio = flexValues[i] / prefs[i];
                minRatio = Math.min(minRatio, ratio);
                totalFlexValues += flexValues[i];
            }
            totalPref += prefs[i];
        }
        double flexWidth = Math.max((double) viewWidth - totalPref, 0.0);
        for (int i = 0; i < prefs.length; i++) {
            if (flexes[i])
                prefs[i] = (prefs[i] + flexWidth * flexValues[i] / totalFlexValues) / (1.0 + flexWidth * minRatio / totalFlexValues);
        }
    }

    //equal to BaseUtils.replaceSeparators
    public static String replaceSeparators(String value, String separator, String groupingSeparator) {
        if (value.contains(",") && !groupingSeparator.equals(",") && separator.equals("."))
            value = replaceCommaSeparator(value);
        else if (value.contains(".") && !groupingSeparator.equals(".") && separator.equals(","))
            value = replaceDotSeparator(value);
        return value;
    }

    //equal to BaseUtils.replaceCommaSeparator
    public static String replaceCommaSeparator(String value) {
        return value.replace(',', '.');
    }

    //equal to BaseUtils.replaceDotSeparator
    public static String replaceDotSeparator(String value) {
        return value.replace('.', ',');
    }

    public static String editParse(String value) {
        String groupingSeparator = LocaleInfo.getCurrentLocale().getNumberConstants().groupingSeparator();
        if (UNBREAKABLE_SPACE.equals(groupingSeparator)) {
            value = value.replace(" ", UNBREAKABLE_SPACE);
        }
        String decimalSeparator = LocaleInfo.getCurrentLocale().getNumberConstants().decimalSeparator();
        return replaceSeparators(value, decimalSeparator, groupingSeparator);
    }

    public static String getCurrentLocaleName() {
        return LocaleInfo.getCurrentLocale().getLocaleName();
    } 
    
    public static String getCurrentLanguage() {
        return getCurrentLocaleName().substring(0, 2);
    }

    public static boolean hasVerticalScroll(Element element) {
        return element.getScrollHeight() > element.getClientHeight();
    }

    public static native int getColumnGap(Element element) /*-{
        return parseInt($wnd.getComputedStyle(element, null).columnGap) || 0; // can be 'normal' and others
    }-*/;

    public static int getScrollWidth(Element element) {
        return element.getOffsetWidth() - element.getClientWidth() - getBorderWidth(element); // in theory borders should be excluded, but for now it doesn't matter
    }

    public static int getScrollHeight(Element element) {
        return element.getOffsetHeight() - element.getClientHeight() - getBorderHeight(element); // in theory borders should be excluded, but for now it doesn't matter
    }

    // "actual" width / height the value that can be set to width / height and we'll get the current element width / height (so either client or without borders / paddings)
    public static native int getWidth(Element element) /*-{
        // Get the computed styles of the element
        var compStyle = $wnd.getComputedStyle(element, null);

        // Extract the width and convert it to a number
        var width = parseInt(compStyle.width);

        // Check the box-sizing property
        var boxSizing = compStyle.boxSizing;

        if (boxSizing === 'border-box') {
            // If box-sizing is border-box, subtract padding and border widths
            var paddingLeft = parseInt(compStyle.paddingLeft);
            var paddingRight = parseInt(compStyle.paddingRight);
            var borderLeft = parseInt(compStyle.borderLeftWidth);
            var borderRight = parseInt(compStyle.borderRightWidth);

            width = width - paddingLeft - paddingRight - borderLeft - borderRight;
        }
        return width;
    }-*/;

    public static native int getHeight(Element element) /*-{
        // Get the computed styles of the element
        var compStyle = $wnd.getComputedStyle(element, null);

        // Extract the width and convert it to a number
        var height = parseInt(compStyle.height);

        // Check the box-sizing property
        var boxSizing = compStyle.boxSizing;

        if (boxSizing === 'border-box') {
            // If box-sizing is border-box, subtract padding and border widths
            var paddingTop = parseInt(compStyle.paddingTop);
            var paddingBottom = parseInt(compStyle.paddingBottom);
            var borderTop = parseInt(compStyle.borderTopWidth);
            var borderBottom = parseInt(compStyle.borderBottomWidth);

            height = height - paddingTop - paddingBottom - borderTop - borderBottom;
        }
        return height;
    }-*/;

    public static native int getMarginTop(Element element) /*-{
        return parseInt($wnd.getComputedStyle(element, null).marginTop);
    }-*/;

    public static native int getBorderHeight(Element element) /*-{
        var computedStyle = $wnd.getComputedStyle(element, null);
        return parseInt(computedStyle.borderTopWidth) + parseInt(computedStyle.borderBottomWidth);
    }-*/;

    public static native int getBorderWidth(Element element) /*-{
        var computedStyle = $wnd.getComputedStyle(element, null);
        return parseInt(computedStyle.borderLeftWidth) + parseInt(computedStyle.borderRightWidth);
    }-*/;

    public static native double getDoubleBorderRightWidth(Element element) /*-{
        var computedStyle = $wnd.getComputedStyle(element, null);
        return parseFloat(computedStyle.borderRightWidth);
    }-*/;

    public static native double getDoubleBorderLeftWidth(Element element) /*-{
        var computedStyle = $wnd.getComputedStyle(element, null);
        return parseFloat(computedStyle.borderLeftWidth);
    }-*/;

    public static native int getAllMargins(Element element) /*-{
        var computedStyle = $wnd.getComputedStyle(element, null);
        return parseInt(computedStyle.marginTop) + parseInt(computedStyle.marginBottom) +
                parseInt(computedStyle.borderTop) + parseInt(computedStyle.borderBottom) +
                parseInt(computedStyle.paddingTop) + parseInt(computedStyle.paddingBottom);
    }-*/;

    public static native int getFullHeight(Element element) /*-{
        var computedStyle = $wnd.getComputedStyle(element, null);
        return element.offsetHeight + parseInt(computedStyle.marginTop) + parseInt(computedStyle.marginBottom);
    }-*/;

    public static native int getFullWidth(Element element) /*-{
        var computedStyle = $wnd.getComputedStyle(element, null);
        return element.offsetWidth + parseInt(computedStyle.marginLeft) + parseInt(computedStyle.marginRight);
    }-*/;

    public static native void setProperty(Style style, String property, String value, String priority) /*-{
        style.setProperty(property, value, priority);
    }-*/;

    public static JsArrayString toArray(List<String> list) {
        JsArrayString jsArray = JsArrayString.createArray().cast();
        list.forEach(jsArray::push);
        return jsArray;
    }
    public static List<String> fromArray(JsArrayString array) {
        List<String> list = new ArrayList<>();
        for (int i = 0, size = array.length(); i < size; i++)
            list.add(array.get(i));
        return list;
    }
    public static JsArrayString toArray(String element) {
        JsArrayString jsArray = JsArrayString.createArray().cast();
        jsArray.push(element);
        return jsArray;
    }
    public static JsArrayString toArray(String element1, String element2) {
        JsArrayString jsArray = JsArrayString.createArray().cast();
        jsArray.push(element1);
        jsArray.push(element2);
        return jsArray;
    }

    public static String[] toJavaArray(JsArrayString jsArray) {
        String[] array = new String[jsArray.length()];
        for (int i = 0; i < jsArray.length(); i++) {
            array[i] = jsArray.get(i);
        }
        return array;
    }


    public static native Element log(String i) /*-{
        console.log(i);
    }-*/;

    public static boolean isTDorTH(Element element) {
        return TableCellElement.is(element);
    }
    // the gwt Element.scrollIntoView writes the scroll offsets of all the ancestors up to html (so it scrolls the page behind the modal too),
    // and bottom-aligns the elements that are taller than their scroll parent
    public static native void scrollIntoViewNearest(Element element) /*-{
        element.scrollIntoView({block: "nearest", inline: "nearest"});
    }-*/;

    public static boolean isInput(Element element) {
        return InputElement.is(element) || TextAreaElement.is(element);
    }

    public static <T> T findInList(List<T> list, Predicate<T> predicate) {
        for(T element : list)
            if(predicate.test(element))
                return element;
        return null;
    }

    // the bounds are divided by " - ", as formatInterval writes them, or by "/", as ISO 8601 does; null for no two of them
    public static <E extends Exception> PValue parseInterval(String s, EFunction<String, Long, E> parseFunction) throws E {
        String[] dates = s.split(s.contains(" - ") ? " - " : "/");
        if (dates.length != 2 || dates[0].isEmpty())
            return null;
        Long epochFrom = parseFunction.apply(dates[0]);
        Long epochTo = parseFunction.apply(dates[1]);
        return epochFrom <= epochTo ? PValue.getPValue(epochFrom, epochTo) : null;
    }

    public static String getStep(int scale) {
        if(scale == 0)
            return "1";
        return "0." + replicate('0', scale <= 5 ? scale - 1 : 4) + "1";
    }

    public static String formatInterval(PValue obj, Function<Long, String> formatFunction) {
        return formatInterval(formatFunction.apply(PValue.getIntervalValue(obj, true)), formatFunction.apply(PValue.getIntervalValue(obj, false)));
    }

    public static String formatInterval(String left, String right) {
        return left + " - " + right;
    }

    public static boolean nullEquals(Object obj1, Object obj2) {
        if (obj1 == null)
            return obj2 == null;
        if (obj1 == obj2)
            return true;
        return obj1.equals(obj2);
    }

    public static int nullHash(Object obj) {
        return obj == null ? 0 : obj.hashCode();
    }

    private static ArrayList emptyList = new ArrayList();
    public static <K> ArrayList<K> EMPTYARRAYLIST() {
        return emptyList;
    }

    public static boolean hashEquals(Object obj1, Object obj2) {
        return obj1 == obj2 || (obj1.hashCode() == obj2.hashCode() && obj1.equals(obj2));
    }

    public static boolean nullHashEquals(Object obj1, Object obj2) {
        if (obj1 == null)
            return obj2 == null;
        return obj2 != null && hashEquals(obj1, obj2);
    }

    public static <T> ArrayList<T> newArrayList(T[] array) {
        ArrayList<T> list = new ArrayList<T>(array.length);
        for(T element : array)
            list.add(element);
        return list;
    }

    public static Element getElement(Node node) {
        if(node == null)
            return null;
        if(Element.is(node))
            return Element.as(node);
        return node.getParentElement();
    }

    // adding two exclusive orderered sets
    public static <K> void addOrderedSets(ArrayList<K> listTo, ArrayList<? extends K> listFrom) {
        if(listTo.isEmpty()) { // optimization
            listTo.addAll(listFrom);
            return;
        }
        for(K element : listFrom)
            if(!listTo.contains(element))
                listTo.add(element);
    }

    public static <T> T nvl(T value1, T value2) {
        return value1 == null ? value2 : value1;
    }

    public static native boolean isConnected(Element element)/*-{
        return element.isConnected;
    }-*/;

    public static Element getParentWithNonEmptyAttribute(Element element, String property) {
        while (element != null) {
            if (!element.getAttribute(property).isEmpty()) {
                return element;
            }
            element = element.getParentElement();
        }
        return null;
    }
    public static Element getParentWithAttribute(Element element, String property) {
        while (element != null) {
            if (element.hasAttribute(property)) {
                return element;
            }
            element = element.getParentElement();
        }
        return null;
    }
    public static Element getParentWithProperty(Element element, String property) {
        while (element != null) {
            if (element.getPropertyObject(property) != null) {
                return element;
            }
            element = element.getParentElement();
        }
        return null;
    }
    public static Element getParentWithClass(Element element, String className) {
        while (element != null) {
            if (element.hasClassName(className)) {
                return element;
            }
            element = element.getParentElement();
        }
        return null;
    }

    public static <T> ArrayList<T> removeLast(ArrayList<T> values) {
        ArrayList<T> newValues = new ArrayList<>();
        for (int i = 0; i < values.size() - 1; i++)
            newValues.add(values.get(i));
        return newValues;
    }
    public static <T> T[] add(T[] array1, T[] array2, Function<Integer, T[]> instancer) {
        T[] result = instancer.apply(array1.length + array2.length);
        System.arraycopy(array1, 0, result, 0, array1.length);
        System.arraycopy(array2, 0, result, array1.length, array2.length);
        return result;
    }

    //split on space but not inside quotes
    public static String[] splitUnquotedSpace(String str) {
        return splitUnquoted(str, "((?:\\S+=)?\"[^\"]*\")|(\\S+)", " ");
    }

    //split on  but not inside quotes
    public static String[] splitUnquotedEqual(String str) {
        return splitUnquoted(str, "((?:[^=]+=)?\"[^\"]*\")|([^=]+)", "=");
    }

    private static String[] splitUnquoted(String str, String regex, String lightRegex) {
        if (!str.contains("\""))
            return str.split(lightRegex);
        return toJavaArray(splitUnquoted(str, regex));
    }

    private static native JsArrayString splitUnquoted(String str, String regex)/*-{
            var regexp = new RegExp(regex, "g");
            var result = [];
            var match;

            while ((match = regexp.exec(str)) !== null) {
                // match[1] is for strings with quotes
                // match[2] is for strings without quotes
                result.push(match[1] || match[2]);
            }
            return result;
    }-*/;

    public static String unquote(String value) {
        return value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"") ? value.substring(1, value.length() - 1) : value;
    }

    //when used in gwt-javascript, so as not to pass many parameters to the native-method and get localized strings directly
    protected static native void getLocalizedString(String string)/*-{
        var name;
        var prototype = Object.getPrototypeOf(@GwtClientUtils::messages);
        var ownPropertyNames = Object.getOwnPropertyNames(prototype);
        for (var i = 0; i < ownPropertyNames.length; i++) {
            var property = ownPropertyNames[i];
            if (property.includes(string)) {
                name = property;
                break;
            }
        }
        return name != null ? prototype[name]() : name;
    }-*/;

    public static String getFileName(String path) {
        if (path == null || path.isEmpty()) {
            return "";
        }

        int slashIndex = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        String fileName = (slashIndex == -1) ? path : path.substring(slashIndex + 1);

        int dotIndex = fileName.lastIndexOf('.');
        return (dotIndex == -1) ? fileName : fileName.substring(0, dotIndex);
    }
    public static String getFileExtension(String filename) {
        int index = filename.lastIndexOf(".");
        return (index == -1) ? "" : filename.substring(index + 1);
    }

    // need this because views like leaflet and some others uses z-indexes and therefore dialogs for example are shown below layers,
    public static void setZeroZIndex(Element element) {
        element.getStyle().setZIndex(0);
    }

    // whether React still has this node in the page: a host it has thrown away is one nothing should be moved into
    public static native boolean isInDocument(Element host)/*-{
        return !!host && !!host.isConnected;
    }-*/;

    // a placement that cannot work says so in the host itself, not only in the console: a <Platform> that names nothing
    // must not read as an empty spot.
    // Written into a node of the platform's OWN, and taken away by removing that node - not by emptying the host. A
    // host is not supposed to have children of its own, but usePlatform can make a host of any element, and emptying
    // one took away what the application had drawn there, silently and for good: React does not draw a subtree again
    // that nothing told it changed.
    // And marked on that node alone, never on the host: a host is a node React renders, and the render that changes the
    // class the component gives it rewrites the whole class attribute, taking any class written there with it. So
    // `lsf-view-error` is the class of the message itself - the class a component that failed to draw gives the message
    // it draws in its own place, too
    public static void showCustomViewError(Element host, String message) {
        clearCustomViewError(host);

        Element shown = Document.get().createSpanElement();
        addClassName(shown, CUSTOM_VIEW_ERROR);
        shown.setInnerText("lsFusion: " + message);
        host.appendChild(shown);
        keepCustomViewErrorMessage(host, shown);
    }

    public static void clearCustomViewError(Element host) {
        Element shown = takeCustomViewErrorMessage(host);
        if (shown != null)
            shown.removeFromParent();
    }

    private static final String CUSTOM_VIEW_ERROR = "lsf-view-error";

    // the node itself and not one found by its class: a class is something an application can carry too, and looking
    // one up would take away a child of its own that happens to be marked the same way
    private static native void keepCustomViewErrorMessage(Element host, Element shown)/*-{
        host.__lsfViewError = shown;
    }-*/;

    private static native Element takeCustomViewErrorMessage(Element host)/*-{
        var shown = host.__lsfViewError || null;
        host.__lsfViewError = null;
        return shown;
    }-*/;

    // one prefix for every custom view, so a form container and a navigator window do not sound like two features
    public static native void logCustomViewError(String message)/*-{
        $wnd.console.error("lsFusion custom view: " + message);
    }-*/;

    // <Platform:name> in an HTML template is where a view the platform draws itself is put - a child of a form
    // container, an element of a navigator window. The prefix is what makes it a place rather than markup: no HTML
    // element and no custom element may carry a colon, so nothing an author writes for the browser can be mistaken for
    // one.
    public static Element getPlatformPlace(Element root, String name) {
        return root.getElementsByTagName(PLATFORM_PLACE + name).getItem(0);
    }

    // the prefix's case is the author's to choose - an HTML parser lowercases a tag name, and both ends match either
    // way. The NAME is not: the server matches it against a component sID or resolves it as written
    private static final String PLATFORM_PLACE = "platform:";

    // rendering a template is these two steps and never one: setInnerHTML alone leaves everything written after an
    // unclosed place nested INSIDE it, which is not what the author wrote
    public static void setPlatformTemplate(Element root, String template) {
        checkPlatformPlaceSpelling(template);
        root.setInnerHTML(template);
        unwrapPlatformPlaces(root);
    }

    // the two spellings the parser erases: a closing tag becomes nothing at all and a self-closed place becomes an
    // ordinary empty element, so both have to be read off the TEXT. The server reads a literal and refuses these when
    // the module or the form is read (Custom.mapPlaces), which leaves the template a property computed - checked here,
    // by the same rules, and reported rather than refused, since the value arrives while the application runs
    private static native void checkPlatformPlaceSpelling(String template)/*-{
        var place = @lsfusion.gwt.client.base.GwtClientUtils::PLATFORM_PLACE;
        var closing = new $wnd.RegExp("</" + place + "([^>/\\s]*)", "i");
        var closed = new $wnd.RegExp("<" + place + "([^>/\\s]*)[^>]*[/]>", "i"); // [/] and not / - "*" then "/" would close this JSNI block

        var found = closing.exec(template);
        if (found)
            @lsfusion.gwt.client.base.GwtClientUtils::logCustomViewError(Ljava/lang/String;)("a place is written without a closing tag, so '" + found[1] + "' has none to close");

        found = closed.exec(template);
        if (found)
            @lsfusion.gwt.client.base.GwtClientUtils::logCustomViewError(Ljava/lang/String;)("a place is written open, so '" + found[1] + "' does not close itself");
    }-*/;


    // a place needs no closing tag: an HTML parser leaves an unclosed element open, so everything written after it
    // becomes its content. Handing that content back - each node before ONE fixed point, or the order would reverse -
    // restores exactly what the author wrote, and does nothing at all to a place that was closed properly.
    // what the server would have read as a component name. A template view never gets one from a literal - the server
    // picks the React view for that - so this can only be a value a property computed, which is drawn as text
    public static native boolean isReactComponentName(String custom)/*-{
        return /^[A-Z][A-Za-z0-9_$]*$/.test(custom);
    }-*/;

    // a property that computed a COMPONENT NAME instead of markup. What draws a window or a container is chosen once,
    // from the value written beside the property, so the name is drawn as its own text - which reads as a mistake in
    // the markup and is a mistake in the property, and nothing used to say which
    public static void reportComponentName(String custom, String what) {
        if (isReactComponentName(custom))
            logCustomViewError("'" + custom + "' is drawn as text in '" + what + "': what draws it was chosen from the value"
                    + " written beside the property, and a computed one cannot make it a component");
    }

    // the names a template asks for, in the order it writes them and with the case the author wrote - which the DOM
    // does not keep, since it lowercases a tag name while the name after the prefix is matched exactly
    public static native JsArrayString getPlatformPlaceNames(String template)/*-{
        var place = @lsfusion.gwt.client.base.GwtClientUtils::PLATFORM_PLACE;
        var found = new $wnd.RegExp("<" + place + "([^>/\\s]+)", "gi");
        var names = [], match;
        while ((match = found.exec(template)) !== null)
            names.push(match[1]);
        return names;
    }-*/;

    // a place the template cannot be drawn from says so where it stands, the way a placement mistake does. The server
    // reads a template LITERAL and rejects these when the module or the form is read, so what is left here is the
    // template a property computed - the one thing nothing else ever looks at
    private static native void unwrapPlatformPlaces(Element root)/*-{
        var all = root.getElementsByTagName('*');
        var places = [];
        for (var i = 0; i < all.length; i++)
            if (all[i].tagName.toLowerCase().indexOf(@lsfusion.gwt.client.base.GwtClientUtils::PLATFORM_PLACE) === 0)
                places.push(all[i]);

        var taken = $wnd.Object.create(null);
        for (var j = 0; j < places.length; j++) { // in document order, so an outer place hands its content out first
            var place = places[j], ref = place.nextSibling;
            while (place.firstChild)
                place.parentNode.insertBefore(place.firstChild, ref);

            var name = place.tagName.toLowerCase().substring(@lsfusion.gwt.client.base.GwtClientUtils::PLATFORM_PLACE.length);
            if (!name) {
                @lsfusion.gwt.client.base.GwtClientUtils::showCustomViewError(Lcom/google/gwt/dom/client/Element;Ljava/lang/String;)(place, "a place with no name");
                @lsfusion.gwt.client.base.GwtClientUtils::logCustomViewError(Ljava/lang/String;)("the template has a place with no name after '<platform:', so nothing can ever be placed there");
            } else if (taken[name]) { // the view goes into the first one, and the second would stay empty in silence
                @lsfusion.gwt.client.base.GwtClientUtils::showCustomViewError(Lcom/google/gwt/dom/client/Element;Ljava/lang/String;)(place, "'" + name + "' is already a place in this template");
                @lsfusion.gwt.client.base.GwtClientUtils::logCustomViewError(Ljava/lang/String;)("the template gives '" + name + "' more than one place; the first one keeps it");
            } else
                taken[name] = true;
        }
    }-*/;

    public static JavaScriptObject getGlobalField(String field) {
        return getGlobalField(field, null, false);
    }

    public static native JavaScriptObject getGlobalField(String field, String kind, boolean optional)/*-{
        var reg = $wnd.lsfusion && $wnd.lsfusion.custom; // compiled web/.compiled bundles register here; legacy globals stay on $wnd
        var jsField = (reg && reg.get) ? reg.get(field, kind) : null;
        if (jsField == null)
            jsField = $wnd[field];
        if (jsField != null)
            return jsField;
        else if (optional)
            return null;
        else
            throw new Error("Field " + field + " not found");
    }-*/;
    // what a view's call that is refused throws: a JS Error whose message is the reason alone, which a view may show its
    // user as it is. A Java exception thrown into JS says "java.lang.RuntimeException: <reason>" - GWT's Throwable puts
    // its class name into the message of the JS error behind it -, and on the Java side this is a RuntimeException all
    // the same
    public static RuntimeException refusal(String reason) {
        return new JavaScriptException(newError(reason));
    }
    private static native JavaScriptObject newError(String message)/*-{
        return new Error(message);
    }-*/;
    // an object's field, null of no object
    public static native JavaScriptObject getField(JavaScriptObject object, String field)/*-{
        return object == null ? null : object[field];
    }-*/;
    // whether a field holds null, or this boolean - a field not there holds neither
    public static native boolean isNullField(JavaScriptObject object, String field)/*-{ return object[field] === null; }-*/;
    public static native boolean isField(JavaScriptObject object, String field, boolean value)/*-{ return object[field] === value; }-*/;
    public static native JavaScriptObject call(JavaScriptObject object)/*-{
        return object();
    }-*/;
    public static native JavaScriptObject call(JavaScriptObject object, JavaScriptObject param)/*-{
        return object(param);
    }-*/;
    public static native JavaScriptObject call(JavaScriptObject object, JavaScriptObject param1, JavaScriptObject param2)/*-{
        return object(param1, param2);
    }-*/;
    public static native JavaScriptObject call(JavaScriptObject object, JsArray<JavaScriptObject> params)/*-{
        return object.apply(object, params);
    }-*/;
    public static native int getParamsCount(JavaScriptObject object)/*-{
        return object.length;
    }-*/;
    public static native boolean isFunction(JavaScriptObject value)/*-{ return typeof value === 'function'; }-*/;
    public static native boolean isThenable(JavaScriptObject value)/*-{
        return value != null && typeof value.then === 'function';
    }-*/;
    // The platform shows the failure even where the view ignores the Promise. A caller that waits for it
    // must still get the rejection, so return the original Promise.
    public static native JavaScriptObject handled(JavaScriptObject promise) /*-{
        promise['catch'](function () { });
        return promise;
    }-*/;
    // what ask answers, as a Promise: the answer, as convert gives it to JS, or the error
    public static <T> JavaScriptObject answerPromise(BiConsumer<Consumer<T>, Consumer<Throwable>> ask, Function<T, Object> convert) {
        return newPromise((resolve, reject) -> ask.accept(
                answer -> resolveAnswer(resolve, convert.apply(answer)),
                error -> rejectError(reject, error.getMessage())));
    }
    private static native JavaScriptObject newPromise(BiConsumer<JavaScriptObject, JavaScriptObject> body)/*-{
        return new $wnd.Promise(function (resolve, reject) {
            body.@java.util.function.BiConsumer::accept(*)(resolve, reject);
        });
    }-*/;
    private static native void resolveAnswer(JavaScriptObject resolve, Object value)/*-{
        resolve(value);
    }-*/;
    private static native void rejectError(JavaScriptObject reject, String message)/*-{
        reject(new $wnd.Error(message));
    }-*/;
    private static native void rejectError(JavaScriptObject reject, String message, boolean cancelled, JavaScriptObject refusals)/*-{
        var error = new $wnd.Error(message);
        error.cancelled = cancelled;
        if (refusals != null)
            error.refusals = refusals;
        reject(error);
    }-*/;
    // a Promise and what settles it, for an answer that comes later - a request's, a lookup's: resolved, or rejected
    // with an Error saying why - a lookup's saying whether a later lookup cancelled it, as a server call on a
    // controller does (GController)
    public static class PendingPromise {
        public final JavaScriptObject promise;
        private JavaScriptObject resolve, reject;

        public PendingPromise() {
            promise = newPromise((resolve, reject) -> {
                this.resolve = resolve;
                this.reject = reject;
            });
        }
        public void resolve() {
            call(resolve);
        }
        public void resolve(JavaScriptObject value) {
            call(resolve, value);
        }
        public void reject(String message) {
            rejectError(reject, message);
        }
        public void reject(String message, boolean cancelled) {
            reject(message, cancelled, null);
        }
        public void reject(String message, boolean cancelled, JavaScriptObject refusals) {
            rejectError(reject, message, cancelled, refusals);
        }
    }
    public static native JavaScriptObject newObject()/*-{
        return {};
    }-*/;
    // an object with NO prototype, for a map whose keys are DATA: `obj["__proto__"] = v` on an ordinary object calls
    // the legacy prototype setter instead of adding an entry, and `obj["constructor"]` answers with Object's own
    public static native JavaScriptObject newBareObject()/*-{
        return Object.create(null);
    }-*/;
    public static native void push(JavaScriptObject array, Object value)/*-{
        array.push(value);
    }-*/;
    // has a value at all - unlike a GWT-generated Java `!= null`, which the falsy-primitive trap misfires on, dropping
    // a delivered false / 0 / "" - so only a real null/undefined is absent
    public static native boolean isPresent(Object value)/*-{ return value !== undefined && value !== null; }-*/;

    // ===== reading a value an AUTHOR passed in: own fields only, and each field read once =====
    // does the field exist as an OWN one - asked without reading it. hasOwnProperty does not run an accessor, so a
    // getter is not invoked twice, and the answer cannot be confused with a falsy value the way a Java `!= null` on
    // the value would be (GWT collapses a JS 0 / false / "" to null).
    public static native boolean hasOwnField(JavaScriptObject object, String field)/*-{
        return Object.prototype.hasOwnProperty.call(object, field);
    }-*/;
    // the own field, or null - a field off the PROTOTYPE is not one the object carries, and the unknown-field check
    // below cannot see one, so reading through the chain would let a prototype supply what it never declared
    public static native JavaScriptObject getOwnField(JavaScriptObject object, String field)/*-{
        return Object.prototype.hasOwnProperty.call(object, field) ? object[field] : null;
    }-*/;
    // ... and the same answering with the UNDEFINED SENTINEL for an absent field, where a caller has to tell "absent"
    // from "given as null". The sentinel, not a raw `undefined`: that is what the rest of this codebase means by
    // "no value given", and a raw one converts as a value, which is a different instruction entirely
    public static native JavaScriptObject getOwnFieldOrUndefined(JavaScriptObject object, String field)/*-{
        return Object.prototype.hasOwnProperty.call(object, field) ? object[field]
                : @lsfusion.gwt.client.base.GwtClientUtils::UNDEFINED;
    }-*/;
    // an own field that is really a string: String() would turn `false` into the name "false", and a name-shaped
    // thing that is not a name is not a name
    public static native String getOwnString(JavaScriptObject object, String field)/*-{
        var value = Object.prototype.hasOwnProperty.call(object, field) ? object[field] : null;
        return typeof value === 'string' ? value : null;
    }-*/;
    // the first OWN field that is not one of `known` (comma-separated) - own NAMES, enumerable or not, so a field
    // defined quietly is still a field; and names compared whole, not as substrings of the joined list, or one
    // literally called "a,b" would pass for two known ones at once
    public static native String getUnknownField(JavaScriptObject object, String known)/*-{
        var allowed = Object.create(null), list = known.split(',');
        for (var k = 0; k < list.length; k++) allowed[list[k]] = true;
        var names = Object.getOwnPropertyNames(object);
        for (var i = 0; i < names.length; i++)
            if (!allowed[names[i]])
                return names[i];
        return null;
    }-*/;
    public static native boolean isJSObject(JavaScriptObject value)/*-{ return value !== null && typeof value === 'object' && !Array.isArray(value); }-*/;
    public static native boolean isJSBoolean(JavaScriptObject value)/*-{ return typeof value === 'boolean'; }-*/;
    public static native boolean isJSString(JavaScriptObject value)/*-{ return typeof value === 'string'; }-*/;
    // the value ALREADY read and checked, not a second read of the field: an own accessor could answer differently
    public static native boolean toBoolean(JavaScriptObject value)/*-{ return !!value; }-*/;
    public static native JsArray emptyArray()/*-{
        return [];
    }-*/;
    public static native boolean isJSArray(JavaScriptObject value)/*-{ return Array.isArray(value); }-*/;
    public static native int jsArrayLength(JavaScriptObject array)/*-{ return array.length; }-*/;
    public static native JavaScriptObject jsArrayGet(JavaScriptObject array, int index)/*-{ return array[index]; }-*/;
    public static native void setArrayElement(JavaScriptObject array, int index, JavaScriptObject value)/*-{ array[index] = value; }-*/;
    // a value as an array: of it alone, none for no value - for what takes one value or several alike
    public static native JsArray toArray(JavaScriptObject value)/*-{
        return value === undefined || value === null ? [] : [value];
    }-*/;
    // the one setter: a JS object lands as itself, and so do a String, a Boolean and a Double - GWT hands those three
    // to JS as primitives, so a Boolean is a real true/false rather than a truthy wrapper. An int/Integer is NOT
    // unboxed by JSNI; it goes in as a Double or a String
    public static native void setField(JavaScriptObject object, String field, Object value)/*-{
        object[field] = value;
    }-*/;
    // ... and a value that may be none, null then: a Java field never set is undefined in compiled JS
    public static native void setFieldOrNull(JavaScriptObject object, String field, Object value)/*-{ object[field] = value == null ? null : value; }-*/;
    // ... a number that may be none, as setField takes it: a Double - not an Integer, which JSNI does not unbox -, or null
    public static Double toJSNumber(Number number) {
        return number != null ? number.doubleValue() : null;
    }
    public static native void deleteField(JavaScriptObject object, String field)/*-{ delete object[field]; }-*/;
    // ... and a flag: true while it is set, no field while it is not
    public static native void setFlag(JavaScriptObject object, String field, boolean flag)/*-{
        if (flag)
            object[field] = true;
        else
            delete object[field];
    }-*/;

    public static native JavaScriptObject replaceField(JavaScriptObject object, String field, JavaScriptObject value)/*-{
        return $wnd.replaceField(object, field, value);
    }-*/;
    public static native JavaScriptObject copyObject(JavaScriptObject object)/*-{ // shallow clone (enumerable own props only; non-enumerable handles are not copied). Object.assign, not {...} — GWT JSNI rejects object spread
        return Object.assign({}, object);
    }-*/;
    // ... with the object's own prototype, so a bare one (newBareObject) stays bare - copyObject makes a plain object
    public static native JavaScriptObject copyKeepingPrototype(JavaScriptObject object)/*-{
        return Object.assign(Object.create(Object.getPrototypeOf(object)), object);
    }-*/;
    public static native JavaScriptObject copyArray(JavaScriptObject array)/*-{ return array.slice(); }-*/;

    public static native JavaScriptObject toJsObject(String field1, JavaScriptObject value1) /*-{
        var obj = $wnd.createPlainObject();
        obj[field1] = value1;
        return obj;
    }-*/;

    public static native JsDate createJsDate(double milliseconds)/*-{
        return $wnd.createPlainDateMillis(milliseconds);
    }-*/;

    public static native JsDate createJsDate(double milliseconds, String timeZone)/*-{
        return timeZone != null ? $wnd.moment.tz(milliseconds, timeZone).local(true).toDate() : $wnd.createPlainDateMillis(milliseconds);
    }-*/;

    public static native JsDate applyTimeZone(JsDate date, String timeZone)/*-{
        return timeZone != null ? $wnd.moment(date).tz(timeZone, true).toDate() : date;
    }-*/;

    public static native JsDate createJsDate()/*-{
        return $wnd.createPlainDateCurrent();
    }-*/;

    public static JsDate createJsDate(int year, int month, int date) {
        return createJsDate(year, month, date, 0, 0, 0, 0);
    }

    // a JS date of a day and a time - in UTC too -, a year below 100 as it is (getPlainYear)
    public static native JsDate createJsDate(int year, int month, int date, int hours, int minutes, int seconds, int milliseconds)/*-{
        var plainYear = @lsfusion.gwt.client.base.GwtClientUtils::getPlainYear(I)(year);
        var jsDate = $wnd.createPlainDateTime(plainYear, month, date, hours, minutes, seconds, milliseconds);
        if (plainYear != year)
            jsDate.setFullYear(year);
        return jsDate;
    }-*/;

    public static native JsDate createJsUTCDate(int year, int month, int date, int hours, int minutes, int seconds, int milliseconds)/*-{
        var plainYear = @lsfusion.gwt.client.base.GwtClientUtils::getPlainYear(I)(year);
        var jsDate = $wnd.createPlainDateTimeUTC(plainYear, month, date, hours, minutes, seconds, milliseconds);
        if (plainYear != year)
            jsDate.setUTCFullYear(year);
        return jsDate;
    }-*/;
    // ... the year JS's Date is given: it takes one below 100 for one of the 1900s, so such a date is made 400 years later
    // - the same calendar -, and its year set back, as moment makes one
    private static int getPlainYear(int year) {
        return year >= 0 && year < 100 ? year + 400 : year;
    }
    public static native int getUTCYear(JsDate date)/*-{
        return date.getUTCFullYear();
    }-*/;
    public static native int getUTCMonth(JsDate date)/*-{
        return date.getUTCMonth();
    }-*/;
    public static native int getUTCDate(JsDate date)/*-{
        return date.getUTCDate();
    }-*/;
    public static native int getUTCHours(JsDate date)/*-{
        return date.getUTCHours();
    }-*/;
    public static native int getUTCMinutes(JsDate date)/*-{
        return date.getUTCMinutes();
    }-*/;
    public static native int getUTCSeconds(JsDate date)/*-{
        return date.getUTCSeconds();
    }-*/;
    public static native int getUTCMilliseconds(JsDate date)/*-{
        return date.getUTCMilliseconds();
    }-*/;

    public static native String getClientTimeZone()/*-{
        return $wnd.getClientDateTimeFormat().timeZone;
    }-*/;


    public static native JavaScriptObject sortArray(JavaScriptObject array, String sortField, boolean reverseOrder)/*-{
        return array.sort(function (a, b) {
            return reverseOrder ? b[sortField] - a[sortField] : a[sortField] - b[sortField];
        });
    }-*/;

    public static native int javaScriptObjectHashCode(JavaScriptObject object)/*-{
        var hash = 0;
        var str = JSON.stringify(object);
        for (var j = 0, len = str.length; j < len; j++) {
            hash = (hash << 5) - hash + str.charCodeAt(j);
            hash |= 0; // Convert to 32bit integer
        }
        return hash;
    }-*/;

    public static native int javaScriptObjectAllFieldsHashCode(JavaScriptObject object)/*-{
        var keys = Object.keys(object).filter(function (objectKey) { return !objectKey.startsWith('#') });
        var hash = 0;
        for (var i = 0; i < keys.length; i++) {
            var key = keys[i];
            hash += @GwtClientUtils::javaScriptObjectHashCode(*)(key) ^ @GwtClientUtils::javaScriptObjectHashCode(*)(object[key]);
        }
        return hash;
    }-*/;

    public static native boolean plainEquals(JavaScriptObject object1, JavaScriptObject object2, JsArrayString ignoreFields)/*-{
        return $wnd.plainEquals(object1, object2, ignoreFields);
    }-*/;

    public static native boolean jsDateEquals(JavaScriptObject date1, JavaScriptObject date2)/*-{
        return $wnd.jsDateEquals(date1, date2);
    }-*/;

    public static native void registerServiceWorker(Consumer<JavaScriptObject> onMessage, JavaScriptObject message)/*-{
        $wnd.registerServiceWorker(function (message) {
            onMessage.@java.util.function.Consumer::accept(*)(message);
        }, message);
    }-*/;

    public static native String subscribePushManager(String publicKey, Consumer<String> onSubscribe)/*-{
        $wnd.subscribePushManager(publicKey, function (subscription) {
            onSubscribe.@java.util.function.Consumer::accept(*)(subscription);
        });
    }-*/;

    public static native String unsubscribePushManager()/*-{
        $wnd.unsubscribePushManager();
    }-*/;

    public static native void openBroadcastChannel(String channelName, BiConsumer<JavaScriptObject, String> onMessage)/*-{
        $wnd.openBroadcastChannel(channelName, function (broadcastChannel, message) {
            onMessage.@java.util.function.BiConsumer::accept(*)(broadcastChannel, message);
        });
    }-*/;
    public static native void postBroadcastChannelMessage(JavaScriptObject channel, String message)/*-{
        $wnd.postBroadcastChannelMessage(channel, message);
    }-*/;

    public static native void requestPushNotificationPermissions()/*-{
        $wnd.requestPushNotificationPermissions();
    }-*/;

    public static native boolean isFunctionContainsArguments(JavaScriptObject fn)/*-{
        var str = fn.toString().replace(/\/\*[\s\S]*?\*\//g, '')
            .replace(/\/\/(.)*\\/g, '')
            .replace(/{[\s\S]*}/, '')
            .replace(/=>/g, '')
            .trim();

        return str.substring(str.indexOf("(") + 1, str.length - 1).length > 0;
    }-*/;

    public static native JavaScriptObject jsonParse(String value)/*-{
        try {
            if(value == null)
                return null;
            return JSON.parse(value);
        } catch(e) {
            return {};
        }
    }-*/;

    public static native String jsonStringify(JavaScriptObject value)/*-{
        try {
            if(value == null)
                return null;
            return JSON.stringify(value);
        } catch(e) {
            return "{}";
        }
    }-*/;

    public static native void consoleError(String error)/*-{
        console.error(error);
    }-*/;

    public static void fireOnContextmenu(Element element) {
        fireMouseEvent(element, "contextmenu");
    }

    public static void fireOnMouseDown(Element element) {
        fireMouseEvent(element, "mousedown");
    }

    public static native void fireMouseEvent(Element element, String event)/*-{
        element.dispatchEvent(new MouseEvent(event));
    }-*/;

    public static native void setOnMouseDown(Element element, Consumer<NativeEvent> run)/*-{
        element.onmousedown = function(event) {
            run.@Consumer::accept(*)(event);
        }
    }-*/;

    public static native void setOnClick(Element element, Consumer<NativeEvent> run)/*-{
        element.onclick = function(event) {
            run.@Consumer::accept(*)(event);
        }
    }-*/;

    // should be used only once for elements that don't have widgets
    public static void setEventListener(Element element, int eventID, com.google.gwt.user.client.EventListener listener) {
        DOM.sinkEvents(element, eventID);
        assert DOM.getEventListener(element) == null;
        DOM.setEventListener(element, listener);
    }

    private static String showIfVisible = "showIfVisible";
    public static void setShowIfVisible(Widget widget, boolean visible) {
        widget.getElement().setAttribute(showIfVisible, String.valueOf(visible));
        updateVisibility(widget);
    }

    private static String gridVisible = "gridVisible";
    public static void setGridVisible(Widget widget, boolean visible) {
        widget.getElement().setAttribute(gridVisible, String.valueOf(visible));
        updateVisibility(widget);
    }

    private static void updateVisibility(Widget widget) {
        widget.setVisible(isVisible(widget, showIfVisible) && isVisible(widget, gridVisible));
    }

    private static boolean isVisible(Widget widget, String key) {
        String value = widget.getElement().getAttribute(key);
        return isRedundantString(value) || Boolean.parseBoolean(value);
    }

    // the lines of a single-line value (a column's values copied from a grid or a spreadsheet) are separate values: they
    // are joined by the separator, the empty ones skipped; a multi-line value keeps them in one
    public static String escapeSeparator(String value, GCompare compare, boolean multiLine) {
        if (value != null) {
            if (!multiLine && compare.escapeSeparator()) {
                StringBuilder values = new StringBuilder();
                for (String line : value.split("\r?\n")) {
                    if (!line.isEmpty()) {
                        if (values.length() > 0)
                            values.append(MainFrame.matchSearchSeparator);
                        values.append(escapeSeparator(line, compare, true));
                    }
                }
                return values.toString();
            }
            boolean isContainsOrMatch = (compare == GCompare.CONTAINS || compare == GCompare.MATCH);
            if (isContainsOrMatch)
                value = value.replace("\\", "\\\\");
            if (compare.escapeSeparator())
                value = value.replace(MainFrame.matchSearchSeparator, "\\" + MainFrame.matchSearchSeparator);
            if (isContainsOrMatch)
                value = value.replace("%", "\\%").replace("_", "\\_");
        }
        return value;
    }

    public static String getEventCaption(String keyEventCaption, String mouseEventCaption) {
        return keyEventCaption != null ? (mouseEventCaption != null ? (keyEventCaption + " / " + mouseEventCaption) : keyEventCaption) : mouseEventCaption;
    }

    // jQuery UI may fail to load (a dropped request, a stale cache): a modal window is then shown neither resizable nor
    // draggable rather than not shown, with the message or the error it holds (#2053)
    public static native void resizable(Element element, String handles, Consumer<NativeEvent> handler)/*-{
        if ($wnd.$ && $wnd.$.fn.resizable)
            $wnd.$(element).resizable({
                handles: handles,
                resize: function (event, ui) { handler.@Consumer::accept(*)(event); }
            });
    }-*/;

    public static native void draggable(Element element, String handle)/*-{
        if ($wnd.$ && $wnd.$.fn.draggable)
            $wnd.$(element).draggable({ handle: handle});
    }-*/;

    public static final native NodeList<Element> getElementsByClassName(String className) /*-{
        return $doc.getElementsByClassName(className);
    }-*/;

    public static native boolean containsHtmlTag(String value) /*-{
        return $wnd.containsHtmlTag(value) != null;
    }-*/;

    // markup that comes from data, in the rich text editor's formats only (utils.js)
    public static native String sanitizeHtml(String html) /*-{
        return $wnd.sanitizeRichText(html);
    }-*/;

    // the address to open by a value: in place of a script, an empty page
    public static native String sanitizeLinkUrl(String value) /*-{
        var link = $doc.createElement('a');
        link.href = value;
        return link.protocol === 'javascript:' ? 'about:blank' : value;
    }-*/;


    public static void initCaptionHtmlOrText(Element element, CaptionHtmlOrTextType type) {
        initCaptionHtmlOrText(element, type.getRenderer(), MainFrame.hasCapitalHyphensProblem && type.isWrap());
    }
    public static void initDataHtmlOrText(Element element, DataHtmlOrTextType type) {
        initDataHtmlOrText(element, type.getRenderer());
    }
    private static native void initCaptionHtmlOrText(Element element, JavaScriptObject renderer, boolean hasCapitalHyphensProblem) /*-{
        $wnd.initCaptionHtmlOrText(element, renderer, hasCapitalHyphensProblem);
    }-*/;
    public static native void initDataHtmlOrText(Element element, JavaScriptObject renderer) /*-{
        $wnd.initDataHtmlOrText(element, renderer);
    }-*/;
    // elements used in this set method should be created with initCaptionHtmlOrText
    public static native boolean setCaptionHtmlOrText(Element element, String value) /*-{
        $wnd.setCaptionHtmlOrText(element, value);
    }-*/;
    public static native boolean setCaptionNodeText(Node node, String value) /*-{
        $wnd.setCaptionNodeText(node, value);
    }-*/;
    public static native void setDataHtmlOrText(Element element, String value, boolean html) /*-{
        $wnd.setDataHtmlOrText(element, value, html);
    }-*/;
    public static void clearDataHtmlOrText(Element element, DataHtmlOrTextType type) {
        clearDataHtmlOrText(element, type.getRenderer());
    }
    private static native void clearDataHtmlOrText(Element element, JavaScriptObject renderer) /*-{
        $wnd.clearDataHtmlOrText(element, renderer);
    }-*/;

    public static native void setMask(Element element, JavaScriptObject options)/*-{
        $wnd.$(element).inputmask(options);
    }-*/;

    public static native void removeMask(Element element)/*-{
        $wnd.$(element).inputmask("remove");
    }-*/;

    public static native boolean isCompleteMask(Element element)/*-{
        return $wnd.$(element).inputmask("isComplete");
    }-*/;
    
    public static native String unmaskedValue(Element element)/*-{
        return $wnd.$(element).inputmask("unmaskedvalue");
    }-*/;

    public static native boolean hasProperty(JavaScriptObject object, String property)/*-{
        return !!object[property];
    }-*/;

    public static native JavaScriptObject getProperty(JavaScriptObject object, String property)/*-{
        return object[property];
    }-*/;

    public static native void setAttributeOrStyle(Element element, String attribute, String value)/*-{
        $wnd.setAttributeOrStyle(element, attribute, value);
    }-*/;
    public static native void removeAttributeOrStyle(Element element, String attribute) /*-{
        $wnd.removeAttributeOrStyle(element, attribute);
    }-*/;

    public static native void setSrc(Element element, String src) /*-{
        element.src = src;
    }-*/;

    public static native void setGlobalClassName (boolean set, String elementClass) /*-{
        $wnd.setGlobalClassName(set, elementClass);
    }-*/;

    public static native void addShowCollapsedContainerEvent(Element parent, String toggleElementSelector, String containerElementSelector, String collapsibleClass) /*-{
        $wnd.addShowCollapsedContainerEvent(parent, toggleElementSelector, containerElementSelector, collapsibleClass);
    }-*/;

    public static native void addGroupSeparatorEventListener(Element input)/*-{
        var preventDefaultMode = false; //alt+digit switches tab in browser in linux; F12 opens console - need to prevent it
        input.sequence = [];
        //F8 = 119; F12 = 123; CTRL + ] = 17 + 221;
        // Alt down + 0 [+ 0] + 2 + 9 + Alt up = 18 + 96 [+ 96] + 98 + 105 + 10018
        var targets = [[119], [123], [17, 221], [18, 96, 98, 105, 10018], [18, 96, 96, 98, 105, 10018]];
        input.addEventListener('keydown', function (e) {
            input.sequence.push(e.keyCode);
            checkSequence();
            if(e.keyCode === 18 || e.keyCode === 123)
                preventDefaultMode = true;
            if(preventDefaultMode)
                e.preventDefault();
        });
        input.addEventListener('keyup', function (e) {
            if(e.keyCode === 18 || e.keyCode === 123)
                preventDefaultMode = false;
            if(e.keyCode === 18) { //alt
                input.sequence.push(10000 + e.keyCode);
                checkSequence();
            }
        });

        function checkSequence() {
            if (input.sequence.length > 6) //max target length
                input.sequence.shift();

            for (var i = 0; i < targets.length; i++) {
                var target = targets[i];
                if(compareFromEnd(input.sequence, target)) {
                    var start = input.selectionStart;
                    var end = input.selectionEnd;
                    // paste U+001D (Group Separator)
                    var val = input.value;
                    input.value = val.slice(0, start) + '\u001D' + val.slice(end);
                    // move cursor
                    input.selectionStart = input.selectionEnd = start + 1;
                }
            }
        }

        function compareFromEnd(arr1, arr2) {
            var len1 = arr1.length;
            var len2 = arr2.length;
            if (len1 < len2) return false;
            for (var i = 0; i < len2; i++) {
                if (arr1[len1 - len2 + i] !== arr2[i]) {
                    return false;
                }
            }
            return true;
        }
    }-*/;

    public static native void setAttribute(JavaScriptObject elem, String attr, String value) /*-{
        elem[attr] = value;
    }-*/;

    public static native void setAttribute(JavaScriptObject elem, String attr, boolean value) /*-{
        elem[attr] = value;
    }-*/;

    public static native boolean hasAttribute(Element elem, String name) /*-{
        if (elem == null) return false;

        var ret = elem.getAttribute(name);
        if (!(ret === undefined || ret == null))
            return true;

        var children = elem.children;
        for (var i = 0; i < children.length; i++) {
            if (@GwtClientUtils::hasAttribute(Lcom/google/gwt/dom/client/Element;Ljava/lang/String;)(children[i], name)) {
                return true;
            }
        }

        return false;
    }-*/;

}

package lsfusion.gwt.client.base.jsni;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.Scheduler;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.form.object.GGroupObjectValue;

import static junit.framework.Assert.*;

// what the page gives the client and a GWT test, which runs without the page, has to give it itself - and what the
// client's GWT tests read and call its JS objects with
public final class JsniTestSupport {
    private JsniTestSupport() {
    }

    // the native maps remove a key through the window's jsMapDelete, which the page's static/js/utils.js defines
    public static native void installMapDelete() /*-{
        $wnd.jsMapDelete = function(map, key) { return map["delete"](key); };
    }-*/;

    // the page's setup, which the server writes into the page (main.jsp): none of its arguments here, so the client
    // takes its defaults - the images of the platform's buttons and the links to files are addressed from the page's
    // own URL
    public static native void installPageSetup() /*-{
        if (!$wnd.pageSetup)
            $wnd.pageSetup = {};
    }-*/;

    // the page's dates: static/js/utils.js makes a JS date of a day and a time - in UTC too - or of a moment
    // (createPlainDateTime, createPlainDateTimeUTC, createPlainDateMillis), and a date is parsed by the page's moment
    // library first - none here: one that parses nothing, so the date type parses by the GWT format it falls back to
    // (GDateType.parseDate)
    public static native void installDates() /*-{
        if (!$wnd.createPlainDateTime)
            $wnd.createPlainDateTime = function (year, month, date, hours, minutes, seconds, milliseconds) { return new Date(year, month, date, hours, minutes, seconds, milliseconds); };
        if (!$wnd.createPlainDateTimeUTC)
            $wnd.createPlainDateTimeUTC = function (year, month, date, hours, minutes, seconds, milliseconds) { return new Date(Date.UTC(year, month, date, hours, minutes, seconds, milliseconds)); };
        if (!$wnd.createPlainDateMillis)
            $wnd.createPlainDateMillis = function (millis) { return new Date(millis); };
        if (!$wnd.moment) {
            var invalid = { isValid: function () { return false; }, toMomentFormatString: function (pattern) { return pattern; } };
            $wnd.moment = function () { return invalid; };
        }
    }-*/;

    // HtmlUnit has no ResizeObserver: one that only remembers what it observes, and resize(element) plays the browser
    // telling every observer of the element that its size changed. A fresh one each time, so a test hears its own
    public static native void installResizeObserver() /*-{
        var observers = [];
        $wnd.ResizeObserver = function (callback) {
            this.callback = callback;
            this.targets = [];
            observers.push(this);
        };
        $wnd.ResizeObserver.prototype.observe = function (target) { // a target observed again stays one, as in a browser
            if (this.targets.indexOf(target) < 0)
                this.targets.push(target);
        };
        $wnd.ResizeObserver.prototype.unobserve = function (target) {
            var index = this.targets.indexOf(target);
            if (index >= 0)
                this.targets.splice(index, 1);
        };
        $wnd.ResizeObserver.observers = observers;
    }-*/;
    public static native void resize(com.google.gwt.dom.client.Element target) /*-{
        $wnd.ResizeObserver.observers.forEach(function (observer) {
            if (observer.targets.indexOf(target) >= 0)
                observer.callback([{ target: target }]);
        });
    }-*/;

    public static native JavaScriptObject field(JavaScriptObject object, String name) /*-{ return object[name]; }-*/;
    public static native boolean own(JavaScriptObject object, String name) /*-{ return Object.prototype.hasOwnProperty.call(object, name); }-*/;
    // compiled JSNI runs in the module's window; $wnd is the page's window
    public static native JavaScriptObject moduleWindow() /*-{ return window; }-*/;
    public static native JavaScriptObject pageWindow() /*-{ return $wnd; }-*/;
    // a batch begun through a controller, run being what its function does - the Promise it returns
    public static native JavaScriptObject batch(JavaScriptObject controller, Runnable run) /*-{
        return controller.batch(function () { run.@java.lang.Runnable::run()(); });
    }-*/;
    // what a Promise is resolved with, or the message it is rejected with - ' (cancelled)' appended where its Error says so
    public static native <T> void then(JavaScriptObject promise, java.util.function.Consumer<T> resolved, java.util.function.Consumer<String> rejected) /*-{
        var failed = function (error) {
            rejected.@java.util.function.Consumer::accept(*)(error.message + (error.cancelled ? ' (cancelled)' : ''));
        };
        var answered = function (value) {
            // HtmlUnit 2.55's resolve(otherPromise) returns the Promise itself without adopting its result.
            if (value != null && typeof value.then === 'function')
                value.then(answered, failed);
            else
                resolved.@java.util.function.Consumer::accept(*)(value);
        };
        promise.then(answered, failed);
    }-*/;
    public static native JavaScriptObject parse(String json) /*-{ return JSON.parse(json); }-*/;
    // run once what a queue defers (its flush) and the Promises that settles have run - a Promise settles in a microtask,
    // which runs after the deferred commands of one turn, so a deferred command, deferred again -; what it throws goes to
    // report, the test's reportUncaughtException, so that it fails that test, not, thrown again by the scheduler, the next
    public static void later(java.util.function.Consumer<Throwable> report, Runnable run) {
        Scheduler.get().scheduleDeferred(() -> Scheduler.get().scheduleDeferred(() -> {
            try {
                run.run();
            } catch (Throwable t) {
                report.accept(t);
            }
        }));
    }
    // a call of a controller's method - a member's, the form's -, given what the test gives
    public static native Object call(JavaScriptObject object, String method, Object... args) /*-{
        return object[method].apply(object, args);
    }-*/;
    // a window's controller keeps the navigator's own methods, without wrappers or inherited / hidden properties
    public static native JavaScriptObject navigatorController() /*-{
        var controller = Object.create({ inherited: function () {} });
        Object.defineProperty(controller, 'hidden', { value: function () {} });
        Object.defineProperty(controller, 'calls', { value: [] });
        ['exec', 'eval', 'evalAction', 'change', 'activate'].forEach(function (name) {
            controller[name] = function () {
                controller.calls.push({ method: name, args: Array.prototype.slice.call(arguments) });
                return controller.calls;
            };
        });
        return controller;
    }-*/;
    public static void assertNavigatorController(JavaScriptObject navigator, JavaScriptObject controller) {
        assertNotSame(navigator, controller);
        for (String method : new String[] {"exec", "eval", "evalAction", "change", "activate"}) {
            assertTrue(method + " must be an own method", own(controller, method));
            assertSame(method + " must not be wrapped", field(navigator, method), field(controller, method));
            assertSame(field(navigator, "calls"), call(controller, method, "Test.action", "value"));
            assertEquals("{\"method\":\"" + method + "\",\"args\":[\"Test.action\",\"value\"]}", lastNavigatorCall(navigator));
        }
        assertNull(field(controller, "inherited"));
        assertNull(field(controller, "hidden"));
        assertNull(field(controller, "calls"));
    }
    private static native String lastNavigatorCall(JavaScriptObject navigator) /*-{
        return JSON.stringify(navigator.calls[navigator.calls.length - 1]);
    }-*/;
    // the objects handle a view has of a row it does not draw - a lookup's (getValues)
    public static JavaScriptObject objects(GGroupObjectValue key) {
        JavaScriptObject handle = GwtClientUtils.newObject();
        GGroupObjectValue.setRowObjects(handle, key);
        return field(handle, "objects");
    }

    // stubs navigator.userActivation (Boolean.TRUE -> active, Boolean.FALSE -> inactive, null -> absent) for run
    public static native void withUserActivation(Boolean active, Runnable run) /*-{
        var nav = $wnd.navigator;
        var hadOwn = Object.prototype.hasOwnProperty.call(nav, 'userActivation');
        var prev = hadOwn ? Object.getOwnPropertyDescriptor(nav, 'userActivation') : null;
        var value = active == null ? undefined : { isActive: active.@java.lang.Boolean::booleanValue()() };
        Object.defineProperty(nav, 'userActivation', { value: value, configurable: true, writable: true });
        try {
            run.@java.lang.Runnable::run()();
        } finally {
            if (hadOwn)
                Object.defineProperty(nav, 'userActivation', prev);
            else
                delete nav.userActivation;
        }
    }-*/;

    // intercepts HTMLInputElement.click() on <input type="file"> while run executes and returns the last clicked input
    public static native com.google.gwt.dom.client.Element captureFileInputClick(Runnable run) /*-{
        var captured = null;
        var origClick = $wnd.HTMLInputElement.prototype.click;
        $wnd.HTMLInputElement.prototype.click = function () {
            if (this.type === 'file') {
                captured = this;
                return;
            }
            return origClick.apply(this, arguments);
        };
        try {
            run.@java.lang.Runnable::run()();
        } finally {
            $wnd.HTMLInputElement.prototype.click = origClick;
        }
        return captured;
    }-*/;
}

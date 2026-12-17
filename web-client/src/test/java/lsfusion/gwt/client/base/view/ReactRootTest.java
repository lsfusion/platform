package lsfusion.gwt.client.base.view;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.dom.client.Document;
import com.google.gwt.dom.client.Element;
import com.google.gwt.junit.client.GWTTestCase;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.RootPanel;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.jsni.JsniTestSupport;

// the store a ReactRoot hands its component's hooks, with no React drawing anything: the first push, which would draw
// the component, draws nothing while the root is not mounted, and every later one only tells the store's subscribers.
// And where it draws its component, by where its node is. And what a root dresses a host in, by the kind of host its
// owner places into (ReactRoot.Host), and that a host it hides hides what is in it
public class ReactRootTest extends GWTTestCase {
    @Override public String getModuleName() { return "lsfusion.gwt.main"; }

    @Override protected void gwtSetUp() { JsniTestSupport.installMapDelete(); }

    private static class NoPlacement implements ReactRoot.Placement {
        public void mount(String name, Element host, JavaScriptObject row, JavaScriptObject column) { fail("nothing is placed"); }
        public void unmount(String name, Element host, JavaScriptObject row) { fail("nothing is placed"); }
        public ReactRoot.Host getHost() { return new ReactRoot.PlainHost(); }
    }

    // every root marks the element it draws in, including one whose owner does not mark its panel
    public void testARootMarksTheElementItDrawsIn() {
        ReactRoot root = new ReactRoot("Component", JavaScriptObject.createObject(), new NoPlacement());
        Element element = Document.get().createDivElement();
        element.addClassName("panel");
        JavaScriptObject restore = installRootFactory();
        try {
            root.settle(element, false);
            assertTrue(element.hasClassName("panel-react"));
            assertTrue(element.hasClassName("panel"));
        } finally {
            root.unmount();
            GwtClientUtils.call(restore);
        }
    }

    // only the root is created: no data is pushed, so nothing asks React to draw a component
    private static native JavaScriptObject installRootFactory() /*-{
        var react = $wnd.React, reactDOM = $wnd.ReactDOM, lsfusion = $wnd.lsfusion;
        $wnd.React = {};
        $wnd.ReactDOM = { createRoot: function () { return { unmount: function () {} }; } };
        $wnd.lsfusion = { __installReactHooks: function () {}, custom: { get: function () { return function () {}; } } };
        return function () {
            $wnd.React = react;
            $wnd.ReactDOM = reactDOM;
            $wnd.lsfusion = lsfusion;
        };
    }-*/;

    // a component is drawn where its node is, asked as it is mounted and again as its form says a view was moved: in
    // a form's park nowhere, whatever holds the form;
    // inside a host that embeds what it holds as that host's, once however it is moved there, and taken out of it as
    // its node leaves the host; anywhere else in a React root of its own - which it keeps wherever its node goes next,
    // until it is unmounted. And in a root of its own in the form outside its park, a host holding the form or not
    public void testAComponentIsDrawnWhereItsNodeIs() {
        ReactRoot root = new ReactRoot("Component", JavaScriptObject.createObject(), new NoPlacement());
        Element plain = Document.get().createDivElement(), host = Document.get().createDivElement();
        Element inside = Document.get().createDivElement(), park = park(host);
        Element element = Document.get().createDivElement();
        host.appendChild(inside);
        JavaScriptObject restore = installRootFactory();
        try {
            JavaScriptObject said = sayWhatIsDrawn(host);
            root.updateData(snapshot(1));
            park.appendChild(element);
            root.settle(element, false);
            assertEquals("", joined(said));

            host.appendChild(element);
            root.settle();
            inside.appendChild(element);
            root.settle();
            assertEquals("add", joined(said));

            park.appendChild(element);
            root.settle();
            assertEquals("add,remove", joined(said));

            plain.appendChild(element);
            root.settle();
            host.appendChild(element);
            root.settle();
            park.appendChild(element);
            root.settle();
            assertEquals("add,remove,root,render", joined(said));

            root.unmount();
            root.unmount();
            assertEquals("add,remove,root,render,unmount", joined(said));

            host.appendChild(element);
            root.settle(element, false);
            root.unmount();
            assertEquals("add,remove,root,render,unmount,add,remove", joined(said));

            park.getParentElement().appendChild(element);
            root.settle(element, false);
            assertEquals("add,remove,root,render,unmount,add,remove,root,render", joined(said));
        } finally {
            root.unmount();
            GwtClientUtils.call(restore);
        }
    }

    // a form's park, in the form - here inside `outer`, as those of a form that a host holds are
    private static Element park(Element outer) {
        Element form = Document.get().createDivElement(), park = Document.get().createDivElement();
        outer.appendChild(form);
        form.appendChild(park);
        ReactRoot.setPark(form, park);
        return park;
    }

    // in a host that says no embedder - one given ownRoot - the component has a root of its own, whatever embeds above
    // that host, and keeps it while its node waits in the park and as a host that embeds takes it
    public void testAComponentHasARootOfItsOwnWhereItsHostSaysSo() {
        ReactRoot root = new ReactRoot("Component", JavaScriptObject.createObject(), new NoPlacement());
        Element host = Document.get().createDivElement(), ownRoot = Document.get().createDivElement();
        Element park = park(host), element = Document.get().createDivElement();
        host.appendChild(ownRoot);
        ownRoot.setPropertyObject("lsfEmbedder", null);
        JavaScriptObject restore = installRootFactory();
        try {
            JavaScriptObject said = sayWhatIsDrawn(host);
            root.updateData(snapshot(1));
            ownRoot.appendChild(element);
            root.settle(element, false);
            park.appendChild(element);
            root.settle();
            host.appendChild(element);
            root.settle();
            assertEquals("root,render", joined(said));
        } finally {
            root.unmount();
            GwtClientUtils.call(restore);
        }
    }

    // ... over the root factory, a React that says what is asked of it - a root made, drawn in and unmounted -, and
    // `host` made a host that embeds what it holds, saying what it is asked to draw and to take down
    private static native JavaScriptObject sayWhatIsDrawn(Element host) /*-{
        var said = [];
        $wnd.React.createElement = function (type, props) { return { type: type, props: props }; };
        $wnd.ReactDOM.createRoot = function () {
            said.push('root');
            return { render: function () { said.push('render'); }, unmount: function () { said.push('unmount'); } };
        };
        $wnd.lsfusion.__context = { Provider: {} };
        $wnd.lsfusion.__root = {};
        host.lsfEmbedder = { add: function () { said.push('add'); }, remove: function () { said.push('remove'); } };
        return said;
    }-*/;

    // #46: a listener that throws - a view's bucketOf, a selector - is its own error, logged where it is thrown, and
    // the listeners after it are told all the same, each reading the new snapshot. The first push tells no one, being
    // what draws the component; a push of the snapshot already there tells no one either; and one unsubscribed is not
    // told again
    public void testEveryListenerIsToldEvenAfterOneThrows() {
        ReactRoot root = new ReactRoot("NoSuchComponent", JavaScriptObject.createObject(), new NoPlacement());
        JavaScriptObject told = subscribeThreeTheMiddleThrowing(root);
        root.updateData(snapshot(1));
        assertEquals("", joined(told));

        JavaScriptObject errors = spyConsoleErrors();
        try {
            JavaScriptObject second = snapshot(2);
            root.updateData(second);
            assertEquals("first 2,third 2", joined(told));
            assertEquals(1, countMatching(errors, "a selector broke"));

            root.updateData(second);
            assertEquals("first 2,third 2", joined(told));

            unsubscribeFirst(told);
            root.updateData(snapshot(3));
            assertEquals("first 2,third 2,third 3", joined(told));
            assertEquals(2, countMatching(errors, "a selector broke"));
        } finally {
            restoreConsole(errors);
        }
    }

    private static native JavaScriptObject snapshot(int n) /*-{
        return { n: n };
    }-*/;

    // a projection its owner builds anew each time - the navigator window's, the forms window's - is shared with the
    // snapshot built last: an entry that did not change is the very object built before, and so is the array of
    // names that orders them, while an entry that changed is the new build; a build that changed nothing at all is the
    // snapshot already there
    public void testARebuiltSnapshotKeepsWhatDidNotChange() {
        JavaScriptObject first = ReactRoot.reuse(null, built("b"));

        JavaScriptObject second = ReactRoot.reuse(first, built("B"));
        assertNotSame(first, second);
        assertSame(entry(first, "a"), entry(second, "a"));
        assertNotSame(entry(first, "b"), entry(second, "b"));
        assertEquals("B", text(entry(second, "b"), "caption"));
        assertSame(JsniTestSupport.field(first, "order"), JsniTestSupport.field(second, "order"));

        assertSame(second, ReactRoot.reuse(second, built("B")));
    }

    // ... and a build whose keys are other ones, or an array of another length, is new even where every value it
    // carries is one the last snapshot has: a key with no value, a hole in an array
    public void testARebuiltSnapshotOfOtherKeysIsNew() {
        JavaScriptObject a = keyed("a");
        assertNotSame(a, ReactRoot.reuse(a, keyed("b")));

        JavaScriptObject one = names(1);
        assertNotSame(one, ReactRoot.reuse(one, names(2)));
    }

    // ... and only an array and a plain object are what their keys say. Anything else is a value of its own, the one
    // it answers for itself (valueOf). A date carries its moment in no key: it is the last snapshot's only where it
    // is the same moment - the page's date, as the platform's dates are, or one of the client's own window
    public void testARebuiltSnapshotTakesAnotherDate() {
        for (int window = 0; window < 2; window++) {
            boolean ofPage = window == 1;
            JavaScriptObject january = dated(1, ofPage);
            assertSame(january, ReactRoot.reuse(january, dated(1, ofPage)));
            JavaScriptObject february = ReactRoot.reuse(january, dated(2, ofPage));
            assertNotSame(january, february);
            assertEquals(1, month(february));
        }
    }
    private static native JavaScriptObject dated(int month, boolean ofPage) /*-{
        var time = new Date(2026, month - 1, 1).getTime();
        return { value: ofPage ? new $wnd.Date(time) : new Date(time) };
    }-*/;
    private static native int month(JavaScriptObject dated) /*-{ return dated.value.getMonth(); }-*/;

    // ... as is any object that answers a value for itself, not a date alone: the last snapshot's where it is of the
    // same class and answers the same, whatever its fields say - and two of different classes are not the same by
    // answering the same
    public void testARebuiltSnapshotTakesAnotherValueOfAnObject() {
        JavaScriptObject one = valued(1, 0, false);
        assertSame(one, ReactRoot.reuse(one, valued(1, 5, false)));
        JavaScriptObject two = ReactRoot.reuse(one, valued(2, 0, false));
        assertNotSame(one, two);
        assertEquals(2, answer(two));
        JavaScriptObject other = ReactRoot.reuse(one, valued(1, 0, true));
        assertNotSame(one, other);
        assertEquals(-1, answer(other));
    }
    // an object of a class that answers `value` for itself, or of another one, which answers the same of a field of
    // its own
    private static native JavaScriptObject valued(int value, int field, boolean other) /*-{
        var classes = $wnd.uiValuedClasses;
        if (!classes) {
            var Valued = function (value, field) { this.value = value; this.field = field; };
            Valued.prototype.valueOf = function () { return this.value; };
            var Other = function (value) { this.other = value; };
            Other.prototype.valueOf = function () { return this.other; };
            classes = $wnd.uiValuedClasses = { Valued: Valued, Other: Other };
        }
        return { value: other ? new classes.Other(value) : new classes.Valued(value, field) };
    }-*/;
    // what the object answers, or -1 of the other class's
    private static native int answer(JavaScriptObject valued) /*-{
        return 'other' in valued.value ? -1 : valued.value.valueOf();
    }-*/;

    // ... and an object that answers nothing for itself - an object of the client's own, as the key a row carries
    // (GGroupObjectValue.setRowObjects) - is what it is, not what its fields say: another one is taken, never looked
    // into, and the last one's fields are not put into it
    public void testARebuiltSnapshotTakesAnotherObjectOfTheClients() {
        Handle last = new Handle(names(1)), next = new Handle(names(1));
        JavaScriptObject row = held(last);
        assertSame(row, ReactRoot.reuse(row, held(last)));
        JavaScriptObject rebuilt = ReactRoot.reuse(row, held(next));
        assertNotSame(row, rebuilt);
        assertSame(next, holder(rebuilt));
        assertNotSame(last.names, next.names);
    }
    private static class Handle {
        final JavaScriptObject names;
        Handle(JavaScriptObject names) { this.names = names; }
    }
    private static native JavaScriptObject held(Handle handle) /*-{ return { objects: handle, caption: 'a' }; }-*/;
    private static native Handle holder(JavaScriptObject row) /*-{ return row.objects; }-*/;

    // ... while a plain object is one whichever window made it - a JSON the client parsed, an object a script of the
    // page built - and with no prototype at all
    public void testARebuiltSnapshotKeepsAPlainObjectOfAnyWindow() {
        for (int kind = 0; kind < 3; kind++)
            for (int nextKind = 0; nextKind < 3; nextKind++) {
                JavaScriptObject last = plain(kind, "a");
                assertSame(last, ReactRoot.reuse(last, plain(nextKind, "a")));
                JavaScriptObject changed = ReactRoot.reuse(last, plain(nextKind, "b"));
                assertNotSame(last, changed);
                assertSame(JsniTestSupport.field(last, "kept"), JsniTestSupport.field(changed, "kept"));
            }
    }
    private static native JavaScriptObject plain(int kind, String caption) /*-{
        var make = function () { return kind === 0 ? {} : kind === 1 ? new $wnd.Object() : Object.create(null); };
        var object = make(), kept = make(), list = kind === 1 ? new $wnd.Array() : [];
        list.push('x');
        kept.list = list;
        object.caption = caption;
        object.kept = kept;
        return object;
    }-*/;

    private static native JavaScriptObject keyed(String key) /*-{
        var data = {};
        data[key] = undefined;
        return data;
    }-*/;
    // an array of `length`: 'a', and holes after it
    private static native JavaScriptObject names(int length) /*-{
        var names = ['a'];
        names.length = length;
        return { names: names };
    }-*/;

    // two entries in their order, the second one's caption given, the first one naming the second as its child
    private static native JavaScriptObject built(String caption) /*-{
        return { order: ['a', 'b'], byName: { a: { name: 'a', caption: 'A', children: ['b'] },
                                              b: { name: 'b', caption: caption, children: [] } } };
    }-*/;
    private static native JavaScriptObject entry(JavaScriptObject data, String name) /*-{ return data.byName[name]; }-*/;

    // each listener told writes down its name and the snapshot it reads then; the list keeps the first one's
    // unsubscribe
    private static native JavaScriptObject subscribeThreeTheMiddleThrowing(ReactRoot root) /*-{
        var told = [], store = root.@lsfusion.gwt.client.base.view.ReactRoot::store;
        told.unsubscribeFirst = store.subscribe(function () { told.push('first ' + store.getSnapshot().n); });
        store.subscribe(function () { throw new Error('a selector broke'); });
        store.subscribe(function () { told.push('third ' + store.getSnapshot().n); });
        return told;
    }-*/;
    private static native void unsubscribeFirst(JavaScriptObject told) /*-{ told.unsubscribeFirst(); }-*/;
    private static native String joined(JavaScriptObject told) /*-{ return told.join(','); }-*/;

    private static native JavaScriptObject spyConsoleErrors() /*-{
        var log = [], original = $wnd.console.error;
        $wnd.console.error = function () { log.push(Array.prototype.join.call(arguments, ' ')); };
        log.restore = function () { $wnd.console.error = original; };
        return log;
    }-*/;
    private static native void restoreConsole(JavaScriptObject log) /*-{ log.restore(); }-*/;
    private static native int countMatching(JavaScriptObject log, String part) /*-{
        return log.filter(function (message) { return message.indexOf(part) >= 0; }).length;
    }-*/;

    // a host a view of the platform's is put into is marked so: the class the layout fills it by, merged with the
    // component's own - asked at every render, so a class that changes keeps the mark -, and the name it holds
    public void testAHostAViewGoesIntoIsMarked() {
        ReactRoot.Host host = new ReactRoot.MarkedHost();
        JavaScriptObject panel = host.props("BOX(o)", "panel"), wide = host.props("BOX(o)", "panel panel-wide");
        assertEquals("lsf-platform panel", text(panel, "className"));
        assertEquals("lsf-platform panel panel-wide", text(wide, "className"));
        assertEquals("BOX(o)", text(wide, "data-lsf-sid"));
        assertEquals("lsf-platform", text(host.props("x", null), "className")); // no class of its own: still marked
    }

    // ... and one a component lays out itself is left as it rendered it: its own class, and no name
    public void testAHostTheComponentLaysOutIsLeftAsItIs() {
        ReactRoot.Host host = new ReactRoot.PlainHost();
        JavaScriptObject menu = host.props("Sale.sales", "menu-main");
        assertEquals("menu-main", text(menu, "className"));
        assertFalse(has(menu, "data-lsf-sid"));
        assertFalse(has(host.props("Sale.sales", null), "className")); // no class given: none, not a null one
    }

    // ... and a view in a host the component hides - <Platform> puts `hidden` on it while the entry of what it holds
    // says so - is not shown, as one the platform hides is not: the platform does not hide a view a React view places,
    // so what it takes only from a view that is shown - a key of a filter group's widget - goes with the host
    public void testAViewInAHostTheComponentHidesIsNotShown() {
        FlowPanel host = new FlowPanel(); // the host a <Platform> renders, the view of the platform's put into it
        Label view = new Label("view");
        host.add(view);
        RootPanel.get().add(host);
        try {
            assertTrue(GwtClientUtils.isShowing(view));
            host.getElement().setAttribute("hidden", "");
            assertFalse(GwtClientUtils.isShowing(view));
            host.getElement().removeAttribute("hidden");
            assertTrue(GwtClientUtils.isShowing(view));
        } finally {
            RootPanel.get().remove(host);
        }
    }

    private static native String text(JavaScriptObject object, String name) /*-{ return object[name]; }-*/;
    private static native boolean has(JavaScriptObject object, String name) /*-{ return name in object; }-*/;
}

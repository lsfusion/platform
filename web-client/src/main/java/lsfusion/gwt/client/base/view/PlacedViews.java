package lsfusion.gwt.client.base.view;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.dom.client.Document;
import com.google.gwt.dom.client.Element;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.jsni.NativeHashMap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// the bookkeeping behind <Platform name/>: a component renders a host node, and the platform moves its own view into
// it. Six owners do this - a form container's platform-drawn children, a navigator window's buttons, the forms
// window's forms, the log window's messages, the navigator's windows and a group's per-row renderers - and they differ
// only in what a key means and what moving costs.
// Everything else is the same every time, and getting it slightly different in each copy is what this exists to stop:
//
//   - a host asked for a view that does not exist YET is remembered, not refused: React renders a host once and never
//     offers the same ref again, so giving up would leave the place empty for good
//   - the FIRST host of a name keeps it, so a second cannot be left silently empty
//   - a placement that can never work says so in the host itself, not only in the console
//   - cleanup is the exact inverse of mount, so React's mount->cleanup->mount cannot strand a view
//   - a host the component resizes is said to the owner: GWT hears nothing of a size CSS gives, and a view that measures
//     itself - a grid, a pivot's chart, a map - would keep the size it had until the page itself is resized
public class PlacedViews<K> {

    // a placement that can never work, in the owner's own words. The page gets the short form - it sits inside the
    // host, where there is no room to explain - and the console the whole reason
    public static class Problem {
        public final String shown;
        public final String logged;

        public Problem(String shown, String logged) {
            this.shown = shown;
            this.logged = logged;
        }

        // said in the host and in the console
        public void show(Element host) {
            GwtClientUtils.showCustomViewError(host, shown);
            GwtClientUtils.logCustomViewError(logged);
        }
    }

    // what only the owner knows: whether a name names anything, how to move the view, where it waits, and where the
    // entry of a name is in what the owner projects
    public interface Views<K> {
        // null if the name is fine
        Problem problem(K name);

        // move the platform's view into the host. false when there is nothing to move YET - the host keeps waiting
        boolean place(K name, Element host);

        // take the view back out of wherever it is
        void park(K name);

        // the host the view is in changed size: the view measures itself again, as when a split's border is dragged
        default void resized(K name) {
        }

        // the entry the name keys in the data the owner projects, which hides the host while it says `hidden`
        // (ReactRoot.Placement.entryOf): the field of that name, unless the owner keeps its entries elsewhere
        default JavaScriptObject entryOf(JavaScriptObject data, String name) {
            return GwtClientUtils.getOwnField(data, name);
        }
    }

    private final Views<K> views;

    // a host comes and goes only through addHost / removeHost, which watch its size while it is here
    private final NativeHashMap<K, Element> hosts = new NativeHashMap<>();  // where a view was asked for, moved or not
    private final NativeHashMap<K, Element> filled = new NativeHashMap<>(); // where one actually sits
    // ... and the names each host in `hosts` was asked for, which a host that changed size is told by: a table that
    // places the platform's cells in its rows has thousands of hosts, each told of once as it is drawn. Usually one
    // name, but a component may give one element to several <Platform>s (their refs merged), and each is told
    private final NativeHashMap<Element, ArrayList<K>> hostNames = new NativeHashMap<>();
    // the hosts that asked for a name another host already had. React renders the same <Platform> until its own props
    // change, so a host refused here is never offered again - and a component that stops rendering the one that WON
    // would leave the view parked with a place for it still on the screen. Kept in order: the eldest asks first
    private final Map<K, List<Element>> refused = new HashMap<>();
    // watches the size of the hosts in `hosts`. Made with the first of them: an owner whose component places nothing
    // needs none
    private JavaScriptObject resizes;

    public PlacedViews(Views<K> views) {
        this.views = views;
    }

    // the Placement of a React root whose <Platform>s place only this owner's views: they mount and unmount straight
    // here, and the owner says only what its hosts are dressed in - and, through its views, where the entry of a name
    // is. A form container keys and shows more than that, so its root has a placement of its own
    public static ReactRoot.Placement placement(PlacedViews<String> placed, ReactRoot.Host kind) {
        return new ReactRoot.Placement() {
            @Override
            public void mount(String name, Element host, JavaScriptObject row, JavaScriptObject column) {
                if (row != null || !GwtClientUtils.isUndefinedOrNull(column))
                    new Problem("'" + name + "' takes no row and no column",
                            "'" + name + "' is placed whole: its <Platform> is given no row and no column").show(host);
                else
                    placed.mount(name, host);
            }

            @Override
            public void unmount(String name, Element host, JavaScriptObject row) {
                if (row != null)
                    GwtClientUtils.clearCustomViewError(host);
                else
                    placed.unmount(name, host);
            }

            @Override
            public ReactRoot.Host getHost() {
                return kind;
            }

            @Override
            public JavaScriptObject entryOf(JavaScriptObject data, String name) {
                return placed.views.entryOf(data, name);
            }
        };
    }

    public boolean mount(K name, Element host) {
        Problem problem = views.problem(name);
        if (problem != null) {
            problem.show(host);
            return false;
        }

        Element asked = hosts.get(name);
        if (asked != null && asked != host) {
            refused.computeIfAbsent(name, key -> new ArrayList<>()).add(host);
            reportDuplicate(name.toString(), host);
            return false;
        }

        addHost(name, host);
        tryPlace(name, host);
        return true;
    }

    // true when this host was OURS - the one mount accepted - whether or not it ever got a view. That is the pair of
    // mount's own answer, and it is what an owner needs: a host that was still waiting when the component took it away
    // has stopped asking just as surely as one that was holding the view
    public boolean unmount(K name, Element host) {
        boolean ours = hosts.get(name) == host;
        if (ours) // the component took the host away, so nothing waits for it any more
            removeHost(name);
        else
            forget(name, host);

        if (filled.get(name) == host) {
            filled.remove(name);
            views.park(name);
        } else
            GwtClientUtils.clearCustomViewError(host); // a host that never got a view may be holding the diagnostic instead

        // the view is back in the park by now, so a host that was refused while this one held the name can take it -
        // and takes it whether or not this host ever got the view, since either way the name is free
        if (ours)
            takeOver(name);

        return ours;
    }

    // the host that had the name is gone. The eldest host that asked for it meanwhile takes it, if it is still in the
    // document - a component that removed both in one render leaves nothing to take over, and a host React has thrown
    // away is not one of ours to fill
    private void takeOver(K name) {
        List<Element> asked = refused.get(name);
        if (asked == null)
            return;

        while (!asked.isEmpty()) {
            Element next = asked.remove(0);
            if (GwtClientUtils.isInDocument(next)) {
                GwtClientUtils.clearCustomViewError(next); // it has been holding "already placed by another <Platform>"
                mount(name, next);
                break;
            }
        }
        if (asked.isEmpty())
            refused.remove(name);
    }

    // a host that asked and was refused, and that the component has now taken away: it is not waiting any more
    private void forget(K name, Element host) {
        List<Element> asked = refused.get(name);
        if (asked != null && asked.remove(host) && asked.isEmpty())
            refused.remove(name);
    }


    // the diagnostic keeps the name JSX used, even when placement is keyed by a row and a property
    private static void reportDuplicate(String name, Element host) {
        GwtClientUtils.showCustomViewError(host, "'" + name + "' is already placed by another <Platform>");
        GwtClientUtils.logCustomViewError("'" + name + "' is placed by more than one <Platform>; the first keeps it");
    }

    // whether a host holds this name - with the view in it, or waiting for it: what the owner tells the server is
    // placed
    public boolean isHeld(K name) {
        return hosts.get(name) != null;
    }

    // whatever exists now goes into the host that has been waiting for it
    public void retryPending() {
        hosts.foreachEntry(this::tryPlace);
    }

    // a row renderer arrives independently of the others: only its own host has anything new to place
    public void retryPending(K key) {
        Element host = hosts.get(key);
        if (host != null)
            tryPlace(key, host);
    }

    // the template form: the view REPLACED the <Platform:name> element instead of being put inside a host, so there is
    // no host to remember and no cleanup to run - the place is consumed and only comes back when the template is
    // redrawn. It is recorded here all the same, so that parkAll below sees every placement, however it was made
    public boolean consumePlace(K name) {
        if (filled.get(name) != null) // already placed, by either protocol - the first one keeps it
            return false;

        filled.put(name, PLACE_CONSUMED);
        return true;
    }

    // a marker, not a node anyone uses: the map has to hold SOMETHING for a consumed place, and a null value would
    // read as "absent" and let the view be placed a second time
    private static final Element PLACE_CONSUMED = Document.get().createDivElement();

    // everything goes back where it waits, so the next render starts clean without losing a view
    public void parkAll() {
        filled.foreachKey(views::park);
        filled.clear();
    }

    // the whole tree this belonged to is gone: every host and every placement with it
    public void reset() {
        ArrayList<K> keys = new ArrayList<>();
        hosts.foreachKey(keys::add);
        keys.forEach(this::removeHost);
        filled.clear();
        refused.clear();
    }

    // the view this name stood for is no longer placed. `mayReturn` says whether the HOST is kept waiting for it -
    // an element the selection took out of the window, or a child a SHOWIF dropped, comes back, and React never
    // re-offers an unchanged ref, so forgetting the host would leave the place empty for good. A closed form does not
    // come back, and its host must not be reused by whatever takes its name next
    public void viewRemoved(K name, boolean mayReturn) {
        filled.remove(name);
        if (!mayReturn)
            removeHost(name);
    }

    // a host changed size - what the browser says after the layout: the view in it, if one is, is told
    private void resized(Element host) {
        ArrayList<K> names = hostNames.get(host);
        if (names != null)
            for (K name : names)
                if (filled.get(name) == host)
                    views.resized(name);
    }

    // the host is watched while any name holds it: a second <Platform> given the same element taken away leaves the
    // first one's view still told
    private void addHost(K name, Element host) {
        hosts.put(name, host);
        ArrayList<K> names = hostNames.get(host);
        if (names == null) {
            names = new ArrayList<>();
            hostNames.put(host, names);
            observe(host);
        }
        if (!names.contains(name)) // the same host mounted again for its name
            names.add(name);
    }

    private void removeHost(K name) {
        Element host = hosts.remove(name);
        if (host != null) {
            ArrayList<K> names = hostNames.get(host);
            names.remove(name);
            if (names.isEmpty()) {
                hostNames.remove(host);
                unobserve(host);
            }
        }
    }

    private native void observe(Element host)/*-{
        var resizes = this.@lsfusion.gwt.client.base.view.PlacedViews::resizes;
        if (!resizes) {
            var placed = this;
            resizes = this.@lsfusion.gwt.client.base.view.PlacedViews::resizes = new $wnd.ResizeObserver(function (entries) {
                entries.forEach(function (entry) {
                    placed.@lsfusion.gwt.client.base.view.PlacedViews::resized(Lcom/google/gwt/dom/client/Element;)(entry.target);
                });
            });
        }
        resizes.observe(host);
    }-*/;

    private native void unobserve(Element host)/*-{
        this.@lsfusion.gwt.client.base.view.PlacedViews::resizes.unobserve(host);
    }-*/;

    private void tryPlace(K name, Element host) {
        if (filled.get(name) != null) // already sitting there
            return;

        if (views.place(name, host))
            filled.put(name, host);
    }
}

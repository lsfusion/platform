// lsFusion custom-JS registry — platform-vendored, loaded BEFORE compiled bundles and before GWT (negative onWebClientInit order).
// Compiled web/.compiled/*.js bundles call register(name, impl); the GWT client resolves names registry-first with a
// window[name] fallback (so legacy hand-written globals keep working). One namespace shared with the CUSTOM REACT hooks.
// Public surface: lsfusion.custom.register / lsfusion.custom.get. The entry map is closure-local; collision
// diagnostics are exposed non-enumerably (lsfusion.custom.diagnostics) for debugging, not as API.
(function () {
    var ns = window.lsfusion || (window.lsfusion = {});
    if (ns.custom && ns.custom.register) return; // idempotent (defensive: don't clobber if already installed)
    var entries = Object.create(null);
    var diagnostics = [];
    ns.custom = {
        // register a compiled export under its public name. kind is optional (the .lsf call site supplies the
        // expected kind at resolve time); duplicate names are a hard error (auto-load order across bundles is unstable).
        register: function (name, impl, kind) {
            if (name in entries) {
                if (entries[name].impl === impl) return; // the same impl re-registered (e.g. a bundle loaded twice) — harmless
                throw new Error("lsfusion.custom: duplicate registry name '" + name + "'");
            }
            if (window[name] !== undefined && window[name] !== impl) {
                // legacy global with the same name exists and differs — lsFusion resolvers (registry-first) will see
                // the compiled impl while direct window[name] readers keep the legacy one; must be LOUD, not silent.
                var msg = "lsfusion.custom: collision — '" + name + "' exists both as a window global and a compiled registration (registry wins for lsFusion, window stays for direct readers)";
                diagnostics.push(msg);
                console.warn(msg);
            }
            entries[name] = { impl: impl, kind: kind };
            if (window[name] === undefined) window[name] = impl; // back-compat alias (don't overwrite an existing global)
        },
        // whether a name is registered as a React component: what tells a component from a classic render function
        // where one name can be either - the CUSTOM of a property, of an object group
        isReactView: function (name) {
            return name in entries && entries[name].kind === 'reactView';
        },
        // resolve registry-first; expectedKind is a soft, call-site-supplied check (registration kind is optional).
        get: function (name, expectedKind) {
            var e = entries[name];
            if (e) {
                if (expectedKind && e.kind && e.kind !== expectedKind)
                    throw new Error("lsfusion.custom: '" + name + "' is kind " + e.kind + ", used as " + expectedKind);
                return e.impl;
            }
            return undefined; // caller falls back to window[name]
        }
    };
    Object.defineProperty(ns.custom, 'diagnostics', { value: diagnostics }); // internal (non-enumerable)

    // the node the React component of a property's CUSTOM is drawn in, inside a cell the platform draws
    // (ReactCellRenderer): mounted as it comes into the page and unmounted as it leaves it - a custom element, since
    // nothing tells a cell that its row or its column is gone: a grid takes them out of the DOM, and a cell is no
    // widget. A node that is only moved - a <Platform> placing the cell's view, a grid putting its rows in another
    // order - is taken out and put back at once, so it is unmounted only if it is still out once that is over; put
    // back, it is asked where it is drawn again, a place of a view's or the park being where it may be now
    // (ReactRoot.settle)
    ns.__createReactCellHost = function (mount, unmount) {
        var tag = 'lsfusion-react-cell';
        if (!window.customElements.get(tag)) {
            function CellHost() { return Reflect.construct(HTMLElement, [], CellHost); }
            CellHost.prototype = Object.create(HTMLElement.prototype);
            CellHost.prototype.constructor = CellHost;
            CellHost.prototype.connectedCallback = function () {
                this.pendingUnmount = false;
                this.mountView();
            };
            CellHost.prototype.disconnectedCallback = function () {
                var host = this;
                host.pendingUnmount = true;
                Promise.resolve().then(function () {
                    if (host.pendingUnmount && !host.isConnected) {
                        host.pendingUnmount = false;
                        host.unmountView();
                    }
                });
            };
            window.customElements.define(tag, CellHost);
        }
        var host = document.createElement(tag);
        host.style.display = 'block';
        host.mountView = mount;
        host.unmountView = unmount;
        return host;
    };
})();

// CUSTOM REACT hooks + <List>, on the same window.lsfusion namespace. DEFINED here (this script loads before any
// compiled bundle), but INSTALLED lazily — by each compiled bundle's preamble (esbuild banner -> __installReactHooks)
// right before the bundle body runs, and by ReactRoot.prepare at mount for a hand-written global that gets
// no preamble. That ordering is what lets a bundle alias a helper at module TOP — `const List = window.lsfusion.List;`
// — and still bind to the FINAL window.React: an app may override React at a less-negative before-system order (after
// this script but before the bundles / the form), so we must NOT capture React eagerly here. Idempotent; the first
// caller wins. This is the ONLY copy of the install logic; the GWT client calls it, it does not duplicate it.
(function () {
    var ns = window.lsfusion || (window.lsfusion = {});
    if (ns.__installReactHooks) return; // idempotent (defensive: don't redefine)
    ns.__installReactHooks = function () {
        if (ns.__context) return;
        var React = window.React;
        if (!React) return; // eager path may run before React loads (defensive: it is a before-system resource, so normally present)
        var Ctx = React.createContext(null);
        Object.defineProperty(ns, '__context', { value: Ctx }); // internal (non-enumerable)
        // what a component throwing while it renders leaves behind. React tears its whole root down on an uncaught
        // error, so without this a window drawn by a component goes blank with only a stack in the console - and for
        // the forms window that is the whole application, since the open forms sit parked and hidden. The reason goes
        // where the window is instead, the way a placement mistake already says its own reason there.
        // A class component because that is the only thing React lets catch a render error, and written this way
        // because the registry is plain ES5 and has no build step.
        function Boundary(props) {
            React.Component.call(this, props);
            this.state = { failed: null, data: props.data };
        }
        Boundary.prototype = Object.create(React.Component.prototype);
        Boundary.prototype.constructor = Boundary;
        Boundary.getDerivedStateFromError = function (error) { return { failed: error }; };
        // a failure is about THIS data and not about the component: the next projection is a new attempt, so the
        // window comes back as soon as the application state that broke it changes. Without this one throw would
        // leave the window reading its own error for the rest of the session - and for the forms window that is
        // every open form, unreachable until the page is reloaded
        Boundary.getDerivedStateFromProps = function (props, state) {
            if (props.data === state.data)
                return null;
            return { failed: null, data: props.data };
        };
        Boundary.prototype.componentDidCatch = function (error) {
            window.console.error("lsFusion custom view: '" + this.props.name + "' threw while drawing", error);
        };
        Boundary.prototype.render = function () {
            if (!this.state.failed)
                return this.props.children;
            return React.createElement('span', { className: 'lsf-view-error' },
                                       "lsFusion: '" + this.props.name + "' failed to draw: " + this.state.failed);
        };
        Object.defineProperty(ns, '__boundary', { value: Boundary }); // internal (non-enumerable)
        // the data and the controller of whatever root the component is mounted under - these know nothing about forms
        ns.useData = function (selector) {
            var store = React.useContext(Ctx).store;
            var select = selector || function (s) { return s; };
            return React.useSyncExternalStore(store.subscribe, function () { return select(store.getSnapshot()); });
        };
        ns.useController = function () { return React.useContext(Ctx).controller; };
        // the platform's OWN root component, mounted once. It READS the projection out of the store instead of having it pushed
        // by a second root.render, and that is what makes a change one React pass: the notification queues this root
        // together with every selector subscriber, and React renders them in one go - whereas a root.render scheduled
        // beside the notification is a second pass it cannot coalesce, the two being on different lanes.
        // props.data stays the primary contract: this root re-renders on every change and builds the component a new
        // props object, so a component that subscribes to nothing is still redrawn. The boundary sits here too, with
        // the same data, so a component that throws still leaves its reason in the window
        var Root = function (props) {
            var data = ns.useData();
            // the owner is told when the tree is there and when it goes, by React, which alone knows: a tree drawn in
            // another view's (ReactRoot.settle) goes when that view takes its place away. A layout effect: its
            // cleanup runs before the cleanups of what the tree holds - the hosts' refs
            var view = React.useContext(Ctx).view;
            React.useLayoutEffect(function () {
                view.drawn();
                return view.gone;
            }, [view]);
            return React.createElement(ns.__boundary, { name: props.name, data: data },
                React.createElement(props.component, { data: data, controller: props.controller }));
        };
        Object.defineProperty(ns, '__root', { value: Root }); // internal (non-enumerable)
        // an image the platform projected - a property of an image class, an icon of a navigator element or of an
        // action. The platform emits either an address or a ready element (a font icon has no address at all), and
        // the two are told apart by the leading '<', which an address never has - so one component draws both, and
        // no view has to inject platform markup itself.
        var markupElement = function (props) {
            return React.createElement('span', { className: (props.className ? props.className + ' ' : '') + 'html-or-text-is-html',
                                                 style: Object.assign({ maxWidth: '100%' }, props.style), // a large markup is no wider than the view's place for it
                                                 dangerouslySetInnerHTML: { __html: window.sanitizeHtml(props.value) } });
        };
        ns.Image = function (props) {
            var value = props.value;
            if (!value) return null;
            if (value.charAt(0) === '<')
                return markupElement(props);
            return React.createElement('img', { src: value, className: props.className, style: props.style,
                                                alt: props.alt || '' });
        };
        // a caption the platform computed. Like an image it is "html or text": a plain caption is a string, but a
        // caption the platform built is markup, and printing that as text shows the markup itself. Markup is told
        // from text by the platform's OWN rule (containsHtmlTag - a tag ANYWHERE in the value), not by a leading '<'
        // as an image is: an image is an address or an element, while a caption can carry a tag in the middle of it,
        // so the leading-'<' test would print such a caption as its own source
        ns.Caption = function (props) {
            var value = props.value;
            if (!value) return null;
            if (window.containsHtmlTag(value))
                return markupElement(props);
            return React.createElement('span', { className: props.className, style: props.style }, value);
        };
        // the crossing BACK to the platform. <Platform name/> marks where a DESIGN child with a view of its own goes -
        // `custom = NULL`, NOCUSTOM, or a custom of its own:
        // the platform MOVES that child's real GWT view into the host node on mount and back to its park node on
        // cleanup. The host renders NO React children into its node, ever: the moment React owns a child of that node it
        // can wipe the foreign GWT DOM - what it embeds (below) are portals, drawn in nodes of the platform's. Cleanup
        // is the exact inverse of mount, so StrictMode's mount->cleanup->mount cannot stack
        // duplicates. The GWT view stays logically attached throughout, so no onUnload/onLoad fires.
        // usePlatform(name[, { row, column, className, ownRoot }]) -> the props of a host, to spread onto an element the component
        // ALREADY renders, so no placeholder node exists at all: the ref that mounts the platform-drawn child into it,
        // what the root dresses a host in, and, while the child's entry says so, `hidden`. `name` is whatever the root
        // it is mounted under names the thing being placed: for a form container, a component's DESIGN identifier, or a
        // property's name as the view has it - o.note, the path of its entry -; the canonical name of an element for a
        // navigator window. pass `row` for a platform-drawn grid property: the name is the property's, as a panel one's
        // is - o.qty - and the row says which of its per-row renderers, so the same name legitimately has one host per
        // row. Pass the row object out of the projected data (or its `objects`) - a key string cannot be resolved back
        // to a row. What a host is dressed in is the root's (its view's `host`, ReactRoot.Host): a form container's, the
        // forms window's and the window layout's are marked as holding one of the platform's views - the lsf-platform class
        // the layout styles a host by, and data-lsf-sid a stylesheet addresses it by -, merged with the className the component
        // gives it; the navigator's and the log's are left as the component rendered them. Props of the host's OWN, not
        // something written into the DOM behind React's back: a className is React's, and the render that changes it
        // rewrites the whole class attribute, which took every mark written there with it. So the component hands its
        // class HERE, not to the element after the spread, where it would replace the merged one While the entry the
        // name keys in the root's data says `hidden` - a platform-drawn child's entry: its SHOWIF, or a container's
        // above it - the host is `hidden` too, and stays: a child no host places is not read, SHOWIF and all, so it
        // would never come back. The root's view says which entry a name keys: a component's descriptor under that
        // name; a form container's platform-drawn panel property's under its integration name, on its group's node; a
        // navigator window's NOCUSTOM element's under its canonical name in byName - hidden by its SHOWIF; the window
        // layout's window entry under its canonical name in byName - hidden by HIDE WINDOW or nothing to draw.
        // Not a row's host: what hides a per-row renderer is its column
        var unsubscribed = function () { return function () {}; }; // a root with no store: nothing is ever hidden
        // WHAT A HOST EMBEDS: the React components the platform draws inside the view the host holds - the cell of a
        // property's CUSTOM, the rows of a group's, the view of a react container or of another component -, each a
        // portal of the host into the node the platform keeps for it, in place of a React root of its own
        // (ReactRoot.settle). They are the host's `children` as React sees them, and none is a child of the host's
        // node, which stays the platform's. The embedder is what such a node finds above it (lsfEmbedder), to be
        // drawn by and to leave; however many find one: a grid placed whole has a cell in every row.
        // A portal's events are React's as they reach the portal's node, which is inside the platform's view, so a
        // handler of the component runs before the platform's own handling of the cell around it, as it does in a
        // root of its own.
        // While React is committing - it runs a host's ref, which is where the platform moves a view in or out -
        // what leaves a host is taken out of the tree as that commit ends, and cannot be any sooner; at any other
        // time at once, so that what the platform does next - closing the form, drawing in the node again - finds
        // the component gone.
        // A host given `ownRoot` embeds nothing, and says so to what it holds - no embedder, where a host of its
        // view's would have one: a component there has a root of its own, as one no view places, and keeps it,
        // mounted, with its state, while it waits in the form's park for a place. No context or boundary of the
        // view around the host reaches it
        var committing = 0;
        var makeEmbedder = function (setChanges) {
            // the list the host draws is made as the host is drawn, once for all that came and left since: a grid
            // placed whole brings a cell after a cell, and a list made for each would be the square of them
            var portals = new Map(), made = 0, changes = 0, drawn = EMPTY, drawnChanges = 0;
            var changed = function () { setChanges(++changes); };
            return {
                drawn: function () {
                    if (drawnChanges !== changes) {
                        drawn = [];
                        portals.forEach(function (portal) { drawn.push(portal); });
                        drawnChanges = changes;
                    }
                    return drawn;
                },
                add: function (element, view) {
                    portals.set(element, window.ReactDOM.createPortal(view, element, 'embedded' + made++));
                    changed();
                },
                remove: function (element) {
                    if (!portals['delete'](element))
                        return;
                    if (committing)
                        changed();
                    else
                        window.ReactDOM.flushSync(changed);
                }
            };
        };
        ns.usePlatform = function (name, options) {
            var context = React.useContext(Ctx);
            // a <Platform> only means anything under the root the platform mounted: a component rendering one into a
            // React root of its own has no way to reach the platform, and used to find that out as a TypeError on
            // `view`
            var view = context ? context.view : null;
            var store = context ? context.store : null;
            var row = options ? options.row : undefined;
            // ... and the column, of a property grouped in COLUMNS, which has a renderer per row and column
            var column = options ? options.column : undefined;
            var className = options ? options.className : undefined;
            var ownRoot = options ? !!options.ownRoot : false;
            var unmount = React.useRef(null); // the ref callback is handed null on detach, so what mount returned is remembered here
            // what the host embeds, where the root's hosts embed at all - a form view's (ReactRoot.Placement.embeds)
            var changes = React.useState(0), embedding = React.useRef(null);
            var embedder = embedding.current || (embedding.current = view && view.embeds ? makeEmbedder(changes[1]) : null);
            // a name is what a <Platform> IS, and the platform has the same words for a template place without one -
            // without this the name arrives as the string "undefined" and is reported as something that is not a form.
            // Said from INSIDE the callback, and after the hooks above, because the count of hooks a component calls
            // may not change between renders: a <Platform> whose name arrives later would otherwise break the component
            var nameless = name === undefined || name === null || name === '';
            // a name is a name whatever it was written as: the platform keeps its views in a Map, whose keys are
            // type-strict, and `name={8}` for the form the projection calls "8" would otherwise find nothing
            var named = nameless ? null : String(name);
            // the column it names, read once, by the platform, as its placement reads it (view.columnOf): its handle,
            // one object per column, which mount is given and the host is kept by while it names the same column,
            // whatever names it; one that names none goes to mount as `false`, which names none, not read again
            var placed = view && !nameless && column != null ? view.columnOf(named, column) : null;
            var placedColumn = column == null ? column : placed != null ? placed : false;
            // subscribed whatever the host holds: the count of hooks a component calls may not change between renders
            var hidden = React.useSyncExternalStore(store ? store.subscribe : unsubscribed, function () {
                var data = store && !nameless && row == null ? store.getSnapshot() : null;
                var entry = data ? view.entryOf(data, named) : null;
                return !!(entry && entry.hidden === true);
            });
            var ref = React.useCallback(function (host) {
                if (!view) {
                    if (host) window.console.error("lsFusion custom view: a <Platform> is outside the view the platform draws, so nothing can be placed in it");
                    return;
                }
                if (nameless) {
                    if (host) window.console.error("lsFusion custom view: a <Platform> has no name, so nothing will ever be placed in it");
                    return;
                }
                // what the platform moves in or out in these calls finds its place by the node above it, at once
                committing++;
                try {
                    if (unmount.current) { unmount.current(); unmount.current = null; }
                    if (host) {
                        if (embedder)
                            host.lsfEmbedder = ownRoot ? null : embedder;
                        unmount.current = view.mount(named, host, row, placedColumn);
                    }
                } finally {
                    committing--;
                }
                if (host) {
                    // whether this host is in the page can only be told after the commit: React hands the ref while it
                    // renders, and a portal's container is appended by an effect, which runs later. Two frames, because
                    // effects run before the first paint of that commit - anything appended there is in by the second -
                    // and the host is checked only if its placement still stands, so a mount that was undone
                    // meanwhile is not judged on a node nobody is waiting for
                    var unmountHost = unmount.current;
                    if (window.requestAnimationFrame)
                        window.requestAnimationFrame(function () {
                            window.requestAnimationFrame(function () {
                                if (unmount.current !== unmountHost || host.isConnected) return;
                                unmount.current = null; // first: taking the view out draws at once (makeEmbedder), which may call the ref
                                unmountHost();
                                window.console.error("lsFusion custom view: '" + named + "' was placed in a <Platform> that is not in the page, so nothing put there would be seen; the place is given up and the view goes back to waiting");
                            });
                        });
                }
            }, [view, named, ownRoot, row ? row.objects || row : null,
                placedColumn == null ? null : placedColumn]);
            // by the row's own handle: the row object is rebuilt whenever its values change, but keeps its `objects`,
            // which is the row's identity - its key alone is not:
            // rows of two groups may have one key, and a host handed another row with the same key has to be placed
            // again, if only to say the row is not its group's
            // a host that names nothing places nothing, so it is dressed as holding nothing either: the component's class
            var host = view && !nameless ? view.host(named, className) : { className: className };
            host.ref = ref;
            if (hidden)
                host.hidden = true;
            var embedded = embedder ? embedder.drawn() : EMPTY;
            if (embedded.length)
                host.children = embedded;
            return host;
        };
        // <Platform name row column className style/> is usePlatform on a <div> of its own: the same props, the same dress
        ns.Platform = function (props) {
            var host = ns.usePlatform(props.name, props);
            host.style = props.style;
            return React.createElement('div', host);
        };
        // useShown(name, shown): whether the view shows a container it draws itself - a page of a tab strip it draws,
        // a section it folds. The server reads what is inside a container the view draws as long as the view says
        // nothing, as it reads a shown one; told it is not shown, it reads nothing inside it - a platform-drawn child
        // placed there included, host or no host -, as it reads nothing of a tab page that is not active. So it is
        // called where it stays mounted while the container comes and goes - the strip, not the page -, and unmounted
        // it leaves the container shown again, the server's default. `shown` left out is true. Its SHOWIF is the
        // form's, and the container's entry says only that (`hidden`)
        ns.useShown = function (name, shown) {
            var context = React.useContext(Ctx);
            var view = context ? context.view : null;
            var named = name === undefined || name === null || name === '' ? null : String(name);
            var showing = shown === undefined || !!shown;
            React.useEffect(function () {
                if (!view) {
                    window.console.error("lsFusion custom view: useShown is outside the view the platform draws, so it has no container to show or hide");
                    return undefined;
                }
                if (named === null) {
                    window.console.error("lsFusion custom view: useShown has no name, so it shows or hides no container");
                    return undefined;
                }
                view.show(named, showing);
                return function () { view.show(named, true); };
            }, [view, named, showing]);
        };
        // useVisible(): whether the view is on screen - the element its root is mounted in is displayed: in the page,
        // with nothing above it under a display:none, which is how the platform hides a view without taking it down -
        // in a tab that is not selected, in a collapsed container or a popup one that is closed, under a SHOWIF, in a
        // form in a background tab or one the forms window does not place. The component stays mounted all the while,
        // and what it does on its own - a timer, a request, an animation - goes on while nobody sees what it draws:
        // that is what this is for, and the component is drawn again when it changes. Not whether the view is scrolled
        // into sight. Two observers for a root, however many of its components ask, and only while one does: an
        // element that stops being displayed is resized to nothing and leaves the sight, one displayed again is resized
        // to its own size and comes into it - the second is all a root of no size of its own gives -, so either is
        // when to look again: a root of no size out of sight gives neither, and is looked at again when it comes into
        // sight. While none asks nothing watches the root, so it is looked at whenever it is asked about
        var displays = new WeakMap(); // the element a root is mounted in -> { visible, listeners, observers }
        var isDisplayed = function (element) { return element.getClientRects().length > 0; };
        var displayOf = function (element) {
            var display = displays.get(element);
            if (!display)
                displays.set(element, display = { visible: true, listeners: new Set(), observers: null });
            if (!display.observers)
                display.visible = isDisplayed(element);
            return display;
        };
        ns.useVisible = function () {
            var context = React.useContext(Ctx);
            var element = context ? context.element : null;
            var subscribe = React.useCallback(function (listener) {
                if (!element)
                    return function () {};
                var display = displayOf(element);
                display.listeners.add(listener);
                if (!display.observers) {
                    var look = function () {
                        var visible = isDisplayed(element);
                        if (visible !== display.visible) {
                            display.visible = visible;
                            display.listeners.forEach(function (told) { told(); });
                        }
                    };
                    display.observers = [new window.ResizeObserver(look), new window.IntersectionObserver(look)];
                    display.observers.forEach(function (observer) { observer.observe(element); });
                }
                return function () {
                    display.listeners['delete'](listener);
                    if (!display.listeners.size) {
                        display.observers.forEach(function (observer) { observer.disconnect(); });
                        display.observers = null;
                    }
                };
            }, [element]);
            React.useEffect(function () {
                if (!element)
                    window.console.error("lsFusion custom view: useVisible is outside the view the platform draws, so it has no view to say anything of");
            }, [element]);
            return React.useSyncExternalStore(subscribe, function () { return element ? displayOf(element).visible : true; });
        };
        // A platform-drawn child's caption / image is NOT the platform's to draw - it is handed to React in its own entry, under the
        // name the child is placed by: a container's or any other component's is data[componentSID], a property's -
        // panel or table - is data.<group>[integrationSID] (data[integrationSID] for the empty group), where its value
        // would be if React drew it; an ACTION has none, its caption and image being its buttons' face. The component names each child
        // it wants and draws that caption itself; a container is not iterated for you, so a child no <Platform>
        // mentions is not shown.

        // one row of a <List>, read out of the root's own store by the group's name and the row's key, so that a change
        // of one row's values redraws that row alone
        var RowWrapper = React.memo(function (p) {
            var row = ns.useData(function (s) { var g = nodeOf(s, p.group); var bk = g && g.byKey; return bk ? bk[p.rowKey] : null; });
            // a key the group does not hold - a row removed (about to unmount), or a subset naming a row that is not
            // there: either way no null row reaches the component
            if (row == null) return null;
            var rowProps = {};
            var pass = p.pass;
            if (pass) for (var pk in pass) rowProps[pk] = pass[pk];
            rowProps.row = row; rowProps.rowKey = p.rowKey; rowProps.index = p.index;
            return React.createElement(p.component, rowProps);
        });
        var isGroupName = function (group) { return group !== undefined && group !== null && group !== ''; };
        // the node a rows helper reads: the group's, by its name; given no group, what the view is given itself - the
        // component of a group's CUSTOM is given its group's node, and names no group
        var nodeOf = function (snapshot, group) {
            return snapshot ? (isGroupName(group) ? snapshot[group] : snapshot) : null;
        };
        // the node's `keys`, or undefined where this view does not draw the group's rows. Only an ARRAY is the rows':
        // where they are drawn elsewhere a panel property may take the name (FormView.getReservedNodeNames), and its
        // entry is an object
        var rowKeysOf = function (snapshot, group) {
            var g = nodeOf(snapshot, group);
            return g && Array.isArray(g.keys) ? g.keys : undefined;
        };
        // A group's rows are projected into the container that draws THEM, and nowhere else: a view that holds only a
        // panel property of the group has a node without rows, and a view that holds nothing of it has no node at all.
        // Whether a view draws a group's rows is the form's design, not its data, so a rows helper asked for rows that
        // are not here is a mistake in the view rather than a state to draw: it throws, and the view's boundary shows
        // the reason in its place and in the console. Asked after the helper's hooks, whose count may not change.
        // The rows are drawn here exactly when the node carries the array `keys`, however many there are: a group with
        // no rows right now has `keys` = [], not no `keys` (rowKeysOf).
        var checkRowsDrawn = function (name, example, group, drawn) {
            if (!drawn)
                throw new Error(isGroupName(group) ? name + " is given the group '" + group + "', whose rows this view does not draw"
                        : name + " is given no group, so it has no rows to draw: name the group, as " + example);
        };
        // <List group="o" component={Row} [keys={subset}]/>: the rows of a group, each through a memoized wrapper bound
        // to that one row. They are read out of the root's OWN store by the group's name - what BucketScope reads too -
        // and not out of whatever object the view hands over, so nothing about the node is a condition: the order is
        // the group's `keys`, or `keys` given here, which draws only those rows, in that order
        ns.List = function (props) {
            var comp = props.component || props.children;
            var group = props.group;
            var drawn = ns.useData(function (s) { return rowKeysOf(s, group); });
            var keys = props.keys || drawn || EMPTY;
            var pass = null, deps = [keys, comp, group], pk = [];
            for (var k in props) if (k !== 'group' && k !== 'keys' && k !== 'component' && k !== 'children') pk.push(k);
            pk.sort();
            for (var pi = 0; pi < pk.length; pi++) { (pass || (pass = {}))[pk[pi]] = props[pk[pi]]; deps.push(pk[pi]); deps.push(props[pk[pi]]); }
            var rows = React.useMemo(function () {
                return keys.map(function (rowKey, index) {
                    return React.createElement(RowWrapper, { key: rowKey, group: group, rowKey: rowKey, index: index, component: comp, pass: pass });
                });
            }, deps);
            checkRowsDrawn('<List>', 'group="o"', group, drawn !== undefined);
            return rows;
        };
        // useSeekOnScroll(group[, options]) -> (row) => ref callback. The native grid's scroll pact
        // (DataGrid.checkSelectedRowVisible), ported to a custom card view: while the CURRENT row is on screen,
        // scrolling seeks NOTHING; when it leaves, it is reseated on the visible edge it left through - first visible
        // when it left above, last visible when it left below. Since the key window is a contiguous stretch of one
        // linear order, moving current is also what pulls the next page, so the rows (and their <Platform> editors)
        // follow.
        //   const seekRef = useSeekOnScroll('b', { enabled: follow });
        //   <div key={row.key} ref={seekRef(row)} ...>
        // As with <List>, a group's CUSTOM already has the group's node, so it names no group.
        // The other half of the pact, also the grid's: a current moved from OUTSIDE (a click elsewhere, a programmatic
        // seek) is scrolled INTO view instead of being re-seeked away; and on a window shift the current - the row just
        // sought, or the one moved in - holds its on-screen position (the scroller is corrected by exactly the shift).
        // The pact rests on the grid's own geometry contract, the DEVELOPER's to keep: the page must hold more rows
        // than the viewport can show (PAGESIZE), or the scroller starves at a loaded edge, as the grid itself would.
        // "On screen" is threshold-based (60% of a row's HEIGHT by default), a deliberate hysteresis for tall cards
        // where the native grid's touch-the-border rule would churn current on every pixel of clipping - and the height
        // alone, so a row wider than the box (a table scrolled sideways) counts as the grid's row does.
        // The current row must be drawn: a row says nothing of its place among the rows read, so the hook knows where
        // the current one is only by its element.
        // ONE hook per scrolling element: two instances above one scroller would fight over its correction.
        // The scroller is the view's OWN: the hook writes its position and leases its scroll anchoring away, so the
        // search for it ends at the element the view's root is mounted in - every box outside it belongs to
        // something else (a platform container, a box another view shares, the page, a portal's) - and rows that
        // scroll only there leave the hook inert. It says so once in the console until it works in a box of its own
        // or starts anew.
        // options (React_rendering.md#seek-on-scroll): enabled (true), threshold (0.6), inset ({top, bottom} px),
        // settle (250ms), onSeek(row). Only `enabled` and the group start the hook anew: the rest is read as the last
        // commit left it, when needed.
        ns.useSeekOnScroll = function (group, options) {
            var opts = options || {};
            var enabled = opts.enabled == null ? true : !!opts.enabled;
            var context = React.useContext(Ctx);
            var store = context && context.store;
            // whether the group's rows are drawn here, not the rows themselves - a change of the rows does not redraw the
            // hook's owner (BucketScope asks the same)
            var drawn = React.useSyncExternalStore(store ? store.subscribe : unsubscribed, function () {
                return rowKeysOf(store && store.getSnapshot(), group) !== undefined;
            });
            var st = React.useRef(null);
            var owner = st.current || (st.current = { refs: new Map(), opts: null, active: null });
            if (owner.active) owner.active.rebase();
            // A render React discards must not change the options a scroll or a request in flight uses.
            React.useLayoutEffect(function () { owner.opts = opts; });

            // A frame of the old tracking must not run after the commit that turns it off or changes the group.
            React.useLayoutEffect(function () {
                if (!enabled) return undefined;
                var root = context && context.element; // the element the root is mounted in: nothing above it is ours
                var node, current, asked, anchor, lastScroll, observed, raf, settle;
                var flight = false, shift = false, needsReveal = false, resized = false, measure = false;
                var scrolling = false, saidInert = false;

                // The browser may already have a notice ready when tracking stops. No pending continuation
                // of this run may cross into the next one.
                var whileActive = function (fn) {
                    return function () { if (owner.active === active) fn(); };
                };

                // Watch the nearest box set to scroll the row even while the rows fit: it may shrink without the root
                // changing size. Only to tell what scrolls them outside the view do we look past the root. `path` gets
                // every box set to scroll on the way, past the one that scrolls the rows (any may take the scrolling
                // over), with its style.
                var boxesOf = function (el, root, path) {
                    var boxes = {};
                    if (!el || (root && !root.contains(el))) return boxes;
                    while (el !== root && (el = el.parentElement)) {
                        var css = getComputedStyle(el), y = css.overflowY;
                        if (y !== 'auto' && y !== 'scroll') continue;
                        if (path) path.set(el, css);
                        if (!boxes.box) boxes.box = el;
                        // While the rows fit that box, an outer one may be scrolling them.
                        if (!boxes.scroller && el.scrollHeight > el.clientHeight) {
                            boxes.scroller = el;
                            if (!path) break;
                        }
                    }
                    return boxes;
                };
                var inert = function (el) {
                    if (saidInert) return;
                    // Only a current with no scroller of the view's own is in doubt. A hook outside the view and
                    // an edge row outside the current's box are always mistakes.
                    if (el) {
                        // If the rows fit, the page may just have moved the whole view. Start at the row: a portal's
                        // box can clip the current well inside the window.
                        var sc = boxesOf(el).scroller, rows = edges();
                        var height = rows.last.el.getBoundingClientRect().bottom - rows.first.el.getBoundingClientRect().top;
                        if (height <= (sc ? sc.clientHeight : window.innerHeight)) return;
                    }
                    saidInert = true;
                    window.console.error("lsFusion custom view: useSeekOnScroll does nothing here: " + (root
                        ? "the rows do not scroll inside the element this view is drawn in - what scrolls them is outside it"
                          + " (a platform container, a box shared with another view, the page, a portal's box), and nothing"
                          + " outside that element is this view's to move. Give the rows a scrolling box of the view's own"
                        : "it is outside the view the platform draws, so it has no scrolling of that view to follow"));
                };
                // the part of the page the rows are seen in: the scroller's client box - not the strip of its horizontal
                // scrollbar - less the inset the view's own sticky header and footer cover
                var sightOf = function (scroller) {
                    var inset = owner.opts.inset || {};
                    var top = scroller.getBoundingClientRect().top + scroller.clientTop;
                    return { top: top + (inset.top || 0), bottom: top + scroller.clientHeight - (inset.bottom || 0) };
                };
                var inSight = function (el, sight) { // some of the row shows, and at least the threshold's share of it
                    var r = el.getBoundingClientRect();
                    var seen = Math.min(r.bottom, sight.bottom) - Math.max(r.top, sight.top);
                    var threshold = owner.opts.threshold == null ? 0.6 : owner.opts.threshold;
                    return seen > 0 && seen / (r.bottom - r.top) >= threshold;
                };
                var precedes = function (a, b) { // reading order = DOM order
                    return a.compareDocumentPosition(b) & Node.DOCUMENT_POSITION_FOLLOWING;
                };
                var edges = function (sight) {
                    var first = null, last = null;
                    owner.refs.forEach(function (held) {
                        if (sight ? !inSight(held.el, sight) : !isDisplayed(held.el)) return;
                        if (!first || precedes(held.el, first.el)) first = held;
                        if (!last || precedes(last.el, held.el)) last = held;
                    });
                    return { first: first, last: last };
                };
                // the element's LAYOUT position inside the scroller: rect difference + scrollTop cancels the scrolling out,
                // so it changes only when the content above it changes - exactly the shift the correction must undo.
                var layoutTop = function (scroller, el) {
                    return el.getBoundingClientRect().top - scroller.getBoundingClientRect().top + scroller.scrollTop;
                };
                // the anchor is ONE invariant: this row, at this layout position, in this scroller (whose own anchoring is
                // leased away while ours holds). Dropping it restores what the lease took. It holds the row by its KEY and
                // reads the element when it corrects: a view may draw the row anew under the same key.
                var dropAnchor = function () {
                    if (anchor) { anchor.scroller.style.overflowAnchor = anchor.prevOverflowAnchor; anchor = null; }
                };
                var setAnchor = function (key, el, scroller) {
                    // Until we seek or show a row here, a portal may still draw the edge outside the current's box
                    // at every measure.
                    saidInert = false;
                    if (!anchor || anchor.scroller !== scroller) {
                        dropAnchor();
                        anchor = { scroller: scroller, prevOverflowAnchor: scroller.style.overflowAnchor };
                        // OURS is the only anchoring here: the browser's own would correct the same removal a second
                        // time (measured: overshooting the scroller to 0 and killing the scroll entirely)
                        scroller.style.overflowAnchor = 'none';
                    }
                    anchor.key = key;
                    anchor.top = layoutTop(scroller, el);
                    anchor.scrollTop = scroller.scrollTop;
                };
                // With scroll-behavior: smooth, assigning scrollTop would leave the row out of place until the
                // animation ended, and its steps would look like the user's scroll.
                var setScrollTop = function (scroller, top) {
                    scroller.scrollTo({ top: top, behavior: 'instant' });
                    return scroller.scrollTop;
                };
                // A shorter window can clamp the box and send its scroll event before the next frame callback. A box
                // starts from where it was seen - an outer one may stand past a header -, a box never seen from the top.
                var userScrolled = function (sc) {
                    if (!sc || !lastScroll) return false;
                    var top = lastScroll.get(sc) || 0;
                    return sc.scrollTop !== Math.max(0, Math.min(top, sc.scrollHeight - sc.clientHeight));
                };
                var compensate = function (cur, scroller) {
                    if (!anchor) return;
                    // A row no longer among the rows read has no position to keep.
                    if (!node.byKey[anchor.key]) { dropAnchor(); return; }
                    var held = owner.refs.get(anchor.key), el = held && held.el;
                    if (!el || !el.isConnected) return;
                    // A filter can leave too few rows to overflow the box. The box holds a row still among them
                    // for when the others return, unless another box takes over the scrolling, even on a resize alone.
                    var sc = anchor.scroller, next = held === cur ? scroller : boxesOf(el, root).scroller;
                    if (next ? next !== sc : !sc.contains(el)) { dropAnchor(); return; }
                    if (!shift) return;
                    var top = layoutTop(sc, el), delta = top - anchor.top;
                    // the browser may already have clamped the scroll to fit a shorter window: correct from where the
                    // eye left the row in the old window then; otherwise from where the scroll is - a scroll since is the
                    // user's, and stays
                    var now = sc.scrollTop, clamped = now < anchor.scrollTop && now >= sc.scrollHeight - sc.clientHeight - 1;
                    anchor.scrollTop = delta !== 0 ? setScrollTop(sc, (clamped ? anchor.scrollTop : now) + delta) : now;
                    if (anchor.scrollTop !== now) {
                        saidInert = false;
                        lastScroll.set(sc, anchor.scrollTop); // our own write: its scroll event is not the user's
                    }
                    anchor.top = top;
                };
                // a shift that came while no correction was due - a row grown above, an image loaded - was for the eye to
                // see, not for the hook to undo later: while nothing is due, the anchor's base is the layout as it is now,
                // read before a publication or the view's own render reaches the DOM, and as the box scrolls. Only rows
                // mounted, gone or put in another order owe a correction (`shift`), as the grid keeps its selected row's
                // place only when its rows change, not their values
                var rebase = function () { // (a row not displayed - under a display:none - has no layout to read)
                    var held = anchor && owner.refs.get(anchor.key), el = held && held.el;
                    if (shift || !el || !isDisplayed(el)) return;
                    anchor.top = layoutTop(anchor.scroller, el);
                    anchor.scrollTop = anchor.scroller.scrollTop;
                };

                // the observer only says that a row has come into sight or gone out of it, by a step of what it shows of
                // the row: what is on screen is measured when the rows on screen are settled (evaluate)
                var steps = [];
                for (var i = 0; i <= 20; i++) steps.push(i / 20);
                // A trigger does not put a pending measure off: waiting for a scroll to end can run into the last
                // row read before the hook seeks.
                var schedule = function () {
                    if (settle == null)
                        settle = setTimeout(whileActive(function () {
                            settle = null;
                            measure = true;
                            followPending();
                        }), owner.opts.settle == null ? 250 : owner.opts.settle);
                };
                var io = new IntersectionObserver(whileActive(schedule), { threshold: steps });
                // the elements mounted before enabling
                owner.refs.forEach(function (held) { io.observe(held.el); });
                // A resize can cut the current off between two of the observer's steps.
                // Shown again, the root or the current row alone is resized from nothing to its own size. The row
                // may still be wholly out of sight, with no crossing to tell of its return. The resize lets the
                // hook follow it after layout and before paint. An element of no size of its own gives no such
                // notice, so the next frame or measure does it.
                var ro = new ResizeObserver(whileActive(function () {
                    if (raf != null) cancelAnimationFrame(raf);
                    follow();
                }));
                if (root) ro.observe(root);
                // A settle can see the new size before the resize notice. A narrower box alone can wrap
                // the rows above the current and push it out of sight - by less than a pixel too, which the client size
                // rounds away, or by a padding of a border-box, which it keeps: so the width the layout gives the
                // content is compared as well (not the bounding one, which a transform changes; none for an element
                // with no box of its own, whose width is only what it is given).
                var sizes = new Map();
                // Every box set to scroll on the rows' way is watched, and where it stands noted: any of them may come
                // to scroll the rows, also by shrinking while they fit it. A resize in sight is told by the nearest
                // one, the one that scrolls the rows and the anchor's - an outer box can grow to fit the rows and still
                // hold the anchor when it shrinks again.
                var observeBoxes = function (path, nearest, scroller) {
                    var held = anchor && anchor.scroller;
                    var observe = function (css, el) {
                        var last = sizes.get(el), width = el.clientWidth, height = el.clientHeight, content = null;
                        if (css.display !== 'contents' && css.width.slice(-2) === 'px') {
                            content = parseFloat(css.width);
                            if (css.boxSizing === 'border-box')
                                content -= parseFloat(css.paddingLeft) + parseFloat(css.paddingRight)
                                    + parseFloat(css.borderLeftWidth) + parseFloat(css.borderRightWidth);
                        }
                        if (last == null) {
                            if (el !== root) ro.observe(el);
                        } else if ((el === nearest || el === scroller || el === held)
                                && (last.width !== width || last.height !== height || last.content !== content)) resized = true;
                        sizes.set(el, { width: width, height: height, content: content });
                    };
                    sizes.forEach(function (size, el) {
                        if (path.has(el)) return;
                        if (el === held) observe(getComputedStyle(el), el);
                        else {
                            if (el !== root) ro.unobserve(el);
                            sizes.delete(el);
                        }
                    });
                    path.forEach(function (css, el) {
                        observe(css, el);
                        lastScroll.set(el, el.scrollTop);
                    });
                };

                // The store publishes before React commits the rows. A timer or a request finishing in between
                // would find the old rows at the edge, so what is due waits for the frame already asked for.
                var followPending = function () {
                    if (raf == null && (measure || resized)) follow();
                };
                var evaluate = function (cur, scroller) {
                    if (!store) { inert(); return; }
                    if (!scroller) return; // no current yet, or only a box above the view that would jump on the shift
                    var sight = sightOf(scroller);
                    if (inSight(cur.el, sight)) return; // current on screen: scrolling seeks NOTHING
                    // the native exit rule: reseat current on the visible edge it left through
                    var rows = edges(sight);
                    if (!rows.first) return;
                    var target = precedes(cur.el, rows.first.el) ? rows.first : rows.last;
                    if (!scroller.contains(target.el)) { inert(); return; } // a row a portal draws: not the box's to shift
                    // never re-ask the one in question - it is let go by its LANDING, not here: a mid-flight scroll
                    // reversal must not reclassify our own seek's arrival as an external one
                    if (asked === target.key) return;
                    var row = node.byKey[target.key];
                    if (!row) return; // the view may defer drawing the new rows past the frame
                    setAnchor(row.key, target.el, scroller); // the new current holds its on-screen place through the coming shift
                    asked = row.key;
                    flight = true;
                    var finish = function () {
                        flight = false;
                        // The answer may keep the same rows, with no crossing to ask for another measure.
                        followPending();
                    };
                    var fail = function () { // a seek that failed before it landed may be asked again
                        if (asked === row.key) asked = null;
                        finish();
                    };
                    // The client shows the new current at once; only the request's completion lets another seek through.
                    member.change(row, {selection: 'keep'}) // the scroll leaves the selection as it was
                        .then(whileActive(finish), whileActive(fail));
                    if (owner.opts.onSeek) owner.opts.onSeek(row);
                };

                // While the rows are in transition the last current may still be drawn, with none in the rows read.
                var drawnCurrent = function () {
                    var row = node && node.byKey[current];
                    return row && row.current ? owner.refs.get(current) : null;
                };
                // On a resize, or when moved from outside (a click on another row, a programmatic seek) or held by no box,
                // the current is brought into view, the way the grid follows its selection. If the row is still to be
                // drawn, its mount will try again.
                var reveal = function (cur, sc) {
                    if (!cur) return;
                    needsReveal = false;
                    if (!sc) {
                        // A resize while the rows fit still leaves the box holding the same current for when they grow.
                        if (anchor && anchor.key !== current) dropAnchor();
                        return;
                    }
                    var r = cur.el.getBoundingClientRect(), b = sightOf(sc);
                    var by = r.top < b.top ? r.top - b.top : r.bottom > b.bottom ? r.bottom - b.bottom : 0;
                    // adjust ONLY the chosen scroller (scrollIntoView would also move any ancestor it liked), into what it
                    // shows of the rows ...
                    // (even writing the same position would stop a smooth scroll; our own write's scroll event is not the user's)
                    if (by) lastScroll.set(sc, setScrollTop(sc, sc.scrollTop + by));
                    // ... and the new current holds its place from there on, as the row the hook seeks does: the move may
                    // make the server read the next page - a click near the edge of the rows read -, and the rows shifting
                    // under the box would take the row clicked away from where it was clicked
                    setAnchor(current, cur.el, sc);
                };
                // The grid keeps its viewport before it shows the new selection. A correction left until after the
                // move would take the view away from the row just shown.
                var follow = whileActive(function () {
                    raf = null;
                    var cur = drawnCurrent(), el = cur && cur.el;
                    if (el !== observed) {
                        if (observed) ro.unobserve(observed);
                        if (el) ro.observe(el);
                        observed = el;
                    }
                    // Under a display:none even a row inside a box that still scrolls has no layout to follow.
                    if ((root && !isDisplayed(root)) || (el && !isDisplayed(el))) return;
                    var path = new Map(), boxes = boxesOf(el, root, path), sc = boxes.scroller;
                    // The settle timer can run after the user moved the box but before its scroll event.
                    if (userScrolled(sc)) scrolling = true;
                    // With no current, which box scrolls the rows is not known: the notes stay, but for the browser's
                    // clamps.
                    if (el || !lastScroll) lastScroll = new Map();
                    else lastScroll.forEach(function (top, box) {
                        if (isDisplayed(box) && !userScrolled(box)) lastScroll.set(box, box.scrollTop);
                    });
                    observeBoxes(path, boxes.box, sc);
                    compensate(cur, sc);
                    shift = false;
                    if (cur && !sc) inert(cur.el);
                    // A resize waits for the seek's answer, as does a measure. A scroll since takes precedence:
                    // leave the edge the user scrolled to for that measure.
                    if (resized && !flight) {
                        resized = false;
                        if (!scrolling) needsReveal = true;
                    }
                    // Until a seek lands, its row holds the place of the current. With neither held, show the current
                    // as soon as the rows overflow. Only a move from outside takes precedence over the user's scroll.
                    var held = anchor && (anchor.key === current || anchor.key === asked);
                    if (needsReveal || (!held && !scrolling)) reveal(cur, sc);
                    if (measure && !needsReveal && !flight) { measure = scrolling = false; evaluate(cur, sc); }
                });
                var scheduleFrame = function () {
                    if (raf == null) raf = requestAnimationFrame(follow);
                };

                var shifted = function (prev, el) {
                    if (prev) io.unobserve(prev);
                    if (el) io.observe(el);
                    shift = true;
                    scheduleFrame();
                };
                var active = owner.active = { rebase: rebase, shifted: shifted };
                // Scrolling can cross the hook's threshold between two of the observer's steps. Capture it from
                // boxes inside the view too: their scroll events do not bubble.
                var onScroll = function (event) {
                    var sc = event.target, cur = owner.refs.get(current);
                    if (cur && sc === boxesOf(cur.el, root).scroller) {
                        if (userScrolled(sc)) scrolling = true;
                        schedule();
                    } else if (lastScroll && lastScroll.has(sc) && isDisplayed(sc) && (drawnCurrent() || !userScrolled(sc))) {
                        // another box on the rows' way, or with no current any clamped box: not the user's scroll of the rows
                        lastScroll.set(sc, sc.scrollTop);
                    }
                    // (until a window shift has been corrected, a scroll can be the browser clamping the new window)
                    if (anchor && sc === anchor.scroller) rebase();
                };
                if (root) root.addEventListener('scroll', onScroll, true);
                // the view's projection tells of every change of the group's rows and current, whoever draws the rows
                // - a <List> draws them without the hook's owner rendering - and of each one apart, where one render
                // would draw two moves at once and hide the landing of the hook's own seek. It tells before React
                // renders the change, so the layout read here is the one the change's commit will move
                var onStore = function () {
                    var next = nodeOf(store.getSnapshot(), group);
                    if (next === node) return;
                    rebase();
                    if (!node || next.list !== node.list) {
                        var row = next.list.find(function (row) { return row.current === true; });
                        // A current that lands settles the seek asked. One that is not ours has overtaken it, and
                        // ours will not land. A re-read with no current says nothing of a move: forgetting the key
                        // would take the same current for a move from outside and pull the box back to it.
                        if (row && row.key !== current) {
                            current = row.key;
                            needsReveal = current !== asked;
                            asked = null;
                        }
                    }
                    // a reorder of the same rows keeps every element mounted, so no ref callback tells of it
                    if (!node || next.keys !== node.keys) shift = true;
                    node = next;
                    // a commit is coming either way, and nothing may measure the rows before it
                    scheduleFrame();
                };
                var member, unsubscribe;
                if (store) {
                    member = isGroupName(group) ? context.controller[group] : context.controller;
                    unsubscribe = store.subscribe(whileActive(onStore));
                    onStore(); // On enable, show the standing current before following the scroll.
                }
                return function () {
                    owner.active = null;
                    if (unsubscribe) unsubscribe();
                    if (raf != null) cancelAnimationFrame(raf);
                    clearTimeout(settle);
                    if (root) root.removeEventListener('scroll', onScroll, true);
                    ro.disconnect();
                    io.disconnect();
                    dropAnchor();
                };
            }, [enabled, store, group]);

            // one ref callback per mounted row KEY, held so a re-render does not detach/re-attach every element; a row
            // not mounted yet gets a new one, which the entry keeps once React hands it the element - a render React
            // throws away hands nothing, and leaves no entry behind. Mounts and unmounts can shift the rows, and the
            // current row may still be waiting for its element.
            // The function itself is the same from one render to the next: a new one would redraw every memoized row
            // it is passed to
            var seekRef = React.useCallback(function (row) {
                var key = row.key, held = owner.refs.get(key);
                if (!held) {
                    held = { el: null, key: key, cb: function (el) {
                        var prev = held.el;
                        held.el = el;
                        // a row drawn anew under its key: React lets the old element go and hands the new one to this
                        // same callback, which keeps the key's entry
                        if (el) owner.refs.set(key, held);
                        else owner.refs.delete(key);
                        if (owner.active) owner.active.shifted(prev, el);
                    } };
                }
                return held.cb;
            }, []);
            if (store) checkRowsDrawn('useSeekOnScroll', "useSeekOnScroll('o')", group, drawn);
            return seekRef;
        };

        // <BucketScope>/useBucket/<Buckets>: the pivot/matrix analogue of <List> (bucketKey -> rowKey[] index with
        // per-cell subscription).
        var EMPTY = Object.freeze([]);
        var BucketCtx = React.createContext(null);
        var makeBucketStore = function (formStore, groupSID, bucketOf) {
            // ref-diff index: O(rows) ref-compares per form change, re-bucketing only the changed rows
            var listeners = new Set(), buckets = Object.create(null), rowCache = Object.create(null), lastNode, lastKeys = EMPTY, formUnsub = null, pending = false;
            // an ARRAY means several buckets, not a composite key: each element is coerced on its own and nothing is
            // ever joined. The coercion is `'' + value` because a bucket is an object key, so a cell named 1 and one
            // named '1' are one cell - the keys are the author's own values, not the platform's row identities.
            // Bucketing BY a row key composes anyway: String(row.key) IS the row's canonical key string.
            var norm = function (bk) { // bucketOf result -> deduped string[] | null (null = the row lands nowhere)
                if (bk == null) return null;
                if (!Array.isArray(bk)) return ['' + bk];
                var r = [];
                for (var i = 0; i < bk.length; i++) if (bk[i] != null) { var c = '' + bk[i]; if (r.indexOf(c) < 0) r.push(c); }
                return r.length ? r : null;
            };
            var same = function (a, b) { // element-wise INCLUDING order: cell arrays follow the group order
                if (a === b) return true;
                if (!a || !b || a.length !== b.length) return false;
                for (var i = 0; i < a.length; i++) if (a[i] !== b[i]) return false;
                return true;
            };
            var ensure = function () { // sync the index to the current snapshot
                var s = formStore.getSnapshot();
                var g = nodeOf(s, groupSID);
                if (g === lastNode) return;
                var keys = (g && g.keys) || EMPTY, byKey = (g && g.byKey) || null;
                var all = keys !== lastKeys, dirty = all ? null : Object.create(null), any = all;
                var mark = function (b) { if (b && !all) { any = true; for (var i = 0; i < b.length; i++) dirty[b[i]] = true; } };
                var next = Object.create(null), rk, i;
                for (i = 0; i < keys.length; i++) {
                    rk = keys[i];
                    var row = byKey ? byKey[rk] : null;
                    var prev = rowCache[rk];
                    if (prev && prev.ref === row) { next[rk] = prev; continue; } // unchanged ref -> same bucket, skip
                    var nb = row == null ? null : norm(bucketOf(row, rk));
                    if (!prev || !same(prev.b, nb)) { mark(prev && prev.b); mark(nb); }
                    next[rk] = { ref: row, b: nb };
                }
                for (rk in rowCache) if (!(rk in next)) mark(rowCache[rk].b); // removed rows leave their old cells
                // commit only below the last bucketOf call: a throw above leaves the whole index at the previous
                // snapshot, so the next ensure RETRIES instead of early-returning over a half-advanced state.
                // pending: a render-time ensure (getBucket) may consume the change BEFORE the form listener runs; the flag survives to it
                lastNode = g; lastKeys = keys; rowCache = next; pending = true;
                if (any) { // rebuild ONLY the dirty cells' arrays, membership in group (keys) order
                    var acc = Object.create(null);
                    for (i = 0; i < keys.length; i++) {
                        var e = next[keys[i]], b = e && e.b;
                        if (b) for (var j = 0; j < b.length; j++) { var c = b[j]; if (all || dirty[c]) (acc[c] || (acc[c] = [])).push(keys[i]); }
                    }
                    if (all) {
                        for (var c2 in acc) if (same(buckets[c2], acc[c2])) acc[c2] = buckets[c2]; // keep unchanged refs
                        buckets = acc;
                    } else
                        for (var c3 in dirty) {
                            var arr = acc[c3];
                            if (!arr) delete buckets[c3]; // emptied cell -> back to the stable EMPTY
                            else if (!same(buckets[c3], arr)) buckets[c3] = arr;
                        }
                }
            };
            return {
                subscribe: function (l) {
                    listeners.add(l);
                    if (listeners.size === 1) formUnsub = formStore.subscribe(function () { ensure(); if (pending) { pending = false; listeners.forEach(function (x) { x(); }); } }); // unchanged cells then skip by Object.is on their array
                    return function () { listeners['delete'](l); if (!listeners.size && formUnsub) { formUnsub(); formUnsub = null; } };
                },
                getBucket: function (k) { ensure(); return buckets[k] || EMPTY; } // ensure: a cell renders before its effect subscribes
            };
        };
        ns.BucketScope = function (props) { // props: group (SID), bucketOf(row, rowKey) -> bucketKey | bucketKey[] | null, bucketDeps
            var formStore = React.useContext(Ctx).store;
            var group = props.group;
            // whether the rows are drawn here, not the rows themselves: the cells subscribe to those on their own
            var drawn = ns.useData(function (s) { return rowKeysOf(s, group) !== undefined; });
            // bucketOf is CAPTURED at store creation (see makeBucketStore above)
            var bucketOf = props.bucketOf;
            var store = React.useMemo(function () {
                return makeBucketStore(formStore, group, bucketOf);
            }, [formStore, group].concat(props.bucketDeps || EMPTY));
            checkRowsDrawn('<BucketScope>', 'group="o"', group, drawn);
            return React.createElement(BucketCtx.Provider, { value: store }, props.children);
        };
        ns.useBucket = function (bucketKey) { // one call per cell component, for its FIXED key (hook rules)
            var store = React.useContext(BucketCtx);
            if (!store) throw new Error("lsfusion.useBucket: no enclosing BucketScope");
            var key = '' + bucketKey;
            return React.useSyncExternalStore(store.subscribe, function () { return store.getBucket(key); });
        };
        var CellWrapper = React.memo(function (p) {
            var rowKeys = ns.useBucket(p.cellKey);
            var cellProps = {};
            var pass = p.pass;
            if (pass) for (var pk in pass) cellProps[pk] = pass[pk];
            cellProps.cellKey = p.cellKey; cellProps.rowKeys = rowKeys; cellProps.index = p.index;
            return React.createElement(p.component, cellProps);
        });
        var BucketCells = function (props) {
            var comp = props.component || props.children;
            var cells = props.cells || EMPTY;
            var pass = null, deps = [cells, comp], pk = [];
            for (var k in props) if (k !== 'cells' && k !== 'component' && k !== 'children' && k !== 'group' && k !== 'bucketOf' && k !== 'bucketDeps') pk.push(k);
            pk.sort();
            for (var pi = 0; pi < pk.length; pi++) { (pass || (pass = {}))[pk[pi]] = props[pk[pi]]; deps.push(pk[pi]); deps.push(props[pk[pi]]); }
            return React.useMemo(function () {
                return cells.map(function (cellKey, index) {
                    return React.createElement(CellWrapper, { key: '' + cellKey, cellKey: '' + cellKey, index: index, component: comp, pass: pass });
                });
            }, deps);
        };
        ns.Buckets = function (props) {
            return React.createElement(ns.BucketScope, { group: props.group, bucketOf: props.bucketOf, bucketDeps: props.bucketDeps },
                React.createElement(BucketCells, props));
        };
    };
})();

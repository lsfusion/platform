// What the platform's own custom-view JS does, run in node against the real files: the registry as it is shipped,
// the real containsHtmlTag out of the client's utils.js, and a React double that records what was asked of it.
//
//   node server/src/test/js/lsfusion-custom-registry-test.js
//
// No browser, no build step and no dependencies - the same way the JS it tests is shipped. The server's unit tests
// run it (CustomRegistryJsTest), and skip it where there is no node, which the build does not require.
const fs = require('fs');
const vm = require('vm');
const path = require('path');

const REPO = path.resolve(__dirname, '../../../..'); // server/src/test/js -> the repo root
const registrySrc = fs.readFileSync(REPO + '/server/src/main/resources/web/lsfusion-custom-registry.js', 'utf8');
const utilsSrc = fs.readFileSync(REPO + '/web-client/src/main/webapp/static/js/utils.js', 'utf8');

// the platform's own html-or-text predicate, taken from utils.js as it is written there
const containsHtmlTag = utilsSrc.match(/function containsHtmlTag\(value\) \{[\s\S]*?\n\}/)[0];

let failures = 0, passes = 0;
function check(what, cond, detail) {
    if (cond) { passes++; return; }
    failures++;
    console.log('  FAIL  ' + what + (detail !== undefined ? '  [' + detail + ']' : ''));
}

// ---- the React double -------------------------------------------------------------------------------------------
// A hook called inside render(instance, ...) keeps its state in that instance from one call to the next, the way a
// mounted component keeps it from one render to the next; called outside, it starts afresh every time. An effect is
// queued, as React runs it after the commit, and runs on flushEffects() - and, with deps, only when they changed
function makeReact() {
    // an ES5 function, exactly as React defines it - the registry's boundary does React.Component.call(this, props),
    // which an ES6 class would refuse
    function Component(props) { this.props = props; this.state = null; }
    Component.prototype.setState = function (s) { this.state = Object.assign({}, this.state, s); };
    const slot = (init) => {
        const r = makeReact.__render;
        if (!r) return init();
        const i = r.cursor++;
        if (!(i in r.slots)) r.slots[i] = init();
        return r.slots[i];
    };
    return {
        Component,
        createContext: (v) => ({ __context: true, Provider: { __provider: true }, value: v }),
        createElement: (type, props, ...children) => ({ type, props: props || {}, children }),
        useContext: () => makeReact.__ctxValue,
        // React subscribes and then reads; a double that only reads would hide a store that is never subscribed to
        useSyncExternalStore: (subscribe, getSnapshot) => { subscribe(() => {}); return getSnapshot(); },
        // the rest of what the registry reaches for while installing; a double, not a stub of behaviour
        memo: (fn) => fn,
        forwardRef: (fn) => fn,
        useRef: (v) => slot(() => ({ current: v })),
        useMemo: (fn) => fn(),
        // memoized by deps, as React does: what a ref callback's deps say decides whether a host is placed again
        useCallback: (fn, deps) => {
            const s = slot(() => ({ deps: null, fn: null }));
            const changed = !s.fn || !deps || !s.deps || deps.length !== s.deps.length
                || deps.some((d, i) => !Object.is(d, s.deps[i]));
            if (changed) { s.fn = fn; s.deps = deps; }
            return s.fn;
        },
        // ... and the cleanup the effect's last run returned runs before its next one, and at unmount(instance)
        useEffect: (fn, deps) => {
            const s = slot(() => ({ deps: null, ran: false, cleanup: null }));
            const changed = !s.ran || !deps || !s.deps || deps.length !== s.deps.length
                || deps.some((d, i) => !Object.is(d, s.deps[i]));
            s.ran = true; s.deps = deps;
            if (changed) makeReact.__effects.push(() => {
                if (typeof s.cleanup === 'function') s.cleanup();
                s.cleanup = fn();
            });
        },
        useLayoutEffect(fn, deps) { this.useEffect(fn, deps); }, // differs only in when React runs it
        // kept in the instance, and set by its setter: what the next render of the instance reads
        useState: (v) => slot(() => { const state = [v, next => { state[0] = next; }]; return state; }),
        Fragment: 'Fragment',
    };
}
// what every root's view answers for a name it keys as itself (ReactRoot.Placement.entryOf's default)
const entryOf = (data, name) => data[name];
// ... and the column a <Platform> names, as ReactRoot's view reads it (ReactViewPlacement.columnOf): its handle, one
// object per column, the first named by its key - a Handle's, a key itself, a literal's `k` -, null for what names none
class Handle { constructor(key) { this.key = key; } }
const handles = new Map();
const columnOf = (name, column) => {
    const handle = column instanceof Handle ? column
        : column !== null && typeof column === 'object' ? (column.objects instanceof Handle ? column.objects
            : 'k' in column ? new Handle(String(column.k)) : null)
        : column;
    if (handle === null)
        return null;
    const key = handle instanceof Handle ? handle.key : String(handle);
    if (!handles.has(key))
        handles.set(key, handle);
    return handles.get(key);
};
// what a root dresses a host in (ReactRoot.Host - its kinds are tested with the GWT tests): here, what it was asked
const host = (name, className) => ({ className: className, dressed: name + '|' + className });
function render(instance, fn) {
    makeReact.__render = instance; instance.cursor = 0;
    try { return fn(); } finally { makeReact.__render = null; }
}
const instance = () => ({ slots: [], cursor: 0 });
function flushEffects() {
    const effects = makeReact.__effects.splice(0);
    for (const effect of effects) effect();
}
// the component taken down: what its effects left to clean up, cleaned up
function unmount(instance) {
    for (const s of instance.slots)
        if (s && typeof s.cleanup === 'function') { const cleanup = s.cleanup; s.cleanup = null; cleanup(); }
}

function load() {
    const sandbox = { console: {
        error: (...a) => sandbox.__errors.push(a.map(String).join(' ')),
        warn: (...a) => sandbox.__warnings.push(a.map(String).join(' ')),
        log: () => {} } };
    sandbox.window = sandbox;
    sandbox.__errors = [];
    sandbox.__warnings = [];
    sandbox.React = makeReact();
    makeReact.__effects = [];
    vm.createContext(sandbox);
    vm.runInContext(containsHtmlTag, sandbox);
    sandbox.sanitizeHtml = markup => 'sanitized ' + markup; // needs a DOM (UiMarkupIT)
    vm.runInContext(registrySrc, sandbox);
    sandbox.lsfusion.__installReactHooks();
    return sandbox;
}

// ---- Caption ---------------------------------------------------------------------------------------------------
console.log('Caption');
{
    const w = load(), Caption = w.lsfusion.Caption;
    const plain = Caption({ value: 'Order 5', className: 'c' });
    check('plain text is printed, not injected', plain.type === 'span' && plain.children[0] === 'Order 5'
        && !plain.props.dangerouslySetInnerHTML, JSON.stringify(plain));
    check('the class is passed through', plain.props.className === 'c');

    const leading = Caption({ value: '<b>Order</b> 5' });
    check('markup at the start is injected', !!leading.props.dangerouslySetInnerHTML);

    // the reason Caption stopped copying Image's leading-'<' test
    const middle = Caption({ value: 'Order <b>#5</b>' });
    check('markup in the MIDDLE is injected', !!middle.props.dangerouslySetInnerHTML,
        JSON.stringify(middle.children));
    check('...and carries the whole value, sanitized', middle.props.dangerouslySetInnerHTML.__html === 'sanitized Order <b>#5</b>');
    check('...in an element of its own look and of markup', Caption({ value: '<b>5</b>', className: 'c' }).props.className === 'c html-or-text-is-html');
    check('...no wider than its place', Caption({ value: '<b>5</b>', style: { color: 'red' } }).props.style.maxWidth === '100%'
        && Caption({ value: '<b>5</b>', style: { color: 'red' } }).props.style.color === 'red');
    check('...unless the view says so', Caption({ value: '<b>5</b>', style: { maxWidth: 'none' } }).props.style.maxWidth === 'none');

    check('a comparison is not markup', Caption({ value: 'a < b' }).children[0] === 'a < b');
    check('an entity is not markup', Caption({ value: '&lt;b&gt;' }).children[0] === '&lt;b&gt;');
    check('an empty caption draws nothing', Caption({ value: '' }) === null);
    check('a missing caption draws nothing', Caption({ value: undefined }) === null);
    check('a null caption draws nothing', Caption({ value: null }) === null);
}

// ---- Image -----------------------------------------------------------------------------------------------------
console.log('Image');
{
    const w = load(), Image = w.lsfusion.Image;
    const address = Image({ value: '/static/img/a.png', className: 'i', alt: 'A' });
    check('an address becomes an img', address.type === 'img' && address.props.src === '/static/img/a.png');
    check('the alt is passed through', address.props.alt === 'A');
    check('a missing alt is empty, not undefined', Image({ value: '/a.png' }).props.alt === '');

    const element = Image({ value: '<i class="fa fa-user"></i>' });
    check('a ready element is injected, sanitized', element.type === 'span'
        && element.props.dangerouslySetInnerHTML.__html === 'sanitized <i class="fa fa-user"></i>'
        && element.props.className === 'html-or-text-is-html', JSON.stringify(element.props));

    check('an empty image draws nothing', Image({ value: '' }) === null);
    check('a null image draws nothing', Image({ value: null }) === null);

    // an image is an address or an element - unlike a caption, a value with a tag in the MIDDLE is not a thing the
    // platform emits, and Image treats it as an address. Stated here so the difference from Caption is deliberate
    const odd = Image({ value: 'a<b>c' });
    check('Image tells the two apart by the leading < only', odd.type === 'img');
}

// ---- the error boundary ----------------------------------------------------------------------------------------
console.log('error boundary');
{
    const w = load(), Boundary = w.lsfusion.__boundary;
    check('the boundary is not enumerable', Object.keys(w.lsfusion).indexOf('__boundary') < 0);
    check('a boundary exists at all', typeof Boundary === 'function');

    const b = new Boundary({ name: 'FormsBoard', children: 'THE COMPONENT' });
    b.state = { failed: null };
    check('it draws its child while nothing failed', b.render() === 'THE COMPONENT');

    const state = Boundary.getDerivedStateFromError(new Error('boom'));
    check('an error becomes state', state && String(state.failed) === 'Error: boom');

    b.state = state;
    const failed = b.render();
    check('the reason replaces the child', failed.type === 'span' && failed.props.className === 'lsf-view-error');
    check('it names the component', failed.children[0].indexOf('FormsBoard') >= 0, failed.children[0]);
    check('it says what was thrown', failed.children[0].indexOf('boom') >= 0, failed.children[0]);

    // a failure is about the data that broke it: the next projection is a new attempt, or one throw would leave the
    // window reading its own error for the rest of the session
    const d1 = { open: [] }, d2 = { open: [] };
    check('the same data leaves the failure standing',
        Boundary.getDerivedStateFromProps({ data: d1 }, { failed: 'e', data: d1 }) === null);
    const cleared = Boundary.getDerivedStateFromProps({ data: d2 }, { failed: 'e', data: d1 });
    check('a new projection clears it', cleared && cleared.failed === null && cleared.data === d2);

    b.componentDidCatch(new Error('boom'));
    check('the console gets the platform prefix and the error', w.__errors.length === 1
        && w.__errors[0].indexOf('lsFusion custom view:') === 0 && w.__errors[0].indexOf('FormsBoard') > 0,
        JSON.stringify(w.__errors));
}

// ---- <Platform> and the crossing back to the platform
// ----------------------------------------------------------------
console.log('Platform');
{
    const w = load();
    // the context every hook reads; the double returns it from useContext
    const crossed = [];
    makeReact.__ctxValue = { view: { entryOf, host,
        mount: (name, host, row) => { crossed.push(['mount', name, row]); return () => crossed.push(['unmount', name]); },
    } };

    const ref = w.lsfusion.usePlatform('o.note').ref;
    check('usePlatform hands back the props of a host, a ref callback among them', typeof ref === 'function');
    ref({ tag: 'host' });
    check('a host crosses to the platform', crossed.length === 1 && crossed[0][0] === 'mount'
        && crossed[0][1] === 'o.note', JSON.stringify(crossed));
    ref(null);
    check('and the cleanup is the unmount its mount returned', crossed.length === 2 && crossed[1][0] === 'unmount'
        && crossed[1][1] === 'o.note', JSON.stringify(crossed));
    ref(null);
    check('... run once', crossed.length === 2, JSON.stringify(crossed));

    // a place is its name: without one there is nothing to ask the platform for, and the name would arrive as the
    // string "undefined" and be blamed on whatever the window holds
    for (const missing of [undefined, null, '']) {
        const w2 = load();
        makeReact.__ctxValue = { view: { entryOf, host, mount: () => check('nothing crosses for a nameless <Platform>', false) } };
        const noRef = w2.lsfusion.usePlatform(missing).ref;
        noRef({ tag: 'host' });
        check('a nameless <Platform> says so: ' + JSON.stringify(missing),
            w2.__errors.length === 1 && w2.__errors[0].indexOf('has no name') > 0, JSON.stringify(w2.__errors));
    }

    // the row path: a per-row renderer has one host per ROW, and another row's placement takes back this one's first
    const w4 = load();
    const seen = [];
    makeReact.__ctxValue = { view: { entryOf, host, mount: (n, h, r) => { seen.push(['mount', n, r.key]); return () => seen.push(['unmount', n, r.key]); } } };
    const rowA = { key: 'r1', qty: 1 }, rowB = { key: 'r2', qty: 2 };
    const rowOf = instance(), rowHost = { tag: 'rowHost' };
    const rowRef = row => render(rowOf, () => w4.lsfusion.usePlatform('o.qty', { row }).ref);
    rowRef(rowA)(rowHost);
    check('a row host crosses with its row', seen.length === 1 && seen[0][2] === 'r1', JSON.stringify(seen));
    rowRef(rowB)(rowHost);
    check("and another row's placement takes back the one before it", JSON.stringify(seen.slice(1))
        === JSON.stringify([['unmount', 'o.qty', 'r1'], ['mount', 'o.qty', 'r2']]), JSON.stringify(seen));

    // ... and the column, of a property grouped in COLUMNS, which has a renderer per row and column: it crosses beside
    // the row as the platform reads it (view.columnOf), a column whose key is 0 too
    const w4c = load();
    const cells = [];
    makeReact.__ctxValue = { view: { entryOf, host, columnOf,
                                     mount: (n, h, r, c) => { cells.push(['mount', r && r.key, c]); return () => cells.push(['unmount', r && r.key, c]); } } };
    const cellRef = w4c.lsfusion.usePlatform('o.qty', { row: rowA, column: 0 }).ref;
    cellRef({ tag: 'cellHost' });
    cellRef(null);
    check('a cell host crosses with its row and its column, and is given back by its own unmount',
        JSON.stringify(cells) === JSON.stringify([['mount', 'r1', 0], ['unmount', 'r1', 0]]), JSON.stringify(cells));

    // ... the host kept while what names the column names the same one, whatever names it, and placed again for
    // another; mount given the column's handle, and `false` for a column that names none, not read again
    const cell = instance();
    const placed = column => render(cell, () => w4c.lsfusion.usePlatform('o.qty', { row: rowA, column }).ref);
    const handle = new Handle('7');
    const seven = placed(handle);
    check('a column, its handle and its key place the same host',
        placed({ objects: handle }) === seven && placed(7) === seven);
    check('another column places it again', placed(new Handle('8')) !== seven);
    cells.length = 0;
    const sevenRef = placed({ objects: handle });
    sevenRef({ tag: 'sevenHost' });
    check('... and mount is given its handle', cells.length === 1 && cells[0][2] === handle, JSON.stringify(cells));
    sevenRef(null);
    const noneRef = placed({ j: 1 });
    check('a column that names none keeps its host too', placed({ j: 2 }) === noneRef);
    cells.length = 0;
    noneRef({ tag: 'noneHost' });
    check('... and is given to mount as none', cells.length === 1 && cells[0][2] === false, JSON.stringify(cells));
    // ... a literal of its objects' values, made anew at every render, too
    check("a literal of the column's objects' values places the host its handle does",
        placed({ k: 7 }) === placed(handle) && placed({ k: 8 }) !== placed(handle));

    // a per-row name is an integration name, which two groups may share, and their rows may share a key: the host is
    // placed again when the row is another group's, and not when the same row is rebuilt - its `objects` handle stays
    const w4b = load();
    makeReact.__ctxValue = { view: { entryOf, host, mount: () => () => {} } };
    const hostOf = { cursor: 0, slots: [] };
    const handleA = { group: 'a' }, handleB = { group: 'b' };
    const refA = render(hostOf, () => w4b.lsfusion.usePlatform('o.qty', { row: { key: '1', objects: handleA } }).ref);
    const refA2 = render(hostOf, () => w4b.lsfusion.usePlatform('o.qty', { row: { key: '1', objects: handleA, qty: 2 } }).ref);
    const refB = render(hostOf, () => w4b.lsfusion.usePlatform('o.qty', { row: { key: '1', objects: handleB } }).ref);
    check('the same row rebuilt keeps its host placed', refA === refA2);
    check("another group's row with the same key is placed again", refA2 !== refB);
    // ... and the row's `objects` handle names the host the row itself does: `row={row.objects}` is placed as
    // `row={row}` is, the hook keying on the handle either way
    const refC = render(hostOf, () => w4b.lsfusion.usePlatform('o.qty', { row: { key: '1', objects: handleA } }).ref);
    const refH = render(hostOf, () => w4b.lsfusion.usePlatform('o.qty', { row: handleA }).ref);
    check('row={row.objects} keeps the host row={row} placed', refC === refH);

    // a second host for the same name while the first still holds it: the hook itself does not judge that - it hands
    // both to the platform, which is where the "first one keeps it" rule lives
    const w5 = load();
    const both = [];
    makeReact.__ctxValue = { view: { entryOf, host, mount: (n, h) => { both.push(h.tag); return () => {}; } } };
    w5.lsfusion.usePlatform('a').ref({ tag: 'h1' });
    w5.lsfusion.usePlatform('a').ref({ tag: 'h2' });
    check('two hosts for one name both reach the platform', both.join(',') === 'h1,h2', both.join(','));

    // a host is judged once its commit is over - in two frames -: one still outside the page gives its placement up, once,
    // whatever React does with it later; a placement unmounted meanwhile is not judged, nor the next one by its frames
    const w5c = load();
    const frames = [], unmounted = [];
    w5c.requestAnimationFrame = frame => frames.push(frame);
    const settle = () => { while (frames.length) frames.shift()(); };
    makeReact.__ctxValue = { view: { entryOf, host, mount: (n, h) => () => unmounted.push(h.tag) } };
    const judged = w5c.lsfusion.usePlatform('a').ref, out = { tag: 'out' };
    judged({ tag: 'in', isConnected: true });
    settle();
    check('a host in the page keeps its placement', !unmounted.length && !w5c.__errors.length, unmounted.join());
    judged(null);
    unmounted.length = 0;
    judged(out);
    judged(null);
    const stale = frames.splice(0);
    judged(out);
    stale[0]();
    frames.pop()(); // ... the second frame of the placement unmounted
    check('a placement unmounted meanwhile is not judged, nor the next one by its frames', unmounted.join() === 'out', unmounted.join());
    settle();
    check('a host outside the page gives its placement up and says so', unmounted.join() === 'out,out'
        && w5c.__errors.length === 1 && w5c.__errors[0].indexOf("'a' was placed in a <Platform> that is not in the page") > 0,
        unmounted.join() + '|' + JSON.stringify(w5c.__errors));
    judged(null);
    check('... once', unmounted.length === 2, unmounted.join());

    // a name is a name however it was written: the platform keeps its views in a Map, and `name={8}` for the form the
    // projection calls "8" would find nothing under a type-strict key
    const w6 = load();
    const asked = [];
    makeReact.__ctxValue = { view: { entryOf, host, mount: (n) => { asked.push([n, typeof n]); return () => {}; } } };
    w6.lsfusion.usePlatform(8).ref({ tag: 'h' });
    check('a number name reaches the platform as its string', asked.length === 1 && asked[0][0] === '8'
        && asked[0][1] === 'string', JSON.stringify(asked));

    // a <Platform> outside the root the platform mounted has no way to reach it, and says so instead of throwing
    const w7 = load();
    makeReact.__ctxValue = null; // no Provider above it
    const orphan = w7.lsfusion.usePlatform('a', { className: 'c' });
    check('a <Platform> outside the platform root does not throw', typeof orphan.ref === 'function');
    check('...and is dressed as holding nothing, having nothing to hold', orphan.className === 'c' && !('dressed' in orphan),
        JSON.stringify(orphan));
    orphan.ref({ tag: 'h' });
    check('...and says why', w7.__errors.length === 1 && w7.__errors[0].indexOf('outside the view') > 0,
        JSON.stringify(w7.__errors));

    // the host never renders React children of its own - the platform owns what goes inside it
    const w3 = load();
    makeReact.__ctxValue = { view: { entryOf, host, mount: () => () => {} } };
    const element = w3.lsfusion.Platform({ name: 'a', className: 'c', style: { height: 1 }, children: 'IGNORED' });
    check('Platform renders a div', element.type === 'div');
    check('...dressed as the root dresses a host, given its name and class', element.props.dressed === 'a|c',
        element.props.dressed);
    check('...holding the ref that places the child', typeof element.props.ref === 'function');
    check('...with the style it was given', element.props.style && element.props.style.height === 1);
    check('...and never its own children', element.children.filter(c => c !== undefined).length === 0,
        JSON.stringify(element.children));

    // the dress is the host's own props, asked of the root at every render: a class that changes between renders is
    // dressed anew, as React rewrites the whole class attribute from the className prop
    const w8 = load();
    makeReact.__ctxValue = { view: { entryOf, host, mount: () => () => {} } };
    const first = w8.lsfusion.Platform({ name: 'BOX(o)', className: 'panel' });
    const second = w8.lsfusion.Platform({ name: 'BOX(o)', className: 'panel panel-wide' });
    check('a changed class is dressed anew', first.props.dressed === 'BOX(o)|panel'
        && second.props.dressed === 'BOX(o)|panel panel-wide', first.props.dressed + ' / ' + second.props.dressed);

    // usePlatform dresses the component's own element the same way, with the class it is given
    const own = w8.lsfusion.usePlatform('BOX(o)', { className: 'board-panel' });
    check('usePlatform dresses the element with the class it is given', own.dressed === 'BOX(o)|board-panel',
        own.dressed);
    check('...and adds the ref', typeof own.ref === 'function');
    check('a number name is dressed as its string', w8.lsfusion.usePlatform(8).dressed === '8|undefined');

    // a host that names nothing places nothing, so it is dressed as holding nothing: the component's class alone
    const nameless = w8.lsfusion.Platform({ className: 'c' });
    check('a nameless host is not dressed', nameless.props.className === 'c' && !('dressed' in nameless.props),
        JSON.stringify(nameless.props));

    // a host is hidden while the entry its name keys says `hidden` - a descriptor, following SHOWIF - and it stays:
    // only `hidden` says so, the ref being the same, so the child is not taken out and goes on being read
    const w10 = load();
    const snapshot = { 'BOX(o)': { caption: 'Orders', hidden: true }, 'BOX(i)': { caption: 'Items' } };
    makeReact.__ctxValue = { view: { entryOf, host, mount: () => () => {} },
                             store: { subscribe: () => () => {}, getSnapshot: () => snapshot } };
    check('a host whose entry says hidden is hidden', w10.lsfusion.usePlatform('BOX(o)').hidden === true);
    check('a host whose entry does not say so is not', w10.lsfusion.usePlatform('BOX(i)').hidden === undefined);
    check("a row's host is not hidden by a top-level entry", w10.lsfusion.usePlatform('BOX(o)', { row: { key: 'r1' } }).hidden === undefined);
    const hiddenDiv = w10.lsfusion.Platform({ name: 'BOX(o)', className: 'c', style: { width: 2 } });
    check('<Platform> hides its div the same way, with its class and style', hiddenDiv.props.hidden === true
        && hiddenDiv.props.style.width === 2 && hiddenDiv.props.className.indexOf('c') >= 0, JSON.stringify(hiddenDiv.props));
    // the root's view says which entry a name keys: a form container keys a platform-drawn panel property's by its
    // integration name on its group's node, and places the property by that same path, o.note
    const keyed = { 'BOX(o)': { caption: 'Orders' }, o: { note: { caption: 'Note', hidden: true } } };
    makeReact.__ctxValue = { view: { host, mount: () => () => {},
                                     entryOf: (data, name) => name === 'o.note' ? data.o.note : data[name] },
                             store: { subscribe: () => () => {}, getSnapshot: () => keyed } };
    check("a host is hidden by the entry the root's view says its name keys", w10.lsfusion.usePlatform('o.note').hidden === true);
    check('...and a name the view keys as itself is read as itself', w10.lsfusion.usePlatform('BOX(o)').hidden === undefined);
    makeReact.__ctxValue = { view: { entryOf, host, mount: () => () => {} } }; // a root with no store
    check('a root with no store hides nothing', w10.lsfusion.usePlatform('BOX(o)').hidden === undefined);
}

// ---- the hooks an application calls ------------------------------------------------------------------------------
console.log('useData / useController');
{
    const w = load();
    const snapshots = [{ open: ['0'] }, { open: ['0', '1'] }];
    let current = 0, listener = null;
    makeReact.__ctxValue = {
        controller: { select: () => 'selected' },
        store: { subscribe: (l) => { listener = l; return () => { listener = null; }; },
                 getSnapshot: () => snapshots[current] },
    };
    check('useData hands back the whole projection by default', w.lsfusion.useData() === snapshots[0]);
    check('...and what a selector asks for', w.lsfusion.useData((d) => d.open.length) === 1);
    current = 1;
    check('a new snapshot is what the next read returns', w.lsfusion.useData() === snapshots[1]);
    check('useController hands back the controller itself',
        w.lsfusion.useController().select() === 'selected');
    check('the store is subscribed to, not polled', typeof listener === 'function');
}

// ---- the rows helpers --------------------------------------------------------------------------------------------
// a projection as a form container has it: a group whose rows this view draws, one with none right now, and two of
// which it holds only a panel property - nodes without rows, where a property may even be named `keys`
const rowsOfO = { '1': { key: '1', n: 1 }, '2': { key: '2', n: 2 }, '3': { key: '3', n: 3 } };
const formSnapshot = {
    o: { keys: ['1', '2', '3'], list: [rowsOfO['1'], rowsOfO['2'], rowsOfO['3']], byKey: rowsOfO, properties: [] },
    e: { keys: [], list: [], byKey: {}, properties: [] },
    p: { properties: ['qty'], qty: { value: 5 } },
    k: { properties: ['keys'], keys: { value: 5 } },
};
const useFormStore = () => {
    makeReact.__ctxValue = { view: null, store: { subscribe: () => () => {}, getSnapshot: () => formSnapshot } };
};
const Row = function Row() {};
const drawRow = (element) => element.type(element.props); // the wrapper is memo(fn), and the double's memo is fn itself

// Rows this view does not draw are a mistake in the view. Each helper names the group or says how to supply it.
const rejects = (name, draw, example = 'group="o"') => {
    for (const group of ['p', 'q', 'k', undefined]) {
        let thrown;
        try { draw(group); } catch (e) { thrown = e; }
        const expected = group === undefined
            ? name + ' is given no group, so it has no rows to draw: name the group, as ' + example
            : name + " is given the group '" + group + "', whose rows this view does not draw";
        check(name + ' rejects group ' + group, thrown && thrown.message === expected, String(thrown));
    }
};

console.log('List');
{
    const w = load(); useFormStore();
    const all = w.lsfusion.List({ group: 'o', component: Row, extra: 'x' });
    check('<List group> draws a row per key of the group, in its order', Array.isArray(all)
        && all.map(e => e.props.key).join() === '1,2,3', JSON.stringify(all));
    const second = drawRow(all[1]);
    check('...each read out of the store by the group and its key', second.type === Row
        && second.props.row === rowsOfO['2'] && second.props.rowKey === '2' && second.props.index === 1,
        JSON.stringify(second.props));
    check('...with the other props handed on to it', second.props.extra === 'x');
    check("...and none of List's own", !('group' in second.props) && !('component' in second.props)
        && !('keys' in second.props), JSON.stringify(second.props));

    // what reading the store buys: the order can come from anywhere, a spread copy of the node included
    const subset = w.lsfusion.List({ group: 'o', keys: ['3', '1'], component: Row });
    check('keys draws only those rows, in that order', subset.map(e => e.props.key).join() === '3,1');
    check('...each still read out of the store', drawRow(subset[0]).props.row === rowsOfO['3']);
    const copied = w.lsfusion.List({ group: 'o', keys: Object.assign({}, formSnapshot.o).keys, component: Row });
    check('...so a copy of the node draws the same rows', drawRow(copied[2]).props.row === rowsOfO['3']);
    check('a key the group does not hold draws nothing rather than a null row',
        drawRow(w.lsfusion.List({ group: 'o', keys: ['9'], component: Row })[0]) === null);

    const none = w.lsfusion.List({ group: 'e', component: Row });
    check('a group with no rows right now draws no rows and says nothing', Array.isArray(none) && none.length === 0
        && w.__errors.length === 0, JSON.stringify(w.__errors));

    // one List: the page-global switch to another one is gone
    w.lsfusion.listSimple = true;
    const after = w.lsfusion.List({ group: 'o', component: Row });
    check('listSimple changes nothing', after.length === 3 && after[0].type === all[0].type);

    rejects('<List>', group => w.lsfusion.List({ group, component: Row }));

    // ... but where the view is given one group's node itself - the component of a group's CUSTOM -: its rows
    makeReact.__ctxValue = { view: null, store: { subscribe: () => () => {}, getSnapshot: () => formSnapshot.o } };
    const own = w.lsfusion.List({ component: Row });
    check('a <List> with no group draws the rows of the node the view is given', own.length === 3
        && drawRow(own[1]).props.row === rowsOfO['2'], String(own.length));
}

console.log('BucketScope');
{
    const w = load(); useFormStore();
    const bucketOf = row => row.n % 2;
    const scope = w.lsfusion.BucketScope({ group: 'o', bucketOf, children: 'CELLS' });
    check('a BucketScope over rows drawn here provides its index', scope.type && scope.type.__provider
        && scope.children[0] === 'CELLS', JSON.stringify(scope));
    check('...bucketed out of the store by the group', scope.props.value.getBucket('1').join() === '1,3'
        && scope.props.value.getBucket('0').join() === '2', JSON.stringify(scope.props.value.getBucket('1')));

    rejects('<BucketScope>', group => w.lsfusion.BucketScope({ group, bucketOf }));
}

// ---- useShown ----------------------------------------------------------------------------------------------------
console.log('useShown');
{
    const w = load();
    const told = [];
    makeReact.__ctxValue = { view: { entryOf, host, show: (name, shown) => told.push(name + (shown ? ' shown' : ' not shown')) } };
    const strip = instance();
    render(strip, () => w.lsfusion.useShown('PAGE2', false));
    check('nothing is told while the component draws', told.length === 0);
    flushEffects();
    check('the commit over, the view is told the container is not shown', told.join() === 'PAGE2 not shown', told.join());
    render(strip, () => w.lsfusion.useShown('PAGE2', false));
    flushEffects();
    check('the same again tells nothing', told.length === 1, told.join());
    render(strip, () => w.lsfusion.useShown('PAGE2', true));
    flushEffects();
    check('shown again: what was said is taken back, and the new state told',
        told.join() === 'PAGE2 not shown,PAGE2 shown,PAGE2 shown', told.join());
    render(strip, () => w.lsfusion.useShown('PAGE2', false));
    flushEffects();
    unmount(strip);
    check('unmounted, the hook leaves the container shown', told[told.length - 1] === 'PAGE2 shown', told.join());

    render(instance(), () => w.lsfusion.useShown('PAGE3'));
    flushEffects();
    check('`shown` left out is true', told[told.length - 1] === 'PAGE3 shown', told.join());
    render(instance(), () => w.lsfusion.useShown(7, false));
    flushEffects();
    check('a number name is told as its string', told[told.length - 1] === '7 not shown', told.join());

    const before = told.length;
    render(instance(), () => w.lsfusion.useShown('', false));
    flushEffects();
    check('a nameless one tells nothing, and says why', told.length === before
        && w.__errors.some(e => e.indexOf('useShown has no name') >= 0), JSON.stringify(w.__errors));
    makeReact.__ctxValue = null;
    render(instance(), () => w.lsfusion.useShown('PAGE2', false));
    flushEffects();
    check("one outside the platform's view tells nothing, and says why", told.length === before
        && w.__errors.some(e => e.indexOf('useShown is outside') >= 0), JSON.stringify(w.__errors));
}

console.log('useVisible');
{
    const w = load();
    // the browser around the hook: the observers it watches the root's element with - a resize, and a change of what
    // is in sight -, and the element's boxes - none under a display:none or out of the page
    const observers = [];
    const observer = (kind) => {
        const Observer = function (callback) { this.kind = kind; this.callback = callback; this.observed = []; this.disconnected = false; observers.push(this); };
        Observer.prototype.observe = function (element) { this.observed.push(element); };
        Observer.prototype.disconnect = function () { this.disconnected = true; };
        return Observer;
    };
    w.ResizeObserver = observer('resize');
    w.IntersectionObserver = observer('sight');
    const element = { boxes: 1, getClientRects() { return { length: this.boxes }; } };
    // React's order: the component reads while it renders, subscribes once the commit is over, and reads again
    const subscriptions = [];
    w.React.useSyncExternalStore = (subscribe, getSnapshot) => {
        const subscription = { told: 0, getSnapshot, rendered: getSnapshot() };
        subscription.unsubscribe = subscribe(() => subscription.told++);
        subscriptions.push(subscription);
        return subscription.rendered;
    };
    makeReact.__ctxValue = { element };
    const watching = () => observers.filter(o => !o.disconnected);

    check('a view on screen is visible', render(instance(), () => w.lsfusion.useVisible()) === true);
    render(instance(), () => w.lsfusion.useVisible());
    check('one pair of observers for a root, however many of its components ask, both on its element',
        observers.map(o => o.kind).join() === 'resize,sight' && observers.every(o => o.observed.length === 1 && o.observed[0] === element),
        observers.map(o => o.kind).join());
    element.boxes = 0;
    observers[0].callback();
    check('hidden, a resize says so: every component asking is told, and is not visible',
        subscriptions.every(s => s.told === 1 && s.getSnapshot() === false), JSON.stringify(subscriptions));
    observers[0].callback();
    observers[1].callback();
    check('a resize or a change of sight that changes nothing tells nothing', subscriptions.every(s => s.told === 1));
    element.boxes = 2;
    observers[1].callback();
    check('shown again, a change of sight says so too - a root of no size of its own is not resized',
        subscriptions.every(s => s.told === 2 && s.getSnapshot() === true));
    subscriptions.forEach(s => s.unsubscribe());
    check('the last component gone, nothing watches the root', watching().length === 0);
    element.boxes = 0;
    const again = render(instance(), () => w.lsfusion.useVisible());
    check('a component asking again, while nothing watches, is drawn by the element as it is now',
        again === false && subscriptions[subscriptions.length - 1].rendered === false && watching().length === 2,
        JSON.stringify({ again, watching: watching().length }));

    makeReact.__ctxValue = null;
    const outside = render(instance(), () => w.lsfusion.useVisible());
    flushEffects();
    check("one outside the platform's view is visible, and says why", outside === true
        && w.__errors.some(e => e.indexOf('useVisible is outside') >= 0), JSON.stringify(w.__errors));
}

console.log('useSeekOnScroll');
{
    // a DOM double: what the hook reads of an element - its place in the tree and in the document, its overflow and
    // its geometry - and what it may write, its scrollTop and its style. Element scroll events do not bubble.
    let order = 0;
    const node = (parent, own) => Object.assign({
        order: order++, parentElement: parent || null, isConnected: true, style: {},
        scrollTop: 0, scrollHeight: 100, clientHeight: 100, clientTop: 0, overflowY: 'visible', rect: { top: 0, bottom: 10 },
        scrollTo({ top }) { this.scrollTop = top; },
        scrollListeners: new Set(),
        addEventListener(type, fn, capture) { if (type === 'scroll' && capture) this.scrollListeners.add(fn); },
        removeEventListener(type, fn, capture) { if (type === 'scroll' && capture) this.scrollListeners.delete(fn); },
        fireScroll(target = this) {
            if (this.parentElement) this.parentElement.fireScroll(target);
            this.scrollListeners.forEach(fn => fn({ target }));
        },
        getBoundingClientRect() { return this.rect; },
        getClientRects() { return this.isConnected ? [this.getBoundingClientRect()] : []; },
        contains(other) { for (let p = other; p; p = p.parentElement) if (p === this) return true; return false; },
        compareDocumentPosition(other) { return other.order > this.order ? 4 : 2; },
    }, own || {});
    const scrolling = { overflowY: 'auto', scrollHeight: 1000, clientHeight: 100, rect: { top: 0, bottom: 100 } };

    // the browser around the hook: the observers of the rows, their boxes and the root, and the timers it settles on
    // run() runs what is due, whatever it schedules on the way, all at once; run.after(ms) lets that much time pass
    // and runs only what has come due by then - a frame is due at once
    const browser = (w) => {
        const timers = [];
        let now = 0;
        w.getComputedStyle = (e) => ({ overflowY: e.overflowY, display: e.display || 'block', boxSizing: e.boxSizing || 'content-box',
            width: typeof e.width === 'number' ? e.width + 'px' : e.width || 'auto', // (as given, with no box of its own)
            paddingLeft: '0px', paddingRight: (e.paddingRight || 0) + 'px', borderLeftWidth: '0px', borderRightWidth: '0px' });
        w.Node = { DOCUMENT_POSITION_FOLLOWING: 4 };
        w.setTimeout = (fn, ms) => timers.push({ fn, due: now + (ms || 0) });
        w.requestAnimationFrame = fn => w.setTimeout(fn, 0);
        w.innerHeight = 100;
        w.clearTimeout = w.cancelAnimationFrame = (id) => { if (id) timers[id - 1] = null; };
        class Observer {
            constructor(callback) { this.callback = callback; this.rows = new Map(); }
            observe(el) { if (!this.rows.has(el)) this.rows.set(el, null); }
            unobserve(el) { this.rows.delete(el); }
            disconnect() { this.rows.clear(); }
        }
        w.IntersectionObserver = class extends Observer {
            constructor(callback, options) {
                super(callback);
                this.steps = options.threshold;
                w.__observer = this;
            }
        };
        const resizes = [];
        w.ResizeObserver = class extends Observer {
            constructor(callback) {
                super(callback);
                resizes.push(el => { if (this.rows.has(el)) callback([{ target: el }]); });
            }
        };
        w.__resized = el => resizes.forEach(notify => notify(el));
        const run = (until = Infinity) => {
            for (let i = 0; i < timers.length; i++) {
                const t = timers[i];
                if (t && t.due <= until) { timers[i] = null; t.fn(); }
            }
        };
        run.after = ms => run(now += ms);
        w.__frame = () => run.after(0);
        return run;
    };
    // the group's controller: it notes each seek, and `answer()` - a request done at once by default - is its promise
    const viewIn = (root, group, answer = () => ({ then: resolve => resolve() })) => {
        const listeners = new Set(), seeks = [];
        const member = { change(row, options) {
            check('a seek keeps the selection', options && options.selection === 'keep');
            seeks.push(row.key);
            return answer();
        } };
        let snapshot, keys;
        return {
            element: root, view: null, group, seeks, controller: group ? { [group]: member } : member,
            store: {
                subscribe(listener) { listeners.add(listener); return () => listeners.delete(listener); },
                getSnapshot: () => snapshot,
                update(list) {
                    const byKey = Object.create(null), next = [];
                    for (const row of list) {
                        byKey[row.key] = row;
                        next.push(row.key);
                    }
                    // A change of current alone leaves the platform's order, and its array, in place.
                    if (!keys || keys.length !== next.length || next.some((key, i) => key !== keys[i])) keys = next;
                    const node = { list, byKey, keys };
                    snapshot = group ? { [group]: node } : node;
                    listeners.forEach(listener => listener());
                },
            },
        };
    };
    const follow = (w, hook, context, rows, options) => {
        makeReact.__ctxValue = context;
        if (context && context.store && rows) context.store.update(rows);
        return render(hook, () => w.lsfusion.useSeekOnScroll(context && context.group, options));
    };
    // a mounted card view over five rows, the first one current; `box` holds the rows
    const mount = (root = node(), box = node(root, scrolling), group = 'o') => {
        const w = load(), run = browser(w);
        const context = root && viewIn(root, group);
        const rowNodes = [], rows = [];
        for (let k = 1; k <= 5; k++) {
            rowNodes.push(node(box));
            rows.push({ key: String(k), current: k === 1 });
        }
        const hook = instance();
        const view = { w, run, box, rowNodes, rows, seeks: context ? context.seeks : [] };
        view.draw = () => {
            const seekRef = follow(w, hook, context, rows.slice(), view.options);
            rows.forEach((row, i) => seekRef(row)(rowNodes[i])); // the commit hands the refs...
            flushEffects();                                      // ...and runs the effects after it
            w.__frame(); // The current must be shown before the user scrolls it away.
        };
        view.draw();
        return view;
    };
    // the observer only says that something crossed, the hook measures what is on screen (by default the third
    // and the fourth rows, the current gone above)
    const scrollAway = ({ w, rowNodes, run }, tops = [-20, -10, 40, 50, 150]) => {
        tops.forEach((top, i) => { rowNodes[i].rect = { top, bottom: top + 10 }; });
        w.__observer.callback([{ target: rowNodes[0] }]);
        run();
    };
    // a click elsewhere makes the last row current, and it is below what the scroller shows
    const currentBelow = (view) => {
        view.rows[0] = { key: '1', current: false };
        view.rows[4] = { key: '5', current: true };
        view.rowNodes[4].rect = { top: 150, bottom: 160 };
        view.draw();
    };

    {
        const w = load(); useFormStore();
        rejects('useSeekOnScroll', w.lsfusion.useSeekOnScroll, "useSeekOnScroll('o')");
    }
    {
        const w = load(), hook = instance(), context = viewIn(node(null), 'o');
        const seekRef = follow(w, hook, context, []);
        check('the owner rendering again leaves memoized rows the same seekRef',
            follow(w, hook, context, []) === seekRef);
    }
    {
        const view = mount(undefined, undefined, null);
        scrollAway(view);
        check("a group's CUSTOM follows its own rows without naming the group", view.seeks.join() === '3', view.seeks.join());
    }
    {
        const view = mount(), { w, box } = view;
        scrollAway(view);
        check('rows scrolling in a box of the view: current is reseated on the edge it left through',
            view.seeks.join() === '3', view.seeks.join());
        check("...and the box's own anchoring is leased away while the hook's holds", box.style.overflowAnchor === 'none');
        currentBelow(view);
        check('...and a current moved from outside is scrolled into view by that box', box.scrollTop === 60, box.scrollTop);
        check('...with nothing in the console', w.__errors.length === 0, JSON.stringify(w.__errors));
    }
    // The inner box scrolls the rows; the outer one, the view's own, stands at the top, or past the view's header, or
    // past it and scrolled back a little since. Then the inner box grows to fit its rows as the outer one shrinks - React
    // keeps every row mounted -, and the outer one takes the scrolling over from where it stands.
    [[0], [30], [30, 10]].forEach(([at, since]) => {
        const outer = node(null, { ...scrolling, scrollTop: at }), inner = node(outer, scrolling);
        const view = mount(outer, inner);
        if (since != null) {
            outer.scrollTop = since;
            outer.fireScroll();
        }
        inner.clientHeight = inner.scrollHeight;
        outer.clientHeight = 80;
        const row = view.rowNodes[0];
        row.getBoundingClientRect = () => ({ top: 150 - outer.scrollTop, bottom: 160 - outer.scrollTop });
        view.w.__resized(outer);
        check('when the inner box stops scrolling the rows, the outer one shows and holds the current: outer box at '
            + [at, since].filter(v => v != null).join(' then '), inner.style.overflowAnchor === undefined
            && outer.style.overflowAnchor === 'none' && row.getBoundingClientRect().bottom === outer.clientHeight, outer.scrollTop);
    });
    {
        const view = mount(), { w, run, box } = view;
        const late = w.__observer; // the browser has a notice of the observer ready ...
        view.options = { enabled: false }; // ... when the view turns the tracking off
        view.draw();
        [-20, -10, 40, 50, 150].forEach((top, i) => { view.rowNodes[i].rect = { top, bottom: top + 10 }; });
        late.callback([{ target: view.rowNodes[0] }]);
        run();
        check('a notice the observer had ready when the tracking was turned off seeks nothing', view.seeks.length === 0
            && box.style.overflowAnchor === undefined, view.seeks.join());
    }
    {
        const view = mount(), { w } = view;
        view.rowNodes[3].parentElement = node(null); // the fourth card drawn through a portal, outside the view
        currentBelow(view);
        for (let i = 0; i < 3; i++) scrollAway(view, [10, 20, 30, 60, 150]);
        check('the edge row a portal draws outside the box: no seek is issued', view.seeks.length === 0,
            view.seeks.join());
        check('...the edge stays outside the box over several measures: the hook says why only once',
            w.__errors.length === 1 && w.__errors[0].indexOf('what scrolls them is outside it') > 0, JSON.stringify(w.__errors));
    }
    {
        const view = mount();
        let top = 0, writes = 0;
        Object.defineProperty(view.box, 'scrollTop', { get: () => top, set: (v) => { writes++; top = v; } });
        view.rows[0] = { key: '1', current: false };
        view.rows[2] = { key: '3', current: true }; // a click on the third row, on screen
        view.rowNodes[2].rect = { top: 20, bottom: 30 };
        view.draw();
        check('a current moved from outside onto a row on screen: the scroll is not written - a smooth scroll going on'
            + ' would stop', writes === 0, writes);
    }
    {
        const root = node(null, scrolling); // the element the view is mounted in is the view's own, scrolling included
        const view = mount(root, root);
        scrollAway(view);
        check('rows scrolling in the element the view is mounted in: the hook follows them', view.seeks.join() === '3'
            && root.style.overflowAnchor === 'none', view.seeks.join());
    }
    {
        const root = node(), box = node(root, { overflowY: 'auto' });
        const view = mount(root, box), { w } = view;
        root.rect = box.rect = { top: 150, bottom: 250 };
        scrollAway(view, [150, 160, 170, 180, 190]);
        check('the page took the whole view below the window, the rows still fit their box: no message and no seek',
            w.__errors.length === 0 && view.seeks.length === 0, JSON.stringify(w.__errors) + ' ' + view.seeks.join());
    }
    {
        const above = node(null, scrolling); // a platform container, or a box another view shares
        const root = node(above);
        const view = mount(root, root), { w } = view;
        scrollAway(view);
        check('rows scrolling only above the view: no seek is issued', view.seeks.length === 0, view.seeks.join());
        check('...nothing is written above the view', above.style.overflowAnchor === undefined && above.scrollTop === 0,
            JSON.stringify(above.style) + ' ' + above.scrollTop);
        check('...and the hook says why', w.__errors.length === 1
            && w.__errors[0].indexOf('useSeekOnScroll does nothing here') > 0, JSON.stringify(w.__errors));
        scrollAway(view);
        currentBelow(view);
        check('...a current moved from outside is not scrolled into view by anything above it', above.scrollTop === 0,
            above.scrollTop);
        check('...and it is said once', w.__errors.length === 1, JSON.stringify(w.__errors));
        Object.assign(root, scrolling);
        w.__resized(root);
        const shown = root.scrollTop === 60 && w.__errors.length === 1;
        root.clientHeight = root.scrollHeight;
        w.__resized(root);
        check('...once the view has shown the current itself, scrolling only above it is reported again',
            shown && w.__errors.length === 2 && w.__errors[1] === w.__errors[0], root.scrollTop + ' ' + JSON.stringify(w.__errors));
    }
    {
        const above = node(null, scrolling), root = node(above);
        const view = mount(root, root), { w } = view;
        check('rows scrolling only above the view, all on screen: the hook says nothing', w.__errors.length === 0,
            JSON.stringify(w.__errors));
        currentBelow(view);
        check('...a current moved out of sight from outside, before any seek: not scrolled into view, and the hook says'
            + ' why', above.scrollTop === 0 && w.__errors.length === 1
            && w.__errors[0].indexOf('useSeekOnScroll does nothing here') > 0, JSON.stringify(w.__errors));
    }
    {
        const portal = node(null, scrolling); // a portal's box: outside the element the view is mounted in
        const view = mount(node(), portal), { w } = view;
        scrollAway(view);
        check('rows a portal draws outside the view: no seek is issued, nothing is written', view.seeks.length === 0
            && portal.style.overflowAnchor === undefined && portal.scrollTop === 0, view.seeks.join());
        check('...and the hook says why', w.__errors.length === 1
            && w.__errors[0].indexOf('what scrolls them is outside it') > 0, JSON.stringify(w.__errors));
        view.options = { enabled: false };
        view.draw();
        view.options = { enabled: true };
        view.draw();
        check('...enabling the hook again reports the same mistake', w.__errors.length === 2 && w.__errors[1] === w.__errors[0],
            JSON.stringify(w.__errors));
    }
    // one view drawing the five rows of 'o', then those of 'p', in the same box (the first one current in each): the
    // hook follows the group the view names; `o.answer` - the promise of a seek of 'o'
    const twoGroups = (root, box) => {
        const w = load(), run = browser(w);
        const o = viewIn(root, 'o', () => o.answer()), p = viewIn(root, 'p');
        const groups = {};
        [o, p].forEach(g => {
            const rows = [1, 2, 3, 4, 5].map(k => ({ key: g.group + k, current: k === 1 }));
            g.store.update(rows);
            groups[g.group] = { w, run, rows, rowNodes: rows.map(() => node(box)), refs: [] };
        });
        makeReact.__ctxValue = { element: root, view: null, controller: { o: o.controller.o, p: p.controller.p }, store: {
            subscribe(listener) { const off = [o, p].map(g => g.store.subscribe(listener)); return () => off.forEach(f => f()); },
            getSnapshot: () => Object.assign({}, o.store.getSnapshot(), p.store.getSnapshot()) } };
        const hook = instance();
        let drawn = null;
        const draw = (group) => {
            const seekRef = render(hook, () => w.lsfusion.useSeekOnScroll(group)), next = groups[group];
            if (drawn) drawn.refs.forEach(ref => ref(null)); // the rows of the other group let go
            next.refs = next.rows.map(row => seekRef(row));
            next.refs.forEach((ref, i) => ref(next.rowNodes[i]));
            drawn = next;
            flushEffects();
            w.__frame();
        };
        return { w, o, p, draw, away: group => scrollAway(groups[group]) };
    };
    {
        const root = node(), { o, p, draw, away } = twoGroups(root, node(root, scrolling));
        let late;
        o.answer = () => ({ then: done => { late = done; } });
        draw('o');
        away('o');
        draw('p'); // the seek of 'o' still in flight
        away('p');
        const before = p.seeks.join();
        late();
        check('the view names another group while a seek is in flight: the hook follows that group and seeks through its'
            + ' member, the seek of the other group standing in no way', o.seeks.join() === 'o3' && before === 'p3'
            && p.seeks.join() === 'p3', o.seeks.join() + ' ' + before + ' ' + p.seeks.join());
    }
    {
        const above = node(null, scrolling), root = node(above); // the rows scroll only above the view
        const { w, draw, away } = twoGroups(root, root);
        draw('o');
        away('o');
        draw('p');
        away('p');
        check('the hook says why it does nothing again when the view names another group',
            w.__errors.length === 2 && w.__errors[1] === w.__errors[0], JSON.stringify(w.__errors));
    }
    {
        const portal = node(null, { overflowY: 'auto', clientHeight: 300, scrollHeight: 500, rect: { top: 300, bottom: 600 } });
        const view = mount(node(), portal), { w } = view;
        w.innerHeight = 900;
        portal.scrollTop = 200;
        scrollAway(view, [100, 200, 300, 400, 590]);
        check("the portal's box clips the current while all the rows fit inside the window: the hook says why",
            w.__errors.length === 1 && w.__errors[0].indexOf('what scrolls them is outside it') > 0, JSON.stringify(w.__errors));
    }
    {
        const view = mount(null), { w } = view;
        scrollAway(view);
        check('a hook outside the view the platform draws does nothing, and says so', view.seeks.length === 0
            && w.__errors.length === 1 && w.__errors[0].indexOf('outside the view') > 0, JSON.stringify(w.__errors));
    }

    // the window the server reads, in a box of the view's own: rows of 10px laid out in their order under a header of
    // the view's (`head` px), 100px of the box on screen, each row's box where its place and the box's scroll put it.
    // show() is one answer of the server - drawn, committed in React's order (the refs of the rows gone let go, the DOM
    // changed, the rows come handed over; a row kept is handed again only if its ref callback changed) and its effects
    // run. With publish() a <List> draws the answer on its own, so the hook's owner need not render. frame() is the
    // browser's next frame: scroll events, the frames asked, then the observer's crossings and the settle. after(ms)
    // lets that much time pass.
    // `shape` - what is not the plain one: the box's client height under a horizontal scrollbar (`clientHeight`), rows
    // `wide` times as wide as the box (the observer's share of a row is its share of the AREA), an inner box around
    // the rows (`inner`) and one around that (`middle`), a footer below the rows (`footer` px), the hook's options, the
    // promise of a request (`answer`)
    const windowed = (shape) => {
        shape = shape || {};
        const w = load(), run = browser(w);
        const height = shape.height || 100, rowHeight = shape.rowHeight || 10;
        const client = shape.clientHeight || height, wide = shape.wide || 1;
        let options = shape.options;
        let laid = [], top = 0, head = 0, scrolled = false, hidden = false;
        const root = node(null, { getClientRects() { return hidden ? [] : [this.rect]; } });
        const box = node(root, { overflowY: 'auto', width: 100, clientWidth: 100, clientHeight: client,
            rect: { top: 0, bottom: height }, getClientRects() { return hidden ? [] : [this.rect]; } });
        const middle = shape.middle ? node(box, shape.middle) : box, rowsIn = shape.inner ? node(middle, shape.inner) : middle;
        const contentHeight = () => head + laid.length * rowHeight + (shape.footer || 0);
        const scrollTo = (v) => { // the browser keeps the scroll within the content
            const next = Math.max(0, Math.min(v, contentHeight() - box.clientHeight));
            if (next !== top) { top = next; scrolled = true; }
        };
        box.scrollTo = ({ top, behavior }) => {
            // A smooth scroll has not moved the box yet in the frame that starts it.
            if (behavior === 'instant' || box.style.scrollBehavior !== 'smooth') scrollTo(top);
        };
        Object.defineProperties(box, {
            scrollHeight: { get: () => hidden ? 0 : contentHeight() },
            scrollTop: { get: () => hidden ? 0 : top, set: v => box.scrollTo({ top: v }) },
        });
        const elements = new Map();
        const rowOf = (n) => {
            if (!elements.has(n)) {
                const el = node(rowsIn, {
                    getClientRects() { // under a display:none an element has no box
                        const i = laid.indexOf(this);
                        if (hidden || this.hidden || i < 0) return [];
                        const at = head + i * rowHeight - top;
                        return [{ top: at, bottom: at + rowHeight }];
                    },
                    getBoundingClientRect() { return this.getClientRects()[0] || { top: 0, bottom: 0 }; },
                    compareDocumentPosition(other) { return laid.indexOf(other) > laid.indexOf(this) ? 4 : 2; },
                });
                Object.defineProperty(el, 'isConnected', { get: () => laid.includes(el) });
                elements.set(n, el);
            }
            return elements.get(n);
        };
        const hook = instance(), context = viewIn(root, 'o', shape.answer);
        let refs = new Map(), seekRef;
        // A reorder can keep every row mounted, so the keys may be given in their new order in place of a range.
        // `replaced` - keys whose element the view draws anew (another element type, a remount): React lets the old
        // one go and hands the new one to the same ref
        const draw = (update) => (from, ...args) => {
            const keys = Array.isArray(from) ? from : Array.from({ length: args.shift() - from + 1 }, (_, i) => from + i);
            const [current, newOptions, replaced] = args;
            if (newOptions) options = newOptions;
            const rows = keys.map(n => ({ key: String(n), current: n === current }));
            update(rows);
            const next = new Map();
            rows.forEach((row, i) => next.set(keys[i], seekRef(row)));
            const anew = (replaced || []).filter(n => refs.has(n) && next.has(n));
            refs.forEach((ref, n) => { if (next.get(n) !== ref || anew.includes(n)) ref(null); });
            anew.forEach(n => elements.delete(n));
            laid = [...next.keys()].map(rowOf);
            scrollTo(top); // a shorter answer can clamp the scroll before the hook sees the new layout
            next.forEach((ref, n) => { if (refs.get(n) !== ref || anew.includes(n)) ref(rowOf(n)); });
            refs = next;
            flushEffects();
        };
        const show = draw(rows => { seekRef = follow(w, hook, context, rows, options); });
        const publish = draw(context.store.update);
        const discard = (newOptions) => {
            follow(w, hook, context, null, newOptions); // only the owner renders, and React never commits it
            makeReact.__effects.length = 0;
        };
        const scroll = () => {
            if (!scrolled) return;
            scrolled = false;
            box.fireScroll();
        };
        const cross = () => {
            scroll();
            const io = w.__observer;
            if (!io) return;
            const entries = [];
            io.rows.forEach((last, el) => {
                const r = el.getBoundingClientRect();
                const seen = Math.max(0, Math.min(r.bottom, box.rect.bottom) - Math.max(r.top, 0)) / rowHeight;
                const ratio = seen / wide, step = io.steps.filter(limit => limit <= ratio).length;
                if (last && last.step === step && last.intersecting === (seen > 0)) return;
                io.rows.set(el, { step, intersecting: seen > 0 });
                entries.push({ target: el, isIntersecting: seen > 0, intersectionRatio: ratio });
            });
            if (entries.length) io.callback(entries);
        };
        const frame = () => {
            scroll();
            w.__frame();
            cross();
            run();
        };
        return { box, seeks: context.seeks, show, publish, discard, subscribe: context.store.subscribe,
                 frame, scroll, cross, after: run.after,
                 scrollTo: (px) => { scrollTo(px); frame(); }, // the user's scroll is independent of scroll-behavior
                 at: (n) => rowOf(n).getBoundingClientRect().top, grow: (px) => { head += px; },
                 hideRow: (n, on) => { rowOf(n).hidden = on; },
                 resize: (height, width = box.width) => { // the client box is rounded to whole pixels
                     box.clientHeight = box.rect.bottom = height;
                     box.width = width;
                     box.clientWidth = Math.round(width);
                     w.__resized(box);
                 },
                 hide: (on) => { hidden = on; }, errors: w.__errors, middle, inner: rowsIn,
                 resized: (n) => w.__resized(n == null ? root : typeof n === 'object' ? n : rowOf(n)) };
    };
    // by default a page of 50, rows 1..150 read, the first one current, the view drawn
    const opened = (shape = {}) => {
        const view = windowed(shape);
        view.show(1, shape.count || 150, shape.current || 1);
        view.frame();
        return view;
    };
    // set to scroll, but with no box of its own (display: contents): no size, no client rects, its width as given
    const noBox = () => ({ overflowY: 'auto', display: 'contents', width: '100%', clientWidth: 0, clientHeight: 0,
        scrollHeight: 0, getClientRects() { return this.display === 'contents' ? [] : [this.rect]; } });
    // ... the user scrolls 111..120 into sight, so the hook reseats the current on 111; the server answers with 111
    // current and the window a page further down, 51..200
    const soughtOnShift = () => {
        const view = opened();
        view.scrollTo(1100);
        view.show(51, 200, 111);
        view.frame();
        return view;
    };
    const deferred = () => { // a request that finishes when the test says so
        const request = { answer: () => ({ then: (done, failed) => { request.done = done; request.failed = failed; } }) };
        return request;
    };
    const reselected = () => {
        const request = deferred();
        const view = opened(request);
        view.scrollTo(1100);
        // The client shows the seek at once, but by the time the owner renders the old current is selected again.
        view.publish(1, 150, 111);
        view.publish(1, 150, 1);
        view.show(1, 150, 1);
        view.frame();
        request.done();
        view.scrollTo(0); // Both moves below start with 1 on screen and 111 out of sight.
        return view;
    };
    // The current first comes among three rows that fit the box. Only the next read needs a scroll to show it.
    const readAround = (view) => {
        view.show([79, 80, 81], 80);
        view.after(0);
        view.show(1, 150, 80);
    };

    // The next frame must find the current in sight already, and its crossings must seek nothing more.
    const checkShown = (what, view, current, top, seeks = '') => {
        const at = view.at(current);
        view.frame();
        check(what, at === top && view.seeks.join() === seeks, at + ' ' + view.seeks.join());
    };
    {
        const view = opened();
        view.publish(1, 150, 111);
        view.frame();
        check("an action's SEEK drawn by <List> alone brings the current to the bottom of the box and leaves it there",
            view.at(111) === 90 && view.seeks.length === 0, view.at(111) + ' ' + view.seeks.join());
        view.show([110, 111, 112], 111);
        view.frame();
        const at = view.at(111);
        view.resize(90); // the three rows still fit: showing the current again must not let its anchor go
        view.show(1, 150, 111);
        view.frame();
        check('dropping a filter keeps the current where it was among the three rows left by the filter',
            at === 10 && view.at(111) === at && view.seeks.length === 0, view.at(111) + ' ' + view.seeks.join());
    }
    {
        const view = opened({ count: 30, current: 30 }); // 30 at the bottom
        view.show([], null);
        view.frame(); // the empty box clamps the scroll to 0
        view.show(1, 30, 30);
        view.frame();
        check('dropping a filter that left no rows shows the current again instead of seeking away from it',
            view.at(30) === 90 && view.seeks.length === 0, view.at(30) + ' ' + view.seeks.join());
    }
    {
        const view = opened({ count: 30, current: 30 });
        view.show([], null); // the empty box clamps the scroll to 0 ...
        view.resized(); // ... and a resize notice runs the frame step before the clamp's scroll event
        view.show(1, 30, 30);
        view.frame();
        check("...also when the frame step comes before the clamp's scroll event",
            view.at(30) === 90 && view.seeks.length === 0, view.at(30) + ' ' + view.seeks.join());
    }
    {
        const view = windowed();
        readAround(view);
        view.after(0);
        checkShown('a current that came while the rows fit is shown as soon as the box scrolls them',
            view, 80, 90);
    }
    {
        const view = windowed();
        readAround(view);
        view.scrollTo(200); // The user scrolls before the frame, leaving 21..30 on screen.
        check('when the rows first overflow, the user keeps the scroll and the measure seeks the edge',
            view.box.scrollTop === 200 && view.seeks.join() === '30', view.box.scrollTop + ' ' + view.seeks.join());
    }
    {
        const view = windowed();
        view.show(1, 10, 10);
        view.after(0);
        view.cross(); // The first observation has a measure due when the header grows and the user scrolls.
        view.grow(100);
        view.box.scrollTop = 50;
        view.after(250); // The timer runs before the browser delivers the scroll event.
        view.frame();
        check("a measure before the user's scroll event keeps the scroll and seeks the edge",
            view.box.scrollTop === 50 && view.seeks.join() === '5', view.box.scrollTop + ' ' + view.seeks.join());
    }
    {
        const view = windowed();
        view.show(1, 150, 111);
        view.scrollTo(1100); // 111 at the top.
        view.show(1, 111, 111); // The shorter window forces 111 to the bottom, but the box still scrolls.
        view.scroll(); // The browser reports the clamp before the frame callback.
        view.after(0);
        readAround(view); // The rows are back before the scroll settles.
        view.frame();
        check("the browser clamping the box for a filter does not count as the user's scroll",
            view.at(80) === 90 && view.seeks.length === 0, view.at(80) + ' ' + view.seeks.join());
    }
    {
        // Guard against taking a scroll the view captures for one that moved the rows up or down.
        const view = windowed();
        readAround(view);
        const header = node(view.box.parentElement, { scrollLeft: 50 });
        header.fireScroll();
        const sibling = node(view.box.parentElement, scrolling);
        sibling.scrollTop = 100;
        sibling.fireScroll();
        view.box.scrollLeft = 50;
        view.box.fireScroll();
        view.frame();
        check('scrolling another list or scrolling the header or rows sideways still lets the current be shown',
            view.at(80) === 90 && view.seeks.length === 0, view.at(80) + ' ' + view.seeks.join());
    }
    {
        const view = opened();
        const sibling = node(view.box.parentElement, scrolling);
        sibling.scrollTop = 100;
        sibling.fireScroll();
        view.after(249);
        view.box.scrollTop = 200;
        view.scroll();
        view.after(1);
        const early = view.seeks.length;
        view.after(249);
        check("scrolling another list does not start the rows' settle timer",
            early === 0 && view.seeks.join() === '21', early + ' ' + view.seeks.join());
    }
    {
        // Guard against carrying a scroll past a measure that had no current to follow.
        const view = opened();
        view.box.scrollTop = 200;
        view.cross();
        view.show(1, 150, null);
        view.after(250);
        readAround(view);
        view.after(0);
        check('when the scroll settled with no current, the next current is shown',
            view.at(80) === 90, view.at(80));
    }
    {
        const view = opened({ current: 150 });
        view.show(1, 150, 1);
        view.after(0);
        view.cross(); // The scroll back to 1 is the hook's own. The next two answers come before it settles.
        readAround(view);
        view.after(0);
        check("the hook's own scroll does not keep it from showing a current no box held",
            view.at(80) === 90, view.at(80));
    }
    {
        // Guard against the new tracking taking the old write for the user's scroll.
        const view = windowed();
        view.show(1, 150, 111);
        view.after(0); // The hook has scrolled to 111. Its scroll event is still to come.
        view.show(1, 150, 111, { enabled: false });
        view.show(1, 150, 111, { enabled: true });
        view.after(0);
        view.cross();
        readAround(view);
        view.after(0);
        check("a scroll left by the hook before it was disabled is not the user's when it is enabled again",
            view.at(80) === 90, view.at(80));
    }
    {
        const view = opened();
        view.box.scrollTop = 100;
        view.publish(1, 150, null);
        view.publish(1, 150, 1);
        view.frame();
        check('the same current after a re-read with no current does not pull the box back as the user scrolls',
            view.box.scrollTop === 100 && view.seeks.join() === '11', view.box.scrollTop + ' ' + view.seeks.join());
    }
    {
        const view = opened({ current: 111 });
        view.publish(1, 150, null); // a re-read with no current: nothing moves for a frame
        view.frame();
        view.publish(1, 150, 111);
        view.frame();
        view.resize(60);
        checkShown('after a frame with no current, a shorter box still shows the current instead of seeking the edge',
            view, 111, 50);
    }
    {
        const view = opened({ current: 111 });
        view.publish(101, 250, null); // the window shifts with no current, and the hook corrects the shift
        view.frame();
        view.publish(101, 250, 111);
        view.frame();
        view.resize(60);
        checkShown('...also when the hook corrected a shift in that frame', view, 111, 50);
    }
    {
        const view = opened({ current: 111 });
        view.publish(1, 110, null); // a re-read with no current, and without 111: the box clamps, its anchor goes
        view.frame();
        view.publish(1, 150, 111);
        view.frame();
        check('a current back after a re-read without it is shown: the clamp in between is not the user\'s scroll',
            view.box.scrollTop === 1010 && view.at(111) === 90 && view.seeks.length === 0,
            view.box.scrollTop + ' ' + view.at(111) + ' ' + view.seeks.join());
    }
    {
        const view = opened();
        view.publish(1, 150, null); // a re-read with no current
        view.frame();
        view.box.scrollTop = 100; // the user scrolls; a resize notice runs the frame step before the scroll event
        view.resized();
        view.publish(1, 150, 1);
        view.resize(60);
        view.frame();
        check("a scroll while there is no current is the user's: a shorter box leaves the user's edge to the measure",
            view.box.scrollTop === 100 && view.seeks.join() === '11', view.box.scrollTop + ' ' + view.seeks.join());
    }
    {
        const view = opened();
        view.publish(2, 150, null); // a re-read with no current, and without 1
        view.frame();
        view.box.scrollTop = 100; // the user scrolls, and the scroll event comes
        view.scroll();
        view.publish(1, 150, 1); // 1 is back, current, before the scroll settles
        view.frame();
        check("...also once its scroll event came, the current's row not drawn: the measure seeks the user's edge",
            view.box.scrollTop === 100 && view.seeks.join() === '11', view.box.scrollTop + ' ' + view.seeks.join());
    }
    // The rows fit the box at first; a re-read with no current overflows it, the user scrolls, and the current is back.
    const fitFirst = (shape) => {
        const view = windowed(shape);
        view.show(1, 5, 5);
        view.frame();
        view.publish(1, 150, null);
        view.frame();
        view.scrollTo(100);
        view.publish(1, 150, 5);
        view.frame();
        return view;
    };
    {
        const view = fitFirst();
        check("...also when the box did not scroll the rows before: the current is not pulled back to",
            view.box.scrollTop === 100, view.box.scrollTop + ' ' + view.seeks.join());
    }
    {
        const view = fitFirst({ inner: { overflowY: 'auto', clientHeight: 1500, scrollHeight: 1500 } });
        check('...nor when an inner box nearer the rows always fits them', view.box.scrollTop === 100,
            view.box.scrollTop + ' ' + view.seeks.join());
    }
    {
        // an inner box scrolls the rows; with no current, the last one still drawn, the user scrolls the outer box
        const view = opened({ inner: { overflowY: 'auto', clientHeight: 200, scrollHeight: 1500 } });
        view.publish(1, 150, null);
        view.frame();
        view.box.scrollTop = 100;
        view.scroll();
        view.inner.scrollHeight = 200; // a filter leaves rows that fit the inner box, the current back
        view.publish(1, 20, 1);
        view.frame();
        check('...nor when the last current is still drawn as the user scrolls an outer box', view.box.scrollTop === 100,
            view.box.scrollTop + ' ' + view.seeks.join());
    }
    {
        const view = opened();
        view.publish(1, 150, 111);
        view.after(0); // the hook shows 111; its scroll event is still to come ...
        view.hide(true); // ... when the view is hidden
        view.frame();
        view.hide(false);
        view.resize(60);
        checkShown("the hook's own scroll that comes while the view is hidden is not the user's when it is shown again",
            view, 111, 50);
    }
    {
        const view = opened();
        // The view defers drawing the shorter window past the frame, so 111 is still at the edge.
        view.subscribe(() => view.scrollTo(1100));
        view.publish(1, 100, 1);
        check('a row still on screen but gone from the rows read is not sought', view.seeks.length === 0, view.seeks.join());
    }
    {
        const view = opened({ count: 12, current: 3 });
        view.show([1, 2, 4, 5, 3, 6, 7, 8, 9, 10, 11, 12], 3);
        view.frame();
        check('a reorder that mounts no row keeps the current where it was on screen', view.at(3) === 20, view.at(3));
        view.hide(true);
        view.publish(1, 12, 3); // the same rows put back in their first order
        view.frame();
        view.hide(false);
        view.publish(1, 12, 3); // values only: the new layout must not become the anchor's base
        view.resized();
        check('a reorder while hidden keeps the current in place even across a publication before the resize',
            view.at(3) === 20, view.at(3));
    }
    {
        const view = soughtOnShift();
        view.subscribe(() => view.grow(30)); // the answer's commit grows the view's header: values only, no row moved
        view.publish(51, 200, 111);
        view.frame();
        check('a publication of values only leaves a row grown above the current for the eye to see',
            view.at(111) === 30 && view.seeks.join() === '111', view.at(111) + ' ' + view.seeks.join());
    }
    {
        const view = opened({ current: 5 });
        view.show(1, 150, 5); // the owner draws the same rows again, with another line in the view's header
        view.grow(30);
        view.frame();
        check('drawing the same rows again leaves a row grown above the current for the eye to see too',
            view.at(5) === 70 && view.seeks.length === 0, view.at(5) + ' ' + view.seeks.join());
    }
    {
        const view = reselected();
        view.scrollTo(1100);
        check('a seek overtaken by a reselect before the owner renders can be asked again',
            view.seeks.join() === '111,111', view.seeks.join());
    }
    {
        const view = reselected();
        view.show(1, 150, 111);
        view.frame();
        check('the row of the overtaken seek made current later from outside is scrolled into view',
            view.at(111) === 90 && view.seeks.join() === '111', view.at(111) + ' ' + view.seeks.join());
    }
    {
        const request = deferred();
        const view = opened(request);
        view.scrollTo(100);
        view.show(1, 150, 11);
        view.frame();
        view.scrollTo(300); // The measure waits for the request, with 31 at the edge.
        // The request can finish after the hook hears of the answer but before React draws it. The shorter
        // window clamps the scroll, so only after the commit is the new edge (21) known.
        view.subscribe(request.done);
        view.show(1, 30, 11);
        view.after(0);
        check('a measure due before the answer is drawn seeks the edge of the new window',
            view.seeks.join() === '11,21', view.seeks.join());
    }
    {
        const request = deferred();
        const view = opened(request);
        view.scrollTo(100);
        view.show(1, 150, 11);
        view.frame();
        view.scrollTo(300); // The measure waits for the request, with 31 at the edge.
        // The request finishes as an answer of values alone comes; its commit grows the header by 30px.
        view.subscribe(request.done);
        view.publish(1, 150, 11);
        view.grow(30);
        const early = view.seeks.join();
        view.after(0);
        check('a measure due before an answer of values alone is drawn seeks the edge it draws, after its commit',
            early === '11' && view.seeks.join() === '11,28', early + ' ' + view.seeks.join());
    }
    {
        const view = opened();
        view.scrollTo(1400);
        view.show(1, 150, 141); // the client shows the seek before the server delivers the shorter last window
        view.scrollTo(1395);
        view.show(51, 160, 141);
        view.frame();
        check('a shorter last window: clamping the scroll does not move the row the hook sought',
            view.seeks.join() === '141' && view.at(141) === 5, view.seeks.join() + ' ' + view.at(141));
    }
    {
        const request = deferred();
        const view = opened(request);
        view.box.scrollTop = 100;
        view.cross();
        view.after(250);
        view.show(1, 150, 11); // the optimistic current has landed, but the request is still in flight
        view.box.scrollTop = 300;
        view.cross();
        view.after(250);
        check('the optimistic current does not release a seek in flight', view.seeks.join() === '11', view.seeks.join());
        view.after(500);
        view.box.scrollTop = 400;
        view.cross();
        view.after(250);
        check('a slow request keeps a second seek in flight from starting', view.seeks.join() === '11', view.seeks.join());
        view.show(1, 150, 11); // the answer keeps the same rows, so there is no new crossing
        view.after(0); // With the answer on screen, only the request still stands in the way of the measure.
        request.done();
        check('a measure skipped during the seek is replayed when it finishes', view.seeks.join() === '11,41',
            view.seeks.join());
    }
    {
        const view = opened();
        view.scrollTo(1100); // the hook seeks 111, and the request is done at once ...
        view.box.scrollTop = 1101; // ... and the rows are measured again before the client draws 111 current
        view.frame();
        check('a row asked is not asked again before it is drawn current, its request done or not',
            view.seeks.join() === '111', view.seeks.join());
    }
    {
        const view = opened({ height: 600, rowHeight: 200, options: { threshold: 0.62 } });
        view.scrollTo(73);
        view.scrollTo(79); // the current goes from 63.5% to 60.5%, within one observer step
        check('scrolling past the threshold without an observer crossing still reseats the current',
            view.seeks.join() === '2', view.seeks.join());
    }
    {
        const view = windowed({ options: { enabled: false } });
        view.show(1, 150, 1);
        view.scrollTo(300);
        view.show(1, 150, 1, { enabled: true });
        view.frame();
        check('enabling scroll following brings the standing current into view before seeking',
            view.box.scrollTop === 0 && view.seeks.length === 0, view.box.scrollTop + ' ' + view.seeks.join());
    }
    {
        // Guard against the row jumping while the box animates the correction.
        const view = opened();
        view.box.style.scrollBehavior = 'smooth';
        view.scrollTo(1100);
        view.show(51, 200, 111);
        view.after(0);
        check('even with scroll-behavior smooth the row sought stays in place as the window shifts',
            view.seeks.join() === '111' && view.at(111) === 0, view.seeks.join() + ' ' + view.at(111));
    }
    {
        const view = soughtOnShift();
        check("the hook's own seek landing on a window a page further: the row it sought stays where it was on screen",
            view.seeks.join() === '111' && view.at(111) === 0, view.seeks.join() + ' ' + view.at(111));
        // ACTIVATE LAST: rows 101..250 read, 250 current - and 111, the row the hook sought, still among them
        view.show(101, 250, 250);
        view.frame();
        check('...then a jump from outside that keeps that row in the window: the new current is scrolled into view',
            view.at(250) >= 0 && view.at(250) <= 90, view.at(250));
        check('...and nothing is sought away from it', view.seeks.join() === '111', view.seeks.join());
        check("...and the box's own anchoring stays leased: the new current holds its place from there on",
            view.box.style.overflowAnchor === 'none', view.box.style.overflowAnchor);
    }
    {
        const view = soughtOnShift();
        // ACTIVATE of 115, a row on screen, 40px down: the window read around it, 40..189 - eleven rows more above
        view.show(40, 189, 115);
        view.frame();
        check('a current moved from outside onto a row on screen, the window shifting under it: it stays where it was',
            view.at(115) === 40, view.at(115));
        check('...and nothing is sought away from it', view.seeks.join() === '111', view.seeks.join());
    }
    {
        const view = opened({ clientHeight: 90 }); // a horizontal scrollbar takes the box's last 10px
        // END from outside: the last row read is current
        view.show(1, 150, 150);
        view.frame();
        check('a current moved from outside to the last row, under a horizontal scrollbar: shown whole above the bar',
            view.at(150) === 80, view.at(150));
        check('...and not sought away from as a row off screen', view.seeks.length === 0, view.seeks.join());
    }
    {
        // the view's own sticky header covers the box's first 20px
        const view = opened({ current: 3, options: { inset: { top: 20 } } });
        view.scrollTo(115); // rows 12 and 13 under the header, row 14 half under it
        check('a sticky header inside the box: a row under it is off screen, the current reseated below it',
            view.seeks.join() === '15', view.seeks.join());
        view.show(1, 150, 13);
        view.frame();
        check('...and a current moved from outside is shown below it', view.at(13) === 20, view.at(13));
    }
    {
        // the view's own sticky footer covers the box's last 20px
        const view = opened({ options: { inset: { bottom: 20 } } });
        view.show(1, 150, 15);
        view.frame();
        check('a sticky footer inside the box: a current moved from outside is shown above it', view.at(15) === 70,
            view.at(15));
        view.scrollTo(50); // the current under the footer, row 14 too
        check('...and a row under it is off screen, the current reseated above it', view.seeks.join() === '13',
            view.seeks.join());
    }
    {
        const view = opened({ wide: 2 }); // a table scrolled sideways: the box shows half of each row
        view.scrollTo(1100);
        check('rows twice as wide as the box: on screen by their height, the current reseated',
            view.seeks.join() === '111', view.seeks.join());
    }
    {
        const view = opened({ options: { threshold: 0 } });
        view.scrollTo(1100); // row 110 ends where the box begins
        check('a threshold of 0: a row that only touches the edge of what the box shows is off screen',
            view.seeks.join() === '111', view.seeks.join());
    }
    {
        const view = opened({ options: { threshold: 0.6 } });
        view.box.scrollTop = 1105; // row 111 half on screen: off it at 0.6, on it at 0.5
        view.cross();
        view.show(1, 150, 1, { threshold: 0.5 }); // the view asks another share while the scroll settles
        check('a threshold changed: the hook goes on where the scroll is, not back to the current row',
            view.box.scrollTop === 1105, view.box.scrollTop);
        view.frame();
        check('...and reseats the current there by the new share', view.seeks.join() === '111', view.seeks.join());
    }
    {
        const calls = [];
        const view = opened({ options: { onSeek: row => calls.push(row.key) } });
        view.discard({ onSeek: () => calls.push('discarded') });
        view.scrollTo(100);
        check('after a discarded render the next seek calls the last committed onSeek',
            calls.join() === '11', calls.join());
    }
    {
        const view = soughtOnShift();
        view.show(51, 200, 113); // a click on 113, 20px down
        view.frame();
        // a click on 115, 40px down, near enough to the edge that its answer reads a page further: 101..250
        view.show(101, 250, 115);
        view.frame();
        check('a click whose answer reads the next page, after another click: the row clicked stays where it was',
            view.at(115) === 40, view.at(115));
        check('...and nothing is sought away from it', view.seeks.join() === '111', view.seeks.join());
    }
    {
        const view = opened();
        // a scroll that goes on: a row crosses the box's edge every 100ms
        for (let i = 1; i <= 6; i++) {
            view.box.scrollTop = i * 100;
            view.cross();
            view.after(100);
        }
        check('a scroll that goes on: the current is reseated while it goes, not once it stops', view.seeks.length > 0,
            view.seeks.join());
    }
    {
        const view = opened({ options: { settle: 100 } });
        view.box.scrollTop = 1100;
        view.scroll(); // the scroll event alone, no crossing
        view.after(99);
        const early = view.seeks.length;
        view.after(1);
        check('a settle of 100ms: the rows on screen are measured 100ms after they scrolled', early === 0
            && view.seeks.join() === '111', early + ' ' + view.seeks.join());
    }
    {
        const view = opened({ current: 10, options: { settle: 100 } });
        view.grow(10); // a line above the current pushes it out of sight: a crossing, no scroll
        view.cross();
        view.after(99);
        const early = view.seeks.length;
        view.after(1);
        check('...also after a crossing with no scroll', early === 0 && view.seeks.join() === '9',
            early + ' ' + view.seeks.join());
    }
    {
        const view = opened();
        view.scrollTo(1100);
        // the client shows the seek at once, and the view draws the current row as another element under the same key
        view.show(1, 150, 111, null, [111]);
        view.frame();
        view.show(51, 200, 111); // the server's answer: the window a page further down
        view.frame();
        check('the row the hook sought drawn anew under its key: it still stays where it was through the shift',
            view.seeks.join() === '111' && view.at(111) === 0, view.seeks.join() + ' ' + view.at(111));
        // a click on 115, drawn anew as the current, its answer reading the next page: 101..250
        view.show(51, 200, 115, null, [111, 115]);
        view.frame();
        view.show(101, 250, 115);
        view.frame();
        check('...and so does a row clicked, drawn anew as the current', view.at(115) === 40 && view.seeks.join() === '111',
            view.at(115) + ' ' + view.seeks.join());
    }
    {
        const request = deferred();
        const view = opened(request);
        view.scrollTo(1100);
        view.show(1, 150, 111); // the client shows the seek at once
        view.frame();
        view.box.scrollTop = 1102; // a scroll while the request is in flight: measured again when it finishes
        view.cross();
        view.after(250);
        view.show(51, 200, 111); // the answer is drawn, its shift not corrected yet (the next frame) ...
        request.done(); // ... when the request finishes
        view.frame();
        check('a request finishing before the shift of its answer is corrected: the row sought stays, nothing more is'
            + ' sought', view.seeks.join() === '111' && view.at(111) === -2, view.seeks.join() + ' ' + view.at(111));
    }
    {
        const view = opened();
        view.scrollTo(1100);
        view.show(51, 200, 111); // the answer: the window a page further down ...
        view.box.scrollTop = 1104; // ... and the user scrolls on before the next frame corrects its shift
        view.frame();
        check("a scroll between an answer and the correction of its shift: the user's scroll is kept",
            view.seeks.join() === '111' && view.at(111) === -4, view.seeks.join() + ' ' + view.at(111));
    }
    {
        const request = deferred();
        const view = opened(request);
        view.scrollTo(1100);
        request.failed(); // the seek fails before the client shows it: 1 is still current
        view.scrollTo(1101);
        check('a seek that failed is asked again, the row still on the edge', view.seeks.join() === '111,111',
            view.seeks.join());
    }
    {
        const view = soughtOnShift();
        // the view's header grows by 30px, mounting no row: the rows on screen go down by as much, and stay there
        view.grow(30);
        view.frame();
        // a click on 115, 70px down: the same window, nothing mounted or gone
        view.show(51, 200, 115);
        view.frame();
        check('a current moved from outside with no row mounted or gone: the box is not corrected for a shift that came'
            + ' before it', view.at(115) === 70 && view.seeks.join() === '111', view.at(115) + ' ' + view.seeks.join());
    }
    {
        const request = deferred();
        const view = opened(request);
        view.scrollTo(1100); // the hook seeks 111 ...
        view.show(1, 150, 130); // ... and before the client draws it, a click elsewhere makes 130 current
        view.frame();
        request.done();
        view.show(1, 150, 111); // later 111 is made current from outside, out of sight above
        view.frame();
        check("a seek overtaken by a move from outside is not taken for the hook's own when its row is made current"
            + ' later: that row is scrolled into view', view.at(111) === 0 && view.seeks.join() === '111',
            view.at(111) + ' ' + view.seeks.join());
    }
    {
        const view = soughtOnShift();
        view.grow(30); // the rows on screen go down by 30px, mounting no row
        view.frame();
        view.show(51, 201, 111); // later a row is mounted at the end of the rows read
        view.frame();
        check('a shift that came with no row mounted or gone is not corrected later, when a row is mounted',
            view.at(111) === 30, view.at(111));
        // a click on 115, 70px down, its answer reading a page further: 101..250
        view.show(101, 250, 115);
        view.frame();
        check('...nor when a click reads the next page: the row clicked stays where it was clicked', view.at(115) === 70,
            view.at(115));
    }
    {
        const view = soughtOnShift();
        view.hide(true); // the view hidden under a display:none - a tab not selected - its rows kept
        view.show(51, 201, 111); // a row mounted at the end while it is hidden ...
        view.hide(false); // ... and the view shown again before the next frame
        view.frame();
        check('rows mounted while the view is hidden: the row the hook holds stays where it was once it is shown again',
            view.at(111) === 0, view.at(111));
    }
    {
        const view = soughtOnShift();
        view.hide(true);
        view.publish(51, 200, 200);
        view.frame();
        view.hide(false);
        view.resized();
        checkShown('a current moved from outside while hidden is shown before the first measure and not sought away from',
            view, 200, 90, '111');
    }
    {
        const view = opened({ height: 95 }); // half of row 10 shows: the observer sees it, below the hook's threshold
        view.hideRow(10, true);
        view.publish(1, 150, 10);
        view.frame();
        view.hideRow(10, false);
        view.frame(); // the crossing alone asks for a measure
        const at = view.at(10);
        check('a current moved from outside onto a row hidden inside the scrolling box is shown and not sought away from',
            at === 85 && view.seeks.length === 0, at + ' ' + view.seeks.join());
    }
    {
        const view = opened();
        view.hideRow(1, true);
        view.scrollTo(100);
        const before = view.seeks.length;
        view.hideRow(1, false);
        view.resized(1); // wholly above the box: no crossing to ask for another measure
        check('a scroll while the current alone is hidden seeks the edge only once the row is displayed again',
            before === 0 && view.seeks.join() === '11', before + ' ' + view.seeks.join());
    }
    {
        const view = soughtOnShift();
        view.hideRow(111, true);
        view.publish(101, 250, 111);
        view.after(0); // the correction is due before any measure
        view.hideRow(111, false);
        view.resized(111);
        check('a shift while the current alone is hidden keeps its place when the row is displayed again',
            view.at(111) === 0, view.at(111));
    }
    {
        const view = opened();
        view.hide(true);
        view.frame(); // the observer tells of the rows leaving the sight, and the settle passes
        view.hide(false);
        view.resized();
        view.frame();
        check('hiding the view and showing it again says nothing in the console and seeks nothing',
            view.errors.length === 0 && view.seeks.length === 0, JSON.stringify(view.errors) + ' ' + view.seeks.join());
    }
    {
        // The page took the view below the window, its rows in no box that scrolls them: a short list with its first
        // row hidden, a long one with its last row hidden.
        const said = (count, hidden) => {
            const view = windowed();
            view.box.overflowY = 'visible';
            view.grow(150);
            view.show(1, count, 2);
            view.hideRow(hidden, true);
            view.frame();
            return view.errors.filter(e => e.includes('useSeekOnScroll does nothing here')).length;
        };
        const short = said(5, 1), tall = said(20, 20);
        check('rows under a display:none do not count: the hook says why only when the rows shown are taller than the window',
            short === 0 && tall === 1, short + ' ' + tall);
    }
    {
        const view = opened({ current: 10 });
        view.resize(95); // only half of row 10 would show
        checkShown('a shorter box keeps the current in sight instead of seeking the new edge', view, 10, 85);
    }
    {
        const view = opened({ current: 10 });
        view.grow(10); // the narrower box wraps a line above the current
        view.resize(100, 80);
        checkShown('a narrower box keeps the current in sight at the same height', view, 10, 90);
    }
    {
        const view = opened({ current: 10 });
        view.grow(10); // a box narrower by less than a pixel wraps a line above the current
        view.resize(100, 99.6);
        checkShown('a box narrower by less than a pixel keeps the current in sight too', view, 10, 90);
    }
    {
        const view = opened({ current: 10 });
        view.box.boxSizing = 'border-box';
        view.grow(10); // the box's padding grows, its width the same, and wraps a line above the current
        view.box.paddingRight = 16;
        view.resized(view.box);
        checkShown('a border-box whose padding grows keeps the current in sight too', view, 10, 90);
    }
    {
        const view = opened();
        view.scrollTo(3); // 70% of the current shows: on screen
        view.box.rect.width = 90; // a transform narrows the box on the page, its layout the same
        view.resized(view.box);
        view.frame();
        check('a transform of the box with nothing laid out anew leaves the scroll alone',
            view.box.scrollTop === 3 && view.seeks.length === 0, view.box.scrollTop + ' ' + view.seeks.join());
    }
    {
        const view = opened();
        Object.assign(view.box, { width: 80, paddingRight: 20 }); // a content-box 80px wide, with 20px of padding
        view.resized(view.box);
        view.frame();
        view.scrollTo(3); // 70% of the current shows: on screen
        Object.assign(view.box, { boxSizing: 'border-box', width: 100 }); // the same box, sized as a border-box
        view.resized(view.box);
        view.frame();
        check('...nor does a box sized another way with nothing laid out anew',
            view.box.scrollTop === 3 && view.seeks.length === 0, view.box.scrollTop + ' ' + view.seeks.join());
    }
    {
        // an element with no box of its own, set to scroll, between the rows and the box: its width is as it is given
        const view = opened({ inner: noBox() });
        view.scrollTo(3); // 70% of the current shows: on screen
        view.inner.width = '100px';
        view.resized(view.inner);
        view.frame();
        check('...nor does the width given to an element with no box of its own', view.box.scrollTop === 3
            && view.seeks.length === 0, view.box.scrollTop + ' ' + view.seeks.join());
    }
    {
        const view = opened({ current: 10, inner: noBox() });
        // the element comes to have a box of its own, and its padding pushes the current down
        Object.assign(view.inner, { display: 'block', width: 100, clientWidth: 100, clientHeight: 1500, scrollHeight: 1500 });
        view.grow(10);
        view.resized(view.inner);
        checkShown('an element set to scroll that comes to have a box of its own keeps the current in sight', view, 10, 90);
    }
    {
        const view = windowed();
        view.show(1, 150, 10);
        view.after(0);
        view.cross(); // the first measure is due before the browser tells of the shorter box
        view.box.clientHeight = view.box.rect.bottom = 95;
        view.after(250);
        checkShown('a measure ahead of the resize notice still shows the current first', view, 10, 85);
    }
    const inner = { overflowY: 'auto', clientHeight: 1500, scrollHeight: 1500 };
    {
        const view = opened({ current: 10, inner });
        view.resize(95); // the rows fit the inner box and the root has not changed size
        checkShown('a resize of the outer box that scrolls the rows shows the current', view, 10, 85);
    }
    {
        const view = opened({ current: 10, inner });
        view.resize(1500); // the rows now fit both boxes
        view.frame();
        view.resize(95);
        checkShown('the outer box still shows the current when it overflows again', view, 10, 85);
    }
    {
        // Both boxes fit the rows at first; then the outer one alone shrinks, and its sticky footer covers row 10.
        const view = opened({ count: 10, current: 10, height: 120, footer: 20, options: { inset: { bottom: 20 } },
            inner: { overflowY: 'auto', clientHeight: 100, scrollHeight: 100 } });
        view.resize(110);
        checkShown('an outer box that first scrolls the rows by its own resize shows the current above its footer',
            view, 10, 80);
    }
    {
        // A block below the rows makes the inner box scroll them at first, the current in sight there. The block goes,
        // the inner box keeping its size, and then the outer box alone shrinks.
        const view = opened({ count: 10, current: 10, inner: { overflowY: 'auto', clientHeight: 100, scrollHeight: 120 } });
        view.inner.scrollHeight = 100;
        view.resize(95);
        checkShown('an outer box beyond the one that scrolled the rows before shows the current when it shrinks', view, 10, 85);
    }
    {
        // a box between the nearest one and the one that scrolls the rows, both fitting the rows
        const fits = { overflowY: 'auto', clientHeight: 1500, scrollHeight: 1500 };
        const view = opened({ middle: { ...fits }, inner: { ...fits } });
        view.scrollTo(3); // 70% of the current shows: on screen
        view.middle.clientHeight = view.middle.scrollHeight = 1520; // a strip below the rows grows it
        view.resized(view.middle);
        view.frame();
        check('a box between them resized with nothing moved in sight leaves the scroll alone',
            view.box.scrollTop === 3 && view.seeks.length === 0, view.box.scrollTop + ' ' + view.seeks.join());
    }
    {
        const view = opened({ current: 4, height: 600, rowHeight: 200, options: { threshold: 0.62 } });
        view.scrollTo(127);
        view.resize(594); // row 4 goes from 63.5% to 60.5%, within one observer step
        checkShown('a resize past the threshold without an observer crossing still shows the current', view, 4, 394);
    }
    {
        const view = opened({ count: 10, current: 10 });
        view.resize(70);
        checkShown('a box that first overflows by its own resize shows the current', view, 10, 60);
    }
    {
        const view = opened({ current: 10 });
        view.box.scrollTop = 10;
        view.cross();
        view.resize(60); // the scroll has not settled: the box now shows 2..7
        view.frame();
        check("a resize during the user's scroll leaves the new edge to the measure",
            view.box.scrollTop === 10 && view.seeks.join() === '7', view.box.scrollTop + ' ' + view.seeks.join());
    }
    {
        const view = opened();
        view.publish(1, 150, 111);
        view.after(0);
        view.cross(); // the scroll that brought 111 into sight has not settled
        view.resize(60);
        checkShown("a resize right after the hook's own scroll still shows the current", view, 111, 50);
    }
    const seeking = () => {
        const request = deferred();
        const view = opened({ ...request, current: 5, height: 600, rowHeight: 200, options: { threshold: 0.62 } });
        view.scrollTo(127); // 5 leaves below, 63.5% of 4 shows
        view.publish(1, 150, 4); // the client shows the seek before the request is done
        view.frame();
        return { view, request };
    };
    {
        const { view, request } = seeking();
        view.resize(594); // 60.5% of 4 still shows: no crossing will ask for a measure
        view.frame();
        check('the resize waits while the seek is in flight', view.at(4) === 473, view.at(4));
        request.done();
        checkShown('a resize within one observer step shows the current when the seek finishes', view, 4, 394, '4');
    }
    {
        const { view, request } = seeking();
        view.resize(400); // a crossing asks for a measure while the request is still in flight
        view.frame();
        request.done();
        checkShown('the resize shows the current before the measure that waited for the seek', view, 4, 200, '4');
    }
    {
        const { view, request } = seeking();
        view.resize(594);
        view.scrollTo(800); // the user's scroll settles before the request is done
        request.done();
        view.frame();
        check("a scroll after a resize during a seek leaves the user's edge to the measure",
            view.box.scrollTop === 800 && view.seeks.join() === '4,5', view.box.scrollTop + ' ' + view.seeks.join());
    }
}

// ---- the registry itself ---------------------------------------------------------------------------------------
console.log('registry');
{
    const w = load(), custom = w.lsfusion.custom;
    const impl = function A() {};
    custom.register('A', impl);
    check('a registered name comes back', custom.get('A') === impl);
    custom.register('A', impl); // the same bundle loaded twice
    check('re-registering the SAME impl is harmless', custom.get('A') === impl);

    let threw = false;
    try { custom.register('A', function () {}); } catch (e) { threw = true; }
    check('a different impl under one name is a hard error', threw);

    check('an unknown name is undefined, not a throw', custom.get('Nope') === undefined);

    // a legacy hand-written global keeps working, and the collision is recorded rather than thrown
    const w2 = load();
    w2.Legacy = function () {};
    const other = function () {};
    w2.lsfusion.custom.register('Legacy', other);
    check('the registry wins over a legacy global', w2.lsfusion.custom.get('Legacy') === other);
    check('the collision is diagnosed', (w2.lsfusion.custom.diagnostics || []).length > 0,
        JSON.stringify(w2.lsfusion.custom.diagnostics));
}

// ---- React cell attachment --------------------------------------------------------------------------------------
console.log('React cell attachment');
{
    const w = load(), elements = new Map(), pending = [];
    w.HTMLElement = function () { this.style = {}; };
    w.customElements = { get: tag => elements.get(tag), define: (tag, type) => elements.set(tag, type) };
    w.document = { createElement: tag => new (elements.get(tag))() };
    w.Promise = { resolve: () => ({ then: callback => pending.push(callback) }) };
    let mounts = 0, unmounts = 0;
    const host = w.lsfusion.__createReactCellHost(() => mounts++, () => unmounts++);
    function connect() {
        host.isConnected = true;
        host.connectedCallback();
    }
    function disconnect() {
        host.isConnected = false;
        host.disconnectedCallback();
    }
    function flush() {
        pending.splice(0).forEach(callback => callback());
    }

    connect();
    disconnect();
    connect();
    flush();
    check('a moved cell is asked where it is drawn again, and is not unmounted', mounts === 2 && unmounts === 0);

    disconnect();
    connect();
    disconnect();
    flush();
    check('multiple moves ending in removal unmount once', mounts === 3 && unmounts === 1);

    connect();
    check('reconnecting after removal mounts again', mounts === 4 && unmounts === 1);
}

// ---- what a host embeds ------------------------------------------------------------------------------------------
console.log('embedding');
{
    const w = load();
    let flushed = 0;
    w.ReactDOM = {
        createPortal: (view, element, key) => ({ portal: true, view, element, key }),
        flushSync: fn => { flushed++; fn(); },
    };
    let seen;
    makeReact.__ctxValue = { view: { entryOf, host, embeds: true,
        mount: (name, host) => { seen = host.lsfEmbedder; return () => host.lsfEmbedder.remove(cell); },
    } };
    const hostOf = instance(), node = { tag: 'host' }, cell = { tag: 'cell' }, other = { tag: 'other' };
    let props = render(hostOf, () => w.lsfusion.usePlatform('GRID(i)'));
    check('a host that embeds nothing has no children', props.children === undefined);
    props.ref(node);
    check('the host says what embeds before the platform moves anything in', seen && seen === node.lsfEmbedder);

    const embedder = node.lsfEmbedder;
    embedder.add(cell, 'the cell view');
    embedder.add(other, 'another view');
    props = render(hostOf, () => w.lsfusion.usePlatform('GRID(i)'));
    check('what the host embeds is drawn as its portals, one a node, each into its own',
        props.children.length === 2 && props.children[0].portal && props.children[0].element === cell
            && props.children[0].view === 'the cell view' && props.children[1].element === other
            && props.children[0].key !== props.children[1].key && flushed === 0, JSON.stringify(props.children));
    // a grid placed whole brings a cell after a cell: a list made for each of them would be the square of them
    const lists = [], maps = vm.runInContext('Map', w).prototype, forEach = maps.forEach; // the registry's own Map
    maps.forEach = function (fn) { lists.push(this); return forEach.call(this, fn); };
    try {
        for (let i = 0; i < 5; i++) {
            const more = { tag: 'more' };
            embedder.add(more, 'more');
            embedder.remove(more);
        }
        check('the list of what a host embeds is made as the host is drawn, not as each comes or leaves', lists.length === 0, lists.length);
        check('...once', render(hostOf, () => w.lsfusion.usePlatform('GRID(i)')).children.length === 2
            && render(hostOf, () => w.lsfusion.usePlatform('GRID(i)')).children.length === 2 && lists.length === 1, lists.length);
    } finally {
        maps.forEach = forEach;
    }
    flushed = 0;
    check('the same embedder at every render', render(hostOf, () => w.lsfusion.usePlatform('GRID(i)').ref) === props.ref
        && node.lsfEmbedder === embedder);
    check('Platform draws them as the children of its div',
        w.lsfusion.Platform({ name: 'x' }).props.children === undefined
            && render(hostOf, () => w.lsfusion.Platform({ name: 'GRID(i)' })).props.children.length === 2);

    embedder.remove(other);
    check('a view that leaves is taken down at once', flushed === 1
        && render(hostOf, () => w.lsfusion.usePlatform('GRID(i)')).children.length === 1);
    embedder.remove(other);
    check('...once', flushed === 1);

    props.ref(null); // the view's unmount double takes the cell out, as the platform parking it does
    check("a view that leaves in a host's ref waits for the commit to end", flushed === 1
        && render(hostOf, () => w.lsfusion.usePlatform('GRID(i)')).children === undefined);

    // a host given ownRoot embeds nothing, and says so to what it holds
    const own = { tag: 'own' }, ownOf = instance();
    const ownProps = render(ownOf, () => w.lsfusion.usePlatform('inner', { ownRoot: true }));
    ownProps.ref(own);
    check('a host given ownRoot says no embedder to what it holds', own.lsfEmbedder === null && ownProps.children === undefined);
    check('...and one told otherwise is placed again',
        render(ownOf, () => w.lsfusion.usePlatform('inner', { ownRoot: false })).ref !== ownProps.ref
            && render(ownOf, () => w.lsfusion.usePlatform('inner', {})).ref
                === render(ownOf, () => w.lsfusion.usePlatform('inner', { ownRoot: false })).ref);

    // a root whose hosts embed nothing - the forms window's, a navigator window's
    makeReact.__ctxValue = { view: { entryOf, host, mount: () => () => {} } };
    const plain = { tag: 'plain' };
    const plainProps = w.lsfusion.usePlatform('form1');
    plainProps.ref(plain);
    check('a host of a root that does not embed is not marked', plain.lsfEmbedder === undefined
        && plainProps.children === undefined);
}

// ---- a tree says when it is there and when it goes ---------------------------------------------------------------
console.log('drawn and gone');
{
    const w = load(), said = [];
    makeReact.__ctxValue = { store: { subscribe: () => () => {}, getSnapshot: () => ({}) },
        view: { drawn: () => said.push('drawn'), gone: () => said.push('gone') } };

    const root = instance();
    render(root, () => w.lsfusion.__root({ name: 'Board', component: () => null, controller: {} }));
    check('nothing is said while the tree is being rendered', said.length === 0);
    flushEffects();
    check('the owner is told once the tree is there', said.join() === 'drawn');
    render(root, () => w.lsfusion.__root({ name: 'Board', component: () => null, controller: {} }));
    flushEffects();
    check('...once', said.join() === 'drawn');
    unmount(root);
    check('...and as it goes', said.join() === 'drawn,gone');
}

// ---- installing the hooks --------------------------------------------------------------------------------------
console.log('hooks');
{
    const w = load();
    const ctx = w.lsfusion.__context;
    w.lsfusion.__installReactHooks(); // idempotent: called again at every mount
    check('the context survives a second install', w.lsfusion.__context === ctx);
    check('useData and useController are there', typeof w.lsfusion.useData === 'function'
        && typeof w.lsfusion.useController === 'function');
    check('Platform is there', typeof w.lsfusion.Platform === 'function');
}

// ---- the client half of the place protocol ----------------------------------------------------------------------
// GwtClientUtils.getPlatformPlaceNames reads the names a template asks for. It is JSNI - a string the Java compiler
// never checks - and it has to find exactly what the server's Custom.mapPlaces finds, or the two ends of one protocol
// drift. The expectations below are the same cases CustomTest states on the server side.
console.log('place names (the real regex, read out of the JSNI)');
{
    const clientSrc = fs.readFileSync(REPO + '/web-client/src/main/java/lsfusion/gwt/client/base/GwtClientUtils.java', 'utf8');
    // scraping a source file is only honest if it cannot quietly match the wrong thing, or nothing
    const patterns = clientSrc.match(/new \$wnd\.RegExp\("<" \+ place \+ "([^"]+)", "gi"\)/g) || [];
    check('the place-name expression is found exactly once', patterns.length === 1, patterns.length);
    const pattern = clientSrc.match(/new \$wnd\.RegExp\("<" \+ place \+ "([^"]+)", "gi"\)/)[1].replace(/\\\\/g, '\\');
    const prefixes = clientSrc.match(/String PLATFORM_PLACE = "([^"]+)"/) || [];
    check('the prefix is read from the source too, not assumed', prefixes[1] === 'platform:', prefixes[1]);
    const names = (template) => {
        const found = new RegExp('<' + prefixes[1] + pattern, 'gi');
        const out = []; let m;
        while ((m = found.exec(template)) !== null) out.push(m[1]);
        return out;
    };

    const cases = [
        ['<div><Platform:orders></div>', ['orders']],
        ['<Platform:a>|<Platform:b>|<Platform:c>', ['a', 'b', 'c']],
        ['<platform:orders>', ['orders']],                  // the prefix is matched either way
        ['<PLATFORM:Orders>', ['Orders']],                  // ...and the name is not
        ['<Platform:a class="x">', ['a']],                  // an attribute ends the name
        ['<Platform:a >', ['a']],
        ['<Platform:a\n>', ['a']],
        ['<Platform:PROPERTY(note).caption>', ['PROPERTY(note).caption']],
        ['<Platform:a/>', ['a']],                           // a wrong spelling still NAMES something
        ['<Platform:🙂зайка>', ['🙂зайка']],
        ['plain markup with no places', []],
        ['<platformfoo><platform-place>', []],              // only the prefix makes a place
        ['<Platform:>', []],                                // no name at all
    ];
    for (const [template, expected] of cases)
        check('names of ' + JSON.stringify(template), JSON.stringify(names(template)) === JSON.stringify(expected),
            JSON.stringify(names(template)));
}

// ---- the docs' examples ---------------------------------------------------------------------------------------
// what the how-to binds out of window.lsfusion before its examples has to be there: a name the registry renamed and a
// destructuring left behind leaves every example after it undefined
console.log("the docs' examples");
{
    const exported = load().lsfusion;
    for (const lang of ['en', 'ru'])
        for (const file of fs.readdirSync(REPO + '/docs/how-to/' + lang).filter(f => f.endsWith('.md'))) {
            const text = fs.readFileSync(REPO + '/docs/how-to/' + lang + '/' + file, 'utf8');
            for (const binding of text.matchAll(/const \{([^}]*)\} = window\.lsfusion/g))
                for (const name of binding[1].split(',').map(n => n.split(':')[0].trim()).filter(n => n))
                    check(lang + '/' + file + ' binds ' + name + ' out of window.lsfusion', name in exported);
        }
}

console.log('\n' + passes + ' passed, ' + failures + ' failed');
process.exit(failures ? 1 : 0);

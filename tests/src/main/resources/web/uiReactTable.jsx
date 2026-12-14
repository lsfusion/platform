// N111: the platform's table as a React view, written against the public API only - the projection (`data`) and the
// controller's members. UiRtGrid is a group's CUSTOM (GRID(g) { custom = 'UiRtGrid'; }): the rows alone, the toolbar
// and the filters staying the platform's. UiRtBox is a container's view over a group's whole BOX: the rows, the
// toolbar, the filter controls and the conditions. Both draw the rows with UiRtTable. What the public API does not
// give is marked GAP in a comment where the table has to guess or to do without.

const UIRT_CSS = `
.uirt-box { display: flex; flex-direction: column; height: 100%; min-height: 0; font-size: 13px; }
.uirt-bar { display: flex; flex-wrap: wrap; gap: 6px; align-items: center; padding: 3px 0; }
.uirt-bar button, .uirt-bar select, .uirt-bar input { font-size: 12px; }
.uirt-info { margin-left: 8px; color: #555; }
.uirt-table { display: flex; flex-direction: column; flex: 1 1 auto; min-height: 120px; height: 100%; box-sizing: border-box;
    outline: none; border: 1px solid #c8ccd0; background: #fff; }
.uirt-head, .uirt-foot { flex: none; overflow: hidden; scrollbar-gutter: stable; background: #f3f5f7; }
.uirt-gap > td { padding: 0; border: 0; height: auto; }
.uirt-body { position: relative; flex: 1 1 0; min-height: 0; overflow: auto; scrollbar-gutter: stable; overflow-anchor: none; }
.uirt-table:focus { border-color: #5b9bd5; }
.uirt-table table { border-collapse: separate; border-spacing: 0; table-layout: fixed; width: max-content; }
.uirt-table th, .uirt-table td { box-sizing: border-box; height: 26px; padding: 0 6px; overflow: hidden; white-space: nowrap;
    text-overflow: ellipsis; border-right: 1px solid #e3e6e8; border-bottom: 1px solid #e3e6e8; }
.uirt-table thead th { position: relative; height: 30px; background: #f3f5f7; font-weight: 600; text-align: left;
    user-select: none; cursor: default; }
.uirt-table tfoot td { background: #f3f5f7; font-weight: 600; }
.uirt-th-inner { display: flex; align-items: center; gap: 4px; overflow: hidden; }
.uirt-th-inner > span { overflow: hidden; text-overflow: ellipsis; }
.uirt-sort { color: #2a6fb0; font-size: 11px; flex: none; }
.uirt-resize { position: absolute; top: 0; right: 0; width: 6px; height: 100%; cursor: col-resize; }
.uirt-table tr.uirt-current > td { background-color: #eaf2fb; }
.uirt-table tr.uirt-selected > td.uirt-colsel { background-color: #cfe2f7; }
.uirt-table td.uirt-focus { box-shadow: inset 0 0 0 2px #2a6fb0; }
.uirt-table td.uirt-num { text-align: right; }
.uirt-table td.uirt-center { text-align: center; }
.uirt-table td.uirt-ro { color: #444; }
.uirt-table td.uirt-disabled { color: #999; }
.uirt-table td.uirt-loading { opacity: 0.55; }
.uirt-table td.uirt-editing { padding: 0; overflow: visible; }
.uirt-editor { width: 100%; height: 25px; box-sizing: border-box; border: 2px solid #2a6fb0; padding: 0 4px; font: inherit; }
.uirt-suggest { position: absolute; z-index: 5; min-width: 160px; max-height: 180px; overflow: auto; background: #fff;
    border: 1px solid #99a; box-shadow: 0 2px 6px rgba(0,0,0,.2); }
.uirt-suggest div { padding: 2px 6px; cursor: default; }
.uirt-suggest div.uirt-on { background: #cfe2f7; }
.uirt-placeholder { color: #aaa; }
.uirt-color { display: inline-block; width: 100%; height: 14px; vertical-align: middle; border: 1px solid #ccc; }
.uirt-filters { display: flex; flex-direction: column; gap: 3px; padding: 3px 0; }
.uirt-cond { display: flex; gap: 4px; align-items: center; }
.uirt-stale { opacity: 0.5; }
`;

(function () {
    if (!document.getElementById('uirt-css')) {
        const style = document.createElement('style');
        style.id = 'uirt-css';
        style.textContent = UIRT_CSS;
        document.head.appendChild(style);
    }
})();

// ===== what a column is

// GAP: nothing says whether an entry of the node is a column of the rows or a panel property / a toolbar action of
// the group - a panel one carries its `value` on the entry itself, which is the only tell, and it fails for a panel
// property the platform draws (no `value` either): this fixture has none
function uiRtIsColumn(entry) {
    return entry != null && !('value' in entry);
}

// GAP: an action has no type of its own (`type` is 'string', its cell's value the string 'true') and its column is one
// of the selection as a property's (`current`, `selected`): the tells left are that no filter takes it, where the view
// has the filters (a BOX), and else that its image is on the row's cell, a property's on the column (this fixture's
// actions in rows have an image)
function uiRtColumns(node) {
    const filtered = node.filterProperties && new Set(node.filterProperties.map(p => p.property));
    const columns = [];
    for (const name of node.properties) {
        const entry = node[name], cell = node.list.length > 0 ? node.list[0][name] : undefined;
        if (!uiRtIsColumn(entry) || entry.hidden)
            continue;
        columns.push({ name, entry, action: filtered ? !filtered.has(name) : cell != null && 'image' in cell });
    }
    return columns;
}

// GAP: a DATE, a DATETIME and a TIME all come as `type: 'date'` with a Date value: the kind is guessed from the
// values of the rows read (a time is a moment of 1990-01-01, a date has no time of day)
function uiRtDateKind(node, name) {
    let kind = null;
    for (const row of node.list) {
        const v = row[name] && row[name].value;
        if (!(v instanceof Date))
            continue;
        if (v.getFullYear() === 1990 && v.getMonth() === 0 && v.getDate() === 1) { kind = kind || 'time'; continue; }
        if (v.getHours() || v.getMinutes() || v.getSeconds())
            return 'datetime';
        kind = 'date';
    }
    return kind || 'date';
}

const uiRtPad = n => (n < 10 ? '0' : '') + n;
const uiRtDateText = d => d.getFullYear() + '-' + uiRtPad(d.getMonth() + 1) + '-' + uiRtPad(d.getDate());
const uiRtTimeText = d => uiRtPad(d.getHours()) + ':' + uiRtPad(d.getMinutes()) + ':' + uiRtPad(d.getSeconds());

// GAP: the scale of a NUMERIC and the user's formats (dates, numbers) are not projected, only a `pattern` the form
// itself gives (a Java format string, which the view would have to interpret): a number is shown as it is, unless
// the cell's `pattern` names the fraction digits
function uiRtFormat(value, type, kind, pattern) {
    if (value == null)
        return '';
    if (type === 'number') {
        const m = pattern && /\.(0+)/.exec(pattern);
        return m ? value.toLocaleString('en-US', { minimumFractionDigits: m[1].length, maximumFractionDigits: m[1].length })
                 : value.toLocaleString('en-US', { maximumFractionDigits: 6 });
    }
    if (type === 'date' && value instanceof Date)
        return kind === 'time' ? uiRtTimeText(value) : kind === 'datetime' ? uiRtDateText(value) + ' ' + uiRtTimeText(value) : uiRtDateText(value);
    if (type === 'json')
        return JSON.stringify(value);
    return String(value);
}

function uiRtParse(text, type, kind) {
    if (text === '' || text == null)
        return { value: null };
    if (type === 'number') {
        const n = Number(String(text).replace(/[\s,]/g, ''));
        return isNaN(n) ? { error: 'not a number' } : { value: n };
    }
    if (type === 'date') {
        let m;
        if (kind === 'time' && (m = /^(\d{1,2}):(\d{2})(?::(\d{2}))?$/.exec(text)))
            return { value: new Date(1990, 0, 1, +m[1], +m[2], +(m[3] || 0)) };
        if ((m = /^(\d{4})-(\d{2})-(\d{2})(?:[ T](\d{1,2}):(\d{2})(?::(\d{2}))?)?$/.exec(text)))
            return { value: new Date(+m[1], +m[2] - 1, +m[3], +(m[4] || 0), +(m[5] || 0), +(m[6] || 0)) };
        return { error: 'not a date' };
    }
    if (type === 'json') {
        try { return { value: JSON.parse(text) }; } catch (e) { return { error: 'not JSON' }; }
    }
    return { value: text };
}

// ===== a cell

// GAP: a color, a link, a file and an image all come as `type: 'string'`: told by the shape of the value
function uiRtCellContent(cell, column, kind) {
    const { Caption } = window.lsfusion;
    const value = cell.value, type = column.entry.type;
    if (type === 'boolean')
        return <input type="checkbox" checked={value === true} readOnly tabIndex={-1}
                      ref={e => { if (e) e.indeterminate = value === null; }}/>;
    if (value == null || value === '')
        return cell.placeholder ? <span className="uirt-placeholder">{cell.placeholder}</span> : null;
    if (type === 'string' && typeof value === 'string') {
        if (/^#[0-9a-f]{6}$/i.test(value))
            return <span className="uirt-color" style={{ background: value }}/>;
        if (/^https?:\/\//.test(value))
            return <a href={value} target="_blank" rel="noreferrer" tabIndex={-1}>{value}</a>;
        if (value.indexOf('<') >= 0)
            return <Caption value={value}/>;
    }
    return uiRtFormat(value, type, kind, cell.pattern);
}

const UiRtCell = React.memo(function UiRtCell({ row, column, kind, focus, colSelected, editing, platformName, api }) {
    const { Platform } = window.lsfusion;
    const name = column.name, entry = column.entry, cell = row[name];
    if (cell === undefined) // a property the platform draws in each row (NOCUSTOM, a CUSTOM render function)
        return <td className={focus ? 'uirt-focus' : undefined} data-col={name}><Platform name={platformName} row={row}/></td>;
    let cls = (entry.type === 'number' ? 'uirt-num' : entry.type === 'boolean' || column.action ? 'uirt-center' : '');
    if (focus) cls += ' uirt-focus';
    if (colSelected) cls += ' uirt-colsel';
    if (cell.readOnly) cls += ' uirt-ro';
    if (cell.disabled) cls += ' uirt-disabled';
    if (cell.loading) cls += ' uirt-loading';
    if (editing) cls += ' uirt-editing';
    const style = (cell.background || cell.foreground) ? { backgroundColor: cell.background, color: cell.foreground } : undefined;
    let content;
    if (editing)
        content = <UiRtEditor row={row} column={column} kind={kind} edit={editing} api={api}/>;
    else if (column.action)
        content = <button disabled={!!cell.disabled || !!cell.readOnly || !!cell.loading} tabIndex={-1}
                          onMouseDown={e => e.stopPropagation()} onClick={() => api.exec(row, column)}>
            <window.lsfusion.Image value={cell.image}/><window.lsfusion.Caption value={entry.caption}/>
        </button>;
    else
        content = uiRtCellContent(cell, column, kind);
    return <td className={cls || undefined} style={style} data-col={name} title={cell.valueTooltip || undefined}>{content}</td>;
});

const UiRtRow = React.memo(function UiRtRow({ row, columns, kinds, focusName, editing, platformPrefix, seekRef, api }) {
    let cls = (row.current ? 'uirt-current' : '') + (row.selected ? ' uirt-selected' : '');
    const style = (row.background || row.foreground) ? { backgroundColor: row.background, color: row.foreground } : undefined;
    return <tr ref={seekRef(row)} className={cls || undefined} style={style} data-key={row.key}>
        {columns.map(column => <UiRtCell key={column.name} row={row} column={column} kind={kinds[column.name]}
                                         focus={row.current && focusName === column.name}
                                         colSelected={!!column.entry.selected}
                                         editing={editing && editing.col === column.name ? editing : null}
                                         platformName={platformPrefix + column.name} api={api}/>)}
    </tr>;
});

// ===== the editor of a cell

// GAP: the editor is the view's own - the platform's editors (masks, the date picker, the suggest list with its
// buttons, a dialog of a change form) are not reachable for a value the view draws; `getValues` in the 'change' mode
// gives the suggestions, and a `select` its options
function UiRtEditor({ row, column, kind, edit, api }) {
    const cell = row[column.name], type = column.entry.type;
    const [text, setText] = React.useState(edit.text);
    const [items, setItems] = React.useState(null);
    const [index, setIndex] = React.useState(-1);
    const input = React.useRef(null), done = React.useRef(false), asked = React.useRef(0);
    React.useEffect(() => {
        const element = input.current;
        element.focus();
        if (edit.select && element.select) element.select();
        api.form.startEditing(element);
        return () => api.form.stopEditing(element);
    }, []);
    const suggest = value => {
        if (type !== 'string' || cell.select) return;
        const mine = ++asked.current;
        api.member[column.name].getValues(value, { row, mode: 'change' }).then(result => {
            if (mine !== asked.current) return;
            setItems(result.data);
            if (result.more) result.more.then(more => { if (mine === asked.current) { setItems(more.data); setIndex(-1); } }, () => {});
        }, () => { if (mine === asked.current) setItems(null); });
    };
    const finish = (commit, move, picked) => {
        if (done.current) return;
        if (commit) {
            let value;
            if (cell.select) {
                value = picked;
            } else {
                const source = picked != null ? picked : text;
                if (cell.regexp && source !== '' && !new RegExp('^(?:' + cell.regexp + ')$').test(source)) {
                    input.current.setCustomValidity(cell.regexpMessage || 'invalid value');
                    input.current.reportValidity();
                    return;
                }
                const parsed = uiRtParse(source, type, kind);
                if (parsed.error) {
                    input.current.setCustomValidity(parsed.error);
                    input.current.reportValidity();
                    return;
                }
                value = parsed.value;
            }
            done.current = true;
            api.commit(row, column, value, move);
        } else {
            done.current = true;
            api.cancel();
        }
    };
    const onKeyDown = e => {
        e.stopPropagation();
        const picked = () => cell.select ? null : items && items[index] ? items[index].rawString : null;
        if (e.key === 'Escape') { e.preventDefault(); finish(false); }
        else if (cell.select && (e.key === 'Enter' || e.key === 'Tab')) { if (e.key === 'Enter') e.preventDefault(); finish(false); } // nothing picked: as it was
        else if (e.key === 'Enter') { e.preventDefault(); finish(true, null, picked()); }
        else if (e.key === 'Tab') finish(true, 'leave', picked()); // the focus goes on, as from the platform's editor
        else if (items && e.key === 'ArrowDown') { e.preventDefault(); setIndex(Math.min(index + 1, items.length - 1)); }
        else if (items && e.key === 'ArrowUp') { e.preventDefault(); setIndex(Math.max(index - 1, -1)); }
    };
    if (cell.select) {
        const list = cell.select.list;
        return <select ref={input} className="uirt-editor" defaultValue={String((list.find(o => o.selected) || {}).key)}
                       onKeyDown={onKeyDown} onMouseDown={e => e.stopPropagation()}
                       onChange={e => finish(true, null, list.find(o => String(o.key) === e.target.value) || null)}
                       onBlur={() => finish(false)}>
            {!cell.select.notNull && <option value="undefined"></option>}
            {list.map(o => <option key={o.key} value={String(o.key)}>{o.value}</option>)}
        </select>;
    }
    const inputType = type === 'date' ? (kind === 'time' ? 'time' : kind === 'datetime' ? 'datetime-local' : 'date') : 'text';
    return <React.Fragment>
        <input ref={input} className="uirt-editor" type={inputType} step={inputType === 'text' || inputType === 'date' ? undefined : 1}
               value={inputType === 'datetime-local' ? text.replace(' ', 'T') : text} placeholder={cell.placeholder}
               onChange={e => { e.target.setCustomValidity(''); let t = inputType === 'datetime-local' ? e.target.value.replace('T', ' ') : e.target.value; if (type === 'number') t = t.replace(/[^0-9.,\- ]/g, ''); setText(t); setIndex(-1); suggest(t); }}
               onKeyDown={onKeyDown} onMouseDown={e => e.stopPropagation()} onDoubleClick={e => e.stopPropagation()}
               onBlur={() => finish(true, null)}/>
        {items && items.length > 0 && <div className="uirt-suggest">
            {items.map((item, i) => <div key={i} className={i === index ? 'uirt-on' : undefined}
                                         onMouseDown={e => { e.preventDefault(); e.stopPropagation(); finish(true, null, item.rawString); }}>
                {item.displayString}</div>)}
        </div>}
    </React.Fragment>;
}

// ===== the table

// a row's place in the content of the box that scrolls it: changed by a shift of the rows above, not by a scroll
const uiRtLayoutTop = (box, el) => el.getBoundingClientRect().top - box.getBoundingClientRect().top + box.scrollTop;

// node / member: the group's node and member, where its rows are drawn; form: the form's controller; batch: the
// form's batch; platformPrefix: what a <Platform name row/> of a column is named with before the column's name
// ('' in a group's CUSTOM, '<group>.' in a container's view); commands: the filter commands, where the view has them
function UiRtTable({ node, member, form, batch, platformPrefix, commands, stale }) {
    const { Caption, Image, useSeekOnScroll } = window.lsfusion;
    const options = node.options;
    // the columns keep their identity while their entries do, so that a row whose data did not change is not drawn again
    const built = uiRtColumns(node), kept = React.useRef(built);
    if (kept.current.length !== built.length || kept.current.some((c, i) => c.name !== built[i].name || c.entry !== built[i].entry || c.action !== built[i].action))
        kept.current = built;
    const columns = kept.current;
    const [widths, setWidths] = React.useState({});
    const [editing, setEditing] = React.useState(null); // {key, col, text, select}
    const scroller = React.useRef(null), outer = React.useRef(null);
    // GAP: the hook counts a row as on screen by the share of its AREA in sight (60 %), so of rows wider than the box
    // - a table scrolled sideways - none ever is, and the hook seeks nothing at all; the share asked for is scaled here
    // by the part of a row's width the box can show
    const [shown, setShown] = React.useState(1);
    React.useLayoutEffect(() => {
        const box = scroller.current, table = box && box.firstElementChild;
        if (!table) return undefined;
        // kept while it still fits: a new threshold starts the hook anew, and the current row is then news to it -
        // it would be scrolled back into view
        const measure = () => {
            const ratio = Math.min(1, box.clientWidth / Math.max(1, table.offsetWidth));
            setShown(was => ratio >= was && ratio <= was * 1.3 ? was : Math.max(0.01, Math.floor(90 * ratio) / 100));
        };
        measure();
        const observer = new ResizeObserver(measure);
        observer.observe(box); observer.observe(table);
        return () => observer.disconnect();
    }, []);
    const seekNow = useSeekOnScroll(member, { enabled: !editing, threshold: 0.6 * shown }), seekLive = React.useRef(seekNow);
    seekLive.current = seekNow;
    const seekRef = React.useCallback(row => seekLive.current(row), []);
    if (editing && (!(editing.key in node.byKey) || !columns.some(c => c.name === editing.col)))
        setEditing(null); // its row left the rows read, or its column is hidden now
    const live = React.useRef(null);
    live.current = { node, member, columns, editing };

    const kindsNow = {}, kindsKept = React.useRef(kindsNow);
    for (const column of columns)
        if (column.entry.type === 'date') kindsNow[column.name] = uiRtDateKind(node, column.name);
    if (Object.keys(kindsNow).length !== Object.keys(kindsKept.current).length || Object.keys(kindsNow).some(k => kindsNow[k] !== kindsKept.current[k]))
        kindsKept.current = kindsNow;
    const kinds = kindsKept.current;

    const focusColumn = columns.find(c => c.entry.current) || null;
    const focusName = focusColumn ? focusColumn.name : null;

    // the current cell kept in sight sideways (the rows are the seek hook's) ...
    const currentRow = node.list.find(r => r.current);
    const currentKey = currentRow ? currentRow.key : null;
    React.useLayoutEffect(() => {
        const box = scroller.current;
        const td = box && box.querySelector('tr.uirt-current > td.uirt-focus');
        if (!td) return;
        const b = box.getBoundingClientRect(), r = td.getBoundingClientRect();
        if (r.left < b.left) box.scrollLeft -= b.left - r.left;
        else if (r.right > b.left + box.clientWidth) box.scrollLeft += r.right - (b.left + box.clientWidth);
    }, [focusName, currentKey]);
    // ... held where it is through a shift of the rows read: GAP - a click on a row near the edge of the rows read
    // makes the server read the next page, and the hook, which holds only a row it sought itself, lets the rows
    // shift under the box; the clicked row leaves the screen and the hook then moves the current to a visible one.
    // While the hook holds its own row (it marks the box with overflow-anchor: none) the correction is the hook's
    const held = React.useRef(null);
    React.useLayoutEffect(() => {
        const box = scroller.current, was = held.current;
        const tr = box && box.querySelector('tr.uirt-current');
        const top = tr ? uiRtLayoutTop(box, tr) : 0;
        if (tr && was && was.key === currentKey && was.top !== top && box.style.overflowAnchor !== 'none')
            box.scrollTop += top - was.top;
        held.current = tr ? { key: currentKey, top: uiRtLayoutTop(box, tr) } : null;
    }, [currentKey, node.list]);
    // ... and down: GAP - the hook brings a current row moved from outside into the box's whole rectangle, the
    // horizontal scrollbar's strip included, so the last row stays half under it, counts as off screen and the hook
    // then moves the current to the row above
    React.useLayoutEffect(() => {
        const reveal = () => {
            const box = scroller.current;
            const tr = box && box.querySelector('tr.uirt-current');
            if (!tr || box.style.overflowAnchor === 'none') return; // the row the hook sought: its own to hold
            const over = tr.getBoundingClientRect().bottom - (box.getBoundingClientRect().top + box.clientHeight);
            if (over > 0 && over < tr.offsetHeight) box.scrollTop += over;
        };
        reveal();
        const frame = requestAnimationFrame(reveal); // after the hook's own move, which comes in its effect
        return () => cancelAnimationFrame(frame);
    }, [currentKey]);

    const api = React.useMemo(() => {
        const select = e => e && e.shiftKey ? 'extend' : 'start';
        const api = {
            member, form,
            canSelect: typeof member.properties === 'object' && member.properties != null && typeof member.properties.change === 'function',
            // the current cell: the row and the column changed in one request
            move(row, name, selection) {
                const { member, columns } = live.current;
                // a column whose cells the platform draws (NOCUSTOM) is no column of the selection: the request refuses it
                const column = columns.find(c => c.name === name);
                if (!api.canSelect || name == null || !column || !('selected' in column.entry))
                    return member.change(row, selection === 'start' ? undefined : { selection });
                return batch(() => {
                    member.change(row, { selection });
                    member.properties.change(name, { selection });
                });
            },
            exec(row, column) {
                const entry = column.entry;
                if (entry.askConfirm && !window.confirm(entry.askConfirmMessage || 'Are you sure?'))
                    return;
                live.current.member[column.name].exec(row).catch(() => {});
            },
            commit(row, column, value, move) {
                setEditing(null);
                if (move !== 'leave') outer.current.focus({ preventScroll: true });
                const entry = column.entry, cell = row[column.name];
                const same = !cell.select && (value === cell.value || (value instanceof Date && cell.value instanceof Date && +value === +cell.value));
                if (!same && !(entry.askConfirm && !window.confirm(entry.askConfirmMessage || 'Are you sure?')))
                    live.current.member[column.name].change(value, row).catch(() => {});
            },
            cancel() {
                setEditing(null);
                outer.current.focus({ preventScroll: true });
            },
            // the next / previous cell, going on to the next / previous row at the end of one
            step(delta, selection) {
                const { node, columns } = live.current;
                const names = uiRtCellColumns(columns);
                const current = node.list.findIndex(r => r.current);
                if (current < 0 || !names.length) return;
                let ci = names.indexOf((columns.find(c => c.entry.current) || {}).name) + delta, ri = current;
                if (ci >= names.length) { ci = 0; ri++; }
                else if (ci < 0) { ci = names.length - 1; ri--; }
                if (ri < 0 || ri >= node.list.length) return;
                api.move(node.list[ri], names[ci], selection);
            },
            start(row, column, text, select) {
                const cell = row[column.name];
                if (!cell || column.action || cell.readOnly || cell.disabled)
                    return false;
                if (column.entry.type === 'boolean') { // a checkbox: flipped at once, TBOOLEAN going through its three values
                    // GAP: a TBOOLEAN is not told from a BOOLEAN, so one cycle serves both - false, true, NULL (a BOOLEAN's NULL is
                    // its false) -, which is not the order the platform's three-state checkbox goes in
                    api.commit(row, column, cell.value === false ? true : cell.value === true ? null : false, null);
                    return true;
                }
                setEditing({ key: row.key, col: column.name, text, select });
                return true;
            }
        };
        return api;
    }, [member, form, batch]);

    const rowOf = target => {
        const tr = target.closest && target.closest('tr[data-key]');
        return tr ? node.byKey[tr.getAttribute('data-key')] : null;
    };
    const columnOf = target => {
        const td = target.closest && target.closest('td[data-col]');
        return td ? columns.find(c => c.name === td.getAttribute('data-col')) : null;
    };

    // a column whose cells the platform draws in each row (NOCUSTOM): no column of the selection
    const platformCell = column => column && !column.action && !('selected' in column.entry);
    const onMouseDown = e => {
        if (e.button !== 0) return;
        const row = rowOf(e.target), column = columnOf(e.target);
        if (!row || platformCell(column)) return; // the platform's, and its row changed on the way down
        if (editing && document.activeElement && document.activeElement !== outer.current) document.activeElement.blur(); // the editor commits by its blur
        e.preventDefault(); // the focus is the table's, not the box's that scrolls
        outer.current.focus({ preventScroll: true });
        const wasCurrent = row.current && column && column.entry.current;
        api.move(row, column ? column.name : null, e.shiftKey ? 'extend' : e.ctrlKey || e.metaKey ? 'keep' : 'start');
        if (wasCurrent && column.entry.type === 'boolean')
            api.start(row, column);
    };
    // a cell the platform draws takes the press itself - its editor, its focus - and stops the mousedown on its way
    // up, so its row is made current here, as the mousedown comes down (a mouse's, not a touch that starts a scroll)
    const onMouseDownCapture = e => {
        if (e.button !== 0) return;
        const row = rowOf(e.target), column = columnOf(e.target);
        if (row && platformCell(column) && !row.current)
            api.move(row, null, e.shiftKey ? 'extend' : e.ctrlKey || e.metaKey ? 'keep' : 'start');
    };
    const onMouseOver = e => { // a drag extends the range - over the columns of the selection: a press on a cell the
        // platform draws opens its editor under the pointer, and the mouseover that comes with it is no drag
        if (e.buttons !== 1 || editing) return;
        const row = rowOf(e.target), column = columnOf(e.target);
        if (row && column && !column.action && !platformCell(column) && !(row.current && column.entry.current))
            api.move(row, column.name, 'extend');
    };
    const onDoubleClick = e => {
        const row = rowOf(e.target), column = columnOf(e.target);
        if (row && column && row[column.name])
            api.start(row, column, uiRtEditText(row, column, kinds[column.name]), true);
    };

    const page = () => { const tr = scroller.current.querySelector('tr[data-key]'); return Math.max(1, Math.floor(scroller.current.clientHeight / (tr ? tr.offsetHeight : 26)) - 1); };
    const onKeyDown = e => {
        if (editing) return;
        const list = node.list, index = list.findIndex(r => r.current), row = index >= 0 ? list[index] : null;
        const selection = e.shiftKey ? 'extend' : 'start';
        const ctrl = e.ctrlKey || e.metaKey;
        const names = uiRtCellColumns(columns);
        const to = (ri, name) => { if (list.length) api.move(list[Math.max(0, Math.min(list.length - 1, ri))], name, selection); };
        let handled = true;
        switch (e.key) {
            case 'ArrowDown': to(index + 1, focusName); break;
            case 'ArrowUp': to(index - 1, focusName); break;
            case 'ArrowRight': api.step(1, selection); break;
            case 'ArrowLeft': api.step(-1, selection); break;
            case 'PageDown': to(index + page(), focusName); break;
            case 'PageUp': to(index - page(), focusName); break;
            case 'Home':
                if (ctrl) member.change(form.HOME, { selection });
                else if (row && names.length) api.move(row, names[0], selection);
                break;
            case 'End':
                if (ctrl) member.change(form.END, { selection });
                else if (row && names.length) api.move(row, names[names.length - 1], selection);
                break;
            case 'Enter': // on an action's cell it runs the action, as in the platform's table
                if (ctrl) handled = false;
                else if (!e.shiftKey && row && focusColumn && focusColumn.action) api.exec(row, focusColumn);
                else api.step(e.shiftKey ? -1 : 1, selection);
                break;
            case 'F2':
                if (row && focusColumn) api.start(row, focusColumn, uiRtEditText(row, focusColumn, kinds[focusName]), false);
                break;
            case 'Delete': case 'Backspace':
                // the editor opened empty, as the platform's; a checkbox is cleared at once
                if (row && focusColumn && row[focusName] && focusColumn.entry.type === 'boolean') {
                    if (!row[focusName].readOnly && !row[focusName].disabled) api.commit(row, focusColumn, null, null);
                } else if (row && focusColumn)
                    api.start(row, focusColumn, '', false);
                break;
            case 'F3':
                if (!commands) handled = false;
                else if (e.shiftKey) commands.reset();
                else commands.add(e.altKey);
                break;
            case 'Escape':
                if (commands && commands.hasConditions()) commands.reset(); else handled = false;
                break;
            case ' ':
                if (row && focusColumn && focusColumn.entry.type === 'boolean') api.start(row, focusColumn);
                else handled = false;
                break;
            default:
                if (ctrl && (e.key === 'a' || e.key === 'A') && member.selectAll) member.selectAll();
                else if (!ctrl && !e.altKey && e.key.length === 1 && row && focusColumn) {
                    // a typed character starts the edit with it - and, on a cell that cannot be changed, a quick filter
                    const editable = row[focusName] && !row[focusName].readOnly && !row[focusName].disabled && !focusColumn.action;
                    if (editable && focusColumn.entry.type === 'number' && !/[0-9-]/.test(e.key)) {} // not a number's character
                    else if (!api.start(row, focusColumn, e.key, false) && commands && !focusColumn.action)
                        commands.quick(focusColumn, e.key);
                } else handled = false;
        }
        if (handled) { e.preventDefault(); e.stopPropagation(); }
    };

    const onCopy = e => {
        if (editing || !member.copy) return;
        e.preventDefault();
        member.copy().then(text => navigator.clipboard.writeText(text), () => {});
    };
    const onPaste = e => {
        if (editing || !member.paste) return;
        e.preventDefault();
        const text = e.clipboardData.getData('text/plain');
        if (/[\t\n]/.test(text.replace(/\r?\n$/, '')) && !window.confirm('Paste several values?'))
            return;
        member.paste(text).catch(() => {});
    };

    // a header: a double click sorts by the column alone, with Ctrl adds it or turns it, with Shift takes it off
    const sort = (e, column) => {
        if (column.entry.noSort || column.action || !node.orders) return;
        const name = column.name, order = node.orders.find(o => o.property === name);
        if (e.shiftKey) member.orders.change({ property: name });
        else if (e.ctrlKey || e.metaKey) member.orders.change({ property: name, desc: order ? !order.desc : false });
        else member.orders.change([{ property: name, desc: order ? !order.desc : false }]);
    };
    const resize = (e, column) => {
        e.preventDefault(); e.stopPropagation();
        const th = e.target.parentElement, startX = e.clientX, startWidth = th.offsetWidth, name = column.name;
        const moveHandler = ev => setWidths(w => Object.assign({}, w, { [name]: Math.max(20, startWidth + ev.clientX - startX) }));
        const up = () => { document.removeEventListener('mousemove', moveHandler); document.removeEventListener('mouseup', up); };
        document.addEventListener('mousemove', moveHandler);
        document.addEventListener('mouseup', up);
    };

    // GAP: a column's width, alignment, sticky and class are design data the projection does not carry: the widths
    // here are the view's own defaults by the value's type
    const widthOf = column => widths[column.name] || (options && options.widths && options.widths[column.name])
        || (column.entry.type === 'boolean' ? 70 : column.entry.type === 'number' ? 90 : column.entry.type === 'date' ? (kinds[column.name] === 'datetime' ? 150 : 100) : 140);
    const hasFooter = columns.some(c => c.entry.footer != null);

    // the header and the footer stand outside the box that scrolls the rows, following it sideways: the seek hook
    // takes the whole box for the rows' viewport, so a sticky header or footer inside it would cover the current row
    const colgroup = <colgroup>{columns.map(c => <col key={c.name} style={{ width: widthOf(c) }}/>)}</colgroup>;
    const head = React.useRef(null), foot = React.useRef(null);
    const windowed = columns.some(column => !column.action && !('selected' in column.entry));
    const [, redraw] = React.useState(0);
    const rowHeight = React.useRef(37), windowAt = React.useRef(0);
    React.useLayoutEffect(() => {
        const tr = windowed && scroller.current && scroller.current.querySelector('tr[data-key]');
        const h = tr ? tr.getBoundingClientRect().height : 0; // not offsetHeight: a row's height is no whole number of pixels
        if (h && Math.abs(h - rowHeight.current) > 0.01) { rowHeight.current = h; redraw(n => n + 1); }
    });
    React.useLayoutEffect(() => {
        const box = scroller.current;
        if (!windowed || !box) return undefined;
        let height = box.clientHeight;
        const observer = new ResizeObserver(() => { if (box.clientHeight !== height) { height = box.clientHeight; redraw(n => n + 1); } });
        observer.observe(box);
        return () => observer.disconnect();
    }, [windowed]);
    const drawRow = row =>
        <UiRtRow key={row.key} row={row} columns={columns} kinds={kinds} focusName={row.current ? focusName : null}
                 editing={editing && editing.key === row.key ? editing : null}
                 platformPrefix={platformPrefix} seekRef={seekRef} api={api}/>;
    const onScroll = e => {
        if (head.current) head.current.scrollLeft = e.target.scrollLeft;
        if (foot.current) foot.current.scrollLeft = e.target.scrollLeft;
        if (windowed && Math.abs(Math.floor(e.target.scrollTop / rowHeight.current) - windowAt.current) >= 4)
            redraw(n => n + 1);
    };
    // Rows with cells the platform draws are heavy (a panel renderer a cell), so only the rows in sight - and the
    // current and the edited ones - are drawn, the others stand as gaps of their height. The rows are of one height
    // here: rows of several heights would move the window by each measure, back and forth
    const body = [];
    let drawnAt = 0;
    if (!windowed)
        for (const row of node.list) body.push(drawRow(row));
    else {
        const box = scroller.current, h = rowHeight.current, n = node.list.length;
        const top = box ? box.scrollTop : 0, height = box ? box.clientHeight : 600;
        const from = Math.max(0, Math.floor(top / h) - 8), to = Math.min(n, Math.ceil((top + height) / h) + 8);
        drawnAt = Math.floor(top / h);
        // the current row (the seek hook has to find it) and the edited one (its editor holds a draft) always drawn
        const always = [node.list.findIndex(r => r.current), editing ? node.list.findIndex(r => r.key === editing.key) : -1];
        const indexes = [];
        for (let i = from; i < to; i++) indexes.push(i);
        for (const i of always) if (i >= 0 && (i < from || i >= to) && indexes.indexOf(i) < 0) indexes.push(i);
        indexes.sort((a, b) => a - b);
        let prev = -1;
        const gap = (count, at) => { if (count > 0) body.push(<tr key={'gap' + at} className="uirt-gap" style={{ height: count * h }}><td colSpan={columns.length}/></tr>); };
        for (const i of indexes) { gap(i - prev - 1, i); body.push(drawRow(node.list[i])); prev = i; }
        gap(n - 1 - prev, n);
    }
    // what is DRAWN, not what a render computed: a render may be dropped, and the scroll is compared with the rows
    // that are there; a scroll corrected between the render and its commit is caught here too
    React.useLayoutEffect(() => {
        windowAt.current = drawnAt;
        const box = scroller.current;
        if (windowed && box && Math.abs(Math.floor(box.scrollTop / rowHeight.current) - drawnAt) >= 4)
            redraw(n => n + 1);
    });
    return <div ref={outer} className={'uirt-table' + (stale ? ' uirt-stale' : '')} tabIndex={0}
                onKeyDown={onKeyDown} onCopy={onCopy} onPaste={onPaste}>
        <div className="uirt-head" ref={head}><table>
            {colgroup}
            <thead><tr>{columns.map(column => {
                const order = node.orders ? node.orders.findIndex(o => o.property === column.name) : -1;
                return <th key={column.name} data-col={column.name} title={column.entry.tooltip || undefined}
                           onDoubleClick={e => sort(e, column)}>
                    <div className="uirt-th-inner">
                        <Image value={column.action ? null : column.entry.image}/>
                        <span><Caption value={column.entry.caption}/></span>
                        {order >= 0 && <span className="uirt-sort">{node.orders[order].desc ? '▼' : '▲'}{node.orders.length > 1 ? order + 1 : ''}</span>}
                    </div>
                    <div className="uirt-resize" onMouseDown={e => resize(e, column)} onDoubleClick={e => e.stopPropagation()}/>
                </th>;
            })}</tr></thead>
        </table></div>
        <div className="uirt-body" ref={scroller} tabIndex={-1} onScroll={onScroll} onMouseDownCapture={onMouseDownCapture} onMouseDown={onMouseDown} onMouseOver={onMouseOver} onDoubleClick={onDoubleClick}><table>
            {colgroup}
            <tbody>{body}</tbody>
        </table></div>
        {hasFooter && <div className="uirt-foot" ref={foot}><table>
            {colgroup}
            <tfoot><tr>{columns.map(c =>
                <td key={c.name} className={c.entry.type === 'number' ? 'uirt-num' : undefined}>
                    {c.entry.footer == null ? null : typeof c.entry.footer === 'number' ? uiRtFormat(c.entry.footer, 'number') : uiRtFormat(c.entry.footer, c.entry.type, kinds[c.name])}
                </td>)}</tr></tfoot>
        </table></div>}
    </div>;
}

// the columns the keys step through, an action's too, as in the platform's table - not a column the platform draws in
// each row (the request refuses it - the row alone would change, and the key would stand on the same column again)
function uiRtCellColumns(columns) {
    return columns.filter(c => 'selected' in c.entry).map(c => c.name);
}

function uiRtEditText(row, column, kind) {
    const cell = row[column.name];
    if (cell.value == null) return '';
    if (column.entry.type === 'number') return String(cell.value);
    return uiRtFormat(cell.value, column.entry.type, kind);
}

// ===== a group's CUSTOM: the rows alone

// GAP: the component is not told its group's name, so it cannot reach the form's controller's commands over the
// group (addFilter, changeFilters - F3 and the quick filter): the form's author states it in the group's OPTIONS
function UiRtGrid({ data, controller }) {
    const group = data.options && data.options.group;
    const form = controller.form;
    window.uiRtView = { data, controller }; // for the comparison scripts
    const commands = React.useMemo(() => group == null ? null : {
        add: replace => { if (replace) form.resetFilters(group); form.addFilter(group); },
        reset: () => form.resetFilters(group),
        hasConditions: () => false,
        quick: (column, text) => form.changeFilters(group, { property: column.name, value: uiRtParse(text, column.entry.type).value })
    }, [group, form]);
    // GAP: a group's CUSTOM is sized by what it draws, inside the platform's own scrolling box of the table: a view
    // that scrolls its rows itself (useSeekOnScroll asks for a box of the view's own) has to find that box and take
    // its height
    const wrap = React.useRef(null);
    const [height, setHeight] = React.useState(300);
    React.useLayoutEffect(() => {
        let box = wrap.current.parentElement;
        while (box && !/auto|scroll/.test(getComputedStyle(box).overflowY))
            box = box.parentElement;
        if (!box) return undefined;
        const measure = () => { if (box.clientHeight > 0) setHeight(box.clientHeight); };
        measure();
        const observer = new ResizeObserver(measure);
        observer.observe(box);
        return () => observer.disconnect();
    }, []);
    return <div ref={wrap} style={{ height }}>
        <UiRtTable node={data} member={controller} form={form} batch={controller.batch} platformPrefix="" commands={commands}/>
    </div>;
}
window.UiRtGrid = UiRtGrid;
window.lsfusion.custom.register('UiRtGrid', UiRtGrid, 'reactView');

// ===== a container's view over a group's BOX: the rows, the toolbar, the filter controls and the conditions

function UiRtConditions({ node, member }) {
    const properties = node.filterProperties, filters = node.filters;
    const change = (index, patch) => member.filters.change(filters.map((f, i) => i === index ? Object.assign({}, f, patch) : f));
    return <div className="uirt-filters">{filters.map((f, index) => {
        const property = properties.find(p => p.property === f.property) || { compares: [f.compare], type: 'string' };
        const kind = property.type === 'date' ? uiRtDateKind(node, f.property) : null;
        return <div key={index} className="uirt-cond">
            <select value={f.property} onChange={e => {
                const p = properties.find(x => x.property === e.target.value);
                change(index, { property: p.property, compare: p.defaultCompare, value: null });
            }}>{properties.map(p => <option key={p.property} value={p.property}>{p.caption || p.property}</option>)}</select>
            <label><input type="checkbox" checked={!!f.negation} onChange={e => change(index, { negation: e.target.checked })}/>not</label>
            <select value={f.compare} onChange={e => change(index, { compare: e.target.value })}>
                {(property.compares.indexOf(f.compare) < 0 ? property.compares.concat([f.compare]) : property.compares).map(c => <option key={c}>{c}</option>)}
            </select>
            {property.type === 'boolean'
                ? <input type="checkbox" checked={f.value === true} onChange={e => change(index, { value: e.target.checked })}/>
                : <input className="uirt-cond-value" key={uiRtFormat(f.value, property.type, kind)} defaultValue={property.type === 'number' ? uiRtFormat(f.value, property.type, kind).replace(/,/g, '') : uiRtFormat(f.value, property.type, kind)}
                         onKeyDown={e => { e.stopPropagation(); if (e.key === 'Enter') e.target.blur(); }}
                         onBlur={e => { const parsed = uiRtParse(e.target.value, property.type, kind); if (!parsed.error && uiRtFormat(parsed.value, property.type, kind) !== uiRtFormat(f.value, property.type, kind)) change(index, { value: parsed.value }); }}/>}
            {index < filters.length - 1 && <button onClick={() => change(index, { or: !f.or })}>{f.or ? 'OR' : 'AND'}</button>}
            <button onClick={() => member.filters.change(filters.filter((x, i) => i !== index))}>×</button>
        </div>;
    })}</div>;
}

function UiRtBox({ data, controller }) {
    const { Caption } = window.lsfusion;
    // the one group whose rows this container draws
    const group = Object.keys(data).find(name => data[name] && Array.isArray(data[name].list) && Array.isArray(data[name].properties));
    const node = data[group], member = controller[group];
    window.uiRtView = { data, controller, node, member }; // for the comparison scripts
    const [info, setInfo] = React.useState(null);
    const hasToolbar = 'manual' in node, hasControls = typeof member.addFilter === 'function', hasConditions = Array.isArray(node.filters);
    const commands = React.useMemo(() => !hasControls && !hasConditions ? null : {
        add: replace => controller.batch(() => { if (replace) member.resetFilters(); member.addFilter(); }),
        reset: () => hasControls ? member.resetFilters() : member.filters.change([]),
        hasConditions: () => hasConditions && node.filters.length > 0,
        quick: (column, text) => { if (hasConditions) member.filters.change({ property: column.name, value: uiRtParse(text, column.entry.type).value }); }
    }, [member, hasControls, hasConditions, node.filters]);
    const current = node.properties.find(name => uiRtIsColumn(node[name]) && node[name].current);
    // the group's own panel properties and toolbar actions: drawn as buttons and values over the table
    const panel = node.properties.filter(name => !uiRtIsColumn(node[name]) && !node[name].hidden);
    return <div className="uirt-box">
        <div className="uirt-bar">
            {panel.map(name => {
                const entry = node[name];
                // GAP: an action among the panel properties is told only by its value, the string 'true'
                return entry.type === 'string' && entry.value === 'true'
                    ? <button key={name} className="uirt-action" data-name={name} disabled={!!entry.disabled || !!entry.readOnly || !!entry.loading}
                              onClick={() => { if (!entry.askConfirm || window.confirm(entry.askConfirmMessage || 'Are you sure?')) member[name].exec().catch(() => {}); }}>
                        <Caption value={entry.caption}/></button>
                    : <span key={name} data-name={name}><Caption value={entry.caption}/>: {uiRtFormat(entry.value, entry.type)}</span>;
            })}
            {hasToolbar && <React.Fragment>
                <button className="uirt-count" onClick={() => member.getStatistics('count').then(s => setInfo('Rows: ' + s.rows), e => setInfo(e.message))}>Count</button>
                <button className="uirt-sum" disabled={!current || node[current].type !== 'number'}
                        onClick={() => member.getStatistics('sum', current).then(s => setInfo('Sum of ' + current + ': ' + uiRtFormat(s.sum, 'number')), e => setInfo(e.message))}>Sum</button>
                <button className="uirt-export" onClick={() => member.export()}>Excel</button>
                <label><input type="checkbox" checked={!!node.manual} onChange={e => member.manual.change(e.target.checked)}/>manual</label>
                {node.manual && <button disabled={!node.updatePending} onClick={() => member.update()}>Update</button>}
            </React.Fragment>}
            {hasControls && <React.Fragment>
                <button className="uirt-add-filter" onClick={() => member.addFilter()}>+ filter</button>
                {node.filtersManual && <button disabled={!node.filtersPending} onClick={() => member.applyFilters()}>Apply</button>}
                <button className="uirt-reset-filters" onClick={() => member.resetFilters()}>Reset filters</button>
            </React.Fragment>}
            {info && <span className="uirt-info">{info}</span>}
        </div>
        {hasConditions && node.filters.length > 0 && <UiRtConditions node={node} member={member}/>}
        <UiRtTable node={node} member={member} form={controller.form} batch={controller.batch} platformPrefix={group + '.'}
                   commands={commands} stale={!!node.manual && !!node.updatePending}/>
    </div>;
}
window.UiRtBox = UiRtBox;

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
.uirt-table td.uirt-end { text-align: right; }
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
.uirt-menu { position: fixed; z-index: 10; min-width: 140px; background: #fff; border: 1px solid #99a;
    box-shadow: 0 2px 6px rgba(0,0,0,.2); padding: 2px 0; }
.uirt-menu div { padding: 3px 10px; cursor: default; }
.uirt-menu div:hover { background: #cfe2f7; }
.uirt-table tr:not(.uirt-first) > td.uirt-dup { color: rgba(0, 0, 0, 0.3); }
.uirt-table td.uirt-sticky { background-color: #fff; }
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

// an entry of the node is a column of the rows, or a panel property / a toolbar action of the group: its `kind` says
function uiRtIsColumn(entry) {
    return entry != null && entry.kind === 'column';
}

// an action's column is one of the selection as a property's, with no `type` and no value in its cells: what tells it
// is its entry's `action`. A column whose cells the platform draws in each row (NOCUSTOM, a CUSTOM render function) has
// no member - the platform changes its values - and no cell in a row: no column of the selection, the row alone is made
// current on it. A column the grid's keys skip (`focusable: false`) is no column of the selection either
function uiRtColumns(node, member) {
    const columns = [];
    for (const name of node.properties) {
        const entry = node[name];
        if (!uiRtIsColumn(entry) || entry.hidden)
            continue;
        const platform = !(name in member);
        columns.push({ name, entry, action: entry.action === true, platform, cell: !platform && entry.focusable !== false });
    }
    return columns;
}

// the condition typing on a column states: on the property its entry names (QUICKFILTER), else on the column itself,
// the text read as a value of the condition's type - the FILTER type `filterProperties` gives, where the node has it,
// else the property's own -, none for a text that is no value of it (a condition with no value would take the
// property's condition off). Not by the member's parse: that reads a value for a change, and a read-only column has none
function uiRtQuickCondition(node, column, text) {
    const property = column.entry.quickFilter || column.name, entry = node[property] || column.entry;
    const filter = node.filterProperties && node.filterProperties.find(p => p.property === property);
    const parsed = uiRtParse(text, filter ? filter.type : entry.type, uiRtDateKind(entry));
    return 'error' in parsed ? null : { property, value: parsed.value };
}

// whether a change asks first: the question is there, an empty one too
function uiRtConfirmed(entry) {
    return !('askConfirm' in entry) || window.confirm(entry.askConfirm);
}

// a value of a column is written and read as the platform's grid writes and reads it, by the property's member: by its
// class, the cell's pattern and the user's formats
function uiRtFormatBy(property, value, row) {
    return value == null ? '' : property.format(value, row) || '';
}
function uiRtParseBy(property, text, row) {
    try {
        return { value: property.parse(text, row) };
    } catch (e) {
        return { error: e.message };
    }
}

// ... and a condition's value, of the FILTER type `filterProperties` gives, by the view itself: a date's kind by the
// class of the property, where the group's node has its entry
function uiRtDateKind(entry) {
    const valueType = entry && entry.valueType;
    return valueType === 'TIME' ? 'time' : /DATETIME$/.test(valueType || '') ? 'datetime' : 'date';
}

const uiRtPad = n => (n < 10 ? '0' : '') + n;
const uiRtDateText = d => d.getFullYear() + '-' + uiRtPad(d.getMonth() + 1) + '-' + uiRtPad(d.getDate());
const uiRtTimeText = d => uiRtPad(d.getHours()) + ':' + uiRtPad(d.getMinutes()) + ':' + uiRtPad(d.getSeconds());

function uiRtFormat(value, type, kind) {
    if (value == null)
        return '';
    if (type === 'number')
        return value.toLocaleString('en-US', { maximumFractionDigits: 6 });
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

// what a cell shows, by the class of its value: a logical as a checkbox - three-state of a TBOOLEAN -, a color as a
// swatch, a link as a link, an HTML text as its markup, any other value as the text the platform's grid shows
function uiRtCellContent(cell, column, row, api) {
    const { Caption } = window.lsfusion;
    const value = cell.value, entry = column.entry, valueType = entry.valueType || '';
    if (entry.type === 'boolean')
        return <input type="checkbox" checked={value === true} readOnly tabIndex={-1}
                      ref={e => { if (e) e.indeterminate = valueType === 'TBOOLEAN' && value === null; }}/>;
    if (value == null || value === '')
        return cell.placeholder ? <span className="uirt-placeholder">{cell.placeholder}</span> : null;
    if (valueType === 'COLOR')
        return <span className="uirt-color" style={{ background: value }}/>;
    if (/LINK$/.test(valueType))
        return <a href={value} target="_blank" rel="noreferrer" tabIndex={-1}>{value}</a>;
    if (valueType === 'HTMLTEXT')
        return <Caption value={value}/>;
    return cell.select ? value : uiRtFormatBy(api.member[column.name], value, row);
}

// a column's alignment, the design's or its class's
const uiRtAlign = { end: 'uirt-end', center: 'uirt-center', stretch: '' };

const UiRtCell = React.memo(function UiRtCell({ row, column, focus, colSelected, duplicate, editing, platformName, sticky, api }) {
    const { Platform } = window.lsfusion;
    const name = column.name, entry = column.entry, cell = row[name];
    if (column.platform)
        return <td className={(focus ? 'uirt-focus' : '') + (sticky ? ' uirt-sticky' : '') || undefined} style={sticky} data-col={name}>
            <Platform name={platformName} row={row}/></td>;
    let cls = column.action ? 'uirt-center' : uiRtAlign[entry.align] || '';
    if (focus) cls += ' uirt-focus';
    if (colSelected) cls += ' uirt-colsel';
    if (duplicate) cls += ' uirt-dup';
    if (cell.readOnly) cls += ' uirt-ro';
    if (cell.disabled) cls += ' uirt-disabled';
    if (cell.loading) cls += ' uirt-loading';
    if (editing) cls += ' uirt-editing';
    if (sticky) cls += ' uirt-sticky';
    const style = Object.assign({}, sticky, cell.background || cell.foreground ? { backgroundColor: cell.background, color: cell.foreground } : null);
    let content;
    if (editing)
        content = <UiRtEditor row={row} column={column} edit={editing} api={api}/>;
    else if (column.action)
        content = <button disabled={!!cell.disabled || !!cell.readOnly || !!cell.loading} tabIndex={-1}
                          onMouseDown={e => e.stopPropagation()} onClick={() => api.exec(row, column)}>
            <window.lsfusion.Image value={cell.image}/><window.lsfusion.Caption value={entry.caption}/>
        </button>;
    else
        content = uiRtCellContent(cell, column, row, api);
    return <td className={cls.trim() || undefined} style={style} data-col={name} title={cell.valueTooltip || undefined}>{content}</td>;
});

// duplicates: the names of the columns whose cell shows the value of the row above, joined - a string, so that a row
// whose data did not change is not drawn again
const UiRtRow = React.memo(function UiRtRow({ row, columns, duplicates, focusName, editing, platformPrefix, stickies, seekRef, api }) {
    let cls = (row.current ? 'uirt-current' : '') + (row.selected ? ' uirt-selected' : '');
    const style = (row.background || row.foreground) ? { backgroundColor: row.background, color: row.foreground } : undefined;
    const duplicate = duplicates ? duplicates.split(',') : [];
    return <tr ref={seekRef(row)} className={cls || undefined} style={style} data-key={row.key}>
        {columns.map(column => <UiRtCell key={column.name} row={row} column={column}
                                         focus={row.current && focusName === column.name}
                                         colSelected={!!column.entry.selected}
                                         duplicate={duplicate.indexOf(column.name) >= 0}
                                         editing={editing && editing.col === column.name ? editing : null}
                                         platformName={platformPrefix + column.name} sticky={stickies[column.name]} api={api}/>)}
    </tr>;
});

// a cell shows apart where its column asks it (`highlightDuplicate`) and its value is the one of the row above, as in
// the platform's grid - but not in the current row, nor in the first row in sight (markFirst)
function uiRtDuplicates(list, index, columns) {
    const row = list[index], above = list[index - 1];
    if (!above || row.current)
        return '';
    const same = (a, b) => a instanceof Date && b instanceof Date ? +a === +b : a === b;
    return columns.filter(c => c.entry.highlightDuplicate && row[c.name] && above[c.name] && same(row[c.name].value, above[c.name].value))
        .map(c => c.name).join();
}

// ===== the editor of a cell

// the editor is the view's own: a text the property's member reads (`parse`), a list of the values the platform
// suggests where the column's change is one (`change: 'list'`, `getValues` in the 'change' mode), a `select`'s options.
// The platform's own editors over a value the view draws - masks, the date picker - are not (G3(b), deferred: a column
// that needs them is NOCUSTOM)
function UiRtEditor({ row, column, edit, api }) {
    const cell = row[column.name], type = column.entry.type, property = api.member[column.name];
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
        if (column.entry.change !== 'list' || cell.select) return;
        const mine = ++asked.current;
        property.getValues(value, { row, mode: 'change' }).then(result => {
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
                const parsed = uiRtParseBy(property, source, row);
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
    return <React.Fragment>
        <input ref={input} className="uirt-editor" type="text" value={text} placeholder={cell.placeholder}
               onChange={e => { e.target.setCustomValidity(''); let t = e.target.value; if (type === 'number') t = t.replace(/[^0-9.,\- ]/g, ''); setText(t); setIndex(-1); suggest(t); }}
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

// node / member: the group's node and member, where its rows are drawn; group: the group's name, where a container's
// view draws the rows - none in a group's CUSTOM, whose node the view is given, so neither the scroll hook nor a
// column's <Platform name row/> names it there; form: the form's controller; batch: the form's batch; commands: the
// filter commands, where the view has them
function UiRtTable({ node, member, group, form, batch, commands, stale }) {
    const { Caption, Image, useSeekOnScroll } = window.lsfusion;
    const platformPrefix = group ? group + '.' : ''; // what a column's <Platform name row/> is named with before its name
    const options = node.options;
    // the columns keep their identity while their entries do, so that a row whose data did not change is not drawn again
    const built = uiRtColumns(node, member), kept = React.useRef(built);
    if (kept.current.length !== built.length || kept.current.some((c, i) => c.name !== built[i].name || c.entry !== built[i].entry || c.platform !== built[i].platform))
        kept.current = built;
    const columns = kept.current;
    const [widths, setWidths] = React.useState({});
    const [editing, setEditing] = React.useState(null); // {key, col, text, select}
    const [menu, setMenu] = React.useState(null); // a context menu: {row, column, x, y}
    const scroller = React.useRef(null), outer = React.useRef(null);
    const seekRef = useSeekOnScroll(group, { enabled: !editing });
    if (editing && (!(editing.key in node.byKey) || !columns.some(c => c.name === editing.col)))
        setEditing(null); // its row left the rows read, or its column is hidden now
    const live = React.useRef(null);
    live.current = { node, member, columns, editing };

    const focusColumn = columns.find(c => c.entry.current) || null;
    const focusName = focusColumn ? focusColumn.name : null;

    // the current cell kept in sight sideways (the rows are the seek hook's)
    const currentRow = node.list.find(r => r.current);
    const currentKey = currentRow ? currentRow.key : null;
    React.useLayoutEffect(() => {
        const box = scroller.current;
        const td = box && box.querySelector('tr.uirt-current > td.uirt-focus');
        if (!td) return;
        // the left edge in sight: past the columns that stick, unless the cell is one of them
        const b = box.getBoundingClientRect(), r = td.getBoundingClientRect();
        const stuckWidth = td.classList.contains('uirt-sticky') ? 0 : Array.from(td.parentElement.children)
            .filter(c => c.classList.contains('uirt-sticky')).reduce((sum, c) => sum + c.getBoundingClientRect().width, 0);
        if (r.left < b.left + stuckWidth) box.scrollLeft -= b.left + stuckWidth - r.left;
        else if (r.right > b.left + box.clientWidth) box.scrollLeft += r.right - (b.left + box.clientWidth);
    }, [focusName, currentKey]);

    const api = React.useMemo(() => {
        const select = e => e && e.shiftKey ? 'extend' : 'start';
        const api = {
            member, form,
            canSelect: typeof member.properties === 'object' && member.properties != null && typeof member.properties.change === 'function',
            // the current cell: the row and the column changed in one request
            move(row, name, selection) {
                const { member, columns } = live.current;
                // a column whose cells the platform draws (NOCUSTOM), or which the keys skip, is no column of the
                // selection: the request refuses it
                const column = columns.find(c => c.name === name);
                if (!api.canSelect || name == null || !column || !column.cell)
                    return member.change(row, selection === 'start' ? undefined : { selection });
                return batch(() => {
                    member.change(row, { selection });
                    member.properties.change(name, { selection });
                });
            },
            // an action, or a change with no value - or an event of the property's context menu
            exec(row, column, event) {
                if (event == null && !uiRtConfirmed(column.entry))
                    return;
                live.current.member[column.name].exec(row, event == null ? undefined : { event }).catch(() => {});
            },
            commit(row, column, value, move) {
                setEditing(null);
                if (move !== 'leave') outer.current.focus({ preventScroll: true });
                const entry = column.entry, cell = row[column.name];
                const same = !cell.select && (value === cell.value || (value instanceof Date && cell.value instanceof Date && +value === +cell.value));
                if (!same && uiRtConfirmed(entry))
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
                const cell = row[column.name], change = column.entry.change;
                if (!cell || column.action || !change || cell.readOnly || cell.disabled)
                    return false;
                if (change === 'exec') { // a change with no value: a form it opens, an action it runs
                    api.exec(row, column);
                    return true;
                }
                if (column.entry.type === 'boolean') { // a checkbox: flipped at once, as the platform's - a TBOOLEAN
                    // going through its three values NULL, true, false
                    const value = cell.value;
                    api.commit(row, column, column.entry.valueType !== 'TBOOLEAN' ? (value === true ? null : true)
                                            : value == null ? true : value === true ? false : null, null);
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
    const platformCell = column => column && column.platform;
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
        if (row && column && !column.action && column.cell && !(row.current && column.entry.current))
            api.move(row, column.name, 'extend');
    };
    const onDoubleClick = e => {
        const row = rowOf(e.target), column = columnOf(e.target);
        if (row && column && row[column.name])
            api.start(row, column, uiRtEditText(row, column, api), true);
    };

    // a right click on a cell whose property has a context menu: the cell made current, and the menu's events, run on
    // its row; any other press, or Escape, closes it
    const onContextMenu = e => {
        const row = rowOf(e.target), column = columnOf(e.target);
        if (!row || !column || column.platform || !column.entry.contextMenu)
            return;
        e.preventDefault();
        if (!(row.current && column.entry.current))
            api.move(row, column.name, 'start');
        setMenu({ row, column, x: e.clientX, y: e.clientY });
    };
    React.useEffect(() => {
        if (!menu) return undefined;
        const close = e => {
            if (e.type === 'keydown' && e.key !== 'Escape') return;
            if (e.type === 'keydown') { e.preventDefault(); e.stopPropagation(); } // only the menu: not the conditions' reset too
            setMenu(null);
        };
        document.addEventListener('mousedown', close);
        document.addEventListener('keydown', close, true);
        return () => { document.removeEventListener('mousedown', close); document.removeEventListener('keydown', close, true); };
    }, [menu]);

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
                if (row && focusColumn) api.start(row, focusColumn, uiRtEditText(row, focusColumn, api), false);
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
                else commands.add(e.altKey, row, focusColumn);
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

    // a header: a double click sorts by the column alone, with Ctrl adds it or turns it, with Shift takes it off - a
    // column of a property a sorting can be on (orderProperties, which leaves out a noSort one), where the view draws the
    // sortings - elsewhere the name is free for a property
    const sort = (e, column) => {
        if (column.action || !Array.isArray(node.orderProperties) || !node.orderProperties.some(p => p.property === column.name)) return;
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

    // a column laid out as the platform's grid lays it out: its width - the user's, dragged, else the form's option,
    // else the design's (`width`) -, the share of the free width of the box it takes (`flex`, none once dragged) and
    // whether it stays in sight on a sideways scroll (`sticky`), after the sticky columns before it
    const head = React.useRef(null), foot = React.useRef(null);
    const [boxWidth, setBoxWidth] = React.useState(0);
    React.useLayoutEffect(() => {
        const box = scroller.current;
        const observer = new ResizeObserver(() => setBoxWidth(box.clientWidth));
        observer.observe(box);
        return () => observer.disconnect();
    }, []);
    const px = v => typeof v === 'number' ? v + 'px' : v;
    const baseOf = column => px(widths[column.name] || (options && options.widths && options.widths[column.name]) || column.entry.width);
    const flexOf = column => widths[column.name] ? 0 : column.entry.flex || 0;
    const flexes = columns.reduce((sum, c) => sum + flexOf(c), 0);
    const free = 'max(0px, ' + boxWidth + 'px - (' + columns.map(baseOf).join(' + ') + '))';
    const widthOf = column => flexOf(column) ? 'calc(' + baseOf(column) + ' + ' + free + ' * ' + flexOf(column) / flexes + ')' : baseOf(column);
    // ... of the sticky columns, those that stay in sight are the first ones whose widths together take no more than a
    // share of the box's width, as in the platform's grid. GAP: that share is a setting of the server
    // (Settings.maxStickyLeft, 0.33 by default) the projection does not carry: the view's own here
    const [stuck, setStuck] = React.useState('');
    React.useLayoutEffect(() => {
        let left = 0;
        const names = [];
        for (const column of columns) {
            const th = column.entry.sticky && head.current.querySelector("th[data-col='" + column.name + "']");
            if (!th) continue;
            left += th.getBoundingClientRect().width;
            if (left > 0.33 * boxWidth) break;
            names.push(column.name);
        }
        if (names.join() !== stuck) setStuck(names.join());
    });
    const stickies = React.useMemo(() => { // kept while nothing of it changes: the rows are not drawn again
        const stickies = {}, lefts = [];
        for (const column of columns)
            if (stuck.split(',').indexOf(column.name) >= 0) {
                stickies[column.name] = { position: 'sticky', left: 'calc(0px' + lefts.map(w => ' + ' + w).join('') + ')', zIndex: 1 };
                lefts.push(widthOf(column));
            }
        return stickies;
    }, [stuck, columns, widths, boxWidth]);
    const hasFooter = columns.some(c => c.entry.footer != null);

    // the header and the footer stand outside the box that scrolls the rows, following it sideways: the seek hook
    // takes the whole box for the rows' viewport, so a sticky header or footer inside it would cover the current row
    const colgroup = <colgroup>{columns.map(c => <col key={c.name} style={{ width: widthOf(c) }}/>)}</colgroup>;
    const windowed = columns.some(column => column.platform);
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
    const drawRow = index => {
        const row = node.list[index];
        return <UiRtRow key={row.key} row={row} columns={columns} duplicates={uiRtDuplicates(node.list, index, columns)}
                        focusName={row.current ? focusName : null} editing={editing && editing.key === row.key ? editing : null}
                        platformPrefix={platformPrefix} stickies={stickies} seekRef={seekRef} api={api}/>;
    };
    // the first row in sight, marked as the platform's grid marks it, on its element: a scroll changes it, not the data
    const markFirst = () => {
        const box = scroller.current, top = box.getBoundingClientRect().top + 1;
        const first = Array.from(box.querySelectorAll('tr[data-key]')).find(tr => tr.getBoundingClientRect().bottom > top);
        const was = box.querySelector('tr.uirt-first');
        if (was !== first) {
            if (was) was.classList.remove('uirt-first');
            if (first) first.classList.add('uirt-first');
        }
    };
    React.useLayoutEffect(markFirst); // a row drawn again gets its class from React, without the mark
    const onScroll = e => {
        markFirst();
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
        for (let i = 0; i < node.list.length; i++) body.push(drawRow(i));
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
        for (const i of indexes) { gap(i - prev - 1, i); body.push(drawRow(i)); prev = i; }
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
                const order = Array.isArray(node.orders) ? node.orders.findIndex(o => o.property === column.name) : -1;
                return <th key={column.name} data-col={column.name} title={column.entry.tooltip || undefined}
                           style={stickies[column.name]} onDoubleClick={e => sort(e, column)}>
                    <div className="uirt-th-inner">
                        <Image value={column.action ? null : column.entry.image}/>
                        <span><Caption value={column.entry.caption}/></span>
                        {order >= 0 && <span className="uirt-sort">{node.orders[order].desc ? '▼' : '▲'}{node.orders.length > 1 ? order + 1 : ''}</span>}
                    </div>
                    <div className="uirt-resize" onMouseDown={e => resize(e, column)} onDoubleClick={e => e.stopPropagation()}/>
                </th>;
            })}</tr></thead>
        </table></div>
        <div className="uirt-body" ref={scroller} tabIndex={-1} onScroll={onScroll} onMouseDownCapture={onMouseDownCapture} onMouseDown={onMouseDown} onMouseOver={onMouseOver} onDoubleClick={onDoubleClick} onContextMenu={onContextMenu}><table>
            {colgroup}
            <tbody>{body}</tbody>
        </table></div>
        {hasFooter && <div className="uirt-foot" ref={foot}><table>
            {colgroup}
            <tfoot><tr>{columns.map(c =>
                <td key={c.name} className={uiRtAlign[c.entry.align] || undefined} style={stickies[c.name]}>
                    {c.entry.footer == null ? null : c.platform ? uiRtFormat(c.entry.footer, c.entry.type) : uiRtFormatBy(member[c.name], c.entry.footer)}
                </td>)}</tr></tfoot>
        </table></div>}
        {menu && <div className="uirt-menu" style={{ left: menu.x, top: menu.y }}>
            {menu.column.entry.contextMenu.map(item => <div key={item.event} data-event={item.event}
                onMouseDown={e => { e.preventDefault(); e.stopPropagation(); if (e.button !== 0) return; setMenu(null); api.exec(menu.row, menu.column, item.event); }}>
                <Caption value={item.caption}/></div>)}
        </div>}
    </div>;
}

// the columns the keys step through, an action's too, as in the platform's table - not a column the platform draws in
// each row, nor one the grid's keys skip (the request refuses either - the row alone would change, and the key would
// stand on the same column again)
function uiRtCellColumns(columns) {
    return columns.filter(c => c.cell).map(c => c.name);
}

// the text an edit starts with: the cell's as the grid shows it, which the member's parse reads back
function uiRtEditText(row, column, api) {
    const cell = row[column.name];
    if (cell.value == null || cell.select) return '';
    return uiRtFormatBy(api.member[column.name], cell.value, row);
}

// ===== a group's CUSTOM: the rows alone

// F3 and the quick filter are the platform's over its own table only, not over a group's CUSTOM: the component states
// them as its own view filters (`viewFilters`) - F3 a condition on the current cell's value, Alt+F3 in the place of
// the others, Shift+F3 and Escape none, typing on a cell that is not changed a condition by the typed text
function UiRtGrid({ data, controller }) {
    window.uiRtView = { data, controller }; // for the comparison scripts
    const live = React.useRef(data);
    live.current = data;
    const commands = React.useMemo(() => {
        const change = conditions => controller.viewFilters.change(conditions).catch(() => {});
        return {
            add: (replace, row, column) => {
                if (!row || !column || column.action || !row[column.name]) return;
                const condition = { property: column.name, value: row[column.name].value };
                change(replace ? [condition] : live.current.viewFilters.concat([condition]));
            },
            reset: () => change([]),
            hasConditions: () => live.current.viewFilters.length > 0,
            // ... the quick filter's condition in the place of the one on its property, as filters.change(condition) puts it
            quick: (column, text) => {
                const condition = uiRtQuickCondition(live.current, column, text), was = live.current.viewFilters;
                if (!condition) return;
                const at = was.findIndex(c => c.property === condition.property);
                change(at < 0 ? was.concat([condition]) : was.map((c, i) => i === at ? condition : c));
            }
        };
    }, [controller]);
    // the element the component is drawn in fills the table's place: the rows scroll in a box of the table's own, below
    // its header, so the component takes the element's whole height
    return <div style={{ height: '100%' }}>
        <UiRtTable node={data} member={controller} form={controller.form} batch={controller.batch} commands={commands}/>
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
        const kind = property.type === 'date' ? uiRtDateKind(node[f.property]) : null;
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
        quick: (column, text) => { const condition = hasConditions && uiRtQuickCondition(node, column, text); if (condition) member.filters.change(condition); }
    }, [member, hasControls, hasConditions, node.filters]);
    const current = node.properties.find(name => uiRtIsColumn(node[name]) && node[name].current);
    // the group's own panel properties and toolbar actions: drawn as buttons and values over the table
    const panel = node.properties.filter(name => !uiRtIsColumn(node[name]) && !node[name].hidden);
    return <div className="uirt-box">
        <div className="uirt-bar">
            {panel.map(name => {
                const entry = node[name];
                return entry.action
                    ? <button key={name} className="uirt-action" data-name={name} disabled={!!entry.disabled || !!entry.readOnly || !!entry.loading}
                              onClick={() => { if (uiRtConfirmed(entry)) member[name].exec().catch(() => {}); }}>
                        <Caption value={entry.caption}/></button>
                    : <span key={name} data-name={name}><Caption value={entry.caption}/>: {uiRtFormatBy(member[name], entry.value)}</span>;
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
        <UiRtTable node={node} member={member} group={group} form={controller.form} batch={controller.batch}
                   commands={commands} stale={!!node.manual && !!node.updatePending}/>
    </div>;
}
window.UiRtBox = UiRtBox;

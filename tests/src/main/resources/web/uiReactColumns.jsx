// the view UiReactColumnsIT drives: a property grouped in COLUMNS it draws by column - a caption per column, a cell
// per row and column -, and one the platform draws, its editor placed per row and column; no build
function UiRcBoard(props) {
    const { data, controller } = props;
    const { Platform } = window.lsfusion;
    window.uiRcState = { data, controller };
    const { list, qty, note } = data.i;
    return <div className="ui-rc-board">
        <div className="ui-rc-head">{qty.columns.map(c => <span key={c.key} className="ui-rc-caption">{c.caption}</span>)}</div>
        {list.map(row => <div key={row.key} className="ui-rc-row" style={{display: 'flex', alignItems: 'center', gap: 12, minHeight: 36}}>
            <span className="ui-rc-name">{row.name.value}</span>
            {qty.columns.map(c => <span key={c.key} className="ui-rc-qty">{String(row.qty[c.key].value)}</span>)}
            {note.columns.map(c => <Platform key={c.key} name="i.note" row={row} column={c} className="ui-rc-note"/>)}
            {data.i.stamp.columns.map(c => <Platform key={c.key} name="i.stamp" row={row} column={c} className="ui-rc-stamp"/>)}
        </div>)}
    </div>;
}

// UiReactGridIT's React view of a grid's rows: it hands what it is drawn with, its data and its controller, to the
// test (window.uiRgView), and takes the browser's clipboard events as a view does - the text copied given to the
// clipboard once the server has answered. ACTIVATE PROPERTY of a column gives the focus to the column's cell in the
// current row
window.UiRgView = function (props) {
    window.uiRgView = props;
    var i = props.controller.i;
    var view = React.useRef(null);
    React.useEffect(function () {
        return i.properties.onActivate(function (name) {
            var cell = view.current.querySelector('[data-current="true"] [data-column="' + name + '"]');
            if (cell)
                cell.focus();
        });
    }, [i]);
    var cellOf = function (row, name) {
        return React.createElement('span', {'data-column': name, tabIndex: -1}, row[name].value);
    };
    return React.createElement('div', {
        ref: view, className: 'ui-rg-view', tabIndex: 0,
        onCopy: function (event) {
            event.preventDefault();
            i.copy().then(function (text) { return navigator.clipboard.writeText(text); });
        },
        onPaste: function (event) {
            event.preventDefault();
            i.paste(event.clipboardData.getData('text/plain'));
        }
    }, props.data.i.list.map(function (row) {
        return React.createElement('div', {key: row.key, 'data-current': String(!!row.current)},
            cellOf(row, 'number'), ' | ', cellOf(row, 'name'), ' | ', cellOf(row, 'qty'));
    }));
};

// ... and the view of the form whose rows the platform's table draws (uiRgTable): it draws nothing of the rows, and
// hands the test its data - what the form reads of the selection - and its controller, whose `form` states the
// table's selection
window.UiRgTableView = function (props) {
    window.uiRgTableView = props;
    return React.createElement('div', {className: 'ui-rg-table-view'});
};

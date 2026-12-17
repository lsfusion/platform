// UiReactSeekIT's form draws 20px rows in a 200px box. The test can shorten it to 100px without rendering
// the caller of useSeekOnScroll again. Set window.uiReactSeekUseList before opening to have List draw the rows
// from a memoized component given no data. Both renderers record seeks across renders in window.uiReactSeek.
(function () {
    var e = React.createElement;

    function useSeekRef(controller) {
        var seeks = React.useRef([]).current;
        window.uiReactSeek.controller = controller;
        window.uiReactSeek.seeks = seeks;
        return window.lsfusion.useSeekOnScroll('i', {onSeek: function (row) {
            seeks.push(row.number.value);
        }});
    }

    function Box(props) {
        return e('div', {className: 'ui-react-seek-scroller', style: {height: '200px', overflowY: 'auto'}},
            props.children);
    }

    function Row(props) {
        var row = props.row;
        return e('div', {ref: props.seekRef(row), 'data-number': row.number.value,
            className: 'ui-react-seek-row' + (row.current ? ' ui-react-seek-current' : ''),
            style: {height: '20px', lineHeight: '20px'}}, String(row.number.value));
    }

    function Cards(props) {
        var seekRef = useSeekRef(props.controller);
        return e(Box, null, props.data.i.list.map(function (row) {
            return e(Row, {key: row.key, row: row, seekRef: seekRef});
        }));
    }

    // Only List needs the rows. A change to them does not render this component again.
    var ListBox = React.memo(function (props) {
        // counted, so the test can tell the condition it is about holds: this component does not render as the rows
        // or the current change
        window.uiReactSeek.listRenders = (window.uiReactSeek.listRenders || 0) + 1;
        var seekRef = useSeekRef(props.controller);
        return e(Box, null, e(window.lsfusion.List, {group: 'i', component: Row, seekRef: seekRef}));
    });

    window.UiReactSeekCards = function (props) {
        var view = React.useRef({}).current;
        view.data = props.data;
        window.uiReactSeek = view;
        return window.uiReactSeekUseList ? e(ListBox, {controller: props.controller}) : e(Cards, props);
    };
})();

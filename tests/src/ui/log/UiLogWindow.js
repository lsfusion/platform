// UiLogWindowIT's System.log (EXTEND WINDOW System.log CUSTOM 'UiLogWindow'): a line per logged message - its caption and
// whether it failed - with the place its markup goes into, for every message or, switched by the window's own button,
// for the newest alone. It hands its data on to window.uiLog
window.UiLogWindow = function (props) {
    var e = React.createElement, lsfusion = window.lsfusion, data = props.data;
    var all = React.useState(true);
    window.uiLog = data;
    var names = all[0] ? data.messages : data.messages.slice(0, 1);
    return e('div', { className: 'ui-log' },
        e('button', { className: 'ui-log-switch', onClick: function () { all[1](!all[0]); } }, all[0] ? 'Newest only' : 'All'),
        names.map(function (name) {
            var m = data.byName[name];
            return e('div', { key: name, className: 'ui-log-message ' + (m.failed ? 'ui-log-failed' : 'ui-log-ok') },
                e('span', { className: 'ui-log-caption' }, e(lsfusion.Caption, { value: m.caption })),
                e(lsfusion.Platform, { name: name, className: 'ui-log-place' }));
        }));
};

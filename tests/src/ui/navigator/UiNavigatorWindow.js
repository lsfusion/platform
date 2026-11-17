// UiNavigatorWindowIT's System.toolbar (EXTEND WINDOW System.toolbar CUSTOM 'UiNavigatorWindow'), named by each element's
// name in its module. For an element the platform draws (NOCUSTOM): what its entry says of `hidden`, and the place the
// platform's button goes into - as tall as a button, so that a place left empty takes that room. Any other element it
// draws itself from its entry - its caption, class and image, whether it is a folder and selected, and its children
// below it - as a button that activates it. It hands its data on to window.uiNw
window.UiNavigatorWindow = function (props) {
    var e = React.createElement, lsfusion = window.lsfusion, data = props.data;
    window.uiNw = data;
    function draw(name) {
        var entry = data.byName[name], element = name.substring(name.indexOf('.') + 1);
        if (entry.platformDrawn)
            return e('div', { key: name },
                e('span', { className: 'ui-nw-entry ' + element },
                    entry.hidden === true ? 'hidden' : entry.hidden === false ? 'shown' : 'no hidden'),
                e(lsfusion.Platform, { name: name, className: 'ui-nw-place ' + element, style: { height: '40px', margin: '4px' } }));
        return e('div', { key: name },
            e('button', { className: 'ui-nw-button ' + element + (entry.elementClass ? ' ' + entry.elementClass : ''),
                    'data-folder': String(entry.folder), 'data-selected': String(entry.selected),
                    onClick: function (event) { props.controller.activate(name, event); } },
                e(lsfusion.Image, { value: entry.image }), e(lsfusion.Caption, { value: entry.caption })),
            entry.children.map(draw));
    }
    return e('div', { className: 'ui-nw' }, data.root.map(draw));
};

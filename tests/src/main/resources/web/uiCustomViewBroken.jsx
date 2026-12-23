// a syntax error on purpose, the div is never closed: the server serves a script that only reports it on the console in
// place of this file, so the component is registered nowhere (UiCustomView.lsf)
function UiCustomViewBroken(props) {
    return <div>{props.data.list.length};
}

window.lsfusion.custom.register('UiCustomViewBroken', UiCustomViewBroken, 'reactView');

// UiFormStateIT's view and functions of the forms of UiFormState.lsf: the React view that draws the rows of uiFsReact -
// how many rows and nodes it is given, so that the test sees it drew them -, and what keeps the controllers the test
// reads the state of: the form's, given to the form's action Keep, and the navigator's, given to its element
window.UiFsRows = function (props) {
    var e = React.createElement, data = props.data;
    return e('div', {className: 'ui-fs-rows'}, data.i.list.length + ' rows, ' + data.n.list.length + ' nodes');
};

window.uiFsKeep = function (controller) {
    window.uiFsForm = controller;
};

window.uiFsKeepNavigator = function (controller) {
    window.uiFsNavigator = controller;
};

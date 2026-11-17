// UiReactLoadingIT's React views of UiReactLoading.lsf. The board draws the form's Refresh button - its entry
// data.formRefresh - as an indicator, and hands on to window.uiRl its data and its controller; the other view, drawing
// no Refresh button, counts how many times it is drawn
window.UiRlBoard = function (props) {
    var loading = !!props.data.formRefresh.loading; // absent while the form does not wait
    window.uiRl = {data: props.data, controller: props.controller};
    return React.createElement('div', {className: 'ui-rl-board'}, loading ? React.createElement('span', {className: 'ui-rl-spinner'}, 'waiting') : 'idle');
};

window.UiRlOther = function () {
    window.uiRlOtherDraws = (window.uiRlOtherDraws || 0) + 1;
    return React.createElement('div', {className: 'ui-rl-other'}, 'other');
};

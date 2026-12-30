// UiWebFileIT's view: a picture by its address, and an element star.css gives the same picture as a background
window.UiWebFileBoard = function (props) {
    const h = React.createElement;
    return h('div', null, h('img', {src: 'file/ui/' + props.data.uiWfName.value + '.png'}), h('p', {className: 'ui-wf-star'}));
};

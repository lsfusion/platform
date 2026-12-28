// UiGridIT's render function: draws what it is given as HTML - a cell's image, a footer's text
window.uiGridHtml = function () {
    return {
        render: function (element) {
        },
        update: function (element, controller, value) {
            element.innerHTML = value === null ? '' : value;
        }
    };
};

// ... and the one of a group with no rows
window.uiGridNoRows = function () {
    return {
        render: function () {
        },
        update: function (element, controller, list) {
            element.textContent = 'rows: ' + list.length;
        }
    };
};

// the render function of the form uiPendingCustom's group (UiPending.lsf): its items as buttons, each "<name>: <qty>" as
// the view is given them; a click on one changes its quantity to 5
function uiPendingCards() {
    return {
        render: function () {},
        update: function (element, controller, list) {
            while (element.lastElementChild)
                element.removeChild(element.lastElementChild);
            list.forEach(function (item) {
                var card = document.createElement('button');
                card.className = 'ui-pending-card';
                card.textContent = item.name + ': ' + item.qty;
                card.onclick = function () { controller.changeProperty('qty', item, 5); };
                element.appendChild(card);
            });
        }
    };
}

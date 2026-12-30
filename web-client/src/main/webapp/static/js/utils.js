
var createPlainObject = function () {
    return {};
};

function createPlainDateMillis(millis) {
    return new Date(millis);
}
function createPlainDateCurrent() {
    return new Date();
}
function createPlainDateTime(year, month, date, hours, minutes, seconds, milliseconds) {
    return new Date(year, month, date, hours, minutes, seconds, milliseconds);
}
function createPlainDateTimeUTC(year, month, date, hours, minutes, seconds, milliseconds) {
    return new Date(Date.UTC(year, month, date, hours, minutes, seconds, milliseconds));
}

function getClientDateTimeFormat() {
    return Intl.DateTimeFormat().resolvedOptions();
}

//this var is needed to localize daterangepicker, because GWT does not accept dynamic keys in arrays
var getRanges = function (wnd, rangeIntervalToday, rangeIntervalYesterday, rangeLast7Days, rangeLast30Days, rangeThisMonth, rangeToMonthEnd,
                          rangePreviousMonth, rangeMonthStartToCurrentDate, rangeThisYear, rangeToYearEnd, clear, preDefinedDateRangesNames) {
    let ranges = {};
    for (let i = 0; i < preDefinedDateRangesNames.length; i++) {
        let preDefinedDateRangesName = preDefinedDateRangesNames[i];
        if (preDefinedDateRangesName === 'rangeIntervalToday')
            ranges[rangeIntervalToday] = [wnd.moment().startOf('day'), wnd.moment().endOf('day')];
        else if (preDefinedDateRangesName === 'rangeIntervalYesterday')
            ranges[rangeIntervalYesterday] = [wnd.moment().subtract(1, 'days').startOf('day'), wnd.moment().subtract(1, 'days').endOf('day')];
        else if (preDefinedDateRangesName === 'rangeLast7Days')
            ranges[rangeLast7Days] = [wnd.moment().subtract(6, 'days').startOf('day'), wnd.moment().endOf('day')];
        else if (preDefinedDateRangesName === 'rangeLast30Days')
            ranges[rangeLast30Days] = [wnd.moment().subtract(29, 'days').startOf('day'), wnd.moment().endOf('day')];
        else if (preDefinedDateRangesName === 'rangeThisMonth')
            ranges[rangeThisMonth] = [wnd.moment().startOf('month'), wnd.moment().endOf('month')];
        else if (preDefinedDateRangesName === 'rangeToMonthEnd')
            ranges[rangeToMonthEnd] = [wnd.moment(), wnd.moment().endOf('month')];
        else if (preDefinedDateRangesName === 'rangePreviousMonth')
            ranges[rangePreviousMonth] = [wnd.moment().subtract(1, 'month').startOf('month'), wnd.moment().subtract(1, 'month').endOf('month')];
        else if (preDefinedDateRangesName === 'rangeMonthStartToCurrentDate')
            ranges[rangeMonthStartToCurrentDate] = [wnd.moment().startOf('month'), wnd.moment().endOf('day')];
        else if (preDefinedDateRangesName === 'rangeThisYear')
            ranges[rangeThisYear] = [wnd.moment().startOf('year'), wnd.moment().endOf('year')];
        else if (preDefinedDateRangesName === 'rangeToYearEnd')
            ranges[rangeToYearEnd] = [wnd.moment(), wnd.moment().endOf('year')];
    }
    ranges[clear] = [null];
    return ranges;
}

var getSingleRanges = function (wnd, rangeToday, rangeYesterday, rangeSevenDaysAgo, rangeThirtyDaysAgo, rangeMonthStart, rangeMonthEnd,
                                rangePreviousMonthStart, rangePreviousMonthEnd, rangeThisYearStart, rangeThisYearEnd, clear, preDefinedDateRangesNames) {
    let ranges = {};
    for (let i = 0; i < preDefinedDateRangesNames.length; i++) {
        let preDefinedDateRangesName = preDefinedDateRangesNames[i];
        if (preDefinedDateRangesName === 'rangeToday')
            ranges[rangeToday] = [wnd.moment()];
        else if (preDefinedDateRangesName === 'rangeYesterday')
            ranges[rangeYesterday] = [wnd.moment().subtract(1, 'days')];
        else if (preDefinedDateRangesName === 'rangeSevenDaysAgo')
            ranges[rangeSevenDaysAgo] = [wnd.moment().subtract(7, 'days')];
        else if (preDefinedDateRangesName === 'rangeThirtyDaysAgo')
            ranges[rangeThirtyDaysAgo] = [wnd.moment().subtract(30, 'days')];
        else if (preDefinedDateRangesName === 'rangeMonthStart')
            ranges[rangeMonthStart] = [wnd.moment().startOf('month')];
        else if (preDefinedDateRangesName === 'rangeMonthEnd')
            ranges[rangeMonthEnd] = [wnd.moment().endOf('month')];
        else if (preDefinedDateRangesName === 'rangePreviousMonthStart')
            ranges[rangePreviousMonthStart] = [wnd.moment().subtract(1, 'month').startOf('month')];
        else if (preDefinedDateRangesName === 'rangePreviousMonthEnd')
            ranges[rangePreviousMonthEnd] = [wnd.moment().subtract(1, 'month').endOf('month')];
        else if (preDefinedDateRangesName === 'rangeThisYearStart')
            ranges[rangeThisYearStart] = [wnd.moment().startOf('year')];
        else if (preDefinedDateRangesName === 'rangeThisYearEnd')
            ranges[rangeThisYearEnd] = [wnd.moment().endOf('year')];
    }
    ranges[clear] = [null];
    return ranges;
}

var lsfParams = {};
var lsfFiles = window.lsfFiles || {};

// cookies
function getCookie(name) {
    let matches = document.cookie.match(new RegExp(
        "(?:^|; )" + name.replace(/([\.$?*|{}\(\)\[\]\\\/\+^])/g, '\\$1') + "=([^;]*)"
    ));
    return matches ? decodeURIComponent(matches[1]) : undefined;
}

function setCookie(name, value, options) {
    let updatedCookie = encodeURIComponent(name) + "=" + encodeURIComponent(value);

    for (let optionKey in options) {
        updatedCookie += "; " + optionKey;
        let optionValue = options[optionKey];
        if (optionValue !== true) {
            updatedCookie += "=" + optionValue;
        }
    }

    document.cookie = updatedCookie;
}

function setColorTheme() {
    setCookie('LSFUSION_CLIENT_COLOR_THEME', window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches ? "dark" : "light");
    //window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', event => {
    //    //preferred color scheme changed
    //});
}

function lsfController(callerElement) {
    let controller;
    while (!controller) {
        controller = callerElement.controller;
        callerElement = callerElement.parentElement;
    }

    return controller;
}

function reload() {
    window.onbeforeunload = null;
    document.location.reload();
}

function removeObjectFromArray(array, test) {
    let index = array.indexOf(array.find(obj => test(obj)));
    return array.slice(0, index).concat(array.slice(index + 1));
}

function replaceObjectFieldInArray(array, test, propertyName, newValue) {
    return array.map(oldObj => test(oldObj) ? replaceField(oldObj, propertyName, newValue) : oldObj);
}

function addObjectToArray(array, object, index) {
    return array.slice(0, index).concat(object).concat(array.slice(index));
}

function replaceOrAddObjectFieldInArray(array, test, propertyName, newValue, object) {
    //assume that only one object can be found
    let found = array.find(obj => test(obj));
    if (found)
        array[array.indexOf(found)] = replaceField(found, propertyName, newValue);
    else
        array.push(object);

    return array;
}

function replaceField(obj, propertyName, newValue) {
    return { ...obj, [propertyName] : newValue };
}

function plainEquals(object1, object2, ignoreFields) {
    if(object1 === object2)
        return true;

    var object1Keys = Object.keys(object1);
    var object2Keys = Object.keys(object2);

    return !(object1Keys.length !== object2Keys.length || (object1Keys.find(function (object1Key) { return ignoreFields.indexOf(object1Key) < 0 && object1[object1Key] !== object2[object1Key]}) !== undefined));
}

function jsDateEquals(date1, date2) {
    if (date1 === date2)
        return true;
    if (!date1 || !date2)
        return false;

    return date1.getTime() === date2.getTime();
}

function containsHtmlTag(value) {
    return value != null && value.match(".*\\<[^>]+\\>(.|\n|\r)*");
}

// actually it is also data, however usually it's metadata
function initCaptionHtmlOrText(element, renderer, hasCapitalHyphensProblem) {
    element.hasCapitalHyphensProblem = hasCapitalHyphensProblem;
    initHtmlOrText(element, renderer);
}
function initDataHtmlOrText(element, renderer) {
    initHtmlOrText(element, renderer);
}
function clearDataHtmlOrText(element, renderer) {
    clearHtmlOrText(element, renderer);
}

const englishVowels = ['a', 'e', 'i', 'o', 'u'];

function getFirstWord(text) {
    const length = text.length;
    let i = 0;

    // Iterate through the string to find the first non-letter character
    while (i < length && ((text[i] >= 'A' && text[i] <= 'Z') || (text[i] >= 'a' && text[i] <= 'z'))) {
        i++;
    }

    // Return the substring from the start to the first non-letter character
    return text.slice(0, i);
}

// the problem that some languages doesnot hyphenate capital words (because consider them "names"), but all captions usually starts with capitals so we have to hyphenate first word manually
function fixHyphens(element, value) {
    if (element.hasCapitalHyphensProblem && value != null && value.length >= 6) {
        let firstLetter = value.charAt(0);
        if (firstLetter === firstLetter.toUpperCase() && firstLetter !== firstLetter.toLowerCase()) {
            let firstWord = getFirstWord(value);
            if(firstWord.length >= 6) {
                let transformedValue = firstWord.slice(0, 3);
                let i = 3; // we don't want split when there are less or equal than 2 letters in the beginning
                let nextChar;
                // looking for not vowel
                while (i < firstWord.length && englishVowels.includes(nextChar = firstWord.charAt(i))) {
                    transformedValue += nextChar;
                    i++;
                }
                let nonVowelChar = nextChar; // next is non-vowel
                // looking for vowel
                while (i + 1 < firstWord.length && !englishVowels.includes(nextChar = firstWord.charAt(i + 1))) {
                    transformedValue += nonVowelChar;
                    i++;
                    nonVowelChar = nextChar;
                }
                if (i + 2 < firstWord.length) {  // we don't want split when there are less or equal than 2 letters in the end
                    // let vowelChar = nextChar; // next is vowel-char, but we just slice form the nonVowel
                    // if (value !== transformedValue + value.slice(i))
                    //     throw new Error("bug");
                    return transformedValue + '\u00AD' + value.slice(i);
                }
            }
        }
    }
    return value;
}
function setCaptionHtmlOrText(element, value) {
    let html = containsHtmlTag(value);
    if(!html)
        value = fixHyphens(element, value);

    setHtmlOrText(element, value, html);
}
function setCaptionNodeText(node, value) {
    // the node can be detached by external DOM mutations (e.g. Google Translate replaces text nodes with font elements), then there is no parent to read the hyphenation flag from
    let parentElement = node.parentElement;
    setNodeText(node, parentElement != null ? fixHyphens(parentElement, value) : value);
}
function setDataHtmlOrText(element, value, html) {
    setHtmlOrText(element, value, html);
}

function initHtmlOrText(element, renderer) {
    renderer(element, true);
}
function clearHtmlOrText(element, renderer) {
    renderer(element, false);

    element.classList.remove("html-or-text-is-html");
}

// detects extremely long sequences of non-whitespace characters
// Browsers can fail to render very long unbroken strings (e.g. >1.1M characters),
// causing infinite growth, or layout freeze.
function hasLongStringWithoutSpacesAndHTMLTags(text, limit = 1100000) {
    let current = 0;
    let length = text.length;
    for (let i = 0; i < length; i++) {
        if (current === 0 && (length - i) <= limit)
            return false;

        let c = text[i];
        if (c === " " || c === "\n" || c === "\r" || c === "\t") {
            current = 0;
        } else {
            current++;
            if (current > limit)
                return true;
        }
    }
    return false;
}

function setHtmlOrText(element, value, html) {
    if (!html && value != null && hasLongStringWithoutSpacesAndHTMLTags(value))
        element.classList.add("force-break");
    else
        element.classList.remove("force-break");

    if(html)
        element.classList.add("html-or-text-is-html");
    else
        element.classList.remove("html-or-text-is-html");

    if(html)
        element.innerHTML = sanitizeHtml(value);
    else
        element.textContent = value; // will add linebreaks (maybe optimization of using textContent / nodeValue is possible)
}
function setNodeText(node, value) {
    node.nodeValue = value;
}

function setReadonlyNative(element, readonly) {
    element.readOnly = readonly;
}

// we don't want elements to receive focus by default
function createFocusElement(tag) {
    let element = document.createElement(tag);
    element.tabIndex = -1;
    return element;
}

function setReadonlyClass(element, readonly) {
    if(readonly)
        element.classList.add("is-readonly");
    else
        element.classList.remove("is-readonly");
}

function setReadonlyHeur(element, readonly) {
    if(readonly)
        element.setAttribute('onmousedown', 'event.preventDefault()');
    else
        element.removeAttribute('onmousedown')
}

function setDisabledNative(element, disabled) {
    element.disabled = disabled;
}

function setDisabledClass(element, readonly) {
    if(readonly)
        element.classList.add("is-disabled");
    else
        element.classList.remove("is-disabled");
}

function setReadonlyType(element, readonly) {
    if(element.tagName.toLowerCase() === 'input')
        setReadonlyNative(element, readonly);
    else
        setReadonlyClass(element, readonly);
}

function setDisabledType(element, readonly) {
    if(['button', 'fieldset', 'input', 'optgroup', 'option', 'option', 'textarea'].includes(element.tagName.toLowerCase()))
        setDisabledNative(element, readonly);
    else
        setDisabledClass(element, readonly);
}

function createFocusElementType(tag) {
    if(['a', 'area', 'button', 'iframe', 'input', 'object', 'select', 'textarea', 'summary'].includes(tag.toLowerCase()))
        return createFocusElement(tag);
    else
        return document.createElement(tag);
}

function openBroadcastChannel(channelName, handler) {
    let broadcastChannel = new BroadcastChannel(channelName);
    broadcastChannel.addEventListener("message", function(event) {
        handler(broadcastChannel, event.data);
    });
}

function postBroadcastChannelMessage(channel, message) {
    channel.postMessage(message);
}

function registerServiceWorker(onMessage, message) {
    try {
        navigator.serviceWorker.addEventListener("message", (event) => {
            onMessage(event.data);
        });
        navigator.serviceWorker.register('service-worker.js');
        postServiceWorkerMessage(message);
    } catch (error) {
        console.warn(error)
    }
}

function subscribePushManager(publicKey, onSubscribe) {
    try {
        navigator.serviceWorker.ready.then(function (registration) {
            registration.pushManager.getSubscription().then((subscription) => {
                if (!subscription) {
                    registration.pushManager.subscribe({
                        userVisibleOnly: true,
                        applicationServerKey: base64UrlToUint8Array(publicKey)
                    }).then((subscription) => {
                        onSubscribe(JSON.stringify(subscription));
                    });
                } else {
                    onSubscribe(JSON.stringify(subscription));
                }
            })
        });
    } catch (error) {
        console.warn(error);
    }
}

// IF THE KEY IS CHANGED, IT WILL BE NECESSARY TO UNSUBSCRIBE THE USER FROM NOTIFICATIONS, AND THEN SIGN AGAIN WITH THE NEW KEY, OTHERWISE ERRORS WILL OCCUR!
function unsubscribePushManager() {
    try {
        navigator.serviceWorker.ready.then(function (registration) {
            registration.pushManager.getSubscription().then((subscription) => {
                subscription.unsubscribe().then(()=> console.warn("unsubscribed"))
            })
        });
    } catch (error) {
        console.warn(error);
    }
}

function base64UrlToUint8Array(base64UrlData) {
    const padding = '='.repeat((4 - base64UrlData.length % 4) % 4);
    const base64 = (base64UrlData + padding)
        .replace(/\-/g, '+')
        .replace(/_/g, '/');

    const rawData = atob(base64);
    const buffer = new Uint8Array(rawData.length);

    for (let i = 0; i < rawData.length; ++i) {
        buffer[i] = rawData.charCodeAt(i);
    }

    return buffer;
}

function postServiceWorkerMessage(message) {
    try {
        return navigator.serviceWorker.ready.then((registration) => {
            registration.active.postMessage(message);
        });
    } catch (error) {
        console.warn(error);
    }
}

function webShare(shareData) {
    try {
        if(navigator.canShare(shareData)) {
            navigator.share(shareData);
            return true;
        }
    } catch (error) {
        console.warn(error);
    }
    return null;
}

// should correspond service worker's showFocusNotification
function showFocusNotification(message, caption, ifNotFocused) {
    webNotify({ title: caption, options: { body: message }, ifNotFocused: ifNotFocused}, { type: "focusNotification" }, [], null);
}

function webNotify(notification, action, inputActions, push) {
    return postServiceWorkerMessage({type: 'showNotification', notification: notification, action: action, inputActions: inputActions, push: push});
}

function requestPushNotificationPermissions() {
    try {
        Notification.requestPermission();
    } catch (error) {
        console.warn(error)
    }
}

// a handler of an event or the page of a frame (srcdoc), by the browser's own list: not each handler is a property of the
// element (onfocusin); a browser with no Trusted Types is left with the name
function isScriptAttribute(element, attribute) {
    return window.trustedTypes?.getAttributeType ? trustedTypes.getAttributeType(element.localName, attribute, element.namespaceURI) != null
        : /^(on|srcdoc$)/i.test(attribute);
}

// a class and an icon may come from data, so what they set runs no script, and an address is one a link may have
function setAttributeOrStyle(element, attribute, value) {
    if (attribute in element.style)
        element.style.setProperty(attribute, value);
    else if (!isScriptAttribute(element, attribute))
        element.setAttribute(attribute, sanitizeLinkUrl(value))

}
function removeAttributeOrStyle(element, attribute, value) {
    if (attribute in element.style)
        element.style.removeProperty(attribute, value);
    else
        element.removeAttribute(attribute, value)
}

// Function is used in NativeHashMap.jsRemove()
// Because gwt throws an error when using js Map's .delete function, we have to use this hack
function jsMapDelete(map, key) {
    return map.delete(key);
}

function setGlobalClassName(set, className) {
    let root = document.documentElement;

    if (set)
        root.classList.add(className);
    else
        root.classList.remove(className);
}

// input with drop down
function handleInputKeyEvent(isOpen, controller, e, keyDown) {
    if(isOpen) { // is editing
        if(controller.isEditInputKeyEvent(e, true) || (keyDown && (e.key === 'Enter' || e.key === 'Escape')))
            e.stopPropagation()
    } else {
        if(controller.isRenderInputKeyEvent(e, true))
            e.stopPropagation();
    }
}
function handleDropdownKeyEvent(isOpen, e, keyDown) {
    if(isOpen) { // is editing
        if(keyDown && (e.keyCode === 38 || e.keyCode === 40 || e.key === 'Enter' || e.key === 'Escape'))
            e.stopPropagation()
    }
    if(e.keyCode === 32)
        e.stopPropagation();
}

function handleOptionKeyEvent(isButton, e, keyDown, isInGrid) {
    if (keyDown && e.shiftKey && isInGrid && ((isButton && (e.keyCode === 39 || e.keyCode === 37)) || (e.keyCode === 40 || e.keyCode === 38)))
        e.stopPropagation();
}

// is necessary to allow collapsible-text to be shown in exel theme
function addShowCollapsedContainerEvent(parent, toggleElementSelector, containerElementSelector, collapsibleClass) {
    let element = $(parent).find(toggleElementSelector);
    if (element.length > 0) {
        element.css('cursor', 'pointer');
        element.css('text-decoration', 'underline');
        element.on('click', function () {
            $(parent).find(containerElementSelector).each(function () {
                $(this).toggleClass(collapsibleClass);
            })
        })
    }
}

function mergeObjects(defaultObj, obj) {
        return {...defaultObj, ...obj};
}

function deepEquals(obj1, obj2) {
    if (obj1 === obj2)
        return true;

    if (typeof obj1 !== "object" || typeof obj2 !== "object" || obj1 === null || obj2 === null)
        return false;

    const keys1 = Object.keys(obj1);
    const keys2 = Object.keys(obj2);

    if (keys1.length !== keys2.length)
        return false;

    for (let key of keys1) {
        if (!keys2.includes(key) || !deepEquals(obj1[key], obj2[key]))
            return false;
    }

    return true;
}

// a rich text and a chat message, html that comes from data, as a page shows it: only the elements and attributes
// of the rich text editor's (quill's) formats are kept - its format classes, colors of the text and of its background,
// text alignment, links to web, mail and phone addresses (opened in a new tab), images of data or of another host (an
// image loads by itself, so not one of the page's own host, and with no referrer) -, another element gives way to its
// content, and an element whose content is no text (a script, a style, a frame, svg) goes with its content
const richTextTags = new Map(Object.entries({
    p: ['align'], div: ['data-language', 'spellcheck'], br: [], span: ['contenteditable'], b: [], strong: [], i: [], em: [], u: [], s: [],
    strike: [], sub: [], sup: [], code: [], pre: ['data-language', 'spellcheck'], blockquote: [], h1: [], h2: [], h3: [], h4: [], h5: [],
    h6: [], ol: [], ul: [], li: ['data-list'], a: ['href'], img: ['src', 'alt', 'width', 'height'],
    table: [], tbody: [], tr: [], td: ['data-row']
}));
const droppedHtmlTags = new Set(['script', 'style', 'template', 'noscript', 'iframe', 'frame', 'frameset', 'object', 'embed', 'textarea', 'title']);
const richTextClass = /^ql-(align-(center|right|justify)|indent-[1-8]|direction-rtl|size-(small|large|huge)|font-(serif|monospace)|code-block|code-block-container|syntax|ui)$/;
const richTextStyles = ['color', 'background-color', 'text-align'];
const xhtmlNamespace = 'http://www.w3.org/1999/xhtml';
// what is kept of a markup: tags, classes, styles and the other attributes
const richTextFormat = {
    linkTarget: '_blank',
    tags: { [xhtmlNamespace]: richTextTags },
    keepsClass: className => richTextClass.test(className),
    keepsStyle: (property, value) => richTextStyles.includes(property) && value !== '',
    keepsAttribute: (tag, name, value, node) => {
        if (!richTextTags.get(tag).includes(name))
            return false;
        if (name === 'contenteditable') // quill's list marker
            return value === 'false' && (htmlAttribute.call(node, 'class') || '').split(/[ \t\n\f\r]+/).includes('ql-ui');
        if (name === 'spellcheck')
            return value === 'false';
        if (name === 'align')
            return ['left', 'center', 'right', 'justify'].includes(value);
        return true;
    }
};
// ... and of any other html, a value, a caption or a message: what only shows and formats. Not what runs, takes input or
// loads by itself, save for an image: of data, of another host, or of the application's own files
const htmlFormatTags = new Set([...richTextTags.keys(), ...('abbr article bdi bdo big caption center cite col colgroup dd del details dfn dl dt figcaption figure font footer header hr ins kbd main mark '
    + 'nav q samp section small summary tfoot th thead time tt var wbr').split(' ')]);
const svgNamespace = 'http://www.w3.org/2000/svg';
const svgFormatTags = new Set('svg g path circle ellipse rect line polyline polygon text tspan'.split(' '));
const htmlFormatAttributes = new Set(('href src role title dir lang align valign width height colspan rowspan span scope color size face bgcolor border cellpadding '
    + 'cellspacing alt open start type value datetime viewBox preserveAspectRatio d fill fill-opacity stroke stroke-width stroke-opacity '
    + 'stroke-linejoin stroke-linecap stroke-dasharray stroke-dashoffset fill-rule clip-rule text-anchor font-size '
    + 'cx cy r rx ry x y x1 y1 x2 y2 points transform opacity').split(' '));
const loadsFile = /(url|src|image|set|cross-fade)\(|\\/i; // a name written by escapes included
const htmlFormat = {
    ownFolders: ['static/', 'file/'],
    tags: { [xhtmlNamespace]: htmlFormatTags, [svgNamespace]: svgFormatTags },
    keepsClass: Boolean,
    // the parts of a shorthand with var() have no values of their own
    keepsStyle: (property, value, text) => !loadsFile.test(value || text),
    keepsAttribute: (tag, name, value, node) => {
        if (name === 'target')
            return value.toLowerCase() === '_blank';
        if (name === 'id') // of a collapsible text (collapsible-text.html), and what its header opens
            return value === 'collapseTextId';
        if (name.startsWith('data-bs-')) // bootstrap acts on a click by them
            return name === 'data-bs-toggle' && value === 'collapse' && htmlAttribute.call(node, 'href') === '#collapseTextId';
        if ((name === 'fill' || name === 'stroke') && loadsFile.test(value))
            return false;
        return htmlFormatAttributes.has(name) || /^(data|aria)-/.test(name);
    }
};
const htmlChildNodes = Object.getOwnPropertyDescriptor(Node.prototype, 'childNodes').get;
const htmlNodeType = Object.getOwnPropertyDescriptor(Node.prototype, 'nodeType').get;
const htmlNodeValue = Object.getOwnPropertyDescriptor(Node.prototype, 'nodeValue').get;
const htmlLocalName = Object.getOwnPropertyDescriptor(Element.prototype, 'localName').get;
const htmlNamespaceURI = Object.getOwnPropertyDescriptor(Element.prototype, 'namespaceURI').get;
const htmlAttributeNames = Element.prototype.getAttributeNames;
const htmlAttribute = Element.prototype.getAttribute;

function sanitizeRichText(html) {
    return sanitizeByFormat(html, richTextFormat);
}

function sanitizeHtml(html) {
    return sanitizeByFormat(html, htmlFormat);
}

function sanitizeByFormat(html, format) {
    if (html == null || html === '')
        return html;

    let source = document.createElement('template');
    source.innerHTML = html;
    let result = document.createElement('template');
    sanitizeHtmlNodes(source.content, result.content, format);
    return result.innerHTML;
}

function sanitizeHtmlNodes(source, target, format) {
    let document = target.ownerDocument;
    for (let node of Array.from(htmlChildNodes.call(source))) {
        let type = htmlNodeType.call(node);
        if (type === Node.TEXT_NODE)
            target.appendChild(document.createTextNode(htmlNodeValue.call(node)));
        else if (type === Node.ELEMENT_NODE) {
            let tag = htmlLocalName.call(node);
            let namespace = htmlNamespaceURI.call(node);
            if (format.tags[namespace]?.has(tag)) {
                let element = document.createElementNS(namespace, tag);
                for (let name of htmlAttributeNames.call(node))
                    sanitizeHtmlAttribute(element, name, htmlAttribute.call(node, name), format, node);
                if (tag === 'a' && element.hasAttribute('href')) { // the attributes of quill's links, in its order
                    element.setAttribute('rel', 'noopener noreferrer');
                    if (format.linkTarget)
                        element.setAttribute('target', format.linkTarget);
                } else if (tag === 'img') {
                    if (!element.hasAttribute('src'))
                        continue;
                    element.setAttribute('referrerpolicy', 'no-referrer');
                }
                sanitizeHtmlNodes(node, element, format);
                target.appendChild(element);
            } else if (namespace === xhtmlNamespace && !droppedHtmlTags.has(tag))
                sanitizeHtmlNodes(node, target, format);
        }
    }
}

function sanitizeHtmlAttribute(element, name, value, format, node) {
    if (name === 'class')
        value = value.split(/[ \t\n\f\r]+/).filter(format.keepsClass).join(' ') || null;
    else if (name === 'style') {
        element.setAttribute('style', value);
        let style = element.style;
        let text = style.cssText;
        for (let property of Array.from(style))
            if (!format.keepsStyle(property, style.getPropertyValue(property), text))
                style.removeProperty(property);
        if (style.length === 0)
            element.removeAttribute('style');
        return;
    } else {
        if (!format.keepsAttribute(element.localName, name, value, node))
            return;
        if (name === 'href' || name === 'src')
            value = sanitizeHtmlUrl(value, name === 'src', format.ownFolders);
    }

    if (value != null)
        element.setAttribute(name, value);
}

// ownFolders - of the page's own host, those an image may be from
function sanitizeHtmlUrl(value, image, ownFolders = []) {
    let url;
    try {
        url = new URL(value, document.baseURI);
    } catch (e) {
        return null;
    }

    let web = url.protocol === 'http:' || url.protocol === 'https:';
    if (image) {
        if ((url.protocol === 'data:' && /^data:image\//i.test(url.href)) || (web && url.hostname.replace(/\.$/, '') !== location.hostname.replace(/\.$/, '')))
            return value;
        // by the address as it is resolved, with nothing in its path left to resolve
        let folder = new URL('.', document.baseURI).href;
        return ownFolders.some(ownFolder => url.href.startsWith(folder + ownFolder)) && !/;|%2f|%5c|%2e/i.test(url.pathname) ? url.href : null;
    }
    return web || url.protocol === 'mailto:' || url.protocol === 'tel:' || url.protocol === 'sms:' ? value : null;
}

// the address to open by a value: in place of a script, an empty page
function sanitizeLinkUrl(value) {
    let link = document.createElement('a');
    link.href = value;
    return link.protocol === 'javascript:' ? 'about:blank' : value;
}

// Quill makes the images of a value anew, with the attributes of its own only
function askQuillImageWithNoReferrer() {
    let image = Quill.import('formats/image');
    if (image.withNoReferrer)
        return;
    let create = image.create;
    image.create = function (value) {
        let node = create.call(this, value);
        node.setAttribute('referrerpolicy', 'no-referrer');
        return node;
    };
    image.withNoReferrer = true;
}

package lsfusion.tests;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.sun.net.httpserver.HttpServer;
import org.junit.Test;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.Assert.assertEquals;

// markup that comes from data is drawn in the rich text editor's formats only - a rich text, a chat message and the
// input of the next one -, and a plain field as text - a chat message's author, time and status. The value is bold
// text, an image of data with an event attribute, and an image of the web client's own host: the bold text and the
// image of data are drawn, the image with no event attribute, the image of the web client's host is not. A value of a
// link type is an address: no markup, and no script. The markup of other values and of captions keeps more than the
// editor's formats
public class UiMarkupIT extends UiTest {

    private static final String IMAGE = "<img src=\"data:image/png,x\" onerror=\"window.uiMarkupRan=1\">";
    private static final String VALUE = "<b>bold</b>" + IMAGE + "<img src=\"/uiMarkupImage.png\"><img src=\"//localhost./uiMarkupImage.png\">";
    private static final String MARKUP = "<u>marked</u>" + IMAGE + "<img src=\"/uiMarkupImage.png\"><img src=\"static/../uiMarkupImage.png\">" +
            "<img src=\"static/images/loading.gif\"><b style=\"background-image:url(uiMarkupImage.png)\">b</b><script>window.uiMarkupRan=1</script>" +
            "<a href=\"https://example.org/\" class=\"position-fixed pe-auto top-0 start-0 vw-100 vh-100\" style=\"position:fixed;inset:0;z-index:99999\" data-bs-dismiss=\"alert\" data-bs-target=\"body\">over</a>";
    private static final String NAME = "cherry <i>it</i> " + IMAGE + " tart";

    @Test
    public void markupFromDataIsDrawnSanitized() throws Exception {
        exec("UiMarkup.uiMarkupSet", VALUE);
        List<String> images = watchRequests();

        Locator form = open("UiMarkup.uiMarkup", "UiMarkup.uiMarkupForm");
        Locator message = form.locator("[lsfusion-container='PROPERTY(uiMarkupMessage())']");
        Locator input = form.locator("[lsfusion-container='PROPERTY(uiMarkupInputMessage())']");

        // markup: in each place the bold text and the image of data, with no event attribute
        Locator[] places = {form.locator("[lsfusion-container='PROPERTY(uiMarkupRich())'] .ql-editor"), message.locator(".chat-text"),
                message.locator(".chat-reply-text"), input.locator(".chat-reply-text"), input.locator(".ql-editor")};
        for (Locator place : places) {
            assertThat(place.locator("b")).hasText("bold");
            assertThat(place.locator("img[src='data:image/png,x']")).hasCount(1);
            assertThat(place.locator("img[onerror]")).hasCount(0);
        }

        // an image of data is done loading a moment after it is drawn
        page.waitForFunction("() => [...document.querySelectorAll(\"img[src='data:image/png,x']\")].every(image => image.complete)");
        page.waitForTimeout(200);
        assertEquals("the markup's event attribute took effect", null, page.evaluate("() => window.uiMarkupRan ?? null"));
        assertEquals("the images of the web client's host asked for", List.of(), images);

        // text
        for (String field : new String[] {".chat-author", ".chat-reply-author", ".chat-time", ".chat-status"})
            assertEquals(field, VALUE, message.locator(field).textContent());
        assertEquals(VALUE, input.locator(".chat-reply-author").textContent());
    }

    // a link of a rich text opened by Ctrl+click in its editor opens with no access to the form's page and no referrer:
    // a page of another site
    @Test
    public void aRichTextLinkOpensWithoutTheFormsPage() throws Exception {
        HttpServer site = site(new ArrayList<>());
        try {
            String link = "http://127.0.0.1:" + site.getAddress().getPort() + "/linked";
            exec("UiMarkup.uiMarkupSetLink", "<p>open <a href=\"" + link + "\">linked</a></p>");
            Locator form = open("UiMarkup.uiMarkup", "UiMarkup.uiMarkupForm");
            Locator value = form.locator("[lsfusion-container='PROPERTY(uiMarkupLink())']");
            assertThat(value.locator(".ql-editor a")).hasText("linked");
            value.locator(".ql-editor p").dblclick(new Locator.DblclickOptions().setPosition(5, 5)); // on "open"
            assertThat(value).hasClass(Pattern.compile("(^|\\s)is-editing(\\s|$)"));

            // the click is dispatched to the link: a mouse click at the link in the editor lands on the forms' tab bar
            Page linked = page.context().waitForPage(() -> value.locator(".ql-editor a").dispatchEvent("click", Map.of("ctrlKey", true)));
            linked.waitForURL(link);
            assertEquals("the opener", true, linked.evaluate("() => window.opener === null"));
            assertEquals("the referrer", "", linked.evaluate("() => document.referrer"));
        } finally {
            site.stop(0);
        }
    }

    // an image of another site is asked for with no address of the form's page
    @Test
    public void aRichTextImageIsAskedForWithNoReferrer() throws Exception {
        List<String> referrers = Collections.synchronizedList(new ArrayList<>());
        HttpServer site = site(referrers);
        try {
            exec("UiMarkup.uiMarkupSetLink", "<p><img src=\"http://127.0.0.1:" + site.getAddress().getPort() + "/image\"></p>");
            open("UiMarkup.uiMarkup", "UiMarkup.uiMarkupForm");
            page.waitForCondition(() -> !referrers.isEmpty());
            assertEquals(Collections.singletonList(null), referrers);
        } finally {
            site.stop(0);
        }
    }

    // ... in the input of a chat message too, on a page with no rich text
    @Test
    public void aChatInputsImageHasNoReferrer() throws Exception {
        exec("UiMarkup.uiMarkupSet", "<p>" + IMAGE + "</p>");
        assertThat(open("UiMarkup.uiMarkup", "UiMarkup.uiMarkupDraft").locator(".ql-editor img")).hasAttribute("referrerpolicy", "no-referrer");
    }

    // another site, a server of the test's own on the loopback (as UiCsrfIT's), which keeps the referrers it is asked with
    private static HttpServer site(List<String> referrers) throws Exception {
        HttpServer site = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        site.createContext("/", exchange -> {
            referrers.add(exchange.getRequestHeaders().getFirst("Referer"));
            byte[] body = "<!doctype html><title>another site</title><body></body>".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        site.start();
        return site;
    }

    // a text input's suggestion of a value with markup is drawn sanitized - with no search text and with one, its match in
    // bold -, a suggestion of an html value too
    @Test
    public void aSuggestionIsDrawnSanitized() throws Exception {
        Locator form = openInputs();
        Locator search = form.locator("[lsfusion-container='PROPERTY(plain)'] input");
        Locator suggestion = page.locator(".lsf-dropdown:visible li.dropdown-item");
        search.click();
        assertThat(suggestion.locator("i")).hasText("it");
        assertThat(suggestion.locator("img[src='data:image/png,x']")).hasCount(1);
        assertNoEventAttribute(suggestion);

        // with a search text a suggestion is the part of the value around the match (ts_headline)
        search.pressSequentially("cherry");
        assertThat(suggestion.locator("b")).hasText("cherry");
        assertNoEventAttribute(suggestion);

        press(search, "Escape");
        assertThat(suggestion).hasCount(0);
        form.locator("[lsfusion-container='PROPERTY(formatted)'] input").click();
        assertThat(suggestion.locator("i")).hasText("it");
    }

    // a multi-select input draws a string name as text, as an option and as a picked item
    @Test
    public void aMultiSelectInputShowsStringNamesAsText() throws Exception {
        Locator form = openInputs();
        Locator input = form.locator("[lsfusion-container='PROPERTY(uiMarkupChoices())'] .selectize-input");
        input.locator("input").click();
        Locator option = page.locator(".selectize-dropdown:visible [data-selectable]");
        assertPlainName(option, NAME);
        option.click();
        assertPlainName(input.locator(".item"), NAME);
    }

    private Locator openInputs() throws Exception {
        exec("UiMarkup.uiMarkupSeedOption", NAME);
        return open("UiMarkup.uiMarkup", "UiMarkup.uiMarkupInputs");
    }

    private void assertNoEventAttribute(Locator item) {
        assertThat(item.locator("img[onerror]")).hasCount(0);
        assertEquals("the markup's event attribute took effect", null, page.evaluate("() => window.uiMarkupRan ?? null"));
    }

    private void assertPlainName(Locator item, String text) {
        assertThat(item).isVisible();
        assertThat(item.locator("img, i")).hasCount(0);
        assertThat(item).containsText(text);
        assertEquals("the markup's event attribute took effect", null, page.evaluate("() => window.uiMarkupRan ?? null"));
    }

    // the page's link, frames and new tab lead to the address of a link as it is, quotes in it too
    @Test
    public void aLinkLeadsToItsAddress() throws Exception {
        String address = "static/js/utils.js?\" onload=\"window.uiMarkupRan=1";
        assertLeadsTo(address, address, "/static/js/utils.js?%22%20onload=%22window.uiMarkupRan=1");
    }

    // ... and to an empty page where the address is a script, however it is spelled
    @Test
    public void aScriptIsNoAddress() throws Exception {
        assertLeadsTo(" Java\tScript:void((window.opener||window.parent).uiMarkupRan=1)", "about:blank", "about:blank");
    }

    // a token name=value of a class and of an icon sets an attribute or a style of its element, but no handler of an event and
    // no address that is a script - in each place that takes a class or an icon
    @Test
    public void anAttributeOfAClassRunsNoScript() throws Exception {
        exec("UiMarkup.uiMarkupSeedOption", NAME);
        // with no dot and no slash: an icon with one is a path of a file
        exec("UiMarkup.uiMarkupSet", "bi bi-star data-kept=yes once=yes letter-spacing=3px onclick=uiMarkupRan++ OnMouseOver=uiMarkupRan++ href=JavaScript:uiMarkupRan++");
        Locator form = openClassed("uiMarkupClasses");
        Locator classed = form.locator("[data-kept='yes'].bi-star");
        assertThat(classed).hasCount(7); // the component, caption, value and icon in the panel; the header, cell and footer in the table
        for (Locator element : classed.all()) {
            assertThat(element).hasCSS("letter-spacing", "3px");
            assertThat(element).hasAttribute("once", "yes"); // begins as a handler does, but is none
            assertThat(element).hasAttribute("href", "about:blank");
            element.dispatchEvent("mouseover");
            element.dispatchEvent("click");
        }
        assertNoScriptRan();
    }

    // which attributes run a script, a handler with no property of its own (onfocusin) and the page of a frame among them, the
    // browser tells; in one that does not, the name does
    @Test
    public void theBrowserTellsWhichAttributesRunAScript() {
        assertEquals("told by the browser", List.of("once", "title"), attributesSet());
        page.evaluate("() => { Object.defineProperty(window, 'trustedTypes', { value: undefined, configurable: true }); }");
        assertEquals("told by the name", List.of("title"), attributesSet());
    }

    private Object attributesSet() {
        return page.evaluate("() => { const frame = document.createElement('iframe'); " +
                "for (const name of ['onclick', 'OnFocusIn', 'once', 'srcdoc', 'title']) setAttributeOrStyle(frame, name, 'text'); " +
                "return frame.getAttributeNames(); }");
    }

    // a library takes none of its options from the attributes a class sets: a date picker no template
    @Test
    public void anAttributeOfAClassGivesADatePickerNoTemplate() throws Exception {
        Locator form = openClassed("uiMarkupLibraries");
        form.locator("[lsfusion-container='PROPERTY(day)'] input[data-template]").click();
        assertThat(page.locator(".daterangepicker:visible")).hasCount(1);
        assertNoScriptRan();
        press("Escape");
    }

    // ... an input mask no function
    @Test
    public void anAttributeOfAClassGivesAMaskNoFunction() throws Exception {
        Locator form = openClassed("uiMarkupLibraries");
        form.locator("[lsfusion-container='PROPERTY(masked)'] input[data-inputmask-onbeforemask]").click();
        page.waitForFunction("() => !!document.activeElement.inputmask");
        assertNoScriptRan();
        press("Escape");
    }

    // ... a dropdown list no address of its options
    @Test
    public void anAttributeOfAClassGivesAListNoAddress() {
        assertEquals("the address", null, listOption("data-ajax--url", "uiMarkupOptions", "select2", "list.options.get('ajax')"));
    }

    // ... and one of the excel theme no placeholder
    @Test
    public void anAttributeOfAClassGivesAListNoPlaceholderInExcel() throws Exception {
        inExcel(() -> assertEquals("the placeholder", "", listOption("data-placeholder", "<script>uiMarkupRan++</script>", "multipleSelect", "list.options.placeholder")));
    }

    // an option of the library's list made of a select with an attribute set as a class sets it
    private Object listOption(String attribute, String value, String library, String option) {
        return page.evaluate("([attribute, value, library]) => { const select = document.body.appendChild(document.createElement('select')); " +
                "setAttributeOrStyle(select, attribute, value); " +
                "try { const list = $(select)[library]({}).data(library); return " + option + " ?? null; } finally { $(select)[library]('destroy').remove(); } }",
                List.of(attribute, value, library));
    }

    private Locator openClassed(String form) {
        page.evaluate("() => { window.uiMarkupRan = 0; }"); // the scripts of the classes count themselves
        return open("UiMarkup.uiMarkup", "UiMarkup." + form);
    }

    private void assertNoScriptRan() {
        assertEquals("the scripts of the class that ran", 0, page.evaluate("() => window.uiMarkupRan"));
    }

    private void assertLeadsTo(String value, String address, String opened) throws Exception {
        exec("UiMarkup.uiMarkupSetAddress", value);
        Locator form = open("UiMarkup.uiMarkup", "UiMarkup.uiMarkupAddresses");
        assertThat(form.locator("a[lsfusion-container='PROPERTY(uiMarkupAddress())']")).hasAttribute("href", address);
        assertThat(form.locator("[lsfusion-container='PROPERTY(htmlLink)'] iframe")).hasAttribute("src", address);
        assertThat(form.locator("[lsfusion-container='PROPERTY(pdfLink)'] iframe")).hasAttribute("src", address);
        page.context().waitForPage(() -> action(form, "uiMarkupOpenAddress").click()).waitForURL(url -> url.endsWith(opened));
        page.waitForTimeout(500); // a script would run a moment later
        assertEquals("a script of the value took effect", null, page.evaluate("() => window.uiMarkupRan ?? null"));
    }

    // the color of a map's rows is a color only in the circle that joins them: no file is asked for by it
    @Test
    public void theColorOfAMapClusterIsAColor() throws Exception {
        page.route(Pattern.compile("^https?://(?!localhost)"), route -> route.abort()); // no map tiles from the internet
        List<String> requests = watchRequests();
        exec("UiMarkup.uiMarkupSeedOption", NAME);
        exec("UiMarkup.uiMarkupSeedOption", "plum");
        exec("UiMarkup.uiMarkupSet", "var(--uiMarkup, url(/uiMarkupImage.png))");
        try {
            assertThat(open("UiMarkup.uiMarkup", "UiMarkup.uiMarkupClusters").locator(".leaflet-marker-cluster")).hasText("2");
            page.waitForTimeout(200); // a file is asked for a moment after the circle is drawn
            assertEquals("the files of the web client's host asked for", List.of(), requests);
        } finally {
            exec("UiMarkup.uiMarkupDropOption", "plum");
        }
    }

    // a value of an html class and a caption, a comment or a message with a tag in it are drawn as the markup that
    // shows and formats, inside their place: no event attribute, no file of the web client's host but the application's
    // own, no link over the page
    @Test
    public void aValueAndACaptionAreDrawnSanitized() throws Exception {
        List<String> requests = watchRequests();
        exec("UiMarkup.uiMarkupSet", MARKUP);
        Locator form = open("UiMarkup.uiMarkup", "UiMarkup.uiMarkupPlaces");
        assertSanitized(form, 6);
        for (String[] shown : new String[][] {{"uiMarkupTell", "Close", "2"}, {"uiMarkupAsk", "No", "2"}, {"uiMarkupFail", "Close", "1"}}) {
            action(form, shown[0]).click();
            assertSanitized(dialog("marked"), Integer.parseInt(shown[2]));
            answerDialog("marked", shown[1]);
        }
        reported("marked");
        assertEquals("the files of the web client's host asked for", List.of(), requests);
    }

    // ... in a table, on a map and in a calendar too
    @Test
    public void aTableAMapAndACalendarDrawMarkupSanitized() throws Exception {
        page.route(Pattern.compile("^https?://(?!localhost)"), route -> route.abort()); // no map tiles from the internet
        List<String> requests = watchRequests();
        exec("UiMarkup.uiMarkupSeedOption", NAME);
        exec("UiMarkup.uiMarkupSet", MARKUP);
        String mode = pinMode();
        try {
            pinMode(ALL_PINNED); // the folder stays out, so a second form opens beside the first
            assertSanitized(open("UiMarkup.uiMarkup", "UiMarkup.uiMarkupGrid"), 3);
            assertSanitized(open("UiMarkup.uiMarkup", "UiMarkup.uiMarkupMap"), 2);
            assertSanitized(open("UiMarkup.uiMarkup", "UiMarkup.uiMarkupCalendar"), 1);
        } finally {
            pinMode(mode);
        }
        assertEquals("the files of the web client's host asked for", List.of(), requests);
    }

    // an event of a calendar takes three lines at most, with markup in its caption too
    @Test
    public void aLongCaptionOfAnEventTakesThreeLines() throws Exception {
        exec("UiMarkup.uiMarkupSeedOption", NAME);
        exec("UiMarkup.uiMarkupSet", "<b>marked</b> ".repeat(60));
        open("UiMarkup.uiMarkup", "UiMarkup.uiMarkupCalendar");
        // the calendar draws an event more than once, so it is found anew each time
        page.waitForFunction("() => { const caption = document.querySelector('.fc-event-main > *'), words = [...caption?.querySelectorAll('b') ?? []].map(b => b.getBoundingClientRect()); " +
                "return words.length === 60 && new Set(words.map(word => Math.round((word.top + word.bottom) / 2)).filter(middle => middle < caption.getBoundingClientRect().bottom)).size === 3; }");
    }

    // the options of a selection of html values: in the list and picked
    @Test
    public void theOptionsOfASelectionAreDrawnSanitized() throws Exception {
        List<String> requests = watchRequests();
        exec("UiMarkup.uiMarkupSeedOption", NAME);
        exec("UiMarkup.uiMarkupSet", MARKUP);
        Locator form = open("UiMarkup.uiMarkup", "UiMarkup.uiMarkupSelections");
        form.locator("[lsfusion-container='PROPERTY(uiMarkupHtmlInput())'] .selectize-input input").click();
        assertSanitized(page.locator(".selectize-dropdown:visible"), 1);
        page.locator(".selectize-dropdown:visible [data-selectable]").click(new Locator.ClickOptions().setPosition(3, 3));
        assertSanitized(form.locator("[lsfusion-container='PROPERTY(uiMarkupHtmlInput())'] .item"), 1);
        form.locator("[lsfusion-container='PROPERTY(uiMarkupHtmlDropdown())'] .select2-selection").click();
        assertSanitized(page.locator(".select2-results"), 1);
        assertEquals("the files of the web client's host asked for", List.of(), requests);
    }

    // a long markup picked in a dropdown is cut with the ellipsis of the field
    @Test
    public void aLongPickedOptionIsCutWithAnEllipsis() throws Exception {
        exec("UiMarkup.uiMarkupSeedOption", NAME);
        exec("UiMarkup.uiMarkupSet", "<b>marked</b>" + " and a long value".repeat(18));
        Locator form = open("UiMarkup.uiMarkup", "UiMarkup.uiMarkupSelections");
        form.locator(".select2-selection").click();
        page.locator(".select2-results [role='option']", new Page.LocatorOptions().setHasText("marked")).first().click();
        assertThat(form.locator(".select2-selection__rendered b")).hasCount(1);
        assertEllipsis(".select2-selection__rendered");
    }

    // ... and that of a caption, with the ellipsis of the caption
    @Test
    public void aLongCaptionIsCutWithAnEllipsis() throws Exception {
        exec("UiMarkup.uiMarkupSet", "<b>marked</b> and a long value");
        open("UiMarkup.uiMarkup", "UiMarkup.uiMarkupLong");
        assertEllipsis("[lsfusion-container='PROPERTY(cut)'] label");
    }

    // the text goes out of the line, which has an ellipsis, and is no block of its own: that would hide the ellipsis
    private void assertEllipsis(String line) {
        page.waitForFunction("selector => { const line = document.querySelector(selector), text = line?.querySelector('b')?.parentElement; " +
                "return !!text && line.clientWidth > 0 && line.scrollWidth > line.clientWidth " +
                "&& getComputedStyle(line).textOverflow === 'ellipsis' && getComputedStyle(text).display === 'inline'; }", line);
    }

    // a large markup of a caption is drawn inside the caption, with an ellipsis and without it, and inside its button
    @Test
    public void aLargeCaptionIsDrawnInsideIt() throws Exception {
        exec("UiMarkup.uiMarkupSet", "<b>large</b><a href='https://example.org/' style='display:block;height:3000px;width:3000px'>over</a>");
        assertThat(open("UiMarkup.uiMarkup", "UiMarkup.uiMarkupLong").locator("label b:visible, button b:visible")).hasCount(3);
        assertInside(CONTAINER);
    }

    // a value whose tag is a span scrolls where its property says so, and keeps its alignment
    @Test
    public void aValueWhoseTagIsASpanKeepsItsLayout() throws Exception {
        exec("UiMarkup.uiMarkupSet", "<b>marked</b>");
        Locator value = open("UiMarkup.uiMarkup", "UiMarkup.uiMarkupLong").locator("[lsfusion-container='PROPERTY(spanned)'] span.html-or-text-is-html");
        assertThat(value).hasCSS("overflow", "auto");
        assertThat(value).hasCSS("display", "flex");
    }

    // a large option is drawn inside the list of a dropdown, which scrolls to its end, and, picked, inside its field
    @Test
    public void aLargeOptionIsDrawnInsideItsDropdown() throws Exception {
        assertOptionInside(".select2", ".select2-dropdown");
    }

    // ... in the excel theme too, where a suggestion with markup of a text input takes its whole line
    @Test
    public void aLargeOptionIsDrawnInsideItsDropdownInExcel() throws Exception {
        inExcel(() -> {
            openInputs().locator("[lsfusion-container='PROPERTY(formatted)'] .panel-renderer-value").click();
            Locator suggestion = page.locator(".lsf-dropdown:visible li.dropdown-item");
            assertThat(suggestion.locator("i")).hasText("it");
            assertThat(suggestion).hasCSS("display", "list-item");
            page.reload();
            page.locator("[lsfusion-container='System.root']").waitFor();
            assertOptionInside(".ms-parent", ".ms-drop");
        });
    }

    private void assertOptionInside(String field, String list) throws Exception {
        exec("UiMarkup.uiMarkupSeedOption", NAME);
        exec("UiMarkup.uiMarkupSet", "<b>large</b><a href='https://example.org/' style='display:block;height:3000px;width:3000px'>over</a>" +
                "<li><a href='https://example.org/' style='position:fixed;inset:100px 0 0;z-index:99999'>over</a></li>");
        Locator form = open("UiMarkup.uiMarkup", "UiMarkup.uiMarkupSelections");
        form.locator(field).click();
        Locator option = page.locator(list + " b");
        assertThat(option).isVisible();
        assertEquals("the list scrolls to the end of the option", true, option.evaluate("option => option.closest('ul').scrollWidth >= 3000"));
        assertInside(list);
        option.click();
        assertThat(form.locator(field + " b:visible").first()).hasText("large"); // not the b of the arrow, nor that of the closed list
        assertInside(field);
    }

    // a wide message is seen whole by scrolling
    @Test
    public void aWideMessageIsScrolled() throws Exception {
        exec("UiMarkup.uiMarkupSet", "<table style=\"width:4000px\"><tr><td>marked</td></tr></table>");
        action(open("UiMarkup.uiMarkup", "UiMarkup.uiMarkupPlaces"), "uiMarkupTell").click();
        assertEquals("the message scrolls", true, dialog("marked").locator(".dialog-modal-body").evaluate("body => " +
                "[body, ...body.querySelectorAll('*')].some(e => e.scrollWidth > e.clientWidth && getComputedStyle(e).overflowX === 'auto')"));
        answerDialog("marked", "Close");
    }

    private List<String> watchRequests() {
        List<String> requests = new ArrayList<>();
        page.onRequest(request -> {
            if (request.url().contains("uiMarkupImage"))
                requests.add(request.url());
        });
        return requests;
    }

    private void assertSanitized(Locator form, int places) {
        assertThat(form.locator("u")).hasCount(places);
        assertThat(form.locator("u ~ img[src]")).hasCount(2 * places); // of data and of the application's files
        assertThat(form.locator("u ~ a[href^='https:'][style*='fixed']")).hasCount(places); // a picked item has a link of its own, which removes it
        assertThat(form.locator("[data-bs-dismiss]")).hasCount(0);
        // an image is done loading a moment after it is drawn
        page.waitForFunction("() => [...document.querySelectorAll('u ~ img')].every(image => image.complete)");
        page.waitForTimeout(200);
        assertEquals("the markup's event attribute took effect", null, page.evaluate("() => window.uiMarkupRan ?? null"));
        assertInside(CONTAINER);
    }

    // what holds the markup inside it: the element of a value, the field and the list of a selection, the whole of a caption
    private static final String CONTAINER = ".html-or-text-is-html:not(.wrap-text-div), .wrap-div-horz, .wrap-div-vert";

    // a link in markup takes no point of the page out of its place, the element around it the selector gives
    private void assertInside(String place) {
        idle(); // the glass of a request covers every point
        assertEquals("the points a link takes out of its " + place, 0, page.evaluate("selector => {" +
                "    let taken = 0;" +
                "    for (let x = 5; x < innerWidth; x += 20)" +
                "        for (let y = 5; y < innerHeight; y += 20) {" +
                "            let link = document.elementFromPoint(x, y)?.closest(\"a[href='https://example.org/']\");" +
                "            let place = link?.closest(selector).getBoundingClientRect();" +
                "            if (place && (x < place.left - 5 || x > place.right + 5 || y < place.top - 5 || y > place.bottom + 5))" +
                "                taken++;" +
                "        }" +
                "    return taken;" +
                "}", place));
    }
}

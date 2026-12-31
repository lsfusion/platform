package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Test;

import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.Assert.assertEquals;

// the platform's grid (UiGrid.lsf)
public class UiGridIT extends UiTest {

    // a value typed into a cell reaches the database when the form is saved
    @Test
    public void editAndSave() throws Exception {
        String name = "Item " + System.nanoTime(); // unique : the item of a failed attempt stays in the database for its rerun
        exec("UiGrid.uiGridSeed", name);

        Locator form = open("UiGrid.uiGrid", "UiGrid.uiGridItems");
        Locator quantity = row(form, "uiGridName(i)", name).locator("td[lsfusion-container='PROPERTY(uiGridQuantity(i))']");
        edit(quantity, "123"); // under 1000 : above it the grid shows a thousands separator
        assertThat(quantity).hasText("123");
        form.locator("button[lsfusion-container='PROPERTY(formApply())']").click();
        check("UiGrid.uiGridCheckQuantity", name, "123");
        close(form);
    }

    // a column whose message for its regexp a property gives, while its regexp is the design's, is drawn: the grid
    // read the message among the regexps the form sent, of which there were none
    @Test
    public void aRegexpMessageGivenByAPropertyIsDrawn() throws Exception {
        String name = "Item " + System.nanoTime();
        exec("UiGrid.uiGridSeed", name);

        Locator form = open("UiGrid.uiGrid", "UiGrid.uiGridMessages");
        assertThat(cell(form, "uiGridName(i)", name)).isVisible();
        close(form);
    }

    // an interval of moments is shown and picked in the form's time zone, as a moment is, where the browser is in another
    // one too: its bounds were off by the difference of the two
    @Test
    @InTimeZone("Asia/Tokyo")
    public void anIntervalOfMomentsIsInTheFormsTimeZone() throws Exception {
        String name = "Item " + System.nanoTime();
        exec("UiGrid.uiGridSeedSpan", name);

        Locator form = open("UiGrid.uiGrid", "UiGrid.uiGridSpans");
        Locator row = row(form, "uiGridName(i)", name), span = row.locator(cellSelector("uiGridSpan(i)"));
        assertThat(row.locator(cellSelector("uiGridMoment(i)"))).containsText("10:30");
        String moment = row.locator(cellSelector("uiGridMoment(i)")).innerText();
        assertThat(span).hasText(moment + " - " + moment);
        span.dblclick();
        page.locator(".daterangepicker .left .hourselect").selectOption("11"); // the end goes after the start
        page.locator(".daterangepicker .applyBtn").click();
        assertThat(row.locator(cellSelector("uiGridSpanStart(i)"))).hasText(moment.replace("10:30", "11:30"));
        form.locator("button[lsfusion-container='PROPERTY(formApply())']").click();
        close(form);
    }

    // an interval of times typed is the one a script makes of the same times: it kept the day it was typed on
    @Test
    public void anIntervalOfTimesHasNoDayOfItsOwn() throws Exception {
        String name = "Item " + System.nanoTime();
        exec("UiGrid.uiGridSeedSpan", name);

        Locator form = open("UiGrid.uiGrid", "UiGrid.uiGridSpans");
        Locator row = row(form, "uiGridName(i)", name), shift = row.locator(cellSelector("uiGridShift(i)"));
        assertThat(shift).containsText("10:00");
        String earlier = shift.innerText().replace("10:00", "9:00");
        shift.dblclick();
        Locator editor = shift.locator("input");
        editor.fill(earlier);
        editor.press("End"); // the picker, whose times are committed, reads the text when a key is let go
        editor.press("Enter");
        assertThat(row.locator(cellSelector("uiGridShiftKind(i)"))).hasText("day shift");
        form.locator("button[lsfusion-container='PROPERTY(formApply())']").click();
        close(form);
    }

    // the footer of a column of images is an image too, which the grid draws as it draws the cells: the server sent it as
    // TRUE, which the grid's image renderer threw on - the footer stayed empty, and the form no longer closed
    @Test
    public void anImageFooterIsDrawn() {
        Locator form = open("UiGrid.uiGrid", "UiGrid.uiGridPictures");
        assertEquals("a footer", form.locator("tfoot img").evaluate("img => fetch(img.src)"
                + ".then(response => response.ok ? response.text() : img.src + ' -> HTTP ' + response.status)"));
        close(form);
    }

    // a file as an image is drawn by what it is: a page in a frame, a picture as an image. A picture that came after a page
    // was put into the page's frame, and a page whose extension was written in upper case was a broken image
    @Test
    public void aFileImageIsDrawnByItsExtension() {
        Locator form = open("UiGrid.uiGrid", "UiGrid.uiGridFileImage");
        assertThat(form.locator("iframe.wrap-text-img")).hasCount(1);
        action(form, "uiGridFileToPicture").click();
        assertThat(form.locator("img.wrap-text-img")).hasCount(1);
        assertThat(form.locator("iframe.wrap-text-img")).hasCount(0);
        action(form, "uiGridFileToIcon").click();
        assertThat(form.locator("i.bi-plus.wrap-text-img")).hasCount(1);
        close(form);
    }

    // a footer of another type than its column's is drawn as a value of its own type, as its element too: under a column
    // of images a text file as a file's icon, a string as a text, a link to an image as the image, a logical as a checked
    // box, and under a column of logicals a string as a text, not in the column's input. The grid drew such a footer with
    // the column's renderer, which threw on the image column's (the footers stayed empty) and drew the string as a box
    @Test
    public void aFooterOfAnotherTypeIsDrawnAsSuch() {
        Locator form = open("UiGrid.uiGrid", "UiGrid.uiGridFooters");
        assertThat(form.locator("tfoot i.bi-file-earmark")).hasCount(1);
        assertThat(form.locator("tfoot")).containsText("a string footer");
        assertThat(form.locator("tfoot img[src='a-link-footer.png']")).hasCount(1);
        assertThat(form.locator("tfoot input[type=checkbox]")).isChecked();
        assertThat(form.locator("tfoot input")).hasCount(1);
        assertThat(form.locator("tfoot")).containsText("a footer of checks");
        close(form);
    }

    // the column's pattern formats a footer of the column's kind of type only, as the print view does: a whole number under
    // the dates or under the numbers with leading zeros is shown as a number, a date under the dates and a number under the
    // numbers by their columns' patterns. The grid formatted every footer by its column's pattern - the number under the
    // dates as "yyyy42.dd", a number pattern read out of the date pattern, and under the numbers as "000042"
    @Test
    public void aFooterOfAnotherTypeIsNotFormattedByItsColumnsPattern() {
        Locator form = open("UiGrid.uiGrid", "UiGrid.uiGridPatterns");
        assertThat(form.locator("tfoot th:not(.arrow-th)")).hasText(new String[]{"42", "2031.31.12", "42", "000007"});
        close(form);
    }

    // a footer is drawn by the pattern a property gives its column, and drawn anew when that pattern alone changes: the
    // grid drew its cells by the new one and left the footer in the old
    @Test
    public void aFooterFollowsItsColumnsPattern() throws Exception {
        exec("UiGrid.uiGridSeed", "Item " + System.nanoTime()); // the footer takes the pattern the rows have

        Locator form = open("UiGrid.uiGrid", "UiGrid.uiGridPatternChanged");
        Locator footer = form.locator("tfoot th:not(.arrow-th)");
        assertThat(footer).hasText("0007"); // the property's pattern, not the column's own
        action(form, "uiGridShortenPattern").click();
        assertThat(footer).hasText("007");
        close(form);
    }

    // a render function of a property named image is given the HTML of the image a cell names, and its string footer as
    // the text: the footer was converted as a cell is, as the image it names, and threw on the string - "createImageHTML
    // is not a function" in an Error box, the footer left empty
    @Test
    public void aRenderFunctionIsGivenAStringFooterAsAText() throws Exception {
        exec("UiGrid.uiGridSeed", "Item " + System.nanoTime());
        Locator form = open("UiGrid.uiGrid", "UiGrid.uiGridIcons");
        assertThat(form.locator("tfoot")).containsText("a string footer of icons");
        assertThat(form.locator("tbody i.bi-plus").first()).isVisible();
        close(form);
    }

    // a FOREGROUND colours the text of a cell that has a BACKGROUND too, in the current row and in another one, and in the
    // panel, where the input has the focus. Bootstrap's rules for a table cell and for a focused input are more specific
    // than the platform's, and the text was drawn in the theme's colour (#2004)
    @Test
    public void aForegroundColoursTheText() throws Exception {
        String first = "Item " + System.nanoTime(), second = "Item " + System.nanoTime();
        exec("UiGrid.uiGridSeed", first);
        exec("UiGrid.uiGridSeed", second);
        Locator form = open("UiGrid.uiGrid", "UiGrid.uiGridColors");
        for (String name : new String[]{first, second}) {
            Locator cell = cell(form, "uiGridName(i)", name);
            assertEquals(name, "rgb(85, 85, 0)", cell.evaluate(TEXT_COLOR));
            assertEquals(name, "rgb(221, 255, 255)", cell.evaluate("td => getComputedStyle(td).backgroundColor"));
        }
        assertEquals("panel", "rgb(85, 85, 0)", form.locator("[lsfusion-container='PROPERTY(panelName)'] input").evaluate("e => getComputedStyle(e).color"));
        close(form);
    }

    // the colour of the innermost element that holds the cell's text
    private static final String TEXT_COLOR = "td => { let e = td; for (const d of td.querySelectorAll('*'))"
            + " if ([...d.childNodes].some(n => n.nodeType === 3 && n.textContent.trim())) e = d; return getComputedStyle(e).color; }";

    // a text pasted into a cell runs the property's change for the cell's row where the change asks for no input too,
    // and where another group of the form has no current object
    @Test
    public void aTextPastedIntoACellChangesItsRow() throws Exception {
        exec("UiGrid.uiGridSeedLines", "3");
        Locator form = open("UiGrid.uiGrid", "UiGrid.uiGridPaste");
        String name = "[lsfusion-container='PROPERTY(uiGridLineChanged())']";
        Locator changed = form.locator(name + ".panel-renderer-value, " + name + " .panel-renderer-value");
        for (String line : new String[] {"line 2", "line 3"}) {
            click(cell(form, "name", line));
            pasteInto(page.locator(":focus"), "pasted");
            assertThat(changed).hasText(line);
        }
        close(form);
    }

    // a range of rows runs on from the row it starts from and shrinks back, a range of columns runs on beside it, a move
    // without Shift starts both anew, and every row and column is selected (GGridSelection) - and stays shown so when
    // selected again: the server says nothing of the rows it has as selected already, which the table took for their
    // not being selected, showing none
    @Test
    public void rowsAndColumnsAreSelected() throws Exception {
        exec("UiGrid.uiGridSeedLines", "20");
        Locator form = open("UiGrid.uiGrid", "UiGrid.uiGridSelection");
        Locator count = form.locator("[lsfusion-container='PROPERTY(selectedCount)']");
        Locator nameSelected = form.locator("[lsfusion-container='PROPERTY(nameSelected)'] input");
        Locator qtySelected = form.locator("[lsfusion-container='PROPERTY(qtySelected)'] input");
        Locator selectedCells = form.locator("td.column-select");
        click(form.locator("td[lsfusion-container='PROPERTY(qty)']").nth(1));
        assertThat(qtySelected).isChecked();
        for (int i = 0; i < 3; i++)
            press("Shift+ArrowDown");
        assertThat(count).hasText(Pattern.compile("(^|\\D)4$"));
        assertThat(selectedCells).hasCount(4);
        press("Shift+ArrowUp");
        assertThat(count).hasText(Pattern.compile("(^|\\D)3$"));
        assertThat(nameSelected).not().isChecked();
        press("Shift+ArrowLeft");
        assertThat(nameSelected).isChecked();
        assertThat(qtySelected).isChecked();
        assertThat(selectedCells).hasCount(6);
        press("ArrowRight"); // a range anew: the quantity alone, and its row
        assertThat(nameSelected).not().isChecked();
        assertThat(count).hasText(Pattern.compile("(^|\\D)1$"));
        assertThat(selectedCells).hasCount(0);
        answered(0, () -> press("Control+a"));
        assertThat(count).hasText(Pattern.compile("(^|\\D)20$"));
        assertThat(nameSelected).isChecked();
        assertThat(selectedCells).hasCount(60);
        answered(0, () -> press("Control+a"));
        assertThat(selectedCells).hasCount(60);
        close(form);
    }

    // the arrow that scrolls a table to its end leaves the keys to the cells: the current one moves to the next column
    @Test
    public void theKeysMoveByTheCellsAfterTheScrollArrow() throws Exception {
        exec("UiGrid.uiGridSeedLines", "100");
        Locator form = open("UiGrid.uiGrid", "UiGrid.uiGridSelection");
        Locator current = form.locator("tr.table-active");
        click(form.locator("td[lsfusion-container='PROPERTY(qty)']").nth(1));
        assertThat(current).containsText("line 2");
        page.mouse().wheel(0, 50);
        assertThat(form.locator("table.scrolled-up")).isVisible();
        // the arrow is shown for a while after a scroll, but not under automation (RecentlyEventClassHandler)
        form.locator("table.scrolled-up").evaluate("table => table.classList.add('was-scrolled-recently')");
        form.locator(".bottom-arrow button").click();
        assertThat(current).containsText("line 100");
        press("ArrowLeft");
        assertThat(current.locator("td[lsfusion-container='PROPERTY(name)']")).containsClass("focused-cell");
        close(form);
    }
}

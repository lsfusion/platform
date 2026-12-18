package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

// window.lsfusion.useSeekOnScroll in React views whose rows scroll in a box of their own (UiReactSeek.js), read a
// page of 50 at a time: the hook reseats the current row on the edge it leaves through, and holds the row it
// sought in place while the window shifts under the box. A current moved from outside - an ACTIVATE here - is not the
// hook's: the row the hook sought before it may still be in the window the move reads, and it must not drag the view
// back off the new current, nor make the hook seek away from it
public class UiReactSeekIT extends UiTest {

    private static final String FOLDER = "UiReactSeek.uiReactSeek";
    private static final String CARDS = "UiReactSeek.uiReactSeekCards";
    private final View cards = view("window.uiReactSeek",
            " const list = data && data.i ? data.i.list : [], cur = list.find(r => r.current),"
            + " seeks = view ? view.seeks : [];"
            + " const sc = document.querySelector('[lsfusion-form=\"" + CARDS + "\"] .ui-react-seek-scroller'),"
            + " ce = sc && sc.querySelector('.ui-react-seek-current');"
            + " const top = el => el && sc ? el.getBoundingClientRect().top - sc.getBoundingClientRect().top : null,"
            + " shown = el => !!el && !!sc && sc.clientHeight > 0 && top(el) >= -1"
            + " && el.getBoundingClientRect().bottom <= sc.getBoundingClientRect().bottom + 1,"
            + " row = n => sc && sc.querySelector('[data-number=\"' + n + '\"]');");

    private static final String STATE = "JSON.stringify({len: list.length, first: list[0] && list[0].number.value,"
            + " last: list.length && list[list.length - 1].number.value, cur: cur && cur.number.value,"
            + " height: sc && sc.clientHeight, scrollTop: sc && sc.scrollTop, scrollMax: sc && sc.scrollHeight - sc.clientHeight,"
            + " curKey: cur && cur.key, curShown: shown(ce), curTop: top(ce),"
            + " offsets: sc ? Array.from(sc.children).filter(shown).map(el => [Number(el.dataset.number), top(el)]) : [],"
            + " seeks: seeks})";

    // ACTIVATE LAST after the hook's own seek: the window read up to the end still holds the row the hook sought, with
    // fewer rows above it - the last row is current and on screen, and nothing is sought away from it
    @Test
    public void anOutsideJumpKeepsItsCurrent() throws Exception {
        Locator form = openCards(500);
        seekFrom400();

        int seeksBefore = ((Number) cards.value("seeks.length")).intValue();
        cards.call("controller.toLast.exec()");
        waitFor("list.length && list[list.length - 1].number.value === 500"); // the current itself may not last
        staysInSight(500, seeksBefore);
        close(form);
    }

    // ACTIVATE of a row on screen after the hook's own seek: the window is read around that row, so it shifts under the
    // box, and the row stays where it was on screen - the shift corrected for once, before the row is shown
    @Test
    public void anOutsideMoveOntoARowOnScreenKeepsItsPlace() throws Exception {
        Locator form = openCards(500);
        seekFrom400();

        int aim = ((Number) cards.value("cur.number.value")).intValue() + 3;
        exec("UiReactSeek.uiReactSeekSetAim", Integer.toString(aim));
        String before = (String) cards.value(STATE);
        assertEquals("the aimed row is on screen before the move: " + before, true, cards.value("shown(row(" + aim + "))"));
        double topBefore = ((Number) cards.value("top(row(" + aim + "))")).doubleValue();
        int firstBefore = ((Number) cards.value("list[0].number.value")).intValue();
        int seeksBefore = ((Number) cards.value("seeks.length")).intValue();

        cards.call("controller.toAim.exec()");
        waitFor("cur && cur.number.value === " + aim);
        assertTrue("the window is read around the aimed row, so it shifts under the box: " + before + " -> " + cards.value(STATE),
                ((Number) cards.value("list[0].number.value")).intValue() != firstBefore);
        keepsPlace(aim, seeksBefore, topBefore);
        close(form);
    }

    // List draws the rows when the action moves the current. The hook must bring it into view even though its
    // caller, a memoized component given only the controller, has no new props.
    @Test
    public void anActionsSeekIsShownWhereListDrawsTheRows() throws Exception {
        page.evaluate("window.uiReactSeekUseList = true");
        Locator form = openCards(500);
        waitFor("cur && shown(ce) && !row(400)");
        page.waitForTimeout(600);
        int renders = ((Number) cards.value("view.listRenders")).intValue();
        cards.call("controller.to400.exec()");
        waitFor("cur && cur.number.value === 400 && ce && ce === row(400)");
        staysInSight(400, 0);
        assertEquals("the component calling the hook did not render as the rows changed: " + cards.value(STATE),
                renders, ((Number) cards.value("view.listRenders")).intValue());
        close(form);
    }

    // Five rows fit in the box, so the scroll position goes back to zero and the current stands third among them.
    // When the filter goes, the current row must keep that place even though the box has only just started to
    // overflow again - the place it had among the five, not the one it had before the filter
    @Test
    public void aFilterLeavingAFewRowsKeepsTheCurrentWhenDropped() throws Exception {
        exec("UiReactSeek.uiReactSeekSetAim", "400");
        Locator form = openCards(500);
        to400();
        putCurrentAt(120);
        cards.call("controller.setFilter.exec()");
        waitFor("list.length === 5 && cur === list[2] && cur.number.value === 400"
                + " && shown(ce) && sc.scrollHeight === sc.clientHeight");
        page.waitForTimeout(600);
        double before = ((Number) cards.value("top(ce)")).doubleValue();

        cards.call("controller.dropFilter.exec()");
        waitFor("list.length > 5 && sc.scrollHeight > sc.clientHeight");
        keepsPlace(400, 0, before);
        close(form);
    }

    // The box has no height when the action runs on the other tab. Its new current must come into view when the
    // tab opens again, without waiting for another move.
    @Test
    public void aCurrentChangedInAHiddenTabIsShownWhenTheTabOpens() throws Exception {
        Locator form = openCards(500);
        // The last window holds 400 off screen. Remember its key while the server still reads the column's values.
        cards.call("controller.toLast.exec()");
        waitFor("cur && cur.number.value === 500 && shown(ce) && row(400) && !shown(row(400))");
        String key400 = (String) cards.value("JSON.stringify(list.find(r => r.number.value === 400).key)");
        page.waitForTimeout(600);
        form.locator("[lsfusion-tab='uiReactSeekDetail']").click();
        waitFor("sc && sc.clientHeight === 0");
        cards.call("controller.to400.exec()");
        waitFor("sc && sc.clientHeight === 0 && cur && cur.key === " + key400);

        form.locator("[lsfusion-tab='uiReactSeekView']").click();
        waitFor("sc && sc.clientHeight === 200 && cur && cur.number.value === 400");
        // The resize notice shows the current as the tab opens. Any measure pending while the tab was hidden
        // runs after the current is shown, in the same frame step.
        assertEquals("the current is shown as the tab opens, not after a measure: " + cards.value(STATE), true,
                cards.value("new Promise(done => requestAnimationFrame(() => requestAnimationFrame(() => done(shown(ce)))))"));
        staysInSight(400, 0);
        close(form);
    }

    // All thirty items fit in one window, so reversing numbers 18 through 28 moves the same rows without mounting
    // any new ones. The item numbered 20, now 26, must stay current at the same height in the box.
    @Test
    public void aReorderKeepsTheCurrentInPlace() throws Exception {
        exec("UiReactSeek.uiReactSeekSetAim", "20");
        Locator form = openCards(30);
        cards.call("controller.toAim.exec()");
        waitFor("list.length === 30 && cur && cur.number.value === 20 && shown(ce)");
        page.waitForTimeout(600);
        Object key = cards.value("cur.key");
        double before = putCurrentAt(120); // bringing it back just to the edge would lose its place

        cards.call("controller.reverse.exec()");
        waitFor("list.length === 30 && cur === list[25] && cur.number.value === 26");
        keepsPlace(26, 0, before);
        assertEquals("the same item is current: " + cards.value(STATE), key, cards.value("cur.key"));
        action(form, "formCancel").click();
        answerDialog("Do you really want to undo changes?", "Yes");
        close(form);
    }

    // Shortening the box cuts off the current row without the user scrolling. The hook must scroll that row back
    // into view without making a row at the new edge current.
    @Test
    public void aShorterBoxKeepsTheCurrentInSight() throws Exception {
        Locator form = openCards(500);
        to400();
        putCurrentAt(120);
        cards.call("sc.style.height = '100px'");
        waitFor("sc && sc.clientHeight === 100");
        staysInSight(400, 0);
        close(form);
    }

    private Locator openCards(int items) throws Exception {
        exec("UiReactSeek.uiReactSeekSeed", Integer.toString(items));
        Locator form = open(FOLDER, CARDS);
        waitFor("list.length > 0 && cur");
        return form;
    }

    private void to400() {
        cards.call("controller.to400.exec()");
        waitFor("cur && cur.number.value === 400 && shown(ce)");
        page.waitForTimeout(600);
    }

    // Leave the row in sight and let the scroll settle before the change under test.
    private double putCurrentAt(int top) {
        cards.call("sc.scrollTop += top(ce) - " + top);
        page.waitForTimeout(600);
        double actual = ((Number) cards.value("top(ce)")).doubleValue();
        assertEquals("the current row's starting position: " + cards.value(STATE), top, actual, 1.0);
        return actual;
    }

    private void staysInSight(int number, int expectedSeeks) {
        page.waitForTimeout(1500); // the settle, any correction and any seek after it
        String after = (String) cards.value(STATE);
        assertEquals("the row stays current: " + after, Integer.toString(number), cards.value("String(cur && cur.number.value)"));
        assertEquals("the current row is on screen inside the box: " + after, true,
                cards.value("shown(ce) && ce === row(" + number + ")"));
        assertEquals("seek count: " + after, expectedSeeks, ((Number) cards.value("seeks.length")).intValue());
    }

    private void keepsPlace(int number, int expectedSeeks, double previousTop) {
        staysInSight(number, expectedSeeks);
        assertEquals("the current row keeps its place inside the box: " + cards.value(STATE),
                previousTop, ((Number) cards.value("top(ce)")).doubleValue(), 1.0);
    }

    // ACTIVATE of 400 - brought into view, as a current moved from outside is -, then the box scrolled until 400 leaves
    // above and 406 is cut by 5px at the top: three quarters of it show, on screen by the hook's share of 60%, so the
    // hook seeks 406, not 407, the first row shown whole. 406 holds its place from then on, and the seek lands
    private void seekFrom400() {
        to400();
        // the scroll and the place it gives 406 read at once, before anything settles; then the hook's seek, answered
        double[] before = new double[1];
        answered(1, () -> before[0] = ((Number) cards.value("(() => { seeks.length = 0;"
                + " sc.scrollTop += top(row(406)) + 5; return top(row(406)); })()")).doubleValue());
        assertEquals("406 is cut by 5px at the top of the box: " + cards.value(STATE), -5.0, before[0], 1.0);
        page.waitForTimeout(600); // the settle after the answer, and any seek it would ask

        String landed = (String) cards.value(STATE);
        assertEquals("the hook sought 406, once: " + landed, "[406]", cards.value("JSON.stringify(seeks)"));
        assertEquals("406 is current: " + landed, 406, ((Number) cards.value("cur.number.value")).intValue());
        assertEquals("406 keeps its place: " + landed, before[0], ((Number) cards.value("top(row(406))")).doubleValue(), 1.0);
    }

    // a failed wait says where the box was scrolled, as well as which rows it had
    private void waitFor(String condition) {
        try {
            cards.waitFor(condition);
        } catch (AssertionError error) {
            throw new AssertionError("never " + condition + ": " + cards.value(STATE), error);
        }
    }
}

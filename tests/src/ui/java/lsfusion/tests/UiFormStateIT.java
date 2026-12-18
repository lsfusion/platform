package lsfusion.tests;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.assertions.LocatorAssertions;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

// the state of a form and of the navigator (UiFormState.lsf, its view in UiFormState.js), as the form's controller's
// state() and the navigator's give it: the same whoever draws the form, and what a call of the form's controller takes
// back as it is - a row by its key, a value as it was read, a filter group by its name and the index of its filter -;
// and the navigator's open forms and its windows
public class UiFormStateIT extends UiTest {

    private static final String FOLDER = "UiFormState.uiFs";

    // the form's controller its action Keep was given, its state read anew each time, and that state's groups
    private final View kept = new View("const form = window.uiFsForm, s = form && form.state(), i = s && s.groups.i, n = s && s.groups.n;",
            "!!form", "the form's state is ", "window.uiFsForm && window.uiFsForm.state()");
    // ... and the navigator's controller its element Keep navigator was given, its state read anew each time
    private final View navigator = new View("const navigator = window.uiFsNavigator, s = navigator && navigator.state();",
            "!!navigator", "the navigator's state is ", "window.uiFsNavigator && window.uiFsNavigator.state()");

    // a form drawn by the platform and the same form with its rows and its tree drawn by a React view have one state:
    // their groups - their columns, rows, cells, current rows, sortings, filters and filter groups -, their tree and
    // their properties of the form level; only the views the platform's table may switch to are the platform's alone,
    // and what the server holds back and where a property is: the platform's design puts notes into a tab not selected
    // and a collapsed container, the React form shows them in neither
    @Test
    public void theStateIsTheSameWhoeverDrawsTheForm() throws Exception {
        String[] items = seed();
        String platform = state("UiFormState.uiFsPlatform", items), react = state("UiFormState.uiFsReact", items);
        assertEquals(platform, react);
        assertTrue(platform, platform.contains("\"rows\":[{\"key\":"));
    }

    // a filter's condition as the form's code writes it, at the index of its caption, whoever draws the filter group -
    // that of a filter EXTEND FILTERGROUP adds too, the code's own spaces kept
    @Test
    public void theStateGivesTheConditionsOfAFilterGroup() throws Exception {
        String[] items = seed();
        for (String name : new String[] {"UiFormState.uiFsPlatform", "UiFormState.uiFsReact"}) {
            Locator form = keep(name, items);
            assertEquals(name, "[\"uiFsQty(i) > 10\"]", kept.value("JSON.stringify(i.filterGroups.big.conditions)"));
            close(form);
        }
        Locator form = keep("UiFormState.uiFsFilters", items);
        assertEquals("[[\"Dated\",\"Undated\",\"Small\"],[\"uiFsMoment(i)\",\"NOT uiFsMoment(i)\",\"uiFsQty(i)  <  10\"]]",
                kept.value("JSON.stringify([i.filterGroups.dated.filters, i.filterGroups.dated.conditions])"));
        close(form);
    }

    // what the state gives a call takes back as it is, whoever draws the form: a row's key - the current row, the row
    // of a change, the node of a tree to open -, a date and time to the millisecond, a property's FILTER by its name, a
    // filter group by its name and the index of a filter, the sortings and the user filters as they are listed, and a
    // tree by the name its groups give; and a filter of the state narrows it to a group and a window of its rows, the
    // current row there all the same. It says the kind of a value a call takes - a date's to its kind -, what a
    // condition can be on, and that nothing waits for an apply
    @Test
    public void aCallTakesBackWhatTheStateGives() throws Exception {
        for (String name : new String[] {"UiFormState.uiFsPlatform", "UiFormState.uiFsReact"}) {
            String[] items = seed();
            Locator form = keep(name, items);

            assertEquals(name, "[\"datetime\",\"zdatetime\",false,false,false,\"t\"]", kept.value("JSON.stringify([i.properties.moment.type,"
                    + " i.properties.zmoment.type, i.filtersManual, i.filtersPending, i.updatePending, n.tree])"));
            assertEquals(name, "[true,null]", kept.value("JSON.stringify([s.current, s.blocked])")); // the form the user is in
            assertEquals(name, true, kept.value("i.filterProperties.some(p => p.property === 'qty' && p.type === 'number' && p.compares.length > 0)"));
            kept.answer("form.changeFilter('i.name', '" + items[0] + "')");
            kept.waitFor("i.filter.name.active === true && i.rows.length === 1");
            kept.answer("form.changeFilter('i.name', null)");
            kept.waitFor("i.filter.name.active === false && i.rows.length === 3");

            kept.answer("form.changeObject('i', i.rows[1].key)");
            kept.waitFor("i.current.key === i.rows[1].key");

            kept.answer("form.changeProperty('i.qty', i.rows[2].key, 30)");
            kept.waitFor("i.rows[2].cells.qty.value === 30");
            kept.answer("form.changeProperty('i.qty', undefined, 21)"); // undefined: the current row
            kept.waitFor("i.current.cells.qty.value === 21");

            assertEquals(name, "2026-11-15T10:30:15.000", kept.value("i.rows[0].cells.moment.value"));
            kept.answer("form.changeProperty('i.moment', i.rows[1].key, i.rows[0].cells.moment.value)");
            kept.waitFor("i.rows[1].cells.moment.value === '2026-11-15T10:30:15.000'");
            kept.answer("form.changeProperty('i.moment', i.rows[2].key, '2026-11-15T10:30:15.250')");
            kept.waitFor("i.rows[2].cells.moment.value === '2026-11-15T10:30:15.250'");

            kept.answer("form.changeFilterGroup('big', i.filterGroups.big.filters.indexOf('Big'))");
            kept.waitFor("i.filterGroups.big.value === 0 && i.rows.length === 2");
            assertEquals(name, "[\"" + items[1] + "\",\"" + items[2] + "\"]", kept.value("JSON.stringify(i.rows.map(row => row.cells.name.value))"));

            assertEquals(name, "i 2 1 " + items[2] + " " + items[1], kept.value("(w => Object.keys(w.groups).join() + ' ' + w.groups.i.rowCount"
                    + " + ' ' + w.groups.i.rows.length + ' ' + w.groups.i.rows[0].cells.name.value + ' ' + w.groups.i.current.cells.name.value)"
                    + "(form.state({groups: ['i'], offset: 1, count: 1}))"));

            kept.answer("form.changeOrders('i', [{property: 'qty', desc: true}])");
            kept.waitFor("JSON.stringify(i.orders) === '[{\"property\":\"qty\",\"desc\":true}]'");
            kept.answer("form.changeFilters('i', [{property: 'qty', compare: '<', value: 25}])");
            kept.waitFor("i.filters.length === 1 && i.rows.length === 1");
            String lists = "JSON.stringify([i.orders, i.filters, i.rows.map(row => row.cells.name.value)])";
            Object before = kept.value(lists);
            assertEquals(name, "[[{\"property\":\"qty\",\"desc\":true}],[{\"property\":\"qty\",\"compare\":\"<\",\"value\":25,\"negation\":false,\"or\":false}],[\"" + items[1] + "\"]]", before);
            kept.answer("Promise.all([form.changeOrders('i', i.orders), form.changeFilters('i', i.filters)])");
            assertEquals(name, before, kept.value(lists)); // given back as they are, they are the same

            kept.answer("form.expand('n', n.rows[0].key)");
            kept.waitFor("n.rows.length === 3");
            assertEquals(name, "[[\"" + items[0] + "\",null,true,true],[\"" + items[1] + "\",true,false,false],[\"" + items[2] + "\",null,false,false]]",
                    kept.value("JSON.stringify(n.rows.map(row => [row.cells.node.value,"
                            + " row.parent && row.parent.group === 'n' && row.parent.key === n.rows[0].key, row.hasChildren, row.expanded]))"));
            action(form, "formApply").click(); // a form with changes would ask before it closes
            close(form);
        }
    }

    // a property or a table a tabbed container has as a tab of its own is a tab as a container is: in `components` by
    // its name in the design, PROPERTY(...) or GRID(...), active while it is selected, selected by activateTab - a name
    // no component has refused -, and where what it is is, the property itself, the table's columns
    @Test
    public void aPropertyOrATableIsATabAsAContainerIs() throws Exception {
        String[] items = seed();
        Locator form = keep("UiFormState.uiFsTabs", items);
        String tabs = "(c => JSON.stringify(['GRID(r)', 'PROPERTY(tabNote)', 'uiFsTabLast'].map(tab => c[tab].active)))(s.components)";
        assertEquals("[true,false,false]", kept.value(tabs));
        assertEquals("[\"PROPERTY(tabNote)\",\"GRID(r)\"]", kept.value("JSON.stringify([s.properties.tabNote.component, s.groups.r.properties.name.component])"));
        assertEquals(false, kept.value("'caption' in s.components['PROPERTY(tabNote)']"));
        assertEquals(false, kept.value("'debugInfo' in s.components['GRID(r)']"));
        kept.answer("form.activateTab('PROPERTY(tabNote)')");
        kept.waitFor("s.components['PROPERTY(tabNote)'].active === true && s.components['GRID(r)'].active === false");
        kept.answer("form.activateTab('GRID(r)')");
        kept.waitFor("s.components['GRID(r)'].active === true");
        assertTrue(kept.refusal("form.activateTab('PROPERTY(nothing)')").contains("unknown tab 'PROPERTY(nothing)'"));
        close(form);
    }

    // a popup container is a container that collapses: in `components`, collapsed while it is closed, opened by
    // expandContainer and closed by collapseContainer as a click on its button does - its ON COLLAPSE run once, the
    // focus inside it as it closes -, and where what is in it is; one whose button is not shown is not opened
    @Test
    public void aPopupOpensAndClosesAsAContainerThatCollapses() throws Exception {
        String[] items = seed();
        Locator form = keep("UiFormState.uiFsTabs", items);
        assertEquals("[true,\"uiFsTabPop\"]", kept.value("JSON.stringify([s.components.uiFsTabPop.collapsed, s.properties.popNote.component])"));
        kept.answer("form.expandContainer('uiFsTabPop')");
        kept.waitFor("s.components.uiFsTabPop.collapsed === false"
                + " && !!document.activeElement && !!document.activeElement.closest('[data-tippy-root]')");
        kept.answer("form.collapseContainer('uiFsTabPop')");
        kept.waitFor("s.components.uiFsTabPop.collapsed === true");
        assertEquals(true, kept.value("s.properties.popCollapses.value === 1"));
        assertEquals("[\"uiFsTabLastPop\",\"uiFsTabLast\"]", kept.value("JSON.stringify([s.properties.moreNote.component, s.components.uiFsTabLastPop.parent])"));
        assertTrue(kept.refusal("form.expandContainer('uiFsTabLastPop')").contains("is not shown"));
        close(form);
    }

    // ... and a popup open in a popup container a call closes closes with it, its button gone - as a click away closes
    // both: it stayed open, with no button, the state saying it open
    @Test
    public void aPopupInAPopupACallClosesClosesWithIt() throws Exception {
        String[] items = seed();
        Locator form = keep("UiFormState.uiFsTabs", items);
        kept.answer("form.expandContainer('uiFsTabPop')");
        kept.waitFor("!!document.activeElement && !!document.activeElement.closest('[data-tippy-root]')");
        kept.answer("form.expandContainer('uiFsTabInner')");
        kept.waitFor("s.components.uiFsTabInner.collapsed === false");
        kept.answer("form.collapseContainer('uiFsTabPop')");
        kept.waitFor("s.components.uiFsTabInner.collapsed === true && document.querySelectorAll('[data-tippy-root]').length === 0");
        close(form);
    }

    // calls in one turn act in turn, as clicks one after another do: a popup the first call opens is open for the next,
    // and one opened and closed again is closed, its collapse sent each time
    @Test
    public void popupCallsInOneTurnActInTurn() throws Exception {
        String[] items = seed();
        Locator form = keep("UiFormState.uiFsTabs", items);
        kept.call("form.expandContainer('uiFsTabPop'); form.expandContainer('uiFsTabInner')");
        kept.waitFor("s.components.uiFsTabPop.collapsed === false && s.components.uiFsTabInner.collapsed === false");
        kept.call("form.collapseContainer('uiFsTabPop'); form.expandContainer('uiFsTabPop'); form.collapseContainer('uiFsTabPop')");
        kept.waitFor("s.components.uiFsTabPop.collapsed === true && s.properties.popCollapses.value === 2");
        close(form);
    }

    // ... and calls made as soon as the answer of one that expands a popup is applied: the popup is open already, opened
    // in the answer over the laid out form, so the popup in it opens too, and no expand of it is sent again
    @Test
    public void popupCallsAsAnAnswerThatExpandsGoesOnActAtOnce() throws Exception {
        String[] items = seed();
        Locator form = keep("UiFormState.uiFsTabs", items);
        trackRequests();
        List<String> sent = requests("SetUserHidden");
        kept.call("form.exec('UiFormState.uiFsOpenPop').then(() => { form.expandContainer('uiFsTabPop'); form.expandContainer('uiFsTabInner'); })");
        kept.waitFor("s.components.uiFsTabPop.collapsed === false && s.components.uiFsTabInner.collapsed === false");
        settled();
        assertEquals(1, sent.size());
        close(form);
    }

    // a popup container with no caption is collapsible as one with a caption is: what it holds is not read while it is
    // closed, only once it is opened - it was read all the while
    @Test
    public void aPopupWithNoCaptionIsNotReadWhileClosed() throws Exception {
        String[] items = seed();
        Locator form = keep("UiFormState.uiFsTabs", items);
        kept.waitFor("s.components.uiFsTabBare.collapsed === true && s.properties.bareNote.pending === true");
        kept.answer("form.expandContainer('uiFsTabBare')");
        kept.waitFor("s.components.uiFsTabBare.collapsed === false && !s.properties.bareNote.pending");
        close(form);
    }

    // the tabs and the containers that collapse, as the form's calls take them: each by its name - not the tabbed
    // container, which no call takes -, as a React view's entry of a component is, and whether a tab is active or a
    // container collapsed - a tab with nothing shown hidden, which activateTab refuses -; and as the calls change them.
    // None a CUSTOM REACT component draws or places, which the calls refuse
    @Test
    public void theStateGivesTheTabsAndTheContainersThatCollapse() throws Exception {
        String[] items = seed();
        Locator form = keep("UiFormState.uiFsPlatform", items);
        assertEquals("[\"Main\",true,false,false,true,false,\"Details\",true,false]", kept.value("(c => JSON.stringify([c.uiFsMain.caption,"
                + " c.uiFsMain.active, 'hidden' in c.uiFsMain, c.uiFsGone.active, c.uiFsGone.hidden, c.uiFsLast.active,"
                + " c.uiFsDetails.caption, c.uiFsDetails.collapsed, 'uiFsPages' in c]))(s.components)"));
        // where the design creates each, as its detailed tooltip shows it: its NEW statement, and no name - its key is
        assertEquals("[\"UiFormState\",\"/ui/UiFormState.lsf\"," + line("NEW uiFsLast") + ",false]", kept.value("(d => JSON.stringify(["
                + "d.declaration.module, d.declaration.path, d.declaration.line, 'canonicalName' in d]))(s.components.uiFsLast.debugInfo)"));
        assertTrue(kept.refusal("form.activateTab('uiFsGone')").contains("is not shown"));
        kept.answer("form.activateTab('uiFsLast')");
        kept.waitFor("s.components.uiFsLast.active === true && s.components.uiFsMain.active === false");
        kept.answer("form.expandContainer('uiFsDetails')"); // collapsed by the design
        kept.waitFor("s.components.uiFsDetails.collapsed === false");
        kept.answer("form.collapseContainer('uiFsDetails')");
        kept.waitFor("s.components.uiFsDetails.collapsed === true");
        close(form);

        form = keep("UiFormState.uiFsReact", items);
        assertEquals(false, kept.value("'uiFsRowsDetails' in s.components"));
        assertTrue(kept.refusal("form.collapseContainer('uiFsRowsDetails')").contains("CUSTOM REACT"));
        close(form);
    }

    // where a property is - the nearest entry of `components` it is in, a column by its grid: the group's box, which
    // collapses -, and each entry where it is, the same way: what hides the property from the user is up from there, as
    // `active` and `collapsed` say, and the server reads what it holds back of it (pending) once that is shown. Its
    // value is the one the client has: none of the note never read, read once its tab is shown; a name the user changed
    // while its grid is not shown, kept, read once the grid is. The manual update holds a change of what the user sees
    // back until the group's update
    @Test
    public void theStateSaysWhereAPropertyIs() throws Exception {
        String[] items = seed();
        exec("UiFormState.uiFsNoteLastSeed", "Last note");
        Locator form = keep("UiFormState.uiFsPlatform", items);
        assertEquals("[\"uiFsGone\",\"uiFsLast\",\"uiFsDetails\",\"BOX(i)\",\"uiFsMain\",\"uiFsLast\",false]", kept.value("(p => JSON.stringify(["
                + "p.noteGone.component, p.noteLast.component, p.noteDetails.component, i.properties.name.component,"
                + " s.components['BOX(i)'].parent, s.components.uiFsDetails.parent, 'parent' in s.components.uiFsLast]))(s.properties)"));
        // in the tab not selected, and collapsed by the design there
        assertEquals(true, kept.value("s.components.uiFsLast.active === false && s.components.uiFsDetails.collapsed === true"));
        assertEquals(true, kept.value("s.properties.noteLast.value == null && s.properties.noteLast.pending === true"));
        kept.answer("form.activateTab('uiFsLast')");
        assertEquals(true, kept.value("s.properties.noteLast.value === 'Last note' && !('pending' in s.properties.noteLast)"));
        // the grid not shown now: its rows keep the values the client has
        assertEquals(true, kept.value("s.components.uiFsMain.active === false && i.rows.length === 3"
                + " && i.rows.every(row => typeof row.cells.name.value === 'string')"));
        kept.answer("form.expandContainer('uiFsDetails')");
        assertEquals(false, kept.value("s.components.uiFsDetails.collapsed"));
        // a name changed while its grid is not shown: held back, the change kept
        String name = items[0] + " x";
        kept.answer("form.changeProperty('i.name', i.rows[0].key, '" + name + "')");
        assertEquals(true, kept.value("i.properties.name.pending === true && i.rows.some(row => row.cells.name.value === '" + name + "')"));
        kept.answer("form.activateTab('uiFsMain')");
        assertEquals(true, kept.value("!('pending' in i.properties.name) && i.rows.some(row => row.cells.name.value === '" + name + "')"));
        // the gone note shown in its tab not selected, and hidden again by its SHOWIF, where it is all along
        kept.answer("form.changeProperty('goneShown', true)");
        assertEquals(true, kept.value("s.components.uiFsGone.active === false && !('hidden' in s.components.uiFsGone)"
                + " && !('hidden' in s.properties.noteGone)"));
        kept.answer("form.changeProperty('goneShown', null)");
        assertEquals(true, kept.value("s.properties.noteGone.hidden === true && s.properties.noteGone.component === 'uiFsGone'"));
        // the manual update holds a change back until the group's update
        kept.answer("form.changeManual('i', true)");
        kept.answer("form.changeProperty('i.qty', i.rows[0].key, 77)");
        assertEquals(true, kept.value("i.manual === true && i.updatePending === true"));
        kept.answer("form.update('i')");
        assertEquals(true, kept.value("i.rows[0].cells.qty.value === 77 && i.updatePending === false"));
        kept.answer("form.changeManual('i', false)");
        action(form, "formApply").click(); // a form with changes would ask before it closes
        close(form);
    }

    // of two containers of one name - a form of two forms (FORMS) has them, the second collapsed here - the calls take
    // the first, and so does the state
    @Test
    public void theStateGivesTheFirstContainerOfAName() throws Exception {
        Locator form = open(FOLDER, "UiFormState.uiFsParts");
        page.evaluate("() => { delete window.uiFsForm; }");
        action(form, "uiFsKeep").click();
        kept.drawn();
        assertEquals(false, kept.value("s.components.uiFsPart.collapsed"));
        // a note in the second of the name is not placed by the first's entry, which is the name's
        assertEquals("[\"uiFsPart\",true]", kept.value("JSON.stringify([s.properties.noteA.component, s.properties.noteB.component !== 'uiFsPart'])"));
        close(form);
    }

    // the navigator's state lists the open forms by the address a call of a form takes - the current one said so - and
    // the navigator's windows with their elements, by the names activate takes
    @Test
    public void theNavigatorsStateListsTheOpenFormsAndItsWindows() throws Exception {
        String[] items = seed();
        open(FOLDER, page.locator("[lsfusion-container='UiFormState.uiFsKeepNavigator']"));
        navigator.drawn();
        Locator form = keep("UiFormState.uiFsPlatform", items);
        assertEquals("[{\"name\":\"UiFormState.uiFsPlatform\",\"label\":\"\",\"window\":\"System.forms\",\"caption\":\"State platform\",\"current\":true}]",
                navigator.value("JSON.stringify(s.forms)"));
        // the form's element at the top of the window its folder's elements are drawn in, by the name activate takes, as
        // a React view of the window is given it ...
        assertEquals("[\"UiFormState.uiFsPlatform\",\"State platform\",false,false,false,[]]",
                navigator.value("(element => JSON.stringify([element.name, element.caption, element.folder, element.hidden, element.selected, element.children]))"
                        + "(Object.values(s.windows).filter(window => window.root.indexOf('UiFormState.uiFsPlatform') >= 0)[0].byName['UiFormState.uiFsPlatform'])"));
        // ... and the folder, selected, in a window of its own
        assertEquals(true, navigator.value("Object.values(s.windows).some(window => { const folder = window.byName['" + FOLDER + "'];"
                + " return folder && folder.folder === true && folder.selected === true && !window.byName['UiFormState.uiFsPlatform']; })"));
        close(form);
    }

    // ... and in the mobile layout, which a narrow page gets, the navigator is a menu of all its elements: no windows,
    // the menu's elements instead, in the same shape - a folder among them, which activate does not take there
    @Test
    public void theNavigatorsStateGivesTheMenuInTheMobileLayout() {
        page.setViewportSize(549, 620);
        page.reload();
        Locator menu = page.locator("#mobileMenuOffcanvas");
        // opened once the client's start is over - its start action, a request (MainFrame: onClientStartedApply) -,
        // which takes as long as the page starts
        assertThat(menu).containsClass("show", new LocatorAssertions.ContainsClassOptions().setTimeout(30_000));
        menu.locator("[lsfusion-container='" + FOLDER + "']").click(); // a folder opens in place
        menu.locator("[lsfusion-container='UiFormState.uiFsKeepNavigator']").click(); // an action is run
        navigator.drawn();
        assertEquals("{}", navigator.value("JSON.stringify(s.windows)"));
        assertEquals("[true,true,false]", navigator.value("JSON.stringify([s.menu.byName['" + FOLDER + "'].folder,"
                + " s.menu.byName['" + FOLDER + "'].children.indexOf('UiFormState.uiFsKeepNavigator') >= 0,"
                + " s.menu.byName['UiFormState.uiFsKeepNavigator'].folder])"));
    }

    // a ZDATETIME is written as its moment in UTC, as the server writes it in integration - the two moments of the hour
    // a clock goes back are two strings -, and a call takes it back as the moment it names, by another offset too, read
    // strictly: a day its month has not, an offset beyond 18 hours is refused, not taken for another moment; the form's
    // zone here is not the browser's (UTC), so a time of either written as the moment would show
    @Test
    public void aZonedDateTimeIsItsMomentInUTC() throws Exception {
        exec("UiFormState.uiFsZone", "Europe/Berlin");
        try {
            page.reload(); // the client takes its time zone as it starts
            page.locator("[lsfusion-container='System.root']").waitFor();
            String[] items = seed();
            Locator form = keep("UiFormState.uiFsPlatform", items);
            for (String[] moment : new String[][] {{"2026-10-25T02:30:00.250+02:00", "2026-10-25T00:30:00.250Z"},
                                                   {"2026-10-25T02:30:00.250+01:00", "2026-10-25T01:30:00.250Z"}}) {
                kept.answer("form.changeProperty('i.zmoment', i.rows[0].key, '" + moment[0] + "')");
                assertEquals(moment[1], kept.value("i.rows[0].cells.zmoment.value"));
                kept.answer("form.changeProperty('i.zmoment', i.rows[1].key, i.rows[0].cells.zmoment.value)"); // taken back as it is
                assertEquals(moment[1], kept.value("i.rows[1].cells.zmoment.value"));
            }
            for (String wrong : new String[] {"2026-02-30T10:00:00.000Z", "2026-10-25T02:30:00.250+18:01"})
                assertTrue(wrong, kept.refusal("form.changeProperty('i.zmoment', i.rows[0].key, '" + wrong + "')").contains("is not a date"));
            action(form, "formApply").click();
            close(form);
        } finally {
            exec("UiFormState.uiFsZoneBack");
        }
    }

    // a form opened, its rows and nodes there, and its controller kept: its action Keep given it
    private Locator keep(String name, String[] items) {
        Locator form = open(FOLDER, name);
        if (name.endsWith("React"))
            assertThat(form.locator(".ui-fs-rows")).hasText("3 rows, 2 nodes");
        else
            assertThat(cell(form, "name", items[2])).isVisible();
        page.evaluate("() => { delete window.uiFsForm; }");
        action(form, "uiFsKeep").click();
        kept.drawn();
        return form;
    }

    // ... and its state as JSON - its properties, its groups but the views a platform's table may switch to and the view
    // filters a React view states of the rows it draws, and its trees, but where each is declared (debugInfo), in a form
    // of its own, and whether the server holds its values back (pending) and where it is (component), which go by its
    // design -, and the form closed again
    private String state(String name, String[] items) {
        Locator form = keep(name, items);
        String state = (String) kept.value("JSON.stringify({properties: s.properties, groups: s.groups, trees: s.trees},"
                + " (field, value) => field === 'listView' || field === 'listViews' || field === 'viewFilters' || field === 'debugInfo'"
                + " || field === 'pending'"
                + " || field === 'component'"
                + " ? undefined : value)");
        close(form);
        return state;
    }

    // the line of the fixture's code with this text, from 1, as a declaration counts it
    private static int line(String text) throws IOException {
        List<String> code = Files.readAllLines(Paths.get("src/main/lsfusion/ui/UiFormState.lsf"));
        for (int i = 0; i < code.size(); i++)
            if (code.get(i).contains(text))
                return i + 1;
        throw new AssertionError("no '" + text + "' in UiFormState.lsf");
    }

    // three items shown from now on, under names no other attempt has - what a failed attempt saved stays in the
    // database for its rerun -: the first of qty 5, the second of qty 20 under the first in the tree, the third of qty 7
    private String[] seed() throws Exception {
        long id = System.nanoTime();
        String[] items = {"A " + id, "B " + id, "C " + id};
        exec("UiFormState.uiFsSeed", items[0], items[1], items[2]);
        return items;
    }
}

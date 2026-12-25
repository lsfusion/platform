package lsfusion.gwt.client;

import com.google.gwt.junit.client.GWTTestCase;
import lsfusion.gwt.client.action.GAction;
import lsfusion.gwt.client.action.GProcessFormChangesAction;
import lsfusion.gwt.client.base.jsni.JsniTestSupport;
import lsfusion.gwt.client.form.design.GContainer;
import lsfusion.gwt.client.form.filter.GRegularFilter;
import lsfusion.gwt.client.form.filter.GRegularFilterGroup;
import lsfusion.gwt.client.form.filter.user.GFilterValueDTO;
import lsfusion.gwt.client.form.filter.user.GPropertyFilterDTO;
import lsfusion.gwt.client.form.object.GGroupObject;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.table.grid.GGrid;
import lsfusion.gwt.client.form.property.GOrderReader;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.GPropertyReaderDTO;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.view.Column;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;

// What the client takes of the user orders and filters the server reports for a group: the orders in their priority
// order, by the property and its column key, true - ascending - no orders too, as an empty list -; the filters as they
// are. And the filter it reports selected in a filter group, none too. And a component the changes name by its id,
// wherever the design has it - in a grid's record too
public class GFormChangesTest extends GWTTestCase {
    @Override public String getModuleName() { return "lsfusion.gwt.main"; }

    @Override protected void gwtSetUp() { JsniTestSupport.installMapDelete(); }

    private GForm form;
    private GGroupObject group;
    private GPropertyDraw name, price;

    private void setUpForm() {
        form = new GForm();
        group = new GGroupObject();
        group.ID = 10; group.nativeSID = "g10"; group.sID = "items";
        form.groupObjects.add(group);
        name = property(20, "name");
        price = property(21, "price");
    }

    private GPropertyDraw property(int id, String sID) {
        GPropertyDraw property = new GPropertyDraw();
        property.ID = id; property.nativeSID = "p" + id; property.sID = sID;
        property.groupObject = group;
        form.propertyDraws.add(property);
        return property;
    }

    // a form's first actions: its first changes, as the server opens a form with them (RemoteForm.initClientData)
    public static GAction[] firstActions(GFormChangesDTO changes) {
        return new GAction[] {new GProcessFormChangesAction(changes)};
    }

    // the changes of a request that changed nothing
    @SuppressWarnings("unchecked")
    public static GFormChangesDTO noChanges() {
        GFormChangesDTO dto = new GFormChangesDTO();
        dto.objectsGroupIds = new int[0]; dto.objects = new GGroupObjectValue[0];
        dto.gridObjectsGroupIds = new int[0]; dto.gridObjects = new ArrayList[0];
        dto.parentObjectsGroupIds = new int[0]; dto.parentObjects = new ArrayList[0];
        dto.expandablesGroupIds = new int[0]; dto.expandableKeys = new GGroupObjectValue[0][]; dto.expandableValues = new Integer[0][];
        dto.properties = new GPropertyReaderDTO[0]; dto.propertiesValueKeys = new GGroupObjectValue[0][]; dto.propertiesValueValues = new Serializable[0][];
        dto.dropPropertiesIds = new int[0];
        dto.updateStateObjectsGroupIds = new int[0]; dto.updateStateObjectsGroupValues = new boolean[0];
        dto.activateTabsIds = new int[0]; dto.activatePropsIds = new int[0];
        dto.collapseContainerIds = new int[0]; dto.expandContainerIds = new int[0];
        dto.userOrdersGroupIds = new int[0]; dto.userOrdersPropertyIds = new int[0][]; dto.userOrdersColumnKeys = new GGroupObjectValue[0][]; dto.userOrdersAscending = new boolean[0][];
        dto.userFiltersGroupIds = new int[0]; dto.userFilters = new GPropertyFilterDTO[0][];
        dto.regularFilterGroupIds = new int[0]; dto.regularFilterIds = new int[0];
        return dto;
    }

    // two columns of one property - a property in columns - are two orders
    public void testOrdersKeepTheirPriorityAndColumns() {
        setUpForm();
        GGroupObjectValue first = new GGroupObjectValue(30, 1), second = new GGroupObjectValue(30, 2);
        GFormChangesDTO dto = noChanges();
        dto.userOrdersGroupIds = new int[] {10};
        dto.userOrdersPropertyIds = new int[][] {{21, 20, 21}};
        dto.userOrdersColumnKeys = new GGroupObjectValue[][] {{second, GGroupObjectValue.EMPTY, first}};
        dto.userOrdersAscending = new boolean[][] {{false, true, true}};

        LinkedHashMap<Column, Boolean> orders = GFormChanges.remap(form, dto).userOrders.get(group);
        assertEquals(Arrays.asList(new Column(price, second), new Column(name, GGroupObjectValue.EMPTY), new Column(price, first)),
                new ArrayList<>(orders.keySet()));
        assertEquals(Arrays.asList(false, true, true), new ArrayList<>(orders.values()));
    }

    public void testNoOrdersAreReportedAsAnEmptyList() {
        setUpForm();
        GFormChangesDTO dto = noChanges();
        dto.userOrdersGroupIds = new int[] {10};
        dto.userOrdersPropertyIds = new int[][] {{}};
        dto.userOrdersColumnKeys = new GGroupObjectValue[][] {{}};
        dto.userOrdersAscending = new boolean[][] {{}};

        GFormChanges changes = GFormChanges.remap(form, dto);
        assertTrue(changes.userOrders.containsKey(group));
        assertTrue(changes.userOrders.get(group).isEmpty());
    }

    public void testFiltersAreTakenAsTheyAre() {
        setUpForm();
        GPropertyFilterDTO filter = new GPropertyFilterDTO();
        filter.propertyID = 21; filter.columnKey = GGroupObjectValue.EMPTY; filter.filterValue = new GFilterValueDTO(2);
        filter.compareByte = 1; filter.negation = false; filter.junction = true;
        GFormChangesDTO dto = noChanges();
        dto.userFiltersGroupIds = new int[] {10};
        dto.userFilters = new GPropertyFilterDTO[][] {{filter}};

        assertEquals(Collections.singletonList(filter), GFormChanges.remap(form, dto).userFilters.get(group));
    }

    public void testTheSelectedFilterOfAFilterGroupNoneToo() {
        setUpForm();
        GRegularFilterGroup filterGroup = new GRegularFilterGroup();
        filterGroup.ID = 40; filterGroup.name = "stock";
        GRegularFilter first = new GRegularFilter(), second = new GRegularFilter();
        first.ID = 41; second.ID = 42;
        filterGroup.filters.addAll(Arrays.asList(first, second));
        GRegularFilterGroup otherGroup = new GRegularFilterGroup();
        otherGroup.ID = 43; otherGroup.name = "other";
        form.regularFilterGroups.addAll(Arrays.asList(filterGroup, otherGroup));
        GFormChangesDTO dto = noChanges();
        dto.regularFilterGroupIds = new int[] {40, 43};
        dto.regularFilterIds = new int[] {42, -1};

        GFormChanges changes = GFormChanges.remap(form, dto);
        assertSame(second, changes.regularFilters.get(filterGroup));
        assertTrue(changes.regularFilters.containsKey(otherGroup));
        assertNull(changes.regularFilters.get(otherGroup));
    }

    public void testAGroupNotReportedHasNoEntry() {
        setUpForm();
        GFormChanges changes = GFormChanges.remap(form, noChanges());
        assertFalse(changes.userOrders.containsKey(group));
        assertFalse(changes.userFilters.containsKey(group));
    }

    // what a grid's record holds - what a design puts into GRID(g): a container with no container of its own, inside its
    // grid - is found by the id the server names it by, as what any container holds is: a container's caption, a tab
    // to activate, a container to collapse
    public void testWhatAGridsRecordHoldsIsFoundById() {
        setUpForm();
        GContainer main = new GContainer();
        main.ID = 1; main.main = true;
        form.mainContainer = main;
        GGrid grid = new GGrid();
        grid.ID = 2; grid.container = main;
        main.children.add(grid);
        GContainer record = new GContainer();
        record.ID = 3; record.recordContainer = grid;
        grid.record = record;
        GContainer card = container(4, record), pages = container(5, record), page = container(6, pages);
        GFormChangesDTO dto = noChanges();
        dto.properties = new GPropertyReaderDTO[] {new GPropertyReaderDTO(4, GFormChanges.GPropertyReadType.CONTAINER_CAPTION, 0)};
        dto.propertiesValueKeys = new GGroupObjectValue[][] {{}};
        dto.propertiesValueValues = new Serializable[][] {{}};
        dto.activateTabsIds = new int[] {6};
        dto.collapseContainerIds = new int[] {4};

        GFormChanges changes = GFormChanges.remap(form, dto);
        assertTrue(changes.properties.containsKey(card.captionReader));
        assertEquals(Collections.singletonList(page), changes.activateTabs);
        assertEquals(Collections.singletonList(card), changes.collapseContainers);
    }

    // ... and by its name in the design, as the form's calls take a tab or a container (GComponent.findComponentBySID):
    // a grid's record walked too, the grid itself found by its name
    public void testWhatAGridsRecordHoldsIsFoundByName() {
        GContainer main = new GContainer();
        main.ID = 1; main.main = true; main.sID = "main";
        GGrid grid = new GGrid();
        grid.ID = 2; grid.container = main; grid.sID = "GRID(g)";
        main.children.add(grid);
        GContainer record = new GContainer();
        record.ID = 3; record.recordContainer = grid;
        grid.record = record;
        GContainer pages = container(4, record), page = container(5, pages);
        page.sID = "page";
        assertSame(page, main.findComponentBySID("page"));
        assertSame(page, main.findContainerBySID("page"));
        assertSame(grid, main.findComponentBySID("GRID(g)"));
        assertNull(main.findContainerBySID("GRID(g)"));
    }

    // the values of the orders of one property - two of its PIVOT LAST and one of its PIVOT ORDER - are three readers'
    public void testTheValuesOfTheOrdersOfAPropertyAreKeptApart() {
        setUpForm();
        price.lastReaders = new ArrayList<>(Arrays.asList(new GOrderReader(21, "LAST", 0, 10, null), new GOrderReader(21, "LAST", 1, 10, null)));
        price.pivotOrderReaders = new ArrayList<>(Arrays.asList(new GOrderReader(21, "ORDER", 0, 10, null)));
        GFormChangesDTO dto = noChanges();
        dto.properties = new GPropertyReaderDTO[] {new GPropertyReaderDTO(21, GFormChanges.GPropertyReadType.LAST, 0),
                                                   new GPropertyReaderDTO(21, GFormChanges.GPropertyReadType.LAST, 1),
                                                   new GPropertyReaderDTO(21, GFormChanges.GPropertyReadType.PIVOT_ORDER, 0)};
        dto.propertiesValueKeys = new GGroupObjectValue[][] {{GGroupObjectValue.EMPTY}, {}, {GGroupObjectValue.EMPTY}};
        dto.propertiesValueValues = new Serializable[][] {{"first"}, {}, {"order"}};

        GFormChanges changes = GFormChanges.remap(form, dto);
        assertEquals("first", PValue.getStringValue(changes.properties.get(price.lastReaders.get(0)).get(GGroupObjectValue.EMPTY)));
        assertEquals(0, changes.properties.get(price.lastReaders.get(1)).size());
        assertEquals("order", PValue.getStringValue(changes.properties.get(price.pivotOrderReaders.get(0)).get(GGroupObjectValue.EMPTY)));
    }

    private static GContainer container(int id, GContainer parent) {
        GContainer container = new GContainer();
        container.ID = id; container.container = parent;
        parent.children.add(container);
        return container;
    }
}

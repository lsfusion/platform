package lsfusion.gwt.client;

import lsfusion.gwt.client.action.GAction;
import lsfusion.gwt.client.base.GwtSharedUtils;
import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.form.design.*;
import lsfusion.gwt.client.form.filter.GRegularFilterGroup;
import lsfusion.gwt.client.form.object.GGroupObject;
import lsfusion.gwt.client.form.object.GFormObjects;
import lsfusion.gwt.client.form.object.table.tree.GTreeGroup;
import lsfusion.gwt.client.form.object.GObject;
import lsfusion.gwt.client.form.object.table.grid.user.design.GFormUserPreferences;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.GPropertyDrawOrPivotColumn;
import lsfusion.gwt.client.form.property.async.GAsyncEventExec;
import lsfusion.gwt.client.view.MainFrame;

import java.io.Serializable;
import java.util.*;

import static lsfusion.gwt.client.base.GwtClientUtils.createTooltipHorizontalSeparator;

public class GForm implements Serializable, GFormObjects {
    public String sessionID;

    public String sID;
    
    public String canonicalName;

    public String creationPath;
    public String path;

    public LinkedHashMap<GFormEvent, GAsyncEventExec> asyncExecMap = new LinkedHashMap<>();

    public GContainer mainContainer;
    public ArrayList<GGroupObject> groupObjects = new ArrayList<>();

    public ArrayList<GPropertyDraw> propertyDraws = new ArrayList<>();
    public ArrayList<GRegularFilterGroup> regularFilterGroups = new ArrayList<>();

    public ArrayList<ArrayList<GPropertyDrawOrPivotColumn>> pivotColumns = new ArrayList<>();
    public ArrayList<ArrayList<GPropertyDrawOrPivotColumn>> pivotRows = new ArrayList<>();
    public ArrayList<GPropertyDraw> pivotMeasures = new ArrayList<>();

    // caches for faster form changes transformation
    private final transient NativeHashMap<Integer, GPropertyDraw> idProps = new NativeHashMap<>();
    private final transient NativeHashMap<Integer, GObject> idObjects = new NativeHashMap<>();
    private final transient NativeHashMap<Integer, GGroupObject> idGroupObjects = new NativeHashMap<>();
    private final transient NativeHashMap<Integer, GContainer> idContainers = new NativeHashMap<>();
    private final transient NativeHashMap<Integer, GComponent> idComponents = new NativeHashMap<>();

    public GAction[] firstActions;
    public GFormUserPreferences userPreferences;
    public HashSet<GGroupObject> inputGroupObjects;

    public GRegularFilterGroup getRegularFilterGroup(int id) {
        for (GRegularFilterGroup filterGroup : regularFilterGroups) {
            if (filterGroup.ID == id) {
                return filterGroup;
            }
        }
        return null;
    }

    // a filter group, by its name in the form - FILTERGROUP fg's fg -, as the form's controller names one
    public GRegularFilterGroup getRegularFilterGroup(String name) {
        for (GRegularFilterGroup filterGroup : regularFilterGroups)
            if (name.equals(filterGroup.name))
                return filterGroup;
        return null;
    }

    public GGroupObject getGroupObject(int id) {
        GGroupObject cache = idGroupObjects.get(id);
        if(cache != null)
            return cache;

        for (GGroupObject groupObject : groupObjects) {
            if (groupObject.ID == id) {
                idGroupObjects.put(id, groupObject);
                return groupObject;
            }
        }
        return null;
    }

    public GGroupObject getGroupObject(String sID) {
        for (GGroupObject groupObject : groupObjects) {
            if (groupObject.getSID().equals(sID)) {
                return groupObject;
            }
        }
        return null;
    }

    // a tree, by its name in the form - TREE t's t -, as the form's controller names one: the tree its groups are in
    public GTreeGroup getTreeGroup(String name) {
        for (GGroupObject groupObject : groupObjects)
            if (groupObject.isInTree() && name.equals(groupObject.parent.name))
                return groupObject.parent;
        return null;
    }

    @Override
    public GObject getObject(int id) {
        GObject cache = idObjects.get(id);
        if(cache != null)
            return cache;

        for (GGroupObject groupObject : groupObjects) {
            for (GObject object : groupObject.objects) {
                if (object.ID == id) {
                    idObjects.put(id, object);
                    return object;
                }
            }
        }
        return null;
    }

    public GPropertyDraw getProperty(int id) {
        GPropertyDraw cache = idProps.get(id);
        if(cache != null)
            return cache;

        for (GPropertyDraw property : propertyDraws) {
            if (property.ID == id) {
                idProps.put(id, property);
                return property;
            }
        }
        return null;
    }

    public GPropertyDraw getProperty(String propertyFormName) {
        for (GPropertyDraw property : propertyDraws) {
            if (property.propertyFormName.equals(propertyFormName)) {
                return property;
            }
        }
        return null;
    }

    // integration-addressed lookup (the client mirror of server FormInstance.getPropertyDrawIntegration): integration
    // SIDs are NOT form-unique (name(a) and name(b) both expose "name"), so a draw is identified by (group, integrationSID).
    // group == null => a form-level (no-group) property. Shared by the integration/Core/REACT/custom controllers.
    public GPropertyDraw getPropertyDraw(GGroupObject group, String integrationSID) {
        for (GPropertyDraw property : propertyDraws)
            if (property.groupObject == group && integrationSID.equals(property.integrationSID))
                return property;
        return null;
    }
    // how many properties of one object group answer to one integration name. An integration name is not unique, and
    // the difference between "one" and "several" is what tells a name that can be addressed from one nothing singles
    // out.
    public int countPropertyDraws(GGroupObject group, String integrationSID) {
        int count = 0;
        for (GPropertyDraw property : propertyDraws)
            if (property.groupObject == group && integrationSID.equals(property.integrationSID))
                count++;
        return count;
    }

    // a property the form's controller names - by its name in its group, as readFormProperty reads one: it has one,
    // with no dot, which the name is split at, and is the one property of that name in its group
    public boolean isNamed(GPropertyDraw property) {
        String name = property.integrationSID;
        return name != null && !name.isEmpty() && !name.contains(".") && countPropertyDraws(property.groupObject, name) == 1;
    }

    // the properties a group draws that a name it does not draw may mean: each the form's controller names (isNamed) by
    // the whole name or by a word of it - a part between the dots, brackets, commas and spaces of a name of the logic -,
    // ignoring case: `EDIT` for `edit`, `amount` for `amount(i)` or `Invoicing.amount[Invoice]`. In the form's order:
    // what a call that names the property so is told the group draws
    public List<GPropertyDraw> getDrawnLike(GGroupObject group, String name) {
        List<String> words = Arrays.asList(name.toLowerCase().split("[\\s.,()\\[\\]]+"));
        List<GPropertyDraw> drawn = new ArrayList<>();
        for (GPropertyDraw property : propertyDraws)
            if (property.groupObject == group && property.integrationSID != null && (name.equalsIgnoreCase(property.integrationSID)
                    || words.contains(property.integrationSID.toLowerCase())) && isNamed(property))
                drawn.add(property);
        return drawn;
    }

    // the single object group a BARE integration name is drawn on, or null when it is drawn on several, on none, or at
    // the form level: what a classic call naming a property without its group is told to name it with
    public GGroupObject getSingleDrawnGroup(String integrationSID) {
        GGroupObject found = null;
        for (GPropertyDraw property : propertyDraws)
            if (integrationSID.equals(property.integrationSID) && property.groupObject != null) {
                if (found != null && found != property.groupObject)
                    return null;
                found = property.groupObject;
            }
        return found;
    }

    public GContainer findContainerByID(int id) {
        GContainer cache = idContainers.get(id);
        if(cache != null)
            return cache;

        GContainer result = mainContainer.findContainerByID(id);
        idContainers.put(id, result);
        return result;
    }

    public GComponent findComponentByID(int id) {
        GComponent cache = idComponents.get(id);
        if(cache != null)
            return cache;

        GComponent result = mainContainer.findComponentByID(id);
        idComponents.put(id, result);
        return result;
    }

    public ArrayList<ArrayList<GPropertyDrawOrPivotColumn>> getPivotColumns(GGroupObject group) {
        return getPivotProperties(group, pivotColumns);
    }

    public ArrayList<ArrayList<GPropertyDrawOrPivotColumn>> getPivotRows(GGroupObject group) {
        return getPivotProperties(group, pivotRows);
    }

    // copy of GroupObjectEntity method
    public ArrayList<ArrayList<GPropertyDrawOrPivotColumn>> getPivotProperties(GGroupObject group, ArrayList<ArrayList<GPropertyDrawOrPivotColumn>> properties) {
        ArrayList<ArrayList<GPropertyDrawOrPivotColumn>> result = new ArrayList<>();
        for (ArrayList<GPropertyDrawOrPivotColumn> propertyEntry : properties) {
            ArrayList<GPropertyDrawOrPivotColumn> resultEntry = new ArrayList<>();
            for(GPropertyDrawOrPivotColumn property : propertyEntry) {
                if (property.equalsGroupObject(group)) {
                    resultEntry.add(property);
                }
            }
            result.add(resultEntry);
        }
        return result;
    }

    public ArrayList<GPropertyDraw> getPivotMeasures(GGroupObject group) {
        ArrayList<GPropertyDraw> result = new ArrayList<>();
        for (GPropertyDraw property : pivotMeasures) {
            if (property.equalsGroupObject(group)) {
                result.add(property);
            }
        }
        return result;
    }

    public String getCreationPath() {
        return creationPath;
    }

    public String getPath() {
        return path;
    }

    public String getTooltip() {
        String caption = mainContainer.caption;
        return MainFrame.showDetailedInfo ?
                GwtSharedUtils.stringFormat("<html><body>" +
                        "<b>%s</b><br/>" +
                        createTooltipHorizontalSeparator() +
                        "<b>sID:</b> %s<br/>" +
                        "<b>" + ClientMessages.Instance.get().tooltipPath() + ":</b> %s<a class='lsf-tooltip-path'></a> &ensp; <a class='lsf-tooltip-help'></a>" +
                        "</body></html>", caption, canonicalName, creationPath) :
                GwtSharedUtils.stringFormat("<html><body><b>%s</b></body></html>", caption);
    }
}

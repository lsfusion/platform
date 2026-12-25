package lsfusion.client.form;

import lsfusion.base.BaseUtils;
import lsfusion.client.form.design.ClientComponent;
import lsfusion.client.form.design.ClientContainer;
import lsfusion.client.form.filter.ClientRegularFilter;
import lsfusion.client.form.filter.ClientRegularFilterGroup;
import lsfusion.client.form.filter.user.ClientFilter;
import lsfusion.client.form.filter.user.ClientPropertyFilter;
import lsfusion.client.form.object.ClientGroupObject;
import lsfusion.client.form.object.ClientGroupObjectValue;
import lsfusion.client.form.object.table.grid.ClientGridProperty;
import lsfusion.client.form.object.table.tree.ClientTreeGroup;
import lsfusion.client.form.property.ClientPropertyDraw;
import lsfusion.client.form.property.ClientPropertyReader;
import lsfusion.client.form.view.Column;
import lsfusion.interop.form.property.Compare;
import lsfusion.interop.form.property.PropertyReadType;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.*;

public class ClientFormChanges {

    public final Map<ClientGroupObject, ClientGroupObjectValue> objects;

    // assertion что ObjectInstance из того же GroupObjectInstance
    public final Map<ClientGroupObject, List<ClientGroupObjectValue>> gridObjects;

    // assertion для ключа GroupObjectInstance что в значении ObjectInstance из верхних GroupObjectInstance TreeGroupInstance'а этого ключа,
    // так же может быть ObjectInstance из этого ключа если GroupObject - отображается рекурсивно (тогда надо цеплять к этому GroupObjectValue, иначе к верхнему)
    public Map<ClientGroupObject, List<ClientGroupObjectValue>> parentObjects;

    public final Map<ClientGroupObject, Map<ClientGroupObjectValue, Integer>> expandables;

    public final Map<ClientPropertyReader, Map<ClientGroupObjectValue, Object>> properties; // keys of the values in that map are "grid" objects (for panelProperties there are no "grid" objects) + "group-columns" objects 
    public final Set<ClientPropertyDraw> updateProperties; // needed for async changes, that check means that property was not changed, so async change should be dropped (old value need to be set)

    public final Set<ClientPropertyDraw> dropProperties;

    public final Map<ClientGroupObject, Boolean> updateStateObjects;

    public final List<ClientComponent> activateTabs;
    public final List<ClientPropertyDraw> activateProps;
    
    public final List<ClientContainer> collapseContainers;
    public final List<ClientContainer> expandContainers;

    // the user orders / filters of the groups they were set for: the orders by their columns in priority order, true -
    // ascending; the filters as the filter panel holds them
    public final Map<ClientGroupObject, LinkedHashMap<Column, Boolean>> userOrders;
    public final Map<ClientGroupObject, List<ClientPropertyFilter>> userFilters;

    // the filter selected in the filter groups it was set for, null for none
    public final Map<ClientRegularFilterGroup, ClientRegularFilter> regularFilters;

    public final boolean needConfirm;

    public final int size;

    public ClientFormChanges(byte[] formChanges, ClientForm clientForm) throws IOException {
        DataInputStream inStream = new DataInputStream(new ByteArrayInputStream(formChanges));

        objects = new HashMap<>();
        int count = inStream.readInt();
        for (int i = 0; i < count; i++) {
            ClientGroupObject clientGroupObject = clientForm.getGroupObject(inStream.readInt());
            objects.put(clientGroupObject, new ClientGroupObjectValue(inStream, clientForm));
        }

        gridObjects = readGridObjectsMap(inStream, clientForm);
        parentObjects = readGridObjectsMap(inStream, clientForm);

        expandables = new HashMap<>();
        count = inStream.readInt();
        for (int i = 0; i < count; ++i) {
            ClientGroupObject groupObject = clientForm.getGroupObject(inStream.readInt());
            Map<ClientGroupObjectValue, Integer> groupExpandables = new HashMap<>();
            int cnt = inStream.readInt();
            for (int j = 0; j < cnt; ++j) {
                ClientGroupObjectValue key = new ClientGroupObjectValue(inStream, clientForm);
                int expandable = inStream.readInt();
                groupExpandables.put(key, expandable);
            }

            expandables.put(groupObject, groupExpandables);
        }

        properties = new HashMap<>();
        count = inStream.readInt();
        for (int i = 0; i < count; i++) {

            ClientPropertyReader clientPropertyRead = deserializePropertyReader(clientForm, inStream);

            Map<ClientGroupObjectValue, Object> propertyValues = new HashMap<>();
            int mapCount = inStream.readInt();
            for (int j = 0; j < mapCount; j++) {
                propertyValues.put(new ClientGroupObjectValue(inStream, clientForm), BaseUtils.deserializeObject(inStream));
            }

            properties.put(clientPropertyRead, propertyValues);
        }

        updateProperties = new HashSet<>();

        //DropProperties
        dropProperties = new HashSet<>();
        count = inStream.readInt();
        for (int i = 0; i < count; i++) {
            dropProperties.add(clientForm.getProperty(inStream.readInt()));
        }

        //DropProperties
        updateStateObjects = new HashMap<>();
        count = inStream.readInt();
        for (int i = 0; i < count; i++) {
            updateStateObjects.put(clientForm.getGroupObject(inStream.readInt()), inStream.readBoolean());
        }

        //ActivateTabs: any component of a tabbed container - a property or a table put into it directly too
        activateTabs = new ArrayList<>();
        count = inStream.readInt();
        for (int i = 0; i < count; i++) {
            activateTabs.add(clientForm.findComponentByID(inStream.readInt()));
        }

        //ActivateProps
        activateProps = new ArrayList<>();
        count = inStream.readInt();
        for (int i = 0; i < count; i++) {
            activateProps.add(clientForm.getProperty(inStream.readInt()));
        }

        //CollapseContainers
        collapseContainers = new ArrayList<>();
        count = inStream.readInt();
        for (int i = 0; i < count; i++) {
            collapseContainers.add(clientForm.findContainerByID(inStream.readInt()));
        }

        //ExpandContainers
        expandContainers = new ArrayList<>();
        count = inStream.readInt();
        for (int i = 0; i < count; i++) {
            expandContainers.add(clientForm.findContainerByID(inStream.readInt()));
        }

        userOrders = new HashMap<>();
        count = inStream.readInt();
        for (int i = 0; i < count; i++) {
            ClientGroupObject groupObject = clientForm.getGroupObject(inStream.readInt());
            LinkedHashMap<Column, Boolean> groupOrders = new LinkedHashMap<>();
            int ordersCount = inStream.readInt();
            for (int j = 0; j < ordersCount; j++) {
                ClientPropertyDraw property = clientForm.getProperty(inStream.readInt());
                groupOrders.put(new Column(property, new ClientGroupObjectValue(inStream, clientForm)), inStream.readBoolean());
            }
            userOrders.put(groupObject, groupOrders);
        }

        userFilters = new HashMap<>();
        count = inStream.readInt();
        for (int i = 0; i < count; i++) {
            ClientGroupObject groupObject = clientForm.getGroupObject(inStream.readInt());
            List<ClientPropertyFilter> groupFilters = new ArrayList<>();
            int filtersCount = inStream.readInt();
            for (int j = 0; j < filtersCount; j++) {
                ClientPropertyDraw property = clientForm.getProperty(inStream.readInt());
                ClientGroupObjectValue columnKey = new ClientGroupObjectValue(inStream, clientForm);
                boolean negation = inStream.readBoolean();
                Compare compare = Compare.deserialize(inStream);
                Object value = BaseUtils.deserializeObject(inStream);
                groupFilters.add(new ClientPropertyFilter(new ClientFilter(property), groupObject, columnKey, value, negation, compare, inStream.readBoolean()));
            }
            userFilters.put(groupObject, groupFilters);
        }

        regularFilters = new HashMap<>();
        count = inStream.readInt();
        for (int i = 0; i < count; i++) {
            ClientRegularFilterGroup filterGroup = clientForm.getRegularFilterGroup(inStream.readInt());
            regularFilters.put(filterGroup, clientForm.getRegularFilter(inStream.readInt()));
        }

        needConfirm = inStream.readBoolean();
        size = formChanges.length;
    }

    private ClientPropertyReader deserializePropertyReader(ClientForm clientForm, DataInputStream inStream) throws IOException {
        switch (inStream.readByte()) {
            case PropertyReadType.DRAW:
                return clientForm.getProperty(inStream.readInt());
            case PropertyReadType.PENDING:
                return clientForm.getProperty(inStream.readInt()).pendingReader;
            case PropertyReadType.CAPTION:
                return clientForm.getProperty(inStream.readInt()).captionReader;
            case PropertyReadType.SHOWIF:
                return clientForm.getProperty(inStream.readInt()).showIfReader;
            case PropertyReadType.FOOTER:
                return clientForm.getProperty(inStream.readInt()).footerReader;
            case PropertyReadType.CELL_GRIDELEMENTCLASS:
                return clientForm.getProperty(inStream.readInt()).gridElementClassReader;
            case PropertyReadType.CELL_VALUEELEMENTCLASS:
                return clientForm.getProperty(inStream.readInt()).valueElementClassReader;
            case PropertyReadType.CAPTIONELEMENTCLASS:
                return clientForm.getProperty(inStream.readInt()).captionElementClassReader;
            case PropertyReadType.FOOTERELEMENTCLASS:
                return clientForm.getProperty(inStream.readInt()).footerElementClassReader;
            case PropertyReadType.CELL_FONT:
                return clientForm.getProperty(inStream.readInt()).fontReader;
            case PropertyReadType.CELL_BACKGROUND:
                return clientForm.getProperty(inStream.readInt()).backgroundReader;
            case PropertyReadType.CELL_FOREGROUND:
                return clientForm.getProperty(inStream.readInt()).foregroundReader;
            case PropertyReadType.READONLY:
                return clientForm.getProperty(inStream.readInt()).readOnlyReader;
            case PropertyReadType.ROW_BACKGROUND:
                return clientForm.getGroupObject(inStream.readInt()).rowBackgroundReader;
            case PropertyReadType.ROW_FOREGROUND:
                return clientForm.getGroupObject(inStream.readInt()).rowForegroundReader;
            case PropertyReadType.ROW_SELECT:
                return clientForm.getGroupObject(inStream.readInt()).rowSelectReader;
            case PropertyReadType.LAST:
                return clientForm.getProperty(inStream.readInt()).lastReaders.get(inStream.readInt());
            case PropertyReadType.PIVOT_ORDER:
                return clientForm.getProperty(inStream.readInt()).pivotOrderReaders.get(inStream.readInt());
            case PropertyReadType.CONTAINER_CAPTION:
                return clientForm.findContainerByID(inStream.readInt()).captionReader;
            case PropertyReadType.CONTAINER_IMAGE:
                return clientForm.findContainerByID(inStream.readInt()).imageReader;
            case PropertyReadType.CONTAINER_CAPTIONCLASS:
                return clientForm.findContainerByID(inStream.readInt()).captionClassReader;
            case PropertyReadType.CONTAINER_VALUECLASS:
                return clientForm.findContainerByID(inStream.readInt()).valueClassReader;
            case PropertyReadType.IMAGE:
                return clientForm.getProperty(inStream.readInt()).imageReader;
            case PropertyReadType.CUSTOM:
                return clientForm.findContainerByID(inStream.readInt()).customPropertyDesignReader;
            case PropertyReadType.COMPONENT_SHOWIF:
                return clientForm.findComponentByID(inStream.readInt()).showIfReader;
            case PropertyReadType.COMPONENT_ELEMENTCLASS:
                return clientForm.findComponentByID(inStream.readInt()).elementClassReader;
            case PropertyReadType.GRID_VALUECLASS:
                return ((ClientGridProperty)clientForm.findComponentByID(inStream.readInt())).valueElementClassReader;
            case PropertyReadType.CUSTOM_OPTIONS:
                return clientForm.getGroupObject(inStream.readInt()).customOptionsReader;
            case PropertyReadType.COMMENT:
                return clientForm.getProperty(inStream.readInt()).commentReader;
            case PropertyReadType.COMMENTELEMENTCLASS:
                return clientForm.getProperty(inStream.readInt()).commentElementClassReader;
            case PropertyReadType.PLACEHOLDER:
                return clientForm.getProperty(inStream.readInt()).placeholderReader;
            case PropertyReadType.TOOLTIP:
                return clientForm.getProperty(inStream.readInt()).tooltipReader;
            case PropertyReadType.VALUETOOLTIP:
                return clientForm.getProperty(inStream.readInt()).valueTooltipReader;
            case PropertyReadType.PATTERN:
                return clientForm.getProperty(inStream.readInt()).patternReader;
            case PropertyReadType.REGEXP:
                return clientForm.getProperty(inStream.readInt()).regexpReader;
            case PropertyReadType.REGEXPMESSAGE:
                return clientForm.getProperty(inStream.readInt()).regexpMessageReader;
            case PropertyReadType.PROPERTY_CUSTOM_OPTIONS:
                return clientForm.getProperty(inStream.readInt()).propertyCustomOptionsReader;
            case PropertyReadType.CHANGEKEY:
                return clientForm.getProperty(inStream.readInt()).changeKeyReader;
            case PropertyReadType.CHANGEMOUSE:
                return clientForm.getProperty(inStream.readInt()).changeMouseReader;
            case PropertyReadType.TREE_HIERARCHICALCAPTION:
                return ((ClientTreeGroup)clientForm.findComponentByID(inStream.readInt())).hierarchicalCaptionClassReader;
            case PropertyReadType.DEFAULTVALUE:
                return clientForm.getProperty(inStream.readInt()).defaultValueReader;
            default:
                throw new IOException();
        }
    }

    private Map<ClientGroupObject, List<ClientGroupObjectValue>> readGridObjectsMap(DataInputStream inStream, ClientForm clientForm) throws IOException {
        Map<ClientGroupObject, List<ClientGroupObjectValue>> gridObjects = new HashMap<>();
        int count = inStream.readInt();
        for (int i = 0; i < count; i++) {
            ClientGroupObject clientGroupObject = clientForm.getGroupObject(inStream.readInt());

            List<ClientGroupObjectValue> clientGridObjects = new ArrayList<>();
            int listCount = inStream.readInt();
            for (int j = 0; j < listCount; j++) {
                clientGridObjects.add(new ClientGroupObjectValue(inStream, clientForm));
            }

            gridObjects.put(clientGroupObject, clientGridObjects);
        }

        return gridObjects;
    }
}

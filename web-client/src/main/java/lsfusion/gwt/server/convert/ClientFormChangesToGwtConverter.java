package lsfusion.gwt.server.convert;

import com.google.common.base.Throwables;
import lsfusion.base.file.*;
import lsfusion.client.form.ClientFormChanges;
import lsfusion.client.form.design.ClientComponent;
import lsfusion.client.form.design.ClientContainer;
import lsfusion.client.form.filter.ClientRegularFilter;
import lsfusion.client.form.filter.ClientRegularFilterGroup;
import lsfusion.client.form.filter.user.ClientPropertyFilter;
import lsfusion.client.form.object.ClientCustomObjectValue;
import lsfusion.client.form.object.ClientGroupObject;
import lsfusion.client.form.object.ClientGroupObjectValue;
import lsfusion.client.form.object.ClientObject;
import lsfusion.client.form.property.ClientPropertyDraw;
import lsfusion.client.form.property.ClientPropertyReader;
import lsfusion.client.form.property.cell.ClientAsync;
import lsfusion.client.form.view.Column;
import lsfusion.gwt.client.GFormChangesDTO;
import lsfusion.gwt.client.base.AppFileImage;
import lsfusion.gwt.client.base.GAsync;
import lsfusion.gwt.client.form.filter.user.GFilterValueDTO;
import lsfusion.gwt.client.form.filter.user.GPropertyFilterDTO;
import lsfusion.gwt.client.form.object.GCustomObjectValue;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.object.GGroupObjectValueBuilder;
import lsfusion.gwt.client.form.property.GPropertyReaderDTO;
import lsfusion.gwt.client.form.property.cell.classes.*;
import lsfusion.gwt.server.FileUtils;
import lsfusion.gwt.server.MainDispatchServlet;
import lsfusion.http.provider.form.FormSessionObject;
import lsfusion.http.provider.logics.LogicsProviderImpl;
import lsfusion.interop.connection.ConnectionInfo;
import lsfusion.interop.form.event.InputBindingEvent;
import lsfusion.interop.form.property.cell.IntervalValue;
import lsfusion.interop.logics.LogicsSessionObject;
import lsfusion.interop.logics.ServerSettings;
import lsfusion.interop.session.ConvertFileValue;
import lsfusion.interop.session.ExternalRequest;
import lsfusion.interop.session.ExternalUtils;
import lsfusion.interop.session.SessionInfo;

import javax.servlet.ServletContext;
import javax.servlet.http.HttpServletRequest;
import java.awt.*;
import java.io.IOException;
import java.io.Serializable;
import java.math.BigDecimal;
import java.rmi.RemoteException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@SuppressWarnings("UnusedDeclaration")
public class ClientFormChangesToGwtConverter extends ObjectConverter {
    private static final ClientBindingToGwtConverter bindingConverter = ClientBindingToGwtConverter.getInstance();

    private static final class InstanceHolder {
        private static final ClientFormChangesToGwtConverter instance = new ClientFormChangesToGwtConverter();
    }

    public static ClientFormChangesToGwtConverter getInstance() {
        return InstanceHolder.instance;
    }

    private ClientFormChangesToGwtConverter() {
    }

    @Converter(from = ClientFormChanges.class)
    public GFormChangesDTO convertFormChanges(ClientFormChanges changes, Integer requestIndex, FormSessionObject sessionObject, MainDispatchServlet servlet) throws IOException {
        GFormChangesDTO dto = new GFormChangesDTO();

        dto.requestIndex = requestIndex;

        dto.objectsGroupIds = new int[changes.objects.size()];
        dto.objects = new GGroupObjectValue[changes.objects.size()];
        int i = 0;
        for (Map.Entry<ClientGroupObject, ClientGroupObjectValue> e : changes.objects.entrySet()) {
            GGroupObjectValue groupObjectValue = convertOrCast(e.getValue());
            dto.objectsGroupIds[i] = e.getKey().ID;
            dto.objects[i++] = groupObjectValue;
        }

        dto.gridObjectsGroupIds = new int[changes.gridObjects.size()];
        dto.gridObjects = new ArrayList[changes.gridObjects.size()];
        i = 0;
        for (Map.Entry<ClientGroupObject, List<ClientGroupObjectValue>> entry : changes.gridObjects.entrySet()) {
            ArrayList<GGroupObjectValue> keys = new ArrayList<>();

            for (ClientGroupObjectValue keyValue : entry.getValue()) {
                GGroupObjectValue groupObjectValue = convertOrCast(keyValue);
                keys.add(groupObjectValue);
            }

            dto.gridObjectsGroupIds[i] = entry.getKey().ID;
            dto.gridObjects[i++] = keys;
        }

        dto.parentObjectsGroupIds = new int[changes.parentObjects.size()];
        dto.parentObjects = new ArrayList[changes.parentObjects.size()];
        i = 0;
        for (Map.Entry<ClientGroupObject, List<ClientGroupObjectValue>> entry : changes.parentObjects.entrySet()) {
            ArrayList<GGroupObjectValue> keys = new ArrayList<>();

            for (ClientGroupObjectValue keyValue : entry.getValue()) {
                GGroupObjectValue groupObjectValue = convertOrCast(keyValue);
                keys.add(groupObjectValue);
            }

            dto.parentObjectsGroupIds[i] = entry.getKey().ID;
            dto.parentObjects[i++] = keys;
        }

        dto.expandablesGroupIds = new int[changes.expandables.size()];
        dto.expandableKeys = new GGroupObjectValue[changes.expandables.size()][];
        dto.expandableValues = new Integer[changes.expandables.size()][];
        i = 0;
        for (Map.Entry<ClientGroupObject, Map<ClientGroupObjectValue, Integer>> entry : changes.expandables.entrySet()) {
            Map<ClientGroupObjectValue, Integer> values = entry.getValue();

            int j = 0;
            GGroupObjectValue[] expandableKeys = new GGroupObjectValue[values.size()];
            Integer[] expandableValues = new Integer[values.size()];
            for (Map.Entry<ClientGroupObjectValue, Integer> expandable : values.entrySet()) {
                GGroupObjectValue groupObjectValue = convertOrCast(expandable.getKey());
                expandableKeys[j] = groupObjectValue;
                expandableValues[j] = expandable.getValue();
                j++;
            }
            dto.expandablesGroupIds[i] = entry.getKey().ID;
            dto.expandableKeys[i] = expandableKeys;
            dto.expandableValues[i] = expandableValues;
            i++;
        }

        dto.properties = new GPropertyReaderDTO[changes.properties.size()];
        dto.propertiesValueKeys = new GGroupObjectValue[changes.properties.size()][];
        dto.propertiesValueValues = new Serializable[changes.properties.size()][];
        i = 0;
        for (Map.Entry<ClientPropertyReader, Map<ClientGroupObjectValue, Object>> entry : changes.properties.entrySet()) {
            ClientPropertyReader reader = entry.getKey();
            Map<ClientGroupObjectValue, Object> values = entry.getValue();

            int j = 0;
            GGroupObjectValue[] propValueKeys = new GGroupObjectValue[values.size()];
            Serializable[] propValueValues = new Serializable[values.size()];
            for (Map.Entry<ClientGroupObjectValue, Object> clientValues : values.entrySet()) {
                GGroupObjectValue groupObjectValue = convertOrCast(clientValues.getKey());

                propValueKeys[j] = groupObjectValue;
                propValueValues[j] = convertFileValue(clientValues.getValue(), sessionObject, servlet);
                j++;
            }

            dto.properties[i] = new GPropertyReaderDTO(reader.getID(), reader.getType(), reader instanceof ClientPropertyDraw.OrderReader ? ((ClientPropertyDraw.OrderReader) reader).index : -1);
            dto.propertiesValueKeys[i] = propValueKeys;
            dto.propertiesValueValues[i] = propValueValues;
            i++;
        }

        dto.dropPropertiesIds = new int[changes.dropProperties.size()];
        i = 0;
        for (ClientPropertyDraw dropProperty : changes.dropProperties) {
            dto.dropPropertiesIds[i++] = dropProperty.ID;
        }

        dto.updateStateObjectsGroupIds = new int[changes.updateStateObjects.size()];
        dto.updateStateObjectsGroupValues = new boolean[changes.updateStateObjects.size()];
        i = 0;
        for (Map.Entry<ClientGroupObject, Boolean> dropProperty : changes.updateStateObjects.entrySet()) {
            dto.updateStateObjectsGroupIds[i] = dropProperty.getKey().ID;
            dto.updateStateObjectsGroupValues[i++] = dropProperty.getValue();
        }

        dto.activateTabsIds = new int[changes.activateTabs.size()];
        i = 0;
        for (ClientComponent tab : changes.activateTabs) {
            dto.activateTabsIds[i++] = tab.ID;
        }

        dto.activatePropsIds = new int[changes.activateProps.size()];
        i = 0;
        for (ClientPropertyDraw activateProperty : changes.activateProps) {
            dto.activatePropsIds[i++] = activateProperty.ID;
        }

        dto.collapseContainerIds = new int[changes.collapseContainers.size()];
        i = 0;
        for (ClientContainer container : changes.collapseContainers) {
            dto.collapseContainerIds[i++] = container.ID;
        }

        dto.expandContainerIds = new int[changes.expandContainers.size()];
        i = 0;
        for (ClientContainer container : changes.expandContainers) {
            dto.expandContainerIds[i++] = container.ID;
        }

        dto.userOrdersGroupIds = new int[changes.userOrders.size()];
        dto.userOrdersPropertyIds = new int[changes.userOrders.size()][];
        dto.userOrdersColumnKeys = new GGroupObjectValue[changes.userOrders.size()][];
        dto.userOrdersAscending = new boolean[changes.userOrders.size()][];
        i = 0;
        for (Map.Entry<ClientGroupObject, LinkedHashMap<Column, Boolean>> entry : changes.userOrders.entrySet()) {
            LinkedHashMap<Column, Boolean> orders = entry.getValue();

            int j = 0;
            int[] propertyIds = new int[orders.size()];
            GGroupObjectValue[] columnKeys = new GGroupObjectValue[orders.size()];
            boolean[] ascending = new boolean[orders.size()];
            for (Map.Entry<Column, Boolean> order : orders.entrySet()) {
                propertyIds[j] = order.getKey().property.ID;
                columnKeys[j] = convertOrCast(order.getKey().columnKey);
                ascending[j] = order.getValue();
                j++;
            }
            dto.userOrdersGroupIds[i] = entry.getKey().ID;
            dto.userOrdersPropertyIds[i] = propertyIds;
            dto.userOrdersColumnKeys[i] = columnKeys;
            dto.userOrdersAscending[i] = ascending;
            i++;
        }

        dto.userFiltersGroupIds = new int[changes.userFilters.size()];
        dto.userFilters = new GPropertyFilterDTO[changes.userFilters.size()][];
        i = 0;
        for (Map.Entry<ClientGroupObject, List<ClientPropertyFilter>> entry : changes.userFilters.entrySet()) {
            List<ClientPropertyFilter> filters = entry.getValue();

            int j = 0;
            GPropertyFilterDTO[] filterDTOs = new GPropertyFilterDTO[filters.size()];
            for (ClientPropertyFilter filter : filters) {
                GPropertyFilterDTO filterDTO = new GPropertyFilterDTO();
                filterDTO.propertyID = filter.column.property.ID;
                filterDTO.filterValue = new GFilterValueDTO(convertFileValue(filter.value.value, sessionObject, servlet));
                filterDTO.columnKey = convertOrCast(filter.column.columnKey);
                filterDTO.negation = filter.negation;
                filterDTO.compareByte = filter.compare.serialize();
                filterDTO.junction = filter.junction;
                filterDTOs[j++] = filterDTO;
            }
            dto.userFiltersGroupIds[i] = entry.getKey().ID;
            dto.userFilters[i] = filterDTOs;
            i++;
        }

        dto.regularFilterGroupIds = new int[changes.regularFilters.size()];
        dto.regularFilterIds = new int[changes.regularFilters.size()];
        i = 0;
        for (Map.Entry<ClientRegularFilterGroup, ClientRegularFilter> entry : changes.regularFilters.entrySet()) {
            dto.regularFilterGroupIds[i] = entry.getKey().ID;
            dto.regularFilterIds[i] = entry.getValue() != null ? entry.getValue().ID : -1;
            i++;
        }

        dto.needConfirm = changes.needConfirm;
        dto.size = changes.size;

        return dto;
    }

    public Serializable convertFileValue(Object object, FormSessionObject sessionObject, MainDispatchServlet servlet) throws IOException {
        return convertFileValue(convertOrCast(object), sessionObject, servlet, sessionObject.navigatorID);
    }

    public static Serializable convertFileValue(Object value, FormSessionObject sessionObject, MainDispatchServlet servlet, String sessionID) throws IOException {
        return convertFileValue((Serializable) value, sessionObject, servlet.getServletContext(), servlet.getServerSettings(sessionID));
    }
    // AppFileImage, String | AppStaticImage, GStringWithFiles (String | AppStaticImage)
    public static Serializable convertFileValue(Serializable value, FormSessionObject sessionObject, ServletContext servletContext, ServerSettings serverSettings) throws IOException {
        if(value instanceof AppFileDataImage) { // dynamic image
            return new AppFileImage(convertFileValue(((AppFileDataImage) value).data, sessionObject), getExtension(((AppFileDataImage) value).data));
        }

        if (value instanceof FileData || value instanceof NamedFileData || value instanceof RawFileData) {
            return convertFileValue(value, sessionObject);
        }

        if(value instanceof AppImage) { // static image
            return FileUtils.createImageFile(servletContext, serverSettings, (AppImage) value, false);
        }

        if(value instanceof StringWithFiles.Resource) { // resource file
            StringWithFiles.Resource file = (StringWithFiles.Resource) value;
            return FileUtils.saveWebFile(file.name, file.raw, serverSettings, false);
        }

        if (value instanceof FileStringWithFiles) {
            FileStringWithFiles file = (FileStringWithFiles) value;
            return convertFileValue(convertFileValue(file, servletContext, serverSettings), sessionObject, servletContext, serverSettings);
        }

        if (value instanceof StringWithFiles) {
            StringWithFiles stringWithFiles = (StringWithFiles) value;
            return new GStringWithFiles(stringWithFiles.prefixes, convertFileValue(stringWithFiles.files, servletContext, serverSettings, sessionObject), stringWithFiles.rawString);
        }

        if(value instanceof InputBindingEvent) {
            return bindingConverter.convertBinding((InputBindingEvent) value);
        }

        return value;
    }

    public static ConvertFileValue getConvertFileValue(LogicsSessionObject sessionObject, HttpServletRequest request, ConnectionInfo connectionInfo, ExternalRequest externalRequest) {
        ServletContext servletContext = request.getServletContext();
        ServerSettings serverSettings;
        try {
            serverSettings = LogicsProviderImpl.getServerSettings(sessionObject, new SessionInfo(connectionInfo, externalRequest), request.getContextPath(), servletContext, false);
        } catch (RemoteException e) {
            throw Throwables.propagate(e);
        }
        return getConvertFileValue(servletContext, serverSettings);
    }

    public static ConvertFileValue getConvertFileValue(FormSessionObject sessionObject, MainDispatchServlet servlet) {
        ServerSettings serverSettings;
        try {
            serverSettings = servlet.getServerSettings(sessionObject.navigatorID);
        } catch (RemoteException e) {
            throw Throwables.propagate(e);
        }
        return getConvertFileValue(servlet.getServletContext(), serverSettings);
    }

    public static ConvertFileValue getConvertFileValue(ServletContext servletContext, ServerSettings serverSettings) {
        return value -> {
            if(value instanceof FileStringWithFiles)
                return convertFileValue((FileStringWithFiles)value, servletContext, serverSettings);
            if(value instanceof StringWithFiles)
                return convertFileValue((StringWithFiles) value, servletContext, serverSettings);
            return value;
        };
    }

    private static FileData convertFileValue(FileStringWithFiles file, ServletContext servletContext, ServerSettings serverSettings) {
        return file.convertFileValue(stringData -> convertFileValue(stringData, servletContext, serverSettings));
    }

    private static String convertFileValue(StringWithFiles value, ServletContext servletContext, ServerSettings serverSettings) {
        return ExternalUtils.convertFileValue(value.prefixes, convertFileValue(value.files, servletContext, serverSettings));
    }

    public static String[] convertFileValue(Serializable[] files, ServletContext servletContext, ServerSettings serverSettings) {
        try {
            return convertFileValue(convertFileValue(files, servletContext, serverSettings, null));
        } catch (IOException e) {
            throw Throwables.propagate(e);
        }
    }

    // String | AppStaticImage
    public static Serializable[] convertFileValue(Serializable[] files, ServletContext servletContext, ServerSettings serverSettings, FormSessionObject formSessionObject) throws IOException {
        Serializable[] urls = new Serializable[files.length];
        for (int k = 0; k < files.length; k++)
            urls[k] = convertFileValue(files[k], formSessionObject, servletContext, serverSettings);
        return urls;
    }

    // should correspond PValue.convertFileValue
    public static String[] convertFileValue(Serializable[] files) {
        String[] fileStrings = new String[files.length];
        for (int j = 0; j < files.length; j++) {
            Serializable file = files[j];
            if(file instanceof String) // file
                fileStrings[j] = (String) file;
        }
        return fileStrings;
   }


    private static String convertFileValue(Serializable value, FormSessionObject sessionObject) {
        String displayName = value instanceof NamedFileData ? ((NamedFileData) value).getName() : null;
        return FileUtils.saveFormFile(getFileData(value), displayName, sessionObject != null ? sessionObject.savedTempFiles : null);
    }

    private static String getExtension(Serializable value) {
        return getFileData(value).getExtension();
    }

    private static FileData getFileData(Serializable value) {
        if (value instanceof NamedFileData) {
            return ((NamedFileData) value).getFileData();
        } else if (value instanceof FileData) {
            return (FileData) value;
        } else { // it's a really rare case see FormChanges.convertFileValue - when there is no static file class, but still we get rawFileData
            return new FileData((RawFileData) value, "");
        }
    }

    @Converter(from = Color.class)
    public ColorDTO convertColor(Color color) {
        return StaticConverters.convertColor(color);
    }

    @Converter(from = ClientGroupObjectValue.class)
    public GGroupObjectValue convertGroupObjectValue(ClientGroupObjectValue clientGroupObjValue) {
        GGroupObjectValueBuilder groupObjectValue = new GGroupObjectValueBuilder();
        for (Map.Entry<ClientObject, Serializable> keyPart : clientGroupObjValue.iterate()) {
            groupObjectValue.put(keyPart.getKey().ID, convertOrCast(keyPart.getValue()));
        }
        return groupObjectValue.toGroupObjectValue();
    }

    @Converter(from = ClientCustomObjectValue.class)
    public GCustomObjectValue convertCustomObjectValue(ClientCustomObjectValue customObjectValue) {
        return new GCustomObjectValue(customObjectValue.id, customObjectValue.idClass);
    }

    @Converter(from = LocalDate.class)
    public GDateDTO convertDate(LocalDate gDate) {
        return new GDateDTO(gDate.getYear(), gDate.getMonthValue(), gDate.getDayOfMonth());
    }

    @Converter(from = LocalTime.class)
    public GTimeDTO convertTime(LocalTime time) {
        return new GTimeDTO(time.getHour(), time.getMinute(), time.getSecond(), time.getNano() / 1000000);
    }

    @Converter(from = LocalDateTime.class)
    public GDateTimeDTO convertDateTime(LocalDateTime dateTime) {
        return new GDateTimeDTO(dateTime.getYear(), dateTime.getMonthValue(), dateTime.getDayOfMonth(),
                dateTime.getHour(), dateTime.getMinute(), dateTime.getSecond(), dateTime.getNano() / 1000000);
    }

    @Converter(from = Instant.class)
    public GZDateTimeDTO convertDateTime(Instant dateTime) {
        return new GZDateTimeDTO(dateTime.toEpochMilli());
    }

    @Converter(from = BigDecimal.class)
    public GNumericDTO convertBigDecimal(BigDecimal bigDecimal) {
        return new GNumericDTO(bigDecimal.doubleValue());
    }

    @Converter(from = IntervalValue.class)
    public GIntervalValue convertIntervalValue(IntervalValue intervalValue) {
        return new GIntervalValue(intervalValue.from, intervalValue.to);
    }

    @Converter(from = ClientAsync.class)
    public GAsync convertAsync(ClientAsync async, FormSessionObject sessionObject, MainDispatchServlet servlet) throws IOException {
        if(async.equals(ClientAsync.CANCELED))
            return GAsync.CANCELED;
        if(async.equals(ClientAsync.NEEDMORE))
            return GAsync.NEEDMORE;
        if(async.equals(ClientAsync.RECHECK))
            return GAsync.RECHECK;
        return new GAsync(convertFileValue(async.displayValue, sessionObject, servlet),
                convertFileValue(async.rawValue, sessionObject, servlet), convertOrCast(async.key));
    }
}

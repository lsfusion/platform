package lsfusion.server.language.form;

import lsfusion.base.BaseUtils;
import lsfusion.base.Pair;
import lsfusion.base.Result;
import lsfusion.base.col.ListFact;
import lsfusion.base.col.SetFact;
import lsfusion.base.col.heavy.OrderedMap;
import lsfusion.base.col.interfaces.immutable.*;
import lsfusion.base.col.interfaces.mutable.*;
import lsfusion.interop.action.ServerResponse;
import lsfusion.server.language.form.object.ScriptingObject;
import lsfusion.server.language.form.object.ScriptingTreeGroup;
import lsfusion.server.logics.form.interactive.design.FormView;
import lsfusion.server.logics.form.interactive.design.auto.DefaultFormView;
import lsfusion.server.logics.form.interactive.event.FormChangeEvent;
import lsfusion.interop.form.event.InputBindingEvent;
import lsfusion.interop.form.event.KeyInputEvent;
import lsfusion.interop.form.property.PivotOptions;
import lsfusion.interop.form.property.PropertyEditType;
import lsfusion.server.base.version.ComplexLocation;
import lsfusion.server.base.version.NeighbourComplexLocation;
import lsfusion.server.base.version.Version;
import lsfusion.server.language.ScriptingErrorLog;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.language.action.LA;
import lsfusion.server.language.converters.KeyStrokeConverter;
import lsfusion.server.language.form.object.ScriptingGroupObject;
import lsfusion.server.language.property.LP;
import lsfusion.server.language.property.oraction.LAP;
import lsfusion.server.language.property.oraction.MappedActionOrProperty;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.classes.data.ColorClass;
import lsfusion.server.logics.classes.data.file.JSONClass;
import lsfusion.server.logics.classes.data.time.TimeSeriesClass;
import lsfusion.server.logics.classes.user.CustomClass;
import lsfusion.server.logics.classes.user.set.AndClassSet;
import lsfusion.server.logics.classes.user.set.ResolveClassSet;
import lsfusion.server.logics.form.ObjectMapping;
import lsfusion.server.logics.form.interactive.FormEventType;
import lsfusion.server.logics.form.interactive.event.FormServerEvent;
import lsfusion.server.logics.form.interactive.event.ObjectEventObject;
import lsfusion.server.logics.form.struct.FormEntity;
import lsfusion.server.logics.form.struct.IdentityEntity;
import lsfusion.server.logics.form.struct.action.ActionObjectEntity;
import lsfusion.server.logics.form.struct.filter.FilterEntity;
import lsfusion.server.logics.form.struct.filter.RegularFilterEntity;
import lsfusion.server.logics.form.struct.filter.RegularFilterGroupEntity;
import lsfusion.server.logics.form.struct.group.Group;
import lsfusion.server.logics.form.struct.object.GroupObjectEntity;
import lsfusion.server.logics.form.struct.object.ObjectEntity;
import lsfusion.server.logics.form.struct.object.TreeGroupEntity;
import lsfusion.server.logics.form.struct.property.*;
import lsfusion.server.logics.form.struct.property.oraction.ActionOrPropertyObjectEntity;
import lsfusion.server.logics.property.Property;
import lsfusion.server.logics.property.PropertyFact;
import lsfusion.server.logics.property.UnionProperty;
import lsfusion.server.logics.property.cases.CalcCase;
import lsfusion.server.logics.property.oraction.ActionOrProperty;
import lsfusion.server.logics.property.oraction.PropertyInterface;
import lsfusion.server.physics.dev.debug.DebugInfo;
import lsfusion.server.physics.dev.i18n.LocalizedString;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import java.util.*;

import static lsfusion.base.BaseUtils.nvl;
import static lsfusion.server.logics.form.interactive.action.edit.FormSessionScope.OLDSESSION;

public class ScriptingFormEntity {
    private ScriptingLogicsModule LM;
    private FormEntity form;
    public String code;

    public ScriptingFormEntity(ScriptingLogicsModule LM, FormEntity form) {
        assert form != null && LM != null;
        this.LM = LM;
        this.form = form;
    }

    public FormEntity getForm() {
        return form;
    }

    public void addScriptingForm(boolean extend, String addFormName, String renameForm, Map<String, String> objectsMapping, Map<String, String> propertiesMapping,
                                 Map<String, String> filterGroupsMapping, Map<String, String> componentsMapping, Version version) throws ScriptingErrorLog.SemanticErrorException {
        FormEntity addForm = LM.findForm(addFormName);
        if(addForm.isOrHasExEntity(form))
            LM.getErrLog().emitFormEmbedsItselfError(LM.getParser(), form.getCanonicalName(), addForm.getCanonicalName());
        FormView addFormView = addForm.view;

        ObjectMapping mapping = new ObjectMapping(form, addForm, renameForm, objectsMapping, propertiesMapping, filterGroupsMapping, componentsMapping, extend, version);

        if(addFormView != null) {
            FormView formView = mapping.get(addFormView);
            if (formView instanceof DefaultFormView && !extend) {
                ((DefaultFormView) formView).addForm(addFormView, mapping, version);
            }
        } else
            mapping.get(addForm);
    }


    @NotNull
    public ObjectEntity addScriptingObject(String objectName, String className, Version version) throws ScriptingErrorLog.SemanticErrorException {
        ValueClass cls = LM.findClass(className);
        ObjectEntity object = new ObjectEntity(form.genID, objectName, cls, false);
        form.addObject(object, version);
        return object;
    }

    public GroupObjectEntity addScriptingGroupObject(String groupName, List<ObjectEntity> lobjects, Version version, DebugInfo.DebugPoint debugPoint) throws ScriptingErrorLog.SemanticErrorException {
        // groupName stays null for an unnamed group - its sID is then defaulted from the object names (GroupObjectEntity.getSID),
        // while the null sID marks the group as unnamed so its integration key derives from the objects' EXTIDs
        ImOrderSet<ObjectEntity> objects = SetFact.fromJavaOrderSet(lobjects);
        GroupObjectEntity groupObj = new GroupObjectEntity(form.genID, groupName, objects, LM.baseLM, debugPoint);
        form.addGroupObject(groupObj, version);
        checkAlreadyDefined(groupObj, version);
        return groupObj;
    }

    public GroupObjectEntity findScriptingGroupOrSingleObject(String id, Version version, DebugInfo.DebugPoint debugPoint) throws ScriptingErrorLog.SemanticErrorException {
        ObjectEntity object = form.getNFObject(id, version);
        if(object != null)
            return object.groupTo;
        GroupObjectEntity groupObj = form.getNFGroupObject(id, version);
        if(groupObj == null)
            LM.getErrLog().emitGroupObjectNotFoundError(LM.getParser(), id);
        return groupObj;
    }

    public void applyGroupObjectOptions(GroupObjectEntity groupObj, ScriptingGroupObject groupObject, Version version) throws ScriptingErrorLog.SemanticErrorException {
        if (groupObject.viewType != null)
            groupObj.setViewType(groupObject.viewType, form, version);
        if (groupObject.listViewType != null)
            groupObj.setListViewType(groupObject.listViewType, version);
        if(groupObject.pivotOptions != null)
            groupObj.setPivotOptions(groupObject.pivotOptions, version);
        if (groupObject.customRenderFunction != null)
            groupObj.setCustomRenderFunction(groupObject.customRenderFunction, version);
        if(groupObject.customOptions != null)
            groupObj.setPropertyCustomOptions(addPropertyObject(groupObject.customOptions), version);
        if (groupObject.mapTileProvider != null) {
            checkMapTileProvider(groupObject.mapTileProvider);
            groupObj.setMapTileProvider(groupObject.mapTileProvider, version);
        }

        if (groupObject.pageSize != null) {
            groupObj.setPageSize(groupObject.pageSize, version);
        }

        if (groupObject.updateType != null) {
            groupObj.setUpdateType(groupObject.updateType, version);
        }

        String propertyGroupName = groupObject.propertyGroupName;
        Group propertyGroup = (propertyGroupName == null ? null : LM.findGroup(propertyGroupName));
        if(propertyGroup != null)
            groupObj.setPropertyGroup(propertyGroup, version);

        String integrationSID = groupObject.integrationSID;
        if(integrationSID != null)
            groupObj.setIntegrationSID(integrationSID, version);

        groupObj.setIntegrationKey(groupObject.integrationKey, version);

        if(groupObject.isSubReport)
            setSubReport(groupObj, groupObject.subReportPath, version);

        if(groupObject.background != null)
            groupObj.setPropertyBackground(addPropertyObject(groupObject.background), version);
        if(groupObject.foreground != null)
            groupObj.setPropertyForeground(addPropertyObject(groupObject.foreground), version);

        if(groupObject.location != null) {
            form.moveGroupObject(groupObj, groupObject.location, version);

            checkNeighbour(groupObject.location);
        }
    }

    public void applyObjectOptions(ObjectEntity obj, ScriptingObject object, Version version) throws ScriptingErrorLog.SemanticErrorException {
        if (object.event != null) {
            form.addActionsOnEvent(new ObjectEventObject(obj.getSID()), version, object.event);
        }

        if (object.integrationSID != null) {
            obj.setIntegrationSID(object.integrationSID, version);
        }

        if (object.caption != null)
            obj.setCaption(object.caption, version);

        if (object.parentProperty != null) {
            ImOrderSet<ObjectEntity> mappingObjects = getMappingObjects(object.parentMapping);
            checkPropertyParameters(object.parentProperty, mappingObjects);
            obj.setParent(form.addPropertyObject(object.parentProperty, mappingObjects), version);
        }
    }

    public void applyGroupObjectSingleObjectOptions(GroupObjectEntity groupObj, ScriptingObject object, Version version) throws ScriptingErrorLog.SemanticErrorException {
        if (groupObj == null) return;
        ImOrderSet<ObjectEntity> objects = groupObj.getOrderObjects();
        if (objects.size() == 1)
            applyObjectOptions(objects.single(), object, version);
    }

    private static final List<String> supportedMapTileProviders = Arrays.asList("openStreetMap", "google", "yandex", "twoGis");
    private void checkMapTileProvider(String mapTileProvider) throws ScriptingErrorLog.SemanticErrorException {
        if(!supportedMapTileProviders.contains(mapTileProvider)) {
            LM.getErrLog().emitMapTileProviderNotSupportedError(LM.getParser(), mapTileProvider, supportedMapTileProviders);
        }
    }

    public TreeGroupEntity addScriptingTreeGroupObject(String treeSID, List<GroupObjectEntity> groupObjects, Version version, DebugInfo.DebugPoint debugPoint) throws ScriptingErrorLog.SemanticErrorException {
        TreeGroupEntity treeGroup = new TreeGroupEntity(form.genID, treeSID, SetFact.fromJavaOrderSet(groupObjects), debugPoint);
        form.addTreeGroupObject(treeGroup, version);
        checkAlreadyDefined(treeGroup, version);
        return treeGroup;
    }

    public TreeGroupEntity findScriptingTreeGroupObject(String treeSID, Version version) throws ScriptingErrorLog.SemanticErrorException {
        TreeGroupEntity treeGroup = treeSID != null ? form.getNFTreeGroupObject(treeSID, version, null) : null;
        if(treeGroup == null)
            LM.getErrLog().emitTreeGroupObjectNotFoundError(LM.getParser(), treeSID);
        return treeGroup;
    }

    public void applyTreeGroupObjectOptions(TreeGroupEntity treeGroup, ScriptingTreeGroup treeGroupOptions, Version version) throws ScriptingErrorLog.SemanticErrorException {
        if(treeGroupOptions.location != null) {
            form.moveTreeGroupObject(treeGroup, treeGroupOptions.location, version);
            checkNeighbour(treeGroupOptions.location);
        }
    }

    private LP findLPByPropertyUsage(ScriptingLogicsModule.NamedPropertyUsage property, GroupObjectEntity group) throws ScriptingErrorLog.SemanticErrorException {
        if (property.classNames != null) {
            return LM.findLPByPropertyUsage(property);
        } else {
            List<ResolveClassSet> classSets = new ArrayList<>();
            for (ObjectEntity obj : group.getOrderObjects()) {
                classSets.add(obj.baseClass.getResolveSet());
            }
            return LM.findLPByNameAndClasses(property.name, property.getSourceName(), classSets);
        }
    }

    private ImOrderSet<ObjectEntity> getMappingObjects(ImOrderSet<String> mapping) throws ScriptingErrorLog.SemanticErrorException {
        return LM.getMappingObjectsArray(form, mapping);
    }

    private ObjectEntity getSingleMappingObject(List<String> mapping) throws ScriptingErrorLog.SemanticErrorException {
        checkParamCount(mapping.size(), 1);
        return getMappingObjects(SetFact.singletonOrder(BaseUtils.single(mapping))).single();
    }

    private ObjectEntity getSingleCustomClassMappingObject(String property, List<String> mapping) throws ScriptingErrorLog.SemanticErrorException {
        ObjectEntity object = getSingleMappingObject(mapping);
        checkCustomClassParam(object, property);
        return object;
    }

    private ImOrderSet<ObjectEntity> getTwinTimeSeriesMappingObject(String property, List<String> mapping) throws ScriptingErrorLog.SemanticErrorException {
        checkParamCount(mapping.size(), 2);
        ImOrderSet<ObjectEntity> mappingObjects = getMappingObjects(SetFact.fromJavaOrderSet(mapping));
        checkTimeSeriesParam(mappingObjects.get(0), property);
        checkTimeSeriesParam(mappingObjects.get(1), property);
        checkEqualParamClasses(mappingObjects.get(0), mappingObjects.get(1), property);
        return mappingObjects;
    }

    private ObjectEntity getObjectEntity(String name) throws ScriptingErrorLog.SemanticErrorException {
        return LM.getNFObjectEntityByName(form, name);
    }

    public List<GroupObjectEntity> getGroupObjectsList(List<String> mapping, Version version) throws ScriptingErrorLog.SemanticErrorException {
        List<GroupObjectEntity> groupObjects = new ArrayList<>();
        for (String groupName : mapping) {
            GroupObjectEntity groupObject = form.getNFGroupObject(groupName, version);
            if (groupObject == null) {
                LM.getErrLog().emitParamNotFoundError(LM.getParser(), groupName);
            } else {
                groupObjects.add(groupObject);
            }

        }
        return groupObjects;
    }

    public GroupObjectEntity getGroupObjectEntity(String groupSID, Version version) throws ScriptingErrorLog.SemanticErrorException {
        GroupObjectEntity groupObject = form.getNFGroupObject(groupSID, version);
        if (groupObject == null) {
            LM.getErrLog().emitNotFoundError(LM.getParser(), "groupObject", groupSID);
        }
        return groupObject;
    }
    
    public void setReportPath(GroupObjectEntity groupObject, PropertyObjectEntity property, Version version) {
        if (groupObject != null)
            setSubReport(groupObject, property, version);
        else
            setReportPath(property, version);
    }

    public void setIntegrationSID(String sID, Version version) {
        form.setIntegrationSID(sID, version);
    }

    public void setReportPath(PropertyObjectEntity property, Version version) {
        form.reportPathProp.set(property, version);
    }

    public void setSubReport(GroupObjectEntity groupObject, PropertyObjectEntity property, Version version) {
        groupObject.setIsSubReport(true, version);
        groupObject.setReportPathProp(property, version);
    }
    
    private CustomClass getSingleAddClass(ScriptingLogicsModule.NamedPropertyUsage propertyUsage) throws ScriptingErrorLog.SemanticErrorException {
        List<ValueClass> valueClasses = LM.getValueClasses(propertyUsage);
        if(valueClasses != null) {
            ValueClass valueClass = BaseUtils.single(valueClasses);
            checkCustomClassParam(valueClass, propertyUsage.name);
            return (CustomClass) valueClass;
        }
        return null; 
    }

    public PropertyDrawEntity addScriptingPropertyDraw(String alias, ScriptingLogicsModule.AbstractFormActionOrPropertyUsage pDrawUsage, FormPropertyOptions commonOptions, Version version, DebugInfo.DebugPoint debugPoint) throws ScriptingErrorLog.SemanticErrorException {
        Result<Pair<ActionOrProperty, List<String>>> inherited = new Result<>();
        LAP<?, ?> property;
        ImOrderSet<ObjectEntity> objects;
        if(pDrawUsage instanceof ScriptingLogicsModule.FormPredefinedUsage) {
            ScriptingLogicsModule.FormPredefinedUsage prefefUsage = (ScriptingLogicsModule.FormPredefinedUsage) pDrawUsage;
            ScriptingLogicsModule.NamedPropertyUsage pUsage = prefefUsage.property;
            List<String> mapping = prefefUsage.mapping;
            String propertyName = pUsage.name;
            if (alias == null) // no explicit alias: the draw SID mirrors the source syntax NEW[A](o) / EDIT[A](o) / DELETE(o) / VALUE(o) / INTERVAL(o1,o2)
                alias = PropertyDrawEntity.createSID(propertyName + (pUsage.classNames != null ? "[" + BaseUtils.single(pUsage.classNames) + "]" : ""), mapping);
            if (propertyName.equals("VALUE")) {
                ObjectEntity obj = getSingleMappingObject(mapping);
                property = LM.getObjValueProp(form, obj);
                objects = SetFact.singletonOrder(obj);
            } else if (propertyName.equals("NEW") && nvl(commonOptions.getFormSessionScope(), PropertyDrawEntity.DEFAULT_ACTION_EVENTSCOPE) == OLDSESSION) {
                ObjectEntity obj = getSingleCustomClassMappingObject(propertyName, mapping);
                property = LM.getAddObjectAction(form, obj, getSingleAddClass(pUsage));
                objects = SetFact.EMPTYORDER();
            } else if (propertyName.equals("NEWEDIT") || propertyName.equals("NEW")) {
                ObjectEntity obj = getSingleCustomClassMappingObject(propertyName, mapping);
                property = LM.getAddFormAction(form, obj, getSingleAddClass(pUsage));
                objects = SetFact.EMPTYORDER();
            } else if (propertyName.equals("EDIT")) {
                ObjectEntity obj = getSingleCustomClassMappingObject(propertyName, mapping);
                property = LM.getEditFormAction(obj, getSingleAddClass(pUsage));
                objects = SetFact.singletonOrder(obj);
            } else if (propertyName.equals("DELETE")) {
                ObjectEntity obj = getSingleCustomClassMappingObject(propertyName, mapping);
                property = LM.getDeleteAction(obj);
                objects = SetFact.singletonOrder(obj);
            } else if (propertyName.equals("INTERVAL")) {
                objects = getTwinTimeSeriesMappingObject(propertyName, mapping);
                Iterator<ObjectEntity> iterator = objects.iterator();
                ObjectEntity objectFrom = iterator.next();
                ObjectEntity objectTo = iterator.next();
                TimeSeriesClass timeClass = (TimeSeriesClass) objectFrom.baseClass;
                LP<?>[] intProps = LM.findProperties(timeClass.getIntervalProperty(), timeClass.getFromIntervalProperty(), timeClass.getToIntervalProperty());
                property = LM.getObjIntervalProp(form, objectFrom, objectTo, intProps[0], intProps[1], intProps[2]);
            } else
                throw new UnsupportedOperationException();
        } else {
            MappedActionOrProperty prop = LM.getPropertyWithMapping(form, pDrawUsage, inherited);
            checkPropertyParameters(prop.property, prop.mapping);
            property = prop.property;
            objects = prop.mapping;

            if (alias != null && pDrawUsage instanceof ScriptingLogicsModule.FormLAPUsage) { // it is named expression
                LM.makeActionOrPropertyPublic(form, alias, ((ScriptingLogicsModule.FormLAPUsage) pDrawUsage));
            }
        }
        ActionOrPropertyObjectEntity actionOrPropertyEntity = property.createObjectEntity(objects);

        PropertyDrawEntity propertyDraw = form.addPropertyDraw(actionOrPropertyEntity, property.listInterfaces, inherited.result,
                version, debugPoint, alias); // with location it is sort of optimization not to add and then move
        checkAlreadyDefined(propertyDraw, version);
        return propertyDraw;
    }

    // form API allow-list entry (issue #1650): resolve the action/property, store it on the form
    public void addScriptedAPIEntry(String alias, ScriptingLogicsModule.ActionOrPropertyUsage usage, Version version) throws ScriptingErrorLog.SemanticErrorException {
        LAP<?, ?> lap = LM.findLAPByActionOrPropertyUsage(usage);
        String localName = alias != null ? alias : lap.getActionOrProperty().getName(); // call name: alias, else the target's simple name
        for(FormEntity.FormAPIEntry existing : form.getNFAPIListIt(version))
            if(localName.equals(existing.localName))
                LM.getErrLog().emitAlreadyDefinedError(LM.getParser(), "API entry", form.getCanonicalName(), localName, "");
        form.addAPIEntry(new FormEntity.FormAPIEntry(localName, lap), version);
    }

    private Version getCheckVersion(Version version) {
        return version;
    }

    private void checkAlreadyDefined(PropertyDrawEntity propertyDraw, Version version) throws ScriptingErrorLog.SemanticErrorException {
        PropertyDrawEntity definedEntity;
        if ((definedEntity = form.getNFPropertyDraw(propertyDraw.getSID(), getCheckVersion(version), propertyDraw)) != null) {
            throwAlreadyDefinedError("property", definedEntity);
        }
    }

    private void throwAlreadyDefinedError(String type, IdentityEntity entity) throws ScriptingErrorLog.SemanticErrorException {
        LM.getErrLog().emitAlreadyDefinedError(LM.getParser(), type, form.getCanonicalName(), entity.getSID(), entity.getFormPath());
    }

    private void checkAlreadyDefined(GroupObjectEntity groupObject, Version version) throws ScriptingErrorLog.SemanticErrorException {
        GroupObjectEntity definedEntity;
        if ((definedEntity = form.getNFGroupObject(groupObject.getSID(), getCheckVersion(version), groupObject)) != null)
            throwAlreadyDefinedError("group object", definedEntity);

        ImOrderSet<ObjectEntity> objects = groupObject.getOrderObjects();
        for (int j = 0, size = objects.size(); j < size; j++)
            checkAlreadyDefined(objects.get(j), version);
    }

    private void checkAlreadyDefined(ObjectEntity object, Version version) throws ScriptingErrorLog.SemanticErrorException {
        ObjectEntity definedEntity;
        if ((definedEntity = form.getNFObject(object.getSID(), getCheckVersion(version), object)) != null)
            throwAlreadyDefinedError("object", definedEntity);
    }

    private void checkAlreadyDefined(TreeGroupEntity tree, Version version) throws ScriptingErrorLog.SemanticErrorException {
        TreeGroupEntity definedEntity;
        if ((definedEntity = form.getNFTreeGroupObject(tree.getSID(), getCheckVersion(version), tree)) != null)
            throwAlreadyDefinedError("tree", definedEntity);
    }

    // containers neighbours are checked in the addOrMoveComponent
    private void checkNeighbour(PropertyDrawEntity<?, ?> propertyDraw, ComplexLocation<PropertyDrawEntity> location, String neighbourText, Version version) throws ScriptingErrorLog.SemanticErrorException {
        if(location instanceof NeighbourComplexLocation) {
            NeighbourComplexLocation<PropertyDrawEntity> neighbourLocation = (NeighbourComplexLocation<PropertyDrawEntity>) location;

            PropertyDrawEntity neighbour = neighbourLocation.element;
            if (neighbour.getNFToDraw(form, version) != propertyDraw.getNFToDraw(form, version)) {
                LM.getErrLog().emitNeighbourPropertyError(LM.getParser(), neighbourText, propertyDraw.getSID());
            }
        }
    }

    public void checkNeighbour(ComplexLocation<GroupObjectEntity> location) throws ScriptingErrorLog.SemanticErrorException {
        if(location instanceof NeighbourComplexLocation) {
            NeighbourComplexLocation<GroupObjectEntity> neighbourLocation = (NeighbourComplexLocation<GroupObjectEntity>) location;

            GroupObjectEntity neighbour = neighbourLocation.element;
            if (neighbour.isInTree()) {
                if (neighbourLocation.isAfter) {
                    if (!neighbour.equals(neighbour.treeGroup.getGroups().last()))
                        LM.getErrLog().emitGroupObjectInTreeAfterNotLastError(LM.getParser(), neighbour.getSID());
                } else {
                    if (!neighbour.equals(neighbour.treeGroup.getGroups().get(0)))
                        LM.getErrLog().emitGroupObjectInTreeBeforeNotFirstError(LM.getParser(), neighbour.getSID());
                }
            }
        }
    }


    private void checkParamCount(int size, int expectedSize) throws ScriptingErrorLog.SemanticErrorException {
        if (size != expectedSize)
            LM.getErrLog().emitParamCountError(LM.getParser(), expectedSize, size);
    }

    private void checkCustomClassParam(ObjectEntity param, String propertyName) throws ScriptingErrorLog.SemanticErrorException {
        checkCustomClassParam(param.baseClass, propertyName);
    }

    private void checkTimeSeriesParam(ObjectEntity param, String propertyName) throws ScriptingErrorLog.SemanticErrorException {
        checkTimeSeriesParam(param.baseClass, propertyName);
    }

    private void checkEqualParamClasses(ObjectEntity param1, ObjectEntity param2, String propertyName) throws ScriptingErrorLog.SemanticErrorException {
        checkEqualParamClasses(param1.baseClass, param2.baseClass, propertyName);
    }

    private void checkCustomClassParam(ValueClass cls, String propertyName) throws ScriptingErrorLog.SemanticErrorException {
        if (!(cls instanceof CustomClass)) {
            LM.getErrLog().emitCustomClassExpectedError(LM.getParser(), propertyName);
        }
    }

    private void checkTimeSeriesParam(ValueClass cls, String propertyName) throws ScriptingErrorLog.SemanticErrorException {
        if (!(cls instanceof TimeSeriesClass)) {
            LM.getErrLog().emitTimeSeriesExpectedError(LM.getParser(), propertyName);
        }
    }

    private void checkEqualParamClasses(ValueClass cls1, ValueClass cls2, String propertyName) throws ScriptingErrorLog.SemanticErrorException {
        if (!(BaseUtils.hashEquals(cls1, cls2))) {
            LM.getErrLog().emitEqualParamClassesExpectedError(LM.getParser(), propertyName);
        }
    }

    private <P extends PropertyInterface> void checkPropertyParameters(LAP<P, ?> property, ImOrderSet<ObjectEntity> mapping) throws ScriptingErrorLog.SemanticErrorException {
        ImMap<P, AndClassSet> map = property.listInterfaces.mapList(mapping).mapValues(ObjectEntity::getAndClassSet);

        if (!property.getActionOrProperty().isInInterface(map, true)) {
            LM.getErrLog().emitWrongPropertyParametersError(LM.getParser(), property.getActionOrProperty().getName());
        }
    }

    public void applyPropertyOptions(List<PropertyDrawEntity> properties, FormPropertyOptions commonOptions, List<FormPropertyOptions> options, Version version) throws ScriptingErrorLog.SemanticErrorException {
        ComplexLocation<PropertyDrawEntity> commonLocation = commonOptions.getLocation();
        boolean reverseList = commonLocation != null && commonLocation.isReverseList();

        for (int i = reverseList ? properties.size() - 1 : 0; (reverseList ? i >= 0 : i < properties.size()); i = reverseList ? i - 1 : i + 1) {
            PropertyDrawEntity propertyDraw = properties.get(i);
            FormPropertyOptions opt = options.get(i);

            applyPropertyOptions(propertyDraw, nvl(opt.getLocation(), commonLocation), nvl(opt.getNeighbourPropertyText(), commonOptions.getNeighbourPropertyText()), version);
        }
    }

    public void applyPropertyOptions(PropertyDrawEntity<?, ?> property, FormPropertyOptions commonOptions, FormPropertyOptions options, LocalizedString caption, Version version) throws ScriptingErrorLog.SemanticErrorException {
        options = commonOptions.overrideWith(options);

        if (caption != null)
            property.setCaption(caption, version);
        String appImage = options.getAppImage();
        if(appImage != null)
            property.setImage(appImage, version);

        FormPropertyOptions.Columns columns = options.getColumns();
        if (columns != null) {
            property.setColumnGroupObjects(columns.columnsName, SetFact.fromJavaOrderSet(columns.columns), form, version);
        }

        property.setPropertyExtra(options.getHeader(), PropertyDrawExtraType.CAPTION, version);
        property.setPropertyExtra(options.getFooter(), PropertyDrawExtraType.FOOTER, version);

        property.setPropertyExtra(options.getShowIf(), PropertyDrawExtraType.SHOWIF, version);

        if (options.formula != null) {
            property.setFormula(options.formula, version);
            property.setFormulaOperands(options.formulaOperands, version);
        }
        if (options.aggrFunc != null)
            property.setAggrFunc(options.aggrFunc, version);
        if (options.lastAggrColumns != null) {
            property.setLastAggrColumns(options.lastAggrColumns, version);
            property.setLastAggrDesc(options.lastAggrDesc, version);
        }
        if (options.pivotOrderColumns != null) {
            property.setPivotOrderColumns(options.pivotOrderColumns, version);
            property.setPivotOrderDesc(options.pivotOrderDesc, version);
        }

        if (options.getFormSessionScope() != null)
            property.setDefaultChangeEventScope(options.getFormSessionScope(), version);
        // APPLY: commit the change at the end of its session (commit-on-edit). combinable with any/no session scope - developer's responsibility.
        if (options.getApplyChange() != null)
            property.setApplyChange(options.getApplyChange(), version);

        if (options.getQuickFilterPropertyDraw() != null)
            property.setQuickFilterProperty(options.getQuickFilterPropertyDraw(), version);

        PropertyObjectEntity valueElementClassProperty = options.getValueElementClass();
        if(valueElementClassProperty != null) {
            property.setPropertyExtra(valueElementClassProperty, PropertyDrawExtraType.VALUEELEMENTCLASS, version);
        }

        PropertyObjectEntity backgroundProperty = options.getBackground();
        if (backgroundProperty != null && !((PropertyObjectEntity<?>)backgroundProperty).property.getType().equals(ColorClass.instance)) {
            property.setPropertyExtra(addGroundPropertyObject(backgroundProperty, true), PropertyDrawExtraType.BACKGROUND, version);
        } else {
            property.setPropertyExtra(backgroundProperty, PropertyDrawExtraType.BACKGROUND, version);
        }

        PropertyObjectEntity foregroundProperty = options.getForeground();
        if (foregroundProperty != null && !((PropertyObjectEntity<?>)foregroundProperty).property.getType().equals(ColorClass.instance)) {
            property.setPropertyExtra(addGroundPropertyObject(foregroundProperty, false), PropertyDrawExtraType.FOREGROUND, version);
        } else {
            property.setPropertyExtra(foregroundProperty, PropertyDrawExtraType.FOREGROUND, version);
        }

        PropertyObjectEntity imageProperty = options.getImage();
        if (imageProperty != null) {
            property.setImage(imageProperty, version);
        }

        PropertyObjectEntity disableIf = options.getDisableIf();
        PropertyObjectEntity readOnlyIf = options.getReadOnlyIf();
        if(disableIf != null || readOnlyIf != null) {
            property.setPropertyExtra(addReadonlyIfPropertyObject(disableIf, readOnlyIf), PropertyDrawExtraType.READONLYIF, version);
        }
        if (options.getViewType() != null) {
            property.setViewType(options.getViewType(), form, version);
        }
        String customRenderFunction = options.getCustomRenderFunction();
        if (customRenderFunction != null) {
            property.setCustom(customRenderFunction, version);
        }
        String select = options.getSelect(); // the selection, apart from who draws it
        if (select != null)
            property.setSelect(select, version);
        String customEditorFunction = options.getCustomEditorFunction();
        if (customEditorFunction != null) {
            property.setCustomChangeFunction(customEditorFunction, version);
        }
        String custom = options.getCustom(); // NOCUSTOM, the standard view, as `custom = NULL` gives it - after CUSTOM:
        if (custom != null)                  // given together, NOCUSTOM wins
            property.setCustom(custom, version);

        if (options.getToDraw() != null) {
            property.setToDraw(options.getToDraw(), form, version);
        }

        Boolean hintNoUpdate = options.getHintNoUpdate();
        if (hintNoUpdate != null && hintNoUpdate) {
            form.addHintsNoUpdate((Property) property.getInheritedProperty(), version);
        }

        Boolean hintTable = options.getHintTable();
        if (hintTable != null && hintTable) {
            form.addHintsIncrementTable(version, (Property) property.getInheritedProperty());
        }

        Boolean optimisticAsync = options.getOptimisticAsync();
        if (optimisticAsync != null && optimisticAsync) {
            property.setOptimisticAsync(true, version);
        }

        Boolean isSelector = options.getSelector();
        boolean hasSelector = isSelector != null && isSelector;
        if (hasSelector)
            property.setSelectorAction(new PropertyDrawEntity.SelectorAction(property), version);

        Map<String, ActionObjectEntity> eventActions = options.getEventActions();
        if (eventActions != null)
            for (Map.Entry<String, ActionObjectEntity> e : eventActions.entrySet())
                property.setEventAction(e.getKey(), e.getValue(), version);

        List<Pair<ActionObjectEntity, Boolean>> formChangeEventActions = options.getFormChangeEventActions();
        if (formChangeEventActions != null) {
            for (Pair<ActionObjectEntity, Boolean> entry : formChangeEventActions) {
                form.addActionsOnEvent(new FormChangeEvent(property, entry.second), version, entry.first);
            }
        }

        OrderedMap<String, LocalizedString> contextMenuBindings = options.getContextMenuBindings();
        if (contextMenuBindings != null) {
            for (int i = 0; i < contextMenuBindings.size(); ++i) {
                property.setContextMenuAction(contextMenuBindings.getKey(i), contextMenuBindings.getValue(i), version);
            }
        }

        Map<KeyStroke, String> keyBindings = options.getKeyBindings();
        if (keyBindings != null) {
            for (KeyStroke key : keyBindings.keySet()) {
                property.setKeyAction(key, keyBindings.get(key), version);
            }
        }
        
        PropertyEditType editType = options.getEditType();
        if (editType != null)
            property.setEditType(editType, version);

        String eventID = options.getEventId();
        if (eventID != null)
            property.setEventID(eventID, version);

        String integrationSID = options.getIntegrationSID();
        if (integrationSID != null)
            property.setIntegrationSID(integrationSID, version);
        
        String groupName = options.getGroupName();
        Group group = (groupName == null ? null : LM.findGroup(groupName));
        if(group != null)
            property.setGroup(group, form, version);

        Boolean attr = options.getAttr();
        if(attr != null)
            property.setAttr(attr, version);

        Boolean extNull = options.getExtNull();
        if(extNull != null)
            property.setExtNull(extNull, version);

        Boolean descending = options.getDescending();
        if(descending != null) {
            checkOrder(property);
            if (nvl(options.getFixedOrder(), false)) {
                if (!property.isStaticProperty()) // an action
                    LM.getErrLog().emitFixedActionError(LM.getParser(), property.getSID(), "order");
                form.removeDefaultOrder(property, version); // it would go before the fixed one
                form.putFixedOrder(property.getOrder(), descending, version);
            } else {
                if (property.isStaticProperty())
                    form.removeFixedOrder(property.getOrder(), version); // it would be back once the user takes theirs off
                form.putDefaultOrder(property, descending, version);
            }
        }

        Boolean pivotColumn = options.getPivotColumn();
        if(pivotColumn != null && pivotColumn)
            form.addPivotColumn(property, version);
        Boolean pivotRow = options.getPivotRow();
        if(pivotRow != null && pivotRow)
            form.addPivotRow(property, version);
        Boolean pivotMeasure = options.getPivotMeasure();
        if(pivotMeasure != null && pivotMeasure)
            form.addPivotMeasure(property, version);

        Boolean sticky = options.getSticky();
        if(sticky != null)
            property.setSticky(sticky, version);
        Boolean sync = options.getSync();
        if(sync != null)
            property.setSync(sync, version);

        PropertyObjectEntity propertyCustomOptions = options.getPropertyCustomOptions();
        if(propertyCustomOptions != null && ((PropertyObjectEntity<?>)propertyCustomOptions).property.getType().equals(JSONClass.instance))
            property.setPropertyExtra(propertyCustomOptions, PropertyDrawExtraType.PROPERTY_CUSTOM_OPTIONS, version);

        Boolean filter = options.getFilter();
        if(filter != null && filter) {
            checkUserFilter(property, version);
            form.addUserFilter(property, version);
        }

        ComplexLocation<PropertyDrawEntity> location = options.getLocation();
    }

    public void applyPropertyOptions(PropertyDrawEntity<?, ?> property, ComplexLocation<PropertyDrawEntity> location, String neighbourPropertyText, Version version) throws ScriptingErrorLog.SemanticErrorException {
        if(location != null) {
            form.movePropertyDraw(property, location, version);

            // has to be later than applyPropertyOptions (because it uses getPropertyExtra)
            checkNeighbour((PropertyDrawEntity<?, ?>) property, location, neighbourPropertyText, version);
        }
    }

    private <A extends PropertyInterface, B extends PropertyInterface, C extends PropertyInterface> PropertyObjectEntity addReadonlyIfPropertyObject(PropertyObjectEntity<A> disableIf, PropertyObjectEntity<B> readOnlyIf) {

        ImSet<ObjectEntity> allObjects = SetFact.EMPTY();
        if (disableIf != null) {
            allObjects = allObjects.merge(disableIf.mapping.valuesSet());
        }
        if(readOnlyIf != null) {
            allObjects = allObjects.merge(readOnlyIf.mapping.valuesSet());
        }

        ImRevMap<ObjectEntity, C> objectInterfaces = (ImRevMap<ObjectEntity, C>) allObjects.mapRevValues(UnionProperty.genInterface);

        MList<CalcCase<C>> mListCases = ListFact.mList();
        if(disableIf != null) {
            mListCases.add(new CalcCase<>(disableIf.getImplement(objectInterfaces), PropertyFact.createTTrue()));
        }
        if(readOnlyIf != null) {
            mListCases.add(new CalcCase<>(readOnlyIf.getImplement(objectInterfaces), PropertyFact.createTFalse()));
        }

        return PropertyFact.createCaseProperty(objectInterfaces.valuesSet(), false, mListCases.immutableList()).mapEntityObjects(objectInterfaces.reverse());
    }

    private <P extends PropertyInterface, C extends PropertyInterface> PropertyObjectEntity addGroundPropertyObject(PropertyObjectEntity<P> groundProperty, boolean back) {
        LP<C> defaultColorProp = back ? LM.baseLM.defaultOverrideBackgroundColor : LM.baseLM.defaultOverrideForegroundColor;
        return PropertyFact.createAnd(groundProperty.property.interfaces, // default IF property()
                defaultColorProp.getImplement(), groundProperty.property.getImplement()).mapEntityObjects(groundProperty.mapping);
    }

    // a property of the form a statement on it names (FORM), as formPropertyDrawSelector writes it : found by sid, named
    // by name in the error
    public PropertyDrawEntity getPropertyDraw(String sid, String name, Version version) throws ScriptingErrorLog.SemanticErrorException {
        return getPropertyDraw(LM, form, sid, name, version, false);
    }

    public static PropertyDrawEntity getPropertyDraw(ScriptingLogicsModule LM, FormEntity form, String sid, String name, Version version, boolean allowRead) throws ScriptingErrorLog.SemanticErrorException {
        PropertyDrawEntity property = form.getNFPropertyDraw(sid, version, allowRead);
        if (property == null) {
            LM.getErrLog().emitPropertyNotFoundError(LM.getParser(), name);
        }
        return property;
    }

    public void checkScriptedFilter(ScriptingLogicsModule.PropertyDrawOrPropertyExpr property) throws ScriptingErrorLog.SemanticErrorException {
        if (nvl(property.fixed, true)) {
            if (property.propertyDraw != null) {
                if (!property.propertyDraw.isStaticProperty()) // an action on the form
                    LM.getErrLog().emitFixedActionError(LM.getParser(), property.propertyDraw.getSID(), "filter");
            } else if (property.propertyExpr.getLP() == null) // a bare object
                LM.getErrLog().emitObjectFilterError(LM.getParser(), property.mapping.single());
            if (property.propertyDraw != null ? property.propertyDraw.getStaticActionOrProperty().mapping.isEmpty() : property.mapping.isEmpty())
                LM.getErrLog().emitFixedFilterWithoutObjectsError(LM.getParser(), null);
        } else if (property.propertyDraw != null)
            checkUserFilter(property.propertyDraw, LM.getVersion());
    }

    private void checkUserFilter(PropertyDrawEntity<?, ?> property, Version version) throws ScriptingErrorLog.SemanticErrorException {
        checkUserFilter(LM, form, property, version);
    }

    // the user filters are kept by object groups, and one by a property belongs to the group the property is drawn in
    public static void checkUserFilter(ScriptingLogicsModule LM, FormEntity form, PropertyDrawEntity<?, ?> property, Version version) throws ScriptingErrorLog.SemanticErrorException {
        if (property.getNFToDraw(form, version) == null)
            LM.getErrLog().emitUserFilterWithoutGroupError(LM.getParser(), property.getSID());
    }

    public void checkScriptedOrder(ScriptingLogicsModule.PropertyDrawOrPropertyExpr property) throws ScriptingErrorLog.SemanticErrorException {
        if (nvl(property.fixed, false) && property.propertyDraw != null && !property.propertyDraw.isStaticProperty()) // an action on the form
            LM.getErrLog().emitFixedActionError(LM.getParser(), property.propertyDraw.getSID(), "order");
        if (property.propertyDraw != null)
            checkOrder(property.propertyDraw);
        else if (property.mapping.isEmpty())
            LM.getErrLog().emitOrderWithoutObjectsError(LM.getParser());
    }

    private void checkOrder(PropertyDrawEntity<?, ?> property) throws ScriptingErrorLog.SemanticErrorException {
        if (property.getStaticActionOrProperty().getObjectInstances().isEmpty())
            LM.getErrLog().emitOrderWithoutObjectsError(LM.getParser());
    }

    public void addScriptedFilters(List<ScriptingLogicsModule.PropertyDrawOrPropertyExpr> properties, Version version) throws ScriptingErrorLog.SemanticErrorException {
        for (ScriptingLogicsModule.PropertyDrawOrPropertyExpr property : properties) {
            if (nvl(property.fixed, true)) {
                if (property.propertyDraw != null) {
                    form.addFixedFilter(new FilterEntity<>(property.propertyDraw.getAssertStaticProperty(), true), version);
                } else {
                    ImOrderSet<ObjectEntity> mappingObjects = getMappingObjects(property.mapping);
                    checkPropertyParameters(property.propertyExpr.getLP(), mappingObjects);
                    form.addFixedFilter(new FilterEntity(form.addPropertyObject(property.propertyExpr.getLP(), mappingObjects), true), version);
                }
            } else {
                if (property.propertyDraw != null) {
                    form.addUserFilter(property.propertyDraw, version);
                } else {
                    LM.getErrLog().emitUnableToResolveUserFilterPropertyError(LM.getParser());
                }
            }
        }
    }

    public void addScriptedHints(boolean isHintNoUpdate, List<ScriptingLogicsModule.NamedPropertyUsage> propUsages, Version version) throws ScriptingErrorLog.SemanticErrorException {
        LP[] properties = new LP[propUsages.size()];
        for (int i = 0; i < propUsages.size(); i++) {
            properties[i] = LM.findLPByPropertyUsage(propUsages.get(i));
        }

        if (isHintNoUpdate) {
            form.addHintsNoUpdate(version, properties);
        } else {
            form.addHintsIncrementTable(version, properties);
        }
    }

    public void addScriptedRegularFilterGroup(String sid, boolean noNull, List<RegularFilterInfo> filters, boolean extend, Version version) throws ScriptingErrorLog.SemanticErrorException {
        RegularFilterGroupEntity filterGroup = form.getNFRegularFilterGroup(sid, version);
        if (extend) {
            if (filterGroup == null)
                LM.getErrLog().emitFilterGroupNotFoundError(LM.getParser(), sid);
        } else {
            if (filterGroup != null)
                LM.getErrLog().emitAlreadyDefinedError(LM.getParser(), "filter group", sid);
            filterGroup = new RegularFilterGroupEntity(form.genID, sid);
            filterGroup.setDefaultFilterIndex(noNull ? 0 : -1, version);
        }

        assert filterGroup != null;
        filterGroup.setNoNull(noNull, version);
        addRegularFilters(filterGroup, filters, version, extend);
        if (!extend)
            form.addRegularFilterGroup(filterGroup, version);
    }

    public void addRegularFilters(RegularFilterGroupEntity filterGroup, List<RegularFilterInfo> filters, Version version, boolean extend) throws ScriptingErrorLog.SemanticErrorException {
        for (RegularFilterInfo info : filters) {

            InputBindingEvent keyInputEvent = KeyStrokeConverter.parseInputBindingEvent(info.keyEvent, false);
            if (info.keyEvent != null && keyInputEvent != null && keyInputEvent.inputEvent != null && ((KeyInputEvent)keyInputEvent.inputEvent).keyStroke == null) {
                LM.getErrLog().emitWrongKeyStrokeFormatError(LM.getParser(), info.keyEvent);
            }

            InputBindingEvent mouseInputEvent = KeyStrokeConverter.parseInputBindingEvent(info.mouseEvent, true);

            ImOrderSet<ObjectEntity> mappingObjects = getMappingObjects(info.mapping);
            checkPropertyParameters(info.property, mappingObjects);
            if (mappingObjects.isEmpty())
                LM.getErrLog().emitFilterWithoutObjectsError(LM.getParser(), filterGroup.getSID(), info.caption.toString());
            RegularFilterEntity filter = new RegularFilterEntity(form.genID, null,
                    new FilterEntity(form.addPropertyObject(info.property, mappingObjects), true),
                    info.caption, info.script, keyInputEvent, info.showKey, mouseInputEvent, info.showMouse);
            filterGroup.addFilter(filter, info.isDefault, version);
            if (extend) {
                FormView richDesign = form.view;
                if (richDesign != null)
                    richDesign.addRegularFilter(filterGroup, filter, version);
            }
        }
    }

    public void addScriptedFormEvents(List<ActionObjectEntity> actions, List<FormServerEvent> types, List<Boolean> replaces, Version version) throws ScriptingErrorLog.SemanticErrorException {
        assert actions.size() == types.size();
        for (int i = 0; i < actions.size(); i++) {
            FormServerEvent eventType = types.get(i);
            if (eventType instanceof FormChangeEvent && ((FormChangeEvent) eventType).before == null) {
                PropertyDrawEntity propertyDrawEntity = ((FormChangeEvent) eventType).propertyDrawEntity;
                propertyDrawEntity.setEventAction(ServerResponse.CHANGE, actions.get(i), version);
            } else {
                Boolean replace = replaces.get(i);
                if(replace == null)
                    replace = eventType == FormEventType.QUERYCLOSE || eventType == FormEventType.QUERYOK;
                form.addActionsOnEvent(eventType, replace, version, actions.get(i));
            }
        }
    }

    public PropertyObjectEntity addPropertyObject(ScriptingLogicsModule.AbstractFormPropertyUsage property) throws ScriptingErrorLog.SemanticErrorException {
        return addPropertyObject(LM, form, property);
    }

    public static PropertyObjectEntity addPropertyObject(ScriptingLogicsModule LM, FormEntity form, ScriptingLogicsModule.AbstractFormPropertyUsage property) throws ScriptingErrorLog.SemanticErrorException {
        MappedActionOrProperty prop = LM.getPropertyWithMapping(form, property, null);
        return form.addPropertyObject((LP)prop.property, prop.mapping);
    }

    public ActionObjectEntity addActionObject(ScriptingLogicsModule.AbstractFormActionUsage property) throws ScriptingErrorLog.SemanticErrorException {
        MappedActionOrProperty prop = LM.getPropertyWithMapping(form, property, null);
        return form.addPropertyObject((LA)prop.property, prop.mapping);
    }

    @Deprecated //deprecated since 7.0, use addScriptedFilters (FILTERS USER)
    public void addScriptedUserFilters(List<PropertyDrawEntity> properties, Version version) throws ScriptingErrorLog.SemanticErrorException {
        for (PropertyDrawEntity<?, ?> property : properties) {
            checkUserFilter(property, version);
            form.addUserFilter(property, version);
        }
    }

    public void addScriptedDefaultOrder(List<ScriptingLogicsModule.PropertyDrawOrPropertyExpr> properties, List<Boolean> orders,
                                        boolean first, Version version) throws ScriptingErrorLog.SemanticErrorException {
        if (first) {
            for (int i = properties.size() - 1; i >= 0; --i) {
                addScriptedDefaultOrder(properties.get(i), orders.get(i), true, version);
            }
        } else {
            for (int i = 0; i < properties.size(); ++i) {
                addScriptedDefaultOrder(properties.get(i), orders.get(i), false, version);
            }
        }
    }

    private void addScriptedDefaultOrder(ScriptingLogicsModule.PropertyDrawOrPropertyExpr property, Boolean order, boolean first,
                                         Version version) throws ScriptingErrorLog.SemanticErrorException {
        boolean explicitFixed = property.fixed != null && property.fixed;
        PropertyDrawEntity propertyDraw = explicitFixed ? null : property.propertyDraw;
        if (explicitFixed || (property.fixed == null && propertyDraw == null)) {
            if (property.propertyDraw != null) {
                form.putFixedOrder(property.propertyDraw.getOrder(), order, first, version);
            } else {
                // checkSingleParam: a bare object orders by its own value
                PropertyObjectEntity<?> fixedOrderProperty = form.addPropertyObject(LM.checkSingleParam(property.propertyExpr).getLP(), getMappingObjects(property.mapping));
                form.putFixedOrder(fixedOrderProperty, order, first, version);
            }
        } else if (propertyDraw != null) {
            form.putUserOrder(propertyDraw, order, first, version);
        } else {
            LM.getErrLog().emitUnableToResolveUserOrderPropertyError(LM.getParser());
        }
    }

    public PropertyDrawEntity getUserPropertyDraw(ImOrderSet<String> mapping, ScriptingLogicsModule.LPWithParams property, ScriptingLogicsModule.LPTrivialLA trivialLA,
                                                  ScriptingLogicsModule.LPCompoundID compoundID, Version version) throws ScriptingErrorLog.SemanticErrorException {

        if (trivialLA != null) {
            PropertyDrawEntity propertyDraw = form.getNFPropertyDraw(trivialLA.action.usage.property.name, trivialLA.action.mapping, version);
            if (propertyDraw == null && trivialLA.error != null) // the usage didn't resolve globally either (e.g. an ambiguous name) - throwing that deferred error
                throw trivialLA.error;
            if (propertyDraw == null && property == null) // a call of an action, which is no expression
                LM.getErrLog().emitActionNotOnFormError(LM.getParser(), trivialLA.action.usage.property.name + "(" + String.join(", ", trivialLA.action.mapping) + ")");
            return propertyDraw;
        }
        if (compoundID != null) {
            PropertyDrawEntity propertyDraw = form.getNFPropertyDraw(compoundID.name, version);
            if (propertyDraw == null && compoundID.error != null) { // neither an object of the form nor the name of a property on it
                List<String> namesWithObjects = new ArrayList<>();
                for (PropertyDrawEntity formProperty : form.getNFPropertyDrawsIt(version))
                    if (compoundID.name.equals(PropertyDrawEntity.getDefaultIntegrationSID(formProperty.getSID())))
                        namesWithObjects.add(formProperty.getSID());
                LM.getErrLog().emitNotFormPropertyError(LM.getParser(), compoundID.name, namesWithObjects);
            }
            return propertyDraw;
        }
        if (property != null && property.getLP() != null && property.getLP().getActionOrProperty().getName() != null) {
            return form.getNFPropertyDraw(property.getLP().getActionOrProperty().getName(), mapping.toJavaList(), version);
        }
        return null;
    }

    public void addPivotOptions(List<Pair<String, PivotOptions>> pivotOptionsList, List<List<PropertyDrawEntityOrPivotColumn>> pivotColumns,
                                List<List<PropertyDrawEntityOrPivotColumn>> pivotRows, List<PropertyDrawEntity> pivotMeasures, Version version) {
        for(Pair<String, PivotOptions> entry : pivotOptionsList) {
            GroupObjectEntity groupObject = form.getNFGroupObject(entry.first, version);
            if (groupObject != null) {
                groupObject.setPivotOptions(entry.second, version);
            }
        }
        form.addPivotColumns(pivotColumns, version);
        form.addPivotRows(pivotRows, version);
        form.addPivotMeasures(pivotMeasures, version);
    }

    public void setAsDialogForm(String className, String objectID, Version version) throws ScriptingErrorLog.SemanticErrorException {
        findCustomClassForFormSetup(className).setDialogForm(form, getObjectEntity(objectID), version);
    }

    public void setAsEditForm(String className, String objectID, Version version) throws ScriptingErrorLog.SemanticErrorException {
        findCustomClassForFormSetup(className).setEditForm(form, getObjectEntity(objectID), version);
    }

    public void setLocalAsync(boolean localAsync, Version version) {
        form.setLocalAsync(localAsync, version);
    }

    private CustomClass findCustomClassForFormSetup(String className) throws ScriptingErrorLog.SemanticErrorException {
        ValueClass valueClass = LM.findClass(className);
        if (!(valueClass instanceof CustomClass)) {
            LM.getErrLog().emitBuiltInClassFormSetupError(LM.getParser(), className);
        }

        return (CustomClass) valueClass;
    }

    public static List<ScriptingLogicsModule.TypedParameter> getTypedObjectsNames(ScriptingLogicsModule LM, FormEntity form, Version version) {
        return getTypedObjectsNames(LM, form, version, false);
    }

    public static List<ScriptingLogicsModule.TypedParameter> getTypedObjectsNames(ScriptingLogicsModule LM, FormEntity form, Version version, boolean allowRead) {
        List<ValueClass> classes = new ArrayList<>();
        List<String> objNames = form.getNFObjectsNamesAndClasses(classes, version, allowRead);
        List<ScriptingLogicsModule.TypedParameter> typedObjects = new ArrayList<>();
        for (int i = 0; i < classes.size(); ++i) {
            typedObjects.add(LM.new TypedParameter(classes.get(i), objNames.get(i)));
        }
        return typedObjects;
    }
    public List<ScriptingLogicsModule.TypedParameter> getTypedObjectsNames(Version version) {
        return getTypedObjectsNames(LM, form, version);
    }
    
    public static class RegularFilterInfo {
        LocalizedString caption;
        String keyEvent;
        boolean showKey;
        String mouseEvent;
        boolean showMouse;
        LP property;
        ImOrderSet<String> mapping;
        String script;
        boolean isDefault;

        public RegularFilterInfo(LocalizedString caption, String keyEvent, boolean showKey, String mouseEvent, boolean showMouse,
                                 LP property, ImOrderSet<String> mapping, String script, boolean isDefault) {
            this.caption = caption;
            this.keyEvent = keyEvent;
            this.showKey = showKey;
            this.mouseEvent = mouseEvent;
            this.showMouse = showMouse;
            this.property = property;
            this.mapping = mapping;
            this.script = script;
            this.isDefault = isDefault;
        }
    }
}

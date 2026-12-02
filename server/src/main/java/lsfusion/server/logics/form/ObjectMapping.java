package lsfusion.server.logics.form;

import lsfusion.base.BaseUtils;
import lsfusion.base.Pair;
import lsfusion.base.col.ListFact;
import lsfusion.base.col.MapFact;
import lsfusion.base.col.SetFact;
import lsfusion.base.col.interfaces.immutable.ImList;
import lsfusion.base.col.interfaces.immutable.ImMap;
import lsfusion.base.col.interfaces.immutable.ImOrderSet;
import lsfusion.base.col.interfaces.immutable.ImRevMap;
import lsfusion.base.col.interfaces.mutable.MMap;
import lsfusion.base.col.interfaces.mutable.MRevMap;
import lsfusion.base.col.interfaces.mutable.add.MAddExclMap;
import lsfusion.base.lambda.set.SFunctionSet;
import lsfusion.server.base.version.Version;
import lsfusion.server.base.version.impl.changes.NFCopy;
import lsfusion.server.base.version.interfaces.*;
import lsfusion.server.logics.form.interactive.MappingInterface;
import lsfusion.server.logics.form.interactive.ServerIdentityObject;
import lsfusion.server.logics.form.interactive.design.ComponentView;
import lsfusion.server.logics.form.interactive.design.ContainerView;
import lsfusion.server.logics.form.interactive.design.FormView;
import lsfusion.server.logics.form.struct.FormEntity;
import lsfusion.server.logics.form.struct.IdentityEntity;
import lsfusion.server.logics.form.struct.filter.RegularFilterGroupEntity;
import lsfusion.server.logics.form.struct.object.ObjectEntity;
import lsfusion.server.logics.form.struct.property.PropertyDrawEntity;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;

public class ObjectMapping {
    private Version version; // form map version

    public final boolean extend;

    public final FormEntity addForm; // old
    public final ImRevMap<ServerIdentityObject, ServerIdentityObject> addObjects; // new -> old, entities (groups (and maybe objects), property, regular filters) + containers without parent

    public final String renameForm; // new
    public final ImRevMap<ServerIdentityObject, String> renameObjects; // new -> name, entities (groups (and maybe objects), property, regular filters) + containers without parent

    private final Set<ServerIdentityObject> copied = new HashSet<>();

    public static Pair<ImRevMap<ServerIdentityObject, ServerIdentityObject>, ImRevMap<ServerIdentityObject, String>> getImplicitAddAndRename(boolean extend, Version version, FormEntity addForm, FormEntity form,
                                                                                                                                             Map<String, String> objectsMapping, Map<String, String> propertiesMapping,
                                                                                                                                             Map<String, String> filterGroupsMapping, Map<String, String> componentsMapping) {
        MRevMap<ServerIdentityObject, ServerIdentityObject> mImplicitAdd = MapFact.mRevMap();
        MRevMap<ServerIdentityObject, String> mRename = MapFact.mRevMap();

        // the form added is read as it is, as in fillImplicitObjects : FORMS of a form of the logics in a code compiled while
        // the server runs finds it final
        if(objectsMapping !=null) {
            for (Map.Entry<String, String> mappingEntry : objectsMapping.entrySet()) {
                ObjectEntity addFormObject = addForm.getNFObject(mappingEntry.getValue(), version, true);
                ObjectEntity formObject = form.getNFObject(mappingEntry.getKey(), version);
                if(formObject != null)
                    mImplicitAdd.revAdd(addFormObject, formObject);
                else
                    mRename.revAdd(addFormObject, mappingEntry.getKey());
            }
        }

        if(propertiesMapping !=null) {
            for (Map.Entry<String, String> mappingEntry : propertiesMapping.entrySet()) {
                PropertyDrawEntity addFormProperty = addForm.getNFPropertyDraw(mappingEntry.getValue(), version, true);
                PropertyDrawEntity formProperty = form.getNFPropertyDraw(mappingEntry.getKey(), version);
                if(formProperty != null)
                    mImplicitAdd.revAdd(addFormProperty, formProperty);
                else
                    mRename.revAdd(addFormProperty, mappingEntry.getKey());
            }
        }

        if(filterGroupsMapping !=null) {
            for (Map.Entry<String, String> mappingEntry : filterGroupsMapping.entrySet()) {
                RegularFilterGroupEntity addFormFilterGroup = addForm.getNFRegularFilterGroup(mappingEntry.getValue(), version, true);
                RegularFilterGroupEntity formFilterGroup = form.getNFRegularFilterGroup(mappingEntry.getKey(), version);
                if(formFilterGroup != null)
                    mImplicitAdd.revAdd(addFormFilterGroup, formFilterGroup);
                else
                    mRename.revAdd(addFormFilterGroup, mappingEntry.getKey());
            }
        }

        if(componentsMapping !=null) {
            for (Map.Entry<String, String> mappingEntry : componentsMapping.entrySet()) {
                ComponentView addFormComponent = addForm.view.getComponentBySID(mappingEntry.getValue(), version, true);
                ComponentView formComponent = form.view.getComponentBySID(mappingEntry.getKey(), version);
                if(formComponent != null)
                    mImplicitAdd.revAdd(addFormComponent, formComponent);
                else
                    mRename.revAdd(addFormComponent, mappingEntry.getKey());
            }
        }

        if (extend) {
            if (objectsMapping == null)
                fillImplicitObjects(addForm, form, (fm, allowRead) -> fm.getNFObjectsIt(version, allowRead), IdentityEntity::getSID, mImplicitAdd);
            if (propertiesMapping == null)
                fillImplicitObjects(addForm, form, (fm, allowRead) -> BaseUtils.filterIterable(fm.getNFPropertyDrawsIt(version, allowRead), (SFunctionSet<PropertyDrawEntity>) pd -> pd.addParent == null), IdentityEntity::getSID, mImplicitAdd);
            if (filterGroupsMapping == null)
                fillImplicitObjects(addForm, form, (fm, allowRead) -> fm.getNFRegularFilterGroupsIt(version, allowRead), IdentityEntity::getSID, mImplicitAdd);
            if (componentsMapping == null)
                fillImplicitObjects(addForm, form, (fm, allowRead) -> BaseUtils.filterIterable(((FormView<?>) fm.view).getNFComponentsIt(version, allowRead), (SFunctionSet<ComponentView>) element -> element instanceof ContainerView && ((ContainerView<?>) element).addParent == null), ComponentView::getSID, mImplicitAdd);
        }

        return new Pair<>(mImplicitAdd.immutableRev(), mRename.immutableRev());
    }

    private static <T extends ServerIdentityObject> void fillImplicitObjects(FormEntity addForm, FormEntity form, BiFunction<FormEntity, Boolean, Iterable<T>> iterable, Function<T, String> getSID, MRevMap<ServerIdentityObject, ServerIdentityObject> mImplicitAdd) {
        MMap<String, ImList<T>> mAddObjects = MapFact.mMap(ListFact.addMergeList());
        for(T object : iterable.apply(addForm, true))
            mAddObjects.add(getSID.apply(object), ListFact.singleton(object));
        ImMap<String, ImList<T>> addObjects = mAddObjects.immutable();
        MMap<String, ImList<T>> mObjects = MapFact.mMap(ListFact.addMergeList());
        for(T object : iterable.apply(form, false))
            mObjects.add(getSID.apply(object), ListFact.singleton(object));
        ImMap<String, ImList<T>> objects = mObjects.immutable();
        for(int i = 0, size = objects.size(); i < size; i++) {
            ImList<T> addedList = addObjects.get(objects.getKey(i));
            if(addedList != null) {
                ImList<T> list = objects.getValue(i);
                for (int j = 0, sizeL = BaseUtils.min(list.size(), addedList.size()); j < sizeL; j++)
                    mImplicitAdd.revAdd(addedList.get(j), list.get(j));
            }
        }
    }

    private <T extends ServerIdentityObject<T, AP>, AP extends ServerIdentityObject<AP, ?>> T getAdd(T object) {
        assert !copied.contains(object);

        AP addParent = object.getAddParent(this);
        if(addParent != null) {
            AP recAddParent = (AP) getAdd((T) addParent); // actually T is AP but there is a recursive generics
            if(recAddParent != null)
                return object.getAddChild(recAddParent, this); // assert not null
            return null;
        }

        T addObject = (T) addObjects.get(object);
        if(addObject != null)
            return addObject;

        if(object instanceof FormEntity)
            return (T) addForm;

        return null;
    }

    public ObjectMapping(FormEntity addForm, FormEntity form, String renameForm, Map<String, String> objectsMapping, Map<String, String> propertiesMapping,
                         Map<String, String> filterGroupsMapping, Map<String, String> componentsMapping, boolean extend, Version version) {
        this.extend = extend;

        this.version = version;

        Pair<ImRevMap<ServerIdentityObject, ServerIdentityObject>, ImRevMap<ServerIdentityObject, String>> implicitAddAndRename = getImplicitAddAndRename(extend, version, form, addForm, objectsMapping, propertiesMapping, filterGroupsMapping, componentsMapping);
        this.addForm = addForm;
        this.addObjects = implicitAddAndRename.first;

        this.renameForm = renameForm;
        this.renameObjects = implicitAddAndRename.second;
    }

    public int id() {
        return addForm.genID.id();
    }

    // identity get

    private final MAddExclMap<ServerIdentityObject, ServerIdentityObject> objectsMap = MapFact.mAddExclMap();
    private final Set<ServerIdentityObject> recursionGuard = SetFact.mAddRemoveSet();

    private ServerIdentityObject add;
    public <T extends ServerIdentityObject<T, AP>, AP extends ServerIdentityObject<AP, ?>> void put(T object, T mapped) {
        if(add != null) {
            mapped = (T) add;
            add = null;
        } else
            copied.add(mapped);
        objectsMap.exclAdd(object, mapped);
    }
    public <T extends ServerIdentityObject<T, AP>, AP extends ServerIdentityObject<AP, ?>> T getFinal(T object) {
        return (T) objectsMap.get(object);
    }
    public <T extends ServerIdentityObject<T, AP>, AP extends ServerIdentityObject<AP, ?>> T getIdentity(T object) {
        // the lookup too on the form's monitor : the map is a plain one, and a copy is put into it by its constructor
        // (ServerIdentityObject), before it is made - a lookup off the monitor could read the map in the middle of a write
        // or get a copy half made
        synchronized (addForm) {
            T result = (T) objectsMap.get(object);
            if(result != null)
                return result;

            result = getAdd(object);

            if(result != null) {
                // it's tricky here, we need to call copy anyway to force cascade "get" calls (to register NF collections in related add objects before they get finalized)
                // the logics that any object can be obtained with NF* (and it will flush gets), or with direct links (and for that we need call get with that trick / hack)
                add = result;
                object.copy(this); // it addes to objectsMap in the constructor for the recursive links
            }

            boolean copy = result == null;
            if (copy) {
                result = object.copy(this);

                result.rename(object, this);
            }

            if(extend || copy) { // we don't want formApply, etc. to be moved to other forms
                // have to be here not in constructor to have all NF fields initialized
                result.extend(object, this);
            }

            result.add(object, this);
            return result;
        }
    }

    // non identity get

    public FormEntity.ExProperty get(FormEntity.ExProperty key) {
        return new FormEntity.ExProperty(key, this);
    }

    // change methods

    // static setter
    public <M extends MappingInterface<M>> M get(M from) {
        if(from == null)
            return null;

        return from.get(this);
    }
    public <M1 extends MappingInterface<M1>, M2 extends MappingInterface<M2>> ImMap<M1, M2> get(ImMap<M1, M2> from) {
        if(from == null)
            return null;

        return from.mapKeyValues(this::get, this::get);
    }
    public <M1, M2 extends MappingInterface<M2>> ImMap<M1, M2> gets(ImMap<M1, M2> from) {
        return from.mapValues(this::get);
    }
    public <M1 extends MappingInterface<M1>, M2> ImMap<M1, M2> getks(ImMap<M1, M2> from) {
        return from.mapKeys(this::get);
    }
    public <M1, M2 extends MappingInterface<M2>> ImRevMap<M1, M2> gets(ImRevMap<M1, M2> from) {
        return from.mapRevValues((M2 value) -> get(value));
    }
    public <M extends MappingInterface<M>> ImOrderSet<M> get(ImOrderSet<M> from) {
        return from.mapOrderSetValues(this::get);
    }
    public <M extends MappingInterface<M>> ImList<M> get(ImList<M> from) {
        if(from == null)
            return null;

        return from.mapListValues(this::get);
    }

    public <X> void sets(NFProperty<X> to, NFProperty<X> from) {
        assert to != from;
        to.set(from, p -> p, version);
    }

    public <T, X> void sets(ImMap<T, NFProperty<X>> to, ImMap<T, NFProperty<X>> from) {
        assert to != from;
        to.iterate((key, prop) -> sets(prop, from.get(key)));
    }

    public <X> void set(NFProperty<X> to, NFProperty<X> from, NFCopy.Map<X> mapper) {
        assert to != from;
        to.set(from, mapper, version);
    }

    public <K, V> void adds(NFOrderMap<K, V> to, NFOrderMap<K, V> from) {
        assert to != from;
        to.add(from, p -> p, version);
    }

    public <K, V> void adds(NFMap<K, V> to, NFMap<K, V> from) {
        assert to != from;
        to.add(from, p -> p, version);
    }

    public <M extends MappingInterface<M>> void set(NFProperty<M> to, NFProperty<M> from) {
        assert to != from;
        to.set(from, this::get, version);
    }

    public <X extends MappingInterface<X>> void seto(NFProperty<ImOrderSet<X>> to, NFProperty<ImOrderSet<X>> from) {
        assert to != from;
        to.set(from, p -> p != null ? p.mapOrderSetValues(this::get) : null, version);
    }

    public <X extends MappingInterface<X>> void setl(NFProperty<ImList<X>> to, NFProperty<ImList<X>> from) {
        assert to != from;
        to.set(from, p -> p != null ? p.mapItListValues(this::get) : null, version);
    }

    public <M1 extends MappingInterface<M1>, M2 extends MappingInterface<M2>> void setm(NFProperty<ImMap<M1, M2>> to, NFProperty<ImMap<M1, M2>> from) {
        assert to != from;
        to.set(from, p -> p != null ? get(p) : null, version);
    }

    // collections

    public <M> void adds(NFSet<M> to, NFSet<M> from) {
        assert to != from;
        to.add(from, p -> p, version);
    }
    public <M extends MappingInterface<M>> void add(NFSet<M> to, NFSet<M> from) {
        assert to != from;
        to.add(from, this::get, version);
    }
    public <M extends MappingInterface<M>> void add(NFList<M> to, NFList<M> from) {
        assert to != from;
        to.add(from, this::get, version);
    }
    public <M extends MappingInterface<M>> void add(NFOrderSet<M> to, NFOrderSet<M> from) {
        assert to != from;
        to.add(from, this::get, version);
    }
    public <M extends MappingInterface<M>> void addl(NFOrderSet<ImList<M>> to, NFOrderSet<ImList<M>> from) {
        assert to != from;
        to.add(from, prop -> prop.mapItListValues(this::get), version);
    }
    public <M extends MappingInterface<M>> void add(NFComplexOrderSet<M> to, NFComplexOrderSet<M> from) {
        assert to != from;
        to.add(from, this::get, version);
    }
    public <M, V extends MappingInterface<V>> void add(NFMap<M, V> to, NFMap<M, V> from) {
        assert to != from;
        to.add(from, this::get, version);
    }
    public <M extends MappingInterface<M>, V> void add(NFOrderMap<M, V> to, NFOrderMap<M, V> from) {
        assert to != from;
        to.add(from, this::get, version);
    }
}

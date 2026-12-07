package lsfusion.gwt.client.form.object;

import lsfusion.gwt.client.classes.GType;

// the types of a form's objects by their ids (GForm): what a row's key writes their values by
// (GGroupObjectValue.toKeyString), and what its group reads them back by (fromKeyString) - one scheme
public interface GObjectTypes {

    GType getObjectType(int id);
}

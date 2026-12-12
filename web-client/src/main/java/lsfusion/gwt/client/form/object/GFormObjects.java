package lsfusion.gwt.client.form.object;

// a form's objects by their ids (GForm): what a row's key writes their values by - their types -
// (GGroupObjectValue.toKeyString), which its group reads them back by (fromKeyString) - one scheme
// ... and what a row gives their values by - their names - (GGroupObjectValue.writeObjectValues)
public interface GFormObjects {

    GObject getObject(int id);
}

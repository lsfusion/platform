package lsfusion.gwt.client.form.object;

import java.io.Serializable;

// an object of a custom class given by its id alone - a row the client has not read, which the page's tool names by its
// key (GFormController.readRow): the server finds the row in the request that takes it (RemoteForm.deserializeRowKeysValues)
public class GObjectId implements Serializable {
    public long id;

    @SuppressWarnings("UnusedDeclaration")
    public GObjectId() {
    }

    public GObjectId(long id) {
        this.id = id;
    }
}

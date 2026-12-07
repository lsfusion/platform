package lsfusion.gwt.client.form.object;

import java.io.Serializable;

// an object of a row the client has not read, which the page's tool names by its key (GFormController.readRow): its value
// as the key gives it - of a custom class its id, of a built-in class the value itself -, the server finding the row in
// the request that takes it (RemoteForm.deserializeRowKeysValues), an object of a custom class with its class
public class GUnreadObject implements Serializable {
    public Serializable value;

    @SuppressWarnings("UnusedDeclaration")
    public GUnreadObject() {
    }

    public GUnreadObject(Serializable value) {
        this.value = value;
    }
}

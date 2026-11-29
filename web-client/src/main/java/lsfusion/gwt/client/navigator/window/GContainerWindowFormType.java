package lsfusion.gwt.client.navigator.window;

// IN a container of the form in context. Compared by value, as the docked type is: an async placeholder and the form
// that arrives for it each carry their own copy
public class GContainerWindowFormType implements GWindowFormType {

    Integer inContainerId; // never null

    @SuppressWarnings("unused")
    public GContainerWindowFormType() {
    }

    public GContainerWindowFormType(Integer inContainerId) {
        this.inContainerId = inContainerId;
    }

    public Integer getInContainerId() {
        return inContainerId;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof GContainerWindowFormType && inContainerId.equals(((GContainerWindowFormType) o).inContainerId);
    }

    @Override
    public int hashCode() {
        return inContainerId.hashCode();
    }
}

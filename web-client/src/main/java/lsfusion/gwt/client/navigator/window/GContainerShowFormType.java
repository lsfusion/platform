package lsfusion.gwt.client.navigator.window;

// IN a container. Compared by value, as its window type is: a form that closes and in the same answer shows a form IN
// the container it is in leaves that container to the form shown (FormsController.openForm's hidden handler)
public class GContainerShowFormType implements GShowFormType {

    public Integer inContainerId; // never null

    @SuppressWarnings("unused")
    public GContainerShowFormType() {
    }

    public GContainerShowFormType(Integer inContainerId) {
        this.inContainerId = inContainerId;
    }

    @Override
    public boolean isWindow() {
        return false;
    }

    @Override
    public GWindowFormType getWindowType() {
        return new GContainerWindowFormType(inContainerId);
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof GContainerShowFormType && inContainerId.equals(((GContainerShowFormType) o).inContainerId);
    }

    @Override
    public int hashCode() {
        return inContainerId.hashCode();
    }
}

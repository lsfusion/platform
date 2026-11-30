package lsfusion.server.logics.form.open.interactive;

import lsfusion.interop.form.ClientContainerShowFormType;
import lsfusion.interop.form.ShowFormType;

// a form shown IN a container: the one the code names, as getShowFormType builds it, then the one the form in context has
// (FormEntity.getInContainer), whose id the client gets (ClientContainerShowFormType)
public class ContainerShowFormType implements ShowFormType {

    public final ContainerWindowFormType windowType;

    public ContainerShowFormType(ContainerWindowFormType windowType) {
        this.windowType = windowType;
    }

    @Override
    public ContainerWindowFormType getWindowType() {
        return windowType;
    }

    public ClientContainerShowFormType getClientType() {
        return new ClientContainerShowFormType(windowType.container.getID());
    }
}

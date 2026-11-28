package lsfusion.interop.form;

public class ClientContainerShowFormType implements ShowFormType {

    public Integer inContainerId;

    public ClientContainerShowFormType(Integer inContainerId) {
        this.inContainerId = inContainerId;
    }

    @Override
    public WindowFormType getWindowType() {
        return new ClientContainerWindowFormType(inContainerId);
    }
}
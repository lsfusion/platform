package lsfusion.server.logics.form.open.interactive;

import lsfusion.interop.form.WindowFormType;
import lsfusion.server.logics.form.interactive.design.ComponentView;

import java.io.DataOutputStream;
import java.io.IOException;

// SHOW / DIALOG ... IN a container: the container the code names, and, in a form, the one that form has of it
// (FormEntity.getInContainer). The client gets its id (ClientContainerWindowFormType)
public class ContainerWindowFormType implements WindowFormType {

    public final ComponentView container;

    public ContainerWindowFormType(ComponentView container) {
        this.container = container;
    }

    @Override
    public byte getType() {
        return 0;
    }

    @Override
    public void serialize(DataOutputStream outStream) throws IOException {
        serializeType(outStream);
        outStream.writeInt(container.getID());
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof ContainerWindowFormType && container.equals(((ContainerWindowFormType) o).container);
    }

    @Override
    public int hashCode() {
        return container.hashCode();
    }
}

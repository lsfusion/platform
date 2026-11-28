package lsfusion.interop.form;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public class ClientContainerWindowFormType implements WindowFormType {

    public Integer inContainerId;

    public ClientContainerWindowFormType(Integer inContainerId) {
        this.inContainerId = inContainerId;
    }

    public Integer getInContainerId() {
        return inContainerId;
    }

    @Override
    public byte getType() {
        return 0;
    }

    @Override
    public void serialize(DataOutputStream outStream) throws IOException {
        serializeType(outStream);
        outStream.writeInt(inContainerId);
    }

    public static ClientContainerWindowFormType deserialize(DataInputStream inStream) throws IOException {
        return new ClientContainerWindowFormType(inStream.readInt());
    }
}
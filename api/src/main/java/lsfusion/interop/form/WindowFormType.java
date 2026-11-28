package lsfusion.interop.form;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public interface WindowFormType {

    default boolean isModal() {
        return false;
    }

    default boolean isEditing() {
        return false;
    }

    byte getType();

    void serialize(DataOutputStream outStream) throws IOException;

    default void serializeType(DataOutputStream outStream) throws IOException {
        outStream.writeByte(getType());
    }

    static WindowFormType deserialize(DataInputStream inStream) throws IOException {
        int type = inStream.readByte();
        if (type == 0) {
            return ClientContainerWindowFormType.deserialize(inStream);
        } else if (type == 2) {
            return DockedWindowFormType.deserialize(inStream);
        } else {
            return ModalityWindowFormType.deserialize(type);
        }
    }
}

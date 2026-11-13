package lsfusion.gwt.client.form.property;

import lsfusion.gwt.client.form.design.GComponent;

public class GForegroundReader extends GExtraAttributeReader {

    public GForegroundReader(){}

    public GForegroundReader(int readerID, int groupObjectID) {
        super(readerID, groupObjectID, "FOREGROUND");
    }

    @Override
    public String getAttributeField() { return "foreground"; }
    @Override
    public GAttributeConverter getAttributeConverter() { return GAttributeConverter.COLOR; }
    @Override
    public String getStaticAttribute(GComponent owner) { return ((GPropertyDraw) owner).getForeground(); } // the design colour, which a delivered value overrides
}

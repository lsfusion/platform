package lsfusion.gwt.client.form.property;

import lsfusion.gwt.client.form.design.GComponent;

public class GBackgroundReader extends GExtraAttributeReader {

    public GBackgroundReader(){}

    public GBackgroundReader(int readerID, int groupObjectID) {
        super(readerID, groupObjectID, "BACKGROUND");
    }

    @Override
    public String getAttributeField() { return "background"; }
    @Override
    public GAttributeConverter getAttributeConverter() { return GAttributeConverter.COLOR; }
    @Override
    public String getStaticAttribute(GComponent owner) { return ((GPropertyDraw) owner).getBackground(); } // the design colour, which a delivered value overrides
}

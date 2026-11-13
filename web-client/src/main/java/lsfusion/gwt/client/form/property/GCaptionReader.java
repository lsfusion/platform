package lsfusion.gwt.client.form.property;

import lsfusion.gwt.client.form.design.GComponent;

public class GCaptionReader extends GExtraLabelReader {

    public GCaptionReader(){}

    public GCaptionReader(int readerID, int groupObjectID) {
        super(readerID, groupObjectID, "CAPTION");
    }

    @Override
    public String getAttributeField() { return "caption"; }
    @Override
    public GAttributeConverter getAttributeConverter() { return GAttributeConverter.CAPTION; }
    @Override
    public boolean isColumnAttribute(GPropertyDraw draw) { return true; } // the column header
    @Override
    public String getStaticAttribute(GComponent owner) { return owner.getStaticCaption(); }
}

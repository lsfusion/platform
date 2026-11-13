package lsfusion.gwt.client.form.property;

public class GFooterReader extends GExtraLabelReader {
    public GFooterReader(){}

    public GFooterReader(int readerID, int groupObjectID) {
        super(readerID, groupObjectID, "FOOTER");
    }

    @Override
    public String getAttributeField() { return "footer"; }
    @Override
    public GAttributeConverter getAttributeConverter() { return GAttributeConverter.FOOTER; }
    @Override
    public boolean isColumnAttribute(GPropertyDraw draw) { return true; } // the column footer (no static design fallback)
}

package lsfusion.server.logics.form.stat.print.design;

import net.sf.jasperreports.engine.JRBand;
import net.sf.jasperreports.engine.JRElement;
import net.sf.jasperreports.engine.design.*;
import net.sf.jasperreports.engine.type.PositionTypeEnum;
import net.sf.jasperreports.engine.type.SplitTypeEnum;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static lsfusion.interop.form.print.ReportConstants.rowPropertyName;

public abstract class ReportLayout {
    public static class ReportFieldJasperElement { 
        public JRDesignTextField caption;
        public JRDesignElement designField;
        public JRDesignTextField footer;
        
        public ReportFieldJasperElement(JRDesignTextField caption, JRDesignElement designField, JRDesignTextField footer) {
            this.caption = caption;
            this.designField = designField;
            this.footer = footer;
        }
    }
    
    protected int rowHeight;
    
    public ReportLayout(int rowHeight) {
        this.rowHeight = rowHeight;            
    }

    protected List<ReportDrawField> reportFields = new ArrayList<>();
    protected Map<ReportDrawField, ReportFieldJasperElement> designFields = new HashMap<>();

    public void add(ReportDrawField reportField, JRDesignTextField caption, JRDesignElement text, JRDesignTextField footer) {
        reportFields.add(reportField);
        designFields.put(reportField, new ReportFieldJasperElement(caption, text, footer));
    }

    public int doLayout(int pageWidth) {
        int rowCount = AbstractRowLayout.doLayout(reportFields, pageWidth);

        for (ReportDrawField reportField : reportFields) {
            designFields.get(reportField).caption.setX(reportField.left);
            designFields.get(reportField).caption.setY(reportField.row * rowHeight);
            designFields.get(reportField).caption.setWidth(reportField.width);
            designFields.get(reportField).caption.setHeight(rowHeight);

            designFields.get(reportField).designField.setX(reportField.left);
            designFields.get(reportField).designField.setY(reportField.row * rowHeight);
            designFields.get(reportField).designField.setWidth(reportField.width);
            designFields.get(reportField).designField.setHeight(rowHeight);

            if (designFields.get(reportField).footer != null) {
                designFields.get(reportField).footer.setX(reportField.left);
                designFields.get(reportField).footer.setY(reportField.row * rowHeight);
                designFields.get(reportField).footer.setWidth(reportField.width);
                designFields.get(reportField).footer.setHeight(rowHeight);
            }
        }

        return rowCount;
    }

    // each of several rows is a group of its own, so that its cells stretch to the tallest of them (see ReportUtils.createTextField):
    // stretched to the height of the band, they pushed the next row out of it, where nothing is printed
    protected void layoutRows(JRDesignBand band, int rowCount, int pageWidth) {
        if (rowCount > 1) {
            JRElement[] cells = band.getElements();
            for (int row = 0; row < rowCount; row++) {
                int y = row * rowHeight;
                if (row > 0)
                    band.addElement(createRowSeparator(y, pageWidth));

                JRDesignElementGroup rowGroup = new JRDesignElementGroup();
                for (JRElement cell : cells)
                    if (cell.getY() == y)
                        rowGroup.addElement(band.removeElement((JRDesignElement) cell));
                setRowName(rowGroup, row);
                band.addElementGroup(rowGroup);
            }
        }
        band.setHeight(rowCount * rowHeight);
    }

    // the same in all the bands of the layout, another one in the other layouts of the design
    protected void setRowName(JRDesignElementGroup cells, int row) {
        String rowName = reportFields.get(0).sID + ":" + row;
        for (JRElement cell : cells.getElements())
            cell.getPropertiesMap().setProperty(rowPropertyName, rowName);
    }

    // never printed, moves the whole next row down at once: a stretched cell moves only what is right under it, and what is moved
    // after its text is measured is lost at the end of a page. Not a line, which gets a height when a saved design is read
    private static JRDesignElement createRowSeparator(int y, int pageWidth) {
        JRDesignRectangle separator = new JRDesignRectangle();
        separator.setY(y);
        separator.setWidth(pageWidth);
        separator.setPositionType(PositionTypeEnum.FLOAT);
        separator.setPrintWhenExpression(ReportUtils.createExpression("false", Boolean.class));
        separator.getPropertiesMap().setProperty(rowPropertyName, "separator"); // nothing is hidden there, so it keeps its width
        return separator;
    }

    public static abstract class BandSection {
        public abstract void setBand(JRBand band);
    }

    public static abstract class MultipleBandSection extends BandSection {
        public void setBand(JRBand band) {
            addBand(band);
        }

        public abstract void addBand(JRBand band);
    }
}

class ReportDetailLayout extends ReportLayout {

    private JRDesignBand pageHeadBand;
    private JRDesignBand detailBand;
    private JRDesignBand columnFooterBand;
    private boolean hasFooter;

    public ReportDetailLayout(JasperDesign design, int rowHeight) {
        super(rowHeight);
        
        // убрать из заголовка страницы заголовок detail?
        pageHeadBand = new JRDesignBand();
        design.setPageHeader(pageHeadBand);

        detailBand = new JRDesignBand();

        ((JRDesignSection)design.getDetailSection()).addBand(detailBand);

        columnFooterBand = new JRDesignBand();
        design.setColumnFooter(columnFooterBand);
    }

    @Override
    public void add(ReportDrawField reportField, JRDesignTextField caption, JRDesignElement text, JRDesignTextField footer) {
        super.add(reportField, caption, text, footer);

        pageHeadBand.addElement(caption);
        detailBand.addElement(text);
        if (footer != null) {
            hasFooter = true;
            columnFooterBand.addElement(footer);
        }
    }

    @Override
    public int doLayout(int pageWidth) {
        int rowCount = super.doLayout(pageWidth);

        layoutRows(pageHeadBand, rowCount, pageWidth);
        layoutRows(detailBand, rowCount, pageWidth);
        layoutRows(columnFooterBand, hasFooter ? rowCount : 0, pageWidth);

        return rowCount;
    }
}

abstract class ReportGroupLayout extends ReportLayout {
    public ReportGroupLayout(int rowHeight) {
        super(rowHeight);
    }

    // a group is cut apart from the rows under it (see ReportGenerator.transformDesign) even if it takes one row. The details in one
    // row have no name: what is added by hand to a saved design, such as the total of a column, is cut together with them
    @Override
    protected void layoutRows(JRDesignBand band, int rowCount, int pageWidth) {
        super.layoutRows(band, rowCount, pageWidth);

        if (rowCount == 1) // each of several rows has its name already
            setRowName(band, 0);
    }
}

class ReportGroupRowLayout extends ReportGroupLayout {

    protected JRDesignBand groupBand;

    public ReportGroupRowLayout(BandSection section, int rowHeight) {
        super(rowHeight);

        groupBand = new JRDesignBand();
        groupBand.setSplitType(SplitTypeEnum.PREVENT);
        section.setBand(groupBand);
    }

    @Override
    public void add(ReportDrawField reportField, JRDesignTextField caption, JRDesignElement text, JRDesignTextField footer) {
        super.add(reportField, caption, text, footer);

        groupBand.addElement(caption);
        groupBand.addElement(text);
    }

    private static class ReportDrawFieldWithCaption implements AbstractRowLayoutElement {
        private ReportDrawField field;
        
        public ReportDrawFieldWithCaption(ReportDrawField field) {
            this.field = field;    
        }
        
        @Override
        public int getMinimumWidth() {
            return field.getMinimumWidth() + field.getCaptionWidth();    
        }

        @Override
        public int getPreferredWidth() {
            return field.getPreferredWidth() + field.getCaptionWidth();
        }

        @Override
        public void setLeft(int left) {
            field.setLeft(left);
        }

        @Override
        public void setWidth(int width) {
            field.setWidth(width);
        }

        @Override
        public void setRow(int row) {
            field.setRow(row);
        }
    }
    
    @Override
    public int doLayout(int pageWidth) {
        List<ReportDrawFieldWithCaption> fields = new ArrayList<>();
        for (ReportDrawField reportField : reportFields) {
            fields.add(new ReportDrawFieldWithCaption(reportField));
        }

        int rowCount = AbstractRowLayout.doLayout(fields, pageWidth);

        for (ReportDrawFieldWithCaption reportFieldWithCaption : fields) {
            ReportDrawField reportField = reportFieldWithCaption.field;
            int captionWidth = reportField.getCaptionWidth();
            if (reportFieldWithCaption.getMinimumWidth() > reportField.width) // a caption longer than the page has to leave a place for the value
                captionWidth = Math.min(captionWidth, reportField.width - Math.min(reportField.getPreferredWidth(), reportField.width / 2));
            designFields.get(reportField).caption.setX(reportField.left);
            designFields.get(reportField).caption.setY(reportField.row * rowHeight);
            designFields.get(reportField).caption.setWidth(captionWidth);
            designFields.get(reportField).caption.setHeight(rowHeight);

            designFields.get(reportField).designField.setX(captionWidth + reportField.left);
            designFields.get(reportField).designField.setY(reportField.row * rowHeight);
            designFields.get(reportField).designField.setWidth(reportField.width - captionWidth);
            designFields.get(reportField).designField.setHeight(rowHeight);
        }

        layoutRows(groupBand, rowCount, pageWidth);
        return rowCount;
    }
}

class ReportGroupColumnLayout extends ReportGroupLayout {

    protected JRDesignBand captionGroupBand;
    protected JRDesignBand textGroupBand;

    public ReportGroupColumnLayout(MultipleBandSection designSection, int rowHeight) {
        super(rowHeight);

        captionGroupBand = new JRDesignBand();
        captionGroupBand.setSplitType(SplitTypeEnum.PREVENT);
        designSection.addBand(captionGroupBand);

        textGroupBand = new JRDesignBand();
        textGroupBand.setSplitType(SplitTypeEnum.PREVENT);
        designSection.addBand(textGroupBand);
    }

    @Override
    public void add(ReportDrawField reportField, JRDesignTextField caption, JRDesignElement text, JRDesignTextField footer) {
        super.add(reportField, caption, text, footer);

        captionGroupBand.addElement(caption);
        textGroupBand.addElement(text);
    }

    @Override
    public int doLayout(int pageWidth) {
        int rowCount = super.doLayout(pageWidth);

        layoutRows(captionGroupBand, rowCount, pageWidth);
        layoutRows(textGroupBand, rowCount, pageWidth);

        return rowCount;
    }
}



package lsfusion.server.logics.form.stat.print.design;

import lsfusion.base.BaseUtils;
import lsfusion.base.col.SetFact;
import lsfusion.base.col.interfaces.immutable.ImList;
import lsfusion.base.col.interfaces.immutable.ImMap;
import lsfusion.base.col.interfaces.immutable.ImOrderMap;
import lsfusion.base.col.interfaces.immutable.ImOrderSet;
import lsfusion.interop.form.design.FontInfo;
import lsfusion.interop.form.print.FormPrintType;
import lsfusion.interop.form.print.ReportConstants;
import lsfusion.interop.form.print.ReportFieldExtraType;
import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.logics.BaseLogicsModule;
import lsfusion.server.logics.action.session.DataSession;
import lsfusion.server.logics.form.interactive.design.FormView;
import lsfusion.server.logics.form.stat.StaticDataGenerator;
import lsfusion.server.logics.form.stat.StaticPropertyData;
import lsfusion.server.logics.form.stat.print.FormReportInterface;
import lsfusion.server.logics.form.struct.object.GroupObjectEntity;
import lsfusion.server.logics.form.struct.object.ObjectEntity;
import lsfusion.server.logics.form.struct.property.PropertyDrawEntity;
import lsfusion.server.logics.form.struct.property.PropertyReaderEntity;
import lsfusion.server.physics.admin.Settings;
import lsfusion.server.physics.admin.log.ServerLoggers;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.design.*;
import net.sf.jasperreports.engine.type.*;

import javax.swing.*;
import java.awt.*;
import java.io.InputStream;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static lsfusion.interop.form.print.ReportConstants.*;
import static lsfusion.server.logics.form.stat.GroupObjectHierarchy.ReportNode;

public class ReportDesignGenerator {
    private StaticDataGenerator.ReportHierarchy hierarchy;
    private FormReportInterface formInterface;
    private FormView formView;

    private StaticPropertyData<PropertyReaderEntity> propData; // null for a design to be saved
    private int getPropGroupColumnsCount(PropertyDrawEntity property) {
        if(propData == null)
            return 1;

        int maxColumns = 0;
        for(ImOrderSet<ImMap<ObjectEntity, Object>> row : propData.columnData.get(property).valueIt())
            maxColumns = BaseUtils.max(maxColumns, row.size());
        return maxColumns;
    }    
            
    private static final int defaultPageWidth = 842;  //
    private static final int defaultPageHeight = 595; // эти константы есть в JasperReports Ultimate Guide

    private static final int defaultPageMargin = 20;

    private int pageWidth;
    private int pageUsableWidth;
    private static final int neighboursGap = 5;

    private int rowHeight = 18;
    private static final int imageRowHeight = 50;
    private int charWidth = 8;
    private boolean toStretch = true;

    private int defaultTableFontSize = new JTable().getFont().getSize(); //as in UserPreferencesDialog
    
    private FormPrintType printType;
    
    private Map<GroupObjectEntity, ImList<ReportDrawField>> groupFields; // optimization
    
    private Map<ReportNode, JasperDesign> designs = new HashMap<>();

    public ReportDesignGenerator(FormView formView, StaticDataGenerator.ReportHierarchy hierarchy, FormPrintType printType, StaticPropertyData<PropertyReaderEntity> propData, FormReportInterface formInterface) {
        this.formView = formView;
        this.hierarchy = hierarchy;
        this.formInterface = formInterface;
        
        this.propData = propData;

        Map<GroupObjectEntity, ImList<ReportDrawField>> groupFields = new HashMap<>();
        for (ReportNode reportNode : hierarchy.reportHierarchy.getAllNodes())
            for (GroupObjectEntity group : reportNode.getGroupList())
                groupFields.put(group, setupColumnGroups(getReportDrawFields(group, hierarchy.hierarchy)));
        this.groupFields = groupFields;

        this.printType = printType;
        pageWidth = calculatePageWidth(printType);
        pageUsableWidth = pageWidth - defaultPageMargin * 2;
    }

    private int calculatePageWidth(FormPrintType printType) {
        int maxGroupWidth = defaultPageWidth;
        if(printType.ignorePagination()) {
            for (ImList<ReportDrawField> fields : groupFields.values()) {
                maxGroupWidth = Math.max(maxGroupWidth, calculateGroupPreferredWidth(fields));
            }
        }
        return maxGroupWidth;
    }

    public Map<ReportNode, JasperDesign> generate() throws JRException {
        try {
            BaseLogicsModule baseLM = ThreadLocalContext.getBaseLM();
            try(DataSession session = ThreadLocalContext.createSession()) {
                charWidth = (Integer) baseLM.reportCharWidth.read(session);
                rowHeight = (Integer) baseLM.reportRowHeight.read(session);
                toStretch = BaseUtils.nvl((Boolean) baseLM.reportToStretch.read(session), false);
            }
        } catch (SQLException | SQLHandledException e) {
            ServerLoggers.systemLogger.warn("Error when reading report parameters", e);
        }

        iterateChildReport(hierarchy.reportHierarchy.rootNode, true, true);

        return designs;
    }

    private JasperDesign iterateChildReport(ReportNode node, boolean isRoot, boolean isFirst) throws JRException {
        JasperDesign design = createJasperDesignObject(node, isRoot, !isFirst);
        createDesignGroups(design, node);        
        iterateChildReports(design, node);
        
        return design;
    }
    
    private void iterateChildReports(JasperDesign design, ReportNode node) throws JRException {
        List<ReportNode> children = hierarchy.reportHierarchy.getChildNodes(node);
        for (ReportNode childNode : children) {
            JasperDesign childDesign = iterateChildReport(childNode, false, (childNode == children.get(0)));

            addSubReportBand(design, childDesign, childNode.getID());
        }
    }

    private void addSubReportBand(JasperDesign design, JasperDesign childDesign, String childSID) throws JRException {
        JRDesignSubreport subReportElement = new JRDesignSubreport(childDesign);
        subReportElement.setStretchType(StretchTypeEnum.RELATIVE_TO_BAND_HEIGHT);
        addSubReportParameters(design, subReportElement, childSID);
        
        JRDesignBand detail = new JRDesignBand();
        detail.addElement(subReportElement);
        ((JRDesignSection)design.getDetailSection()).addBand(detail);
    }

    private ImList<ReportDrawField> getReportDrawFields(GroupObjectEntity group, StaticDataGenerator.Hierarchy hierarchy) {
        return formInterface.getUserOrder(group, hierarchy.getProperties(group)).filterOrder(this::isShown).mapListValues((PropertyDrawEntity prop) -> {
            ReportDrawField reportField = formView.get(prop).getReportDrawField(charWidth, getPropGroupColumnsCount(prop), propData != null ? propData.types.get(prop) : prop.getReaderType());

            Integer widthUser = formInterface.getUserWidth(prop);
            if (widthUser != null)
                reportField.setWidthUser(widthUser);

            String userPattern = formInterface.getUserPattern(prop);
            if(userPattern != null)
                reportField.pattern = userPattern;

            return reportField;
        }).filterList(reportField -> reportField.scale > 0); // a property in COLUMNS with no column in the data : ReportGenerator would remove the texts of its fields only, not its constant caption or its band
    }

    // not hidden by SHOWIF in all the rows and columns : ReportGenerator hides after the layout, and the texts of the fields only
    private boolean isShown(PropertyDrawEntity property) {
        PropertyReaderEntity showIf = property.getShowIfProp();
        if(showIf == null || propData == null || !Settings.get().isUseShowIfInReports())
            return true;

        ImMap<ImMap<ObjectEntity, Object>, Object> values = propData.data.get(showIf);
        return values.isEmpty() || !SetFact.onlyNulls(values.valueIt());
    }

    private static ImList<ReportDrawField> setupColumnGroups(ImList<ReportDrawField> fields) {
        // the fields of a group stand together, at the place of the first of them, as in the form's table
        ImOrderMap<Object, ImOrderSet<ReportDrawField>> columnGroups = fields.toOrderSet().mapOrderValues((ReportDrawField field) -> BaseUtils.<Object>nvl(field.columnGroupName, field)).groupOrderValues();
        for (ImOrderSet<ReportDrawField> columnGroup : columnGroups.valueIt()) {
            if (columnGroup.size() == 1) // has none to alternate with
                columnGroup.single().columnGroupName = null;
            else if (columnGroup.containsFn(field -> field.hasExtraType(ReportFieldExtraType.FOOTER)))
                for (ReportDrawField field : columnGroup) // the place that the footers of a group take is divided by the columns, so it has to be the place of the whole group
                    field.addExtraType(ReportFieldExtraType.FOOTER);
        }
        return columnGroups.keyOrderSet().groupMapOrder(columnGroups::get);
    }

    private int calculateGroupPreferredWidth(ImList<ReportDrawField> fields) {
        int width = 0;
        for (ReportDrawField field : fields) {
            width += field.getPreferredWidth();
        }
        return width;
    }

    private void createDesignGroups(final JasperDesign design, ReportNode node) throws JRException {
        List<GroupObjectEntity> groups = node.getGroupList();
        for (GroupObjectEntity group : groups) { // can be null for root report node
            ImList<ReportDrawField> drawFields = groupFields.get(group);

            // adding design fields
            if(group != null)
                for (ObjectEntity object : group.getObjects()) {
                    ReportDrawField objField = new ReportDrawField(object.getSID() + objectSuffix, "", charWidth);
                    object.getType().fillReportDrawField(objField);
                    addDesignField(design, objField);
                }

            boolean isDetail = hierarchy.reportHierarchy.isLeaf(node) && (group == groups.get(groups.size() - 1));
                
            // adding groups
            final JRDesignGroup designGroup;
            if(!isDetail && group != null)
                designGroup = addDesignGroup(design, group, "designGroup");
            else
                designGroup = null;

            // creating styles
            JRDesignStyle groupCellStyle = getGroupCellStype(node, group, groups);
            JRDesignStyle groupCaptionStyle = groupCellStyle;
            design.addStyle(groupCellStyle);

            // adding report fields
            if(!drawFields.isEmpty()) {

                for (ReportDrawField drawField : drawFields) {
                    if (isImageField(drawField)) {
                        rowHeight = imageRowHeight;
                        break;
                    }
                }

                // creating layouts
                ReportLayout reportLayout;
                if (isDetail) { // is detail
                    reportLayout = new ReportDetailLayout(design, rowHeight);
                } else {
                    ReportLayout.BandSection section;
                    if (group != null)
                        section = new ReportLayout.MultipleBandSection() {
                            public void addBand(JRBand band) {
                                ((JRDesignSection) designGroup.getGroupHeaderSection()).addBand(band);
                            }
                        };
                    else section = new ReportLayout.BandSection() {
                        public void setBand(JRBand band) {
                            design.setTitle(band);
                        }
                    };

                    if (section instanceof ReportLayout.MultipleBandSection && !isSimpleBand(drawFields)) {
                        reportLayout = new ReportGroupColumnLayout((ReportLayout.MultipleBandSection) section, rowHeight);
                    } else {
                        reportLayout = new ReportGroupRowLayout(section, rowHeight);
                    }
                }

                for (ReportDrawField reportField : drawFields)
                    addReportFieldToLayout(reportLayout, reportField, groupCaptionStyle, groupCellStyle);

                // layouting
                reportLayout.doLayout(pageUsableWidth);

                for (ReportDrawField propertyField : drawFields) {
                    addDesignField(design, propertyField);
                    addSupplementalDesignFields(design, propertyField);
                }
            }
        }
    }

    // fits pageUsableWidth and does not have column group objects
    private boolean isSimpleBand(ImList<ReportDrawField> drawFields) {
        int totalWidth = 0;
        for (ReportDrawField reportField : drawFields) {
            totalWidth += reportField.getCaptionWidth() + reportField.getPreferredWidth();
            if(totalWidth > pageUsableWidth)
                return false;
            if(reportField.hasColumnGroupObjects)
                return false;
        }
        return true;        
    }

    private JRDesignStyle getGroupCellStype(ReportNode node, GroupObjectEntity group, List<GroupObjectEntity> groups) {
        int groupIndex = groups.indexOf(group);
        JRDesignStyle groupCellStyle = DesignStyles.getGroupStyle(node.getGroupLevel() - groupIndex - 1, hierarchy.reportHierarchy.rootNode.getGroupLevel() - 1);
        
        FontInfo font = getFont(group);
        if (font != null) {
            groupCellStyle.setFontSize((float) (font.fontSize > 0 ? font.fontSize : defaultTableFontSize));
            groupCellStyle.setBold(font.isBold());
            groupCellStyle.setItalic(font.isItalic());
        }
        return groupCellStyle;
    }

    private FontInfo getFont(GroupObjectEntity group) {
        FontInfo font = formInterface.getUserFont(group);
        if (font == null && group != null) {
            font = formView.get(group).grid.getFont();
        }
        return font;
    }

    private void addSupplementalDesignFields(JasperDesign design, ReportDrawField field) throws JRException {
        for (ReportFieldExtraType type : ReportFieldExtraType.values()) {
            if (field.hasExtraType(type) || type == ReportFieldExtraType.HEADER && field.columnGroupName != null) { // the caption refers to it, see addReportFieldToLayout
                String fieldId = field.sID + type.getReportFieldNameSuffix();
                Class cls = field.getExtraTypeClass(type);
                addDesignField(design, fieldId, cls != null ? cls.getName() : null);
            }
        }
    }
    
    private void addReportFieldToLayout(ReportLayout layout, ReportDrawField reportField, JRDesignStyle captionStyle, JRDesignStyle style) {
        String headerText = ReportUtils.createFieldString(reportField.sID + headerSuffix);
        String designCaptionText;
        if (reportField.hasExtraType(ReportFieldExtraType.HEADER)) {
            designCaptionText = headerText;
        } else {
            designCaptionText = '"' + ReportUtils.escapeLineBreak(reportField.caption) + '"';
            if (reportField.columnGroupName != null) // stands over each of the alternating columns, as a header does: to be repeated for them it has to refer to a field with columns
                designCaptionText = headerText + " == null ? " + designCaptionText + " : " + headerText;
        }
        JRDesignExpression captionExpr = ReportUtils.createExpression(designCaptionText, reportField.getExtraTypeClass(ReportFieldExtraType.HEADER));
        JRDesignTextField captionField = ReportUtils.createTextField(captionStyle, captionExpr, toStretch);
        captionField.setHorizontalTextAlign(HorizontalTextAlignEnum.CENTER);
        captionField.setBlankWhenNull(true);
        captionField.setPositionType(PositionTypeEnum.FLOAT);
        captionField.setKey(reportField.columnGroupName);

        JRDesignExpression dataExpr = ReportUtils.createExpression(ReportUtils.createFieldString(reportField.sID), reportField.valueClass);

        JRDesignElement dataField;
        if(isImageField(reportField)) {
            JRDesignImage imageField = ReportUtils.createImageField(style, dataExpr);
            imageField.setHorizontalImageAlign(HorizontalImageAlignEnum.CENTER);
            dataField = imageField;
        } else {
            JRDesignTextField textField = ReportUtils.createTextField(style, dataExpr, toStretch);
            textField.setHorizontalTextAlign(reportField.alignment);
            textField.setBlankWhenNull(true);
            if(reportField.markupHtml) {
                textField.setMarkup(JRCommonText.MARKUP_HTML);
            }
            setPattern(textField, reportField.sID, reportField.valueClass, reportField.pattern);
            setBackground(textField, reportField);
            setForeground(textField, reportField);
            dataField = textField;
        }
        dataField.setPositionType(PositionTypeEnum.FLOAT);
        dataField.setKey(reportField.columnGroupName);

        JRDesignTextField footerField = null;
        if (reportField.hasExtraType(ReportFieldExtraType.FOOTER)) {
            String footerSID = reportField.sID + footerSuffix;
            Class footerClass = reportField.getExtraTypeClass(ReportFieldExtraType.FOOTER);
            JRDesignExpression footerExpr = ReportUtils.createExpression(ReportUtils.createFieldString(footerSID), footerClass);
            footerField = ReportUtils.createTextField(style, footerExpr, false); // the band of the footers has a fixed height: a stretched one pushed the one under it out
            footerField.setHorizontalTextAlign(reportField.alignment);
            footerField.setBlankWhenNull(true);
            footerField.setPositionType(PositionTypeEnum.FLOAT);
            footerField.setKey(reportField.columnGroupName);
            if (reportField.footerMarkupHtml) {
                footerField.setMarkup(JRCommonText.MARKUP_HTML);
            }
            setPattern(footerField, footerSID, footerClass, reportField.getFooterPattern());
        }

        layout.add(reportField, captionField, dataField, footerField);
    }

    private boolean isImageField(ReportDrawField reportField) {
        return reportField.valueClass == InputStream.class; //IMAGEFILE
    }

    private void setPattern(JRDesignTextField dataField, String fieldName, Class cls, String pattern) {
        if (pattern != null && needToFixExcelSeparatorProblem(pattern, cls)) {
            pattern = ReportUtils.createPatternExpressionForExcelSeparatorProblem(pattern, fieldName, cls);
            assert pattern != null;
            dataField.setPatternExpression(ReportUtils.createExpression(pattern, cls));
        } else {
            JRExpression convertedExpression = ReportUtils.createConvertExcelDateTimeExpression(printType, fieldName, cls, pattern);
            if (convertedExpression != null) {
                dataField.setExpression(convertedExpression);
            }
            dataField.setPattern(pattern);
        }
    }
    
    private boolean needToFixExcelSeparatorProblem(String pattern, Class cls) {
        if (printType == FormPrintType.XLS || printType == FormPrintType.XLSX) {
            return (cls == Double.class || cls == BigDecimal.class) && pattern.matches(ReportUtils.EXCEL_SEPARATOR_PROBLEM_REGEX);
        }
        return false;
    }
    
    private void setBackground(JRDesignTextField dataField, ReportDrawField reportField) {
        if (reportField.hasExtraType(ReportFieldExtraType.BACKGROUND)) {
            String designBackgroundText = String.format("\"#\" + net.sf.jasperreports.engine.util.JRColorUtil.getColorHexa(%s)",
                    ReportUtils.createFieldString(reportField.sID + backgroundSuffix));

            JRDesignPropertyExpression expr = ReportUtils.createPropertyExpression("net.sf.jasperreports.style.backcolor", designBackgroundText, Color.class);
            dataField.setMode(ModeEnum.OPAQUE);
            dataField.addPropertyExpression(expr);
        }
    }

    private void setForeground(JRDesignTextField dataField, ReportDrawField reportField) {
        if (reportField.hasExtraType(ReportFieldExtraType.FOREGROUND)) {
            String designForegroundText = String.format("\"#\" + net.sf.jasperreports.engine.util.JRColorUtil.getColorHexa(%s)",
                    ReportUtils.createFieldString(reportField.sID + foregroundSuffix));

            JRDesignPropertyExpression expr = ReportUtils.createPropertyExpression("net.sf.jasperreports.style.forecolor", designForegroundText, Color.class);
            dataField.addPropertyExpression(expr);
        }
    }
    
    private JRDesignGroup addDesignGroup(JasperDesign design, GroupObjectEntity group, String groupName) throws JRException {
        JRDesignGroup designGroup = new JRDesignGroup();
        
        String groupString = "";
        if(group != null) {
            for (ObjectEntity object : group.getOrderObjects()) {
                groupString = (groupString.length() == 0 ? "" : groupString + "+\" \"+") + "String.valueOf($F{" + object.getSID() + ".object})";
            }
            groupName = groupName + group.getID();
        }

        designGroup.setName(groupName);
        
        JRDesignExpression groupExpr = ReportUtils.createExpression(groupString, java.lang.String.class);
        designGroup.setExpression(groupExpr);

        design.addGroup(designGroup);

        return designGroup;
    }

    private JRDesignField addDesignField(JasperDesign design, ReportDrawField reportField) throws JRException {
        return addDesignField(design, reportField.sID, reportField.valueClass.getName());
    }

    private JRDesignField addDesignField(JasperDesign design, String id, String className) throws JRException {
        JRDesignField designField = ReportUtils.createField(id, className);
        design.addField(designField);
        return designField;
    }

    private static JRDesignExpression createParameterExpression(JasperDesign design, String sid, String suffix, Class cls) throws JRException {
        String parameter = sid + suffix;
        ReportUtils.addParameter(design, parameter, cls);
        return ReportUtils.createExpression(ReportUtils.createParamString(parameter), cls);        
    }
    private static void addSubReportParameters(JasperDesign design, JRDesignSubreport subReportElement, String sid) throws JRException {
        subReportElement.setExpression(createParameterExpression(design, sid, ReportConstants.reportSuffix, JasperReport.class));
        subReportElement.setDataSourceExpression(createParameterExpression(design, sid, ReportConstants.sourceSuffix, JRDataSource.class));
        subReportElement.setParametersMapExpression(createParameterExpression(design, sid, ReportConstants.paramsSuffix, Map.class));
    }

    private JasperDesign createJasperDesignObject(ReportNode node, boolean needMargin, boolean needTopMargin) throws JRException {
        JasperDesign design = new JasperDesign();
        design.setName(getNodeName(node));

        if(!needMargin) {
            design.setTopMargin(needTopMargin ? neighboursGap : 0);
            design.setBottomMargin(0);
            design.setLeftMargin(0);
            design.setRightMargin(0);
        }

        design.setPageWidth(pageWidth);
        design.setPageHeight(defaultPageHeight);

        design.setOrientation(OrientationEnum.LANDSCAPE);
        
        // properties for export to xls
        design.setProperty("net.sf.jasperreports.export.xls.print.page.width", String.valueOf(defaultPageWidth));
        design.setProperty("net.sf.jasperreports.export.xls.print.page.height", String.valueOf(defaultPageHeight));

        design.addStyle(DesignStyles.getDefaultStyle());
        designs.put(node, design);
        return design;
    }

    private String getNodeName(ReportNode node) {
        String nodeName = node.getName(formInterface.getFormEntity().getSID());
        return printType == FormPrintType.XLS || printType == FormPrintType.XLSX ?
                nodeName.replaceAll("[\\\\/*?:\\[\\],]", "_") : nodeName; //forbidden characters: /\*?:[],
    }
}

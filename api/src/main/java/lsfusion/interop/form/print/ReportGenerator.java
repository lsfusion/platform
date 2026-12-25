package lsfusion.interop.form.print;

import com.google.common.base.Throwables;
import lsfusion.base.*;
import lsfusion.base.classloader.RemoteClassLoader;
import lsfusion.base.classloader.WriteUsedClassLoader;
import lsfusion.base.file.IOUtils;
import lsfusion.base.file.RawFileData;
import lsfusion.interop.logics.remote.RemoteLogicsInterface;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.design.*;
import net.sf.jasperreports.engine.export.*;
import net.sf.jasperreports.engine.export.ooxml.JRDocxExporter;
import net.sf.jasperreports.engine.export.ooxml.JRXlsxExporter;
import net.sf.jasperreports.engine.fill.JRSwapFileVirtualizer;
import net.sf.jasperreports.engine.type.OrientationEnum;
import net.sf.jasperreports.engine.util.JRSwapFile;
import net.sf.jasperreports.engine.util.JRTextMeasurerUtil;
import net.sf.jasperreports.engine.util.MarkupProcessorFactory;
import net.sf.jasperreports.export.XlsReportConfiguration;
import net.sf.jasperreports.export.pdf.FontRecipient;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import javax.print.attribute.standard.MediaTray;
import javax.print.attribute.standard.Sides;
import java.awt.*;
import java.awt.font.TextAttribute;
import java.io.*;
import java.sql.Time;
import java.sql.Timestamp;
import java.text.AttributedCharacterIterator;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static lsfusion.interop.form.print.ReportConstants.*;

public class ReportGenerator {
    private final ReportGenerationData generationData;

    private String rootID;

    private Map<String, List<String>> hierarchy;
    private Map<String, JasperDesign> designs;
    
    private Map<String, ClientKeyData> keyData;
    private ClientPropertyData propData;    

    // Для того, чтобы в отчетах данные выводились по несколько раз, нужно создать в .jrxml файле parameter строкового типа
    // с таким именем, и в default value expression вписать имя field'а, который будет содержать количество копий,
    // в формате $F{fieldName} 
    private final String repeatPropertyFieldName = "REPORT_REPEAT_FIELD";

    public static final String SIDES_PROPERTY_NAME = "print-sides";
    public static final String TRAY_PROPERTY_NAME = "print-tray";
    public static final String SHEET_COLLATE_PROPERTY_NAME = "sheet-collate";

    public static final Map<String, Sides> SIDES_VALUES = new HashMap<>();
    public static final Map<String, MediaTray> TRAY_VALUES = new HashMap<>();

    private static final JasperReportsContext pdfContext = new SimpleJasperReportsContext(); // the default one with a measurer of its own
    
    public final JRSwapFileVirtualizer virtualizer;  
    
    static {
        SIDES_VALUES.put("one-sided", Sides.ONE_SIDED);
        SIDES_VALUES.put("two-sided-long-edge", Sides.TWO_SIDED_LONG_EDGE);
        SIDES_VALUES.put("two-sided-short-edge", Sides.TWO_SIDED_SHORT_EDGE);

        TRAY_VALUES.put("top", MediaTray.TOP);
        TRAY_VALUES.put("middle", MediaTray.MIDDLE);
        TRAY_VALUES.put("bottom", MediaTray.BOTTOM);
        TRAY_VALUES.put("envelope", MediaTray.ENVELOPE);
        TRAY_VALUES.put("manual", MediaTray.MANUAL);
        TRAY_VALUES.put("large-capacity", MediaTray.LARGE_CAPACITY);
        TRAY_VALUES.put("main", MediaTray.MAIN);
        TRAY_VALUES.put("side", MediaTray.SIDE);

        JRPropertiesUtil properties = JRPropertiesUtil.getInstance(DefaultJasperReportsContext.getInstance());
        properties.setProperty(MarkupProcessorFactory.PROPERTY_MARKUP_PROCESSOR_FACTORY_PREFIX + JRCommonText.MARKUP_HTML, ReportHTMLMarkupProcessorFactory.class.getName());
        properties.setProperty(JRPdfExporter.PDF_PRODUCER_FACTORY_PROPERTY, ReportPdfProducerFactory.class.getName());

        pdfContext.setProperty(JRTextMeasurerUtil.PROPERTY_TEXT_MEASURER_FACTORY + ".default", ReportTextMeasurerFactory.class.getName());
    }

    public ReportGenerator(ReportGenerationData generationData) {
        this.generationData = generationData;
        // Числовые значения 2048 и 1024 взяты из примеров, 40 было выбрано в результате тестирования
        this.virtualizer = new JRSwapFileVirtualizer(40, new JRSwapFile(System.getProperty("java.io.tmpdir"), 2048, 1024));
        JRVirtualizationHelper.setThreadVirtualizer(virtualizer);
    }

    public JasperPrint createReport(FormPrintType printType, RemoteLogicsInterface remoteLogics) throws ClassNotFoundException, IOException, JRException {
        Pair<String, Map<String, List<String>>> hpair = retrieveReportHierarchy(generationData.reportHierarchyData);
        rootID = hpair.first;
        hierarchy = hpair.second;

        designs = retrieveReportDesigns(generationData);

        Pair<Map<String, ClientKeyData>, ClientPropertyData> output = retrieveReportSources(generationData);        
        keyData = output.first;
        propData = output.second;

        transformDesigns(printType.ignorePagination());

        Map<String, Object> params = new HashMap<>();
//        // external classloader required for correct Jasper report generation on clients
        ClassLoader originalClassloader = null;
        if (remoteLogics != null) {
            originalClassloader = Thread.currentThread().getContextClassLoader();
            Thread.currentThread().setContextClassLoader(new WriteUsedClassLoader(retrieveClasses(generationData),
                    originalClassloader instanceof RemoteClassLoader ? originalClassloader.getParent() : originalClassloader, //not possible to do via parent because it is used in a load class and not in a find
                    remoteLogics));
        }

        JasperPrint print;
        try {
            iterateChildReport(rootID, params, virtualizer);

            JasperReport report = (JasperReport) params.get(rootID + ReportConstants.reportSuffix);
            ReportDataSource source = (ReportDataSource) params.get(rootID + ReportConstants.sourceSuffix);
            Map<String, Object> childParams = (Map<String, Object>) params.get(rootID + ReportConstants.paramsSuffix);

            if(generationData.jasperReportsGovernorMaxPages > 0) {
                report.setProperty("net.sf.jasperreports.governor.max.pages", String.valueOf(generationData.jasperReportsGovernorMaxPages));
                report.setProperty("net.sf.jasperreports.governor.max.pages.enabled", "true");
            }
            if(generationData.jasperReportsGovernorTimeout > 0) {
                report.setProperty("net.sf.jasperreports.governor.timeout", String.valueOf(generationData.jasperReportsGovernorTimeout));
                report.setProperty("net.sf.jasperreports.governor.timeout.enabled", "true");
            }

            print = JasperFillManager.getInstance(printType == FormPrintType.PDF ? pdfContext : DefaultJasperReportsContext.getInstance()).fill(report, childParams, source);
        } finally {
            if (remoteLogics != null)
                Thread.currentThread().setContextClassLoader(originalClassloader);
        }

        JasperDesign rootDesign = designs.get(rootID);
        print.setProperty(SIDES_PROPERTY_NAME, rootDesign.getProperty(SIDES_PROPERTY_NAME));
        print.setProperty(TRAY_PROPERTY_NAME, rootDesign.getProperty(TRAY_PROPERTY_NAME));
        print.setProperty(SHEET_COLLATE_PROPERTY_NAME, rootDesign.getProperty(SHEET_COLLATE_PROPERTY_NAME));

        return print;
    }

    private ReportDataSource iterateChildReport(String reportID, Map<String, Object> params, JRVirtualizer virtualizer) throws JRException {
        String repeatCountPropName = getRepeatCountPropName(reportID);
        ReportDataSource source = new ReportDataSource(keyData.get(reportID), propData, repeatCountPropName);

        Map<String, Object> childParams = new HashMap<>();
        iterateChildReports(source, reportID, childParams, virtualizer);

        JasperReport report = JasperCompileManager.compileReport(designs.get(reportID));

        params.put(reportID + ReportConstants.reportSuffix, report);
        params.put(reportID + ReportConstants.sourceSuffix, source);
        params.put(reportID + ReportConstants.paramsSuffix, childParams);
        params.put(JRParameter.REPORT_VIRTUALIZER, virtualizer);

        return source;        
    }
    
    private void iterateChildReports(ReportDataSource source, String parentID, Map<String, Object> params, JRVirtualizer virtualizer) throws JRException {
        for (String childID : hierarchy.get(parentID)) {
            ReportDataSource childSource = iterateChildReport(childID, params, virtualizer);
            
            source.addSubReportSource(childSource);
        }
    }

    private String getRepeatCountPropName(String reportID) {
        String propName = null;
        JRParameter parameter = designs.get(reportID).getParametersMap().get(repeatPropertyFieldName);
        if (parameter != null) {
            propName = parameter.getDefaultValueExpression().getText();
            if (propName != null) {
                propName = propName.replaceAll("\\s", "");
                if (propName.length() > 4) {
                    propName = propName.substring(3, propName.length() - 1);
                } else {
                    propName = null;
                }
            }
        }
        return propName;
    }

    public static Pair<String, Map<String, java.util.List<String>>> retrieveReportHierarchy(byte[] array) throws IOException, ClassNotFoundException {
        ObjectInputStream objStream = new ObjectInputStream(new ByteArrayInputStream(array));
        String rootID = objStream.readUTF();
        Map<String, java.util.List<String>> hierarchy = (Map<String, java.util.List<String>>) objStream.readObject();
        return new Pair<>(rootID, hierarchy);
    }

    private static Map<String, byte[]> retrieveClasses(ReportGenerationData generationData) throws IOException, ClassNotFoundException {
        return (Map<String, byte[]>) new ObjectInputStream(new ByteArrayInputStream(generationData.classes)).readObject();
    }

    private static Map<String, JasperDesign> retrieveReportDesigns(ReportGenerationData generationData) throws IOException, ClassNotFoundException {
        ObjectInputStream objStream = new ObjectInputStream(new ByteArrayInputStream(generationData.reportDesignData));
        return (Map<String, JasperDesign>) objStream.readObject();
    }

    public static Pair<Map<String, ClientKeyData>, ClientPropertyData> retrieveReportSources(ReportGenerationData generationData) throws IOException {
        DataInputStream dataStream = new DataInputStream(new ByteArrayInputStream(generationData.reportSourceData));

        Map<Map<Integer, Object>, Map<Integer, Object>> cache = new HashMap<>();

        // deserialize keys
        Map<String, ClientKeyData> keyData = new HashMap<>();
        int size = dataStream.readInt();
        for (int i = 0; i < size; i++) {
            String sid = dataStream.readUTF();
            ClientKeyData reportData = new ClientKeyData(dataStream, cache);
            keyData.put(sid, reportData);
        }
        
        // deserializeProperties
        ClientPropertyData propData = new ClientPropertyData(dataStream, cache);
        
        return new Pair<>(keyData, propData);
    }

    private void transformDesigns(boolean ignorePagination) throws JRException {
        for (Map.Entry<String, JasperDesign> entry : designs.entrySet()) {
            JasperDesign design = entry.getValue();
            String subreportID = entry.getKey();
            transformDesign(design, subreportID, ignorePagination);
            design.setIgnorePagination(ignorePagination);
        }
    }

    private String indexSuffix(int i) {
        return beginIndexMarker + i + endIndexMarker;
    }
    
    private static final Pattern fieldPattern = Pattern.compile("\\$F\\{[\\w.\\[\\](),]+\\}");

    // "$F{fieldName}" -> "fieldName"
    private String getFieldName(String fieldString) {
        return fieldString.substring(3, fieldString.length() - 1);
    }
    
    // "fieldName.header" -> "fieldName"
    public static String getBaseFieldName(String fullFieldName) {
        String fieldName = removeIndexMarkerIfExists(fullFieldName);
        for (ReportFieldExtraType type : ReportFieldExtraType.values()) {
            if (isCorrespondingFieldName(fieldName, type)) {
                String suffix = type.getReportFieldNameSuffix();
                return fieldName.substring(0, fieldName.length() - suffix.length());
            }
        }
        return fieldName;
    }

    // "fieldName.header[1]" -> "fieldName[1]"
    public static String getBaseFieldNameWithIndex(String fullFieldName) {
        String fieldName = removeIndexMarkerIfExists(fullFieldName);
        String index = "";
        if (!fieldName.equals(fullFieldName)) {
            index = fullFieldName.substring(fieldName.length());
        }
        fieldName = getBaseFieldName(fullFieldName);
        return fieldName + index;
    }
    
    private String findColumnFieldName(JRExpression expr, String subreportID) {
        if (expr == null)
            return null;

        String exprText = expr.getText();
        Matcher match = fieldPattern.matcher(exprText);
        while (match.find()) {
            String fieldName = getFieldName(match.group());
            if (hasColumns(fieldName, subreportID)) {
                return fieldName;
            }
        }
        return null;
    }

    private boolean hasColumns(String fieldName, String subreportID) { // optimization
        Result<Integer> minColumnsCount = new Result<>();
        int columnsCount = getColumnsCount(fieldName, subreportID, minColumnsCount);
        if(columnsCount != 1)
            return true;
        return !minColumnsCount.result.equals(1);
    }
    
    private int getColumnsCount(String fieldName, String subreportID) {
        assert hasColumns(fieldName, subreportID);
        return getColumnsCount(fieldName, subreportID, null);
    }
    
    private int getColumnsCount(String fieldName, String subreportID, Result<Integer> minColumnsCount) {
        Integer columnsCount = keyData.get(subreportID).getColumnsCount(fieldName, minColumnsCount);
        if(columnsCount != null)
            return columnsCount;

        return propData.getColumnsCount(fieldName, minColumnsCount);
    }

    private String findFieldNameToSplitStyle(JRStyle style, String subreportID) {
        final JRConditionalStyle[] condStyles = style.getConditionalStyles();
        if (condStyles != null) {
            for (JRConditionalStyle condStyle : condStyles) {
                String columnFieldName = findColumnFieldName(condStyle.getConditionExpression(), subreportID);
                if (columnFieldName != null) {
                    return columnFieldName;
                } 
            }
        }
        return null;
    }
    
    private void transformExpression(JRExpression expr, int index, String subreportID) {
        if (expr == null)
            return;

        String exprText = expr.getText();
        Set<String> columnFieldsStr = new HashSet<>();
        Matcher match = fieldPattern.matcher(exprText);
        while (match.find()) {  
            String fieldStr = match.group();
            if (hasColumns(getFieldName(fieldStr), subreportID)) {
                columnFieldsStr.add(fieldStr);
            }
        }
        
        for (String fieldStr : columnFieldsStr) {
            String newFieldStr = fieldStr.substring(0, fieldStr.length() - 1) + indexSuffix(index) + "}";
            exprText = exprText.replace(fieldStr, newFieldStr);
        }
        ((JRDesignExpression) expr).setText(exprText);
    }
    
    private void transformStyleExpressions(JRDesignStyle style, int index, String subreportID) {
        final JRConditionalStyle[] condStyles = style.getConditionalStyles();
        if (condStyles != null) {
            for (JRConditionalStyle condStyle : condStyles) {
                if (condStyle.getConditionExpression() instanceof JRDesignExpression) {
                    transformExpression((JRDesignExpression) condStyle.getConditionExpression(), index, subreportID);
                }                
            }
        }
    }
    
    private Set<String> transformColumnDependentStyles(JasperDesign design, String subreportID) throws JRException {
        Set<String> styleNames = new HashSet<>();
        for (JRStyle style : design.getStyles()) {
            if (style instanceof JRDesignStyle) {
                String fieldName = findFieldNameToSplitStyle(style, subreportID);
                if (fieldName != null) {
                    styleNames.add(style.getName());
                    for (int i = 0, size = getColumnsCount(fieldName, subreportID); i < size; ++i) {
                        JRDesignStyle newStyle = (JRDesignStyle) style.clone();
                        newStyle.setName(style.getName() + indexSuffix(i));
                        transformStyleExpressions(newStyle, i, subreportID);
                        design.addStyle(newStyle);
                    }
                }
            }
        }
        return styleNames;
    } 
    
    private List<JRBand> getBands(JRSection section) {
        if (section instanceof JRDesignSection) {
            return ((JRDesignSection) section).getBandsList();
        } else {
            return Collections.emptyList();
        }
    }
    
    private List<JRBand> getBands(JasperDesign design) {
        List<JRBand> bands = new ArrayList<>();
        bands.add(design.getTitle());
        bands.add(design.getPageHeader());
        bands.add(design.getColumnHeader());
        bands.add(design.getColumnFooter());
        bands.add(design.getPageFooter());
        bands.add(design.getLastPageFooter());
        bands.add(design.getSummary());
        
        bands.addAll(getBands(design.getDetailSection()));
        
        for (JRGroup group : design.getGroups()) {
            bands.addAll(getBands(group.getGroupHeaderSection()));
            bands.addAll(getBands(group.getGroupFooterSection()));
        }
        return bands;
    }
    
    private void transformFields(JasperDesign design, String subreportID) throws JRException {
        for (JRField f : design.getFields()) {
            if (f instanceof JRDesignField) {
                JRDesignField field = (JRDesignField) f;
                String fieldName = field.getName();
                if (fieldName != null && hasColumns(fieldName, subreportID)) { 
                    JRField removedField = design.removeField(fieldName);

                    for (int i = 0, size = getColumnsCount(fieldName, subreportID); i < size; ++i) {
                        String newFieldName = fieldName + indexSuffix(i);
                        JRDesignField designField = new JRDesignField();
                        designField.setName(newFieldName);
                        designField.setValueClassName(removedField.getValueClassName());

                        design.addField(designField);
                    }                        
                }
            }
        }
    }

    private static class Segment {
        public int left, right;
        
        public Segment(int left, int right) {
            this.left = left;
            this.right = right;
        }
        
        public int width() {
            return right - left;
        }
        
        public void shiftLeft(int distance) {
            left -= distance;
            right -= distance;
        } 
    }

    public static class FieldXBorder implements Comparable<FieldXBorder> {
        public int x;
        public boolean isLeft;

        public FieldXBorder(int x, boolean isLeft) {
            this.x = x;
            this.isLeft = isLeft;
        }

        @Override
        public int compareTo(FieldXBorder o) {
            if (x < o.x) return -1;
            if (x > o.x) return 1;
            if (isLeft && !o.isLeft) return -1;
            if (!isLeft && o.isLeft) return 1;
            return 0;
        }
    }

    private void transformDesign(JasperDesign design, String subreportID, boolean ignorePagination) throws JRException {
        Set<String> transformedStyleNames = transformColumnDependentStyles(design, subreportID);
        transformFields(design, subreportID);
        for (JRBand band : getBands(design)) {
            transformBand(design, band, ignorePagination, transformedStyleNames, subreportID);
        }
        
        if (generationData.useShowIf) {
            Set<String> hidingFieldsNames = getHidingFieldsNames(design, subreportID);
            // the rows of the automatic design apart (see ReportLayout.layoutRows), all the other elements together: what is hidden in
            // one row would be cut out of the cells of another one, leaving them too narrow for a text
            for (Collection<JRElement> elements : BaseUtils.group(element -> BaseUtils.nvl(element.getPropertiesMap().getProperty(rowPropertyName), ""), getDesignElements(design)).values()) {
                Collection<JRTextField> fieldsToHide = findTextFieldsToHide(elements, hidingFieldsNames);
                if (!fieldsToHide.isEmpty()) {
                    int rightmostX = rightmostXCoord(elements);
                    cutSegments(elements, findCutSegments(fieldsToHide));
                    if (!ignorePagination) {
                        expandElements(elements, rightmostX);
                    }
                }
            }
        }
    }

    private int rightmostXCoord(Collection<JRElement> elements) {
        int result = 0;
        for (JRElement element : elements) {
            result = Math.max(result, getRightX(element));
        }
        return result;
    }
    
    private void expandElements(Collection<JRElement> elements, int width) {
        double ratio = width / (double) rightmostXCoord(elements);
        
        for (JRElement element : elements) {
            int leftX = (int) Math.round(ratio * element.getX());
            int rightX = (int) Math.round(ratio * getRightX(element));
            element.setX(leftX);
            element.setWidth(rightX - leftX);
        }
    }
    
    private List<Segment> findCutSegments(Collection<JRTextField> fieldsToHide) {
        List<FieldXBorder> fieldsBorders = createSortedFieldsBordersList(fieldsToHide);
        return findCutSegments(fieldsBorders);
    }

    private List<FieldXBorder> createSortedFieldsBordersList(Collection<JRTextField> fieldsToHide) {
        List<FieldXBorder> borders = new ArrayList<>();
        for (JRTextField field : fieldsToHide) {
            borders.add(new FieldXBorder(field.getX(), true));
            borders.add(new FieldXBorder(field.getX() + field.getWidth(), false));
        }
        Collections.sort(borders);
        return borders;
    }
    
    private List<Segment> findCutSegments(List<FieldXBorder> borders) {
        List<Segment> segments = new ArrayList<>();
        int openedSegments = 0;
        int curLeft = 0;
        for (FieldXBorder ie : borders) {
            if (ie.isLeft) {
                ++openedSegments;
                if (openedSegments == 1) {
                    curLeft = ie.x;
                }
            } else {
                --openedSegments;
                if (openedSegments == 0) {
                    segments.add(new Segment(curLeft, ie.x));
                }
            }
        }
        return segments;
    }
    
    private List<JRTextField> findTextFieldsToHide(Collection<JRElement> elements, Set<String> hidingFieldsNames) {
        List<JRTextField> textFieldsToHide = new ArrayList<>();
        for (JRElement element : elements) {
            if (element instanceof JRTextField) {
                JRTextField textElement = (JRTextField) element;
                if (textElement.getExpression() != null) {
                    String exprText = textElement.getExpression().getText();
                    if (exprText.startsWith("$F{")) {
                        String fieldName = getFieldName(exprText);
                        if (hidingFieldsNames.contains(fieldName)) { 
                            textFieldsToHide.add(textElement);
                        }
                    }
                }
            }
        }
        return textFieldsToHide;
    }
    
    private Set<String> getHidingFieldsNames(JasperDesign design, String subreportID) {
        Set<String> hidingFieldsNames = new HashSet<>();
        for (JRField field : design.getFieldsList()) {
            if (isActiveShowIfField(field.getName(), subreportID)) {
                String baseFieldName = getBaseFieldNameWithIndex(field.getName());
                hidingFieldsNames.add(baseFieldName);
            }
        }
        return hidingFieldsNames;        
    }
    
    private boolean isActiveShowIfField(final String fieldName, String subreportID) {
        if (isCorrespondingFieldName(fieldName, ReportFieldExtraType.SHOWIF)) {
            ClientKeyData clientKeyData = keyData.get(subreportID);
            if (!clientKeyData.keyRowsIsEmpty()) {
                for (Map<Integer, Object> keyRow : clientKeyData.getKeyRows())
                    if (propData.getColumnRow(keyRow, fieldName) != null) // the first row can have fewer columns than the others
                        return propData.getFieldValue(keyRow, fieldName) == null;
                return true;
            }
        }
        return false;
    }

    private Collection<JRElement> getDesignElements(JasperDesign design) {
        Collection<JRElement> elements = new ArrayList<>();
        for (JRBand band : design.getAllBands()) {
            if (band instanceof JRDesignBand) {
                elements.addAll(Arrays.asList(band.getElements()));
            }
        }
        return elements;
    }
    
    private void cutSegments(Collection<JRElement> elements, List<Segment> segments) {
        int totalShift = 0;
        for (Segment segment : segments) {
            segment.shiftLeft(totalShift);
            for (JRElement element : elements) {
                if (element.getX() >= segment.right) {   
                    element.setX(element.getX() - segment.width());
                } else if (element.getX() <= segment.left && getRightX(element) > segment.left) { 
                    element.setWidth(element.getWidth() - Math.min(segment.width(), getRightX(element) - segment.left));
                } else if (element.getX() > segment.left){
                    element.setWidth(element.getWidth() - Math.min(element.getWidth(), segment.right - element.getX()));
                    element.setX(segment.left);
                }
                assert element.getWidth() >= 0;
            }
            totalShift += segment.width(); 
        }
        removeZeroWidthElements(elements);
    }

    private void removeZeroWidthElements(Collection<JRElement> elements) {
        for (Iterator<JRElement> it = elements.iterator(); it.hasNext(); ) {
            JRDesignElement element = (JRDesignElement) it.next();
            // a subreport is as wide as its own design, and a break as the page, whatever the width of the element is
            if (element.getWidth() == 0 && !(element instanceof JRDesignSubreport || element instanceof JRDesignBreak)) {
                getElementGroup(element).removeElement(element);
                it.remove();
            }
        }
    }

    private int getRightX(JRElement element) {
        return element.getX() + element.getWidth();
    }
    
    private void transformBand(JasperDesign design, JRBand band, boolean ignorePagination, Set<String> transformedStyleNames, String subreportID) {
        if (band instanceof JRDesignBand) {
            List<JRDesignElement> toDelete = new ArrayList<>();
            List<JRDesignElement> toAdd = new ArrayList<>();

            Map<String, List<JRDesignElement>> elementsInGroup = new HashMap<>();
            for (JRElement element : band.getElements()) {
                // an image that keeps its place is left out: the columns would be laid over it
                if (element instanceof JRDesignTextField || findColumnFieldName(getExpression(element), subreportID) != null) {
                    String groupKey = element.getKey();
                    if (groupKey != null) {
                        if (!elementsInGroup.containsKey(groupKey)) {
                            elementsInGroup.put(groupKey, new ArrayList<>());
                        }
                        elementsInGroup.get(groupKey).add((JRDesignElement) element);
                    }
                }
            }
            
            for (JRElement element : band.getElements()) {
                if (getExpression(element) != null) {
                    transformElement(design, (JRDesignElement) element, elementsInGroup, toAdd, toDelete, transformedStyleNames, subreportID);
                } else if (ignorePagination && element instanceof JRDesignBreak) {
                    toDelete.add((JRDesignBreak) element);
                }
            }
            for (JRDesignElement element : toDelete) {
                getElementGroup(element).removeElement(element);
            }
            for (JRDesignElement element : toAdd) {
                getElementGroup(element).addElement(element); // a copy keeps the group of its original
            }
        }
    }

    // the band itself, or a group in it: a row of the automatic design
    private static JRDesignElementGroup getElementGroup(JRDesignElement element) {
        return (JRDesignElementGroup) element.getElementGroup();
    }

    // JasperReports has no common type for the elements that show the value of an expression
    private static JRExpression getExpression(JRElement element) {
        if (element instanceof JRDesignImage)
            return ((JRDesignImage) element).getExpression();
        return element instanceof JRDesignTextField ? ((JRDesignTextField) element).getExpression() : null;
    }

    private void transformElementExpressions(JRDesignElement element, int i, String subreportID) {
        transformExpression(getExpression(element), i, subreportID);
        transformExpression(element.getPrintWhenExpression(), i, subreportID);
        if (element instanceof JRDesignTextField)
            transformExpression(((JRDesignTextField) element).getPatternExpression(), i, subreportID);

        JRPropertyExpression[] propertyExpressions = element.getPropertyExpressions();
        if(propertyExpressions != null) {
            for (JRPropertyExpression propExpr : propertyExpressions)
                transformExpression(propExpr.getValueExpression(), i, subreportID);
        }
    }
    
    private void transformElement(JasperDesign design, JRDesignElement element, Map<String, List<JRDesignElement>> elementsInGroup, List<JRDesignElement> toAdd, List<JRDesignElement> toDelete, Set<String> transformedStyleNames, String subreportID) {
        String fieldName = findColumnFieldName(getExpression(element), subreportID);

        if (fieldName != null) {
            toDelete.add(element);
            if (hasColumns(fieldName, subreportID)) {
                int newFieldsCount = getColumnsCount(fieldName, subreportID);
                if(newFieldsCount > 0) { // optimization + otherwise where will be division by zero in makeElementPartition
                    List<JRDesignElement> subFields = makeElementPartition(element, newFieldsCount, elementsInGroup);
                    String oldStyleName = element.getStyle() == null ? null : element.getStyle().getName();

                    for (int i = 0; i < newFieldsCount; i++) {
                        transformElementExpressions(subFields.get(i), i, subreportID);
                        if (oldStyleName != null && transformedStyleNames.contains(oldStyleName)) {
                            subFields.get(i).setStyle(design.getStylesMap().get(oldStyleName + indexSuffix(i)));
                        }
                    }
                    toAdd.addAll(subFields);
                }
            }
        }

        if (element instanceof JRDesignTextField)
            transformTextFieldPattern((JRDesignTextField) element);
    }
    
    private void transformTextFieldPattern(JRDesignTextField textField) {
        if (textField.getPattern() == null) {
            Class<?> valueClass = textField.getExpression().getValueClass();
            DateFormat format = null;
            if (valueClass == Timestamp.class) {
                format = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT);
            } else if (valueClass == Date.class) {
                format = DateFormat.getDateInstance(DateFormat.SHORT);
            } else if (valueClass == Time.class) {
                format = DateFormat.getTimeInstance(DateFormat.SHORT);
            }
            
            if (format != null) {
                textField.setPattern(((SimpleDateFormat) format).toPattern());
            }
        }
    }

    private static Rectangle getBoundRectangle(JRDesignElement element, Map<String, List<JRDesignElement>> elementsInGroup) {
        if (!elementsInGroup.containsKey(element.getKey())) {
            return new Rectangle(element.getX(), element.getY(), element.getWidth(), element.getHeight());
        } else {
            boolean first = true;
            int minX = 0, minY = 0 , maxX = 0, maxY = 0;
            for (JRDesignElement field : elementsInGroup.get(element.getKey())) {
                if (field.getElementGroup() != element.getElementGroup()) // e.g. another row of the automatic design
                    continue;
                if (first) {
                    minX = field.getX(); minY = field.getY();
                    maxX = field.getX() + field.getWidth(); maxY = field.getY() + field.getHeight();
                    first = false;
                } else {
                    minX = Math.min(minX, field.getX());
                    maxX = Math.max(maxX, field.getX() + field.getWidth());
                    minY = Math.min(minY, field.getY());
                    maxY = Math.max(maxY, field.getY() + field.getHeight());
                }
            }
            return new Rectangle(minX, minY, maxX - minX, maxY - minY);
        }
    }

    // Разбивает поле на cnt полей с примерно одинаковой шириной
    private static List<JRDesignElement> makeElementPartition(JRDesignElement element, int cnt, Map<String, List<JRDesignElement>> elementsInGroup) {
        List<JRDesignElement> res = new ArrayList<>();

        Rectangle boundRect = getBoundRectangle(element, elementsInGroup);
        int baseX = (int) boundRect.getX();
        
        int xShift = (element.getX() - baseX) / cnt;
        int xEndShift = (element.getX() + element.getWidth() - baseX) / cnt;
        int subWidth = (int)boundRect.getWidth() / cnt;
        boolean rightmost = (element.getX() + element.getWidth() == boundRect.getX() + boundRect.getWidth());
        
        for (int i = 0; i < cnt; ++i) {
            JRDesignElement subField = (JRDesignElement) element.clone();
            subField.setX(baseX + xShift);
            int setWidth;
            if (rightmost) {
                int rightBound = (i+1 < cnt ? baseX + subWidth : (int)boundRect.getX() + (int)boundRect.getWidth());
                setWidth = rightBound - subField.getX();
            } else {
                setWidth = xEndShift - xShift;
            }
            subField.setWidth(BaseUtils.max(setWidth,4)); // setting some minimum width, because otherwise there are some unclear errors while layouting
            res.add(subField);
            
            baseX += subWidth;
        }
        
        return res;
    }

    private static JRAbstractExporter getExporter(FormPrintType printType) {
        switch (printType) {
            case XLS:
                return new JRXlsExporter();
            case XLSX:
                return new JRXlsxExporter();
            case DOC:
                return new JRDocxExporter();
            case DOCX:
                return new JRDocxExporter();
            case RTF:
                return new JRRtfExporter();
            case HTML:
                return new ReportHTMLExporter();
            default:
                return new JRPdfExporter() {
                    @Override
                    protected void setFont(Map<AttributedCharacterIterator.Attribute, Object> attributes, Locale locale, boolean setFontLines, FontRecipient recipient) {
                        try {
                            super.setFont(attributes, locale, setFontLines, recipient);
                        } catch (JRRuntimeException e) {
                            //need to replace exception because it has wrong font in message
                            throw new JRRuntimeException("SetFont failed: " + attributes.get(TextAttribute.FAMILY) + ". Cause: " + e.getMessage());
                        }
                    }
                }; // by default exporting to pdf
        }
    }

    public static File exportToFile(ReportGenerationData generationData, FormPrintType type, String sheetName, String password, boolean jasperReportsIgnorePageMargins, RemoteLogicsInterface remoteLogics) throws ClassNotFoundException, IOException, JRException {
        String extension = type.getExtension();

        ReportGenerator report = new ReportGenerator(generationData);

        JasperPrint print = report.createReport(type == FormPrintType.PRINT ? FormPrintType.PDF : type, remoteLogics); // the preview is exported to pdf
        print.setProperty(XlsReportConfiguration.PROPERTY_DETECT_CELL_TYPE, "true");
        if(type == FormPrintType.XLSX) {
            print.setProperty(XlsReportConfiguration.PROPERTY_MAXIMUM_ROWS_PER_SHEET, "1048576");
        }

        JRAbstractExporter exporter = getExporter(type);
        if (jasperReportsIgnorePageMargins) {
            exporter.setParameter(JRExporterParameter.IGNORE_PAGE_MARGINS, Boolean.TRUE);
            exporter.setParameter(JRXlsExporterParameter.IS_ONE_PAGE_PER_SHEET, Boolean.TRUE);
        }
        exporter.setParameter(JRExporterParameter.JASPER_PRINT, print);

        File tempFile = File.createTempFile("lsf", "." + extension);
        try {
            exporter.setParameter(JRExporterParameter.OUTPUT_FILE_NAME, tempFile.getAbsolutePath());
            exporter.exportReport();

            return processFile(tempFile, extension, sheetName, password);
        } catch (Throwable t) {
            BaseUtils.safeDelete(tempFile);
            throw t;
        }
    }

    private static File processFile(File tempFile, String extension, String sheetName, String password) throws IOException {
        if(sheetName != null || password != null) {
            switch (extension) {
                case "xls": {
                    HSSFWorkbook wb = new HSSFWorkbook(new ByteArrayInputStream(IOUtils.getFileBytes(tempFile)));
                    for (Iterator<Sheet> it = wb.sheetIterator(); it.hasNext(); ) {
                        Sheet sheet = it.next();
                        if(password != null) {
                            sheet.protectSheet(password);
                        }
                        if(sheetName != null) {
                            wb.setSheetName(wb.getSheetIndex(sheet), sheetName);
                        }
                    }
                    try (FileOutputStream fos = new FileOutputStream(tempFile)) {
                        wb.write(fos);
                    }
                    break;
                }
                case "xlsx": {
                    XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(IOUtils.getFileBytes(tempFile)));
                    for (Iterator<Sheet> it = wb.sheetIterator(); it.hasNext(); ) {
                        Sheet sheet = it.next();
                        if(password != null) {
                            sheet.protectSheet(password);
                            //allow resize images
                            ((XSSFSheet) sheet).lockObjects(false);
                        }
                        if(sheetName != null) {
                            wb.setSheetName(wb.getSheetIndex(sheet), sheetName);
                        }
                    }
                    try (FileOutputStream fos = new FileOutputStream(tempFile)) {
                        wb.write(fos);
                    }
                    break;
                }
            }
        }
        return tempFile;
    }

    public static RawFileData exportToFileByteArray(ReportGenerationData reportData, FormPrintType staticType, String sheetName, String password, boolean jasperReportsIgnorePageMargins, RemoteLogicsInterface remoteLogics) {
        File reportFile = null;
        try {
            reportFile = exportToFile(reportData, staticType, sheetName, password, jasperReportsIgnorePageMargins, remoteLogics);
            return new RawFileData(reportFile);
        } catch (Exception e) {
            throw Throwables.propagate(e);
        } finally {
            BaseUtils.safeDelete(reportFile);
            JRVirtualizationHelper.clearThreadVirtualizer();
        }
    }

    public boolean checkSubreportsOrientation() {
        JasperDesign rootDesign = designs.get(rootID);
        OrientationEnum rootOrientation = rootDesign.getOrientationValue();
        for(JasperDesign design : designs.values()) {
            if(!design.getOrientationValue().equals(rootOrientation)) {
                return false;
            }
        }
        return true;
    }
}

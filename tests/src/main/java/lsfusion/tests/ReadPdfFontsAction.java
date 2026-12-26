package lsfusion.tests;

import com.google.common.base.Throwables;
import lsfusion.base.file.RawFileData;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.language.ScriptingErrorLog;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.font.PDFont;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Set;
import java.util.TreeSet;

// writes the names of the fonts of a PDF's pages into pmfFonts: an embedded font without the prefix of its subset
// ('ABCDEF+'), any other with ' (not embedded)'
public class ReadPdfFontsAction extends InternalAction {

    public ReadPdfFontsAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        Set<String> fonts = new TreeSet<>();
        try (PDDocument document = PDDocument.load(((RawFileData) getParam(0, context)).getBytes())) {
            for (PDPage page : document.getPages())
                for (COSName key : page.getResources().getFontNames()) {
                    PDFont font = page.getResources().getFont(key);
                    fonts.add(font.isEmbedded() ? font.getName().replaceFirst("^[A-Z]{6}\\+", "") : font.getName() + " (not embedded)");
                }
            findProperty("pmfFonts[]").change(String.join(", ", fonts), context);
        } catch (IOException | ScriptingErrorLog.SemanticErrorException e) {
            throw Throwables.propagate(e);
        }
    }
}

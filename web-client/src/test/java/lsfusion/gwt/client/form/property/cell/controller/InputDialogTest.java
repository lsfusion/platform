package lsfusion.gwt.client.form.property.cell.controller;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.dom.client.Document;
import com.google.gwt.dom.client.Element;
import com.google.gwt.dom.client.InputElement;
import com.google.gwt.junit.client.GWTTestCase;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.ui.RootPanel;
import lsfusion.gwt.client.ClientMessages;
import lsfusion.gwt.client.action.GRequestUserInputAction;
import lsfusion.gwt.client.base.GAsync;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.jsni.JsniTestSupport;
import lsfusion.gwt.client.base.view.DialogModalWindow;
import lsfusion.gwt.client.base.view.PopupOwner;
import lsfusion.gwt.client.classes.data.GColorType;
import lsfusion.gwt.client.classes.data.GCustomStaticFormatFileType;
import lsfusion.gwt.client.classes.data.GHTMLTextType;
import lsfusion.gwt.client.classes.data.GIntegerType;
import lsfusion.gwt.client.classes.data.GLogicalType;
import lsfusion.gwt.client.classes.data.GRichTextType;
import lsfusion.gwt.client.classes.data.GStringType;
import lsfusion.gwt.client.classes.data.GTSVectorType;
import lsfusion.gwt.client.classes.data.GYearType;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.controller.GFormControllerTest;
import lsfusion.gwt.client.form.property.GExtInt;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.async.GInputList;
import lsfusion.gwt.client.form.property.cell.classes.ColorDTO;
import lsfusion.gwt.client.form.property.cell.classes.controller.suggest.GCompletionType;
import lsfusion.gwt.client.form.property.cell.view.GUserInputResult;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

// Standalone InputDialog tests: hosting existing cell editors unchanged in a modal dialog for inputs with no cell.
public class InputDialogTest extends GWTTestCase {
    @Override public String getModuleName() { return "lsfusion.gwt.main"; }

    private static final GStringType STRING_TYPE = new GStringType(new GExtInt(100), false, false);

    @Override
    protected void gwtSetUp() {
        JsniTestSupport.installMapDelete();
        JsniTestSupport.installResizeObserver();
        JsniTestSupport.installPageSetup();
        GFormControllerTest.installPageHelpers();
        installFocusElementTabIndex();
    }

    // the page's createFocusElement makes a cell's input out of the tab order (utils.js); the shared stub does not, and
    // the other tests of the suite keep the stub (restoreFocusElement)
    private static native void installFocusElementTabIndex() /*-{
        $wnd._lsfTestCreateFocusElement = $wnd.createFocusElement;
        $wnd.createFocusElement = function (tag) {
            var element = $doc.createElement(tag);
            element.tabIndex = -1;
            return element;
        };
    }-*/;

    private static native void restoreFocusElement() /*-{
        $wnd.createFocusElement = $wnd._lsfTestCreateFocusElement;
    }-*/;

    @Override
    protected void gwtTearDown() {
        restoreFocusElement();
        // leave no open modal dialogs behind for later tests in the suite
        RootPanel root = RootPanel.get();
        for (int i = root.getWidgetCount() - 1; i >= 0; i--)
            if (root.getWidget(i) instanceof DialogModalWindow)
                ((DialogModalWindow) root.getWidget(i)).hide();
    }

    public void testStringTypedAndOkCommitsValue() {
        List<GUserInputResult> results = new ArrayList<>();
        InputDialog dialog = showDialog(new GRequestUserInputAction(STRING_TYPE, "initial", true, false, null, null, null), results);
        InputElement input = findInput(dialog.getElement());
        assertNotNull(input);
        assertEquals("initial", input.getValue());
        input.setValue("typed");
        clickButton(dialog.getElement(), ClientMessages.Instance.get().ok());
        assertEquals(1, results.size());
        assertFalse(results.get(0).isCanceled());
        assertEquals("typed", PValue.getStringValue(results.get(0).getPValue()));
        assertFalse(dialog.isAttached());
    }

    public void testEnterCommitsValue() {
        List<GUserInputResult> results = new ArrayList<>();
        InputDialog dialog = showDialog(new GRequestUserInputAction(STRING_TYPE, null, false, false, null, null, null), results);
        InputElement input = findInput(dialog.getElement());
        input.setValue("via enter");
        dispatchKeyDown(input, 13, false);
        assertEquals(1, results.size());
        assertFalse(results.get(0).isCanceled());
        assertEquals("via enter", PValue.getStringValue(results.get(0).getPValue()));
        assertFalse(dialog.isAttached());
    }

    public void testCancelButtonCancelsInput() {
        List<GUserInputResult> results = new ArrayList<>();
        InputDialog dialog = showDialog(new GRequestUserInputAction(STRING_TYPE, null, false, false, null, null, null), results);
        clickButton(dialog.getElement(), ClientMessages.Instance.get().cancel());
        assertEquals(1, results.size());
        assertSame(GUserInputResult.canceled, results.get(0));
        assertFalse(dialog.isAttached());
    }

    public void testEscapeCancelsInput() {
        List<GUserInputResult> results = new ArrayList<>();
        InputDialog dialog = showDialog(new GRequestUserInputAction(STRING_TYPE, null, false, false, null, null, null), results);
        InputElement input = findInput(dialog.getElement());
        dispatchKeyDown(input, 27, false);
        assertEquals(1, results.size());
        assertSame(GUserInputResult.canceled, results.get(0));
        assertFalse(dialog.isAttached());
    }

    public void testInvalidNumberKeepsDialogOpen() {
        List<GUserInputResult> results = new ArrayList<>();
        InputDialog dialog = showDialog(new GRequestUserInputAction(GIntegerType.instance, null, false, false, null, null, null), results);
        InputElement input = findInput(dialog.getElement());
        input.setValue("not-a-number");

        // Enter and OK on an invalid value leave the dialog open, as Enter leaves a cell editing
        dispatchKeyDown(input, 13, false);
        assertTrue(results.isEmpty());
        assertTrue(dialog.isAttached());
        clickButton(dialog.getElement(), ClientMessages.Instance.get().ok());
        assertTrue(results.isEmpty());
        assertTrue(dialog.isAttached());

        input.setValue("42");
        clickButton(dialog.getElement(), ClientMessages.Instance.get().ok());
        assertEquals(1, results.size());
        assertEquals(Integer.valueOf(42), PValue.getIntegerValue(results.get(0).getPValue()));
        assertFalse(dialog.isAttached());
    }

    public void testHideFromOutsideCancelsInput() {
        List<GUserInputResult> results = new ArrayList<>();
        InputDialog dialog = showDialog(new GRequestUserInputAction(STRING_TYPE, null, false, false, null, null, null), results);
        dialog.hide();
        assertEquals(1, results.size());
        assertSame(GUserInputResult.canceled, results.get(0));
        assertFalse(dialog.isAttached());

        dialog.hide();
        assertEquals(1, results.size());
    }

    public void testReentrantCancelDuringStopDoesNotReplaceResult() {
        registerCustomEditors();
        try {
            List<GUserInputResult> results = new ArrayList<>();
            InputDialog dialog = new InputDialog(
                    new GRequestUserInputAction(STRING_TYPE, "old", true, false, "lsfTestInputCustomCancelOnClear", null, null),
                    null, null, results::add);
            dialog.show(PopupOwner.GLOBAL);
            clickButton(dialog.getElement(), ClientMessages.Instance.get().ok());
            assertEquals(1, results.size());
            assertFalse(results.get(0).isCanceled());
            assertEquals("kept", PValue.getStringValue(results.get(0).getPValue()));
            assertFalse(dialog.isAttached());
        } finally {
            unregisterCustomEditors();
        }
    }

    public void testTabInListInputDoesNotCommitSuggestion() {
        List<GUserInputResult> results = new ArrayList<>();
        InputDialog dialog = new InputDialog(
                new GRequestUserInputAction(STRING_TYPE, null, false, false, null,
                        new GInputList(GCompletionType.STRICT, null), null),
                (value, callback) -> callback.onSuccess(new GFormController.GAsyncResult(
                        new ArrayList<>(Arrays.asList(new GAsync("Alpha", "Alpha", null), new GAsync("Beta", "Beta", null))),
                        false, false)),
                null, results::add);
        dialog.show(PopupOwner.GLOBAL);
        InputElement input = findInput(dialog.getElement());
        assertNotNull(input);

        // highlight the first suggestion ("Alpha")
        dispatchKeyDown(input, 40, false);

        // Tab and Shift+Tab move focus in the modal dialog and must not reach SuggestBox to commit the highlighted item
        dispatchKeyDown(input, 9, false, false);
        assertTrue(results.isEmpty());
        assertTrue(dialog.isAttached());

        dispatchKeyDown(input, 9, false, true);
        assertTrue(results.isEmpty());
        assertTrue(dialog.isAttached());

        // Enter still commits the highlighted suggestion
        dispatchKeyDown(input, 13, false);
        assertEquals(1, results.size());
        assertFalse(results.get(0).isCanceled());
        assertEquals("Alpha", PValue.getStringValue(results.get(0).getPValue()));
        assertFalse(dialog.isAttached());
    }

    public void testLogicalToggledAndCommitted() {
        List<GUserInputResult> results = new ArrayList<>();
        InputDialog dialog = showDialog(new GRequestUserInputAction(GLogicalType.instance, null, false, false, null, null, null), results);
        assertNull(query(dialog.getElement(), ".dialog-input-editor.form-control"));
        InputElement checkbox = findInput(dialog.getElement());
        assertNotNull(checkbox);
        assertEquals("checkbox", checkbox.getType());
        assertFalse(checkbox.isChecked());

        fireChange(checkbox);
        assertTrue(checkbox.isChecked());
        fireChange(checkbox);
        assertFalse(checkbox.isChecked());
        fireChange(checkbox);
        assertTrue(checkbox.isChecked());

        clickButton(dialog.getElement(), ClientMessages.Instance.get().ok());
        assertEquals(1, results.size());
        assertTrue(PValue.getBooleanValue(results.get(0).getPValue()));
    }

    public void testThreeStateLogicalCyclesThroughThreeStates() {
        List<GUserInputResult> results = new ArrayList<>();
        InputDialog dialog = showDialog(new GRequestUserInputAction(GLogicalType.threeStateInstance, null, false, false, null, null, null), results);
        InputElement checkbox = findInput(dialog.getElement());
        assertTrue(isIndeterminate(checkbox));

        // null -> true
        fireChange(checkbox);
        assertFalse(isIndeterminate(checkbox));
        assertTrue(checkbox.isChecked());

        // true -> false
        fireChange(checkbox);
        assertFalse(isIndeterminate(checkbox));
        assertFalse(checkbox.isChecked());

        clickButton(dialog.getElement(), ClientMessages.Instance.get().ok());
        assertEquals(1, results.size());
        assertEquals(Boolean.FALSE, PValue.get3SBooleanValue(results.get(0).getPValue()));

        // false -> null on a dialog starting with FALSE
        results.clear();
        dialog = showDialog(new GRequestUserInputAction(GLogicalType.threeStateInstance, Boolean.FALSE, true, false, null, null, null), results);
        checkbox = findInput(dialog.getElement());
        assertFalse(isIndeterminate(checkbox));
        assertFalse(checkbox.isChecked());

        fireChange(checkbox);
        assertTrue(isIndeterminate(checkbox));

        clickButton(dialog.getElement(), ClientMessages.Instance.get().ok());
        assertEquals(1, results.size());
        assertNull(PValue.get3SBooleanValue(results.get(0).getPValue()));
    }

    public void testFileButtonStartsChooserAndCancelCancels() {
        GCustomStaticFormatFileType fileType = new GCustomStaticFormatFileType();
        fileType.validExtensions = Collections.singletonList("txt");

        List<GUserInputResult> results = new ArrayList<>();
        InputDialog dialog = showDialog(new GRequestUserInputAction(fileType, null, false, true, null, null, null), results);
        // file input commits automatically after upload, so there is no OK button
        assertNull(findButton(dialog.getElement(), ClientMessages.Instance.get().ok()));

        Element clickedFileInput = JsniTestSupport.captureFileInputClick(
                () -> clickButton(dialog.getElement(), ClientMessages.Instance.get().chooseFile()));
        assertNotNull(clickedFileInput);
        assertEquals("file", clickedFileInput.getAttribute("type"));
        assertTrue(clickedFileInput.getPropertyBoolean("multiple"));
        assertEquals(".txt", clickedFileInput.getAttribute("accept"));

        // chooser's cancel cancels the input
        fireOnCancel(clickedFileInput);
        assertEquals(1, results.size());
        assertSame(GUserInputResult.canceled, results.get(0));
        assertFalse(dialog.isAttached());
    }

    public void testFileOpensChooserAtOnceWithUserActivation() {
        GCustomStaticFormatFileType fileType = new GCustomStaticFormatFileType();
        fileType.validExtensions = Collections.singletonList("txt");

        List<GUserInputResult> results = new ArrayList<>();
        InputDialog[] dialog = new InputDialog[1];
        Element[] clickedFileInput = new Element[1];
        JsniTestSupport.withUserActivation(Boolean.TRUE, () ->
                clickedFileInput[0] = JsniTestSupport.captureFileInputClick(() ->
                        dialog[0] = showDialog(new GRequestUserInputAction(fileType, null, false, true, null, null, null), results)));

        assertNotNull(clickedFileInput[0]);
        assertEquals("file", clickedFileInput[0].getAttribute("type"));
        assertTrue(clickedFileInput[0].getPropertyBoolean("multiple"));
        assertEquals(".txt", clickedFileInput[0].getAttribute("accept"));
        assertTrue(dialog[0].isAttached());

        // chooser's cancel cancels the input as in a cell
        fireOnCancel(clickedFileInput[0]);
        assertEquals(1, results.size());
        assertSame(GUserInputResult.canceled, results.get(0));
        assertFalse(dialog[0].isAttached());
    }

    public void testFileWaitsForButtonWithoutUserActivation() {
        GCustomStaticFormatFileType fileType = new GCustomStaticFormatFileType();
        fileType.validExtensions = Collections.singletonList("txt");

        for (Boolean active : new Boolean[] { Boolean.FALSE, null }) {
            List<GUserInputResult> results = new ArrayList<>();
            InputDialog[] dialog = new InputDialog[1];
            Element[] clickedOnShow = new Element[1];
            JsniTestSupport.withUserActivation(active, () ->
                    clickedOnShow[0] = JsniTestSupport.captureFileInputClick(() ->
                            dialog[0] = showDialog(new GRequestUserInputAction(fileType, null, false, false, null, null, null), results)));

            assertNull(clickedOnShow[0]);
            assertTrue(dialog[0].isAttached());
            assertTrue(results.isEmpty());

            Element clickedOnButton = JsniTestSupport.captureFileInputClick(
                    () -> clickButton(dialog[0].getElement(), ClientMessages.Instance.get().chooseFile()));
            assertNotNull(clickedOnButton);
            assertEquals("file", clickedOnButton.getAttribute("type"));

            fireOnCancel(clickedOnButton);
            assertEquals(1, results.size());
            assertSame(GUserInputResult.canceled, results.get(0));
            assertFalse(dialog[0].isAttached());
        }
    }

    public void testFileDropStartsFileEditor() {
        GCustomStaticFormatFileType fileType = new GCustomStaticFormatFileType();
        fileType.validExtensions = Collections.singletonList("txt");

        List<GUserInputResult> results = new ArrayList<>();
        InputDialog dialog = showDialog(new GRequestUserInputAction(fileType, null, false, false, null, null, null), results);
        Element dropZone = query(dialog.getElement(), ".dialog-input-file-drop");
        assertNotNull(dropZone);

        // drop a file with an unaccepted extension: FileCellEditor.drop inspects the dropped file, rejects it, and cancels
        dispatchDropWithFile(dropZone, "photo.png");
        assertEquals(1, results.size());
        assertSame(GUserInputResult.canceled, results.get(0));
        assertFalse(dialog.isAttached());
    }

    // a file dropped while another is being sent replaces it: of the first neither the upload goes on, nor its loading box
    // comes up in a second, over the dialog or after it has closed
    public void testAFileDroppedOverOneBeingSentReplacesIt() {
        GCustomStaticFormatFileType fileType = new GCustomStaticFormatFileType();
        fileType.validExtensions = Collections.singletonList("txt");

        List<GUserInputResult> results = new ArrayList<>();
        InputDialog dialog = showDialog(new GRequestUserInputAction(fileType, null, false, false, null, null, null), results);
        Element dropZone = query(dialog.getElement(), ".dialog-input-file-drop");
        JavaScriptObject uploads = stubUploads();
        try {
            dispatchDropWithFile(dropZone, "first.txt");
            assertEquals("sent", uploadStates(uploads));
            dispatchDropWithFile(dropZone, "second.txt");
            assertEquals("aborted,sent", uploadStates(uploads));

            clickButton(dialog.getElement(), ClientMessages.Instance.get().cancel());
            assertEquals("aborted,aborted", uploadStates(uploads));
            assertEquals(1, results.size());
        } finally {
            restoreUploads(uploads);
        }
        delayTestFinish(10000);
        new Timer() {
            @Override
            public void run() {
                assertNull(query(Document.get().getDocumentElement(), ".dialog-loading-progress"));
                finishTest();
            }
        }.schedule(1500); // LoadingBox comes up in a second
    }

    // a file chosen when the one given before has been sent, and the dialog closed with it, is not sent to no one
    public void testAFileChosenAfterTheDialogHasClosedIsNotSent() {
        GCustomStaticFormatFileType fileType = new GCustomStaticFormatFileType();
        fileType.validExtensions = Collections.singletonList("txt");

        List<GUserInputResult> results = new ArrayList<>();
        InputDialog dialog = showDialog(new GRequestUserInputAction(fileType, null, false, false, null, null, null), results);
        JavaScriptObject uploads = stubUploads();
        try {
            Element chooser = JsniTestSupport.captureFileInputClick(
                    () -> clickButton(dialog.getElement(), ClientMessages.Instance.get().chooseFile()));
            dispatchDropWithFile(query(dialog.getElement(), ".dialog-input-file-drop"), "first.txt");
            finishUpload(uploads);
            assertEquals(1, results.size());
            assertFalse(dialog.isAttached());

            chooseFile(chooser, "second.txt");
            assertEquals("sent", uploadStates(uploads));
        } finally {
            restoreUploads(uploads);
        }
    }

    // The uploader queues no empty file: nothing was sent, and the input was neither given nor cancelled.
    public void testAnEmptyFileCancelsTheInput() {
        GCustomStaticFormatFileType fileType = new GCustomStaticFormatFileType();
        fileType.validExtensions = Collections.singletonList("txt");

        List<GUserInputResult> results = new ArrayList<>();
        InputDialog dialog = showDialog(new GRequestUserInputAction(fileType, null, false, false, null, null, null), results);
        dispatchDropWithFile(query(dialog.getElement(), ".dialog-input-file-drop"), "empty.txt", 0);
        assertEquals(1, results.size());
        assertSame(GUserInputResult.canceled, results.get(0));
        assertFalse(dialog.isAttached());
    }

    public void testColorRendersColorInputAndCommits() {
        List<GUserInputResult> results = new ArrayList<>();
        InputDialog dialog = showDialog(new GRequestUserInputAction(GColorType.instance, new ColorDTO("ff0000"), true, false, null, null, null), results);
        InputElement input = findInput(dialog.getElement());
        assertNotNull(input);
        assertEquals("color", input.getType());
        assertEquals("#ff0000", input.getValue());

        input.setValue("#00ff00");
        clickButton(dialog.getElement(), ClientMessages.Instance.get().ok());
        assertEquals(1, results.size());
        assertEquals(new ColorDTO("00ff00"), PValue.getValue(results.get(0).getPValue()));
    }

    public void testYearSynthesizesYearInputTypeAndStartsYearEditor() {
        assertTrue(GYearType.instance.getValueInputType().isYear());
        installAirDatepickerStub();
        try {
            List<GUserInputResult> results = new ArrayList<>();
            InputDialog dialog = showDialog(new GRequestUserInputAction(GYearType.instance, 2025, true, false, null, null, null), results);
            InputElement input = findInput(dialog.getElement());
            assertNotNull(input);
            assertEquals("2025", input.getValue());
            input.setValue("2026");
            clickButton(dialog.getElement(), ClientMessages.Instance.get().ok());
            assertEquals(1, results.size());
            assertEquals(Integer.valueOf(2026), PValue.getIntegerValue(results.get(0).getPValue()));
        } finally {
            uninstallAirDatepickerStub();
        }
    }

    public void testCustomEditorGetsFormControllerAndHidesOkWithoutGetValue() {
        JavaScriptObject fakeController = GwtClientUtils.newObject();
        registerCustomEditors();
        try {
            // custom editor with getValue: OK commits its value and form controller is passed
            List<GUserInputResult> results = new ArrayList<>();
            InputDialog dialog = new InputDialog(
                    new GRequestUserInputAction(STRING_TYPE, "old", true, false, "lsfTestInputCustomWithGetValue", null, null),
                    null, fakeController, results::add);
            dialog.show(PopupOwner.GLOBAL);
            assertSame(fakeController, getLastCustomFormController());
            assertNull(query(dialog.getElement(), ".dialog-input-editor.form-control")); // it draws its own DOM, no frame
            assertNotNull(findButton(dialog.getElement(), ClientMessages.Instance.get().ok()));
            clickButton(dialog.getElement(), ClientMessages.Instance.get().ok());
            assertEquals(1, results.size());
            assertEquals("from-getValue", PValue.getStringValue(results.get(0).getPValue()));

            // custom editor without getValue: OK is omitted; editor commits via controller.commit(value)
            results.clear();
            dialog = new InputDialog(
                    new GRequestUserInputAction(STRING_TYPE, null, false, false, "lsfTestInputCustomCommitOnly", null, null),
                    null, fakeController, results::add);
            dialog.show(PopupOwner.GLOBAL);
            assertSame(fakeController, getLastCustomFormController());
            assertNull(findButton(dialog.getElement(), ClientMessages.Instance.get().ok()));
            commitLastCustomEditor("from-commit");
            assertEquals(1, results.size());
            assertEquals("from-commit", PValue.getStringValue(results.get(0).getPValue()));
        } finally {
            unregisterCustomEditors();
        }
    }

    public void testUnsupportedTypeCancels() {
        List<GUserInputResult> results = new ArrayList<>();
        showDialog(new GRequestUserInputAction(GTSVectorType.instance, null, false, false, null, null, null), results);
        assertEquals(1, results.size());
        assertSame(GUserInputResult.canceled, results.get(0));
        assertEquals(0, countModals());
    }

    public void testFocusedControlGetsTabIndexZeroAndLogicalCommitsOnEnter() {
        List<GUserInputResult> results = new ArrayList<>();
        InputDialog dialog = showDialog(new GRequestUserInputAction(STRING_TYPE, null, false, false, null, null, null), results);
        InputElement input = findInput(dialog.getElement());
        assertEquals(0, input.getTabIndex());
        clickButton(dialog.getElement(), ClientMessages.Instance.get().cancel());

        results.clear();
        dialog = showDialog(new GRequestUserInputAction(GLogicalType.instance, null, false, false, null, null, null), results);
        InputElement checkbox = findInput(dialog.getElement());
        assertEquals(0, checkbox.getTabIndex());
        fireChange(checkbox);
        dispatchKeyDown(checkbox, 13, false);
        assertEquals(1, results.size());
        assertTrue(PValue.getBooleanValue(results.get(0).getPValue()));
        assertFalse(dialog.isAttached());
    }

    public void testCustomTextAndWindowEditorsHonorHasCommitValueAndHostClasses() {
        registerCustomEditors();
        try {
            // CustomTextCellEditor (renderInput) without getValue keeps OK and commits the input's text; its input, drawn
            // without a frame (remove-all-pmb), is framed by the host
            List<GUserInputResult> results = new ArrayList<>();
            InputDialog dialog = showDialog(
                    new GRequestUserInputAction(STRING_TYPE, null, false, false, "lsfTestInputCustomInputOnly", null, null), results);
            assertNotNull(query(dialog.getElement(), ".dialog-input-editor.form-control"));
            assertNotNull(findButton(dialog.getElement(), ClientMessages.Instance.get().ok()));
            InputElement input = findInput(dialog.getElement());
            input.setValue("typed-custom");
            clickButton(dialog.getElement(), ClientMessages.Instance.get().ok());
            assertEquals(1, results.size());
            assertEquals("typed-custom", PValue.getStringValue(results.get(0).getPValue()));

            // CustomWindowCellEditor (renderDialog) without getValue omits OK and form-control, commits via controller
            results.clear();
            dialog = showDialog(
                    new GRequestUserInputAction(STRING_TYPE, null, false, false, "lsfTestInputCustomDialogOnly", null, null), results);
            assertNotNull(query(dialog.getElement(), ".dialog-input-editor"));
            assertNull(query(dialog.getElement(), ".dialog-input-editor.form-control"));
            assertNull(findButton(dialog.getElement(), ClientMessages.Instance.get().ok()));
            commitLastCustomEditor("from-dialog");
            assertEquals(1, results.size());
            assertEquals("from-dialog", PValue.getStringValue(results.get(0).getPValue()));
        } finally {
            unregisterCustomEditors();
        }
    }

    public void testRichAndHtmlTextEditorsUseEmbeddedKeepAndMultilineStyling() {
        installRichAndAceStubs();
        try {
            // RichTextCellEditor (embedded KeepCellEditor) pre-renders RichTextCellRenderer, gets multiline class, commits & clears
            List<GUserInputResult> results = new ArrayList<>();
            InputDialog dialog = showDialog(new GRequestUserInputAction(new GRichTextType(), "<p>init</p>", true, false, null, null, null), results);
            assertNotNull(query(dialog.getElement(), ".dialog-input-editor.form-control.dialog-input-multiline"));
            assertNotNull(findButton(dialog.getElement(), ClientMessages.Instance.get().ok()));
            setStubQuillHtml(dialog.getElement(), "<p>edited</p>");
            clickButton(dialog.getElement(), ClientMessages.Instance.get().ok());
            assertEquals(1, results.size());
            assertEquals("<p>edited</p>", PValue.getStringValue(results.get(0).getPValue()));
            assertFalse(dialog.isAttached());

            // HTMLTextCellEditor gets form-control + dialog-input-multiline from GTextType.getValueInputType()
            results.clear();
            dialog = showDialog(new GRequestUserInputAction(new GHTMLTextType(), "<b>hi</b>", true, false, null, null, null), results);
            assertNotNull(query(dialog.getElement(), ".dialog-input-editor.form-control.dialog-input-multiline"));
            setStubAceValue(dialog.getElement(), "<b>bye</b>");
            clickButton(dialog.getElement(), ClientMessages.Instance.get().ok());
            assertEquals(1, results.size());
            assertEquals("<b>bye</b>", PValue.getStringValue(results.get(0).getPValue()));
            assertFalse(dialog.isAttached());
        } finally {
            uninstallRichAndAceStubs();
        }
    }

    private static InputDialog showDialog(GRequestUserInputAction action, List<GUserInputResult> results) {
        InputDialog dialog = new InputDialog(action, null, null, results::add);
        dialog.show(PopupOwner.GLOBAL);
        return dialog;
    }

    private static native InputElement findInput(Element root) /*-{
        return root.querySelector('input, textarea');
    }-*/;

    private static native Element query(Element root, String selector) /*-{
        return root.querySelector(selector);
    }-*/;

    private static native int countModals() /*-{
        return $doc.querySelectorAll('.modal-content').length;
    }-*/;

    private static native Element findButton(Element root, String text) /*-{
        var buttons = root.querySelectorAll('button');
        for (var i = 0; i < buttons.length; i++)
            if (buttons[i].textContent === text)
                return buttons[i];
        return null;
    }-*/;

    private static void clickButton(Element root, String text) {
        Element button = findButton(root, text);
        assertNotNull("button not found: " + text, button);
        clickElement(button);
    }

    private static native void clickElement(Element element) /*-{
        element.click();
    }-*/;

    private static void dispatchKeyDown(Element target, int keyCode, boolean ctrlKey) {
        dispatchKeyDown(target, keyCode, ctrlKey, false);
    }

    private static native void dispatchKeyDown(Element target, int keyCode, boolean ctrlKey, boolean shiftKey) /*-{
        var ev = new $wnd.KeyboardEvent('keydown', { keyCode: keyCode, which: keyCode, ctrlKey: ctrlKey, shiftKey: shiftKey, bubbles: true, cancelable: true });
        target.dispatchEvent(ev);
    }-*/;

    private static native void fireChange(Element target) /*-{
        target.dispatchEvent(new $wnd.Event('change', { bubbles: true, cancelable: true }));
    }-*/;

    private static native boolean isIndeterminate(Element input) /*-{
        return !!input.indeterminate;
    }-*/;

    private static native void fireOnCancel(Element input) /*-{
        if (input.oncancel)
            input.oncancel();
    }-*/;

    // the uploads' requests, answered by finishUpload only
    private static native JavaScriptObject stubUploads() /*-{
        var uploads = { xhr: window.XMLHttpRequest, formData: window.FormData, states: [] };
        window.FormData = function () { this.append = function () {}; };
        window.XMLHttpRequest = function () {
            var index;
            this.upload = { addEventListener: function () {} };
            this.addEventListener = function (type, fn) { if (type === 'load') uploads.load = fn; };
            this.open = function () {};
            this.status = 200;
            this.responseText = '';
            this.send = function () { index = uploads.states.push('sent') - 1; };
            this.abort = function () { uploads.states[index] = 'aborted'; };
        };
        return uploads;
    }-*/;

    private static native void finishUpload(JavaScriptObject uploads) /*-{
        uploads.load();
    }-*/;

    private static native void chooseFile(Element input, String fileName) /*-{
        input.onchange.call({ files: [{ name: fileName, size: 4 }] });
    }-*/;

    private static native String uploadStates(JavaScriptObject uploads) /*-{
        return uploads.states.join(',');
    }-*/;

    private static native void restoreUploads(JavaScriptObject uploads) /*-{
        window.XMLHttpRequest = uploads.xhr;
        window.FormData = uploads.formData;
    }-*/;

    private static void dispatchDropWithFile(Element dropZone, String fileName) {
        dispatchDropWithFile(dropZone, fileName, 4);
    }
    private static native void dispatchDropWithFile(Element dropZone, String fileName, int size) /*-{
        var ev = new $wnd.Event('drop', { bubbles: true, cancelable: true });
        ev.dataTransfer = { files: [{ name: fileName, size: size }] };
        dropZone.dispatchEvent(ev);
    }-*/;

    private static native void installAirDatepickerStub() /*-{
        $wnd.AirDatepicker = function (inputElement, opts) {
            this.$datepicker = $doc.createElement('div');
            this.hide = function () {};
            this.destroy = function () {};
        };
    }-*/;

    private static native void uninstallAirDatepickerStub() /*-{
        delete $wnd.AirDatepicker;
    }-*/;

    private static native void registerCustomEditors() /*-{
        $wnd._lsfLastCustomController = null;
        $wnd.lsfTestInputCustomWithGetValue = function () {
            return {
                render: function (element, controller, value) {
                    $wnd._lsfLastCustomController = controller;
                    element.textContent = value || '';
                },
                getValue: function () { return 'from-getValue'; }
            };
        };
        $wnd.lsfTestInputCustomCommitOnly = function () {
            return {
                render: function (element, controller) {
                    $wnd._lsfLastCustomController = controller;
                }
            };
        };
        $wnd.lsfTestInputCustomCancelOnClear = function () {
            var ctrl = null;
            return {
                render: function (element, controller) {
                    ctrl = controller;
                },
                getValue: function () { return 'kept'; },
                clear: function () { ctrl.cancel(); }
            };
        };
        $wnd.lsfTestInputCustomInputOnly = function () {
            return {
                renderInput: function (element, controller) {
                    $wnd._lsfLastCustomController = controller;
                }
            };
        };
        $wnd.lsfTestInputCustomDialogOnly = function () {
            return {
                renderDialog: function (element, controller) {
                    $wnd._lsfLastCustomController = controller;
                }
            };
        };
    }-*/;

    private static native void unregisterCustomEditors() /*-{
        delete $wnd._lsfLastCustomController;
        delete $wnd.lsfTestInputCustomWithGetValue;
        delete $wnd.lsfTestInputCustomCommitOnly;
        delete $wnd.lsfTestInputCustomCancelOnClear;
        delete $wnd.lsfTestInputCustomInputOnly;
        delete $wnd.lsfTestInputCustomDialogOnly;
    }-*/;

    private static native void installRichAndAceStubs() /*-{
        $wnd.mergeObjects = function (a, b) { return a; };
        $wnd.sanitizeRichText = function (v) { return v == null ? '' : v; };
        $wnd.askQuillImageWithNoReferrer = function () {};
        $wnd.Quill = function (parent, config) {
            this.root = $doc.createElement('div');
            parent.appendChild(this.root);
            this.enable = function () {};
            this.focus = function () {};
            this.getLength = function () { return this.root.innerHTML ? this.root.innerHTML.length + 1 : 1; };
            this.deleteText = function () { this.root.innerHTML = ''; };
            this.setSelection = function () {};
            this.getModule = function () { return { addHandler: function () {} }; };
            this.on = function () {};
        };
        $wnd.Quill.imports = { 'formats/bold': {}, 'formats/italic': {} };
        $wnd.Quill.register = function () {};
        $wnd.ace = {
            edit: function (el) {
                var value = '';
                return {
                    setOptions: function () {},
                    setValue: function (v) { value = v; },
                    getValue: function () { return value; },
                    focus: function () {},
                    destroy: function () {}
                };
            }
        };
    }-*/;

    private static native void uninstallRichAndAceStubs() /*-{
        delete $wnd.mergeObjects;
        delete $wnd.sanitizeRichText;
        delete $wnd.askQuillImageWithNoReferrer;
        delete $wnd.Quill;
        delete $wnd.ace;
    }-*/;

    private static native void setStubQuillHtml(Element root, String html) /*-{
        root.querySelector('.dialog-input-editor').quill.root.innerHTML = html;
    }-*/;

    private static native void setStubAceValue(Element root, String value) /*-{
        root.querySelector('.dialog-input-editor').aceEditor.setValue(value);
    }-*/;

    private static native JavaScriptObject getLastCustomFormController() /*-{
        return $wnd._lsfLastCustomController ? $wnd._lsfLastCustomController.form : null;
    }-*/;

    private static native void commitLastCustomEditor(String value) /*-{
        $wnd._lsfLastCustomController.commit(value);
    }-*/;
}

package lsfusion.gwt.client.form.property.cell.controller;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.dom.client.Document;
import com.google.gwt.dom.client.Element;
import com.google.gwt.event.dom.client.DragLeaveEvent;
import com.google.gwt.event.dom.client.DragOverEvent;
import com.google.gwt.event.dom.client.DropEvent;
import com.google.gwt.user.client.Event;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.ClientMessages;
import lsfusion.gwt.client.action.GRequestUserInputAction;
import lsfusion.gwt.client.base.FocusUtils;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.view.DialogModalWindow;
import lsfusion.gwt.client.base.view.EventHandler;
import lsfusion.gwt.client.base.view.FlexPanel;
import lsfusion.gwt.client.base.view.FormButton;
import lsfusion.gwt.client.base.view.GFlexAlignment;
import lsfusion.gwt.client.base.view.PopupOwner;
import lsfusion.gwt.client.base.view.grid.DataGrid;
import lsfusion.gwt.client.classes.GType;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.design.GFont;
import lsfusion.gwt.client.form.event.GKeyStroke;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.async.GInputList;
import lsfusion.gwt.client.form.property.cell.classes.controller.CustomReplaceCellEditor;
import lsfusion.gwt.client.form.property.cell.classes.controller.FileCellEditor;
import lsfusion.gwt.client.form.property.cell.classes.controller.RequestEmbeddedCellEditor;
import lsfusion.gwt.client.form.property.cell.classes.controller.RequestValueCellEditor;
import lsfusion.gwt.client.form.property.cell.view.CellRenderer;
import lsfusion.gwt.client.form.property.cell.view.GUserInputResult;
import lsfusion.gwt.client.form.property.cell.view.RenderContext;
import lsfusion.gwt.client.form.property.cell.view.RendererType;
import lsfusion.gwt.client.form.property.cell.view.UpdateContext;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

// Modal host for an INPUT that has no form cell to enter its value in (a navigator action, a form event, a controller
// call, a key of what a React view draws): runs the type's existing cell editor inside a standalone
// EditManager / EditContext / RenderContext / UpdateContext environment. Not GFormController.edit, as
// GDataFilterPropertyValue hosts a filter's value: the navigator has no form to edit in, and one host serves both
public class InputDialog extends DialogModalWindow implements EditManager {
    private static final ClientMessages messages = ClientMessages.Instance.get();

    private final BiConsumer<String, AsyncCallback<GFormController.GAsyncResult>> asyncValues;
    private final JavaScriptObject jsController;
    private final GPropertyDraw property;
    private final PValue oldValue;
    private final Consumer<GUserInputResult> onResult;

    private final EditorHost host;

    private RequestValueCellEditor editor;
    private CellRenderer keepRenderer;
    private FormButton chooseFileButton;
    // what the dialog gives once it is closed (hide): the editor's commit sets it, every other close leaves it cancelled
    private GUserInputResult result = GUserInputResult.canceled;

    public InputDialog(GRequestUserInputAction action, BiConsumer<String, AsyncCallback<GFormController.GAsyncResult>> asyncValues,
                       JavaScriptObject jsController, Consumer<GUserInputResult> onResult) {
        super(messages.input(), false, ModalWindowSize.FIT_CONTENT);

        this.asyncValues = asyncValues;
        this.jsController = jsController;
        this.onResult = onResult;
        this.oldValue = PValue.convertFileValue(action.oldValue);

        this.property = createProperty(action.readType);
        this.host = new EditorHost(Document.get().createDivElement());
        // a navigator input has no async-values RPC yet: omit the list so SuggestBox does not open an empty
        // loading dropdown or reject typed values client-side
        GInputList inputList = asyncValues != null ? action.inputList : null;
        this.editor = RequestValueCellEditor.create(this, property, action.readType, inputList, action.inputListActions, host, action.multipleInput, action.customChangeFunction);
        if (editor != null) {
            buildEditorBody();
            if (editor.hasCommitValue())
                addFooterWidget(new FormButton(messages.ok(), FormButton.ButtonStyle.PRIMARY, event -> onOk()));
            addFooterWidget(new FormButton(messages.cancel(), FormButton.ButtonStyle.SECONDARY, event -> hide()));
        }
    }

    private void buildEditorBody() {
        if (editor instanceof FileCellEditor) {
            // FileCellEditor.start() clicks a detached <input type="file">, which browsers ignore without transient
            // user activation; when activation is gone, a button click or a file drop supplies it and the event it expects
            FlexPanel dropZone = new FlexPanel(true);
            GwtClientUtils.addClassName(dropZone, "dialog-input-file-drop");
            chooseFileButton = new FormButton(messages.chooseFile(), FormButton.ButtonStyle.PRIMARY,
                    event -> startFileEditor(new EventHandler(Event.as(event.getNativeEvent()))));
            Label hint = new Label(messages.dropFileHere());
            GwtClientUtils.addClassName(hint, "dialog-input-file-hint");
            dropZone.add(chooseFileButton);
            dropZone.add(hint);
            dropZone.add(host);
            dropZone.addDomHandler(event -> {
                event.preventDefault();
                GwtClientUtils.addClassName(dropZone, "dialog-input-file-drop-active");
            }, DragOverEvent.getType());
            dropZone.addDomHandler(event -> GwtClientUtils.removeClassName(dropZone, "dialog-input-file-drop-active"),
                    DragLeaveEvent.getType());
            dropZone.addDomHandler(event -> {
                event.preventDefault();
                event.stopPropagation();
                GwtClientUtils.removeClassName(dropZone, "dialog-input-file-drop-active");
                startFileEditor(new EventHandler(Event.as(event.getNativeEvent())));
            }, DropEvent.getType());
            setBodyWidget(dropZone);
        } else {
            GwtClientUtils.addClassName(host, "dialog-input-editor");
            // the frame of a panel's input (PropertyDrawView.getValueElementClass), which an input editor draws its input
            // without (remove-all-pmb); a custom editor that draws its own DOM (CustomReplaceCellEditor) has none
            if (editor instanceof RequestEmbeddedCellEditor && !(editor instanceof CustomReplaceCellEditor) && property.inputType.isStretch()) {
                GwtClientUtils.addClassName(host, "form-control");
                if (property.inputType.isMultilineText())
                    GwtClientUtils.addClassName(host, "dialog-input-multiline");
            }
            setBodyWidget(host);
        }
    }

    private static GPropertyDraw createProperty(GType readType) {
        GPropertyDraw property = new GPropertyDraw();
        property.cellType = readType;
        property.inputType = readType.getValueInputType();
        property.valueAlignmentHorz = GFlexAlignment.START;
        property.valueAlignmentVert = GFlexAlignment.CENTER;
        // -2 is unsized (not -1 auto-height), so multiline editors do not auto-size
        property.valueHeight = -2;
        return property;
    }

    @Override
    public void show(Integer insertIndex, PopupOwner popupOwner) {
        if (editor == null) { // a type with no editor (TSVECTOR, TSQUERY): cancelled, as GFormController.edit cancels it in a cell
            onResult.accept(GUserInputResult.canceled);
            return;
        }
        // attach to DOM before starting the editor so focus and popup positioning see a mounted element
        super.show(insertIndex, popupOwner);
        start();
    }

    private void start() {
        // editors dereference handler.event unconditionally (TextBasedCellEditor.startText, GKeyStroke)
        EventHandler startHandler = new EventHandler(Event.as(Document.get().createKeyDownEvent(false, false, false, false, 0)));
        if (editor instanceof FileCellEditor) {
            FocusUtils.focus(chooseFileButton.getElement(), FocusUtils.Reason.SHOW);
            // open the chooser at once while the user's click is still fresh; without activation click() would silently
            // do nothing, so leave the dialog's button and drop zone to supply it
            if (GwtClientUtils.hasUserActivation())
                startFileEditor(startHandler);
            return;
        }
        Element el = host.getElement();
        if (editor instanceof ReplaceCellEditor && ((ReplaceCellEditor) editor).needReplace(el, host)) {
            ((ReplaceCellEditor) editor).render(el, host, oldValue, null, null);
            if (editor == null) // a custom render may commit or cancel synchronously
                return;
        } else if (editor instanceof RequestEmbeddedCellEditor) {
            // an embedded KeepCellEditor (e.g. RichTextCellEditor) edits inside what the type's renderer drew
            keepRenderer = property.getCellRenderer(RendererType.PANEL);
            keepRenderer.render(el, host);
        }
        editor.start(startHandler, el, host, false, oldValue);
        // cell inputs are created with tabIndex=-1 (createFocusElement), which excludes them from the modal's Tab cycle
        Element focused = FocusUtils.getFocusedElement();
        if (editor != null && focused != null && el.isOrHasChild(focused) && focused.getTabIndex() < 0)
            focused.setTabIndex(0);
    }

    private void startFileEditor(EventHandler handler) {
        editor.start(handler, host.getElement(), host, false, null);
    }

    private void onOk() {
        // ENTER_PRESSED keeps CommitReason.isCancelIfInvalid() false so an invalid value leaves the dialog open, as Enter
        // leaves a cell editing
        editor.commit(host.getElement(), CommitReason.ENTER_PRESSED);
    }

    @Override
    protected void closeOnEscape() {
        hide();
    }

    private void stopEditor(boolean cancel) {
        Element el = host.getElement();
        RequestValueCellEditor currentEditor = this.editor;
        this.editor = null;
        currentEditor.stop(el, cancel, false);
        if (currentEditor instanceof ReplaceCellEditor && ((ReplaceCellEditor) currentEditor).needReplace(el, host))
            ((ReplaceCellEditor) currentEditor).clearRender(el, host, cancel);
        CellRenderer renderer = this.keepRenderer;
        this.keepRenderer = null;
        if (renderer != null)
            renderer.clearRender(el, host);
    }

    // every close ends here - the editor's commit (OK, Enter) or cancel, Cancel, Escape, a close from elsewhere -, as
    // GClassDialog gives the class it chose: the editor is stopped first, so that its dropdowns go before
    // DialogModalWindow.hide restores the focus, then the result is given once
    @Override
    public void hide() {
        if (editor == null) // stopped already: a close the editor's own stop leads to
            return;
        GUserInputResult result = this.result;
        stopEditor(result == GUserInputResult.canceled);
        super.hide();
        onResult.accept(result);
    }

    @Override
    public void getAsyncValues(String value, AsyncCallback<GFormController.GAsyncResult> callback) {
        if (asyncValues != null)
            asyncValues.accept(value, callback);
    }

    @Override
    public JavaScriptObject getFormController() {
        return jsController;
    }

    // the host gets no focus events (EditorHost), so neither comes blurred
    @Override
    public void commitEditing(GUserInputResult result, CommitReason commitReason) {
        this.result = result;
        hide();
    }

    @Override
    public void cancelEditing(CancelReason cancelReason) {
        hide();
    }

    @Override
    public boolean isThisCellEditing(CellEditor cellEditor) {
        return cellEditor == editor;
    }

    private class EditorHost extends Widget implements EditContext, RenderContext, UpdateContext {
        EditorHost(Element element) {
            setElement(element);
            // sink the grid's browser events, omitting focus events so focus-out never triggers a blur commit
            DataGrid.initSinkEvents(this);
        }

        @Override
        public void onBrowserEvent(Event event) {
            super.onBrowserEvent(event);
            // DialogModalWindow moves focus on plain Tab / Shift+Tab, so the editor must not handle it too (e.g.
            // SuggestBox would commit its highlighted suggestion)
            if (editor != null && !GKeyStroke.isPlainTabEvent(event))
                editor.onBrowserEvent(getElement(), new EventHandler(event));
        }

        @Override public RenderContext getRenderContext() { return this; }
        @Override public UpdateContext getUpdateContext() { return this; }
        @Override public GPropertyDraw getProperty() { return property; }
        @Override public GGroupObjectValue getColumnKey() { return GGroupObjectValue.EMPTY; }
        @Override public GGroupObjectValue getRowKey() { return GGroupObjectValue.EMPTY; }
        @Override public GGroupObjectValue getFullKey() { return GGroupObjectValue.EMPTY; }
        @Override public Element getEditElement() { return getElement(); }
        @Override public PValue getValue() { return oldValue; }
        @Override public void setValue(PValue value) {}
        @Override public Element getFocusElement() { return getElement(); }
        @Override public boolean isFocusable() { return true; }
        @Override public Object forceSetFocus() { return null; }
        @Override public void restoreSetFocus(Object forceSetFocus) {}
        @Override public boolean isSetLastBlurred() { return false; }
        @Override public boolean canUseChangeValueForRendering(GType type) { return false; }
        @Override public RendererType getRendererType() { return RendererType.PANEL; }
        @Override public Widget getPopupOwnerWidget() { return InputDialog.this; }
        @Override public GFormController getForm() { return null; }
        @Override public boolean globalCaptionIsDrawn() { return false; }
        @Override public Boolean isPropertyReadOnly() { return null; } // null means editable (false is read-only)
        @Override public boolean isTabFocusable() { return true; }
        @Override public GFont getFont() { return null; }
        @Override public boolean isInputRemoveAllPMB() { return false; }
        @Override public String getPattern() { return null; }
        @Override public String getRegexp() { return null; }
        @Override public String getRegexpMessage() { return null; }
        @Override public String getDefaultValue() { return null; }
        @Override public boolean isSelectedRow() { return true; }
    }
}

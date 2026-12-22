package lsfusion.gwt.client.form.property.cell.classes.controller;

import com.google.gwt.core.client.JsArray;
import com.google.gwt.dom.client.Document;
import com.google.gwt.dom.client.Element;
import com.google.gwt.dom.client.InputElement;
import com.google.gwt.user.client.Event;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.ui.SimplePanel;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.ClientMessages;
import lsfusion.gwt.client.base.GProgressBar;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.GwtSharedUtils;
import lsfusion.gwt.client.base.view.*;
import lsfusion.gwt.client.classes.data.GFileType;
import lsfusion.gwt.client.form.event.GKeyStroke;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.cell.classes.GFilesDTO;
import lsfusion.gwt.client.form.property.cell.controller.EditManager;
import lsfusion.gwt.client.form.property.cell.controller.KeepCellEditor;
import lsfusion.gwt.client.form.property.cell.view.RenderContext;
import lsfusion.gwt.client.form.property.cell.view.GUserInputResult;
import org.moxieapps.gwt.uploader.client.File;
import org.moxieapps.gwt.uploader.client.Uploader;
import org.moxieapps.gwt.uploader.client.events.UploadErrorEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class FileCellEditor extends ARequestValueCellEditor implements KeepCellEditor {

    private static final ClientMessages messages = ClientMessages.Instance.get();
    private final boolean multipleInput;
    private final Upload upload;
    private LoadingBox loadingBox;

    public FileCellEditor(EditManager editManager, boolean multipleInput, GFileType type) {
        super(editManager);
        this.multipleInput = multipleInput;
        upload = new Upload(type);
    }

    private void addFilesToUploader(JsArray files, Element parent, Widget popupOwnerWidget) {
        if (!isThisCellEditor()) // chosen after the file given before has been sent, which ended the editing
            return;

        JsArray validFiles = JsArray.createArray().cast();
        for (int i = 0; i < files.length(); i++) {
            File file = files.get(i).cast();
            if (upload.accepts(file) && (multipleInput || validFiles.length() == 0)) {
                validFiles.push(file);
            }
        }

        if(validFiles.length() == 0) {
            cancel();
            return;
        }

        stop(parent, true, false); // InputDialog starts the editor again for a file given while another is being sent: the new one replaces it

        loadingBox = new LoadingBox(this::cancel);
        upload.start(validFiles, loadingBox::setProgress, () -> {
            loadingBox.hideLoadingBox(false);
            commit(parent);
        }, error -> {
            loadingBox.hideLoadingBox(true);
            if (error != null)
                throw new RuntimeException(error);
        });
        if (upload.isUploading())
            loadingBox.showLoadingBox(new PopupOwner(popupOwnerWidget, parent));
    }

    @Override
    public void stop(Element parent, boolean cancel, boolean blurred) {
        upload.stop(cancel);
        // tie loading box to editor lifecycle: external finishEditing must not leave a stale dialog whose
        // cancel button would later re-enter cancelEditing with a null editContext (NPE on getEditElement)
        if(loadingBox != null) {
            loadingBox.hideLoadingBox(false); // false: true would re-enter cancelEditing through cancelAction
            loadingBox = null;
        }
    }

    @Override
    public PValue getCommitValue(Element parent, Integer contextAction) throws InvalidEditException {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean hasCommitValue() {
        return false;
    }

    @Override
    public GUserInputResult getCommitResult(Element parent, Integer contextAction) throws InvalidEditException {
        if (!upload.isUploaded())
            throw new InvalidEditException();
        return upload.getResult(contextAction);
    }

    @Override
    public void start(EventHandler handler, Element parent, RenderContext renderContext, boolean notFocusable, PValue oldValue) {
        Event event = handler.event;
        Widget popupOwnerWidget = renderContext.getPopupOwnerWidget();
        if(GKeyStroke.isDropEvent(event)) {
            drop(event, parent, popupOwnerWidget);
        } else {
            click(parent, createFileInputElement(), popupOwnerWidget);
        }
    }

    private void drop(Event editEvent, Element parent, Widget popupOwnerWidget) {
        JsArray droppedFiles = Uploader.getDroppedFiles(editEvent);
        addFilesToUploader(droppedFiles, parent, popupOwnerWidget);
    }

    private native void click(Element parent, Element inputElement, Widget popupOwnerWidget) /*-{
        var instance = this;

        inputElement.onchange = function () {
            instance.@FileCellEditor::addFilesToUploader(*)(this.files, parent, popupOwnerWidget);
        }

        inputElement.oncancel = function () {
            instance.@FileCellEditor::cancel()();
        }

        inputElement.click();
    }-*/;

    private InputElement createFileInputElement() {
        InputElement inputElement = Document.get().createFileInputElement();
        inputElement.setPropertyBoolean("multiple", multipleInput);
        List<String> validExtensions = upload.type.validExtensions;
        if(validExtensions != null) {
            String accept = "";
            for(String type : validExtensions)
                accept += (accept.isEmpty() ? "" : ",") + "." + type;
            inputElement.setAccept(accept);
        }
        return inputElement;
    }

    public static final class Upload {
        private final GFileType type;
        private final List<FileInfo> fileInfos = new ArrayList<>();
        private Uploader uploader;

        public Upload(GFileType type) {
            this.type = type;
        }

        // A single empty extension admits any file, as FILE does.
        public List<String> getValidExtensions() {
            List<String> extensions = type.validExtensions;
            return extensions != null && extensions.size() == 1 && extensions.get(0).isEmpty() ? null : extensions;
        }

        public boolean accepts(File file) {
            List<String> extensions = getValidExtensions();
            return extensions == null || extensions.contains(GwtClientUtils.getFileExtension(file.getName()).toLowerCase());
        }

        public boolean isUploading() {
            return uploader != null;
        }

        public void stop(boolean cancel) {
            // null the field BEFORE cancelUpload(): cancelUpload fires FILE_CANCELLED synchronously, and we
            // want that nested handler invocation to take the current != uploader early-return rather than
            // re-entering cancelEditing through cancelAction. this also makes the invariant assumed by
            // setUploadErrorHandler hold: FILE_CANCELLED reaching the body means a spontaneous cancel.
            Uploader current = uploader;
            uploader = null;
            if (cancel && current != null)
                current.cancelUpload();
        }

        public void start(JsArray files, Consumer<GProgressBar> progress, Runnable done, Consumer<String> failed) {
            fileInfos.clear();
            Uploader current = new Uploader();
            current.setUploadURL(GwtClientUtils.getUploadURL(null)) // not sure that is needed
                    .setUploadErrorHandler(event -> {
                        if (current != uploader)
                            return true;
                        uploader = null;
                        // FILE_CANCELLED on a still-current uploader means a spontaneous cancellation:
                        // stop() nulls uploader before its cancelUpload(), so its sync FILE_CANCELLED
                        // takes the current != uploader early-return above and never reaches here.
                        // Drive the editor to a cancelled terminal state instead of leaving it active without
                        // a commitable result (isUploaded() is false) — same path the non-cancelled error branch uses.
                        boolean cancelled = event.getErrorCode().equals(UploadErrorEvent.ErrorCode.FILE_CANCELLED);
                        String error = cancelled ? null : event.getMessage().endsWith(String.valueOf(-UploadErrorEvent.ErrorCode.FILE_VALIDATION_FAILED.toInt())) ?
                                messages.fileNameTooLong() : event.getMessage();
                        failed.accept(error);
                        return !cancelled;
                    })
                    .setFileQueuedHandler(event -> {
                        if (current != uploader)
                            return true;
                        File file = event.getFile();
                        fileInfos.add(new FileInfo(file.getId(), GwtSharedUtils.randomString(15), file.getName()));
                        return true;
                    })
                    .setUploadProgressHandler(event -> {
                        if (current == uploader && progress != null)
                            progress.accept(new GProgressBar(event.getFile().getName(), (int) event.getBytesComplete(), (int) event.getBytesTotal()));
                        return true;
                    })
                    .setUploadStartHandler(event -> {
                        if (current != uploader)
                            return true;
                        FileInfo file = getFileInfo(event.getFile().getId());
                        current.setUploadURL(GwtClientUtils.getUploadURL(file.filePrefix));
                        return true;
                    })
                    .setUploadSuccessHandler(event -> {
                        if (current != uploader)
                            return true;
                        getFileInfo(event.getFile().getId()).uploaded = true;
                        if (isUploaded()) {
                            uploader = null;
                            done.run();
                        }
                        return true;
                    })
                    .setUploadCompleteHandler(event -> {
                        if (current == uploader)
                            current.startUpload();
                        return true;
                    });
            uploader = current;
            try {
                current.addFilesToQueue(files);
                if (fileInfos.isEmpty()) { // the uploader queues no empty file, nor says so: there is nothing to wait for
                    uploader = null;
                    failed.accept(null);
                } else
                    current.startUpload();
            } catch (RuntimeException e) {
                uploader = null;
                throw e;
            }
        }

        public GUserInputResult getResult(Integer contextAction) {
            PValue[] values = new PValue[fileInfos.size()];
            for (int i = 0; i < values.length; i++) {
                FileInfo file = fileInfos.get(i);
                values[i] = PValue.getPValue(new GFilesDTO(file.filePrefix + "_" + file.fileName, file.fileName, type.storeName, type.validExtensions == null, type.named));
            }
            return new GUserInputResult(false, values, contextAction);
        }

        private boolean isUploaded() {
            if(fileInfos.isEmpty())
                return false;
            for (FileInfo fileInfo : fileInfos) {
                if(!fileInfo.uploaded)
                    return false;
            }
            return true;
        }

        private FileInfo getFileInfo(String fileId) {
            for (FileInfo fileInfo : fileInfos) {
                if(fileInfo.fileId.equals(fileId))
                    return fileInfo;
            }
            throw new IllegalStateException("File not found in upload queue: " + fileId);
        }
    }

    private static class FileInfo {
        public final String fileId;
        public final String filePrefix;
        public final String fileName;
        public boolean uploaded;

        private FileInfo(String fileId, String filePrefix, String fileName) {
            this.fileId = fileId;
            this.filePrefix = filePrefix;
            this.fileName = fileName;
        }
    }

    private static class LoadingBox extends DialogModalWindow {

        private final SimplePanel progressPane;
        private GProgressBar prevProgress;
        private Timer timer;
        private final Runnable cancelAction;

        public LoadingBox(Runnable cancelAction) {
            super(messages.loading(), false, ModalWindowSize.FIT_CONTENT);
            this.cancelAction = cancelAction;

            progressPane = new SimplePanel();
            GwtClientUtils.addClassName(progressPane, "dialog-loading-progress");
            setBodyWidget(progressPane);

            addFooterWidget(new FormButton(messages.cancel(), FormButton.ButtonStyle.SECONDARY, clickEvent -> hideLoadingBox(true)));
        }

        private boolean isShowing = false;
        public void showLoadingBox(PopupOwner popupOwner) {
            timer = new Timer() {
                @Override
                public void run() {
                    isShowing = true;
                    show(popupOwner);
                }
            };
            timer.schedule(1000);
        }

        public void hideLoadingBox(boolean cancel) {
            if(isShowing) {
                isShowing = false;
                hide();
            }
            if(timer != null)
                timer.cancel();

            if (cancel)
                cancelAction.run();
        }

        public void setProgress(GProgressBar progress) {
            if (prevProgress == null || !prevProgress.equals(progress)) {
                progressPane.setWidget(new ProgressBar(0, progress.total, progress.progress, new ProgressBar.TextFormatter() {
                    @Override
                    protected String getText(ProgressBar bar, double curProgress) {
                        return progress.message;
                    }
                }));
                prevProgress = progress;
            }
        }
    }
}

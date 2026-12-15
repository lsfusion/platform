package lsfusion.gwt.client.action;

public class GBeepAction extends GExecuteAction {
    public String filePath;
    public boolean async;
    //needed for it to be gwt-serializable
    @SuppressWarnings("UnusedDeclaration")
    public GBeepAction() {}

    public GBeepAction(String filePath, boolean async) {
        this.filePath = filePath;
        this.async = async;
    }

    @Override
    public void execute(GActionDispatcher dispatcher) throws Throwable {
        dispatcher.execute(this);
    }
}

package lsfusion.gwt.client.controller.remote.action.form;

public class SetTabActive extends FormRequestCountingAction<ServerResponseResult> {
    public int tabID;
    public boolean event;

    public SetTabActive() {
    }

    public SetTabActive(int tabID, boolean event) {
        this.tabID = tabID;
        this.event = event;
    }
}

package lsfusion.gwt.client.controller.remote.action.form;

public class SetTabActive extends FormRequestCountingAction<ServerResponseResult> {
    public int tabID;

    public SetTabActive() {
    }

    public SetTabActive(int tabID) {
        this.tabID = tabID;
    }
}

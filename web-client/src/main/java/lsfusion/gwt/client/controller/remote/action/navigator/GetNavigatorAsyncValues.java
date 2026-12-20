package lsfusion.gwt.client.controller.remote.action.navigator;

import lsfusion.gwt.client.base.result.ListResult;

public class GetNavigatorAsyncValues extends NavigatorPriorityAction<ListResult> {
    public String value;
    public int index;

    public GetNavigatorAsyncValues() {
    }

    public GetNavigatorAsyncValues(String value, int index) {
        this.value = value;
        this.index = index;
    }
}

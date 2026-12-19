package lsfusion.gwt.client.controller.remote.action.form;

import net.customware.gwt.dispatch.shared.Result;

public class GroupReportResult implements Result {

    // the file's download path for the user, or, for an agent's call (TableReport.returnFile), the file as the tools
    // answer it (MCPFile), as JSON
    public String file;

    public GroupReportResult() {
    }

    public GroupReportResult(String file) {
        this.file = file;
    }
}

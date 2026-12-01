package lsfusion.server.logics.controller.init;

import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.language.action.LA;
import lsfusion.server.logics.BusinessLogics;
import org.apache.log4j.Logger;

public class ExecuteOnStartedTask extends ExecuteActionTask {

    @Override
    public String getCaption() {
        return "Executing onStarted action";
    }

    @Override
    public void run(Logger logger) {
        getBL().changeCurrentDate(ThreadLocalContext.getStack());
        getBL().changeCurrentDateTimeSnapshots(ThreadLocalContext.getStack());
        super.run(logger);
    }

    @Override
    protected LA getLA(BusinessLogics BL) {
        return BL.systemEventsLM.onStarted;
    }

    @Override
    public boolean isEndLoggable() {
        return true;
    }
}

package lsfusion.server.physics.dev.debug;

public final class ActionDebugInfo extends DebugInfo {

    public final ActionDelegationType delegationType;

    public ActionDebugInfo(DebugInfo.DebugPoint point, DebugInfo.DebugPoint debuggerPoint, ActionDelegationType type, boolean needToCreateDelegate) {
        super(point, debuggerPoint, needToCreateDelegate);
        delegationType = type;
    }
}

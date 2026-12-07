package lsfusion.server.physics.dev.debug;

import lsfusion.base.Pair;
import lsfusion.server.language.metacode.MetaCodeCall;
import lsfusion.server.physics.dev.i18n.LocalizedString;

public abstract class DebugInfo {

    public static class DebugPoint {
        public final String moduleName;
        public final String path;
        public final int line;
        public final int offset;
        public boolean isInsideNonEnabledMeta;

        public final int globalLine; // as if all meta codes are expanded
        
        public String topName;
        public LocalizedString topCaption;

        // the call of a metacode that generates the code the point is in; none of a point in the code of a module itself
        public final MetaCodeCall metaCodeCall;

        public int getScriptLine() {
            return globalLine;
        }
        
        public DebugPoint(String moduleName, String path, int line, int offset, boolean isInsideNonEnabledMeta, int globalLine, String topName, LocalizedString topCaption, MetaCodeCall metaCodeCall) {
            this.moduleName = moduleName;
            this.path = path;
            this.line = line;
            this.offset = offset;
            this.isInsideNonEnabledMeta = isInsideNonEnabledMeta;

            this.globalLine = globalLine;
            
            this.topName = topName;
            this.topCaption = topCaption;

            this.metaCodeCall = metaCodeCall;
        }
        
        public boolean needToCreateDelegate() {
            return !isInsideNonEnabledMeta;
        }

        public String getFullPath() {
            return path + getLineWithOffset();
        }
        
        @Override
        public String toString() {
            return moduleName + getLineWithOffset();
        }

        private String getLineWithOffset() {
            final String openedMetaCharacter = "\u2195";
            String openedMetaSuffix = isInsideNonEnabledMeta ? openedMetaCharacter : "";
            return "(" + (line + 1) + ":" + (offset + 1) + openedMetaSuffix + ")";
        }
    }

    private final DebugPoint point;
    // where the debugger stops : the point, but the end of a block the debugger stops at once the block has run
    // (ActionDelegationType.BEFORE_DELEGATE)
    private final DebugPoint debuggerPoint;
    private final boolean needToCreateDelegate;

    protected DebugInfo(DebugPoint point, boolean needToCreateDelegate) {
        this(point, point, needToCreateDelegate);
    }

    protected DebugInfo(DebugPoint point, DebugPoint debuggerPoint, boolean needToCreateDelegate) {
        this.point = point;
        this.debuggerPoint = debuggerPoint;
        this.needToCreateDelegate = needToCreateDelegate;
    }

    public Pair<String, Integer> getDebuggerModuleLine() {
        return new Pair<>(point.moduleName, getDebuggerLine());
    }

    public String getDebuggerMethodName(boolean firstInLine) {
        return "action_" + getDebuggerLine() + (firstInLine ? "" : "_" + getDebuggerOffset());
    }

    public int getDebuggerLine() {
        return debuggerPoint.line;
    }
    
    public int getDebuggerOffset() {
        return debuggerPoint.offset;
    }   
    
    @Override
    public String toString() {
        return point.toString();
    }

    public boolean needToCreateDelegate() {
        return needToCreateDelegate && point.needToCreateDelegate();    
    } 
    
    public String getModuleName() {
        return point.moduleName;
    }

    public DebugPoint getPoint() {
        return point;
    }
    
    public String getTopName() {
        return point.topName;
    }
    
    public LocalizedString getTopCaption() {
        return point.topCaption; 
    }
}

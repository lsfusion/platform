package lsfusion.server.physics.dev.id.resolve;

import lsfusion.base.BaseUtils;
import lsfusion.server.language.property.oraction.LAP;
import lsfusion.server.logics.LogicsModule;
import lsfusion.server.logics.classes.user.set.ResolveClassSet;

import java.util.List;

public class ResolvingErrors {

    public static abstract class ResolvingError extends Exception {
        
    }

    public static class ResolvingAmbiguousError extends ResolvingError {
        public String name;
        public List<LogicsModule> modules;

        public ResolvingAmbiguousError(List<LogicsModule> modules, String name) {
            this.modules = modules;
            this.name = name;
        }
    }

    // java не позволяет generics от throwable делать
    public static class ResolvingAmbiguousPropertyError extends ResolvingError {
        public List<NamespaceElementFinder.FoundItem<LAP<?, ?>>> foundItems;
        public String name;
        public final String callName; // the name resolved, without the signature the source may add to name
        public final List<ResolveClassSet> callClasses; // the classes of the arguments, null for an unknown one; no list when the use has no arguments to resolve by

        public <L extends LAP<?,?>> ResolvingAmbiguousPropertyError(List<NamespaceElementFinder.FoundItem<L>> items, String name, List<ResolveClassSet> callClasses) {
            foundItems = BaseUtils.<List<NamespaceElementFinder.FoundItem<LAP<?, ?>>>>immutableCast(items);
            this.name = name;
            this.callName = name;
            this.callClasses = callClasses;
        }
    }

    public static class ResolvingNamespaceError extends ResolvingError {
        public String namespaceName;

        public ResolvingNamespaceError(String namespaceName) {
            this.namespaceName = namespaceName;
        }
    }
}

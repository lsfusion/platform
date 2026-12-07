package lsfusion.server.physics.admin.mcp;

import lsfusion.base.col.ListFact;
import lsfusion.base.col.MapFact;
import lsfusion.base.col.SetFact;
import lsfusion.base.col.interfaces.immutable.ImList;
import lsfusion.base.col.interfaces.immutable.ImSet;
import lsfusion.base.col.interfaces.mutable.MList;
import lsfusion.base.col.interfaces.mutable.MSet;
import lsfusion.base.col.interfaces.mutable.add.MAddExclMap;
import lsfusion.base.col.interfaces.mutable.add.MAddMap;
import lsfusion.base.lambda.set.FullFunctionSet;
import lsfusion.base.lambda.set.FunctionSet;
import lsfusion.server.language.ScriptedStatement;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.language.metacode.MetaCodeFragment;
import lsfusion.server.language.property.oraction.LAP;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.logics.LogicsModule;
import lsfusion.server.logics.classes.user.ConcreteCustomClass;
import lsfusion.server.logics.classes.user.CustomClass;
import lsfusion.server.logics.classes.user.set.ResolveClassSet;
import lsfusion.server.logics.classes.user.set.ResolveOrObjectClassSet;
import lsfusion.server.logics.form.struct.FormEntity;
import lsfusion.server.logics.form.struct.group.Group;
import lsfusion.server.logics.navigator.NavigatorElement;
import lsfusion.server.logics.navigator.window.AbstractWindow;
import lsfusion.server.logics.property.oraction.ActionOrProperty;
import lsfusion.server.physics.admin.files.ClasspathFileTools;
import lsfusion.server.physics.admin.files.JsonToolArgs;
import lsfusion.server.physics.dev.debug.DebugInfo;
import lsfusion.server.physics.dev.id.name.CanonicalNameUtils;
import lsfusion.server.physics.dev.id.name.ClassCanonicalNameUtils;
import lsfusion.server.physics.dev.id.name.PropertyCanonicalNameUtils;
import lsfusion.server.physics.exec.db.table.ImplementTable;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The find elements tool: the elements the modules of the logics declare, found by name, caption, code, type, module,
 * class and by what they use. The IDE plugin's tool of the same name searches the code of a project; this one reads
 * the logics the server runs - what the modules' registries and the navigator hold once the logics is built -, so it
 * needs no sources and answers with what is deployed.
 */
public class MCPFindElements {

    static final int DEFAULT_MAX_SYMBOLS = 20_000;
    static final int MAX_MAX_SYMBOLS = 200_000;

    private static final String NAMES = "names", CAPTIONS = "captions", CONTAINS = "contains", ELEMENT_TYPES = "elementTypes", MODULES = "modules", REQUIRED_MODULES = "requiredModules",
            CLASSES = "classes", RELATED_ELEMENTS = "relatedElements", RELATED_DIRECTION = "relatedDirection", MORE_FILTERS = "moreFilters", MAX_SYMBOLS = "maxSymbols";
    // of a filter - the call is one, each of its `moreFilters` is one -, and of the call
    private static final ImSet<String> FILTER_ARGUMENTS = SetFact.toSet(NAMES, CAPTIONS, CONTAINS, ELEMENT_TYPES, MODULES, REQUIRED_MODULES, CLASSES, RELATED_ELEMENTS, RELATED_DIRECTION);
    private static final ImSet<String> ARGUMENTS = FILTER_ARGUMENTS.merge(SetFact.toSet(MORE_FILTERS, MAX_SYMBOLS));

    // an argument the tool does not take is refused, not left out of the search : a search the plugin's tool would
    // narrow by it is not to come back wider
    private static void checkArguments(JSONObject args, ImSet<String> arguments) {
        for (String argument : args.keySet())
            if (!arguments.contains(argument))
                throw new IllegalArgumentException("no argument `" + argument + "`, the arguments are " + arguments.toString(known -> "`" + known + "`", ", "));
    }

    // one of `names`, as a check of an element's own name and of its canonical name
    private interface NameFilter {
        boolean matches(String name, String canonicalName);
    }

    // letters of any language with their marks, digits and `_`
    private static final Pattern WORD = Pattern.compile("\\w+", Pattern.UNICODE_CHARACTER_CLASS);
    // of a canonical name : the names of the parameters' classes, a set of them in the brackets of
    // ClassCanonicalNameUtils. It is told by its form, not read by the platform's parser of canonical names, which is
    // made for the names the platform writes and fails on other strings in more ways than a refusal
    private static final Pattern SIGNATURE = Pattern.compile("\\[[a-zA-Z0-9_.,?(){}]*]");

    // a name of a built-in class, with its parameters too (STRING[10], INTERVAL[DATE]). The platform's reader of such
    // names is made for what its parser has read : it asserts that a name has no blank, and a length no number holds
    // fails in it
    private static boolean isBuiltInClass(String className) {
        if (className.contains(" "))
            return false;
        try {
            return ClassCanonicalNameUtils.getScriptedDataClass(className) != null;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    // whose usages `relatedElements` asks for
    enum Direction {
        BOTH("both"), USES("uses"), USED("used");

        final String name;

        Direction(String name) {
            this.name = name;
        }
    }

    // one of `relatedElements` : an element by its type and name - the canonical one, or the one without the namespace,
    // for every namespace that has it; of a property or an action with its signature or, for every one of the name,
    // without -, or by where its statement is
    private static class Seed {
        // Module(line:column), as the answer gives a location
        private static final Pattern LOCATION = Pattern.compile("(.+)\\((\\d{1,9}):(\\d{1,9})\\)");

        private final String seed;
        private final MCPElement.Type type; // null - by the location
        private final String name;

        private Seed(String seed) {
            this.seed = seed;
            int colon = seed.indexOf(':');
            type = colon >= 0 ? MCPElement.Type.get(seed.substring(0, colon)) : null;
            name = type != null ? seed.substring(colon + 1) : null;
        }

        private boolean is(MCPElement<?> element) {
            if (type == null) {
                if (isAt(element.getDebugPoint()))
                    return true;
                for (ScriptedStatement extension : element.getExtensions(FullFunctionSet.instance()))
                    if (isAt(extension.debugPoint))
                        return true;
                return false;
            }
            if (element.type != type)
                return false;
            String canonicalName = element.getCanonicalName();
            return canonicalName != null && (isName(canonicalName) || isName(canonicalName.substring(canonicalName.indexOf('.') + 1)));
        }

        private boolean isAt(DebugInfo.DebugPoint point) {
            return point != null && seed.equals(point.toString());
        }

        // the name is the whole of it, or all of it but the signature
        private boolean isName(String elementName) {
            return elementName.equals(name) || elementName.startsWith(name + PropertyCanonicalNameUtils.signatureLBracket);
        }

        // the elements it gives : those it is; by a location no statement starts at - those of the statement that has the
        // location inside, the innermost of such. A statement of an element is its own or one that extends it, of
        // whatever module
        private ImList<MCPElement<?>> of(ImList<MCPElement<?>> elements) {
            ImList<MCPElement<?>> exact = elements.filterList(this::is);
            Matcher location;
            if (!exact.isEmpty() || type != null || !(location = LOCATION.matcher(seed)).matches())
                return exact;

            String module = location.group(1);
            long position = getPosition(Integer.parseInt(location.group(2)) - 1, Integer.parseInt(location.group(3)) - 1); // a point counts from 0
            long innermost = -1;
            MList<MCPElement<?>> mInside = ListFact.mList();
            for (MCPElement<?> element : elements) {
                long start = getStart(element.getDebugPoint(), element.getCode(), module, position);
                for (ScriptedStatement extension : element.getExtensions(FullFunctionSet.instance()))
                    start = Math.max(start, getStart(extension.debugPoint, extension.script, module, position));
                if (start >= 0 && start >= innermost) {
                    if (start > innermost)
                        mInside = ListFact.mList();
                    innermost = start;
                    mInside.add(element);
                }
            }
            return mInside.immutableList();
        }

        // where the statement starts, if the position is inside it, or -1. A statement ends where the lines of its text
        // end; in the code a metacode generates and the file has not the lines are counted with the metacodes expanded,
        // so a location there is taken only as an answer gives it
        private static long getStart(DebugInfo.DebugPoint point, String code, String module, long position) {
            if (point == null || code == null || point.isInsideNonEnabledMeta || !point.moduleName.equals(module))
                return -1;
            int lines = StringUtils.countMatches(code, '\n');
            long start = getPosition(point.line, point.offset);
            long end = getPosition(point.line + lines, lines == 0 ? point.offset + code.length() : code.length() - code.lastIndexOf('\n') - 1);
            return start <= position && position < end ? start : -1;
        }

        // a line and a place in it as one number, to compare the positions of a module's code
        private static long getPosition(int line, int offset) {
            return ((long) line << 32) + offset;
        }
    }

    // what an element is to be for the search to find it : every part that is given holds
    private class Filter {
        private final ImList<NameFilter> names;
        private final ImList<String> captions;
        private final ImList<Predicate<String>> contains;
        private final ImSet<MCPElement.Type> types;
        private final FunctionSet<String> modules; // of what the answer shows; all, if none is given
        private final ImList<CustomClass> classes;
        private final ImList<Seed> related;
        private final Direction relatedDirection;

        private Filter(BusinessLogics BL, JSONObject args) {
            names = JsonToolArgs.getStrings(args, NAMES).mapListValues(this::getNameFilter);
            captions = JsonToolArgs.getStrings(args, CAPTIONS);
            contains = JsonToolArgs.getStrings(args, CONTAINS).mapListValues(this::getTextFilter);

            ImList<String> typeNames = JsonToolArgs.getStrings(args, ELEMENT_TYPES);
            types = typeNames.isEmpty() ? SetFact.toSet(MCPElement.Type.values()) : typeNames.mapListValues(typeName -> {
                MCPElement.Type elementType = MCPElement.Type.get(typeName);
                if (elementType != null)
                    return elementType;
                throw new IllegalArgumentException("`" + ELEMENT_TYPES + "`: no type `" + typeName + "`, the types are " + ListFact.toList(MCPElement.Type.values()).toString(type -> "`" + type.name + "`", ", "));
            }).getCol().toSet();

            ImList<String> moduleNames = JsonToolArgs.getStrings(args, MODULES);
            boolean requiredModules = JsonToolArgs.getBoolean(args, REQUIRED_MODULES, true);
            if (moduleNames.isEmpty())
                modules = FullFunctionSet.instance();
            else {
                ImList<LogicsModule> given = moduleNames.mapListValues(moduleName -> {
                    LogicsModule module = BL.getSysModule(moduleName);
                    if (module == null)
                        throw new IllegalArgumentException("`" + MODULES + "`: no module `" + moduleName + "`");
                    return module;
                });
                MSet<String> mModules = SetFact.mSet();
                for (LogicsModule module : BL.getLogicModules())
                    for (LogicsModule givenModule : given)
                        if (requiredModules ? givenModule.visible.contains(module.getVersion()) : givenModule == module)
                            mModules.add(module.getName());
                modules = mModules.immutable();
            }

            // a class by its canonical name, or by its own, for every namespace that has it
            MList<CustomClass> mClasses = ListFact.mList();
            for (String className : JsonToolArgs.getStrings(args, CLASSES)) {
                int before = mClasses.size();
                for (LogicsModule module : BL.getLogicModules())
                    for (CustomClass cls : module.getClasses())
                        if (cls.getCanonicalName().equals(className) || CanonicalNameUtils.getName(cls.getCanonicalName()).equals(className))
                            mClasses.add(cls);
                if (mClasses.size() == before)
                    throw new IllegalArgumentException("`" + CLASSES + "`: " + (isBuiltInClass(className)
                            ? "`" + className + "` is a built-in class, and the filter is by the classes declared with `CLASS`: an object of them is what an element takes"
                            : "no class `" + className + "`"));
            }
            classes = mClasses.immutableList();

            related = JsonToolArgs.getStrings(args, RELATED_ELEMENTS).mapListValues(Seed::new);
            String directionName = JsonToolArgs.getString(args, RELATED_DIRECTION);
            Direction direction = directionName == null ? Direction.BOTH : null;
            for (Direction relatedDirection : Direction.values())
                if (relatedDirection.name.equals(directionName))
                    direction = relatedDirection;
            if (direction == null)
                throw new IllegalArgumentException("`" + RELATED_DIRECTION + "`: no direction `" + directionName + "`, the directions are " + ListFact.toList(Direction.values()).toString(relatedDirection -> "`" + relatedDirection.name + "`", ", "));
            relatedDirection = direction;
        }

        // a name with its namespace is an element's canonical name, whole - a property's or an action's with its
        // signature or without -; anything else is looked for in the element's own name
        private NameFilter getNameFilter(String name) {
            int signature = name.indexOf(PropertyCanonicalNameUtils.signatureLBracket);
            boolean signed = signature >= 0 && SIGNATURE.matcher(name.substring(signature)).matches();
            if (CanonicalNameUtils.isCorrect(signed ? name.substring(0, signature) : name)) {
                String unsigned = name + PropertyCanonicalNameUtils.signatureLBracket; // what the names with a signature start with
                return (elementName, canonicalName) -> canonicalName.equals(name) || !signed && canonicalName.startsWith(unsigned);
            }

            Predicate<String> filter = getTextFilter(name);
            return (elementName, canonicalName) -> filter.test(elementName);
        }

        // what is looked for in a text - an element's name, its code : a word is a part of it, in any case; anything else
        // is a regex, found in it
        private Predicate<String> getTextFilter(String sought) {
            if (WORD.matcher(sought).matches())
                return text -> StringUtils.containsIgnoreCase(text, sought);

            Pattern regex = ClasspathFileTools.compile(sought);
            return text -> {
                checkDeadline();
                try {
                    return regex.matcher(new ClasspathFileTools.DeadlineCharSequence(text, deadline)).find();
                } catch (ClasspathFileTools.RegexDeadlineException e) {
                    throw getDeadlineException();
                } catch (StackOverflowError e) { // the matcher recurses over a repetition, as deep as the text is long
                    throw new IllegalArgumentException("the regex `" + sought + "` is too deep for a text of " + text.length() + " characters");
                }
            };
        }

        // the elements it holds for : what `relatedElements` asks is asked of those the other parts hold for, a walk of
        // what they use being the costly part
        private ImList<MCPElement<?>> find(ImList<MCPElement<?>> elements) {
            ImList<MCPElement<?>> found = elements.filterList(this::matches);
            if (related.isEmpty())
                return found;

            MSet<Object> mSeeds = SetFact.mSet();
            for (Seed seed : related) {
                ImList<MCPElement<?>> seedElements = seed.of(elements);
                if (seedElements.isEmpty())
                    throw new IllegalArgumentException("`" + RELATED_ELEMENTS + "`: no element `" + seed.seed + "`");
                for (MCPElement<?> seedElement : seedElements)
                    mSeeds.add(seedElement.object);
            }
            ImSet<Object> seeds = mSeeds.immutable();

            MSet<Object> mRelatedObjects = SetFact.mSet();
            if (relatedDirection != Direction.USED)
                mRelatedObjects.addAll(getAllUses(seeds));
            if (relatedDirection != Direction.USES)
                mRelatedObjects.addAll(getUsing(found.mapListValues((MCPElement<?> element) -> element.object), seeds));
            ImSet<Object> relatedObjects = mRelatedObjects.immutable();
            return found.filterList(element -> relatedObjects.contains(element.object));
        }

        private boolean matches(MCPElement<?> element) {
            return types.contains(element.type) && isNamed(element) && isCaptioned(element) && takes(element) && isShown(element);
        }

        private boolean isNamed(MCPElement<?> element) {
            if (names.isEmpty())
                return true;
            String name = element.getName();
            if (name != null) {
                String canonicalName = element.getCanonicalName();
                for (NameFilter filter : names)
                    if (filter.matches(name, canonicalName))
                        return true;
            }
            return false;
        }

        // a caption is what a user reads and types : any text is a part of it, in any case, none a regex
        private boolean isCaptioned(MCPElement<?> element) {
            if (captions.isEmpty())
                return true;
            String caption = element.getCaption();
            if (caption != null)
                for (String part : captions)
                    if (StringUtils.containsIgnoreCase(caption, part))
                        return true;
            return false;
        }

        // something of the element is of `modules` - its own statement, or one that extends it -, and with `contains`,
        // a text of what is has one of them
        private boolean isShown(MCPElement<?> element) {
            ImList<String> codes = element.getCodes(modules);
            if (contains.isEmpty())
                return element.isIn(modules) || !codes.isEmpty();
            for (String code : codes)
                for (Predicate<String> filter : contains)
                    if (filter.test(code))
                        return true;
            return false;
        }

        // whether an object of a class of `classes` is one of the element's
        private boolean takes(MCPElement<?> element) {
            if (classes.isEmpty())
                return true;
            for (ResolveClassSet elementClass : element.getClasses())
                if (elementClass != null)
                    for (CustomClass cls : classes)
                        if (MCPFindElements.takes(elementClass, cls))
                            return true;
            return false;
        }
    }

    // by the hierarchy, as a signature is asked when a name is resolved - not by the objects there can be, or an abstract
    // class with one child would be that child. A set that also lists concrete classes answers no containsAll : its
    // parts are asked, as ResolveUpClassSet.containsAll asks them
    private static boolean takes(ResolveClassSet elementClass, CustomClass cls) {
        if (elementClass instanceof ResolveOrObjectClassSet) {
            ResolveOrObjectClassSet orClass = (ResolveOrObjectClassSet) elementClass;
            return orClass.up.has(cls) || cls instanceof ConcreteCustomClass && orClass.set.contains((ConcreteCustomClass) cls);
        }
        return elementClass.containsAll(cls.getResolveSet(), false);
    }

    // the search is to be done by then : a regex that backtracks without end is stopped, as a search of the files is,
    // and so is a walk of the usages of too many elements
    private final long deadline = System.nanoTime() + ClasspathFileTools.DEFAULT_SEARCH_TIMEOUT_SECS * 1_000_000_000L;

    private void checkDeadline() {
        if (System.nanoTime() > deadline)
            throw getDeadlineException();
    }

    private static IllegalArgumentException getDeadlineException() {
        return new IllegalArgumentException("the search was not done in " + ClasspathFileTools.DEFAULT_SEARCH_TIMEOUT_SECS + " seconds: a regex took long to match, or too many elements had their usages walked - narrow the search by its other filters");
    }

    // an element one of them holds for is found
    private final ImList<Filter> filters;
    private final int maxSymbols;

    // the element of what the logics keeps of it
    private final MAddMap<Object, MCPElement<?>> objectElements = MapFact.mAddMap(MapFact.override());
    // what each object met in a walk uses
    private final MAddExclMap<Object, ImSet<Object>> uses = MapFact.mAddExclMap();

    private MCPFindElements(BusinessLogics BL, JSONObject args) {
        checkArguments(args, ARGUMENTS);
        filters = ListFact.add(new Filter(BL, args), JsonToolArgs.getObjects(args, MORE_FILTERS).mapListValues((JSONObject filter) -> {
            checkArguments(filter, FILTER_ARGUMENTS);
            return new Filter(BL, filter);
        }));
        maxSymbols = Math.max(1, Math.min(JsonToolArgs.getInt(args, MAX_SYMBOLS, DEFAULT_MAX_SYMBOLS), MAX_MAX_SYMBOLS));
    }

    public static JSONObject find(BusinessLogics BL, JSONObject args) {
        return new MCPFindElements(BL, args).find(BL);
    }

    private ImList<MCPElement<?>> getElements(BusinessLogics BL) {
        MList<MCPElement<?>> mElements = ListFact.mList();
        for (LogicsModule module : BL.getLogicModules()) {
            MList<LogicsModule> mRequired = ListFact.mList();
            for (String requiredName : module.getRequiredNames())
                mRequired.add(BL.getSysModule(requiredName));
            mElements.add(new MCPElement.ModuleElement(module, mRequired.immutableList()));

            for (CustomClass cls : module.getClasses())
                mElements.add(new MCPElement.ClassElement(cls, module));

            for (LAP<?, ?> lap : module.getNamedLAPs())
                // an identifier of the language starts with a letter : a name that does not is one the platform makes for
                // an element of the code - its policy, its log, a table's class, a form's navigator action -, no element of it
                if (Character.isLetter(lap.getActionOrProperty().getName().charAt(0)))
                    mElements.add(new MCPElement.ActionOrPropertyElement(lap, module));

            for (FormEntity form : module.getNamedForms())
                mElements.add(new MCPElement.FormElement(form, module));

            for (Group group : module.getGroups())
                mElements.add(new MCPElement.GroupElement(group, module));

            for (ImplementTable table : module.getTables())
                mElements.add(new MCPElement.TableElement(table, module));

            for (MetaCodeFragment metaCode : module.getMetaCodeFragments())
                mElements.add(new MCPElement.MetaCodeElement(metaCode, module));
        }

        for (NavigatorElement element : BL.LM.navigator.getElements())
            mElements.add(new MCPElement.NavigatorElementElement(element));

        for (AbstractWindow window : BL.LM.navigator.getWindows())
            mElements.add(new MCPElement.WindowElement(window));

        // the statements that declare no element by a name, after the elements : one that extends an element is that
        // element's, the others are elements themselves
        for (int i = 0, size = mElements.size(); i < size; i++)
            objectElements.add(mElements.get(i).object, mElements.get(i));
        for (LogicsModule module : BL.getLogicModules())
            for (ScriptedStatement statement : ((ScriptingLogicsModule) module).getStatements()) // every module is a scripted one
                if (statement.type == ScriptedStatement.Type.EXTEND) {
                    // what a statement extends is an element a statement declares; one the search has no element of -
                    // a property or an action the platform makes - has no item to show the statement in
                    MCPElement<?> extended = objectElements.get(statement.element);
                    if (extended != null)
                        ((MCPElement.DeclaredElement<?>) extended).addExtension(statement);
                } else {
                    MCPElement<?> element = new MCPElement.StatementElement(statement, module);
                    mElements.add(element);
                    objectElements.add(statement, element);
                }

        return mElements.immutableList();
    }

    private JSONObject find(BusinessLogics BL) {
        ImList<MCPElement<?>> elements = getElements(BL);

        // a found element with the modules of what is shown of it : those of the filters that hold for it
        MAddMap<MCPElement<?>, FunctionSet<String>> shown = MapFact.mAddMap(MapFact.override());
        for (Filter filter : filters)
            for (MCPElement<?> element : filter.find(elements)) {
                FunctionSet<String> modules = shown.get(element);
                shown.add(element, modules != null ? mergeModules(modules, filter.modules) : filter.modules);
            }

        // by type, then by name; the statements that declare none stay as the modules have them
        return getAnswer(elements.filterList(shown::containsKey).getCol().sort(
                Comparator.comparing((MCPElement<?> element) -> element.type).thenComparing(MCPElement::getCanonicalName, Comparator.nullsFirst(Comparator.naturalOrder()))), shown);
    }

    // the modules of two filters : all, where a filter gives none, and else a set of them - one set of the two, not a
    // chain as long as the filters that hold for an element are many
    private static FunctionSet<String> mergeModules(FunctionSet<String> modules1, FunctionSet<String> modules2) {
        return modules1.isFull() || modules2.isFull() ? FullFunctionSet.instance() : ((ImSet<String>) modules1).merge((ImSet<String>) modules2);
    }

    // what an object uses : an element - as its kind tells, and what the statements that extend it are made of; a
    // property or an action that is none - one of no name, or one the platform makes for an element - what it is made of
    private ImSet<Object> getUses(Object object) {
        ImSet<Object> objectUses = uses.get(object);
        if (objectUses == null) {
            MCPElement<?> element = objectElements.get(object);
            objectUses = element != null ? element.getUses().merge(element.getExtensionsUses()) : object instanceof ActionOrProperty ? MCPElement.getUses((ActionOrProperty<?>) object) : SetFact.EMPTY();
            uses.exclAdd(object, objectUses);
            checkDeadline(); // after : what an action uses is read through its compile, which is not interrupted
        }
        return objectUses;
    }

    // everything the objects use, themselves and through what they use; the objects are among it
    private ImSet<Object> getAllUses(Iterable<Object> objects) {
        MSet<Object> mAllUses = SetFact.mSet();
        Deque<Object> walked = new ArrayDeque<>();
        for (Object object : objects)
            if (!mAllUses.add(object))
                walked.add(object);
        while (!walked.isEmpty())
            for (Object use : getUses(walked.remove()))
                if (!mAllUses.add(use))
                    walked.add(use);
        return mAllUses.immutable();
    }

    // those of the objects that use one of the seeds, themselves or through what they use; a seed among the objects is one
    private ImSet<Object> getUsing(Iterable<Object> objects, ImSet<Object> seeds) {
        MAddExclMap<Object, MList<Object>> usedBy = MapFact.mAddExclMap();
        for (Object object : getAllUses(objects)) {
            checkDeadline();
            for (Object use : getUses(object)) {
                MList<Object> mUsedBy = usedBy.get(use);
                if (mUsedBy == null) {
                    mUsedBy = ListFact.mList();
                    usedBy.exclAdd(use, mUsedBy);
                }
                mUsedBy.add(object);
            }
        }

        MSet<Object> mUsing = SetFact.mSet();
        Deque<Object> walked = new ArrayDeque<>();
        for (Object seed : seeds)
            if (!mUsing.add(seed))
                walked.add(seed);
        while (!walked.isEmpty()) {
            checkDeadline();
            MList<Object> mUsedBy = usedBy.get(walked.remove());
            if (mUsedBy != null)
                for (int i = 0, size = mUsedBy.size(); i < size; i++)
                    if (!mUsing.add(mUsedBy.get(i)))
                        walked.add(mUsedBy.get(i));
        }
        return mUsing.immutable();
    }

    // within maxSymbols : every element with its code where the answer holds that; else every code cut to its start -
    // the longest with which the answer holds every element, each element saying as much of itself as the others; else,
    // where it does not hold them with no code at all, the first of them
    private JSONObject getAnswer(ImList<MCPElement<?>> found, MAddMap<MCPElement<?>, FunctionSet<String>> shown) {
        JSONObject answer = new JSONObject().put("total", found.size());
        ImList<JSONObject> items = getHeld(found, shown, Integer.MAX_VALUE, answer);
        if (items.size() < found.size()) {
            answer.put("truncated", true);
            items = getHeld(found, shown, 0, answer);
            // the start of a code the answer holds every element with, and the one it does not : a code of maxSymbols
            // is over the cap by itself
            int held = 0, over = maxSymbols;
            while (items.size() == found.size() && over - held > 1) {
                int codeSymbols = (held + over) >>> 1;
                ImList<JSONObject> cutItems = getHeld(found, shown, codeSymbols, answer);
                if (cutItems.size() == found.size()) {
                    held = codeSymbols;
                    items = cutItems;
                } else
                    over = codeSymbols;
            }
        }
        return answer.put("items", new JSONArray(items.toJavaList()));
    }

    // the items of the elements, from the first, that the answer holds : no item is made past them, a search of
    // everything being cut to its first elements
    private ImList<JSONObject> getHeld(ImList<MCPElement<?>> found, MAddMap<MCPElement<?>, FunctionSet<String>> shown, int codeSymbols, JSONObject answer) {
        int symbols = answer.put("items", new JSONArray()).toString().length();
        MList<JSONObject> mHeld = ListFact.mList();
        for (MCPElement<?> element : found) {
            JSONObject item = element.toJSON(codeSymbols, shown.get(element));
            symbols += item.toString().length() + (mHeld.size() > 0 ? 1 : 0);
            if (symbols > maxSymbols)
                break;
            mHeld.add(item);
        }
        return mHeld.immutableList();
    }
}

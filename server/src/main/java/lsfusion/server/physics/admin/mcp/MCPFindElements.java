package lsfusion.server.physics.admin.mcp;

import lsfusion.base.BaseUtils;
import lsfusion.base.col.ListFact;
import lsfusion.base.col.MapFact;
import lsfusion.base.col.SetFact;
import lsfusion.base.col.interfaces.immutable.ImList;
import lsfusion.base.col.interfaces.immutable.ImMap;
import lsfusion.base.col.interfaces.immutable.ImSet;
import lsfusion.base.col.interfaces.mutable.MList;
import lsfusion.base.col.interfaces.mutable.MSet;
import lsfusion.base.col.interfaces.mutable.add.MAddMap;
import lsfusion.base.lambda.set.FullFunctionSet;
import lsfusion.base.lambda.set.FunctionSet;
import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.language.ScriptedStatement;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.logics.LogicsModule;
import lsfusion.server.logics.classes.data.DataClass;
import lsfusion.server.logics.classes.user.ConcreteCustomClass;
import lsfusion.server.logics.classes.user.CustomClass;
import lsfusion.server.logics.classes.user.set.ResolveClassSet;
import lsfusion.server.logics.classes.user.set.ResolveOrObjectClassSet;
import lsfusion.server.logics.classes.user.set.ResolveUpClassSet;
import lsfusion.server.physics.admin.files.ClasspathFileTools;
import lsfusion.server.physics.admin.files.JsonToolArgs;
import lsfusion.server.physics.dev.debug.DebugInfo;
import lsfusion.server.physics.dev.id.name.CanonicalNameUtils;
import lsfusion.server.physics.dev.id.name.ClassCanonicalNameUtils;
import lsfusion.server.physics.dev.id.name.PropertyCanonicalNameUtils;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Comparator;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The find elements tool: the elements the modules of the logics declare, found by name, caption, code, type, module,
 * class and by what they use. The IDE plugin's tool of the same name searches the code of a project; this one reads
 * the logics the server runs - what the modules' registries and the navigator hold once the logics is built -, so it
 * needs no sources and answers with what is deployed.
 */
class MCPFindElements {

    static final int DEFAULT_MIN_SYMBOLS = 1_000;
    static final int DEFAULT_MAX_SYMBOLS = 20_000;
    static final int MAX_MAX_SYMBOLS = 200_000;
    private static final int MAX_LEFT_OUT = 100; // the elements a cut answer has no room for, before it ends

    private static final String NAMES = "names", CAPTIONS = "captions", CONTAINS = "contains", ELEMENT_TYPES = "elementTypes", MODULES = "modules", REQUIRED_MODULES = "requiredModules",
            CLASSES = "classes", RELATED_ELEMENTS = "relatedElements", RELATED_DIRECTION = "relatedDirection", MORE_FILTERS = "moreFilters", MIN_SYMBOLS = "minSymbols", MAX_SYMBOLS = "maxSymbols";
    // of a filter - the call is one, each of its `moreFilters` is one -, and of the call
    private static final ImSet<String> FILTER_ARGUMENTS = SetFact.toSet(NAMES, CAPTIONS, CONTAINS, ELEMENT_TYPES, MODULES, REQUIRED_MODULES, CLASSES, RELATED_ELEMENTS, RELATED_DIRECTION);
    private static final ImSet<String> ARGUMENTS = FILTER_ARGUMENTS.merge(SetFact.toSet(MORE_FILTERS, MIN_SYMBOLS, MAX_SYMBOLS));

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

    // the built-in class of a name, with its parameters too (STRING[10], INTERVAL[DATE]); null - the name is of none.
    // The platform's reader of such names is made for what its parser has read : it asserts that a name has no blank,
    // and a length no number holds fails in it
    private static DataClass<?> getBuiltInClass(String className) {
        if (className.contains(" "))
            return null;
        try {
            return ClassCanonicalNameUtils.getScriptedDataClass(className);
        } catch (NumberFormatException e) {
            return null;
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
    // for every namespace that has it; of a property or an action with its signature - as its canonical name has it or
    // as the code writes one - or, for every one of the name, without -, or by where its statement is
    private static class Seed {
        // Module(line:column), as the answer gives a location
        private static final Pattern LOCATION = Pattern.compile("(.+)\\((\\d{1,9}):(\\d{1,9})\\)");

        private final String seed;
        private final MCPElement.Type type; // null - by the location
        private final String name;
        // of a location written as Module(line:column) : its module and its place there
        private final String module;
        private final long position;

        private Seed(String seed) {
            this.seed = seed;
            int colon = seed.indexOf(':');
            type = colon >= 0 ? MCPElement.Type.get(seed.substring(0, colon)) : null;
            name = type != null ? seed.substring(colon + 1) : null;
            Matcher location = LOCATION.matcher(seed);
            boolean located = type == null && location.matches();
            module = located ? location.group(1) : null;
            position = located ? getPosition(Integer.parseInt(location.group(2)) - 1, Integer.parseInt(location.group(3)) - 1) : -1; // a point counts from 0
        }

        private boolean is(MCPElement<?> element, String name) {
            if (element.type != type)
                return false;
            String canonicalName = element.getCanonicalName();
            return canonicalName != null && (isName(canonicalName, name) || isName(canonicalName.substring(canonicalName.indexOf('.') + 1), name));
        }

        // the name is the whole of it, or all of it but the signature
        private static boolean isName(String elementName, String name) {
            return elementName.equals(name) || elementName.startsWith(name + PropertyCanonicalNameUtils.signatureLBracket);
        }

        // the elements it gives : by a name - those it is; by a location - those of the statement closest to it. A
        // statement of an element is its own or one that extends it, of whatever module
        private ImList<MCPElement<?>> of(ImList<MCPElement<?>> elements) {
            if (type != null) {
                ImList<MCPElement<?>> named = elements.filterList(element -> is(element, name));
                return named.isEmpty() ? ofSignature(elements) : named;
            }

            long closest = -1;
            MList<MCPElement<?>> mClosest = ListFact.mList();
            for (MCPElement<?> element : elements) {
                long start = getStart(element.getDebugPoint(), element.getCode());
                for (ScriptedStatement extension : element.getExtensions())
                    start = Math.max(start, getStart(extension.debugPoint, extension.script));
                if (start >= 0 && start >= closest) {
                    if (start > closest)
                        mClosest = ListFact.mList();
                    closest = start;
                    mClosest.add(element);
                }
            }
            return mClosest.immutableList();
        }

        // the properties or the actions of a name with a signature no canonical name has - one written as the code
        // writes it, a class without its namespace, a built-in one with its length : those of the name whose parameters
        // are of the classes it names. Each class is told by itself, of the parameter it is written for : a name that
        // several namespaces have is the class of any of them
        private ImList<MCPElement<?>> ofSignature(ImList<MCPElement<?>> elements) {
            int signature = name.indexOf(PropertyCanonicalNameUtils.signatureLBracket);
            if (signature < 0 || !name.endsWith(PropertyCanonicalNameUtils.signatureRBracket) || type != MCPElement.Type.PROPERTY && type != MCPElement.Type.ACTION)
                return ListFact.EMPTY();

            // the classes as they are written, parted by the commas outside the brackets a class has of its own
            String written = name.substring(signature + 1, name.length() - 1);
            MList<String> mClassNames = ListFact.mList();
            int depth = 0, start = 0;
            for (int i = 0; i <= written.length(); i++) {
                char symbol = i < written.length() ? written.charAt(i) : ',';
                if (symbol == '[' || symbol == '(')
                    depth++;
                else if (symbol == ']' || symbol == ')')
                    depth--;
                else if (symbol == ',' && (depth == 0 || i == written.length()) && !written.trim().isEmpty()) {
                    mClassNames.add(written.substring(start, i).trim());
                    start = i + 1;
                }
            }
            ImList<String> classNames = mClassNames.immutableList();

            String unsigned = name.substring(0, signature);
            return elements.filterList(element -> is(element, unsigned) && isSignature(element.getClasses(), classNames));
        }

        private static boolean isSignature(ImList<ResolveClassSet> classes, ImList<String> classNames) {
            if (classes.size() != classNames.size())
                return false;
            for (int i = 0, size = classes.size(); i < size; i++)
                if (!isClass(classes.get(i), classNames.get(i)))
                    return false;
            return true;
        }

        // a class as the code writes one : a custom class by its name, with its namespace or without, a built-in one by
        // its name with its length
        private static boolean isClass(ResolveClassSet cls, String className) {
            if (cls == null)
                return false;
            String canonicalName = cls.getCanonicalName();
            return canonicalName.equals(className) || canonicalName.endsWith(CanonicalNameUtils.DELIMITER + className) || cls.equals(getBuiltInClass(className));
        }

        // how close a statement is to the location : the closest starts there; then the one that has it inside, the
        // later it starts the closer - the innermost; -1 - one the location is not of. A statement ends where the lines
        // of its text end; in the code a metacode generates and the file has not the lines are counted with the
        // metacodes expanded, so a location there is taken only as an answer gives it
        private long getStart(DebugInfo.DebugPoint point, String code) {
            if (point == null)
                return -1;
            if (seed.equals(point.toString()))
                return Long.MAX_VALUE;
            if (code == null || point.isInsideNonEnabledMeta || !point.moduleName.equals(module))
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
        private final ImList<String> givenNames;
        private final ImList<NameFilter> names;
        private final ImList<String> captions;
        private final ImList<Predicate<String>> contains;
        private final ImSet<MCPElement.Type> types;
        private final ImSet<String> givenModules;
        private final FunctionSet<String> modules; // of what the answer shows : these, and unless it says otherwise what they require; all, if none is given
        private final ImList<CustomClass> classes;
        private final ImMap<CustomClass, Integer> classSteps; // they and the classes they inherit, with the steps up to each
        private final ImSet<Object> seeds; // what the elements `relatedElements` gives are for the logics; none - no such part
        private final Direction relatedDirection;

        private Filter(BusinessLogics BL, JSONObject args) {
            givenNames = JsonToolArgs.getStrings(args, NAMES);
            names = givenNames.mapListValues(this::getNameFilter);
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
            givenModules = moduleNames.getCol().toSet();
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
                        if (cls.getCanonicalName().equals(className) || cls.getCanonicalName().endsWith(CanonicalNameUtils.DELIMITER + className))
                            mClasses.add(cls);
                if (mClasses.size() == before)
                    throw new IllegalArgumentException("`" + CLASSES + "`: " + (getBuiltInClass(className) != null
                            ? "`" + className + "` is a built-in class, and the filter is by the classes declared with `CLASS`: an object of them is what an element takes"
                            : "no class `" + className + "`"));
            }
            classes = mClasses.immutableList();
            classSteps = elements.walk(classes, CustomClass::getParentsIt);

            MSet<Object> mSeeds = SetFact.mSet();
            for (String related : JsonToolArgs.getStrings(args, RELATED_ELEMENTS)) {
                ImList<MCPElement<?>> seedElements = new Seed(related).of(elements.list);
                if (seedElements.isEmpty())
                    throw new IllegalArgumentException("`" + RELATED_ELEMENTS + "`: no element `" + related + "`");
                for (MCPElement<?> seedElement : seedElements)
                    mSeeds.add(seedElement.object);
            }
            seeds = mSeeds.immutable();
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

        // the elements it holds for - those the other parts hold for, and of them what `relatedElements` asks for -, each
        // with how far it is from what the filter gives : the steps to it from `relatedElements` and from `classes`
        private ImMap<MCPElement<?>, Integer> find(ImList<MCPElement<?>> elements) {
            ImSet<MCPElement<?>> found = elements.filterList(this::matches).getCol().toSet();
            if (seeds.isEmpty())
                return found.mapValues((MCPElement<?> element) -> getClassSteps(element));

            ImMap<Object, Integer> related = relatedDirection == Direction.USES ? getAllUses(seeds) : relatedDirection == Direction.USED ? getUsing(seeds)
                    : getAllUses(seeds).merge(getUsing(seeds), BaseUtils.addMinInt());
            return found.filterFn(element -> related.containsKey(element.object)).mapValues((MCPElement<?> element) -> getClassSteps(element) + related.get(element.object));
        }

        private boolean matches(MCPElement<?> element) {
            return types.contains(element.type) && isNamed(element) && isCaptioned(element) && getClassSteps(element) != null && isShown(element);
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

        // where an element it holds for goes among the others, the least first : an answer cut to its first ones is to hold what
        // the call names - what the given modules declare and what has its name given whole, then what these modules extend
        private int getPlace(MCPElement<?> element) {
            String name = element.getName();
            if (element.isIn(givenModules) || name != null && givenNames.containsFn(given -> name.equalsIgnoreCase(given) || Seed.isName(element.getCanonicalName(), given)))
                return 0;
            return element.getExtensions(givenModules).isEmpty() ? 2 : 1;
        }

        // something of the element is of `modules` - its own statement, or one that extends it -, and with `contains`,
        // the text of it has one of them
        private boolean isShown(MCPElement<?> element) {
            return element.isIn(modules) && contains(element.getCode()) || element.getExtensions(modules).containsFn(extension -> contains(extension.script));
        }

        // with no `contains`, any text holds, and none too : an element is shown by its module then
        private boolean contains(String code) {
            return contains.isEmpty() || code != null && contains.containsFn(filter -> filter.test(code));
        }

        // the steps up from a class of `classes` to the closest of the classes the element is declared for, an object of
        // which it takes; null - it takes an object of none
        private Integer getClassSteps(MCPElement<?> element) {
            if (classes.isEmpty())
                return 0;
            Integer steps = null;
            for (ResolveClassSet elementClass : element.getClasses())
                steps = min(steps, getClassSteps(elementClass));
            return steps;
        }

        // by the hierarchy, as a signature is asked when a name is resolved - not by the objects there can be, or an
        // abstract class with one child would be that child. A concrete class that a set lists is without its children
        private Integer getClassSteps(ResolveClassSet elementClass) {
            if (elementClass instanceof ResolveOrObjectClassSet) {
                ResolveOrObjectClassSet orClass = (ResolveOrObjectClassSet) elementClass;
                return classes.containsFn(cls -> cls instanceof ConcreteCustomClass && orClass.set.contains((ConcreteCustomClass) cls)) ? (Integer) 0 : getClassSteps(orClass.up);
            }
            Integer steps = null;
            if (elementClass instanceof ResolveUpClassSet)
                for (CustomClass cls : ((ResolveUpClassSet) elementClass).getCommonClasses())
                    steps = min(steps, classSteps.get(cls));
            return steps;
        }
    }

    // of the steps by two ways, null - there is no such way
    private static Integer min(Integer steps1, Integer steps2) {
        return steps1 == null ? steps2 : steps2 == null ? steps1 : (Integer) Math.min(steps1, steps2);
    }

    // the search is to be done by then : a regex that backtracks without end is stopped, as a search of the files is,
    // and so is a walk of the usages of too many elements
    private final long deadline;

    private void checkDeadline() {
        if (System.nanoTime() > deadline)
            throw getDeadlineException();
    }

    private static IllegalArgumentException getDeadlineException() {
        return new IllegalArgumentException("the search was not done in " + ClasspathFileTools.DEFAULT_SEARCH_TIMEOUT_SECS + " seconds: if a regex takes long to match, simplify it or narrow the search by its other filters; if none does, repeat the search");
    }

    // of the logics, kept between the calls
    private final MCPElements elements;
    // an element one of them holds for is found
    private final ImList<Filter> filters;
    private final int maxSymbols;
    private final int minSymbols;

    private MCPFindElements(MCPElements elements, JSONObject args) {
        this.elements = elements;
        BusinessLogics BL = ThreadLocalContext.getBusinessLogics();
        checkArguments(args, ARGUMENTS);
        filters = ListFact.add(new Filter(BL, args), JsonToolArgs.getObjects(args, MORE_FILTERS).mapListValues((JSONObject filter) -> {
            checkArguments(filter, FILTER_ARGUMENTS);
            return new Filter(BL, filter);
        }));
        maxSymbols = Math.max(1, Math.min(JsonToolArgs.getInt(args, MAX_SYMBOLS, DEFAULT_MAX_SYMBOLS), MAX_MAX_SYMBOLS));
        minSymbols = Math.min(JsonToolArgs.getInt(args, MIN_SYMBOLS, DEFAULT_MIN_SYMBOLS), maxSymbols);

        // what uses what is kept between the calls too, and the first call that asks for it - a call the filters of
        // which are all read, so that one that names what there is not is refused before - has it made, and before the
        // time of the search is counted : it takes as long as the logics is large, not as the search is wide, and a
        // call cut off in the middle of it would leave the next one to start it again
        if (filters.containsFn(filter -> !filter.seeds.isEmpty() && filter.relatedDirection != Direction.USES))
            elements.getUsedBy();
        deadline = System.nanoTime() + ClasspathFileTools.DEFAULT_SEARCH_TIMEOUT_SECS * 1_000_000_000L;
    }

    static JSONObject find(MCPElements elements, JSONObject args) {
        return new MCPFindElements(elements, args).find();
    }

    private JSONObject find() {
        // a found element with the modules of what is shown of it : those of the filters that hold for it
        MAddMap<MCPElement<?>, FunctionSet<String>> shown = MapFact.mAddMap(MapFact.override());
        // ... and where it goes, by the filter that gives it the first place, then the fewest steps
        MAddMap<MCPElement<?>, Integer> places = MapFact.mAddMap(MapFact.override());
        MAddMap<MCPElement<?>, Integer> steps = MapFact.mAddMap(MapFact.override());
        for (Filter filter : filters) {
            ImMap<MCPElement<?>, Integer> found = filter.find(elements.list);
            for (int i = 0, size = found.size(); i < size; i++) {
                MCPElement<?> element = found.getKey(i);
                FunctionSet<String> modules = shown.get(element);
                shown.add(element, modules != null ? BaseUtils.merge(modules, filter.modules) : filter.modules);
                int place = filter.getPlace(element), elementSteps = found.getValue(i);
                if (modules == null || place < places.get(element) || place == places.get(element) && elementSteps < steps.get(element)) {
                    places.add(element, place);
                    steps.add(element, elementSteps);
                }
            }
        }

        // what the call names first, then the nearest to what it gives; by type, then by name; the statements that declare
        // none stay as the modules have them
        return getAnswer(elements.list.filterList(shown::containsKey).getCol().sort(
                Comparator.<MCPElement<?>>comparingInt(places::get).thenComparing(steps::get).thenComparing(element -> element.type).thenComparing(MCPElement::getCanonicalName, Comparator.nullsFirst(Comparator.naturalOrder()))), shown);
    }

    // everything the objects use, themselves and through what they use; the objects are among it
    private ImMap<Object, Integer> getAllUses(ImSet<Object> objects) {
        return elements.walk(objects, object -> {
            checkDeadline();
            return elements.getUses(object);
        });
    }

    // what uses one of the seeds, itself or through what it uses; the seeds are among it
    private ImMap<Object, Integer> getUsing(ImSet<Object> seeds) {
        ImMap<Object, ImList<Object>> usedBy = elements.getUsedBy();
        return elements.walk(seeds, use -> {
            checkDeadline();
            ImList<Object> using = usedBy.get(use);
            return using != null ? using : ListFact.<Object>EMPTY();
        });
    }

    // within maxSymbols : every element whole where the answer holds that; else with as much of each as leaves room for
    // every element, each saying as much of itself as the others; else, where even the least of each does not, those of
    // the elements it has room for : fewer elements that say what they are, not all by their names alone
    private JSONObject getAnswer(ImList<MCPElement<?>> found, MAddMap<MCPElement<?>, FunctionSet<String>> shown) {
        JSONObject answer = new JSONObject().put("total", found.size());
        ImList<JSONObject> items = getHeld(found, shown, Integer.MAX_VALUE, answer);
        if (items.size() < found.size()) {
            answer.put("truncated", true);
            items = getHeld(found, shown, 0, answer);
            // the size the answer holds every element with, and one it does not : by the latter nothing is cut (MCPElement.toJSON)
            int held = 0, over = 3 * MAX_MAX_SYMBOLS;
            while (items.size() == found.size() && over - held > 1) {
                int size = (held + over) >>> 1;
                ImList<JSONObject> cutItems = getHeld(found, shown, size, answer);
                if (cutItems.size() == found.size()) {
                    held = size;
                    items = cutItems;
                } else
                    over = size;
            }
        }
        answer.put("items", new JSONArray(items.toJavaList()));

        // a short answer says too what stands around the found, the least of each, up to the first that makes it longer
        // than minSymbols
        if (!answer.has("truncated")) {
            JSONArray neighbors = new JSONArray();
            int symbols = answer.put("neighbors", neighbors).toString().length();
            if (symbols < minSymbols)
                for (MCPElement<?> neighbor : getNeighbors(found, shown)) {
                    JSONObject item = neighbor.toJSON(0, FullFunctionSet.instance());
                    symbols += item.toString().length() + (neighbors.isEmpty() ? 0 : 1);
                    if (symbols > minSymbols)
                        break;
                    neighbors.put(item);
                }
            answer.put("neighbors", neighbors.isEmpty() ? null : neighbors);
        }
        return answer;
    }

    // the other elements of the code the found stand in, the nearest to one of them first; of a found one whose own
    // statement is not shown, none
    private ImList<MCPElement<?>> getNeighbors(ImList<MCPElement<?>> found, MAddMap<MCPElement<?>, FunctionSet<String>> shown) {
        ImList<MCPElement<?>> own = found.filterList(element -> element.getDebugPoint() != null && element.isIn(shown.get(element)));
        ImList<MCPElement<?>> code = elements.getCode(own.getCol().mapMergeSetValues((MCPElement<?> element) -> element.module));
        MAddMap<MCPElement<?>, Integer> distances = MapFact.mAddMap(BaseUtils.addMinInt());
        for (MCPElement<?> element : own)
            for (int i = 0, place = code.indexOf(element); i < code.size(); i++)
                if (code.get(i).module.equals(element.module))
                    distances.add(code.get(i), Math.abs(i - place));
        return code.filterList(element -> !shown.containsKey(element)).getCol().sort(Comparator.comparingInt(distances::get));
    }

    // the items of the elements, in their order, that the answer holds. With the least of each of them, those
    // it has no room for are left out - one big form is not to hide the rest -, up to MAX_LEFT_OUT of them, a search of
    // everything being cut to its first elements; with more of the code it is only asked whether the answer holds every
    // element, so none is made past the first it does not hold
    private ImList<JSONObject> getHeld(ImList<MCPElement<?>> found, MAddMap<MCPElement<?>, FunctionSet<String>> shown, int size, JSONObject answer) {
        int symbols = answer.put("items", new JSONArray()).toString().length();
        int leftOut = 0;
        MList<JSONObject> mHeld = ListFact.mList();
        for (MCPElement<?> element : found) {
            checkDeadline();
            JSONObject item = element.toJSON(size, shown.get(element));
            int itemSymbols = item.toString().length() + (mHeld.size() > 0 ? 1 : 0);
            if (symbols + itemSymbols <= maxSymbols) {
                symbols += itemSymbols;
                mHeld.add(item);
            } else if (size > 0 || ++leftOut >= MAX_LEFT_OUT)
                break;
        }
        return mHeld.immutableList();
    }
}

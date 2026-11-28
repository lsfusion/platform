package lsfusion.server.physics.dev.module;

import lsfusion.server.logics.LogicsModule;

import java.util.*;

import static lsfusion.base.BaseUtils.isRedundantString;

public class ModuleList {
    private List<LogicsModule> modules = new ArrayList<>();

    // the modules the platform itself registers (createModules), each backing a Java LogicsModule whose fields the
    // platform reads at runtime. They are kept whatever the top module requires - dropping one leaves those fields
    // null, and every feature built on them then fails with an NPE far from here. Held as the modules themselves,
    // not their names: a module is named by its script, which is not parsed yet when they are registered.
    private final Set<LogicsModule> systemModules = new HashSet<>();

    public void add(LogicsModule module) {
        modules.add(module);
    }

    public void markAddedAsSystem() {
        systemModules.addAll(modules);
    }
    
    
    public LogicsModule get(String name) {
        return nameToModule.get(name);
    }

    public List<LogicsModule> all() {
        return modules;
    } 
    
    private Map<String, LogicsModule> nameToModule = new HashMap<>();
    private String orderDependencies;
    
    public void setOrderDependencies(String orderDependencies) {
        this.orderDependencies = orderDependencies;
    }
    
    // the modules of the logics, in order, and a module over them all : with top modules given, only the system modules,
    // the top modules and what they and that module require are kept. That module is in no graph of the modules, so its
    // requiring itself is refused here, as the check of the graph refuses it of any other : with no top modules it would
    // pass unnoticed, its requirements replaced
    public void orderModules(String topModuleNames, LogicsModule overModule) {
        if (overModule.getRequiredNames().contains(overModule.getName()))
            throw new RuntimeException(String.format("[error]:\tthere is a circular dependency between required modules: %1$s <- %1$s", overModule.getName()));
        if (!isRedundantString(topModuleNames))
            filterWithTopModule(topModuleNames, overModule);
//        outDotFile();
        Map<String, List<String>> graph = buildModuleGraphWithOrderDependencies();
        modules = dfsTopologicalSort(graph);
        addOver(overModule);
    }
    
    // a module over all the others, once they are ordered : it requires every one of them, so it comes last and sees
    // every name. What its header requires is replaced : the parse of the module checks that each is one of them
    private void addOver(LogicsModule module) {
        LinkedHashSet<String> requiredNames = new LinkedHashSet<>();
        for (LogicsModule required : modules)
            requiredNames.add(required.getName());
        module.setRequiredNames(requiredNames);
        add(module);
        putName(module);
    }

    private Map<String, List<String>> buildModuleGraphWithOrderDependencies() {
        Map<String, List<String>> graph = buildModuleGraph();

        checkCycles(graph, "there is a circular dependency between required modules");

        if (!isRedundantString(orderDependencies)) {
            addOrderDependencies(orderDependencies, graph);
            checkCycles(graph, "there is a circular dependency introduced by order dependencies");
        }
        return graph;
    }
    
    private void filterWithTopModule(String topModuleNames, LogicsModule overModule) {
        Set<LogicsModule> remainingModules = new HashSet<>();
        Queue<LogicsModule> queue = new LinkedList<>();

        // First, we always add system modules
        remainingModules.addAll(systemModules);

        // what the module over all the others requires, which its code may give : not the module itself, which is added
        // once the others are ordered
        queue.add(overModule);

        // comma-separated list of (independent) top modules, same convention as db.allowDropTables / db.allowDropModules
        for (String topModuleName : topModuleNames.split(",")) {
            topModuleName = topModuleName.trim();
            if (!topModuleName.isEmpty()) {
                LogicsModule startModule = getModuleWithCheck(topModuleName);
                if (remainingModules.add(startModule)) {
                    queue.add(startModule);
                }
            }
        }

        while (!queue.isEmpty()) {
            LogicsModule current = queue.poll();

            assert current != null;
            for (String nextModuleName : current.getRequiredNames()) {
                LogicsModule nextModule = getRequiredModuleWithCheck(nextModuleName, current.getName());
                if (!remainingModules.contains(nextModule)) {
                    remainingModules.add(nextModule);
                    queue.add(nextModule);
                }
            }
        }
        resetModules(remainingModules);
    }

    private void resetModules(Collection<LogicsModule> newModules) {
        modules.clear();
        for (LogicsModule module : newModules) {
            add(module);
        }
        fillNameToModules();
    }
    
    private LogicsModule getModuleWithCheck(String moduleName) {
        LogicsModule module = get(moduleName);
        if (module == null) {
            throw new RuntimeException(String.format("Module '%s' not found.", moduleName));
        }
        return module;
    }

    private LogicsModule getRequiredModuleWithCheck(String moduleName, String parentModuleName) {
        LogicsModule module = get(moduleName);
        if (module == null) {
            throw new RuntimeException(String.format("Error in module '%s': required module '%s' was not found.", parentModuleName, moduleName));
        }
        return module;
    }
    
    private List<LogicsModule> dfsTopologicalSort(Map<String, List<String>> graph) {
        List<LogicsModule> rootModules = getRootModules(graph);

        Set<String> visited = new LinkedHashSet<>();
        List<LogicsModule> modules = new ArrayList<>();
        for (LogicsModule rootModule : rootModules) {
            dfsModules(rootModule.getName(), graph, visited, modules);
        }
        return modules;
    }

    private void dfsModules(String curModuleName, Map<String, List<String>> graph, Set<String> visited, List<LogicsModule> out) {
        visited.add(curModuleName);
        for (String nextModuleName : graph.get(curModuleName)) {
            if (!visited.contains(nextModuleName)) {
                dfsModules(nextModuleName, graph, visited, out);
            }
        }
        out.add(nameToModule.get(curModuleName));
    }

    private List<LogicsModule> getRootModules(Map<String, List<String>> graph) {
        Set<String> rootModuleNames = new HashSet<>(graph.keySet());
        for (String moduleName : graph.keySet()) {
            for (String reqModuleName : graph.get(moduleName)) {
                rootModuleNames.remove(reqModuleName);
            }
        }
        
        List<LogicsModule> rootModules = new ArrayList<>();
        for (String moduleName : rootModuleNames) {
            rootModules.add(nameToModule.get(moduleName));
        }
        return rootModules; 
    }  
    
    private static void checkCycles(Map<String, List<String>> graph, String errorMessage) {
        Set<String> used = new HashSet<>();
        for (String vertex : graph.keySet()) {
            if (!used.contains(vertex)) {
                String foundCycle = checkCycles(vertex, new LinkedList<>(), used, graph);
                if (foundCycle != null) {
                    throw new RuntimeException("[error]:\t" + errorMessage + ": " + foundCycle);
                }
            }
        }
    }

    private static String checkCycles(String cur, LinkedList<String> way, Set<String> used, Map<String, List<String>> graph) {
        way.add(cur);
        used.add(cur);
        for (String next : graph.get(cur)) {
            if (!used.contains(next)) {
                String foundCycle = checkCycles(next, way, used, graph);
                if (foundCycle != null) {
                    return foundCycle;
                }
            } else if (way.contains(next)) {
                StringBuilder foundCycle = new StringBuilder(next);
                do {
                    foundCycle.append(" <- ").append(way.peekLast());
                } while (!Objects.equals(way.pollLast(), next));
                return foundCycle.toString();
            }
        }

        way.removeLast();
        return null;
    }

//    // Creates .dot file (grafviz) with the module hierarchy graph  
//    private void outDotFile() {
//        try {
//            FileWriter fStream = new FileWriter("D:/lsf/modules.dot");
//            BufferedWriter out = new BufferedWriter(fStream);
//            out.write("digraph Modules {\n");
//            out.write("\tsize=\"6,4\"; ratio = fill;\n");
//            out.write("\tnode [shape=box, fontsize=60, style=filled];\n");
//            out.write("\tedge [arrowsize=2];\n");
//            for (LogicsModule module : modules) {
//                for (String name : module.getRequiredNames()) {
//                    out.write("\t" + name + " -> " + module.getName() + ";\n");
//                }
//            }
//            out.write("}\n");
//            out.close();
//        } catch (Exception e) {
//        }
//    }

    private void addOrderDependencies(String orderDependencies, Map<String, List<String>> graph) {
        for (String dependencyList : orderDependencies.split(";\\s*")) {
            String dependencies[] = dependencyList.split(",\\s*");
            for (int i = 0; i < dependencies.length; ++i) {
                String moduleName2 = dependencies[i];
                if (graph.get(moduleName2) == null) {
                    throw new RuntimeException(String.format("[error]:\torder dependencies' module '%s' was not found", moduleName2));
                }

                if (i > 0) {
                    String moduleName1 = dependencies[i - 1];
                    graph.get(moduleName1).add(moduleName2);
                }
            }
        }
    }

    public Map<String, List<String>> buildModuleGraph() {
        Map<String, List<String>> graph = new HashMap<>();
        for (LogicsModule module : modules) {
            graph.put(module.getName(), new ArrayList<>());
        }

        for (LogicsModule module : modules) {
            List<String> moduleNeighbours = graph.get(module.getName());
            for (String reqModuleName : module.getRequiredNames()) {
                if (graph.get(reqModuleName) == null) {
                    throw new RuntimeException(String.format("[error]:\t%s:\trequired module '%s' was not found", module.getName(), reqModuleName));
                }
                moduleNeighbours.add(reqModuleName);
            }
        }
        return graph;
    }

    public void fillNameToModules() {
        nameToModule.clear();
        for (LogicsModule module : modules)
            putName(module);
    }

    private void putName(LogicsModule module) {
        if (nameToModule.containsKey(module.getName())) {
            throw new RuntimeException(String.format("[error]:\tmodule '%s' has already been added", module.getName()));
        }
        nameToModule.put(module.getName(), module);
    }

}

---
slug: "/Projects"
title: 'Projects'
---

*Project* is a collection of [modules](Modules.md) and additional information (pictures, report design files, etc.) that fully describe the functionality of the information system being created.

Projects, like modules, can depend on each other. A project graph should "include" a module graph. That is, if module `A` [depends](Modules.md#depends) on module `B`, then module `A` project should depend on module `B` project.

Also, as a rule, assembly automation and versioning are supported for projects (for example, assembling a single executable file with all dependencies).

### Module loading

From a technical standpoint, a project is nothing more than a set of files, so project support is not directly a part of the platform. It is assumed that external tools are used for this, from simple built-in IDEs to complex multi-purpose frameworks (such as [Maven](https://maven.apache.org/)).

By default, at startup the platform searches for all files with the lsf extension in the [classpath](Launch_parameters.md#appjava) of the application server being started, and considers them loaded modules. Modules are loaded in the order of their [dependencies](Modules.md#depends), so if `A` depends on `B` and `C`, then by default `B` is initialized first, then `C`, and only then `A`.

When several modules set one setting of one element - for example, the calculated event of a property, the use of a [constraint](Constraints.md) to filter the values offered for a property, the handler of a form event for a property, an option of a navigator element, the way a window is drawn - the setting of the module initialized later takes effect. The items several modules add to the context menu of a property go in that order too (an item added again stays as it was added first), and the aspects they add to run before or after one action follow that order, as do the actions they schedule for the [navigator](Navigator.md) with one period. This holds for modules that do not depend on each other as well: they are ordered as described here, and the result does not depend on the order in which the server happens to read them.

The above behavior can however be changed using the appropriate lsFusion application server startup parameters:

-   [`logics.includePaths`, `logics.excludePaths`](Launch_parameters.md#project) - the paths (relative to the classpath) in which the platform will look for LSF files. When specifying these parameters you can use paths to specific files (for example, `A/B/C.lsf`) as well as path templates (for example, `A/*` - all LSF files in folder `A` and all its subfolders). In addition, in these parameters you can specify several paths/path patterns at once, separated by semicolons - for example, `A.lsf; dirB/*`. The name of a JAR file in the path is ignored (that is, a file in `b.jar/C/x.lsf` is considered to have the path `C/x.lsf`). By default, `includePaths` is equal to `*` (that is, all files), and `excludedPaths` is empty.
-   [`logics.topModule`](Launch_parameters.md#project) - the name of the top module, or a comma-separated list of top modules. If this parameter is specified (not empty), not all LSF files will be loaded, but only the specified module(s) and all their [dependencies](Modules.md#depends) (the union, if several are listed), as well as the modules the code of the [`LogicsExtendCode`](System_SystemEvents.md) module depends on, with all their dependencies. By default, this parameter is considered not specified (empty). Combined with [`dryRun`](Working_parameters.md), this lets a handful of modules be validated without loading the whole project (the code of `LogicsExtendCode` is not read then, so a module only that code brings in is not loaded).
-   [`logics.orderDependencies`](Launch_parameters.md#project) - redefinition of the order of dependencies (set as module names separated by commas). Thus, if `A` depends on `B` and `C`, and this parameter contains `B` and `C`, with `C` placed before `B`, then `C` will be initialized before `B`. By default, this parameter is considered not specified (empty). That is, the `REQUIRE` order is used in the LSF files themselves.

Regardless of the parameters described above, the platform always automatically loads the following system modules: [`System`](https://github.com/lsfusion/platform/blob/master/server/src/main/lsfusion/system/System.lsf), [`Service`](https://github.com/lsfusion/platform/blob/master/server/src/main/lsfusion/system/Service.lsf), [`Reflection`](https://github.com/lsfusion/platform/blob/master/server/src/main/lsfusion/system/Reflection.lsf), [`Authentication`](https://github.com/lsfusion/platform/blob/master/server/src/main/lsfusion/system/Authentication.lsf), [`Security`](https://github.com/lsfusion/platform/blob/master/server/src/main/lsfusion/system/Security.lsf), [`SystemEvents`](https://github.com/lsfusion/platform/blob/master/server/src/main/lsfusion/system/SystemEvents.lsf), [`Email`](https://github.com/lsfusion/platform/blob/master/server/src/main/lsfusion/system/Email.lsf), [`Icon`](https://github.com/lsfusion/platform/blob/master/server/src/main/lsfusion/system/Icon.lsf), [`Scheduler`](https://github.com/lsfusion/platform/blob/master/server/src/main/lsfusion/system/Scheduler.lsf), [`Time`](https://github.com/lsfusion/platform/blob/master/server/src/main/lsfusion/system/Time.lsf), [`Utils`](https://github.com/lsfusion/platform/blob/master/server/src/main/lsfusion/system/Utils.lsf) and [`UserEvents`](https://github.com/lsfusion/platform/blob/master/server/src/main/lsfusion/system/UserEvents.lsf). Loading alone does not make their declarations available in other modules: to use any of these [system modules](System_modules.md) except `System`, a module must [depend](Modules.md#depends) on it (`REQUIRE`), directly or through other modules.

### Language

The [`CHECKED` option of the `CONSTRAINT` statement](../language/CONSTRAINT_statement.md) uses the constraint to filter the values offered for a property.

The [`BEFORE`](../language/BEFORE_statement.md) and [`AFTER`](../language/AFTER_statement.md) statements attach aspects to run before and after an action, respectively.

The [`NAVIGATOR` statement](../language/NAVIGATOR_statement.md) schedules periodic actions with `SCHEDULE`.

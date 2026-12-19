---
slug: "/MCP_server"
title: 'MCP server setup'
sidebar_label: 'MCP Server'
---

The lsFusion platform can act as an MCP server ([Model Context Protocol](https://modelcontextprotocol.io/)) for external AI clients (for example, `claude.ai`). The MCP server runs on top of the standard [HTTP API of the platform](Access_from_an_external_system.md), so no separate service has to be deployed — it is enough to configure two parameters on the application server: `enableAPI` and HTTPS. The `/mcp` endpoint itself is served by the web server (Client) of the application, not by the HTTP port of the application server — see [URL example](#example-url).

### 1. The `enableAPI` parameter {#enableapi}

This parameter controls access to the program interface through which the MCP client talks to the server (`eval/action`, `exec`, etc.). For the full description, see [Working parameters](Working_parameters.md).

| Value | Behavior |
|---|---|
| `0` | API is fully disabled (**default**) |
| `1` | Only authenticated access is allowed |
| `2` | Anonymous access is allowed — acceptable only on dev / sandbox installations |

The value `2` must not be used for the production application: it opens the API without authorization.

#### Recommended approach: enable per role

The recommended way to configure `enableAPI` in production is to keep it `0` globally and set it to `1` only for the roles that actually need to work through the MCP client (typically `Administrator`, or a dedicated role created specifically for AI access). Then only users assigned to those roles can use the MCP server.

This is done at runtime through the form `Administration > System > Settings > Parameters` — the `enableAPI` parameter with the value `1` is bound to the required role (the per-role settings mechanism is described in [Working parameters](Working_parameters.md)).

#### Alternative ways to set the value

If per-role configuration is not an option for some reason, `enableAPI` can be set in one of the standard ways (in order of increasing priority — see [Working parameters](Working_parameters.md)):

- In the project's `lsfusion.properties` — `settings.enableAPI=1`.
- In `conf/settings.properties` of a specific installation — `settings.enableAPI=1`.
- In the [Java startup parameters](Launch_parameters.md#appjava) of the application server — `-Dsettings.enableAPI=1`.
- Globally in the `Administration > System > Settings > Parameters` form (without binding to a role).

The highest priority is given to the value set in the database (the `Parameters` form), so in case of a mismatch with the value in `*.properties` files, the database value wins.

### 2. HTTPS is mandatory {#https}

:::warning
Connecting the MCP server to `claude.ai` (or to any other external MCP client) is allowed **only over HTTPS**. Publishing the MCP endpoint over `http://` is not permitted.
:::

HTTPS deployment is done according to the scheme described at the end of the [Automatic installation](Execution_auto.md) page. The MCP server URL configured in the MCP client must start with `https://` and resolve to a public DNS address with a valid certificate — self-signed certificates do not work, the client will refuse to establish a connection.

### URL example {#example-url}

The MCP server endpoint corresponds to the `/mcp` path on the web server (Client) of the production application. The URL configured in the MCP client is built as:

```
https://<web server url>/mcp
```

For example, if the application is deployed at `https://erp.example.com`, the URL to register in the MCP client will be:

```
https://erp.example.com/mcp
```

### Authorization discovery on a non-root deployment {#well-known}

When the API requires authentication (`enableAPI=1`), `/mcp` starts OAuth discovery by returning `401` with a `WWW-Authenticate: Bearer` challenge. The challenge includes `resource_metadata`, pointing to the protected-resource metadata document:

```
https://host/<context>/.well-known/oauth-protected-resource
```

The metadata URLs are built from the request's external base URL (`scheme://host[:port][/contextPath]`, including forwarded proto/host headers), so the JSON contents are correct for a deployment under a context path. For example, under `https://host/lsfusion`, the protected-resource metadata says that the resource is `https://host/lsfusion` and that its authorization server is also `https://host/lsfusion`.

The discovery chain is therefore:

```
POST /lsfusion/mcp
  -> 401 WWW-Authenticate: Bearer resource_metadata="https://host/lsfusion/.well-known/oauth-protected-resource"
GET /lsfusion/.well-known/oauth-protected-resource
  -> authorization_servers: ["https://host/lsfusion"]
GET /.well-known/oauth-authorization-server/lsfusion
  -> authorization-server metadata
```

The non-root deployment problem is the last step. For an issuer with a path, RFC 8414 §3.1 puts the well-known segment at the host root and appends the issuer path after it, so a strict client looks for:

```
https://host/.well-known/oauth-authorization-server/lsfusion
```

A Java web application deployed under `/lsfusion` only owns `/lsfusion/*`, so the platform naturally serves the metadata at the in-context URL instead:

```
https://host/lsfusion/.well-known/oauth-authorization-server
```

The metadata document itself is correct once reached. Only the strict discovery URL is outside the web application's context. The protected-resource metadata URL emitted by the platform's `WWW-Authenticate` header is already in-context, so that hop works without a rewrite.

A strict OAuth client does not fall back from the RFC 8414 host-root URL to the in-context URL on a `404`: it stops discovery, and the user sees a generic "couldn't reach the server" error with no useful server-side log. The `claude.ai` connector behaves this way.

Fix this at the HTTP layer in front of the application (a reverse proxy, ingress, or the servlet container) — not in application code — by rewriting the host-root authorization-server discovery URL back into the application context. For a Tomcat host-level `RewriteValve`:

```
RewriteRule ^/\.well-known/oauth-authorization-server/(.+)$ /$1/.well-known/oauth-authorization-server [L]
RewriteRule ^/\.well-known/openid-configuration/(.+)$        /$1/.well-known/oauth-authorization-server [L]
```

The rules are generic: the captured path is the context path, so they work for `/lsfusion`, `/mycompany`, and other non-root deployments. The same rewrite can be implemented in a reverse proxy or ingress. The second rule aliases OIDC discovery to the same OAuth authorization-server metadata document, because some clients try the OIDC well-known URL during discovery.

:::note
Root-context deployments, where the application is served directly at `https://host` (as in the `https://erp.example.com` example above), do not need these rewrites: the host-root and in-context URLs collapse to the same `/.well-known/oauth-authorization-server`.
:::

### Search of the logic's elements {#find-elements}

The `lsfusion_find_elements` tool of the MCP server finds elements of the application's logic among what the application server has loaded: [modules](Modules.md), [classes](Classes.md), [properties](Properties.md), [actions](Actions.md), [forms](Forms.md), [navigator](Navigator.md) elements and windows, [property groups](Groups_of_properties_and_actions.md), [tables](Tables.md), [metacodes](Metaprogramming.md), and the statements that declare no element by a name — [events](Events.md), [calculated events](Calculated_events.md), [constraints](Constraints.md), [indexes](Indexes.md) and the `NAVIGATOR` statements. Unlike the `lsfusion_files_search` tool, which, as the search of the [File API](Access_from_an_external_system.md#files), finds lines of text in the files, it finds elements — the result gives their names, where they are declared and their code —, and it also finds what a metacode generates, which no line of a file declares. So this tool is for finding an element: which element has a name, what parameters a property or an action has, where an element is declared, what there is for a class or in a module, which elements have a text in their code, which events and constraints the logic has, what extends an element. The lines a text is in, a comment and a file that is not lsFusion code are found by the search in the files. The properties and actions that the platform itself creates for an element, such as those of its [security policy](Security_policy.md), are not elements of the code and are not found.

The conditions of the search are the parameters of the tool. An element is found when it meets every condition that is given:

-   `names` - names, any of which the element matches. A word is a part of the element's own name, in any letter case. A name with its namespace is the whole [canonical name](Naming.md#canonicalname) of the element, for a property or an action with its signature or without it. Any other string is a regular expression, which is searched for in the element's own name.
-   `captions` - texts, any of which the caption of the element has, in any letter case. An element that has no caption is not found. The caption is the element's own: the caption that a form gives a property or an action is not searched.
-   `contains` - texts, any of which the code of the element has: a word is a part of the code, in any letter case, and any other string is a regular expression, which is searched for in the code. The code of an element is the text described below for an element of its type and the texts of the statements that extend it — those that the `modules` parameter gives —, and the whole of it is searched, also when the result is cut. An element that has no such text is not found.
-   `elementTypes` - the types of the elements, in any letter case: `module`, `class`, `property`, `action`, `form`, `navigatorElement`, `window`, `group`, `table`, `metacode`, `event`, `calculatedEvent`, `constraint`, `index`, `navigator`.
-   `modules` - the names of the modules whose code the result gives. The code of the modules these depend on is given too, unless the `requiredModules` parameter is `false`. An element is found when the statement that declares it or a statement that extends it is in these modules, and the result gives only those of its statements that are: when the statement that declares the element is not among them, the result gives neither its position nor its text. What an element uses does not depend on this parameter.
-   `classes` - names of [user classes](User_classes.md), each with its namespace or without it, which means the classes of this name in all namespaces. A property or an action is found if one of its parameters takes an object of one of these classes, a form if one of its objects does, a table if one of its keys does, an event, a calculated event, a constraint and an index if a parameter of one of the properties and actions of the statement does. Of the classes, each of these classes and the classes it inherits are found. Elements of the other types are not found.
-   `relatedElements` - elements, each given as `type:name` — the type and the canonical name of the element, as the result gives them, for a property or an action also without the signature, which means every property or action of this name, or with the signature written as in the code — a class without its namespace, a built-in class with its length —, and for any element also without the namespace, which means the elements of this name in every namespace —, or as a position in the code of a module, which is how a statement that declares no element by a name is given. The position is the one the result gives for an element or any position inside its statement, which then means the innermost statement that contains it; a position in the code that a metacode generates is given only as the result gives it. The position of a statement that extends an element means that element. The `relatedDirection` parameter says what is found: with `uses`, the elements that the given ones use, with `used`, the elements that use the given ones, and with `both`, which is the default, both. An element is used through other elements too: what a used element uses is also used. The given elements themselves are found as well, when they meet the other conditions.

The statements that declare no element by a name are an event, a calculated event, a constraint, an index and a `NAVIGATOR` statement. They have no name and no caption: they are not found by the `names` and `captions` parameters, and in the result they have no name. A statement that [extends](Extensions.md) an element declared by another statement — an implementation of an abstract property or action, an action executed before or after another one, the `EXTEND FORM` and `DESIGN` statements of a form, the `EXTEND CLASS` statement of a class, the `EXTEND WINDOW` and `HIDE WINDOW` statements of a window — is not one of them: the result gives it with the element it extends, and that element is found by its text and by its position as by those of the statement that declares the element. An event that the `ON` statement declares has no parameters, so it is not found by the `classes` parameter either. An event whose statement gives its action a name is found both as that action and as the event, and the position and the text of the statement are in the result of the event.

The `moreFilters` parameter gives more sets of these conditions, each as an object with the parameters listed above: an element is found when it meets every condition of the call itself or every condition of one of these sets. An element that meets several of these sets is given with the statements that the `modules` parameter of each of them gives. The `moreFilters` and `maxSymbols` parameters are those of the call only. A call that gives no conditions of its own finds every element.

For each element the result gives its type and, of the following, what the element has: its canonical name — for a property or an action with the signature, as the `lsfusion_exec` tool takes the name of an action —, and its caption in the language of the server. The result also gives the position in the code of the module, `Module(line:column)`, where the statement that declares the element starts, or, for a statement that declares no element by a name, where that statement starts, and the text of this statement. For a module the statement is its header — `MODULE` with the `REQUIRE`, `PRIORITY` and `NAMESPACE` that follow it. For a form the statement is its `FORM` statement, while its `EXTEND FORM` and `DESIGN` statements are among the statements that extend it. For a navigator element the statement is its `NEW` with its options, and for a metacode the text is its `META` statement, with the body as it is written, the parameters not substituted. When the statement is in the code that a metacode generates and the file does not have, the position is marked with `↕` after the column, and its line is counted in the code of the module with the metacodes expanded. For a statement that a metacode generates the result also gives, in `metacodeStack`, the metacode calls that generate it, each as it is written in the code, `@name(parameters)`: first the call whose code has the statement, then the call whose code has that call. An element that has no position has the name of the module that declares it instead. An element that no statement of its own declares — one that the platform's own code declares, or a property that an [aggregation](Aggregations.md) creates — has neither the position nor the text. Besides, the result gives for an element the statements that extend it, each with its position, its text and, for a statement that a metacode generates, its `metacodeStack`, in the order of the modules and, in a module, of its code, for a module its namespace and the path of the file of its code, as the `lsfusion_files_read` tool takes it, for a class the parent classes specified in its code and whether the class is abstract, and for a metacode its parameters. The file of an element is the file of its module.

A property uses the properties it is calculated from, the classes of its parameters and of its value, the classes specified in its expression — in the `IS` and `AS` operators and by a static object —, and the property group it belongs to. An action uses the properties it reads and changes, the actions it calls, the forms it opens by their names (`SHOW`, `DIALOG`, `PRINT`, `EXPORT`) or as the [list or edit form](Interactive_view.md#edtClass) of a class — the form set for the class in a `FORM` statement, if there is one —, and the forms it works with — a form whose object, object group, filter group, property or design component is specified in it (`SEEK`, `ACTIVATE`, `EXPAND`, `COLLAPSE`, `ORDER`, `FILTER`, `FILTERGROUP`, and `ORDERS`, `FILTERS`, `FILTERGROUPS`, which read them), and a form specified in `ACTIVATE FORM`, `CLOSE FORM` and `ACTIVE FORM` — itself and through the actions it calls —, the classes of its parameters, the classes specified in it — in the `IS` and `AS` operators, by a static object, in the `NEW` and `CHANGECLASS` operators —, and the property group it belongs to. A property and an action also use the actions specified for their own events of changing and editing, which apply on every form that shows them (`ON CHANGE`, `ON GROUPCHANGE` and `ON EDIT` in their statements, `ASON` in the statement of the action), but not the ones specified for the context menu and the keyboard. A form uses the properties and the actions it shows, the properties specified in their options and in the options of its object groups (`HEADER`, `SHOWIF`, `BACKGROUND` and the others), the properties it filters by, the actions it executes on its own events, the actions specified in it for the events of the properties and actions it shows (`ON CHANGE`, `ON CONTEXTMENU`, `ON KEYPRESS` and the others), and the classes of its objects, but not the properties specified for the other components of its design, nor the properties and actions that the platform adds to every form, such as the actions that apply and close it. A class uses its parent classes, a property group its parent group, a table the classes of its keys, a navigator element the form it opens, the action it executes, its parent element unless that is the root element `System.root`, the window set for it and the properties specified in its `HEADER`, `SHOWIF`, `IMAGE` and `CLASS` options, a window the properties specified in its `CLASS` and `CUSTOM` options. An event, a calculated event, a constraint and an index use the properties and the actions their statements are made of, and those specified in the options of a statement: the properties whose change dialogs use a constraint (`CHECKED BY`), and the properties and the actions after which an event or a constraint is executed (`AFTER`, `GOAFTER`). An element also uses the properties and the actions that the statements extending it are made of — an implementation of an abstract property or action, an action executed before or after another one —, whichever modules these statements are in. A class does not use `System.Object` and `System.StaticObject`, the classes it inherits by default, and a property, an action or a property group does not use `System.private`, the property group it belongs to by default. A module uses the modules it [depends](Modules.md#depends) on directly — those its `REQUIRE` names, not the `System` module that a module with no `REQUIRE` depends on —, so the modules that depend on a module are found among the elements that use it, and nothing else uses a module. A metacode uses nothing, and a `NAVIGATOR` statement uses only the metacodes whose calls generate it. A metacode is used by the elements and the statements that it generates — by itself or through the metacodes that it calls. To find the elements that use a given one, the tool goes through what every element that meets the other conditions uses. Without other conditions these are all the elements of the logic, and the search may not finish in its time limit, so in that case it is narrowed by type, module or name.

The `maxSymbols` parameter limits the length of the result, in characters of its JSON: 20000 by default, 200000 at most. A longer result is marked with `truncated` and is cut: each text — of an element and of a statement that extends it — is cut to its beginning, of the greatest length with which the result has all the elements found, but not shorter than the first line of the text, up to 120 characters: as a rule, this line names what the statement declares. When the result cannot have all the elements found even with the texts cut this way, it gives only the first elements, in the order of the types listed above and, within a type, of the names, the statements that declare no element by a name staying in the order of their modules and, in a module, of its code. `total` is the number of the elements found. The result has it and, when it is cut, `truncated` under any limit, also under one too small for them.

The tool only reads. It tells the structure of the code the File API gives, so it depends on [the `enableAPI` parameter](#enableapi) as the File API does.

### Browser agent: WebMCP {#webmcp}

The AI agent built into the browser gets the same tools — through [WebMCP](https://webmachinelearning.github.io/webmcp/), in a browser that has `document.modelContext`. Nothing has to be turned on for that: as it opens, the page of the web client registers with the browser every tool the MCP server of the application lists, and the agent calls them on behalf of the user logged in to the application — in the user's web session, with no connection of its own and no OAuth. The agent's access to each tool is that of an external MCP client connected on behalf of this user (see [the `enableAPI` parameter](#enableapi)).

A tool is the server's: its description, its parameters and its result are the ones `/mcp` gives, and it runs on the server, as when called through `/mcp`. Only the description of `lsfusion_get_guidance` differs: on the page it opens with what the tool's call without parameters gives an agent there, how the page's tools are used. The tools that only read — `lsfusion_get_guidance`, `lsfusion_retrieve_docs`, `lsfusion_files_*` and `lsfusion_find_elements` — `/mcp` marks with `readOnlyHint`, a hint of MCP and WebMCP alike; the page adds WebMCP's `consequentialHint` to `lsfusion_eval` and `lsfusion_exec`, whose call can change data. The page does one thing itself: it runs the script of `lsfusion_eval`, and the action of `lsfusion_exec`, where the user works. Where exactly, the `form` parameter of the tool says:

| `form` | Where the script runs | Change session |
|---|---|---|
| Not set | In the navigator, as an action the user started | A new one per call: the changes are discarded unless the script applies them itself |
| Set | In a form — the one the parameter addresses, and with the empty value `{}` the form the user is in —, as an action the user started | The form's session: the script sees its unapplied changes, and its own changes are shown in the form and applied together with the form's changes |

A form the script shows opens in the user's browser, and a message or a dialog is shown to the user; a call whose action waits for the user's answer returns before it is done, as described below. So the script gives the agent a value as the result of the action, not in a message. In a form, [applying](Apply_changes_APPLY.md) or [canceling](Cancel_changes_CANCEL.md) changes in the script acts on the form's session as a whole, the user's unsaved changes included.

The `form` parameter addresses one open form by any of its name (`name`), the label it was opened with (`label`, `''` for a form opened without one) and the window it was opened into (`window`), as in [form activation](Activation_ACTIVATE.md); the call fails when the address names no form, or several, and with `{}` when the user is in no form. The page shows the address in the attributes of the form's element. In a form, `lsfusion_exec` looks the name of the action up first among the [actions the form exposes to its page](Custom_views.md#server-calls), and runs such an action whatever `enableAPI` is, as the form's own page does.

Through `/mcp` there is no page of a user: the script runs on the server, in a session of its own, a new one per call, there is nobody to show a message to — the messages are returned in the tool's result —, and a call with `form` is refused. The page does not run a script this way.

The parameters of the script and the result of the tool are the same wherever the script runs, but for `note`, which only the page adds to the result of a call that is done: the parameters of the action that `params` gives no value, which are `NULL` — one given as `null` is given. The result does not say where it ran. A text of 64 KiB and more is returned beside the result, as a resource, through `/mcp`, and in the result itself on the page, where the link of a file too big to be in the result works in the user's web session.

Beside the server's tools the page registers two of its own, which `/mcp` does not have: `lsfusion_client` and `lsfusion_operation`. `lsfusion_client` calls a method of the client, where the user works: `method` is the method's name, and `args` gives the method's arguments by their names. Whose method it is, the `form` parameter says, as it says where a script runs: when it is set, a method of a form — the one the parameter addresses, and with `{}` the form the user is in —, and when it is not set, a method of the navigator. The navigator's only method, `activate`, activates an element by name, just as a click does. The page shows the name in an attribute of the element. The call waits for the action to finish and any form it opens to load. If the action fails, so does the call. If no request is sent, the call completes immediately. In the mobile layout, which a narrow page gets, the navigator is a menu of all its elements, and the method refuses a folder: it is called for an action in the folder. The methods of a form do what the user does in a form, and the form shows the result as it shows the user's own actions: they change the sortings and the user filters of a table, select a filter of a filter group, make a row the current one, select rows and columns of a table, return the text of the selected cells and paste a text into them, change the value of a property in the current row or run its action, return the values the form suggests for a property, the number of a table's rows and the sum of a column, export a table, open and close the nodes of a tree, select a tab, collapse and expand a container, make the form the current one and close it. The `export` method returns the file to the agent in the same format as `lsfusion_eval` (`text`, `base64` or `url` for a large file) without starting a download in the user's browser. The tool's description lists the methods and their arguments. Instead of `method` and `args`, the `batch` parameter gives several calls of a form's methods, `[{method, args}]`: they are made in the form's batch, and their changes are sent to the server in one request, in the order of the calls. A call sees the changes of the previous calls as the page has them before the server's answer: a row is one that the form showed before, or one named beside a property by its key or by the values of its objects, though the client may not have it, and a row that the server finds is not yet the current one. A batch carries only changes, so the methods that return something — the values the form suggests, the number of rows, the sum, the text of the cells — and the methods that export a table, paste a text, make the form the current one or close it are called separately. A call that the page refuses stops the calls after it, and the error says which call it is; the changes of the calls before it are sent. A failure on the server is a failure of the whole request. There is no rollback: what was done before a failure stays done. The page shows component names and row keys in attributes of the corresponding elements. A tab or a container that a custom view draws or places is shown by that view, so a call is refused for it. A row is named by its key, as the form's state gives it, or by the values of its objects, `{object: value}`, as its `objectValues` give them: each object by its name, of an object of a custom class its id, another value as the state gives one. Either way, a call can address any row that passes the filters of a group's list outside a tree or pivot table — one the values the form suggests for a property found, one whose ids values give, one made in the form's session and not saved yet —, though the client may not have the row: the server finds it as it makes the call, and refuses the call where the list has none, or where the form does not show the list now. For each call the server refuses, the error gives its index in `batch` and the method name. The other calls are made. A row the client does not have becomes the current one when the server answers, so the call that makes it the current one is made separately, not in `batch`, and a property drawn as a selection is not set in it. A call is made with the client's own requests, as the user's action is, so it does not depend on [the `enableAPI` parameter](#enableapi).

`lsfusion_client` with `state` and no `method` or `batch` reads: it returns the client's current data without changing it, as `{state}`. With `form` it returns the specified form's state, narrowed by `state` (`{groups, offset, count}`, `{}` for the whole state). With `{count: 0}` it returns the groups without their rows. Without `form` it returns the navigator's state, including open forms and navigator elements, and `state` is `{}`. Use the returned form addresses, group, property, tab, container and element names, and row keys or object values in `lsfusion_client`. For a property grouped in columns, also use the column key or the values of its objects. A form that is still loading cannot receive a call.

Beside `method` and `args`, or `batch`, `lsfusion_client` takes `state` as well, and the final answer of a call that succeeds then has `state`: the state of the form the call is made in, or of the navigator where the call has no `form` or the form is closed by then, read once the call is done. The filter is checked before the call is made; an answer the call gives before it is done, and a failure, have no state.

A call of a tool of the page — of every one but `lsfusion_operation`, and other than a call of `lsfusion_client` with `state` alone, which returns at once — returns before it is done in two cases: when it waits for the user, as soon as it starts to wait; and when it runs longer than 10 seconds. It waits for the user when an action waits — for a form it opened and waits for (`WAIT`, given or chosen by default) to be closed, for the answer to a question (`ASK`) or to a message —, or when the user is asked whether to close a form with unsaved changes that the call closes. The action is the call's own: a call held up by another action that waits — another call's, in the same form or in the navigator, or the user's own — is not told that wait as its own, and returns as a call that runs. A dialog the action shows without waiting for it — a message shown with `NOWAIT` (as a [constraint](Constraints.md) that cancels an apply shows its message) or the error the action's request failed with — the call waits for as well, until it is closed: the call returns as soon as the dialog is shown, and its result is there once the action is done and the dialog is closed. The call returns its waits one at a time, in the order they were shown.

Such a call returns `operation`, a string that identifies the call, and `status`, `waiting` or `running`; with `waiting`, the `waiting` field says what is waited for: `form`, the address of the form as the `form` parameter takes it, or the text the user is shown — `question`, `message` — with `answers`, the names of the answers the user can give. With `running`, a call held up by another action that waits for the user has the `behind` field: what that action waits for, as `waiting` says it, without `answers`. Such a call has been sent, cannot be taken back and runs whatever is answered there — it may have run already. A wait that a call returned as its `waiting` is answered through that call's `operation`; a question or a message that no call returned is answered on the page only, and a form by closing it. The call goes on once the form is closed or the question or the message is answered; a form the action waits for takes the agent's calls at that address. Calling the tool again instead runs the action again.

`lsfusion_operation` returns the result of such a call by its `operation`: the result itself, or the failure, once the call is done, and until then its status again — as soon as the call starts to wait for something new (an action can wait for the user again after an answer), or after 10 seconds. With `answer`, one of `answers`, it first answers the question or the message in place of the user, as the user answers it on the page, and the call goes on with the answer; a form is answered by closing it. The page keeps the operations of the calls that returned before they were done until it is loaded again, of the ones done the last 50.

### Language

The [`APPLY` operator](../language/APPLY_operator.md) applies session changes, and the [`CANCEL` operator](../language/CANCEL_operator.md) cancels them.

The [`ACTIVATE FORM` operator](../language/ACTIVATE_operator.md) selects an open form for activation by its name, label, or window.

The [attributes of page elements](../language/CSS_view_styles.md#selector-attributes) identify forms, components, rows and navigator elements for WebMCP calls.

The [`CUSTOMS` block of the `FORM` statement](../language/FORM_statement.md) exposes selected actions and properties to the form's client code.

[The form controller's `state` method](../language/Form_and_navigator_controllers.md#state) reads the same form data and declaration details as `lsfusion_client` with `state` and takes the same filter. The [navigator controller](../language/Form_and_navigator_controllers.md#navigator-controller) supplies the state returned without `form`.

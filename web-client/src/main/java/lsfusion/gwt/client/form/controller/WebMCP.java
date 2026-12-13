package lsfusion.gwt.client.form.controller;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.JsArrayString;
import lsfusion.gwt.client.base.view.DialogBoxHelper;

import java.util.function.IntConsumer;

// WebMCP: the page hands the browser's AI agent its tools, through document.modelContext where the browser has one.
// The tools of the application's MCP server (/mcp, at url): a tool is the server's - its description, what it is called
// with and what it answers -, and so is its run. The page substitutes one thing, the run of lsfusion_eval and of
// lsfusion_exec: the script, or the action, runs where the user works, who sees what it shows - in the navigator, or
// in the form the call's `form` says. And it adds to what the agent is told of the tools: which only read and which can
// save, and what lsfusion_get_guidance gives an agent on the page, its description's opening. And a tool of the page's
// own, lsfusion_client: a method of the client's, called by its name - of a form's controller, or of the navigator's -,
// and its read, lsfusion_client_state: what the client has, as the controllers' state gives it.
// Every call is an operation, which answers once it is done, or before, where it waits for the user or takes long - and
// then lsfusion_operation, a tool of the page's own too, gives its answer
public class WebMCP {

    public static native void register(String url, FormsController formsController, JavaScriptObject navigatorController)/*-{
        // navigator.modelContext is where the API was first, and where a polyfill may put it
        var modelContext = $doc.modelContext || $wnd.navigator.modelContext;
        if (!modelContext)
            return;

        // a tool handed to the agent, with what its call runs (execute), answered so (answered) - what the run throws
        // is the tool's failure. A tool the browser refuses - a name another script of the page has taken - does not
        // keep the others out; the refusal is thrown where registerTool returns no promise yet
        function registerTool(tool, execute) {
            tool.execute = function (args) {
                return answered(tool.name, function () {
                    return execute(args);
                });
            };
            new $wnd.Promise(function (resolve) {
                resolve(modelContext.registerTool(tool));
            }).then(null, function (e) {
                $wnd.console.warn('WebMCP: ' + tool.name + ' is not registered: ' + e.message);
            });
        }
        // ... the answer of a tool's run: its failure too, an MCP tool result as the server's failures are - what a tool
        // throws does not reach the agent, which is told only that the call failed
        function answered(name, run) {
            return new $wnd.Promise(function (resolve) {
                resolve(run());
            }).then(null, function (e) {
                return { content: [{ type: 'text', text: name + ' error: ' + e.message }], isError: true };
            });
        }

        // EVERY CALL IS AN OPERATION, which the call answers once it is done - or before, where it waits for the user,
        // which the platform tells it (operation: a form an action opened to wait for, a question, a message), or where it
        // takes long (BUDGET) - with the operation, whose answer lsfusion_operation gives, answering its question or
        // message too. A browser gives the agent's call only so long, and a form the action waits for is the agent's to
        // fill in, which it can only once the call has answered
        var BUDGET = 10000, KEPT = 50;
        var operations = Object.create(null), done = [], lastOperation = 0;
        function operate(name, run) {
            var operation = { name: name, wait: null, told: null, behind: null, done: false, answer: undefined, listeners: [] };
            operation.tell = function (wait) { // what it waits for now, if anything
                if (wait == null)
                    operation.wait = operation.told = null;
                else if (!operation.done) {
                    operation.wait = wait;
                    changed(operation);
                }
            };
            var running = answered(name, function () {
                return run(operation); // ... told so where the call runs (inOperationContext)
            });
            running.then(function (answer) {
                operation.done = true;
                operation.wait = operation.told = operation.behind = null; // the form it ran in let go: the operation is kept
                operation.answer = answer;
                if (operation.id != null) { // its answer is to be asked for: kept, the last KEPT of the operations done
                    done.push(operation);
                    if (done.length > KEPT)
                        delete operations[done.shift().id];
                }
                changed(operation);
            });
            return answerOf(operation);
        }
        function changed(operation) {
            operation.listeners.slice().forEach(function (listener) {
                listener();
            });
        }
        // ... what is answered of an operation: its run's answer once it is done; before, what it waits for as soon as
        // that is not told yet - at the call, the first wait; asked again (lsfusion_operation), the next one, which an
        // action answered may ask, also before lsfusion_operation is called -, or what it is when BUDGET is over. A
        // wait that has ended, before the next one or the answer, is no answer: the operation goes on
        function answerOf(operation) {
            return new $wnd.Promise(function (resolve) {
                var timeout = $wnd.setTimeout(function () {
                    answer(interim(operation));
                }, BUDGET);
                function answer(value) {
                    $wnd.clearTimeout(timeout);
                    operation.listeners.splice(operation.listeners.indexOf(check), 1);
                    resolve(value);
                }
                function check() {
                    if (operation.done)
                        answer(operation.answer);
                    else if (operation.wait != null && operation.wait !== operation.told)
                        answer(interim(operation));
                }
                operation.listeners.push(check);
                check();
            });
        }
        // ... the answer of an operation that is not done: the operation to ask for its answer, and what it waits for -
        // or, held up behind another action that waits for the user, what that action waits for, which is not the
        // call's to answer (inOperationContext)
        function interim(operation) {
            if (operation.id == null)
                operations[operation.id = String(++lastOperation)] = operation;
            operation.told = operation.wait;
            var answer = { operation: operation.id, status: operation.wait != null ? 'waiting' : 'running' };
            var again = " lsfusion_operation with this `operation` gives its answer; calling " + operation.name + " again would run it again.";
            if (operation.wait != null) {
                answer.waiting = operation.wait.waiting;
                answer.note = "The call is not done: it waits for the user to do what `waiting` says." + again;
            } else {
                var behind = operation.behind != null ? operation.behind() : null;
                if (behind != null) {
                    answer.behind = Object.assign({}, behind.waiting);
                    delete answer.behind.answers;
                    answer.note = "The call is not done: it waits behind another action, which waits for the user to do what `behind` says. This call does not answer it: where another call answered with it as its `waiting`, that call's `operation` does." + again;
                } else
                    answer.note = "The call is not done: it takes long." + again;
            }
            return answer;
        }
        // ... and the answer lsfusion_operation gives of the operation it names: what answerOf gives - with an answer,
        // after the wait the operation told is answered, in the user's place: the box's option chosen, as its button
        // chooses it. A form the action waits for is answered by closing it, as the user does: it has no answer
        function answerOperation(args) {
            checkFields(args, ['operation', 'answer'], "the call");
            if (typeof args.operation !== 'string')
                throw new Error("`operation` must be a string");
            var operation = operations[args.operation];
            if (operation === undefined)
                throw new Error("no operation `" + args.operation + "` on this page: an operation is the `operation` of a call's answer, and the page loaded again has none of the ones before");
            if (args.answer !== undefined) {
                var wait = operation.wait;
                if (wait == null)
                    throw new Error("operation `" + operation.id + "` waits for no answer: " + (operation.done ? "it is done, lsfusion_operation without `answer` gives its answer" : "it runs"));
                if (wait !== operation.told) // what it waited for when it was told has been answered, by the user
                    throw new Error("operation `" + operation.id + "` waits for what it has not told yet: lsfusion_operation without `answer` tells it");
                if (wait.choose == null)
                    throw new Error("operation `" + operation.id + "` waits for a form, which is answered by closing it: lsfusion_client with `form` " + JSON.stringify(wait.waiting.form) + ", `close` - or, for a form docked into no `FORMS` window, `changeProperty` of `formClose`");
                var chosen = wait.waiting.answers.indexOf(args.answer);
                if (chosen < 0)
                    throw new Error("`answer` must be one of " + wait.waiting.answers.join(', '));
                wait.choose(chosen);
            }
            return answerOf(operation);
        }
        // ... an interim answer, as an output schema has it
        var INTERIM_SCHEMA = {
            type: 'object',
            properties: {
                operation: { type: 'string', description: "The operation, for lsfusion_operation." },
                status: { type: 'string', 'enum': ['waiting', 'running'] },
                waiting: { type: 'object', description: "What the call waits for the user to do: `form`, the address of a form an action opened; `question` or `message`, the text the user is shown, with `answers`, the names of the answers." },
                behind: { type: 'object', description: "Of a call that runs: what the action it waits behind waits for the user to do, as `waiting` says it, without `answers`." },
                note: { type: 'string' }
            },
            required: ['operation', 'status']
        };
        // ... and a tool that the page runs as an operation
        function registerOperation(tool, run) {
            if (tool.outputSchema)
                tool.outputSchema = { type: 'object', anyOf: [tool.outputSchema, INTERIM_SCHEMA] };
            registerTool(tool, function (args) {
                return operate(tool.name, function (operation) {
                    return run(args, operation);
                });
            });
        }

        // the page's requests say they are the page's: the server names the path to the central lsFusion MCP server by it
        var pageUrl = url + (url.indexOf('?') < 0 ? '?' : '&') + 'via=webapp';
        function request(method, params) {
            return $wnd.fetch(pageUrl, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ jsonrpc: '2.0', id: 1, method: method, params: params })
            }).then(function (response) {
                if (!response.ok)
                    throw new Error('HTTP ' + response.status);
                return response.json();
            }).then(function (rpc) {
                if (rpc.error)
                    throw new Error(rpc.error.message);
                return rpc.result;
            });
        }

        // the tool's run on the server; the agent gets the data of the tool's result when that is all of it - the text
        // beside the data is then its copy, for the clients that read no data
        function onServer(name, args) {
            return request('tools/call', { name: name, arguments: args }).then(function (result) {
                return !result.isError && result.structuredContent !== undefined && result.content.length === 1 ? result.structuredContent : result;
            });
        }

        // the tools whose run the page substitutes where the user works: the controller's call that runs each, and the
        // argument that names what is run
        var inContext = {
            lsfusion_eval: { call: 'eval', run: 'script' },
            lsfusion_exec: { call: 'exec', run: 'action' }
        };

        // what a call is checked by where the page checks it, the browser checking no call against a tool's schema: a
        // field it does not take is said with those it does
        function checkFields(given, taken, what) {
            var fields = taken.length > 0 ? taken.join(', ') : "no fields";
            if (given == null || typeof given !== 'object' || Array.isArray(given))
                throw new Error(what + " must be an object of " + fields);
            Object.keys(given).forEach(function (field) {
                if (taken.indexOf(field) < 0)
                    throw new Error("unknown field `" + field + "`: " + what + " has " + fields);
            });
        }

        // THE FORM A CALL IS FOR, as its `form` says - one rule for every tool that is run where the user works. None
        // given: no form, the call is the navigator's. Given, it addresses an open form as ACTIVATE FORM does - by its
        // name, the label it was opened with, the window it was opened into -, which is to be one; with none of the
        // parts, `{}`, it is the current form, which is the platform's - none under a modal popup, and a form embedded
        // in a cell is the editor of the form the cell is in, which stays current
        function readForm(address) {
            if (address == null)
                return null;
            if (typeof address !== 'object' || Array.isArray(address))
                throw new Error("`form` must be an object of name, label, window, each a string - `{}` for the form the user is in");
            Object.keys(address).forEach(function (part) {
                if (part !== 'name' && part !== 'label' && part !== 'window')
                    throw new Error("`form`: unknown field `" + part + "`; a form is addressed by `name`, `label`, `window`");
                if (address[part] != null && typeof address[part] !== 'string')
                    throw new Error("`form." + part + "` must be a string");
            });
            var form;
            if (address.name == null && address.label == null && address.window == null) {
                var container = @lsfusion.gwt.client.view.MainFrame::getCurrentForm()();
                form = container != null ? container.@lsfusion.gwt.client.form.view.FormContainer::getForm()() : null;
            } else {
                try { // a part that is not given is null for Java, not undefined
                    form = formsController.@FormsController::findForm(*)(address.label == null ? null : address.label,
                            address.name == null ? null : address.name, address.window == null ? null : address.window);
                } catch (e) {
                    throw new Error(e.message + ' at the address ' + JSON.stringify(address));
                }
            }
            if (form == null)
                throw new Error("the user is in no form");
            return form;
        }
        // ... and where the call runs, by its `form`: in that form, or in the navigator - with the controller the call
        // is made on. Its operation is the dispatcher's there while it runs up to its requests, which is at once
        // (GwtActionDispatcher.runOperation): the requests it makes there are its own, and wait while the dispatch there
        // is paused for the user - what the operation then waits behind is what that dispatch asks (interim)
        function inOperationContext(address, operation, run) {
            var form = readForm(address);
            var dispatcher = form != null ? form.@GFormController::actionDispatcher : formsController.@FormsController::getDispatcher()();
            operation.behind = function () {
                return dispatcher.@lsfusion.gwt.client.controller.dispatch.GwtActionDispatcher::getWait()();
            };
            return dispatcher.@lsfusion.gwt.client.controller.dispatch.GwtActionDispatcher::runOperation(*)(operation, function () {
                return run({ form: form, controller: form != null ? form.@GFormController::controller : navigatorController });
            });
        }

        // ... as a tool's schema says it, with what the form is for the tool
        var FORM_ADDRESS = "the address of ONE open form, by any of its `name`, `label` and `window` — a failure when it names no form, or several —, or `{}`, the form the user is in — a failure when the user is in none. The page shows the address on the form's element, in the attributes `lsfusion-form` (the name), `lsfusion-form-label` and `lsfusion-form-window`, each that the form has, and lsfusion_client_state with no `form` lists the open forms by it.";
        function formSchema(description) {
            return {
                type: 'object',
                properties: {
                    name: { type: 'string', description: "The form's name, `Namespace.form`." },
                    label: { type: 'string', description: "The label the form was opened with, `''` for a form opened without one." },
                    window: { type: 'string', description: "The name of the `FORMS` window the form is docked into; left out for a form that has no `lsfusion-form-window`." }
                },
                additionalProperties: false,
                description: description
            };
        }

        // ... and such a tool's run where the user works, which every run of it by the page is: in the navigator, or
        // with `form` in a form. What is no call of the tool - nothing to run, params that are no list - the server
        // says, which runs no such call; a `form` that is none, and a field the tool does not take, the page says
        // itself: the server takes no `form`, and a call it can run it would run
        function runInContext(name, args, operation) {
            var tool = inContext[name];
            if (args == null || typeof args[tool.run] !== 'string' || !args[tool.run] || (args.params != null && !Array.isArray(args.params)))
                return onServer(name, args);
            checkFields(args, [tool.run, 'params', 'form'], "the call");

            // the controller's call made as the tool's: the arguments are the tool's params and the result is its answer
            return inOperationContext(args.form, operation, function (context) {
                var calls = context.controller.mcp;
                return calls[tool.call].apply(calls, [args[tool.run]].concat(args.params || []));
            });
        }

        // THE PAGE'S OWN TOOL, lsfusion_client: a method of the client's, where the user works, called by its name, the
        // method's arguments given by theirs - with `form`, a method of that form's controller
        // (GFormController.controller); with none, of the navigator's (GNavigatorActionDispatcher.controller), as the
        // tools that run an action read it (readForm). So a name may be both a form's method and the navigator's.
        // Or several methods of a form, in one request (`batch`). The call is the page's to check, there being no server
        // to say what is wrong with it (checkFields)
        var formMethods = @WebMCP::getFormMethods()(), navigatorMethods = @WebMCP::getNavigatorMethods()();
        // a ROW is given by its key, a string or a number, as the page shows it on the row's element; the method takes
        // the row, a handle JSON has none of: the row of that key among the rows the form has of the `group` given
        // beside it (GFormController.readRow), or of the `property`'s group (readPropertyRow) - or, of a list group, the
        // objects its key gives, which the server finds in the request the row is sent with.
        // Beside a group what is no key is the method's to read - an edge of the rows -, and so is a key beside what is
        // no group of the form's, for the method to say; beside a property it is refused, the classic changeProperty
        // taking it for the value
        function readRow(form, given) {
            var key = given.row;
            if (typeof key !== 'string' && typeof key !== 'number') {
                if (key != null && typeof given.property === 'string')
                    throw new Error("`row` must be the key of a row, a string or a number");
                return key;
            }
            var row = typeof given.group === 'string' ? form.@GFormController::readRow(Ljava/lang/String;Ljava/lang/String;)(given.group, '' + key)
                    : typeof given.property === 'string' ? form.@GFormController::readPropertyRow(Ljava/lang/String;Ljava/lang/String;)(given.property, '' + key) : null;
            return row != null ? row : key;
        }
        // a call of a method, `{method, args}`, as the page checks it before the method is called: the method one of
        // those of what the call is for, its arguments those it takes
        function readCall(form, call) {
            // A name that is one of the other's is said so, with what to do - and so is a name both have, called with an
            // argument that is the other's
            var methods = form != null ? formMethods : navigatorMethods, others = form != null ? navigatorMethods : formMethods;
            var other = typeof call.method === 'string' && others.hasOwnProperty(call.method) ? others[call.method] : null;
            var whose = " is a method of " + (form != null ? "the navigator: it is called with no `form`" : "a form: it is called with `form` - `{}` for the form the user is in");
            if (typeof call.method !== 'string' || !methods.hasOwnProperty(call.method))
                throw new Error(other != null ? "`" + call.method + "`" + whose
                        : "`method` must be one of " + Object.keys(methods).join(', ') + (form != null ? "" : " - or, with `form`, a method of a form"));
            var method = methods[call.method];
            var given = call.args != null ? call.args : {};
            if (other != null && given != null && typeof given === 'object')
                Object.keys(given).forEach(function (field) {
                    if (method.takes.indexOf(field) < 0 && other.takes.indexOf(field) >= 0)
                        throw new Error("`" + call.method + "` with `" + field + "`" + whose);
                });
            checkFields(given, method.takes, "`args` of " + call.method);
            return { name: call.method, method: method, given: given };
        }
        // ... and the method called, with what it returns. The method takes its arguments in their order; what it
        // refuses - a name that names nothing, a value that is none of the property's - it throws, or rejects its
        // Promise with. A method of the controller's, but where the catalog says how it is called (`call`)
        function invokeMethod(context, call) {
            var method = call.method, given = call.given;
            var form = context.form, controller = context.controller, row = readRow(form, given);
            return method.call != null ? method.call(form, controller, given, row) : controller[call.name].apply(controller, method.takes.map(function (name) {
                return name === 'row' ? row : given[name];
            }));
        }
        function callClientMethod(args, operation) {
            checkFields(args, ['method', 'args', 'batch', 'form'], "the call");
            return inOperationContext(args.form, operation, function (context) {
                return callInContext(context, args);
            });
        }
        function callInContext(context, args) {
            var form = context.form;
            if (!args.hasOwnProperty('batch')) { // one call, answered with what the method answers: `{result}`
                var call = readCall(form, args);
                return $wnd.Promise.resolve(invokeMethod(context, call)).then(function (answer) {
                    return { result: answer };
                });
            }

            // A BATCH, `batch`: calls of the form's methods made in its batch (controller.batch), their changes sent in
            // one request when the last one is made - so a call sees what those before it changed as the page has it
            // before the server's answer. A batch carries changes only: a method that answers something, or asks the
            // server for it, is called alone (`alone`), and every call is checked so before any is made
            if (form == null)
                throw new Error("`batch` contains calls of a form's methods: it is given with `form` - `{}` for the form the user is in");
            if (args.hasOwnProperty('method') || args.hasOwnProperty('args'))
                throw new Error("the call has `method` and `args`, or `batch`, not both");
            if (!Array.isArray(args.batch) || args.batch.length === 0)
                throw new Error("`batch` must be a non-empty array of calls, each an object of method, args");
            var calls = args.batch.map(function (given, index) {
                try {
                    checkFields(given, ['method', 'args'], "a call");
                    var call = readCall(form, given);
                    if (call.method.alone)
                        throw new Error("`" + call.name + "` is not made in `batch`, which carries changes only: it is called alone, with `method`");
                    return call;
                } catch (e) {
                    throw new Error("`batch[" + index + "]`: " + e.message);
                }
            });
            // a call that throws ends the batch: what the calls before it changed is sent, the calls after it are not
            // made. A failure on the server is the request's - of a change, or of what the server runs as it reads the
            // form after them (an ON ORDER) -: what the server made before it stays done
            var failed = null, made = false;
            var batch = context.controller.batch(function () {
                made = true;
                for (var index = 0; index < calls.length && failed == null; index++)
                    try {
                        invokeMethod(context, calls[index]);
                    } catch (e) {
                        failed = { index: index, message: e.message };
                    }
            });
            function local(sent) {
                var said = ["`batch[" + failed.index + "]` (" + calls[failed.index].name + ") failed: " + failed.message + "."];
                if (failed.index > 0)
                    said.push(sent);
                if (failed.index + 1 < calls.length)
                    said.push("The calls after it were not made.");
                return said.join(' ');
            }
            return batch.then(function () {
                if (failed != null)
                    throw new Error(local("The calls before it were made, in one request."));
                return {};
            }, function (e) {
                if (!made) // the batch refused before any call is made - a form closed -: the refusal is the answer
                    throw e;
                var stopped = "What the server made before the failure stays done, nothing is taken back.";
                throw new Error(failed != null ? local("The calls before it were sent, in one request, which the server failed: " + e.message + ". " + stopped)
                        : "The server failed the calls' request: " + e.message + ". " + stopped);
            });
        }
        function describeMethods(methods) {
            return Object.keys(methods).map(function (name) {
                return "- `" + name + "(" + methods[name].takes.join(', ') + ")` — " + methods[name].does;
            }).join('\n');
        }
        var aloneMethods = Object.keys(formMethods).filter(function (name) {
            return formMethods[name].alone;
        }).join(', ');
        var methodSchema = { type: 'string', 'enum': Object.keys(formMethods).concat(Object.keys(navigatorMethods).filter(function (name) {
            return !formMethods.hasOwnProperty(name);
        })), description: "The method to call." };
        registerOperation({
            name: 'lsfusion_client',
            description: "Call a method of the application's client, where the user works: of an open form — what the user does with the form's tables, sortings, filters and values —, or of the navigator; done in what the user sees.\n\n" +
                "`method` names the method and `args` gives its arguments by their names, as listed below. `form` says whose method it is: with `form`, a form's — of the form it addresses, `{}` being the form the user is in; with no `form`, the navigator's. The answer is `{result}`: what the method answers with, nothing for a method that only changes what the user sees. A call that is refused is an error, with the reason. A call that waits for the user — for a form an action opened, a question, a message — or takes long answers before it is done, with an `operation`: lsfusion_operation gives its answer, and answers a question it asks.\n\n" +
                "`batch`, given with `form` in place of `method` and `args`, contains several calls of the form's methods, `[{method, args}]`, whose changes are sent to the server in one request, made in their order; the answer is `{}`. A call sees what the calls before it changed as the page has it before the server answers: a row is one the form showed before, or one named by its key beside a property, though the client may not have it, and a row the server finds — `changeObject` to `{to}` — is not yet the current one. These methods are called alone, not in `batch`, as they answer something, or the client does them with the form itself: " + aloneMethods + ". A call the page refuses stops the calls after it, and the error says which one it is; the changes of the calls before it are sent. A failure on the server is the request's. What was made before a failure stays done, nothing is taken back.\n\n" +
                "**Names in a form.** `group` is an object group of the form, by its name; `tree`, a tree by its name; `table`, the table of an object group's rows, by the group's name, or a tree, by its name; `filterGroup`, a filter group by its name; `container`, a container of the form's design by its name, and `tab`, a tab: a container that is one, or a property or a table a tabbed container has as a tab of its own, by `PROPERTY(name)` or `GRID(group)`. lsfusion_client_state gives the groups, trees and filter groups by these names, and the tabs and the containers that collapse in its `components`. The page shows these names in `lsfusion-container`: `GRID(group)` on a group's table, `GRID(TREE tree)` on a tree, `FILTERGROUP(filterGroup)` on a filter group, the name itself on a container; and a tab's name in `lsfusion-tab` on its header. A `property` is named as the page shows it in `lsfusion-property`, on the property's cells, its column's header and its field: `group.property`, and `property` alone for a property of no group — in the state, by its name among the `properties` of its group, or of the form. Beside its `group`, and in the sortings and conditions of a group's `table`, it is the part after the group, `property`; in a tree's sortings and conditions it is whole.\n\n" +
                "**Rows.** `row` is a row of `group` by its key, a string or a number: the `key` of one of the group's `rows` in lsfusion_client_state, the `lsfusion-row` of a table's or a tree's row element whose `lsfusion-group` is the group, or the `key` of a value `getValues` answers — a row the form has. Of a list group, not in a tree nor shown as a pivot, whose key is the object's id - of an object of a built-in class, a number, a string, a logical, a date or a time, a color or an interval, its value as the state gives one: a date or a time as its ISO string with its seconds and milliseconds (`2026-03-05`, `12:30:00.000`, `2026-03-05T12:30:00.000`), a logical as `true` or `false`, a color as `#rrggbb`, an interval as `<from>.<to>`, its bounds in milliseconds; of several objects their parts, in the order of the group's objects, joined by `|`; a `|` or a `%` in a value as `%7C`, `%25` (or the value URL-encoded, as encodeURIComponent does - each value, not the whole key) -, a call takes the key of any row the list has, as its filters leave it, though the client may not have the row: the server finds it as it makes the call, and refuses the call where the list has none, or where the form does not show the list now — hidden, or updated by hand: in `batch` that call alone, the error saying it, the other calls made. `changeObject` to a row the client does not have makes it the current one when the server answers, so it is called alone, not in `batch`; a property drawn as a selection is not set in it. Beside a `property` it is a row of the property's group.\n\n" +
                "**Values.** A value is given as JSON: a number, a string, `true` or `false`, an object or an array for a JSON property, `null` for no value; a date or a time as its ISO string, as the form shows it — `2026-11-15`, `10:30`, `2026-11-15T10:30` —, or with seconds and milliseconds, as lsfusion_client_state gives it; a `ZDATETIME` as its moment — `2026-11-15T07:30:15.250Z`, as the state gives it, or with another offset, of at most 18 hours. A method answers its values as the state gives them.\n\n" +
                "**Methods of a form.**\n" + describeMethods(formMethods) + "\n\n" +
                "**Methods of the navigator.**\n" + describeMethods(navigatorMethods),
            inputSchema: {
                type: 'object',
                properties: {
                    method: methodSchema,
                    args: { type: 'object', description: "The method's arguments, by their names; one the method can do without may be left out." },
                    batch: {
                        type: 'array',
                        items: {
                            type: 'object',
                            properties: {
                                method: methodSchema,
                                args: { type: 'object', description: "Its arguments, as `args` are." }
                            },
                            required: ['method'],
                            additionalProperties: false
                        },
                        minItems: 1,
                        description: "With `form`, in place of `method` and `args`: calls of the form's methods whose changes are sent in one request."
                    },
                    form: formSchema("The form whose method is called: " + FORM_ADDRESS + " Omitted: the method is the navigator's.")
                },
                additionalProperties: false
            },
            // a property's change runs what the form's author wrote for it, which can save: the agent is to ask the
            // user before a call that it cannot take back
            annotations: { consequentialHint: true }
        }, callClientMethod);

        // THE PAGE'S READ, lsfusion_client_state: what the client has, as the controllers' state gives it - with `form`,
        // the form's (GFormController.getState), its filter given as it is; with none, the navigator's
        // (GNavigatorState), the open forms and the windows' elements. A snapshot read at once: no
        // operation. What it gives lsfusion_client takes back - its names, a row's key, a value -, and lsfusion_files_read the
        // `path` of a declaration
        function readClientState(args) {
            checkFields(args, ['form', 'filter'], "the call");
            var form = readForm(args.form);
            if (form != null)
                return form.@GFormController::controller.state(args.filter);
            if (args.filter != null)
                throw new Error("`filter` narrows the state of a form: it is given with `form` - `{}` for the form the user is in");
            return navigatorController.state();
        }
        registerTool({
            name: 'lsfusion_client_state',
            description: "Read what the application's client has where the user works, as data; it changes nothing. With `form`, the state of that form: whether it is the current one; its properties and filter groups of no group; its tabs and the containers that collapse (`components`), each whether it is active or collapsed — a tab `hidden` there is not shown, which `activateTab` refuses; a popup container collapsed while it is closed —; its groups — each with its properties, its rows with their `key`, `objectValues` and cells and the current row, a group in PANEL view with its current object, a list's group with its sortings, user filters and filter groups —; and its trees, with their sortings and user filters. `rows` are the rows the client has, which may be fewer than the filters leave: `rowCount` counts them, before `filter` narrows them; how many the server has is lsfusion_client's `getStatistics` with `count`. A property's `pending` says the server holds its values back — the value given is the one the client has, which may not be current —; its `component` is where it is — the entry of `components` it is, or else the nearest it is in —, and each entry's `parent` the one that entry is in: from that entry up, a tab whose `active` is `false` and a container whose `collapsed` is `true` hide it. A group's `updatePending` says the server holds back its rows — while its update is manual or all the places on the form that need them are hidden — or anything else its manual update alone holds back; only a property's `pending` says the server holds its values back while the user does not see it. With no `form`, the navigator's state: `forms`, the open forms by their addresses — one still `loading` by its caption, with its name only where it opens into a `FORMS` window —, `current: true` the one the user is in, `blocked: true` one that a modal form opened from it masks; and `windows`, the navigator's elements in each window — in the mobile layout, where the navigator is a menu of all its elements, none: `menu` gives them.\n\n" +
                "The form, each of its properties, each container of its `components` and each element of the navigator also have `debugInfo`, what its detailed tooltip shows — whether the user is shown it or not —, each field where it has one: its `canonicalName`, and `declaration`, where it is declared, `{module, path, line, column}`, from 1, the `path` of the module's file as lsfusion_files_read takes it, none of a module no file has; `metacode: true` inside a metacode the file does not have expanded: the file has the `@` statement, and the line counts the code the metacodes generate as if the file had it. The form's is its `FORM` statement — of a form a metacode makes, the one the metacode generates —; with no `path` where a customization code declares the form, a form opened with its own customization code among them; none of a form the platform makes. A component's is the `NEW` statement of the design that creates it, with no `canonicalName`: its name is its key. A property also has the captions of its `objects`, its `sid` on the form and `formDeclaration`, where the form declares it, as `declaration` with no `module`; one that is not an action also its `table`, its signature — `class`, the caption of the class of its value, and `params`, of its parameters', `null` for one of none — and its `script`.\n\n" +
                "Its names, keys and values are those lsfusion_client takes: a form by the `name`, `label` and `window` of its entry — one still `loading` takes no call —; a group, a tree, a property, a filter group, a tab, a container that collapses, an element of the navigator by its name; a row by its `key`, as `row`, and lsfusion_eval and lsfusion_exec its object by its value in the row's `objectValues`, the values of its objects by their names — of an object of a custom class its id —, as `params` take one, which a key of several objects is not; the current object of a group in PANEL view, which has no rows, is its `current`, `{key, objectValues}`, `null` for none; a value as a method takes one — a change one of the kind its entry's `changeType` says, where it has one; a date its ISO string, a time or a date and time with seconds and milliseconds, a `ZDATETIME` its moment in UTC. Each call reads the client anew.",
            inputSchema: {
                type: 'object',
                properties: {
                    form: formSchema("The form whose state is read: " + FORM_ADDRESS + " Omitted: the navigator's state is read."),
                    filter: {
                        type: 'object',
                        properties: {
                            groups: { type: 'array', items: { type: 'string' }, description: "The names of the groups the state has; all of them when left out." },
                            offset: { type: 'integer', minimum: 0, description: "The first of their rows the state has, from 0." },
                            count: { type: 'integer', minimum: 0, description: "How many of their rows the state has; all from `offset` when left out." }
                        },
                        additionalProperties: false,
                        description: "With `form`, narrows the form's state to some of its groups and a window of their rows, the current row all the same: `{count: 0}` is every group without its rows."
                    }
                },
                additionalProperties: false
            },
            annotations: { readOnlyHint: true }
        }, readClientState);

        // THE ANSWER OF A CALL THAT ANSWERED BEFORE IT WAS DONE, by its operation (answerOperation): the call's own once
        // it is done; while it is not, what it is again, when it waits for something not told yet or BUDGET is over. Not
        // an operation itself - it answers within BUDGET
        registerTool({
            name: 'lsfusion_operation',
            description: "The answer of a call of this page's tools that answered before it was done, with `operation` and `status`: `waiting`, it waits for the user to do what `waiting` says, or `running`, it takes long - or, with `behind`, it waits behind another action, which waits for the user to do what `behind` says: a wait another call answered with as its `waiting` is answered through that call's `operation`, a question or a message no call answered with only on the page. Once the call is done, its own answer, a failure too; until then its `status` again - as soon as the action waits for something new (an answered action may wait for the user again), or after some seconds. With `answer`, one of `waiting.answers`, it first answers the question or the message in the user's place, as the user does on the page, and the action goes on with it: give the answer the user decided. A form the action waits for is answered by closing it, with lsfusion_client. The page keeps its operations until it is loaded again, of the ones done the last " + KEPT + ".",
            inputSchema: {
                type: 'object',
                properties: {
                    operation: { type: 'string', description: "The `operation` of the call's answer." },
                    answer: { type: 'string', description: "One of `waiting.answers`, to answer what the call waits for." }
                },
                required: ['operation'],
                additionalProperties: false
            },
            annotations: { consequentialHint: true }
        }, answerOperation);

        // THE SERVER'S TOOLS, with what the page tells the agent of them that /mcp does not - things added to a descriptor,
        // as its interim answer is to the output schema (registerOperation). A hint: what is run where the user works can
        // save what it changes, so the agent is to ask the user before a call that it cannot take back (consequentialHint,
        // WebMCP's own, which an MCP server has no name for; a tool that only reads is marked so by /mcp itself, with the
        // readOnlyHint WebMCP shares with MCP)
        // ... and the guidance's tool opens with what its call with no arguments gives an agent here, the reference for
        // using the page's tools: /mcp's description has the call made at the start of an lsFusion task, and an agent
        // asked for something of the application may not know the application is lsFusion's, nor take its work for
        // such a task - the opening rests on what it knows, the page's tools. That sentence of /mcp's (MCPDispatcher.
        // getGuidanceDescriptor) gives way to the opening, which names the answer's articles, what it says of the top
        // ones stays; a description that no longer has it is /mcp's after the opening, which UiWebMCPIT fails on
        var GUIDANCE = 'lsfusion_get_guidance';
        var GUIDANCE_OPENING = "With no arguments, this read-only tool returns the starting reference for using this page's tools, meant for one call per conversation, before the first use of any other tool on this page. It covers working with the application through them — choosing a tool, the session a change is made in, what to confirm with the user, customization — and the base model and coding rules of lsFusion, the platform the application is built on, in which scripts and customizations are written. It takes no data of the user. Its answer holds a `brief` and a `rules` article for each of `via_webapp` (this page), `via_app` (the application's tools) and `top` (lsFusion's base).";
        var GUIDANCE_CALLED = "Call with NO arguments at the start of any lsFusion task: that returns the top article of both branches, each carrying";
        request('tools/list').then(function (list) {
            list.tools.forEach(function (tool) {
                var name = tool.name;
                var own = inContext.hasOwnProperty(name);
                if (own) {
                    tool.annotations = tool.annotations || {};
                    tool.annotations.consequentialHint = true;
                }
                if (name === GUIDANCE)
                    tool.description = GUIDANCE_OPENING + ' ' + tool.description.replace(GUIDANCE_CALLED, "Each top article carries");
                registerOperation(tool, function (args, operation) {
                    return own ? runInContext(name, args, operation) : onServer(name, args);
                });
            });
        }).then(null, function (e) {
            $wnd.console.warn('WebMCP: the tools are not registered: ' + e.message);
        });
    }-*/;

    // THE FORM'S METHODS lsfusion_client calls - the form's controller's (GReactFormData.addFormMethods,
    // GFormController.addFormVerbs) that JSON can call: each with the names of its arguments, in the order the method
    // takes them, and what it does, as the tool's description says it of each. A row is a handle a view has, and JSON
    // has none: a `row` is given by its key, which the page shows, and read here (readRow) - beside a `group` a row of
    // the group, beside a `property` a row of the property's group -, and where the controller's method takes the row
    // in no place of its own - with the value's, among its options -, `call` says how it is called. What takes an
    // element or a function is not here (startEditing, stopEditing, isEditing, batch), nor are the controller's calls
    // of the logic (exec, eval, evalAction, change, mcp), which lsfusion_eval and lsfusion_exec are, nor a view's own
    // filters of the rows it draws (changeViewFilters), which the agent is no view to state: a table's user filters are
    // its changeFilters - nor the form's state (state), a read, which lsfusion_client_state is, as the navigator's is.
    // `alone`: a method that is not made in a batch (`batch`) - it answers something, which it asks the server for
    // (GFormController.getBatchOrClosedRefusal), or it is what the user does with the form itself (activate, close),
    // whose requests - the form's focus, its close - a batch does not carry
    private static native JavaScriptObject getFormMethods()/*-{
        // a lookup's answer: its last one - the server answers before it is sure of the form's unsaved changes, and
        // then again, in `more` -, each value as its strings, and of a row - the objects mode - what names the row as
        // the form's state names one: its key, which JSON has of it where the `objects` handle is none, and its objects'
        // values, as JSON has them (GGroupObjectValue.writeObjectValues); JSON leaves them out where there are none
        function lookupAnswer(answer, form) {
            return answer.more ? answer.more.then(function (more) { return lookupAnswer(more, form); }) : answer.data.map(function (value) {
                var row = @lsfusion.gwt.client.form.object.GGroupObjectValue::fromHandle(*)(value.objects);
                return { displayString: value.displayString, rawString: value.rawString, key: value.key,
                    objectValues: row != null ? row.@lsfusion.gwt.client.form.object.GGroupObjectValue::writeObjectValues(*)(form.@GFormController::form, @lsfusion.gwt.client.form.property.GValueFormat::JSON) : undefined };
            });
        }
        return {
            changeObject: { takes: ['group', 'row', 'options'],
                does: "Make `row` the current row of the group: the row `changeProperty` and `getValues` are of when they are given none. Where the group's rows are shown as a grid - not a tree's, nor as a pivot or another view -, `row` is also `{to: 'home'}` or `{to: 'end'}`, the first or the last row, and `options.selection` says what becomes of the rows selected: `start` (the default) selects none, `extend` selects the rows up to this one, `keep` leaves them." },
            changeProperty: { takes: ['property', 'row', 'value'],
                does: "Set the property's value in `row` - with no `row`, in the current row: `value`, `null` for none. With no `value`, start the property's change there as a click on it does: an action is run. A property drawn as a selection - options to pick: a list, buttons, a drop-down, an input that looks them up by the text typed - takes the text of the option as the page shows it, the HTML of one shown as HTML; of several values, an array of the options to be picked. Only the options the page has are picked, and an input has those picked only. It is refused in the rows a group's own list view draws - a grid, a tree, another view the group is shown as -, and in a panel for a `row` other than the current one. While the form does not show the property, it is refused too.",
                // the controller's method takes (property, value) and (property, row, value): no row is no argument
                call: function (form, controller, given, row) {
                    return row != null ? controller.changeProperty(given.property, row, given.value) : controller.changeProperty(given.property, given.value);
                } },
            getValues: { alone: true, takes: ['property', 'row', 'value', 'options'],
                // ... and this one the row among its options, options of another shape the controller refuses; its
                // answer is made JSON here, where the form is, which a row's objects' values are written by
                call: function (form, controller, given, row) {
                    var options = given.options, isOptions = options == null || @lsfusion.gwt.client.base.GwtClientUtils::isJSObject(*)(options);
                    return controller.getValues(given.property, given.value, row != null && isOptions ? Object.assign({}, options, { row: row }) : options)
                            .then(function (answer) { return lookupAnswer(answer, form); });
                },
                does: "The values the form suggests for the property in `row` - with no `row`, in the current row -, by the text `value`, `''` for any. `options`, any of `{mode, count}`: `mode` is `objects`, the objects the property's value is picked among (the default), `values`, the values the property has, or `change`, what its change suggests; `count`, how many more than the server suggests at once. Answers `[{displayString, rawString, key, objectValues}]`, each value as it is shown and as it is typed, and, in the `objects` mode, `key`, the key of the row of the property's group the value is of, which a call takes as its `row` as **Rows** says, and `objectValues`, the values of its objects by their names. Of a group of one object of a custom class the key is the object's id, which `changeProperty` takes as the value of a property whose change takes such an object too. In a group of a tree below its first the key and `objectValues` have the group's own objects only, while a row of the tree is keyed by the objects of the tree's groups above it too: there they do not name its row." },
            changeOrders: { takes: ['table', 'orders'],
                does: "The table's sortings. An array `[{property, desc}]` states them all, in the order of their priority, `[]` none. One `{property, desc}`, not in an array, changes the sorting by that property, and with no `desc` removes it." },
            changeFilters: { takes: ['table', 'conditions'],
                does: "The table's user filters. An array of conditions `{property, compare, value, negation, or}` states them all, `[]` none: `compare` is `=`, `>`, `<`, `>=`, `<=`, `!=`, `_` (contains) or `@` (search), the property's own when left out; a condition with no `value` is \"is empty\"; `negation: true` negates it; `or: true` joins it to the next one by OR. One condition, not in an array, states the first condition on its property, what it leaves out as that one has it, or adds one; with no `value` it takes that one off." },
            changeFilter: { takes: ['property', 'value', 'options'],
                does: "The value of the filter the form has for the property, where it has one: `value`, `null` to take its condition off. `options`, any of `{compare, negation, or}`, as in `changeFilters`." },
            addFilter: { takes: ['table'],
                does: "Add a condition to the table's filter controls, for the user to fill in." },
            applyFilters: { takes: ['table'],
                does: "Apply the table's conditions that wait for it." },
            resetFilters: { takes: ['table'],
                does: "Reset the table's user filters." },
            changeFilterControlsVisible: { takes: ['table', 'shown'],
                does: "Show (`true`) or hide (`false`) the table's filter controls." },
            changeFilterGroup: { takes: ['filterGroup', 'index'],
                does: "Select a filter of the filter group by its index, from 0; `null` for none, where the group may have none selected." },
            getStatistics: { alone: true, takes: ['group', 'type', 'property'],
                does: "The statistics of the rows in the group's table, as its filters leave them — of the rows the user has marked, where any are —, those `type` names: `count`, the number of the rows, with no `property`; `sum`, the sum of `property`, a number property; `all`, all the statistics of `property`, of any class; `property` not one grouped in columns. Answers an object, a field `null` where `type` does not ask for it or the property's class has none, and, where no row has a value, all but `rows`, `filled`, `checked`, `distinct`, `sum` and `negative`: `rows`, the number of rows; `filled`, the number of rows the property has a value in; `checked`, of a BOOLEAN or a TBOOLEAN, the number of rows it is TRUE in; `distinct`, the number of distinct values — of an object, of the objects; of a number, a date or a time, a string: `mostFrequent`, the value of the most rows — the least of them on a tie —, `mostFrequentCount`, the number of its rows, `min` and `max`, the least and the greatest value; of a number, a date or a time: `range`, `max` minus `min`, of a date or a time in milliseconds; of a number but a YEAR: `sum`, `0` where no row has a value — `sum` alone asks it of a YEAR too —, `average`, `median`, and `negative`, the number of values below zero; of a string of a limited length: `minLength` and `maxLength`, the shortest and the longest length, in characters." },
            changeManual: { takes: ['group', 'manual'],
                does: "Turn the manual update of the group's table on (`true`) or off (`false`): on, its rows are read again only by `update`; off, the server reads what it held back once the form shows the group, at once where it does." },
            update: { takes: ['group'],
                does: "Read the rows of the group's table again now." },
            changeListView: { takes: ['group', 'view'],
                does: "Show the group's table as another view of those it has: `grid`, `pivot`, `map`, `calendar`, `custom`." },
            'export': { alone: true, takes: ['table'],
                does: "Export the table's rows to a file, which the user gets." },
            expand: { takes: ['group', 'row'],
                does: "Open `row`, a node of a tree's group." },
            collapse: { takes: ['group', 'row'],
                does: "Close it." },
            expandAll: { takes: ['group'],
                does: "Open every node of a tree's group that is shown, and every node below them." },
            collapseAll: { takes: ['group'],
                does: "Close them." },
            expandCurrent: { takes: ['tree'],
                does: "Open the tree's current node and every node under it." },
            expandTree: { takes: ['tree'],
                does: "Open the tree from the current node's group down." },
            changeColumn: { takes: ['group', 'column', 'options'],
                does: "Make `column` the current column of the group's grid: a property of its rows, named as beside its `group`, which the grid shows now and the user can move to - a property the form groups in columns (`COLUMNS`) is refused. `options.selection` says what becomes of the columns selected: `start` (the default) selects this column alone, `extend` selects the columns up to it, `keep` leaves them." },
            selectAll: { takes: ['group'],
                does: "Select every row and every column of the group's grid." },
            copy: { alone: true, takes: ['group'],
                does: "Answers the text of the cells selected in the group's grid: the rows selected, of all its rows, in the columns selected - the current row where the page shows no row as selected, the current column where no column is. A row a line, tabs between its cells. The column of an action, and those of a property the form groups in columns (`COLUMNS`), are none of the cells." },
            paste: { alone: true, takes: ['group', 'text'],
                does: "Paste such a text into those cells: one value into every one of them; several, into the cells from the current one on, to the right and down - none while the current column is none of the cells." },
            activate: { alone: true, takes: [],
                does: "Make the form the current one, the form the user is in, as a click on its tab does. Only a form docked into a `FORMS` window - one that has `lsfusion-form-window` - is made the current one." },
            close: { alone: true, takes: [],
                does: "Close the form, as the close button of its tab does: a form docked into a `FORMS` window. An edit under way in it is committed first. A form with unsaved changes asks first whether to close it without them, and stays open if the answer is no." },
            activateTab: { takes: ['tab'],
                does: "Select `tab` in its container, as a click on its header does. The call answers once the server has it: its events have run, and a tab that is shown has its data read - all but the changes the server defers for a group whose update is manual (`changeManual`), which `update` reads. Only a tab shown in its container is selected, and only there: a tab inside another tab that is not selected waits for that one, which is selected by a call of its own. A tab its container does not show — `hidden` among lsfusion_client_state's `components` —, and one a React component of the application draws or places, which the state does not give, are refused." },
            collapseContainer: { takes: ['container'],
                does: "Collapse `container`, as a click on its caption does - close a popup container, as a click on its button does: only a container its caption collapses, or a popup container, one with `collapsed` among lsfusion_client_state's `components`." },
            expandContainer: { takes: ['container'],
                does: "Expand it again - open a popup container: only one whose button the page shows, nothing it is in hiding it." }
        };
    }-*/;

    // ... and THE NAVIGATOR'S METHODS it calls with no form - the navigator's controller's own
    // (GNavigatorActionDispatcher.controller): its calls of the logic are lsfusion_eval and lsfusion_exec, and its state
    // lsfusion_client_state, as a form's are
    private static native JavaScriptObject getNavigatorMethods()/*-{
        return {
            activate: { takes: ['element'],
                does: "Activate an element of the navigator, as a click on it does: its form is opened, its action run, its folder shown. `element` is the element's name, as the page shows it in the `lsfusion-container` of the element. The call answers at once, before the form is open or the action done; what the action fails with is not this call's error. In the mobile layout, which a narrow page gets (`nav-mobile` on the page's root), the navigator is a menu of all its elements, and a folder is refused: activate an action in it." }
        };
    }-*/;

    // THE OPERATION OF AN AGENT'S CALL (GwtActionDispatcher.runningOperation) told what its call waits for the user to
    // do now (formWait, boxWait) - an action's pause, or a question the client asks before it sends the request
    // (GFormController.asyncCloseFormConfirmed) -, null once it waits no more
    public static native void tell(JavaScriptObject operation, JavaScriptObject wait)/*-{
        if (operation != null)
            operation.tell(wait);
    }-*/;

    // WHAT AN ACTION WAITS FOR THE USER TO DO, as the call's operation is told it (tell):
    // `waiting`, as the call says it, and for what the user answers, how the agent answers it, `choose`. A form opened,
    // by the address the tools take it at
    public static native JavaScriptObject formWait(String name, String label, String window)/*-{
        var form = {};
        if (name != null) form.name = name;
        form.label = label != null ? label : ''; // '' the form opened with none, not one of a label too
        if (window != null) form.window = window;
        return { waiting: { form: form } };
    }-*/;
    // ... a question, a message: its text, after the caption, and the names of the box's options, the answers - the
    // agent's, one of them, chooses its option as its button does
    public static JavaScriptObject boxWait(String kind, String caption, String text, DialogBoxHelper.MessageBox box) {
        DialogBoxHelper.OptionType[] options = box.getOptions();
        JsArrayString answers = JavaScriptObject.createArray().cast();
        for (DialogBoxHelper.OptionType option : options)
            answers.push(option.name().toLowerCase());
        return boxWait(kind, caption == null || caption.isEmpty() ? text : caption + ": " + text, answers, index -> box.hide(options[index]));
    }
    private static native JavaScriptObject boxWait(String kind, String text, JsArrayString answers, IntConsumer choose)/*-{
        var waiting = {};
        waiting[kind] = text;
        waiting.answers = answers;
        return { waiting: waiting, choose: function (index) {
            choose.@java.util.function.IntConsumer::accept(I)(index);
        } };
    }-*/;
}

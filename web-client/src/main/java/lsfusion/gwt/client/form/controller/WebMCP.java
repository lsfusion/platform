package lsfusion.gwt.client.form.controller;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.JsArrayString;
import lsfusion.gwt.client.action.GRequestUserInputAction;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.view.DialogBoxHelper;
import lsfusion.gwt.client.base.view.DialogModalWindow;
import lsfusion.gwt.client.classes.GType;
import lsfusion.gwt.client.classes.data.GFileType;
import lsfusion.gwt.client.classes.data.GJSONType;
import lsfusion.gwt.client.form.property.GValueFormat;
import lsfusion.gwt.client.form.property.JSValueConverter;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.cell.controller.CommitReason;
import lsfusion.gwt.client.form.property.cell.controller.InputDialog;
import lsfusion.gwt.client.form.property.cell.view.GUserInputResult;

import java.util.List;
import java.util.function.IntConsumer;

// WebMCP: the page hands the browser's AI agent its tools, through document.modelContext where the browser has one.
// The tools of the application's MCP server (/mcp, at url): a tool is the server's - its description, what it is called
// with and what it answers -, and so is its run. The page substitutes one thing, the run of lsfusion_eval and of
// lsfusion_exec: the script, or the action, runs where the user works, who sees what it shows - in the navigator, or
// in the form the call's `form` says. And it adds to what the agent is told of the tools: which only read and which can
// save, and what lsfusion_get_guidance gives an agent on the page, its description's opening. And a tool of the page's
// own, lsfusion_client: a method of a form's controller or the navigator's, or a read of its state.
// A read alone answers at once. A method or a call of a server tool is an operation, which answers once it is done,
// or before, where it waits for the user or takes long - and then lsfusion_operation, a tool of the page's own too,
// gives its answer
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
                return failure(name, e.message);
            });
        }
        function failure(name, message) {
            return { content: [{ type: 'text', text: name + ' error: ' + message }], isError: true };
        }

        // AN OPERATION answers once it is done - or before, where it waits for the user,
        // which the platform tells it (operation: a form an action opened to wait for, a question, a message, an input), or
        // where it takes long (BUDGET) - with the operation, whose answer lsfusion_operation gives, answering its question
        // or message, or giving its input the value, too. A browser gives the agent's call only so long, and a form the
        // action waits for is the agent's to fill in, which it can only once the call has answered
        var BUDGET = 10000, KEPT = 50;
        var operations = Object.create(null), done = [], lastOperation = 0;
        function operate(name, run) {
            var operation = { name: name, waits: [], told: null, behind: null, ran: false, answer: undefined, listeners: [] };
            // WHAT IT WAITS FOR: each wait told (tell) until it is over (end) - what the client shows the user to close
            // while it handles the call (GwtActionDispatcher.shown), which may outlive the run, several at once -, each in
            // turn, the first one told not over yet being what it waits for now (waitOf). It is done once it has run and
            // waits for nothing (isDone)
            operation.tell = function (wait) {
                if (!isDone(operation)) {
                    operation.waits.push(wait);
                    changed(operation);
                }
            };
            operation.end = function (wait) {
                var index = operation.waits.indexOf(wait);
                if (index >= 0) {
                    operation.waits.splice(index, 1);
                    settle();
                }
            };
            function settle() {
                if (isDone(operation)) {
                    // a message may outlive the request: the state goes into the answer here, once, however often asked.
                    // The call is done whatever the read does: a value the state cannot write fails the read alone
                    if (operation.readState != null && !operation.answer.isError)
                        try {
                            operation.answer.state = operation.readState();
                        } catch (e) {
                            operation.answer = failure(name, "the call is done - do not make it again -, but its state is not read: " + e.message);
                        }
                    operation.readState = operation.told = operation.behind = null; // the form it ran in let go: the operation is kept
                    if (operation.id != null) { // its answer is to be asked for: kept, the last KEPT of the operations done
                        done.push(operation);
                        if (done.length > KEPT)
                            delete operations[done.shift().id];
                    }
                }
                changed(operation);
            }
            var running = answered(name, function () {
                return run(operation); // ... told so where the call runs (inOperationContext)
            });
            running.then(function (answer) {
                operation.ran = true;
                operation.answer = answer;
                settle();
            });
            return answerOf(operation);
        }
        function changed(operation) {
            operation.listeners.slice().forEach(function (listener) {
                listener();
            });
        }
        function waitOf(operation) {
            return operation.waits.length > 0 ? operation.waits[0] : null;
        }
        function isDone(operation) {
            return operation.ran && operation.waits.length === 0;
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
                    var wait = waitOf(operation);
                    if (isDone(operation))
                        answer(operation.answer);
                    else if (wait != null && wait !== operation.told)
                        answer(interim(operation));
                }
                operation.listeners.push(check);
                check();
            });
        }
        // ... the answer of an operation that is not done: the operation to ask for its answer, and what it waits for -
        // or, held up behind another action that waits for the user, what that action waits for, which is not the
        // call's to answer (inOperationContext): its request is sent, and runs whatever is answered there
        function interim(operation) {
            if (operation.id == null)
                operations[operation.id = String(++lastOperation)] = operation;
            var wait = operation.told = waitOf(operation);
            var answer = { operation: operation.id, status: wait != null ? 'waiting' : 'running' };
            var again = " lsfusion_operation with this `operation` gives its answer; calling " + operation.name + " again would run it again.";
            if (wait != null) {
                answer.waiting = wait.waiting;
                answer.note = "The call is not done: it waits for the user to do what `waiting` says." + again;
            } else {
                var behind = operation.behind != null ? operation.behind() : null;
                if (behind != null) {
                    answer.behind = Object.assign({}, behind.waiting);
                    delete answer.behind.answers;
                    answer.note = "The call is not done: it waits behind another action, which waits for the user to do what `behind` says. The call has been sent and cannot be taken back; whatever is answered there, it runs, and may have run already. This call does not answer it: where another call answered with it as its `waiting`, that call's `operation` does." + again;
                } else
                    answer.note = "The call is not done: it takes long." + again;
            }
            return answer;
        }
        // ... and the answer lsfusion_operation gives of the operation it names: what answerOf gives - with an answer,
        // after the wait the operation told is answered, in the user's place: the dialog's option chosen, as its button
        // chooses it, or the input given its value. A form the action waits for is answered by closing it, as the user
        // does: it has no answer
        function answerOperation(args) {
            checkFields(args, ['operation', 'answer', 'value'], "the call");
            if (typeof args.operation !== 'string')
                throw new Error("`operation` must be a string");
            var operation = operations[args.operation];
            if (operation === undefined)
                throw new Error("no operation `" + args.operation + "` on this page: an operation is the `operation` of a call's answer, and the page loaded again has none of the ones before");
            if (args.answer !== undefined && args.value !== undefined)
                throw new Error("give either `answer` or `value`, not both");
            if (args.answer !== undefined || args.value !== undefined) {
                var wait = waitOf(operation);
                if (wait == null)
                    throw new Error("operation `" + operation.id + "` waits for no answer: " + (isDone(operation) ? "it is done, lsfusion_operation with `operation` alone gives its answer" : "it runs"));
                if (wait !== operation.told) // what it waited for when it was told has been answered, by the user
                    throw new Error("operation `" + operation.id + "` waits for what it has not told yet: lsfusion_operation with `operation` alone tells it");
                if (wait.choose == null)
                    throw new Error("operation `" + operation.id + "` waits for a form, which is answered by closing it: lsfusion_client with `form` " + JSON.stringify(wait.waiting.form) + ", `close` - or, for a form docked into no `FORMS` window, `changeProperty` of `formClose`");
                if (args.value !== undefined) {
                    if (wait.give == null)
                        throw new Error("`value` is only for `waiting.input`");
                    wait.give(args.value);
                } else {
                    var chosen = wait.waiting.answers.indexOf(args.answer);
                    if (chosen < 0)
                        throw new Error("`answer` must be one of " + wait.waiting.answers.join(', '));
                    wait.choose(chosen);
                }
            }
            return answerOf(operation);
        }
        // ... an interim answer, as an output schema has it
        var INTERIM_SCHEMA = {
            type: 'object',
            properties: {
                operation: { type: 'string', description: "The operation, for lsfusion_operation." },
                status: { type: 'string', 'enum': ['waiting', 'running'] },
                waiting: { type: 'object', description: "What the call waits for the user to do: `form`, the address of a form an action opened; or, with `answers`, the names of the answers, `question` or `message`, the text the user is shown, or `input`, a value to enter: its `type` (`file` for a file, of `extensions` where given), the old `value` if any, `multiple` where it takes several." },
                behind: { type: 'object', description: "Of a call that runs: what the action it waits behind waits for the user to do, as `waiting` says it, without `answers`." },
                note: { type: 'string' }
            },
            required: ['operation', 'status']
        };
        // ... and a failure: an agent's client that checks an answer against the schema gives the model the mismatch in
        // place of a text the schema does not have
        var FAILURE_SCHEMA = {
            type: 'object',
            properties: {
                content: { type: 'array', items: { type: 'object' }, description: "The failure's text." },
                isError: { 'const': true }
            },
            required: ['content', 'isError']
        };
        // ... and a tool that the page runs as an operation
        function registerOperation(tool, run) {
            if (tool.outputSchema)
                tool.outputSchema = { type: 'object', anyOf: [tool.outputSchema, INTERIM_SCHEMA, FAILURE_SCHEMA] };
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

        // THE CONTROLLER A CALL IS FOR, as its `form` says - one rule for every tool that runs where the user works. None
        // given: no form, the call is the navigator's. Given, it addresses an open form as ACTIVATE FORM does - by its
        // name, the label it was opened with, the window it was opened into -, which is to be one; with none of the
        // parts, `{}`, it is the current form, which is the platform's - none under a modal popup, and a form embedded
        // in a cell is the editor of the form the cell is in, which stays current
        function readContext(address) {
            var context = findContext(address);
            if (context == null)
                throw new Error("the user is in no form");
            return context;
        }
        // ... null for `{}` where the user is in no form, or in one still loading
        function findContext(address) {
            if (address == null)
                return { form: null, controller: navigatorController };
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
            } else // a part that is not given is null for Java, not undefined
                form = formsController.@FormsController::findForm(*)(address.label == null ? null : address.label,
                        address.name == null ? null : address.name, address.window == null ? null : address.window, JSON.stringify(address));
            return form != null ? { form: form, controller: form.@GFormController::controller } : null;
        }
        // ... and its operation, the dispatcher's while the call runs up to its requests, which is at once
        // (GwtActionDispatcher.runOperation): the requests it makes there are its own, and wait while the dispatch there
        // is paused for the user - what the operation then waits behind is what that dispatch asks (interim)
        function inOperationContext(context, operation, run) {
            var form = context.form;
            var dispatcher = form != null ? form.@GFormController::actionDispatcher : formsController.@FormsController::getDispatcher()();
            operation.behind = function () {
                return dispatcher.@lsfusion.gwt.client.controller.dispatch.GwtActionDispatcher::getWait()();
            };
            return dispatcher.@lsfusion.gwt.client.controller.dispatch.GwtActionDispatcher::runOperation(*)(operation, run);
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
            var context = readContext(args.form);
            return inOperationContext(context, operation, function () {
                var calls = context.controller.mcp;
                return calls[tool.call].apply(calls, [args[tool.run]].concat(args.params || []));
            });
        }

        // THE PAGE'S OWN TOOL, lsfusion_client: a method of the client's, where the user works, called by its name, the
        // method's arguments given by theirs - with `form`, a method of that form's controller
        // (GFormController.controller); with none, of the navigator's (GNavigatorActionDispatcher.controller), as the
        // tools that run an action read it (readContext). So a name may be both a form's method and the navigator's.
        // Or several methods of a form, in one request (`batch`). Its `state` asks for the controller's state, beside
        // the method or on its own. The call is the page's to check, there being no server to say what is wrong with it
        var CLIENT = 'lsfusion_client';
        var formMethods = @WebMCP::getFormMethods()(), navigatorMethods = @WebMCP::getNavigatorMethods()();
        // a ROW is given by its key, a string or a number, as the page shows it on the row's element, or by its objects'
        // values, `{object: value}`, as the state gives them; the method takes the row, a handle JSON has none of: the
        // row they name of the `group` given beside it (GFormController.readRow), or of the `property`'s group
        // (readPropertyRow) - of a list group, the client's or one the server finds in the request the row is sent with.
        // Beside a group `{to: 'home'}` and `{to: 'end'}` are the method's to read - an edge of the rows (changeObject) -,
        // and so is a row beside what is no group of the form's, for the method to say
        function readRow(form, given) {
            var row = given.row;
            if (row == null || typeof given.group === 'string' && @lsfusion.gwt.client.base.GwtClientUtils::isJSObject(*)(row)
                    && Object.keys(row).length === 1 && (row.to === 'home' || row.to === 'end'))
                return row;
            var read = typeof given.group === 'string' ? form.@GFormController::readRow(Ljava/lang/String;Lcom/google/gwt/core/client/JavaScriptObject;)(given.group, row)
                    : typeof given.property === 'string' ? form.@GFormController::readPropertyRow(Ljava/lang/String;Lcom/google/gwt/core/client/JavaScriptObject;)(given.property, row) : null;
            return read != null ? read : row;
        }
        // a call of a method, `{method, args}`, as the page checks it before the method is called: the method one of
        // those of what the call is for, its arguments those it takes - and every one it cannot do without given: the
        // method takes them in their order, so a missing one would be refused as the one in its place, by the method's
        // own words for its positional call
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
            var needed = method.takes.filter(function (field) {
                return !isOptional(method, field);
            });
            needed.forEach(function (field) {
                if (given[field] === undefined)
                    throw new Error("missing field `" + field + "`: `args` of " + call.method + " needs " + needed.join(', '));
            });
            return { name: call.method, method: method, given: given };
        }
        function isOptional(method, field) {
            return method.optional != null && method.optional.indexOf(field) >= 0;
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
        // the navigator's state has no fields: one that narrows a form's is said so, with the call that takes it
        function checkNavigatorState(filter) {
            var narrowing = filter != null && typeof filter === 'object' ? Object.keys(filter) : [];
            if (narrowing.length > 0 && narrowing.every(function (field) { return ['groups', 'offset', 'count'].indexOf(field) >= 0; }))
                throw new Error("`state` with `" + narrowing.join("`, `") + "` is a form's: `" + JSON.stringify({ form: {}, state: filter })
                        + "` for the form the user is in; the navigator's, without `form`, has no fields");
            checkFields(filter, [], "`state` without `form`");
        }
        function callClientMethod(args) {
            checkFields(args, ['method', 'args', 'batch', 'form', 'state'], "the call");
            // an agent's first question, where the user is, asked as a call of a method
            if (args.method === 'state')
                throw new Error("`state` is no method but a field of the call, given beside `method` or alone: `{\"form\":{},\"state\":{}}` for the form the user is in, `{\"state\":{}}` for the navigator");
            var calls = args.hasOwnProperty('method') || args.hasOwnProperty('batch'), filter = args.state;
            // the state alone of the form the user is in, asked for to see where the user is, is the navigator's where
            // the user is in none, or in one still loading: it says so, by its `forms`. What narrows a form's narrows
            // nothing there
            var context = !calls && filter !== undefined ? findContext(args.form) : readContext(args.form), nowhere = context == null;
            if (nowhere)
                context = readContext(null);
            var form = context.form;
            // the state asked for, its filter checked before anything is made, read of the form the call addresses -
            // the address may name another once the call is done -, the navigator's once that form is closed
            var readState = null;
            if (filter !== undefined) {
                if (form != null) {
                    var state = @lsfusion.gwt.client.form.design.view.GFormState::readFilter(*)(form, filter);
                    readState = function () {
                        return form.@GFormController::isVisible()() ? state.@lsfusion.gwt.client.form.design.view.GFormState::write()() : navigatorController.state();
                    };
                } else {
                    if (nowhere)
                        @lsfusion.gwt.client.form.design.view.GFormState::checkFilter(*)(filter);
                    else
                        checkNavigatorState(filter);
                    readState = navigatorController.state;
                }
            }

            // A snapshot on its own is no operation: the agent can read a form even while its action waits
            if (!calls) {
                if (readState == null)
                    throw new Error("the call needs `method`, `batch` or `state`");
                if (args.hasOwnProperty('args'))
                    throw new Error("`args` is given with `method`");
                return { state: readState() };
            }

            return operate(CLIENT, function (operation) {
                operation.readState = readState;
                return inOperationContext(context, operation, function () {
                    return callInContext(context, args);
                });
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
                for (var index = 0; index < calls.length && failed == null; index++) {
                    try {
                        invokeMethod(context, calls[index]);
                    } catch (e) {
                        failed = { index: index, message: e.message };
                    }
                    // a call may make several requests or none (a selection sends the options that change), and
                    // what it made before a throw goes too: the server refuses a request, the answer names its call
                    calls[index].end = form.@GFormController::getBatchSize()();
                }
            });
            function callName(index) {
                return "`batch[" + index + "]` (" + calls[index].name + ")";
            }
            function local(sent) {
                var said = [callName(failed.index) + " failed: " + failed.message + "."];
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
                if (e.refusals != null) { // the calls the server refused, each named - the others made, where there are any
                    var said = e.refusals.map(function (refusal) {
                        var index = calls.findIndex(function (call) { return call.end > refusal.batchIndex; });
                        calls[index].refused = true;
                        return "The server refused " + callName(index) + ": " + refusal.message + ".";
                    });
                    if (failed != null)
                        said.push(local("The calls before it were sent, in one request."));
                    else if (calls.some(function (call) { return !call.refused; }))
                        said.push("The other calls were made.");
                    throw new Error(said.join(' '));
                }
                var stopped = "What the server made before the failure stays done, nothing is taken back.";
                throw new Error(failed != null ? local("The calls before it were sent, in one request, which the server failed: " + e.message + ". " + stopped)
                        : "The server failed the calls' request: " + e.message + ". " + stopped);
            });
        }
        function describeMethods(methods) {
            return Object.keys(methods).map(function (name) {
                var method = methods[name];
                return "- `" + name + "(" + method.takes.map(function (field, index) {
                    var listed = (index > 0 ? ", " : "") + field;
                    return isOptional(method, field) ? "[" + listed + "]" : listed;
                }).join('') + ")` — " + method.does;
            }).join('\n');
        }
        var aloneMethods = Object.keys(formMethods).filter(function (name) {
            return formMethods[name].alone;
        }).join(', ');
        // the methods are described where a method is named, not in the tool's description: Claude Code cuts that at 4 096
        // characters, and nothing of a schema
        function methodSchema(description) {
            return { type: 'string', 'enum': Object.keys(formMethods).concat(Object.keys(navigatorMethods).filter(function (name) {
                return !formMethods.hasOwnProperty(name);
            })), description: description };
        }
        registerTool({
            name: CLIENT,
            description: "Call a method of the application's client, where the user works - of an open form: what the user does with its tables, sortings, filters and values -, or of the navigator; done in what the user sees. Or read what the client has, `state`.\n\n" +
                "Before a call that changes stored data - the form's `formApply`, another action that saves, a delete -, tell the user what it will change and wait for a yes: the request itself is not one. Unless asked, do not undo a change you did not make.\n\n" +
                "`method` names the method - its own description lists them all -, `args` its arguments: with `form` a method of that form, with none the navigator's. A method answers `{result}`, `{}` for changes alone. A refusal says why. A call that waits for the user - a form an action opened, a question, a message, an input - or takes long answers before it is done, with an `operation`: lsfusion_operation gives its answer and answers what it asks.\n\n" +
                "`state` alone reads it at once, `{state}`; it changes nothing. Beside `method` or `batch`, on success the answer adds the form's `state` when done, the navigator's with no `form` or once the form is closed.\n\n" +
                "**Names in a form**, as `state` gives them: `group`, `tree`, `filterGroup` and `container` (of the design) by their names; `table`, a group's table, by the group's name, or a tree; `tab`, a container that is a tab, or a property or a table that is one, `PROPERTY(name)` or `GRID(group)` - tabs and collapsing containers in the state's `components`. The page shows them in `lsfusion-container` (`GRID(group)`, `GRID(TREE tree)`, `FILTERGROUP(filterGroup)`, a container's name), a tab's in `lsfusion-tab`. A `property` is as `lsfusion-property` on its cells, header and field shows it: `group.property`, or `property` of no group; the group can be left out where no other property of the form has the name; beside its `group`, and in a group's table's sortings and conditions, the part after the group; in a tree's, whole.\n\n" +
                "**Rows.** `row` is a row of `group`, beside a `property` of its group: its key, a string or a number - a `key` of the group's `rows` in `state`, a row element's `lsfusion-row` (its `lsfusion-group` the group), a `key` `getValues` answers -, a row the form has; or its objects' values, `{object: value}`, as `objectValues` give them - of an object of a custom class its id. By objects' values a call takes any row of a list group, not in a tree nor a pivot, its filters leave, though the client may not have it: the server finds it, and refuses the call where the list has none or is not shown now (hidden, or updated by hand) - in `batch`, that call alone. `changeObject` to a row the client does not have makes it current when the server answers, so it is called alone, and a property drawn as a selection is not set in it.\n\n" +
                "**Columns.** A property grouped in columns (`COLUMNS`) has a column per key: `column` is its key - a `key` of its `columns` in `state`, the `lsfusion-column` of its cell or its column's header in a table, or of its view in a panel - or its objects' values, `{object: value}`, as `objectValues` give them; a method that takes `column` beside `property` is given one for such a property, and for no other; a sorting and a condition take `''` too, at the current objects of its column groups, as the form's `ORDERS` sorts by such a property.\n\n" +
                "**Values** are JSON: a number, a string, `true` / `false`, an object or an array for a JSON property, `null` for none; a date or a time an ISO string, as shown (`2026-11-15`, `10:30`, `2026-11-15T10:30`) or with seconds, and milliseconds, in the form's time zone, a date and time's date its start; a `ZDATETIME` its moment too (`2026-11-15T07:30:15.250Z`, or another offset up to 18 hours); interval `from - to`. Methods answer values as the state gives them.",
            inputSchema: {
                type: 'object',
                properties: {
                    method: methodSchema("The method to call: its name, with its arguments - one in brackets may be left out -, and what it does.\n\n" +
                        "**Methods of a form.**\n" + describeMethods(formMethods) + "\n\n" +
                        "**Methods of the navigator.**\n" + describeMethods(navigatorMethods)),
                    args: { type: 'object', description: "The method's arguments, by their names." },
                    batch: {
                        type: 'array',
                        items: {
                            type: 'object',
                            properties: {
                                method: methodSchema("A method of a form, as `method`."),
                                args: { type: 'object', description: "Its arguments, as `args` are." }
                            },
                            required: ['method'],
                            additionalProperties: false
                        },
                        minItems: 1,
                        description: "With `form`, in place of `method` and `args`: calls of the form's methods, whose changes go to the server in one request, in their order; the answer is `{}`. A call sees the earlier calls' changes as the page has them before the server answers: a row is one the form showed, or one named beside a property by its key or objects' values; one the server finds (`changeObject` to `{to}`) is not current yet. Called alone: " + aloneMethods + ". An unknown method, one called alone, or an argument unknown or left out refuses the whole batch before any call is made; a call the page refuses stops the later ones, the earlier ones' changes being sent; one the server refuses stops no other; the error names either. A failure on the server is the request's, no call named: the later calls are not made, what was made before stays done."
                    },
                    form: {
                        type: 'object',
                        properties: {
                            name: { type: 'string', description: "`Namespace.form`." },
                            label: { type: 'string', description: "The label it was opened with, `''` for none." },
                            window: { type: 'string', description: "The `FORMS` window it is docked into, none without `lsfusion-form-window`." }
                        },
                        additionalProperties: false,
                        description: "The form whose method is called or state read: the address of ONE open form by any of its `name`, `label` and `window`, or `{}`, the form the user is in; the page shows it in the form element's `lsfusion-form`, `lsfusion-form-label`, `lsfusion-form-window`, and the navigator's state lists it. Omitted: the navigator."
                    },
                    state: {
                        type: 'object',
                        properties: {
                            groups: { type: 'array', items: { type: 'string' }, description: "The names of the groups the state has; all of them when left out." },
                            offset: { type: 'integer', minimum: 0, description: "The first of their rows the state has, from 0." },
                            count: { type: 'integer', minimum: 0, description: "How many of their rows the state has; all from `offset` when left out." }
                        },
                        additionalProperties: false,
                        description: "`{}`, or with `form` a filter that narrows the form's state to some of its groups and a window of their rows, the current row all the same: `{count: 0}` is every group without its rows. With `method` or `batch`, checked before the call is made.\n\n" +
                            "With `form`, that form's state: whether it is current, its properties and filter groups of no group, its `components` - tabs and collapsing containers, each `active` or `collapsed`; a tab `hidden` there is not shown, and `activateTab` refuses it; a popup container is collapsed while closed -, its groups - properties, rows with `key`, `objectValues` and cells, the current row, a PANEL group's current object, a list group's sortings, user filters and filter groups (`conditions`: each filter's condition as code) - and its trees, with sortings and user filters. A property grouped in columns (`COLUMNS`) lists its `columns` (`key`, `objectValues`, `hidden` where its SHOWIF hides one, a panel one's `value`). For a list property grouped this way, `row.cells[property][column.key]` gives the cell in that column. `rows` are those the client has, maybe fewer than the filters leave: `rowCount` counts them before `state` narrows them; the server's count is the `count` of `getStatistics`. A property's `notNull: true`: the form marks it required. Its `pending`, its cells' too: the server holds its values back, and the value given may not be current; its `component`, the `components` entry it is or is nearest in - from there up through each entry's `parent`, a tab with `active: false` or a container with `collapsed: true` hides it. A group's `updatePending`: the server holds back its rows - its update is manual, or every place needing them is hidden - or anything else its manual update holds back; only a property's `pending` says values are held back while the user does not see them. With no `form`, `state` being `{}`, or with `form` `{}` where the user is in no loaded form, the navigator's state: `forms`, the open forms by their addresses - one still `loading` by its caption, named only where it opens into a `FORMS` window -, `current: true` the user's, `blocked: true` one a modal form opened from it masks; `windows`, the navigator's elements in each window - in the mobile layout none, `menu` gives them.\n\n" +
                            "The form, its properties, its `components` entries and the navigator's elements also have `debugInfo`, what their detailed tooltips show, shown to the user or not: `canonicalName` - none of a component, whose name is its key - and `declaration` `{module, path, line, column}`, from 1 - `path` as lsfusion_files_read takes it, none where no file has the module or customization code declares the form; `metacode: true` inside a metacode the file has unexpanded, the line counting the generated code; a property also its `objects`' captions, `sid`, `formDeclaration` (as `declaration`, with no `module`), `script` (its statement's first 10000 characters) and, not of an action, `table`, `class`, `params`.\n\n" +
                            "Its names, keys and values are those the calls take - **Names in a form**, **Rows** and **Values**: a form by its entry's `name`, `label` and `window` (a `loading` one takes no call), a row by its `key` or `objectValues`; a PANEL group's current object, which has no rows, is its `current`, `{key, objectValues}`, `null` for none; a change value is of the kind its entry's `changeType` says. A property's `change` says how a change of it is made: `input`, `changeProperty` with a `value`; `list`, a `value` `getValues` with `mode` `change` suggests, then `changeProperty`; `exec`, `changeProperty` with no `value` - or, for an action whose entry also has `changeType`, with a `value` of that kind; absent, no call changes it. Its `valueType` is its value's class as the language spells it (`NUMERIC[14,2]`, `DATE`, a custom class's name). A column with `focusable: false` is refused by `changeColumn`. A property with `echoSymbols: true` is a password, hidden from the user: no `value` of it is given, none are looked up. lsfusion_eval and lsfusion_exec take an object as `params` by its value in `objectValues` (of a custom class its id), not by a key of several objects."
                    }
                },
                additionalProperties: false
            },
            // a property's change runs what the form's author wrote for it, which can save: the agent is to ask the
            // user before a call that it cannot take back
            annotations: { consequentialHint: true }
        }, callClientMethod);

        // THE ANSWER OF A CALL THAT ANSWERED BEFORE IT WAS DONE, by its operation (answerOperation): the call's own once
        // it is done; while it is not, what it is again, when it waits for something not told yet or BUDGET is over. Not
        // an operation itself - it answers within BUDGET
        registerTool({
            name: 'lsfusion_operation',
            description: "The answer of a call of this page's tools that answered before it was done, with `operation` and `status`: `waiting`, it waits for the user to do what `waiting` says; `running`, it takes long - with `behind`, it waits behind another action, which waits for the user to do what `behind` says, without `answers`: that wait is answered through the `operation` of the call that told it as its `waiting`, one no call told only on the page. Such a call has been sent: called again, its tool runs it again; held up behind another action, it cannot be taken back and may have run already. Once the call is done, its own answer, a failure too; until then its `status` again, as soon as the call waits for something new (an answered action may wait again) or after some seconds. With `answer`, it answers the question or the message in the user's place: the user decides the answer - ask, unless the user has answered this very question. The call goes on with it. With `value`, it gives what `waiting.input` asks for - as changeProperty's `value`, an array where `multiple`, a file as lsfusion_eval's parameters take one -; `answer` `cancel` cancels it. A form the action waits for is answered by closing it, with lsfusion_client. The page keeps its operations until it is loaded again, of the done ones the last " + KEPT + ".",
            inputSchema: {
                type: 'object',
                properties: {
                    operation: { type: 'string', description: "The `operation` of the call's answer." },
                    answer: { type: 'string', description: "One of `waiting.answers`." },
                    value: { description: "`waiting.input.value` is the old one." }
                },
                required: ['operation'],
                'not': { required: ['answer', 'value'] },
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
    // takes them - `optional`, those it can do without, as it takes one not given -, and what it does, as the tool's
    // description says it of each. A row is a handle a view has, and JSON
    // has none: a `row` is given by its key or its objects' values, and read here (readRow) - beside a `group` a row of
    // the group, beside a `property` a row of the property's group -, and where the controller's method takes the row
    // in no place of its own - with the value's, among its options -, `call` says how it is called. What takes an
    // element or a function is not here (startEditing, stopEditing, isEditing, batch), nor are the controller's calls
    // of the logic (exec, eval, evalAction, change, mcp), which lsfusion_eval and lsfusion_exec are, nor a view's own
    // filters of the rows it draws (changeViewFilters), which the agent is no view to state: a table's user filters are
    // its changeFilters. The controller's state, as the navigator's, is asked for by `state`, outside the methods.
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
            changeObject: { takes: ['group', 'row', 'options'], optional: ['options'],
                does: "Make `row` the current row of the group, the one `changeProperty` and `getValues` take when given none. Where the group's rows are a grid, not a tree's, `row` is also `{to: 'home'}` or `{to: 'end'}`, the first or the last row, and `options.selection` says what becomes of the selected rows: `start` (the default) selects none, `extend` the rows up to this one, `keep` leaves them." },
            changeProperty: { takes: ['property', 'row', 'value', 'column'], optional: ['row', 'value', 'column'],
                does: "Set the property's value in `row` (the current row when none): `value`, `null` for none; with no `value` at all, start its change as a click does - an action is run; a value its list lacks and a change the form does not allow are refused. A property drawn as a selection (a list, buttons, a drop-down, a lookup input) takes the option's text as the page shows it (its HTML if shown so), several values an array; only options the page has are picked, of a lookup input its picked ones only. Such a property is refused in rows a list view draws, in a panel for a `row` other than the current one, and while the form does not show it. A selection's value is refused in a `column` the form does not show.",
                // the controller's method takes (property, value) and (property, row, value) - no row is no argument -,
                // the property named with its column, {property, column}, where the call gives one
                call: function (form, controller, given, row) {
                    var property = given.column != null ? { property: given.property, column: given.column } : given.property;
                    return row != null ? controller.changeProperty(property, row, given.value) : controller.changeProperty(property, given.value);
                } },
            getValues: { alone: true, takes: ['property', 'row', 'value', 'options', 'column'], optional: ['row', 'options', 'column'],
                // ... and this one the row - and the column - among its options, options of another shape the
                // controller refuses; its answer is made JSON here, where the form is, which a row's objects' values
                // are written by
                call: function (form, controller, given, row) {
                    var options = given.options, isOptions = options == null || @lsfusion.gwt.client.base.GwtClientUtils::isJSObject(*)(options);
                    if (isOptions && (row != null || given.column != null))
                        options = Object.assign({}, options, row != null ? { row: row } : null, given.column != null ? { column: given.column } : null);
                    return controller.getValues(given.property, given.value, options)
                            .then(function (answer) { return lookupAnswer(answer, form); });
                },
                does: "The values the form suggests for the property in `row` (the current row when none) by the text `value`, `''` for any; `options` `{mode, count}`: `mode` `objects` (the default), rows of the property's group found by its value - an empty answer says nothing of the options -, `values`, the property's values, `change`, what its change offers (for a `list` change); `count`, how many more than the server suggests. Refused, in every mode, for a property with `echoSymbols: true`, a password. Answers `[{displayString, rawString, key, objectValues}]`; in `objects` mode `key` and `objectValues` name, as `row`, the row of the property's group the value is of - not in a tree's group below its first. Of a group of one object of a custom class the key is the object's id, which `changeProperty` takes as a value of such an object." },
            changeOrders: { takes: ['table', 'orders'],
                does: "An array `[{property, desc}]` replaces sortings in priority order in every group, including omitted groups. Even `[]` keeps sortings `orders` omits: by a property with no integration name (NOEXTID), with one the group repeats or, in a tree, whose `group.property` is read as another group's property. One `{property, desc}` changes the sorting by that property. Omit `desc` to remove it. A sorting by a property grouped in columns is `{property, desc, column}`, one such changing the sorting by that property and column." },
            resetOrders: { takes: ['table'],
                does: "Clear all the table's user sortings, including those omitted from `orders`." },
            changeFilters: { takes: ['table', 'conditions'],
                does: "An array of `{property, compare, value, negation, or}` replaces the user filter conditions the view can list. `[]` clears those conditions; it keeps conditions on properties with no integration name (NOEXTID), with one the group repeats or, in a tree, whose `group.property` is read as another group's property, and on actions, which `filters` omits. `compare` is `=`, `>`, `<`, `>=`, `<=`, `!=`, `_` (contains) or `@` (search), the property's own when left out; no `value` is \"is empty\"; `negation: true` negates; `or: true` joins it to the next by OR. One condition, not in an array, states the first on its property, keeping what it leaves out, or adds one; with no `value` it takes it off. A condition on a property grouped in columns is `{property, compare, value, negation, or, column}`, one such stating the first on that property and column." },
            changeFilter: { takes: ['property', 'value', 'options'], optional: ['value', 'options'],
                does: "The value of the filter the form has for the property, where it has one: `value`, `null` or no `value` at all to take its condition off. `options`, any of `{compare, negation, or}`, as in `changeFilters`. The filter of a property grouped in columns is on its own column, the `column` of its group's `filter` entry in `state`; a condition on another column of it is stated by `changeFilters`, which names its column." },
            addFilter: { takes: ['table'],
                does: "Add a condition to the table's filter controls, for the user to fill in." },
            applyFilters: { takes: ['table'],
                does: "Apply the table's conditions that wait for it." },
            resetFilters: { takes: ['table'],
                does: "Clear all the table's user filters, those `filters` omits too." },
            changeFilterControlsVisible: { takes: ['table', 'shown'],
                does: "Show (`true`) or hide (`false`) the table's filter controls." },
            changeFilterGroup: { takes: ['filterGroup', 'index'], optional: ['index'],
                does: "Select the filter group's filter by its index, from 0; `null` or no `index` for none, where the group may have none selected." },
            getStatistics: { alone: true, takes: ['group', 'type', 'property', 'column'], optional: ['property', 'column'],
                does: "Statistics of the rows of the group's table as its filters leave them - of the marked ones, where any are - by `type`: `count`, with no `property`; `sum` of a number `property`; `all` of `property`, any class. Answers an object of `rows`, `filled`, `checked` (TRUE, of a BOOLEAN or a TBOOLEAN), `distinct`, `mostFrequent` (the least on a tie), `mostFrequentCount`, `min`, `max`, `range` (of dates and times in ms), `sum`, `average`, `median`, `negative` (below zero) - these four of a number but a YEAR, `sum` asked alone of a YEAR too -, `minLength`, `maxLength` (of a string of a limited length): `null` where `type` or the property's class has none, and, with no value in any row, all but `rows`, `filled`, `checked`, `distinct`, `sum` and `negative`." },
            changeManual: { takes: ['group', 'manual'],
                does: "Turn the manual update of the group's table on (`true`), its rows read again only by `update`, or off (`false`), the server reading what it held back once the form shows the group." },
            update: { takes: ['group'],
                does: "Read the rows of the group's table again now." },
            changeListView: { takes: ['group', 'view'],
                does: "Show the group's table as another of its views: `grid`, `pivot`, `map`, `calendar`, `custom`." },
            'export': { alone: true, takes: ['table'],
                does: "Answers the table's rows as a file, as lsfusion_eval answers one: `text`, `base64`, a `url` of a big one." },
            expand: { takes: ['group', 'row'],
                does: "Open `row`, a node of a tree's group." },
            collapse: { takes: ['group', 'row'],
                does: "Close it." },
            expandAll: { takes: ['group'],
                does: "Open every shown node of a tree's group and every node below them." },
            collapseAll: { takes: ['group'],
                does: "Close them." },
            expandCurrent: { takes: ['tree'],
                does: "Open the tree's current node and every node under it." },
            expandTree: { takes: ['tree'],
                does: "Open the tree from the current node's group down." },
            changeColumn: { takes: ['group', 'column', 'options'], optional: ['options'],
                does: "Make `column`, a property of the group's rows named as beside `group`, the current column of its grid - the first of that name it shows that the user can move to. Of a property grouped in columns (`COLUMNS`) `column` is `{property, column}`, refused where two properties of the group carry the name, the inner `column` as in **Columns.** `options.selection`: `start` (the default) selects it alone, `extend` the columns up to it, `keep` leaves them." },
            selectAll: { takes: ['group'],
                does: "Select every row and every column of the group's grid." },
            copy: { alone: true, takes: ['group'],
                does: "Answers the text of the selected cells of the group's grid - the selected rows, of all its rows, in the selected columns; the current row or column where none is selected -, a line per row, tabs between cells; no action's column." },
            paste: { alone: true, takes: ['group', 'text'],
                does: "Paste such a text into those cells: one value into every one; several, into the cells from the current one on, to the right and down - none while the current column is none of the cells." },
            activate: { alone: true, takes: [],
                does: "Make the form, docked into a `FORMS` window (one with `lsfusion-form-window`), the current one, the form the user is in, as a click on its tab does." },
            close: { alone: true, takes: [],
                does: "Close the form docked into a `FORMS` window, as its tab's close button does: an edit under way is committed first; with unsaved changes the user is asked first, and a no keeps it open." },
            activateTab: { takes: ['tab'],
                does: "Select `tab` in its container, as a click on its header does; answers once the server has run its events and read a shown tab's data - but what a manually updated group defers, which `update` reads. Only a tab its container shows: one in a tab not selected waits for that one, selected by its own call. A tab `hidden` in the state's `components`, or one a React component draws or places, is refused." },
            collapseContainer: { takes: ['container'],
                does: "Collapse `container`, as a click on its caption does, or close a popup container, as its button does: one with `collapsed` in the state's `components`." },
            expandContainer: { takes: ['container'],
                does: "Expand it, or open a popup container: one whose button the page shows, nothing it is in hiding it." }
        };
    }-*/;

    // ... and THE NAVIGATOR'S METHODS it calls with no form - the navigator's controller's own
    // (GNavigatorActionDispatcher.controller): its calls of the logic are lsfusion_eval and lsfusion_exec, its state
    // asked for by `state`, as a form's is
    private static native JavaScriptObject getNavigatorMethods()/*-{
        return {
            activate: { takes: ['element'],
                does: "Activate a navigator element, as a click on it does: its form opens, its action runs, its folder is shown. `element` is its name, from the element's `lsfusion-container`. Answers once the form is open or the action is done - the action's failure is this call's -, a folder at once. In the mobile layout (`nav-mobile` on the page's root), a menu of all the elements, a folder is refused: activate an action in it." }
        };
    }-*/;

    // THE OPERATION OF AN AGENT'S CALL told what the client shows the user to close while it handles the call
    // (GwtActionDispatcher.shown) - formWait, dialogWait, inputWait -, until it is closed (end)
    public static native void tell(JavaScriptObject operation, JavaScriptObject wait)/*-{
        if (operation != null)
            operation.tell(wait);
    }-*/;
    public static native void end(JavaScriptObject operation, JavaScriptObject wait)/*-{
        if (operation != null)
            operation.end(wait);
    }-*/;

    // WHAT THE USER IS TO DO, as the call's operation is told it (tell): `waiting`, as the call says it, and for what
    // the user answers, how the agent answers it, `choose`. A form the action waits for, by the address the tools take
    // it at
    public static native JavaScriptObject formWait(String name, String label, String window)/*-{
        var form = {};
        if (name != null) form.name = name;
        form.label = label != null ? label : ''; // '' the form opened with none, not one of a label too
        if (window != null) form.window = window;
        return { waiting: { form: form } };
    }-*/;
    // ... a dialog answered by its options: a question, if it has several, else a message - its text after its caption,
    // and the names of its options, the answers: the agent's, one of them, chooses its option as its button does
    public static JavaScriptObject dialogWait(DialogModalWindow dialog) {
        DialogBoxHelper.OptionType[] options = dialog.getOptions();
        JsArrayString answers = JavaScriptObject.createArray().cast();
        for (DialogBoxHelper.OptionType option : options)
            answers.push(option.name().toLowerCase());
        String caption = dialog.getCaption(), text = dialog.getText();
        return dialogWait(options.length > 1 ? "question" : "message", caption == null || caption.isEmpty() ? text : caption + ": " + text, answers, index -> dialog.hide(options[index]));
    }
    private static native JavaScriptObject dialogWait(String kind, String text, JsArrayString answers, IntConsumer choose)/*-{
        var waiting = {};
        waiting[kind] = text;
        waiting.answers = answers;
        return { waiting: waiting, choose: function (index) {
            choose.@java.util.function.IntConsumer::accept(I)(index);
        } };
    }-*/;

    // ... an input, whose value the user enters in its dialog and the agent gives in the user's place (give): what kind of
    // value it is, as the state names it - but a file, which the state gives by its address and the agent by its content,
    // so with no old value either
    public static JavaScriptObject inputWait(InputDialog dialog, GRequestUserInputAction action) {
        JavaScriptObject input = GwtClientUtils.newObject();
        if (action.readType instanceof GFileType) {
            GwtClientUtils.setField(input, "type", "file");
            List<String> extensions = ((GFileType) action.readType).getValidExtensions();
            if (extensions != null)
                GwtClientUtils.setField(input, "extensions", GwtClientUtils.toArray(extensions));
        } else {
            GwtClientUtils.setField(input, "type", GValueFormat.JSON.getTypeName(action.readType));
            if (action.hasOldValue)
                GwtClientUtils.setFieldOrNull(input, "value", GValueFormat.JSON.convert(action.readType, null, PValue.convertFileValue(action.oldValue)));
        }
        GwtClientUtils.setFlag(input, "multiple", action.multipleInput);
        return inputWait(input, dialog, action);
    }
    private static native JavaScriptObject inputWait(JavaScriptObject input, InputDialog dialog, GRequestUserInputAction action)/*-{
        return { waiting: { input: input, answers: ['cancel'] }, choose: function () {
            dialog.@InputDialog::hide()();
        }, give: function (value) {
            @WebMCP::giveInput(*)(dialog, action, value);
        } };
    }-*/;
    // what the agent gives is read in full before the dialog is closed, so a value refused leaves the input open. Only a
    // multiple input takes an array apart: a JSON value itself can be one
    private static void giveInput(InputDialog dialog, GRequestUserInputAction action, JavaScriptObject value) {
        boolean several = action.multipleInput && GwtClientUtils.isJSArray(value);
        PValue[] values = new PValue[several ? GwtClientUtils.jsArrayLength(value) : 1];
        for (int i = 0; i < values.length; i++)
            values[i] = readInput(action.readType, several ? GwtClientUtils.jsArrayGet(value, i) : value);
        dialog.commitEditing(new GUserInputResult(false, values, null), CommitReason.FORCED);
    }
    // ... a file as the JSON of its description, which the server reads (InputResult.get), a string being the file's text
    private static PValue readInput(GType type, JavaScriptObject value) {
        if (type instanceof GFileType) {
            type = GJSONType.instance;
            if (GwtClientUtils.isJSString(value)) {
                JavaScriptObject file = GwtClientUtils.newObject();
                GwtClientUtils.setField(file, "text", value);
                value = file;
            }
        }
        return JSValueConverter.convertFromJSValue(type, value);
    }
}

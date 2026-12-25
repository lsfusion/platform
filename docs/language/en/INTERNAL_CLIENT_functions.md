---
slug: "/INTERNAL_CLIENT_functions"
title: 'INTERNAL CLIENT functions'
---

The web client runs a JavaScript function named in an [`INTERNAL CLIENT`](INTERNAL_operator.md#client) action or action statement. [Client JavaScript modules](Client_JavaScript_modules.md#named-exports-and-auto-registration) describes how the function is exposed and found by name.

### Arguments and result {#arguments-and-result}

The web client passes the call parameters first, followed by the controller. Parameters of the scalar classes — numbers, strings, logical values, dates and times — arrive as JavaScript values the way [the values in a React view's rows](React_projection.md#values) do. Every `NULL` argument arrives as JavaScript `null`, including a `BOOLEAN` argument (represented as `false` in React rows). A parameter of a file class — `FILE`, `NAMEDFILE` or a [file of a specific type](../paradigm/Built-in_classes.md#specificfile) — arrives without the file: the function gets a string that is neither a link to the file nor its contents. A function that needs a file is passed its contents converted to a string, or a link to it, in a parameter of a string class. An action running in a form supplies the [form controller](Form_and_navigator_controllers.md#the-form-controller). An action running in the navigator supplies the [navigator controller](Form_and_navigator_controllers.md#navigator-controller).

The client counts the function's declared parameters using its `length` property. Counting stops before the first parameter with a default value or a rest parameter (`...args`). If the count includes a parameter after the controller, the client passes a success callback there. If the count includes a second parameter after the controller, the client passes a failure callback there.

If the function declares callback parameters, it must invoke one callback exactly once to complete the call, including on failure. Pass the result to the success callback or the error message as a string to the failure callback. The call remains pending until a callback is invoked.

If the count includes no callback parameters, the client uses the return value directly and never awaits a returned `Promise`.

With `TO`, the client converts the value returned by the function or passed to the success callback according to the class of the destination property ([value formats](Form_and_navigator_controllers.md#value-formats)). A conversion error fails the action just like an error in the function.

```js
function reload(controller) { controller.exec('refreshData'); }

function readClipboard(controller, resolve, reject) {
    navigator.clipboard.readText().then(resolve, error => reject(error.message));
}
```

### Requests through the controller {#controller-requests}

The form processes requests through its controller one at a time. A request made by the JavaScript function runs after the action that called it finishes. The form can answer value lookups ([`getValues`](Form_and_navigator_controllers.md#looking-up-values)) out of turn.

When the action waits for the function (`WAIT` or `TO`), the function must finish before a queued form request it makes can run. If the function waits for that request, neither the function nor the action can finish.

Requests made through the navigator controller do not wait for one another, nor for an action in the navigator that waits for the function: the function can wait for such a request.

The web client starts the next `CLIENT` call in the same form or navigator after the current asynchronous function invokes one of its callbacks. If the action waits for that next call, the current function must invoke a callback before a queued form request it makes can run. If a request the function makes through the navigator controller runs an action that itself waits for a `CLIENT` call in the same navigator, that request can finish only after the current function invokes a callback.

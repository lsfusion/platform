---
slug: "/SHOW_operator"
title: 'SHOW operator'
---

The `SHOW` operator creates an [action](../paradigm/Actions.md) that [opens a form](../paradigm/Open_form.md) in [interactive view](../paradigm/In_an_interactive_view_SHOW_DIALOG.md).

### Syntax

```
SHOW [formId =] target
    [formActionOptions]
    [{initActionOperator}]
```

Where `target` is one of two forms — the *named-form* opens a previously declared form:

```
formName [OBJECTS objName1 = expr1 [NULL], ..., objNameN = exprN [NULL]]
```

and the *class-form* opens the [list or edit form](../paradigm/Interactive_view.md#edtClass) of a class:

```
classFormType className = expr [NULL]
```

And `formActionOptions` is any combination of the following options, in any order:

```
FILTERS filterExpr1, ..., filterExprM
syncType
windowType
manageSessionType
sessionScopeType
cancelType
READONLY
CHECK
ACTIVATE [USER]
```

Where `windowType` is one of:

```
FLOAT
WINDOW [windowName]
EMBEDDED
POPUP
IN containerName
```

### Description

The `SHOW` operator creates an action that opens the specified form. The `OBJECTS` block sets [initial values](../paradigm/Open_form.md#params) for the form's objects (in the class-form, the single `= expr` plays the same role for the form's only object, which is implicitly named `object` and can be referenced by that name inside `FILTERS` expressions). Inside `formActionOptions`, the `FILTERS` clause attaches [additional filters](../paradigm/Open_form.md#contextFilters) computed from the calling context. The remaining options control the form-opening behavior — flow, layout, session, system-action visibility, and other modifiers. The trailing block `{initActionOperator}` runs once when the form is opened.

### Parameters

- `formId`

    [String literal](Literals.md#strliteral) - the label the opened form carries, by which later actions address it: [`ACTIVATE FORM`](ACTIVATE_operator.md) and [`CLOSE FORM`](CLOSE_FORM_operator.md). Several open forms may carry the same label: `CLOSE FORM` requests that each of them close, while `ACTIVATE FORM` activates the first one it finds in the `FORMS` windows. By default, the opened form carries none; the empty label `''` is the same as none.

- `formName`

    Form name. [Composite ID](IDs.md#cid).

- `classFormType`

    Type of the class form to open. It is specified by one of the keywords:

    - `LIST` — the selection (list) form
    - `EDIT` — the editing form

- `className`

    Name of the [custom class](../paradigm/User_classes.md) whose list or edit form is opened. Composite ID.

- `objName1, ..., objNameN`

    Names of form objects for which initial values are specified. [Simple IDs](IDs.md#id).

- `expr`, `expr1, ..., exprN`

    [Expressions](Expression.md) whose values are used as the initial values of the corresponding form objects.

- `NULL` after the initial value

    Keyword. Allows the passed initial value to be `NULL`. By default, if any passed value is `NULL`, the action is skipped and control passes to the next action. A passed `NULL` does not become the object's value: it is the same as passing no value, and the group's [default object](../paradigm/Interactive_view.md#defaultobject) becomes current.

- `initActionOperator`

    [Context-dependent action operator](Action_operators.md#contextdependent) that runs on form opening, after the form's [`EVENTS ON INIT`](Event_block.md) handlers.

### Options

- `filterExpr1, ..., filterExprM`

    Non-empty list of expressions that define additional filters applied to the form. Each expression can use both the calling context parameters and the form's own objects. It has to use at least one object of the form. If a parameter of the calling context has the same name as an object of the form, the name means the parameter.

- `syncType`

    The [flow-control](../paradigm/In_an_interactive_view_SHOW_DIALOG.md#flow) mode. One of:

    - `WAIT` — synchronous (wait for the form to close)
    - `NOWAIT` — asynchronous (continue immediately after opening)

    By default, the platform picks `WAIT` when the call is itself made from a modal form, when more session usages will follow in the same call, or when the chosen window-type is itself modal (`FLOAT`, `EMBEDDED`, `POPUP`), and otherwise `NOWAIT`.

<a className="lsdoc-anchor" id="windowtype"/>

- `windowType`

    The [form layout](../paradigm/In_an_interactive_view_SHOW_DIALOG.md#location): `FLOAT` shows the form as a floating window, `WINDOW` as a tab in the system forms window `System.forms` - or in the [`FORMS` window](WINDOW_statement.md) `windowName` names, which is how a form is drawn as a header or a side panel - `EMBEDDED` and `POPUP` as in-place editors, and `IN` places the form inside `containerName` — a form-qualified [design component](DESIGN_statement.md#selector) (the form's name followed by the component's path within that form's design) that must be a container. The container is looked up in the design of the form in whose context the action is executing, a customized copy having its own — a form shown `IN` a container of another form looks it up in its own design as well, not in that form's; if that design does not have it, or there is no form, the form is shown as with no `IN`. By default, `FLOAT` is used in synchronous mode and `WINDOW` in asynchronous mode. In synchronous mode a `WINDOW` tab blocks the form it is opened from until it is closed, and from a form shown as a window it is shown as a window, like `FLOAT`: to open a tab from a form shown as a window, specify `NOWAIT`.

    `IN` requires a container whose children the platform lays out. A container a React component draws, a container that component draws inside it and a container with an [HTML template](HTML_templates.md#form-container-places) have no place for the form: the component draws what it holds from its data, and the template places only the children its places name. In such a container the form is shown as with no `IN`. To show the form inside a React component, give the destination container `custom = NULL` for the platform to draw it, and [place it with `<Platform>`](React_platform_components.md#placing) inside the component.

    - `windowName`

        Name of the window the form is docked into. [Composite ID](IDs.md#cid) of a window declared with `WINDOW ... FORMS`. Any other window is an error. The mobile web client and the desktop client draw `System.forms` alone, so there the form opens in `System.forms`, as a tab.

- `manageSessionType`

    Overrides whether the opened form is the [session owner](../paradigm/Interactive_view.md#owner). One of:

    - `MANAGESESSION` — force ownership
    - `NOMANAGESESSION` — force non-ownership

    By default, the form is the session owner only if the session has no other owner at opening time.

- `sessionScopeType`

    The session in which the form is opened. One of:

    - `NEWSESSION` — a new top-level session
    - `NESTEDSESSION` — a new [nested](../paradigm/New_session_NEWSESSION_NESTEDSESSION.md) session
    - `THISSESSION` — the current session (default)

- `cancelType`

    Overrides whether the *Cancel* system action (`System.formCancel[]`) is shown on the form. One of:

    - `CANCEL` — shown
    - `NOCANCEL` — hidden

    By default, it is shown if the form is the session owner and the form contains actions that can change the session. With `CANCEL` as well, the action is shown only on a form that is the session owner and is not shown as an in-place editor (`EMBEDDED` or `POPUP`): a form opened with `NOMANAGESESSION`, for example, shows no *Cancel* action with either value.

- `READONLY`

    Keyword. If specified, the form is opened in [read-only](../paradigm/In_an_interactive_view_SHOW_DIALOG.md#extra) mode.

- `CHECK`

    Keyword. If specified, when the user presses the *OK* system action (`System.formOk[]`), the platform first validates the pending session changes (runs the apply pass — constraints, aggregations, event handlers — without committing). The form closes only if the validation passes, otherwise it stays open.

- `ACTIVATE`

    Keyword. If specified, and the same form is already open in the window with the same `formId`, that form is [activated](ACTIVATE_operator.md) instead and no second one is shown. The form that is already open is shown as it is. An open without `formId` means the form opened without one, not any of them. Since the form already open is shown unchanged, `ACTIVATE` can be specified only together with `WINDOW` and `NOWAIT`, and not together with `OBJECTS`, `FILTERS`, `READONLY`, `CHECK`, a session option, a cancel option or an initialization block — those apply to a form being opened and would have nowhere to go.

    When the client predicts this opening and finds the form already open, it activates that form immediately and sends the action to the server. If the action reaches a matching `SHOW`, the server skips creating the form, so its [initialization events](FORM_statement.md) and close events do not run. Other statements and action event handlers execute as usual.

    This early activation happens for an action started from the navigator - by a click or by a key binding - for the action a property runs on its ordinary change or binding, unless the change supplies a value, and, in the web client, for a form event. It does not happen for a value a custom view supplies (a `CUSTOM` renderer's change, the `change` of a React controller's member), for a paste, or for an action a custom view runs by name: there the form is created on the server and closed by the client when it arrives, as described below.

    Reuse is decided when the action is invoked. If the form closes afterwards, this opening does not recreate it. The activation is retained even if the action is rejected or does not reach this `SHOW`.

    Without an early activation, the client checks again when the new form arrives. If a matching form is already open then, the client activates it and closes the new one. In this case the new form's initialization and close events run.

    Adding `USER` leaves the choice to the user: the form is activated only while duplicate forms are forbidden for them (the `forbidDuplicateForms` setting), and holding *Ctrl* when invoking an action from the navigator opens another instance anyway. Without `USER` neither the setting nor *Ctrl* changes it. `USER` is what a [navigator](../paradigm/Navigator.md) form element does.

### Examples

```lsf
date = DATA DATE (Order);
FORM showForm
    OBJECTS dateFrom = DATE, dateTo = DATE PANEL
    PROPERTIES VALUE(dateFrom), VALUE(dateTo)

    OBJECTS o = Order
    FILTERS date(o) >= dateFrom, date(o) <= dateTo
;

testShow ()  {
    // initial values for two objects, init action after opening
    SHOW showForm OBJECTS dateFrom = 2010_01_01, dateTo = 2010_12_31 { MESSAGE 'On init'; };

    // open in a new session as a floating window, with the new object as the current one
    NEWSESSION {
        NEW s = Sku {
            SHOW sku OBJECTS s = s FLOAT;
        }
    }

    // open the named form with panel values, an additional filter, and an instance identifier
    SHOW 'recentOrders' = showForm OBJECTS dateFrom = 2024_01_01, dateTo = 2024_12_31 FILTERS number(o) > 1000 NOWAIT;

    // open the list form of the Sku class, focused on a specific sku
    NEW s = Sku { SHOW LIST Sku = s; }
}
```

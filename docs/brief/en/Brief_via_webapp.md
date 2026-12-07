---
slug: "/Brief_via_webapp"
title: 'Brief: browser WebMCP tools'
---

## Tools in the user's client

This kind extends [`via_app`](Brief_via_app.md): the application's page gives the agent the user's client. `lsfusion_client` changes what the user sees — filters, sortings, the current row, values —, `lsfusion_client_state` reads what the client has — the open forms, a form's rows and values, and the places where the form and its properties are declared — by the names `lsfusion_client` takes, and `lsfusion_eval` / `lsfusion_exec` run where the user works, in the navigator or in a form's session, as their descriptions say. `Authentication.currentUser[]` is the client's user, and that user's access rights apply. A call that waits for the user — a form an action opened, a question, a message — or takes long answers before it is done, with an `operation`: `lsfusion_operation` gives its answer.

## Form recreation {#form-recreation}

On the page, [saved customization](Brief_via_app.md#customization-effect) of a form is shown by recreating the form, of the application by reloading a page opened without `customize=false`, and of the logics after the server starts again, which ends the page's connection as every other client's. `SystemEvents.formRecreate[]`, called through `lsfusion_exec` with `form` addressing a form, closes the form it runs in, without the close confirmation, and creates it again. `System.reload[]` reloads the whole page, which starts the client again, without its leave confirmation, so unsaved edits in every open form, the current one included, are lost.

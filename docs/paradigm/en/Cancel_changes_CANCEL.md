---
slug: "/Cancel_changes_CANCEL"
title: 'Cancel changes (CANCEL)'
---

The *cancel changes* operator completely clears the current [change session](Change_sessions.md).

Clearing the session reverts every change accumulated in it: [data property](Data_properties_DATA.md) values go back to what they were at the start of the session, [newly created](New_object_NEW.md) objects disappear, and [class changes](Class_change_CHANGECLASS_DELETE.md) of existing objects are undone, while [local](Data_properties_DATA.md#local) properties, except those [nested](Session_management.md#nested) for canceling, are reset to `NULL` or, in a [nested session](New_session_NEWSESSION_NESTEDSESSION.md#nested), to the values of the session it was created in.

As with other session management operators, you can explicitly specify [nested local properties](Session_management.md#nested) for the cancel operator.

:::warning
This operator works differently if executed during an [apply transaction](Apply_changes_APPLY.md) — for example, inside the applied action or inside a [global synchronous event handler](Events.md#change). In that case, instead of clearing the session, it cancels the apply that is currently running.
:::

### Language

To declare an action that implements cancellation, use the [`CANCEL` operator](../language/CANCEL_operator.md).

### Examples

```lsf
CLASS Sku;
in = DATA LOCAL BOOLEAN (Sku);

// drop everything accumulated in the current session
dropChanges()  { CANCEL; }

// drop changes but preserve the `in[Sku]` local property
dropChangesKeepIn()  {
    CANCEL NESTED (in[Sku]);
}
```

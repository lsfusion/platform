---
slug: "/NEWEXECUTOR_operator"
title: 'NEWEXECUTOR operator'
---

The `NEWEXECUTOR` operator creates an [action](../paradigm/Actions.md) that runs other actions in a [new execution service](../paradigm/New_threads_NEWTHREAD_NEWEXECUTOR.md) — a server-side thread pool or a client-side dispatcher.

### Syntax

```
NEWEXECUTOR action serviceClause [syncType]
```

where `serviceClause` has one of the following forms:

```
THREADS threadExpr
CLIENT connectionExpr
```

and `syncType` is one of:

```
WAIT [timeoutExpr]
NOWAIT
```

### Description

The `NEWEXECUTOR` operator creates an action inside which every [`NEWTHREAD`](NEWTHREAD_operator.md) is dispatched by the execution service this operator establishes. In `THREADS` mode the service is a server-side thread pool of the given size: each nested thread's body shares the calling code's [change session](../paradigm/Change_sessions.md), and `NEWTHREAD ... SCHEDULE` uses the server-side scheduler. In `CLIENT` mode the service is a client-side dispatcher tied to the given connection: each nested thread's action is delivered to that connection and executed on the application server in its own fresh change session at the connection's navigator level, not bound to any opened form. Interactive operators inside the thread target that connection's UI, and `NEWTHREAD ... SCHEDULE` uses the client-side timer.

`syncType` controls whether the operator waits for nested threads to complete. In `WAIT` mode the operator does not return until every nested `NEWTHREAD` has completed, including those executed in the nested threads themselves, after which the values written by [`NEWTHREAD ... TO p`](NEWTHREAD_operator.md) are applied to the current [session](../paradigm/New_session_NEWSESSION_NESTEDSESSION.md). A bare [`NEWTHREAD ... CLIENT p`](NEWTHREAD_operator.md) without `TO` is not awaited. If a wait timeout is given and some threads do not fit within it, the operator throws. Values from threads that completed earlier are still applied and are visible in an enclosing [`TRY ... CATCH`](TRY_operator.md).

### Parameters

- `action`

    A [context-dependent action operator](Action_operators.md#contextdependent) that defines the action to be executed.

- `threadExpr`

    An [expression](Expression.md) whose value is the server-side pool size. The type is `INTEGER`. If the value is `NULL` or 0, the pool size defaults to the number of available server processors. If all threads of the pool are busy, the action of a new thread starts when one of them becomes free, including when the new thread is created in one of the threads of this pool.

- `connectionExpr`

    An expression whose value is the [connection](../paradigm/User_IS_interaction.md) whose interactive context is used to dispatch the nested `NEWTHREAD`s. The return class is `SystemEvents.Connection`. If the value is `NULL` (or does not resolve to a `SystemEvents.Connection` object), the operator exits without executing the inner action and without raising an error.

- `syncType`

    Synchronization type. One of the following keywords:

    - `WAIT` — synchronous execution: the operator waits for every nested `NEWTHREAD` to complete (except a bare `NEWTHREAD ... CLIENT p` without `TO`, which is not awaited) and applies their `TO` results. May be followed by a timeout expression (see `timeoutExpr`).
    - `NOWAIT` — asynchronous execution: the operator returns as soon as the inner action is executed, without waiting for the nested `NEWTHREAD`s. Incompatible with [`NEWTHREAD ... TO`](NEWTHREAD_operator.md), which requires `WAIT`. `NEWTHREAD ... SCHEDULE PERIOD ...` requires this form because a periodic thread never completes.

    Without `syncType` the operator behaves as `WAIT` without a timeout.

- `timeoutExpr`

    An expression whose value is the wait timeout in milliseconds. The type is `INTEGER` or `LONG`, and the value must be strictly positive. The timeout is applied per wait step and is not a strict overall deadline for all threads — when several threads are awaited concurrently, the total wait time may exceed the configured value.

### Examples

```lsf
testExecutor {
    // Server-side pool of 10 threads, wait for completion
    NEWEXECUTOR {
        FOR id(Sku s) DO {
            NEWTHREAD {
                NEWSESSION {
                    name(s) <- STRING[20](id(s));
                    APPLY;
                }
            }
        }
    } THREADS 10 WAIT;

    // Dispatch on the client side without waiting
    NEWEXECUTOR {
        NEWTHREAD MESSAGE 'Hello from client';
    } CLIENT currentConnection() NOWAIT;

    // Collect results from threads with a wait timeout
    LOCAL a = INTEGER ();
    LOCAL b = INTEGER ();
    TRY {
        NEWEXECUTOR {
            NEWTHREAD { RETURN computeFast(); } TO a;
            NEWTHREAD { RETURN computeSlow(); } TO b;
        } THREADS 2 WAIT 5000;
    } CATCH {
        // a / b may be partially populated if some threads missed the timeout
        MESSAGE 'timed out: ' + messageCaughtException();
    }
}
```

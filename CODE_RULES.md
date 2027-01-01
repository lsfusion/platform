# Code rules — lsFusion platform

The rules for the code of the platform itself; those for the applications written on it are in `docs/rules/`.

The rules the platform's code is written and reviewed by: the checklist names them all, the sections below say each in
full. Keep to them while writing; review by the sections the diff touches. Examples come from the platform's history
(`git show <hash>`); "a first version" is one a review sent back before the commit.

By default a review looks, besides defects, for duplicates, a simpler way (X4), changes the diff can do without (K3) and
the platform's own analogues (P1). A small tradeoff for a significantly simpler design is taken and named in the commit
message, a significant one agreed with the maintainer first.

Most rules apply one idea, **one of each**: one way to solve a problem (P), one place for a piece of logic (G), one
copy of a piece of state (S), one path, with no unexplained exception (X), one shape and one name for a concept (C),
one owner of an element (R). Two copies of anything drift apart, and a later change has to reach, and be reviewed in,
each of them. Hence the first step of every change (P1): look at how the platform's code already does the same thing.
Where no rule names a case, the change still has nothing twice, is as simple as it can be, puts each thing where its
concept lives, reads like the code around it and changes only what it must.

The rules apply to the code a change adds or rewrites; where two of them meet there, the one that names the case holds.
The platform's existing code has priority over them, but for what K3 says of the code a change touches: a precedent that
breaks a rule is followed (P1), and other code that breaks one stays as it is. Either way propose, as a change of its
own, to bring the code in line with the rule, or the rule in line with the code.

## Checklist

All code:
- **P1** Look first at how the platform already does it, and do it that way: reinvent nothing without need.
- **P2** One mechanism per concern: a variant is the general mechanism, restricted.
- **P3** Fix where every path passes, not at one site.
- **P4** What lsFusion can express is written in lsFusion.
- **P5** The platform's own collections: `lsfusion.base.col` outside the GWT client, native maps in it.
- **G1** Keep the call graph small, above all in calls whose meaning is not obvious, however short the method: one call,
  one loop where the order allows, one place for what goes together.
- **G2** Hand a method the finished thing, made once at its source.
- **G3** Put code where its concept lives.
- **S1** The element says what it is: kinds and marks, not flags, forks or lists of names.
- **S2** Keep state minimal: no field without a need of its own, nothing stored that can be derived.
- **S3** The empty case is the general case; what every instance has is created with it.
- **S4** One representation per layer; no values glued into strings; a format has one writer and its reader.
- **S5** One form of a value: brought to it where the value enters or is made, compared plainly inside.
- **X1** No magic: a special case shows why it is there, or goes.
- **X2** No code for what cannot happen: no guards, no shims for unreleased changes, no dead code; assertions are not
  caught.
- **X3** Refuse rather than half-support or ignore; what somebody can want is not refused.
- **X4** The smallest solution: no optimization without a shown need; a minor feature yields to the structure.
- **X5** The main case keeps its shape: a rare case is added to it.
- **C1** Abstract bases for families of kinds; what siblings share lives once.
- **C2** No type without a meaning of its own.
- **C3** Siblings are symmetric; opposite operations stay in pairs.
- **C4** One vocabulary, the platform's: few names, preferably short, related ones styled alike.
- **C5** Override the step that varies: no override calls `super` with other arguments.
- **H1** Comments say why.

Server: **V1** Concurrency by the collections' own operations. **V2** Hot and parallel paths keep master's cost; the
change, not each read, pays for a cache. **V3** One power, one check.

Web client: **W1** The form controller's patterns. **W2** The desktop client and the grid's user preferences follow,
never lead.

React views: **R1** One owner, React or the platform. **R2** React mirrors the platform. **R3** The projection's
contract. **R4** A container is the union of its parts.

Tests: **T1** Tests use the existing API. **T2** A mirror has a parity test.

Commits: **K1** One concern per commit; always first the refactorings, with no change of behaviour, then the
functionality. **K2** Each commit shows the final form of what it adds. **K3** Minimal diff.

## Do it the platform's way

### P1. Look first at how the platform already does it, and do it that way

Every change starts by looking at how the platform's code already does the same thing, and follows it in the same shape
and style: the same problem solved elsewhere (another form container, popup or dispatcher), the family the new one joins
(an entity built like `FormEntity`, its mapping like `ObjectMapping`), the means its siblings use for the same kind of
problem (`@NFLazy` where they use it, not `synchronized` beside it; NF, not an ad hoc value with a version); with a
library, that library's own idiom. A precedent is code that solves the same problem, not code that only looks alike;
where the platform has several ways, follow the one most of its code uses. What the platform already has is used, not
written again beside it: no new mechanism, class or helper for what an existing one does (a variant of an existing
operation is P2, a new kind of a family is no such class; where a helper lives, G3). Only where none fits is a new
mechanism made, and the commit message names the closest code looked at and why it does not fit. Follow a precedent even
when it has a known problem: that is then fixed later everywhere at once, not avoided in one place; the commit message
names the problem, or the rule the precedent breaks, and a better way if there is one.

*Why:* one way per problem keeps the platform readable, and one fix then reaches every place.

*Example:* `6252181244` — a value the server knows of the logics reached the system module through an `ABSTRACT`
property implemented from Java (`addImplementationToAbstractProp(...)`); it became a `DATA` property of `System`
written at every start, as `logicsCaption` and `topModule` are.

### P2. One mechanism per concern

A new caller, context or variant of an existing operation or mark (an annotation such as `@@api`) becomes an option or a
kind of it, replacing only the step that differs — not a second path beside it (a second way to evaluate code or to run
a named action, a second registry of pending requests, a "drop" beside "close") —, and no mechanism is borrowed for a
side effect of it (a batch made only to get a Promise). A variant the general mechanism covers is that mechanism,
restricted: a property's `FILTER` component is one condition of its table's user filters, a single request is a batch of
one. What it cannot carry is refused (X3), not served by a second mechanism; a call with a contract of its own, such as
one returning a result, keeps an entry point of its own.

*Why:* two mechanisms for one concern drift apart, and every later fix has to be made, and tested, twice.

*Example:* `b213cf1875` — `RemoteNavigator` ran an action a client named by a second path beside the navigator
controller's `exec`; that path went, and every such call goes through `exec`. `a3c425faa5` — eight remote methods, one
per kind of request, gave way to `executeBatch`.

### P3. Fix where every path passes

A defect or a need found at one call site is handled where all the sites like it meet — the request send, the shared
read, the general comparison —, not in one caller, kind, type check (`instanceof Date`) or field. Sibling sites treat
the same edge case alike; where the defect is that one place departs from its siblings, the fix ends the departure: a
special case elsewhere that makes up for it (an order of the start, a check at one call site) is still a special case,
however small. When the shared fix is beyond the change, the problem is named and left, not patched at one site.

*Why:* a fix at one site leaves its siblings broken and adds a special case for the next reader.

*Example:* `d68f0dda99` — a closed form's dispatcher fails the requests that reach it in
`RemoteDispatchAsync.gwtExecute`, which they all pass; a first version checked one kind of request at its call site.
`53d1ee7b33` — four operators' defaults, the one set kept outside `System`, moved into it; a first version made every
module's start wait for the module that held them.

### P4. What lsFusion can express is written in lsFusion

A built-in behaviour that equals a language construct is that construct (the navigator opening a form is a
`SHOW ... ACTIVATE`); an existing operator is used rather than a new parameter, and a property or action of a system
module rather than Java. A new syntax form that says what existing constructs can say is sugar, lowered to their
mechanism.

*Why:* the platform and the developer then share one semantics, already documented and tested.

*Example:* `818d403f4a` — the API's `return` request parameter, naming the properties to answer with, went: a request
is answered by the action's export property (`EXPORT`, `exportText() <- …`), as one without the parameter was.
`1faaf9f877`, `eb6b5eceb9` — the navigator's own flag for its form action (`forbidDuplicate`) became an activation
policy, `FormActivateType.USER`, which `SHOW ... ACTIVATE USER` spells.

### P5. The platform's own collections

Use the platform's own collections where it has them, rather than `java.util`:

- Outside the GWT client: `lsfusion.base.col`, wherever the surrounding code allows — the immutable `ImList`, `ImSet`,
  `ImMap`, `ImOrderSet`, `ImOrderMap`, ... made by `ListFact`, `SetFact` and `MapFact`, and their mutable builders
  (`MList`, `MSet`, `MExclMap`, ...) to collect into. Convert (`toJavaList`, `fromJavaList`, `toArray`, ...) only at a
  boundary that requires `java.util` or an array: a library's API, a serialized protocol class. A collection with a
  contract the platform's do not offer (sorted, concurrent) is used as such. A structure that modules extend while the
  logics is built keeps its parts in NF collections, as `FormEntity` does.
- In the GWT client: a registry keyed by model objects or names is a `NativeSIDMap` (keys with a native SID: groups,
  components), a `NativeHashMap` (other objects) or a `NativeStringMap` (names), not a `java.util` map; their
  iteration order is no contract. Where the order matters, keys with a native SID go into a `NativeLinkedSIDMap` (a
  key put again moves to the end), other keys into a `LinkedHashMap`.

*Why:* each side is written in its own, and a `java.util` collection needs a conversion at each crossing; the server's
immutable collections cannot be changed behind their holder's back, and GWT's native maps compile to a JavaScript
`Map`, lighter and faster than the emulated `java.util` ones.

*Example:* `cae2f8465b` — a form's first reading collects its actions in an `MList` and puts its changes first with
`ListFact.add(…, mReadingActions.immutableList())`, making an array only for the protocol class; a first version built
them in an `ArrayList` and prepended to it (`actions.add(0, first)`). `83481467f3` — the delayed selections, a
`NativeSIDMap`, need their order: they became a `NativeLinkedSIDMap`, a class made for it, where a first version took a
`LinkedHashMap`.

## Call graph and placement

### G1. Keep the call graph small

Fewer calls, above all of methods whose meaning is not obvious at the call — not primitive in their logic, whatever
their length: a one-line method that makes a property counts in full; a getter, a collection's operation or a format,
plain where it is called, hardly counts.

- Branches that differ only in the arguments of a call compute them and make one call after them; where the same
  condition also picks what comes before the call and what is done with its result, the branches are written whole under
  one `if`, not as the same conditional repeated in each line. Loops over the same items, or that together walk the
  items of one job, are one loop — where the order of their effects allows.
- Statements that always go together live in one method. A step every caller or overload repeats goes into the callee;
  a check repeated in sibling paths moves up to where they meet; a question asked in several places is one predicate —
  a boolean twin of a throwing check calls the check (as `canEvaluate` calls `checkAPIAccess`).
- A method is extracted for a name — a whole unit, an index computation, a predicate, the part of a general method that
  does one feature's work —, not to move a few lines out of their only caller, unless sibling classes name that step
  too (C3); a helper that only forwards arguments or lambdas is inlined, unless it is a kind's name (C1) or the main
  case's form of a call (X5).
- A value used twice is computed once, into a local (`Version version = getVersion();`). A lambda does not write out of
  itself, through a `Result` or an array, where its return value, or a plain loop in its place, would do.

Merge or extract only where the code reads better for it. Widely reused utilities (collections, formatting,
infrastructure) stay, even where one only forwards: coupling to them is cheap.

*Why:* fewer call sites are fewer places to read, keep in step and break, and what varies shows apart from what does
not.

*Example:* `d66136d621` — two `LinkedHashMap` registries walked by two loops at each step
(`for (… : gridControllers.values()) …; for (… : treeControllers.values()) …`) became one registry walked once
(`tableControllers.foreachValue(table -> table.update(requestIndex, fc))`). `2348c8dc3c` — a tool's call and the
controller's own, told apart by `mcp ? … : …` in three lines, became the two branches of one `if`.

### G2. Hand a method the finished thing

Pass a method what it needs, made once where it comes from. A parameter used only to build X becomes X; what the callee
can derive from an argument it needs anyway, it derives itself; a value does not travel two routes (as a parameter and a
field, or to a lookup and again to the consumer). Pass the narrowest object that holds what is needed — a resolver
rather than the whole logics, the context rather than three of its getters, an interface its owner implements rather
than a lambda made at every call (`GFormObjects`, which `GForm` implements) —, and take the current form, module or call
from its nearest owner (the execution stack, the form being served, the dispatcher a call runs in), not from a
thread-local or a global lookup.

*Why:* every extra route is a place where two copies can disagree.

*Example:* `7197129aea` — the script's resolver hands out how to wrap the stack the action runs in
(`UnaryOperator<ExecutionStack> wrapStack`); a first version passed the script's module down for the callee to build
the stack from. `ea01521056` — `getForm(context, …)` reads the logics, the session and the module from the context its
callers hold.

### G3. Put code where its concept lives

An operation of a class is its instance method, not a static helper that branches on its parameter's type (an
operation over several operands of one kind, such as merging a list of them, may be static). A pure mapping stays a
mapping: a new meaning gets a method of its own beside it. A feature's code with no owner among the existing classes
goes into a class of its own, not into a generic utility; a generic helper goes into the shared utility (`BaseUtils`,
`GwtClientUtils`). The state of one problem is kept together. A self-contained mechanism inside a class — state and a
lifecycle of its own, used through a call or two — is a class of its own beside its like.

*Why:* a reader looks for a thing where its concept is.

*Example:* `14b0b31f6b` — a container's remapping is an overload of `FormEntity.getExEntity`, where a first version
had a static helper branching on `instanceof`; `3350e51e9f` then gave the new meaning a method of its own,
`getInContainer`, which asks the container `supportsIn()`, and kept the mapping a mapping. `307849d385` —
`AttachPanels`, beside `PlacedViews`, keeps the panels a property's row renderers are attached to; a first version kept
them in the rows panel controller.

## State and flow

### S1. The element says what it is: kinds and marks, not flags

Behaviour that differs between elements is stated on the element, where it is made or declared, and the code asks the
element; it is not decided from outside, at each place that uses it.

- In Java, behaviour that differs by kind across several operations is a kind — a subclass, or an implementation
  chosen once where the object is made and then called polymorphically —, not a boolean that steers, a null-or-not
  mode, a sentinel value (`-1`), a table of closures, an `instanceof` / `if (react)` fork at each call site, or a call
  to one kind's object in a step every kind goes through (that step is a hook, overridden by the kinds it concerns: C5).
- In lsFusion, behaviour particular to some actions, properties or forms is declared on them — an annotation such as
  `@@api`, an option — and read from that declaration, not listed by name in Java or inferred from an incidental
  detail of theirs.

An independent option (whether a select shows HTML), a state an element passes through apart from what it is (S2), a
decision one operation makes, or a plain nullable reference ("whose, if any") stays a flag, a branch or a value: no
class per value. Flags that together choose one of several outcomes are one enum, its values named by the outcomes.

*Why:* a decision made outside the element is repeated at every site and visible at none: a flag makes every method
branch on it and lets an operation exist for a kind it means nothing to; a list of names is a special case nobody
finds at the declaration.

*Example:* `4ffbac064f`, `0096fe1255` — an entry of the React projection is a `React…Entry` or a `Platform…Entry`,
chosen once, where it is made; a first version carried modes (`changed == null` for the platform's values, a returned
`consumes` its caller branched on). `f25ea7e2eb` → `b213cf1875` — the names a client may run, kept in
`RemoteNavigator`'s `CLIENT_ACTIONS`, became `@@api` on the actions themselves in `SystemEvents.lsf`. `8e32ff15dc` —
resetting a window's size calls each child's `resetWindowSize()`, which `WindowLayout` declares for every element, where
it tested the child for one class. `fa003e0d5a` — which options a selection reads is one `SelectOptions` (`ALL`,
`SELECTED`, `ALL_OR_SELECTED`, `ALL_OR_NONE`); a first version added a second boolean beside a `Boolean` whose null left
the choice to the count.

### S2. Keep state minimal

Every field, map and flag has a need of its own; a flag that only tells whether another field is in use is that field's
null (`initInteractions`, null once the init has ended). What can be derived is derived where it is used — not stored,
written to the database, carried down, or cached without a measured need. One map with polymorphic values, or one record
per key, rather than parallel collections whose entries go together (unless they are written under different locks); no
registry kept for one call. A structure holds one concern (not a value and its loading state in one field): a value's
status — loading, held back — is a mark beside the value, not a kind of its delivery nor a stub in its place; and a
value with several writers is computed in one place, each source keeping its part. A field has the exact type of what it
holds.

*Why:* every stored copy can go stale, and every parallel map has to be kept in step.

*Example:* `84ed966cc1` — the dispatcher takes the operation from the request index it is already kept by
(`getOperation(requestIndex)`); a first version kept `currentOperation` and `currentPrompt` beside it. `acb7280478` —
the form's waiting and a cell's loading are kept apart and combined by one `isLoading`. `280f2cc656` — three parallel
lists (properties, column keys, directions) became one list of `PropertyOrder`. `4a435832ba` — the server says that it
holds a property's values back by a mark on the property, and the client keeps the values it already has; a first
version sent nulls in their place as a kind of values of their own.

### S3. The empty case is the general case

No separate branch for an empty group, the top level or a missing part: the general code handles it, with an empty
state or a `NONE` object where the common contract needs one (a panel group's orders are `GUserOrdersController.NONE`);
a part a kind does not have at all is left out (C3). A distinguished member stays in the common collection. What every
instance has is created with it — in a field initializer, the constructor, `render` —, not behind `if (x == null)` on
first use; laziness is for what most instances never need and would cost to create.

*Why:* a branch for the empty case and a lazy or null-guarded set-up are each a second path for every reader, and the
set-up is a race where threads share it.

*Example:* `82abf20579` — an action's aspect lists are made in their field initializers, and adding to them takes no
lock of the action; a first version made them behind `if (beforeAspects == null)` under `@NFLazy`.

### S4. One representation per layer

A composite value is kept as a structure — an array, a record —, not glued into a string to be split again; where it has
to be one string (a key compared by value), its parts are joined by a separator they escape, so that a plain split reads
it back. Such a key is opaque outside the platform (an API's or a page tool's caller, a script, a view), passed back as
received, never composed or split: where a row is given, its parts come beside the key as a structure, by name (a
pointer to a row may be the key alone), and a page tool's call names the row by either. A format — a key, a separator, a
file name — is written by one helper and read by its pair on the same class and the same side of the boundary (a message
of the protocol aside: its counterpart reads it), both deciding by the declared type, not the class of the value at hand
(unless the format carries that as a tag); a value is read by the reader of the format it was written in, not turned
into text (`String(value)`) for another format's parser. Each layer names and passes things one way, recoded where the
representation changes (the server's boundary, an HTTP request); the carrier of a boundary keeps its value types rather
than taking a new kind of value.

*Why:* a glued value depends on what characters its parts hold, and two representations in one layer get mixed.

*Example:* `3913787b4a` — the client named a property the platform draws by its design identifier
(`PROPERTY(note(o))`), beside the integration names (`o.note`) of the rest; it now names every property by its
integration name. `d026b2059c` — a composite row key is cut by `|` alone, each part escaping it; before, the reader took
each part's length or type to find where it ends. `0eb1ae4997`, `d37044934e` — a row gives its objects' values by their
names (`objectValues`) beside its key, and a WebMCP call can name a row by them. `3596f77f5c`, `f9aab2d4a9` — each
non-null value of a composite key is written and read by its object's type (`GType.formatKeyValue` / `parseKeyValue`);
before, the writer chose its shape by the value's class.

### S5. One form of a value

Where several forms of a value mean the same thing for its type — `10.0` and `10.00` of a `NUMERIC[10,2]`, a file's
extension in upper or lower case —, one of them is chosen, and values are brought to it at the few points they all pass
where they enter or are made: the type's reader, a constructor, the parser of a request. Inside, the code relies on it:
plain `equals`, a hash key, a `switch`. A comparison inside that makes up for a difference of form (`equalsIgnoreCase`,
`trim`, `stripTrailingZeros`) is a sign of an entry that let the other form through: that entry is fixed (P3), not the
comparison, unless it is there for values stored before, of which the change says what becomes. A difference that means
something, to the type or to its users, is no difference of form and is kept.

*Why:* the entries are few, the comparisons many and growing; where one of them forgets the allowance, a value that is
there is not found, and no error tells of it.

*Example:* `b1dbae1c18` — a file takes its extension in lower case where it is made; a first version changed each of the
seven places that compare it. `NumericClass.read` gives a number the scale of its class, so the `10.0` of a client equals
the `10.00` of the database; `NUMERIC` without a precision keeps the scale it came with, which means something there: in
SQL `10.00 / 4` gives `2.5`, `10 / 4` gives `2`.

## Special cases

### X1. No magic

Every line that handles one case — a flag, an override, a check of one type, name or position (`get(0)`), an extra
call, a bare `true` argument — shows why it is there. If its need cannot be shown, it goes; a rare case may be given up
(X4). A relaxation of a check (reading a structure that is already final, skipping a validation) is asked for by the
call that needs it, and only there: not set in a helper every caller shares, nor decided by something that only goes
along with the need (the kind of module that reads). A needed one reads as what it is: a compound condition becomes a
method named for the capability it asks (`supportsIn`), and a workaround stays in a method of its own rather than
inlined into general code.

*Why:* a reader cannot tell an unexplained special case from a bug, and it blocks every simplification around it.

*Example:* `d8de132abb` — the `INTERNAL CLIENT WAIT` appended to `ON INIT` stays in its own
`FormEntity.checkInternalClientAction`, which the general `getGroupEventActionsList` calls, rather than inlined into it.
`d89715cb24` — only a reference to another form's part (`ACTIVATE TAB f.c`, `SEEK f.g`) reads a final form as it is,
FORM and DESIGN reading their own strictly; a first version set the flag in helpers they share, then by the reading
module's kind.

### X2. No code for what cannot happen

Unless it is asked for, no handling of a case nothing produces today (a value no caller passes, a feature the language
does not have), of a misuse an internal contract forbids (one a developer's code or an outside call can make is refused:
X3), or of a failure an outer layer already handles; no new capability for a deprecated path. No compatibility shim for
a change that has not been released; code the change leaves unreached is deleted, not kept or renamed to `_x`. Trust
internal contracts; validate at the system's boundaries (user input, external APIs). What cannot happen gets at most an
assertion, not a branch or a kind that does nothing. An assertion (`assert`, or `ServerLoggers.assertLog`, which logs
without `-ea` too) is a development signal: it is never caught or bypassed to keep going, its cause is fixed. Error
handling and recovery stay the simplest that is correct. What C3 asks of a sibling or a pair is no such code, nor is
the reader of a format a change writes (S4): it comes in the writer's commit, even before anything calls it.

*Why:* code for impossible cases is untested, hides real errors and blurs the contract.

*Example:* `9b91a9a370` — a batch a closed form refuses before any call is made answers with that refusal; a first
version also collected each call's Promise to report one that rejects on its own, which no call a batch carries does.

### X3. Refuse rather than half-support or ignore

A call, option or combination a mechanism does not carry is not held, queued or half-handled to make it partly work. It
fails with an error that names it, where it is used — at parse or build time when it is known then —, unless the
operator's contract defines a fallback (a `SHOW ... IN` a container cannot take opens without `IN`) or a no-op for that
case (a form operator naming an element of another form). An ambiguous name fails rather than resolving to whichever
is found first, once the precedence the platform defines (the namespaces a module's `PRIORITY` names, the modules'
order) has been applied. Where support is cheap, support it; otherwise a refusal is the first step, and support comes
later in a change of its own.

What the language allows is refused only where it is wrong whatever its author meant: it has no meaning at all (a
comparison with the `NULL` literal, which never holds), it can have no effect (a sort of the rows by a value that is the
same for all of them), or it fails or gives a wrong result in every case. Then it is refused, not skipped without a word
and not left to a warning in the log: whoever wrote it meant something else. What has a clear meaning and is lost by the
platform is not such code: that is a defect to fix, not a reason to refuse it. Code that somebody can want is not
refused, however unusual it is and however often it is written by mistake: a likely mistake is met by the documentation,
or by a message where the code fails. The sibling operators come before this: what they refuse in the same place is
refused, though it has a meaning (P1) — a new parameter in the `WHERE` of `INPUT`, as in the one of `CHANGE` and `DELETE`.

*Why:* a refusal keeps the contract narrow and the code simple; a half-support is a behaviour nobody specified. A refusal
of code with a meaning takes that meaning away from those who want it, and makes a rule of the language depend on a guess.

*Example:* `6f705ff3f2` — a React view drawing the rows of a group in a pivot, map or calendar view silently got
none; the form is now refused as it is built, the message naming the group, the container and the ways out.
`a3c425faa5`, `2943b35ab3` — a call a batch cannot carry is refused, not held to be sent after the batch.

### X4. The smallest solution; a minor feature yields to the structure

A bulky mechanism is a sign to look for a smaller design: where a design can be made significantly simpler at a small
cost, the simpler one is taken — often one rule for every case, where each combination had a handling of its own — and
the commit message names the cost; and nothing is optimized that is not shown to need it — no fast path, cache or
special handling for a rare path. What follows a failed request is such a rare path: by default the smaller solution is
taken there, with its tradeoff — the client may show what the server does not have until the next answer. An optimization shows its gain as V2 measures a cost — its own commit against the
commit before, in its message —, with a profile of where the time goes; a cost the profile puts in one place is fixed
there, not by a mechanism around it (laziness, a cache) where the local fix gives as much. Where the platform can
neither tell a correct use from a wrong one cheaply nor refuse the wrong one (X3), it does one uniform thing and the
documentation states the contract; it does not prove some of the cases in code. When a simpler structure is blocked by a
minor feature — a corner of another feature, a cosmetic case, one combination of options, not a capability of its own —,
the feature is dropped or narrowed: the commit message says so, and so does the documentation where developers would
meet the change. Such a feature gets no new branch of a core hierarchy (`Property`, `ClientAction`), no new attribute of
the model and no change of a global contract: it goes through what exists (a subclass in an existing pattern, as
`CanEvaluateProperty extends CurrentEnvironmentProperty`, is such a use). Behaviour users rely on is not minor.

*Why:* the structure is carried for years, and an optimization nobody needs is code with no gain; a corner feature can
come back on a clean structure later.

*Example:* `cc0bee4799` — a second terminal action, `ControllerResultsClientAction` (with its GWT twin, a method on
every dispatcher and a converter), went: the existing `ControllerResultClientAction` carries several values as arrays
with their `names`. `6e0ec50b88` — the arguments before `WITHIN ORDER` are grouped as the keys are, and the
documentation asks for one value per group; a first version proved it per argument with expression translators.
`307849d385` — a quadratic removal of row renderers from one panel, which a profile showed, is fixed by a panel per
property, not by lazy renderers. `4c96435c45` — a column's new caption replaces the old one everywhere in the pivot's
layout, in a data value equal to it too; a first version had rules of their own for the filters and the sorting.

### X5. The main case keeps its shape: a rare case is added to it

A call, an entry of the React projection or a documented contract has the shape its main case needs, the case most
callers have. What few callers have is added to it: a last optional argument, one more field, or a separate form of the
call. The main case keeps its arguments, their order and how they are told apart; its documentation keeps its main
sentences, the rare case getting sentences of its own after them. Sibling calls each keep their own main shape, even
where the rare part then sits in different places (C3 holds for the main case). Inside, the two cases take one path, the
main one with the added part empty (S3).

*Why:* everybody reads and writes the main case; a rare one put in its middle makes each of them think of it.

*Example:* `ade2604c74`, `78a9813f24`, `92c11c7ec1` — the support of properties grouped in `COLUMNS`, the rare case, had
changed the calls for the others too, and the main sentences of the documentation: `exec` told its options from a row by
their type, `getValues` took the row as an argument. A property with no columns is called as before again; one with
columns names its column after the row, or as the last field of the options. `b0341505d1` — `changeProperty` takes a
property by its name, and one with columns as `{property, column}`.

## Classes and names

### C1. Abstract bases for families of kinds; what siblings share lives once

In a family of kinds, no concrete class extends another concrete class: the base is abstract, and every kind, the plain
one too, is a class of its own. Kinds of one family split on one axis, and two splits of one family do not overlap.
What sibling kinds hold or do in parallel — fields of the same role, the same construction steps, getters that only
return a kind's field — lives once in the base, typed by a type parameter where each kind narrows it; a kind repeats no
field of its base. Two classes with different bases that need the same operations share one implementation (over a port:
C2), not mirrored copies. Deduplicate logic, not characters: lines that only look alike stay where merging them would
cost a new abstraction; a rule applied at several sites (how a cell's key is made) is logic however short and is written
once where the code can be shared (G1; twins across the server and the client: C3). Kinds that share a body keep their
names at their uses — each a rule or a method of its own over it —, so that a use still says what it expects. A concrete
base that only supplies infrastructure (a remote request's base class), or whose reshaping would change what the
language means (a window class the language instantiates), stays as it is.

*Why:* a concrete base hides a kind inside itself; parallel members are duplication the next change misses.

*Example:* `90cd0a81a7` — the grid's and the tree's controllers each held a table, a view and a toolbar behind three
abstract getters of the base; the base now holds them once, as
`GPlatformTableController<P extends GGridProperty, V extends GTableView, B extends GToolbarController<?>>`. `fae6ecf5e2`
— a form's object, group object and filter group keep a grammar rule each at their uses, over one shared `formPartID`; a
first version used the shared rule in their place.

### C2. No type without a meaning of its own

No interface with one implementation that only renames a dependency (one its owner implements to narrow itself for a
callee is G2's); no class that only groups ("everything but the rows"); no wrapper per item or helper object where a
method of the owner would do (a mechanism with a lifecycle of its own is G3's); no implementation that leaves most of an
interface's methods empty (a common contract's `NONE` aside: S3). A port is the interface that has a meaning: a class
two families share — the platform's views and React's — holds no reference to either family's kind classes (value types
both use are fine), and where it, or a React class, calls or implements something of the platform's, that goes through a
port; a method the other family neither calls nor implements (the readers' `updatePlatform`) names its own family's
class itself.

*Why:* every type is a concept the reader has to learn.

*Example:* a first version gave each property reader's `updatePlatform` a nested `Platform` interface with one
implementor, which React neither calls nor implements; `4be1f02eca` names the platform's controllers there by their
kind (`GFormController`, `GPlatformPropertyController`, `GPlatformTableController`). The port
`GGridController.Toolbar` stays (`b44ee83dc4`): React's grid part calls it, and the platform's toolbar implements it.

### C3. Siblings are symmetric; opposite operations stay in pairs

Mechanisms of one family — orders and filters, the grid and the tree, every kind of React custom view, a navigator
entity and a form entity — have the same structure, parts, names and public interface for the capabilities they share,
even where one of them needs less today; an asymmetry is where the platform's own model differs (a panel has no user
filters). A hook added for one kind is added for every kind with that capability. A step that siblings name as a method
is that method in each of them that takes the step, even with a single caller, unless their base holds it (C1). Two
descriptions of one element for different readers — the form's state and a React view's projection — may differ in
shape, each difference with its reason (T2), but a fact both give has one name and one rule, and one method writes it
where they can share one. A rule
both the server and the client apply, each to its own model — two code bases that share no class for it — is a pair of
methods with the same name, one on each side; a decision that takes state only the server has, the server sends (W1).

Opposite operations — enable and disable, start and stop, add and remove, render and clear — stay in pairs: neither is
removed as unused while the other is used, and what one of them does is undone by the other, not by the side effect of
some other call. Where the whole element is dropped, nothing of it has to be undone.

*Why:* a reader understands a mechanism by its siblings; an asymmetry reads as a difference in meaning.

*Example:* `788ee5111d` — a group's rows were a kind of its node, while its sortings and filters were parts of it; the
rows became a part too (`RowsPart` beside `OrdersPart` and `FiltersPart`). `4841a5b82a` — `GReactFormData`'s check of
whether React keeps anything of a property became a method of its own with the name of its twin in the server's
`FormView`. `05d2fd727a` — `changeType`, the kind of value a change takes where it is not the property's own, was given
by the form's state alone; one method (`emitChangeFacts`) writes it for the state, a React view's entry and a cell
component. `InputActionValueList.singleInterface()` has one caller, and a first version of a fix inlined it there; it
stayed, as `InputContextAction`, `InputFilterEntity` and `InputOrderEntity` have it too. `PanelRenderer.startEditing`
disables the tooltip and `stopEditing` enables it, then gives it its content anew: a first version of a fix left the
enabling to that new call, which does it too, and removed `enableTippy` as unused.

### C4. One vocabulary, the platform's: few names, preferably short

Name things by the platform concept they serve and the level they act at (connection, navigator, form), with the words
and verbs the platform already uses (`update`, not a new `deliver`); two members that mean different things and meet in
one call chain or API do not share a name. A term of an external system (a database, a library) names that system's
things where the code speaks of them; the platform's own structures keep the platform's word, even where the system's
messages use another (`mOrderedSetExprs`, not `mDirectArguments`). A new name is for a new concept only, and a short one
is preferred: the concept's word — a noun or a verb, with a qualifier only where it tells two things apart — rather than
a phrase that tells what the code does; never a generic role word (`Memo`, `Helper`). A family's base takes the family
word and each kind adds its own (`Node` ← `GroupNode` ← `PanelGroupNode`); sibling families split on the same axis use
the same kind words; a platform class with a React counterpart is `GPlatform<X>`, the counterpart `React<X>`. A rename
is for meaning, and is made on every sibling at once (otherwise master's names stay: K3). A `GPropertyDraw` is a
`property`, never a `draw`.

Names that go together — kinds of one operation, a getter and its setter — are styled alike: what they share is said
with the same words in the same form, both with the type word or both without it, and they differ only where their
meaning does (`wrap` beside `deferWrap`, not `wrapProperty` beside `deferWrap`).

*Why:* one term per concept, as short as it can be: a second term suggests a second concept, names styled apart hide
that they go together, and a name that tells what the code does has to change whenever the code does.

*Example:* a first version's `NodeState` ← concrete `GroupNode` ← `RowsNode` came in `4ffbac064f` as `Node` ←
`PropertiesNode` ← abstract `GroupNode` ← final `PanelGroupNode` / `RowsGroupNode` (C1 and C4 at once); a first
version's `getDrawController(GPropertyDraw draw)` is `getPropertyController(GPropertyDraw property)`, as master names
it. `c98e3c2ee1` — two `setPrompt`s, the dispatcher's and an agent call's, became `setWait` and `tell`.

### C5. Override the step that varies

A kind does not override a method to call the base's version through `super` with other arguments. The step that varies
by kind is a hook the base calls — an existing one where it fits (`getSource`, `getPartitionCalc`) —, and the kind
implements it, taking from its arguments what it uses; where what differs is what a caller passes, the caller prepares
it; where what varies is a missing part, the general code takes the empty case itself (S3). An override may still add
work around a `super` call, or fall back to it, with the arguments it got — the fallback is that `super` call, not the
steps the base's method takes (`super.parseJSON(value)`, not `parseString((String) value)`: `2620f8c49c`).

*Why:* an override that changes the arguments splits one operation between two classes: the base works on what its
caller did not give it, and a reader has to follow both implementations to see what the base receives.

*Example:* a first version of `5e7d000a2c` overrode `PartitionType.createAggr` in `Custom` to call `super.createAggr`
without the window's first expression, the conditions on its rows; `Custom.getPartitionCalc` leaves that expression out
of its call itself, as `GroupType.LAST.getSource` takes only its value, and `createAggr` registers only the inputs a
calculation takes.

### H1. Comments say why

Comment only where the why is not obvious — a hidden constraint, a workaround, a subtle invariant —, never what the code
already says. A comment on a step every kind goes through states the rule that holds for all of them; the kind that
needs it today is at most its example.

## Server

### V1. Concurrency by the collections' own operations

- A check-then-act on one entry of a shared collection is the concurrent collection's own atomic operation — the result
  of `add` on `ConcurrentHashMap.newKeySet()`, `putIfAbsent`, `computeIfAbsent` —, and a list walked while it changes is
  a `CopyOnWriteArrayList`, not `synchronized` around a plain collection. An entry added for the time of one operation
  is removed in a `finally` that covers everything after the add. A lock stays where the invariant spans several entries
  or an object's construction.
- A cache dropped while other threads read it is dropped by installing a new holder, and a reader fills the holder it
  captured — no drop counters, CAS or lock.

*Why:* a collection's own operation is atomic with less code and no monitor to contend for.

*Example:* `25532d032f` — the scheduler's `HashSet` with `contains` then `add` became `ConcurrentHashMap.newKeySet()`
with `!executingTasks.add(task)` as the check. `fbfd70cf5b` — a group's caches, nulled on a drop while start tasks read
them, became a holder a drop replaces (`actionOrPropertiesCaches = new ActionOrPropertiesCaches()`).

### V2. Hot and parallel paths keep master's cost

Work added to a hot path — every request, query or property read: a lock, a rights check per call, a cache dropped —
is measured against the commit before, or shown to fall only on callers that can afford it; it runs only where it is
needed, in a method of its own. Where derived data is kept (S2) and read far more often than it changes, the change does
the work: it marks or drops what was derived, and a read takes what is current and builds again only what is missing or
stale. A lock added on a path the server's start runs in parallel comes with a measurement of the start against the
commit before. A default keeps what an installation with default settings does: a behaviour that could slow it or worsen
its plans is off by default, or acts only where the installation set what it builds on; otherwise `MIGRATION.md` names
it. In a released line there is no otherwise: such a behaviour is backported with every setting it adds off, its code
taking the same path as before with the defaults.

*Why:* a regression on a hot path shows only on production volumes, and the start is parallel on purpose: a lock can
serialize it with every test still passing.

*Example:* `d279c85729` — the fix's extra write is paid only by `LAZY NOWAIT` properties, behind
`Property.isLazyNoWait()`; the properties every connection writes became `LAZY WAIT`, keeping master's cost.
`50d5508bf4` — skipping the ANALYZE of a temporary table while its row count stays in a band can leave the planner with
another fill's distribution, so `analyzeTempTablesOnStatChange` is off by default. `25a9f0169a` — the put-off VACUUM and
ANALYZE came to the 6.x line with every new setting off. `2ebc4d511a` — an event writes a new version of a user's
context as the user's roles, name or limits change; a call that takes a pooled API session compares that one version to
know whether the session's context still holds.

### V3. One power, one check

Operations that give the same power — evaluating code, executing an arbitrary action, a customization's code — go
through one permission check, enforced at the operation; none of them gets a check of its own, and a UI that offers
the operation asks the same check. A restriction is a property of the environment the code runs in (a session
modifier), switched on where it is needed, not of each operator.

*Why:* two checks for one power drift apart, and the weaker one is the real one.

*Example:* `92958240b2` — at `enableAPI=0` the API opens to a user by the right to run code in the interpreter, the
same power its calls give; opening the interpreter's form alone no longer does.

## Web client (GWT)

### W1. The form controller's patterns

A guard against the server's older report of what the client has changed is a `pendingChange<X>Requests` map and a
`modifyFormChangesWithChange<X>Asyncs` call, beside the current objects' ones. A part of the server's changes is routed
by the form, once, to the controller that owns it — a registry by owner —, not read by another controller on its behalf
(another reader may read the same state for its own update). State the server changes reaches the client in
`FormChanges`, as an activated tab does. What the server decides about the client's data — which values it reads, which
it holds back — reaches the client as a mark in what it sends, not recomputed by the client from a copy of the server's
rule; what the client's logic says of an element (shown, current, held back) is read from the form's model, not from the
DOM or how a widget looks.

*Why:* the form controller reads as one style, and one route per part keeps the flow visible.

*Example:* `ab3fd52b35` — the orders' guard is `pendingChangeOrdersRequests` with
`modifyFormChangesWithChangeOrdersAsyncs`, beside the current objects' ones; a first version had a generic
`GSentLists` class. `d66136d621` — the grid read its group's update state for its toolbar; the form now routes each
group's update state from the changes straight to the group's toolbar. `fb992c50e4` — the form's state scripts and
agents read is taken from the controllers that own each part, not from the page.

### W2. The desktop client and the grid's user preferences follow, never lead

The web client's design is decided by its own model: the desktop client follows it — it gets the same fixes — or stays
as it is, but never drives a name, a symmetry or a structure. The grid's saved user preferences do not shape a design
either: a simplification that is significant may leave a bug of theirs (an exception to X4: behaviour users rely on is
not minor), named in the commit message.

*Why:* both are secondary to the web client, and code spent on their edge cases is not spent on it.

## React views

### R1. One owner, React or the platform

What a React view draws is the view's: the platform sends no command into it (layout, focus, visibility) and sets no
class of the standard layout on what the view places. What the platform draws gets data in the projection — labels,
`hidden`, what React needs to place it —, but no controller member that changes or runs it.

*Why:* two initiators of one change blur who owns the element.

*Example:* `6cb339b3b6` — `ACTIVATE PROPERTY` of a property a React view draws was routed into the view, which dropped
it; the server now refuses it, as it refuses `ACTIVATE TAB` and `COLLAPSE` there.

### R2. React mirrors the platform

A React counterpart of a platform view follows the platform's mechanics for the capabilities it supports (what it does
not support is refused, X3): it gets the data the server sends for its container, and keeps its state where the
platform keeps it, with the same defaults and the same pending path. Behaviour does not depend on who draws the
component. The platform's built-in behaviour stays as on master wherever React does not replace it: a form with no
custom view behaves as before the change.

What else a view is told is a fact the platform's own view of the component uses, or a call of the view depends on, and
which the view cannot get from its public contract — the value, another field, its own state, the options the form
gives it: whatever depends on the data or the session, and whatever the platform resolves and no author writes (a
class's default width and alignment, the user's formats and settings, the design resolved over modules). A plain fact
of the form's own design (`QUICKFILTER`) is told only where a component that knows no form needs it to mirror the
platform. A fact is one field — no second encoding of it (a selection's `value`, read from its options, is the one
kept: the contract every view reads a value by) —, an optional one absent at its default, and goes only to a reader
that can act on it: a column the platform draws has no member, so its entry gets no facts of a change. Not told: what
the view decides itself (its focus, a search over its rows) and the look its CSS owns; what is costly or rarely needed
is asked by a call (`format`, `getValues`), not sent.

*Why:* a React view replaces a platform view transparently; a difference is a second behaviour to document and test.
A field nobody needs, or one the view has already, is a second contract to keep.

*Example:* `090e625cac` — React's grid selects rows and columns by the platform table's rules (`GGridSelection`,
taken out of the table by `6de19adf57`), keeps the state where the table keeps it and goes the form's pending path; a
first version wrote the selected rows its own way. `ea4a4fd85b` — an entry says what it is (`kind`) and drops what no
reader acts on: an action's value and type, `askConfirm: false`, the change facts of a column the platform draws.

### R3. The projection's contract

A view's members reach the form only through `Verbs`: its operations and reads of its state, in one style — no getter
that hands out a controller, no technical plumbing (how a request is sent; the views' bindings, which are in `Bindings`)
—, and a part of the platform's through that part's port (C2). A view's controller mirrors its data: a member where its
data is, no verb without the data it changes; `controller.form` takes names as strings. A `Promise`, or another value
only JavaScript has, is for JavaScript's callers (React members, custom views, the page's tools) and is made at their
edge — the form's `requestPromise(call -> …)` wraps an operation that takes a callback —; the platform's operations
themselves neither take nor return one.

*Why:* the projection is what a view sees of the form; anything else on it leaks the platform's internals.

*Example:* a first version's `Verbs` had `getGridController`, `getTreeController` and `getUserFiltersController` for
`controller.form`'s methods; the projection keeps what its own factories make (`gridRows`, `treeRows`,
`tableFilters`) and reads that.

### R4. A container is the union of its parts

A container's projection and controller are the union of those of the parts it holds, each part projected once, by
the container that owns it (one group can show in several containers through different parts). Nothing crosses a
container: a view does not call another view's members — what spans containers goes through `controller.form`.

*Why:* a view then depends only on what it places, and moving a component moves its projection with it.

## Tests

### T1. Tests use the existing API

A test reaches the code through the platform's existing API and its test harness: no method in production code that
only one test calls, no production code reshaped or a type widened for a test. What the harness as a whole needs (a
server setting the test runner starts with) may live in production; the effort goes into the harness. A test makes the
case it checks happen by itself, not through an incidental detail of its fixture (the order a list is sorted in), so
that it fails only where the platform is wrong. (Every bug fix comes with a test of that bug: see Tests in `AGENTS.md`.)

*Why:* production code carries only what it needs, and a test-only path is not the path the platform takes.

*Example:* `64cb23cc16` — instead of a `FormChanges.carries(property)` only its test called (a first version), the
test's action in the tests module asks the form instance what a group's export reads, through an existing method.

### T2. A mirror has a parity test

A structure that has to stay in step with another it cannot share all its code with (the form's state beside a React
view's projection) has a test that compares the two on a form with every part; the test lists the differences with their
reasons, and any other difference, on either side, fails it.

*Why:* two structures kept in step by hand drift apart at the first part added to one of them, and nothing else notices.

*Example:* `4aa4131753`, `d8722887c0` — the form's state is checked against what a React view is given of a group, value
by value, so far from the view's fields only, its exceptions listed with their reasons.

## Commits

### K1. One concern per commit, refactorings first

A change starts with the refactorings it needs (code moved, extracted, renamed or generalized for what follows), in
commits of their own that change no behaviour; the functionality comes only after them. This holds for every hunk of a
functional commit, whether or not a refactoring commit precedes it already: one that would be as right with the old
behaviour goes into a commit before. Only what means nothing without the functionality stays with it, such as a
parameter or a method that nothing would use yet; where a refactoring cannot be made a step of its own, the commit
message says why.

A pre-existing bug met on the way is a commit of its own; so is platform support a feature needs. Fixes of one shape at
several places are one commit. A doubtful or heavy piece goes on top, alone, so that it can be taken or dropped on its
own.

*Why:* a reviewer reads a series commit by commit, to see how the design is built; in a diff that also moves or renames
code, a change of behaviour is easy to miss.

*Example:* `319a6f6b3d` (the conversion of an OAuth login moved from a filter into the handler of a successful login, no
change of behaviour) comes before `01f83ca300`, which isolates the logins per application server. `90c44c6460` —
profiling each request of a batch by its kind, and logging the batch with each request's arguments, is a commit of its
own after `a3c425faa5`, which made the batch.

### K2. Each commit shows the final form of what it adds

In a series still local, a later correction to what a commit adds is folded into that commit, and a commit with no
meaning of its own (a fixup, a rename of what it just added) is squashed into the commit it serves.

*Why:* a reader of the series should not read what a later commit undoes.

### K3. Minimal diff

Don't touch what the change does not need: master's mechanism, names and shape stay. Within what the change touches,
deduplication and code put where it belongs win over a smaller diff; a cleanup elsewhere is a change of its own. A
change that reworks a recent fix of the same problem replaces that fix's code and leaves a minimal combined diff against
the code before that fix: no step added beside it, no handling left that it supersedes. Existing code whose rule the
change copies counts as touched: the two are merged there, in the platform's views too (R2 is about the platform's
behaviour, and keeps no copy apart).

A refactoring keeps the order of lines: a line is moved only where there is a need, grouping by meaning included, so
that the diff stays small.

*Why:* every changed line has to be reviewed and can break something; a duplicate kept to save lines costs more later.

*Example:* `6e0ec50b88` — the grouping of `WITHIN ORDER` arguments replaced the earlier fix's check, removing more lines
than it adds over it.

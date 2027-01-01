# Migration notes

## 7.0

### The extension of a `FILE` or `NAMEDFILE` is in lower case

A file kept its extension as it was written, while the platform looks for it in lower case, so
`IMPORT` without a format read nothing from `DATA.CSV`, and `WRITE ... APPEND` refused it. Now the
extension is converted to lower case when a file is created: uploaded, read, received, or made by
`file(...)` or `namedFile(...)`. The name of a `NAMEDFILE` stays as it is written.

What an upgrading application can notice: `extension(f)` gives `jpg` for a file uploaded as
`IMG_1.JPG`, so a comparison with `'JPG'` no longer holds, while one with `'jpg'` now does; and the
file is given back - downloaded, written into a directory, sent by mail - with the extension `jpg`:
a `NAMEDFILE` as `IMG_1.jpg`. Where another system needs the extension in upper case, write the file
under an exact name: `WRITE RAWFILE(f) TO 'IMG_1.JPG'`. A file saved before the upgrade keeps its
extension as it was written.

### A filter that uses no object of the form is now reported at startup

`FILTERS` of a form, and of `SHOW`, `DIALOG`, `EXPORT`, `PRINT`, `JSON` and `JSONTEXT` of a form, used to
take a condition that uses no object of the form: one without parameters, `FILTERS allowed()`, or one only
on the parameters of the action. Such a condition has no object group to filter, and in 6.x it was skipped
without a word. Now it is rejected when the logic loads: `a filter that uses no object of the form has no object
group to filter`.

What an upgrading application can notice: logic that used to start can now be rejected at startup. The
filter had no effect in 6.x, so removing it keeps what the form gave there. To filter an object group by the condition,
add an object of the group, `FILTERS allowed() AND o IS Order`; not to open or export the form at all,
write `IF allowed() THEN` before the operator. The rows, or the whole form, are then hidden where the
condition is not met. A parameter of the action hides the object of the form with the same name: in
`EXPORT invoice OBJECTS i = i FILTERS posted(i)` the filter uses the parameter, so rename the parameter,
and an export where the filter is not met has no data, or write `IF posted(i) THEN`, and there is no export. A new parameter in `FILTERS` of an operator, `FILTERS active(Item x)`, is
rejected too: it has no value, and could be taken for the object of the form. There is no setting to switch the check off.

### A `WHERE` of `INPUT` that chooses nothing is now reported at startup

`WHERE` of `INPUT` chooses among what is offered: the objects of a custom class, or the values of
the expression in `LIST` for a built-in one. A condition that is the same for all of them was
accepted and did not do that: `INPUT o = Order LIST number(o) WHERE allowed()` offered all the
orders. So was a `WHERE` of a built-in class with no expression in `LIST`: `INPUT s = STRING WHERE
allowed()`, or one with an action in `LIST`. With an expression in `LIST` of a built-in class,
`INPUT s = STRING LIST name(Customer c) WHERE allowed()`, the list was empty whether the condition
was met or not. Now each is rejected when the logic loads: `WHERE is no condition on 'o', the object
being chosen`, `WHERE is no condition on a parameter of the expression in LIST` or `WHERE chooses
among the values of the expression in LIST, and this INPUT has no such expression`. A new parameter in
`WHERE` of a built-in class, `LIST name(Customer c) WHERE phone(c, INTEGER i)`, which left the list
empty, is rejected too, as it is in `WHERE` of `CHANGE` and `DELETE`: `parameter 'i' is not declared
earlier, and a new parameter cannot be introduced here`.

What an upgrading application can notice: logic that used to start can now be rejected at startup.
Removing the condition keeps what an input of an object, or one without an expression in `LIST`,
gave. To offer nothing unless the condition is met, add the object, `WHERE allowed() AND o IS
Order`, or write the condition in the list of a built-in class, `LIST name(Customer c) IF
allowed()`; not to ask for the value at all, write `IF allowed() THEN` before `INPUT`. Instead of a
new parameter, write its value, `WHERE phone(c, 1)`, or an aggregate over it, `WHERE (GROUP MAX
phone(c, INTEGER i))`. There is no setting to switch the check off.

### A filter only on passed objects is applied by `EXPORT`, `JSON` and `PRINT ... MESSAGE`

`EXPORT`, the `JSON` and `JSONTEXT` operators and `PRINT ... MESSAGE` skipped a filter only on objects
passed to the form, if all the objects of their groups are passed
([#2085](https://github.com/lsfusion/platform/issues/2085)). So
`EXPORT invoice OBJECTS i = invoice() FILTERS posted(i)` exported an invoice that is not posted. It
made no difference whether the filter was the form's own or given in the operator. `EXPORT FROM` and
`JSON FROM` skipped their `WHERE` if they introduce no parameters of their own:
`EXPORT JSON FROM name = name(o) WHERE active(o)` in a loop over `o`.

Now all of them are applied, as the [documentation](docs/paradigm/en/Static_view.md#empty)
describes. When such a condition is not met, there is no data at all: neither the properties without
parameters and the properties of the passed objects nor the object groups of the form.

What an upgrading application can notice: an export or a request to an external system that had data
comes out empty, with no error. `EXPORT` to JSON gives the document it gives when nothing is found
(`{"lines":[]}`), the `JSON` operator gives `NULL`, a file of a flat format has no rows,
`PRINT ... MESSAGE` shows neither values nor rows. It happens only where such a condition is not met; a condition that is never met, one on a property nobody sets,
say, had no effect before and could stay unnoticed. The fix is to correct the condition or to remove it.

A `MATERIALIZED` property whose value the `JSON` operator builds from such a form keeps the values
stored before the upgrade until it is
[recalculated](docs/paradigm/en/Materializations.md#recalculate). There is no setting to go back.

### `SHOWIF` and `EXTNULL` of a form's properties are applied to JSON and XML

In 6.x a hidden property was exported like any other: neither `EXPORT` to JSON and XML nor the `JSON`
and `JSONTEXT` operators looked at `SHOWIF`. `EXTNULL` was applied by `EXPORT` only. Now a property
with `SHOWIF` is written if the condition is met, even when the value of the property is `NULL`, and
for the export `EXTNULL` is the same as `SHOWIF TRUE`, in the operators too
([#1514](https://github.com/lsfusion/platform/issues/1514)).

What an upgrading application can notice:

- A property that its `SHOWIF` hides is no longer in the document, with `EXTNULL` too. A form that a
  user opens and that is exported too is the likely case: to export everything, give the export a form
  without the condition.
- A property that is `NULL` is written, as `null` or as an empty tag or attribute, where there was none:
  one whose `SHOWIF` is met and, in the JSON of the operators, one with `EXTNULL`. To leave it out,
  add the value to the condition: `SHOWIF shown() AND price(i)`. In a form that users open this hides
  the empty field from them too, so give the export a form of its own.
- With a `NULL` written so, the value of the operators is not `NULL` when all the values of the form
  are, and an object group gives a record for an object with no values as well. If the objects of a group
  are of a built-in class and neither a filter nor the condition bounds them, there is no end to such
  records, and the query fails with "Set operation is incorrect", as `EXPORT` of such a form always
  did. Add the filter: `FILTERS name(i)`.

A `MATERIALIZED` property built so keeps the values stored before the upgrade until it is
[recalculated](docs/paradigm/en/Materializations.md#recalculate). There is no setting to go back.

### A report prints a property without `SHOWIF`, whatever its template declares

A JRXML template can declare the visibility field of a property, `note.showif`, though the form has no
`SHOWIF` for it: for example, a template saved from the automatic design before the `SHOWIF` was
removed. The text field `$F{note}` was never printed then. Now it is. If it is not wanted, remove it
from the template.

### `SHOWIF` hides the images, the dates and the computed texts of a report too

In a report, a `SHOWIF` that is not met hid a text field only if its value was the property itself. An
image, a date and a time were printed, and in a JRXML template so was a text computed from the
property, such as `"Note: " + $F{note}`.

Now a text field or an image is [removed](docs/paradigm/en/Report_design.md#showif), with its place on
the page, if its expression refers to values of hidden properties and to nothing else.

A template of the application's own hides a property only if it declares its visibility field,
`note.showif`, as those saved from the automatic design do. What is removed there can take a wide place,
as a title over the whole page does: the elements above and below it are then cut too, up to an empty
report, and the report fails if a `frame` gets too narrow for what is in it. Give the removed element an
[`lsfusion.row`](docs/language/en/JRXML_report_templates.md#showif) of its own, and nothing else is cut,
or keep it by referring to the visibility field in its expression too.

The [working parameter](docs/paradigm/en/Working_parameters.md) `useShowIfInReports` turns the hiding
off in all the reports.

### The `JSON` operator keeps the keys with `null` inside a value of the `JSON` class

Where the `JSON` and `JSONTEXT` operators embed a value of the `JSON` or `JSONTEXT` class in an object,
they left out the keys with `null` inside it: `{"x":{}}` for the value `{"a":null}`. Now the value is
embedded as it is, `{"x":{"a":null}}`, as `EXPORT` to JSON writes it, and a value that is `null` itself
is written too: `{"x":null}` ([#2089](https://github.com/lsfusion/platform/issues/2089)).

What an upgrading application can notice:

- The receiver of the document gets a key with `null` where there was no key. To leave it out, take it
  out where the value is built or read.
- The text of `JSONTEXT` can differ, with the same meaning: there is a space after the comma between the
  elements of an array, and the spaces inside a value of the `JSON` or `JSONTEXT` class stay. An object
  depends on the version of PostgreSQL: `{"a" : 5, "b" : 6}` since 16, `{"a":5,"b":6}` before, where some
  characters of a name are written by their codes too, `\u20ac` for `€`.

A `MATERIALIZED` property built so keeps the values stored before the upgrade until it is
[recalculated](docs/paradigm/en/Materializations.md#recalculate). There is no setting to go back.

### A value that the `JSON` operator gives without an object is JSON

A record whose only property is named `value` is written to JSON as the value itself: `5` and
`[5,6]`, not `{"value":5}` and `[{"value":5},{"value":6}]`. A single expression with no name of its
own gets this one: `JSON FROM price(o) * 2`. The `JSON` and `JSONTEXT` operators gave such a value in
the class of the property and not as JSON. Now they give it as JSON, the way they write it in an object
([#2089](https://github.com/lsfusion/platform/issues/2089)).

What an upgrading application can notice:

- One value read as text, or written by `EXPORT` to a format other than JSON, has the form JSON gives
  it: `TEXT(JSON FROM value = name())` is `"Ann"` in quotes, where it was `Ann`, a moment is
  `"2026-12-25T10:20:30"`, a logical `true` and not `1`. To get the value itself, read its property
  and not JSON of it.
- An array of logicals is `[true,true]`, where it was `[1,1]`; an array of files holds their contents
  in Base64, where it was the text in which the database shows bytes.
- One value written to a property of the `JSON` or `JSONTEXT` class or returned by an action is no
  longer `NULL`, and an array of them written to a `JSONTEXT` one no longer fails.

A `MATERIALIZED` property built so keeps the values stored before the upgrade until it is
[recalculated](docs/paradigm/en/Materializations.md#recalculate). There is no setting to go back.

### The `JSON` operator writes a `FORMULA` property by its class

The SQL of a `FORMULA` can give another type than the class of the property. The `JSON` and `JSONTEXT`
operators wrote such a value by the type of the SQL. Now they cast it to the class first, if this is a
class of strings, dates and times, or `LONG`, as `EXPORT` reads it
([#2089](https://github.com/lsfusion/platform/issues/2089)).

What an upgrading application can notice:

- `toDateTimeFormat(...)` is written with no time zone: `"2026-12-25T10:20:00"`, where it was
  `"2026-12-25T10:20:00+00:00"`. A number that the SQL gives in a property of the `STRING` class is a
  string, `"5"` and not `5`, and a string longer than its class is cut.
- JSON that the SQL gives in a property of a string class, as `arrayElement` of the `Utils` module does,
  is written as a string with its text and is not embedded. To embed it, declare the class of the
  property as `JSON`.
- A property of a number class whose whole SQL is `NULL` or a literal in quotes, `'5'`, fails with
  "could not determine polymorphic type". Give the literal its type: `NULL::integer`.

### `EXPORT` to JSON embeds a single value of the `JSON` class

A value of the `JSON` or `JSONTEXT` class that is one string, number, logical or `null` is written by
`EXPORT` to JSON as it is: `{"name":"Ann","count":5}`, where it was
`{"name":"\"Ann\"","count":"5"}`. An object or an array of the `JSONTEXT` class whose text takes
several lines was a string too and is embedded now ([#2089](https://github.com/lsfusion/platform/issues/2089)).

`IMPORT` takes a string of a document for the text of JSON, so it does not read every such value back
into a property of these classes. The name of this example is not JSON, and the import fails with
"invalid input syntax for type json". A string that is JSON itself is read, with no error, as that
JSON: `"12"` as the number 12. A `null` is read as `NULL`. To write the text of the value as before,
which `IMPORT` does read back, add the
[`:escapeInnerJSON`](docs/paradigm/en/Structured_view.md#extid) postfix to the name of the column.

### A property or an action a `SHOWIF` hides takes no calls of a client

While a `SHOWIF` hides a property or an action of a form - its own one or one of a container it is
in - the server refuses a client's call of it: a change, a run, a paste, a lookup of its values or
of its input's options, statistics, a grouping, a copy. A property in `COLUMNS` is taken by column,
a `SHOWIF` over the rows of a table by the current row, as in the display. What counts is what the
form has shown its client last: a call sent together with the change that shows the property is refused.

What an upgrading application can notice:

- A custom view, or another script of the page, that calls such a property by its name gets an error
  saying the form does not show the property now. To keep a property out of the page and still call it,
  give it no `SHOWIF` and remove it in the design, `REMOVE PROPERTY(name)`; a column of a table is not
  removed so, draw it in the `PANEL` first.
- The form's own buttons have such conditions too, by the way the form is opened. One shown `EMBEDDED`
  or `POPUP`, for example, hides `formOk`, `formApply`, `formCancel`, `formClose` and `formRefresh`. A
  script calls one there through an action of the application that runs it.
- The filter panel suggests no values of a column a `SHOWIF` hides. A paste skips such columns.
- A sorting, a filter or a pivot column a client sends is left out while a `SHOWIF` hides its column, a
  filter set in the property's `FILTER` too.

### Default users and self-registration on an existing database

A database created by an earlier platform version keeps its users and roles as they are:

- Set a password for `admin` via `Account > Change password`, or in the `Password` field of the
  user's card opened from `Users` (`Administration > System > Security > Users`) - see
  [`logics.initialAdminPassword`](docs/paradigm/en/Launch_parameters.md).
- Check that `anonymous` is locked (`Locked` on the `Users` form), unless logging in as it is
  wanted - see [`Authentication`](docs/paradigm/en/System_Authentication.md).
- Check the `Disable role` flag of `selfRegister` on the `Security policy` form
  (`Administration > System > Security > Security policy`) - before disabling it on a database with
  registered users, see the note on their restrictions in
  [`Security`](docs/paradigm/en/System_Security.md).

### An OAuth2 login finds a user by e-mail only when the provider verifies the e-mail

A login through an OAuth2 provider finds an existing user with the same e-mail, and writes the
e-mail to a user, only when the provider verifies it: its `email_verified` attribute is `true`, or,
when it sends no such attribute, `E-mail verified by the provider` is set for the provider on the
`OAUTH2` tab of the `Users` form (`Administration > System > Security > Users`). Of the standard
providers only Google sends `email_verified`.

What an upgrading application can notice: a login through GitHub, Facebook, Yandex or another
provider without the attribute no longer finds the user it used to find by e-mail. The login is
refused while the `Disable role` flag of `selfRegister` is set, and creates a new user while it is
not; the next logins find that new user. If a provider gives only e-mails it has verified, set the
flag for it before its users log in. Where a login has already created a new user, delete that user
too: the next login finds the old one again. Users created by a login through a provider are found
by their login, as before. No setting restores the previous behavior for all providers at once.

### An OAuth2 or LDAP login finds no user by an e-mail the user gave itself

An e-mail given at the registration, by the user itself or in a call without a login gets the flag
`emailUnverified[CustomUser]`, and a login through an OAuth2 provider or LDAP does not find the user
by it. The e-mails that exist at the upgrade have no flag, and a change of the e-mail by somebody
else - an administrator, a provider, LDAP - clears it.

What an upgrading application can notice: a user who registers with a password and then logs in
through a provider with the same e-mail gets a second user, or is refused while the `Disable role`
flag of `selfRegister` is set. To let such a login find the user, clear `E-mail not verified` in the
user's card opened from `Users` (`Administration > System > Security > Users`). Where a login has
already created a second user, delete that user too: the next login finds the first one. An
application that verifies e-mails itself writes `NULL` to that property.

### An address with `user` and `password` logs in only the user who opens it

A browser logs in by the `user` and `password` parameters of a web client address when the user opens
the address itself - types it, opens a bookmark or a shortcut - and is not logged in as another user.
Otherwise the address is opened without the login: as the user logged in, or on the login page. How an
address is opened is known where the browser tells it: over https and on localhost.

What an upgrading application can notice: a link with the two parameters on a page - of another site, a
portal say, or of the web client itself - no longer logs in by them. No setting restores the previous
behavior: such a link opens the login page, where the user logs in. A program that is not a browser logs
in by such an address as before.

### A login or registration form on a page of another site logs nobody in

The web client takes what a browser posts to `/login_check` and `/registration` only from its own
pages. A form on a page of another site, or of another subdomain or port of the same one, gets the
login page instead. Which page posts a form is known where the browser tells it: over https and on
localhost.

What an upgrading application can notice: a login form of its own on another site no longer logs in;
give a link to the web client there. A program that is not a browser logs in as before.

### `orders`, `filters`, `filterGroups` and `filtersProperty` are properties of `System`

`ORDER`, `FILTER`, `FILTERGROUP` and `FILTER PROPERTY` without `FROM` apply the value of a local
property, and `ORDERS`, `FILTERS`, `FILTERGROUPS` and `FILTERS PROPERTY` without `TO` write it:
`orders[]`, `filters[]`, `filterGroups[]` and `filtersProperty[]`. The `UserEvents` module declared
the four. The `System` module declares them now, as it does the default properties of the other
operators (`exportFile[]`, `importFile[]`, ...). The forms `orders` and `filters`, the properties of
their rows and the actions `filterProperty` and `filtersProperty` stay in `UserEvents`.

A module that used one of the four operators without `FROM` and did not require `UserEvents` could
stop the server's start with an `IndexOutOfBoundsException`: the modules are parsed in parallel, and
it failed whenever it was parsed before `UserEvents`. It starts in any order now.

What an upgrading application can notice:

- A reference with the namespace - `UserEvents.orders()`, `UserEvents.filters()`,
  `UserEvents.filterGroups()`, `UserEvents.filtersProperty()` - is rejected at startup:
  `property or action 'UserEvents.orders[]' is not found`, or `property 'UserEvents.orders' is not
  found` where only a property can stand. Code that finds one of the four by its canonical name -
  `findProperty("UserEvents.orders[]")` in an `INTERNAL` action, say - no longer finds it. The fix is
  to write `System` in place of `UserEvents`. A reference without a namespace is found as before,
  and now in a module that does not require `UserEvents` too.
- An application's own property without parameters that has one of the four names, declared in the
  namespace `System` itself, fails with `property 'filters' was already defined`. The property has
  to be renamed or dropped.
- Such a property of another namespace, referred to without a namespace from a module of a third
  one, is now ambiguous with the property of `System`: `ambiguous name 'filters'`, the message
  listing both. The fix is to name the namespace in the reference.
- A reference by the name alone, where the language takes a property without its arguments -
  `[REFLECTION CANONICALNAME filters]`, say - is ambiguous with an application's property of that
  name whatever its parameters. The fix is to give the classes, `filters[]`, or the namespace.
- What is kept by the canonical name of a property - a role's permission for one of the four in the
  security policy - does not follow the property to its new name by itself. To keep it, add to
  `migration.script`, in the block of a new version:

  ```
  PROPERTY UserEvents.orders[] -> System.orders[]
  PROPERTY UserEvents.filters[] -> System.filters[]
  PROPERTY UserEvents.filterGroups[] -> System.filterGroups[]
  PROPERTY UserEvents.filtersProperty[] -> System.filtersProperty[]
  ```

The search for a name without a namespace takes the namespace of the referring module first, then
the namespaces of its `PRIORITY` list in order, and stops at the first that has such a property. So
a module of the namespace that declares the application's property keeps taking that one, and so
does a module whose `PRIORITY` reaches that namespace first. Two lists change what the name takes,
with no error: where `UserEvents` stands before the application's namespace, the name took the
platform's property and takes the application's from now on; where `System` stands before it, the
name took the application's property and takes the platform's from now on. Name the namespace
there.

There is no setting to go back.

### `toDateTime`, `toZDateTime`, `currentDateTime` and `currentDate` of `Time` have overloads by a time zone

The `Time` module converts by the name of a time zone: `toDateTime[ZDATETIME, STRING]`,
`toZDateTime[DATETIME, STRING]`, `toZDateTime[DATE, STRING]`, `currentDateTime[STRING]` and
`currentDate[STRING]`. Three of them join a property that was the only one of its name, or the only
one with that number of parameters: `toDateTime[DATE, TIME]`, `currentDateTime[INTEGER]` and
`currentDate[]`.

What an upgrading application can notice: logic that used to start can now be rejected at startup,
and a call of an application's own property of one of these names can go to the property of `Time`
instead. The cases:

- A call of `toDateTime` with two arguments, or of `currentDateTime` with one, whose arguments are
  parameters that have no class - `f(d, t) = toDateTime(d, t);`, `g(n) = currentDateTime(n);` -
  used to take the only property there was. It now fails with `ambiguous name 'toDateTime'`
  (`'currentDateTime'`), which lists both properties. The fix is to declare the class of a
  parameter: `f(DATE d, TIME t) = toDateTime(d, t);`. A call that took `toDateTime[DATE, TIME]` or
  `currentDateTime[INTEGER]` by the class of an argument - a parameter declared with one, a
  property, a literal - still takes it.
- A reference to `currentDate` by the name alone, where the language takes a property without its
  arguments - `[REFLECTION CANONICALNAME currentDate]`, say - fails with
  `ambiguous name 'currentDate'`. The fix is to give the classes: `currentDate[]`.
- An application's own property with the name and the parameter classes of one of the five,
  declared in the namespace `Time` itself, fails with `property 'toDateTime' was already defined`,
  the message naming the property. A string parameter of another class, `STRING[50]` or `TEXT`,
  counts as the same here. The property has to be renamed or dropped.
- An application's own property with the name of one of the five and parameter classes that take
  the same arguments - a `toDateTime(ZDATETIME, STRING)` over `AT TIME ZONE`, say, or one with
  `TEXT` or `STRING[50]` for the name of the zone - called without a namespace from a module of
  another namespace is now ambiguous with the property of `Time`. The fix is to drop the
  application's property and call the platform's, where the two do the same, or to name the
  namespace in the call.
- Such a property whose parameters have no classes - a formula declared without a list of
  parameters, `toDateTime = FORMULA DATETIME PG '$1 AT TIME ZONE $2';`, say - raises no error where
  the arguments of the call fit one property of `Time`: a call without a namespace from a module of
  another namespace goes to that property from now on, as the one with the more specific parameter
  classes. Where the arguments fit two of them - `toZDateTime(d, 'Etc/UTC')` with `d` of no class -
  the call is ambiguous. To keep the application's property, name its namespace in the call.

The last two cases are about a call without a namespace from a module of another namespace. The
search takes the namespace of the calling module first, then the namespaces of its `PRIORITY` list
in order, and stops at the first that has such a property. So a call from a module of the namespace
that declares the application's property keeps taking that one, and so does a call from a module
whose `PRIORITY` reaches that namespace before `Time`. Where `Time` comes first - in that list, or
as the namespace of the calling module itself - the call goes to the properties of `Time` from now
on, with no error where its arguments fit one of them.

There is no setting to go back.

### `currentDate[]` and the time snapshots are written at start, before the `onStarted[]` handlers

`currentDate[]`, `currentDateTimeSnapshot[]` and `currentZDateTimeSnapshot[]` of `Time` are stored
values the server refreshes. It used to do that only in system tasks of the scheduler, which one of
the `onStarted[]` handlers starts: the handlers saw the values of the previous run, `NULL` on a new
database, and when the server started on another day than the one it was stopped on, the change of
the day was applied in a thread of the scheduler while the start went on. Now the server also writes
the three values itself right before the `onStarted[]` handlers, and the start waits for that.

What an upgrading application can notice, when the server starts on another day than the one it was
stopped on:

- the start takes longer by the time the change of the day takes to apply: the events on a change of
  `currentDate[]` and the recalculation of the materialized properties that depend on it. The server
  log has that time between `ChangeCurrentDate started` and `ChangeCurrentDate finished`, and had it
  before the upgrade too, so the logs of earlier starts tell how long it is;
- those events run before the `onStarted[]` handlers, where they used to run alongside them, once
  the scheduler had started. An event that relies on what one of the handlers sets up does not find
  it yet.

The snapshots change at every start, so for the events and the materialized properties on them the
same holds at every start, not only on another day.

A write that fails is logged and the start goes on with the previous values, as it went on when a
system task failed; the tasks try again once the scheduler is up.

There is no setting to go back: the handlers cannot see today's date without the start waiting for
its change to be applied. Where that takes too long, the time is the application's own - its events
and materialized properties on `currentDate[]` - and it was spent at such a start before too, only
in the background.

### A password reset mail is sent only when Web Server URL is set

`resetPassword`, which the web client's forgot password page calls, builds the link of its mail from
Web Server URL of the options (`webServerUrl[]` of the `Reflection` module, on the `options` form,
`Administration > Application > Options`). While it is not set, a reset sends no mail and answers
`Password reset is not available: Web Server URL is not set in the options`. Once it is set, a reset
answers the same `success` whatever login or e-mail is entered, without the e-mail address; a user
gets at most one reset mail a minute, and a reset token is good for an hour after its mail is sent.

What an upgrading application can notice: password reset stops working until Web Server URL is set -
to the address the web client is opened at, with its context path and no trailing slash
(`https://example.com/app`). The messengers' webhooks use the same address: where it is already set
for them, check that it is the one users open the web client at. A client that read `email` from the
answer of `resetPassword`, or took its `error` for an unknown login, now gets the same `success` for
every login once the address is set. There is no setting to go back.

`webServerUrl[]` is now declared in `Authentication` too: a stored copy, filled from
`Reflection.webServerUrl()` at the first start and following its changes; the options form still
writes `Reflection`'s. In a later version `Reflection`'s is dropped and `Authentication`'s becomes a
data property in the same column, which keeps the value for a database that has started with the
copy. A module that sees both declarations and names `webServerUrl()` without a namespace, where
neither its own namespace nor its `PRIORITY` namespaces resolve it, now fails to start with
`ambiguous name 'webServerUrl'` and has to name one of them: a read either -
`Reflection.webServerUrl()` until `Reflection`'s is dropped, as the platform's own readers do - a
write (`<-`) only `Reflection.webServerUrl()`, the one on the options form. `defineFileLink` names
`Reflection.webServerUrl()`.

### The passwords of the `changePasswordUser` form are local properties, not objects

The form `changePasswordUser` of the `Authentication` module, the dialog that changes a password, has
its three passwords in the local properties `passwordOld[]`, `passwordNew[]` and `passwordRepeat[]`,
not in the objects `old`, `new1` and `new2` of the group `passwords`. The names of its properties on
the form - `valueOld`, `valueNew1`, `valueNew2` - are the same.

What an upgrading application can notice: code of its own that names the group or its objects - an
extension of the form or of its design, a `DIALOG changePasswordUser OBJECTS old INPUT, ...` - no
longer compiles. Such a dialog has to set the three properties to `''` before it and to read them in
its `DO`. In JavaScript the properties are `valueOld`, `valueNew1` and `valueNew2`, not
`passwords.valueOld` and so on. A role that is forbidden to view a whole property group, with single
properties permitted, has to be permitted these three as well: otherwise the dialog shows its users
no fields for the passwords. The same goes for a change where `disableDefaultChangeOnReadOnlyChange`
is on.

### Strings longer than 1000 characters are passed to the database as parameters

A string value in a query - of a string class, `JSON` or `XML` - was written into the query text as
a literal whatever its length, unless it contained a quote or a backslash, and was copied there for
every use of the value ([#1903](https://github.com/lsfusion/platform/issues/1903)). A value longer
than `maxInlineStringLength` characters (`1000` by default) is now passed as a query parameter, as a
value with a quote always was. The `$N` parameters of `EXTERNAL SQL` and `INTERNAL DB` commands
follow the same rule.

What an upgrading application can notice: an `EXTERNAL SQL` or `INTERNAL DB` command that puts a
longer string parameter where the database takes no parameters - in PostgreSQL, a DDL command such
as `CREATE VIEW v AS SELECT $1` - now fails, there with `there is no parameter $1`. Set
`maxInlineStringLength` to `2147483647` for the previous behaviour.

### `universalPassword` holds the hash of the password

The setting `universalPassword` (`settings.universalPassword`) holds the hash of the universal password,
not the password itself.

What an upgrading application can notice: a password the setting holds is no longer accepted as the
universal one. Put its hash there instead; the command that prints the hash is in
[Passwords and tokens](docs/paradigm/en/System_Authentication.md#passwords). Given in a file, an
environment variable or a startup parameter, the hash takes effect after a restart of the server, which
also replaces the copy of the password in the database. A value set in the settings form, for a role
too, stays there until it is changed or cleared in the form, and that takes effect at once. There is no
setting to go back.

### Markup of values, captions and messages is drawn without what runs in it

The web client now takes from the [markup](docs/paradigm/en/Interactive_view.md#property) of values,
captions, tooltips and messages only what shows and formats, and draws it inside its element.

What an upgrading application can notice: scripts, event attributes (`onclick`), frames, input
fields and buttons, the `id` and `name` attributes and styles that load a file are gone from such
markup, and so is an image from the application's own server that is not a file of the application
(`static/...`, `file/...`).
What is drawn is clipped by its element, also where `valueOverflowHorz` or `valueOverflowVert` is
`visible`, and an `absolute` or a `fixed` position in it counts from that element.
A caption is clipped by its label or its button, with `captionEllipsis = FALSE` too.
Markup picked in a dropdown list is clipped by the field, in height too.
In a table an `HTMLTEXT` value drawn by a link takes the height of its property, four lines by
default, as the others do; `valueHeight` changes it.
Instead of a frame use a value of the `HTMLLINK` class - `HTMLLINK(url)` -, and for markup that runs
a `CUSTOM` view.

Rich texts (`RICHTEXT`) and chat messages keep their own rule.

### A class or an icon sets no attribute that runs a script

A `name=value` token of a [CSS class](docs/language/en/CSS_view_styles.md#classes) or of an icon set any
attribute of its element. Now an attribute that the browser runs as a script (`onclick`) or reads as a
page (`srcdoc` of a frame) is not set, and a value that is a `javascript:` address is replaced with
`about:blank`. In a browser without Trusted Types no attribute whose name begins with `on` is set. Styles
are set as before.
An input mask, a date picker and the dropdown lists of the Excel theme take no settings from the `data-...`
attributes of their field, and a dropdown list takes no `data-ajax...` ones.

What an upgrading application can notice: a handler given in a class no longer runs. Use an action of
the form, `ON CHANGE` for example, or a `CUSTOM` view instead. Give an input mask by `pattern`.

### Field names of one table that differ only in letter case are now reported at startup

Two stored properties of one table whose field names differ only in letter case - `fooBar` and
`foobar`, or an explicit field name (`MATERIALIZED 'name'`) that differs from another one only in
case - are one column in PostgreSQL. Such logic used to load, and the start failed on the database
with `column ... already exists`. With `startServerAnyWay` it started instead, and from then on the
two properties shared that column: every later start passed, with or without the setting, one
property read back the values written to the other, and writing both in one transaction failed with
`multiple assignments to same column`. Such logic is now rejected when it loads
([#1946](https://github.com/lsfusion/platform/issues/1946)): `Field '...' was already added to
'...' table as '...': the database may not distinguish field names that differ only in letter
case`.

Explicit field names in letters other than Latin are compared ignoring case as well, although
PostgreSQL keeps them apart: two such names in one table, which used to work, are now rejected too,
and one of them has to be changed.

What an upgrading application can notice: a database where two properties already share a column
no longer starts, with or without `startServerAnyWay`. The values in that column are those of
whichever property was written last, and nothing can tell them apart. Removing one of the two
properties is not enough, even with `startServerAnyWay`: its column, which is the shared one, is
renamed away as the column of a removed property, the start fails on the column of the property that
is left, and the synchronization is rolled back. What works is one start that removes one property,
renames the other in `migration.script` (`STORED PROPERTY Test.fooBar[Test.Item] -> Test.fooBar2`)
and runs with `startServerAnyWay`: the rename takes the column and its values to the renamed
property, and the setting lets the start skip dropping the column of the removed property, which
the rename has already taken away. Later starts need no setting. There is no setting to switch the
check off.

### `AS` or `IS` with a class the value is never of is now reported at startup

`AS` and `IS` check the class of a value and do not convert it, so `createdAt(o) AS DATE` for a
`DATETIME` property never gave a date. Only a property that could have no other value than such an
`AS` was rejected, as always `NULL`; an `IS`, or an `AS` in a condition, used to load. With a value
of a built-in class read from a table it failed with an internal error, and with a constant (`10 IS
DATE`) it was `NULL`: an `IF` took its `ELSE` branch. Such a check is now rejected when the logic
loads: `value of class 'DATETIME' is never of class 'DATE': AS and IS only check the class of a
value, className(expr) converts it to a built-in one`. So is a check of an object of a user class
for a built-in class, and the other way round.

What an upgrading application can notice: logic that used to start can now be rejected at startup.
The fix is to convert the value, `DATE(createdAt(o))`, or to remove the check and leave what it gave,
the `ELSE` branch. A check of an expression on a parameter with no class and the code of a metacode are
not reported. There is no setting to switch the check off.

### An `ORDER` or `FILTER` item naming no property of the form is now rejected

An `ORDER` or `FILTER` item whose `property` names no property of the form now fails the action:
`ORDER / FILTER o: property 'number' not found in form` for the name `number` in group object `o`.
The lookup uses the property's name on the form: `PROPERTIES(o) number` names it `number(o)`,
while an explicit alias replaces that name. In 6.x the same lookup silently skipped an unknown
name, so `number` did not apply the item there either unless it was the alias.

A `FILTER` condition with a given but unrecognized `compare` now fails too:
`FILTER: GREATER is no comparison of a filter condition` for `"compare": "GREATER"`.
Previously, an unrecognized comparison used the property's default. The accepted strings are
`=`, `>`, `<`, `>=`, `<=`, `!=`, `_` and `@`. An absent or empty `compare` still uses the
property's default comparison.

What an upgrading application can notice: an action that used to complete with an unapplied
order or filter item, or with an unknown filter comparison, now fails. Use `number(o)` or the
property's alias in `property`, or remove the item if it should not be applied. Replace an unknown
`compare` with one of the accepted signs, or omit it to use the property's default comparison.
Properties the user cannot view under the security policy and items with no `property` are still
skipped. There is no setting to go back.

### A `TO` list of the bulk `NEW` that cannot be written is now reported at startup

The bulk form `NEW className WHERE whereExpr TO propertyId(prm1, ..., prmN)` creates an object for
every set of the parameters its `WHERE` introduces and writes it into `propertyId` at them. A `TO`
list that could not be written that way used to load, and the action failed only when it ran. Such
a list is now rejected when the logic loads:

- a parameter introduced in `WHERE` that the list leaves out:
  `local param 'i' introduced in WHERE clause must be used in TO clause`
  ([#1918](https://github.com/lsfusion/platform/issues/1918)).
  Several objects went to the same arguments, and the action failed with a database error
  (`UNIQUE_VIOLATION`) - unless the condition held for one value of the left-out parameter only
  (`... AND j = 2 * i - 1 TO t(j)`), when the action happened to work;
- a parameter listed twice (`names of parameters should be distinct`) and a property that is not a
  `DATA` one (`'p' is only allowed to be DATA property`)
  ([#1917](https://github.com/lsfusion/platform/issues/1917)). Both failed with a
  `ClassCastException` whenever the action ran.

What an upgrading application can notice: logic that used to start can now be rejected at startup.
Only the left-out parameter can reject an action that used to work, and only where the data never
gave that parameter two values. The fix is to list the parameter in `TO`, giving the property one
more argument, or to move it into a `GROUP` inside `WHERE`, so that it is not a parameter of the
`NEW`. There is no setting to switch the check off.

### An assignment that changes nothing is now reported at startup

An assignment `propertyId(...) <- valueExpr`, and `CHANGE` of `INPUT` and `DIALOG`, passes the value
on to the `DATA` properties the property is computed from. Where there is none to pass it on to, the
assignment used to load, and changed nothing when it ran, with no error:

```lsf
status (Invoice i) = IF ready(i) THEN Status.ready ELSE Status.draft;
nameCustomer (Invoice i) = name(customer(i));

setReady (Invoice i) {
    status(i) <- Status.ready;  // the status stayed as it was
    nameCustomer(i) <- 'Smith'; // and so did the name
}
```

It is now rejected when the logic loads: `property 'status' can't be changed, its value is computed:
change what it is computed from`, or the same of `the expression`, where it is not a property by
itself. So is a script run by `EVAL` or through the external API, when it runs. What passes the value on is listed in
[Property change](docs/paradigm/en/Property_change_CHANGE.md#changeable); an assignment to an
`ABSTRACT` property is not rejected when the logic loads, whatever its implementations are, or with
none: they are not known yet. A script run later knows them.

What an upgrading application can notice: logic that used to start can now be rejected at startup.
The line did nothing, so dropping it keeps the behavior as it was; to do what it was written for,
assign the properties the value is computed from (`ready(i) <- TRUE`, `name(customer(i)) <- 'Smith'`).
There is no setting to switch the check off.

The error of `CHANGE` in `DIALOG` and `INPUT` says what to write instead: `CHANGE can't write to property
'nameCustomer', its value is computed: give the object an initial value that can be changed
(OBJECTS c = f(...)), or add NOCHANGE and write the result in DO`:

```lsf
// before: the customer picked was lost; where the invoice had one, the dialog did not even open,
// as a name was given to it for a customer
changeCustomer (Invoice i) { DIALOG customers OBJECTS c = nameCustomer(i) CHANGE; }

// after: the customer itself is given to the dialog and changed
changeCustomer (Invoice i) { DIALOG customers OBJECTS c = customer(i) CHANGE; }
```

The initial value has to be of the class of the form's object, `Customer` here. Adding
`CHANGE = customer(i)` and leaving `c = nameCustomer(i)` is not enough: the dialog still does not open
where the invoice has a customer, and `customer(i)` is cleared. Where the initial value is of the right
class and the value picked is used in `DO` only, add `NOCHANGE`: `CHANGE NOCHANGE DO { ... }`.

### A change of a value with a condition no longer changes the condition

A change of `note(i) IF ready(i)` or of `ready(i) AND done(i)` used to give the new value to every
operand, the conditions included. It now changes the first operand only, and only where the others
hold:

```lsf
noteIfReady (Invoice i) = note(i) IF ready(i);

clearNote (Invoice i) {
    noteIfReady(i) <- NULL; // clears the note; used to clear ready(i) as well
}
setNote (Invoice i) {
    noteIfReady(i) <- 'x';  // where ready(i) is NULL, now changes nothing; used to write the note, not shown there
}
```

In `OVERRIDE note(i) IF ready(i), other(i)` the change of an `i` with no `ready(i)` now goes on to
`other(i)`. An assignment that only a condition could take, such as one to `TRUE IF ready(i)`, is
rejected when the logic loads, as above.

What an upgrading application can notice:

- `readyAndDone(i) <- TRUE`, where the property is `ready(i) AND done(i)`, does not set `done(i)`.
  Assign `done(i)` itself.
- `IMPORT` of a form with `FILTERS ready(i) AND done(i)` sets neither of them for the objects read.
  Write two filters, `FILTERS ready(i), done(i)`.
- In `number(i) OR ready(i)` and the other logical operators an operand that is not `BOOLEAN` is a
  condition as well, `TRUE IF number(i)`: assigning `NULL` to the expression no longer clears `number(i)`.
- An object added to a list with `FILTERS (ready(i) AND done(i)) OR urgent(i)` gets `urgent(i)`, not `ready(i)`
  and `done(i)`, and where `urgent(i)` is computed, gets nothing and is not shown. Set the properties in the
  action that adds the object.

An object added to a list with a filter that is such an expression as a whole, and `RESOLVE LEFT` of a
consequence, make it hold: every operand that is `NULL` gets its default value, and one that has a value
keeps it. `RESOLVE LEFT` of `closed(i) => posted(i) AND paid(i)` could save `posted(i)` and not `paid(i)`,
with no error. There is no setting to return to the previous behavior.

### The external API is disabled by default

`enableAPI` now defaults to `0` (it was `1`). In 6.x every authenticated user could call any action
through `/exec` and run any script through `/eval` and `/eval/action`; at `0` such a call is answered
`403`, `Api is disabled. ...` What stays allowed at `0`:

- an action annotated `@@api` - for an authenticated user whose roles do not forbid it (see below);
- an action annotated `@@noauth`, and a request with a valid signature;
- any call of a user who can run code in the interpreter - has access to the `System.interpreter`
  navigator form, the `View` and `Change` statuses of its `executeScript` action and the UI
  (`enableUI` is not `0`) - since that user can already execute any code through the interpreter. A
  call on the login of the web client's session is not among them (see below).

What an upgrading application can notice: an external system that calls actions over HTTP gets the
error above for every action without `@@api`. The fix is to annotate the actions the external
systems are meant to call with `@@api`; or to give `enableAPI=1` to the role of the user they
authenticate as, through the per-role settings (`Administration > System > Settings > Parameters`).
The quickest way back is `settings.enableAPI=1` globally (in `lsfusion.properties`,
`conf/settings.properties` or `-Dsettings.enableAPI=1`), which restores the 6.x behaviour, but for
the requests on the login of the web client's session (see below) - and with it the arbitrary code
execution over HTTP for every authenticated user, see
[Authentication](docs/paradigm/en/Access_from_an_external_system.md#authentication).

### The login of the web client's session runs over HTTP only what is opened to the API

A request to `/exec`, `/eval` or `/eval/action`, or a call of the tool `lsfusion_exec` or
`lsfusion_eval` over `/mcp`, that runs with the login of the web client's session - a link, a form, an
image, a `fetch` of a page's script - is let in only for an action annotated `@@api` that the user's
roles do not forbid (see below), for one annotated `@@noauth` and for an address the platform has signed.
Any other one is answered `403`, `The login of the web client's session runs only a signed address or an
action annotated @@api, unless the user's roles forbid it, or @@noauth`, whatever `enableAPI` is and
whoever the user is; a call over `/mcp` gives this message as the error of the tool.

What an upgrading application can notice:

- a link the application itself writes, `<a href="exec?action=showOrder&p=...">` say, or a `fetch` of
  its script, to an action without an annotation. The fix is to annotate the action `@@api`. That also
  lets any user whose roles do not forbid it call it at `enableAPI=0`, so the action has to check finer
  rights itself where they matter. A script of a custom view can call the action through its controller
  instead, `controller.form.exec`, where the `CUSTOMS` block of the form opens it on that form alone;
- a link or a `fetch` to `/eval`, at `enableAPI=1` or `2` as well. No annotation opens it: the
  fix is an action annotated `@@api`;
- either of these links, if what it calls is interactive (opens a form, say, or is annotated `@@ui`), opened
  without a login where the API requires one: it is answered `401` and no longer leads to the login page, as
  it would not run after the login either. The fix is the same, an action annotated `@@api`;
- a script of a page that calls the tool `lsfusion_eval`, or `lsfusion_exec` for an action without an
  annotation, by its own `fetch` to `/mcp`. The WebMCP tools of the page are not affected;
- a notification whose action is an address (`action[STRING]`): the browser requests it on the
  session's login too. The fix is to annotate the action it is for, or to give the notification an id
  (`action[INTEGER]`);
- a program that sends its `Authorization` header with the first request only and goes on with the
  session cookie. It has to send the header with each request.

The controllers' own `exec` and `eval`, a request with a `Basic` or `Bearer` login of its own in the
`Authorization` header, a request let in without a login and a request to the application server's own HTTP
port are not under this rule. There is no setting to go back.

### The user's roles can forbid an action annotated `@@api`

At `enableAPI=0` an action annotated `@@api` was open to every authenticated user, whatever the security
policy said of it. Now the `View` and `Change` statuses the user's roles have for the action apply to
such a call as they do on a form: by default `Change` does not apply to an action that changes nothing.
A forbidden call is answered as one of an action with no annotation is, `403`, `Api is disabled. ...` A
role that sets no statuses forbids nothing.

What an upgrading application can notice: an external system gets this answer if the user it logs in as
has a restricting role - `readonly`, say, or one that forbids `View` or `Change` for a whole group of
properties and actions. The fix is to set `Permit` in both statuses of the actions the system calls, in a
role of this user (`Administration > System > Security > Security policy`). To open an action to every
authenticated user, as before, annotate it `@@api @@nopolicy`.

### The notification of an API call is run only by a client of its user

A call to `/exec`, `/eval` or `/eval/action` with the header `Need-Notification-Id`, or an interactive one
a browser makes, creates a notification for a client to run. Only a client of the user the call runs as
runs it now. Any other client skips it, with no error for the user, and the server's log says
`Notification ... is not run`. A notification an action creates itself by `NEWTHREAD ... CLIENT` is run by
any client that is given its id, as before.

What an upgrading application can notice:

- an external system that makes its calls under a login of its own, or without one, and hands the id to
  the client of another user. The fix is to call the action without the header and to have the action
  create the notification itself and return its id, or send it to the connection of the client by
  `NEWEXECUTOR ... CLIENT`;
- a notification whose action is an address (`action[STRING]`), run in a tab opened before the login has
  expired: the browser requests the address without a login by then. The fix is to give the
  notification an id (`action[INTEGER]`).

### Signed addresses have to be made again

The signature of an address made by `EXTERNAL LSF` with an empty connection string covers the text of the address.
What an upgrading application can notice:

- an address made in 6.x, a link of the "Share" button of a form included, is no longer let in by its signature: it is
  a request like any other, for which `enableAPI` and the rights of its user decide. Make such addresses again;
- a signed address is executed with the values of `PARAMS` only. Parameters added after the signature or sent in the
  body are not passed to the action, and `System.params` and `System.fileParams` get only the values of `PARAMS`; an
  application that adds parameters itself has to pass them in `PARAMS`. `System.query` and `System.body` still have
  the whole query and body;
- the parameters before `signature` have to stay as they were made: with one of them added, changed or moved, the
  signature does not match.

### An API error gives its stack traces only to an authenticated request

The answer to an API request that fails has the message of the error and, after it, the Java and
lsFusion stack traces only when the request is authenticated or the server runs in development mode.
A request without authentication - a call of an action annotated `@@noauth`, say - gets the message
alone.

What an upgrading application can notice: a client that calls without authentication and shows or
logs the answer no longer has the stack traces there. The server log has them, as before. With
`hideAPIErrorStackTrace` set the answer to an internal error is empty for every request, as before.

### A multipart `/eval` request no longer binds its `script` part to a parameter

In 6.x a `multipart/form-data` request to `/eval` or `/eval/action` that sent the code as a part named
`script` also bound that part to the first parameter taken by position: `$1` got the text of the
code, and every value moved one parameter further. The part is now used only as the code, as the
first body part without that name already was.

What an upgrading application can notice: a client that worked around this by taking its first value
from `$2` now gets the second value there; it has to take the first one from `$1` again. Parameters
bound by name are not affected, and neither is the code passed in the query string, in an
`application/x-www-form-urlencoded` body or as the whole body. There is no setting to go back.

### A resource is found by its exact absolute path

A resource named by an absolute path, in `readResource`, `INTERNAL CLIENT`, `$R{}`, an image or a report, is found
only by its exact path: one with `/../`, `/./`, `//` or `\` in it finds nothing, on a disk as in a jar.

### `/file/<path>` gives the files of the folder `web`

An address `/file/<path>` outside the web server's own stores (`/file/static/`, `/file/temp/`,
`/file/dev/`) gives the file `web/<path>` of the resources of the application, and is answered `404` when
there is none. In 6.x it was redirected to the action `Utils.getResource`, which gave any resource of the
application. The action itself is still there.

What an upgrading application can notice: a link of its own to such an address. The path is now counted from
the folder `web` and is written in full: `/file/web/icons/star.png`, as well as `/file/star.png` that found this
file by its name, becomes `/file/icons/star.png`. A resource of another folder has to be moved into `web`, or
needs an address of another kind - see
[Images and other files](docs/language/en/Client_JavaScript_modules.md#files). The addresses the platform makes
are not affected.

A file of `web/static`, `web/temp` or `web/dev` has no such address: `/file/static/`, `/file/temp/` and
`/file/dev/` are the web server's own. To have one, it has to be moved to another folder of `web`.

Any file of `web` can be read by its path, whether `onWebClientInit` registers it or not and whatever `enableAPI`
is: by its address for whom the web client shows its pages to, and by a call of the action `Utils.getWebFile`
without signing in. A file only some may see has to be moved out of the folder. There is no setting to go back.

### A messenger webhook call is taken only with the secret of its address

The `Telegram`, `Viber` and `Whatsapp` modules now give the messenger a secret with the delivery
address (Telegram as the secret token of the registration), and the receiving actions answer a call
without it with the status 403, changing nothing - see [Messengers](docs/paradigm/en/Utils_Messengers.md#receiving).

What an upgrading application can notice: an address registered before has no secret, so the
messages stop coming in until it is registered again - for a Telegram or Viber account by the
`Register webhook` button of the `messengers` form (`registerWebHookAction[Account]`), for Whatsapp by
entering `webhookUrl[]`, shown on that form, in the settings of the Meta app. There is no setting to
go back.

### The web client shows the stack traces of an error only to a user who has logged in

For an internal error of the server the error window of the web client has the `More` button with the
Java, lsFusion and asynchronous stack traces only when the user has logged in or the server runs in development mode. With the
anonymous access to the UI open (`enableUI = 2`), a user without a login sees the message alone.

What an upgrading application can notice: such a user cannot copy the stack traces for the support,
and the window has no `Copy to clipboard` button.
The logs have them, as before, and for an error of the application server so does the exceptions
form of the administrator.

### The web client answers an unhandled error without its stack traces

A request to the web client that fails with an exception nothing in it handles - a wrong `locale` in
the address, an application server that is not available - was answered with the error page of the
servlet container. It is now answered, with the same status, as `text/plain` with the class and the
message of the exception alone, whoever sends it.

What an upgrading application can notice: a client that reads the stack traces, or the markup of the
container's page, in such an answer. The log of the web client has the stack traces.
There is no setting to go back.

### The execution order of global events follows from the logic

The order in which global events run is built at startup from the dependencies between them, and
events with a dependency between them have always been ordered by it. For events with no dependency
the order was whatever the traversal happened to produce, and the traversal started from the
properties in the order the server had created them - an order that is not reproducible between
starts, so the same logic could run two such events one way on one start and the other way on the
next. The traversal now starts from an order that follows from the logic itself.

What an upgrading application can notice: two events with no dependency between them can run in a
different order than they did before. That shows up where the application relied on their order
without expressing it - two events writing the same property, or one reading what the other writes
through something the platform does not see as a dependency.

There is no setting to go back, and nothing to go back to: the previous order was not one order but
a different one on each start. An application that needs a particular order states it with `AFTER`
(`GOAFTER`) in the event description block. Until it does, what used to appear and disappear across
restarts now behaves the same way every time, which is what makes it possible to find.

### A temporary table returned inside a transaction is emptied with `DELETE`

Inside a transaction `TRUNCATE` is the expensive way to empty a session (temporary) table: it holds an
exclusive lock on the relation until the commit, and on postgres such a lock suppresses the fast path
of the lock manager for the whole cluster for as long as it is held. A table returned inside a
transaction is now emptied with `DELETE` unless it holds more rows than
`deleteFromInsteadOfTruncateForTempTablesInTransactionThreshold` (100000 - a starting point, not a
measured optimum). Outside a transaction the old threshold (`0`, always `TRUNCATE`) still applies, so
what is chosen there changes only for an installation that raised it.

The rows an emptying leaves dead are counted per table until its storage is reset, and count towards
the same threshold, so a table emptied that way over and over goes back to `TRUNCATE` rather than
growing for the life of the connection.

Such a table is genuinely empty from the moment it is returned, so its name is handed out again right
away; it used to be kept out of the pool until the end of the transaction, which cost one extra
`CREATE TEMPORARY TABLE` per table shape per transaction.

What an upgrading application can notice: a pooled temporary table holds those dead rows until the
debt crosses the threshold, so its size on disk can exceed its row count. Set
`deleteFromInsteadOfTruncateForTempTablesInTransactionThreshold` to `0` for the previous behaviour.


### A temporary table emptied with `DELETE` outside a transaction is vacuumed only now and then

An installation that raised `deleteFromInsteadOfTruncateForTempTablesThreshold` empties a temporary
table given back outside a transaction with `DELETE`, and that `DELETE` used to be followed by a
`VACUUM` every time. Most of these emptyings are of a row or two, and on postgres a `VACUUM` of the
table it empties truncates its file - an exclusive lock and a cache invalidation every backend reads -
and writes the table's statistics into `pg_class`. The `VACUUM` now waits until the rows the
emptyings left dead since the storage was last reset reach `vacuumTempTablesDeadRowsThreshold`
(200). Those rows no longer count towards `deleteFromInsteadOfTruncateForTempTablesThreshold`:
outside a transaction it compares the rows of the emptying alone, so a table that carries rows left
dead inside a transaction is emptied with `DELETE` rather than truncated while its own rows are below
that threshold, and vacuumed once its dead rows reach `vacuumTempTablesDeadRowsThreshold`.

That `VACUUM` keeps the empty pages at the end of the table's file (`vacuumTempTablesKeepPages`,
PostgreSQL 12+), unless the dead rows it is run for reach
`deleteFromInsteadOfTruncateForTempTablesThreshold` (the ones emptyings inside a transaction left,
say): cutting them off takes an exclusive lock, which
it tries to take for up to five seconds without queueing, and with `wal_level` at `replica` or above
the try alone gives the `VACUUM` a transaction id - a catalog change a logical decoder tracks. The
pages kept are reused by the next fills.

What an upgrading application can notice: such a table holds up to that many dead rows, and its file
keeps the size of its largest fill below `deleteFromInsteadOfTruncateForTempTablesThreshold`, so its
size on disk can exceed its row count and a sequential scan of it reads those pages. Set
`vacuumTempTablesDeadRowsThreshold` to `0` and `vacuumTempTablesKeepPages` to `false` to vacuum after
every emptying and cut the file down, as before; a table below that threshold carrying rows left
dead inside a transaction is still emptied with `DELETE` rather than truncated.

### A table of the node's pool is emptied and vacuumed the way a temporary table is

With `useGlobalTempTablePool` on, a pool table given back outside a transaction used to be emptied
with `TRUNCATE` whatever its size - on postgres a new file under a new transaction id, a catalog
change a logical decoder tracks. It now follows the settings of temporary tables: below
`deleteFromInsteadOfTruncateForTempTablesThreshold` rows it is emptied with `DELETE` and vacuumed
once the rows left dead reach `vacuumTempTablesDeadRowsThreshold`, and with
`analyzeTempTablesOnStatChange` on it is analyzed by the same rule. Inside a transaction it is emptied with `DELETE`, as before.
The pool's tables are created with autovacuum off: the platform empties, vacuums and analyzes them
itself, and every autoanalyze of one would rewrite `pg_statistic`, another catalog change.

What an upgrading application can notice: nothing with the default settings - the pool is off, and
the threshold `0` keeps `TRUNCATE`. With the pool on, autovacuum no longer processes its tables
(they are created anew after every start of the node); the vacuum against transaction id wraparound
still runs. With the threshold raised, a pool table is a permanent one: the rows that died after the
oldest snapshot on its server began (a long report) are not removed by its `VACUUM`, and it holds
them until the first `VACUUM` after that snapshot ends; with `vacuumTempTablesKeepPages` its file
keeps the size it grew to meanwhile.

### Seconds returned by the time formulas are whole, and `LONG`

`subtractSeconds`, `secondsBetweenDates` and `toSeconds` were declared `INTEGER`, but the expression
behind them (`extract(epoch ...)`) returns a fractional number on postgres, and nothing brought that
number back to the declared class. Two things followed. The value kept its fractional part - the
difference between `00:00:00.5` and `00:01:00` was `59.5`, not `59` - which showed up only where the
value was finally written or read, and there it was rounded, so the property reported `60`. And every
expression built on top of it was computed in that wider type, so `subtractSeconds(from, to) / 60`
divided as a fraction instead of the whole division its declared class implies.

These properties now truncate towards zero, and they are declared `LONG` - seconds between two dates
fit in `INTEGER` only up to about 68 years on postgres (on MSSQL `DATEDIFF` still computes the
difference in `int`, so the span it accepts is unchanged). `getMilliSeconds`, already `LONG`, truncates as well, and
`extractWeek` / `extractDOWNumber` bring their result back to `INTEGER`, the way the other
`extract`-based properties of `Time` already did.

What an upgrading application can notice: expressions over these properties are computed in whole
seconds now, so `subtractSeconds(...) / 60` gives whole minutes (`59 / 60` is `0`) where it used to
give `0.98`; wrap the operand in `NUMERIC(...)` where the fraction is what is wanted. An interval
shorter than a second is zero now rather than a fraction, which also holds for the durations the
system modules themselves compute (the ones `SystemEvents` sums and weights). A value that
was rounded on writing (`59.5` became `60`) is truncated now (`59`). Writing the result into a
property declared `INTEGER` keeps working, the value is narrowed on writing, but a property *derived*
from one of these has class `LONG`.

### A comparison with the `NULL` literal is now reported at startup

A comparison with the `NULL` literal - `a = NULL`, `a != NULL`, `a < NULL` - is `NULL` whatever `a` is,
so a condition on it never held: an `IF` took its `ELSE` branch, a filter selected nothing. Such a
comparison is now rejected when the logic loads: `a comparison with NULL is always NULL: use NOT x to
check that x is NULL, x itself to check that it is not`.

What an upgrading application can notice: logic that used to start can now be rejected at startup.
The fix is to write what was meant, `NOT a` for `a = NULL` and `a` for `a != NULL`. The condition
starts to hold then, so what it guards runs for the first time. A comparison with a property declared
as `NULL` (`none () = NULL;`) is rejected in the same way. The code of a metacode is not checked: a
call may give `NULL` for a parameter so that a comparison with it never holds. There is no setting to
switch the check off.

### A name in `ORDER` of `EXPORT ... FROM` and `JSON FROM` that is no column is now reported at startup

`ORDER` of `EXPORT ... FROM` and `JSON FROM` used to take any name: one that was not a parameter yet became
a new parameter. That parameter had no source to iterate over, so the action or the property failed whenever
it ran, with `Set operation is incorrect`. Such a name is now the ID of a column, and when no column is given
this ID, it is rejected when the logic loads: `'number' is neither a parameter nor an ID given to a column:
order by an expression, as number(...), or give a column this ID (number = expr)`.

What an upgrading application can notice: logic that used to start can now be rejected at startup. The fix
is the one the message names. A new parameter with a class (`ORDER Item i`) and one that another expression
of the same `ORDER` uses (`ORDER i, name[Item](i)`) are still taken. There is one difference: when a column
has the ID `i`, an `i` that stands before the expression with it is this column now, not the parameter.
There is no setting to switch the check off.

### A sort that uses no object of the form is now reported at startup

`ORDERS` and the `ORDER` option used to take a property or an expression that uses no object of the form, as in
`PROPERTIES() total ORDERS total`. Its value is the same for all the rows, so the sort did nothing, and with
`FIXED` the form failed with a `NullPointerException` when it was opened, while `EXPORT` and `PRINT` of it worked.
Such a sort is now rejected when the logic loads: `an order that uses no object of the form orders nothing`.

What an upgrading application can notice: logic that used to start can now be rejected at startup. The fix is to
remove the sort, which had no effect, or to sort by a property of the group's objects. There is no setting to
switch the check off.

### `LIST` that cannot be applied is now reported at startup

`LIST` of `DIALOG` is the value shown for each object offered when an object is typed in without opening the form.
It was silently ignored when the dialog asked for several objects, or for one of a built-in class or not alone
in its object group; it is now rejected there. `LIST` of `INPUT` and `DIALOG` that does not use the object being
input, or returns an object, is now an error too: in most cases it stopped the start with an exception before.

What an upgrading application can notice: logic that used to start can now be rejected at startup. The fix is to
remove the `LIST`, which had no effect, or to write what was meant: `LIST name(s)`, or a condition in `WHERE` of
`INPUT` and in `FILTERS` of `DIALOG`. There is no setting to switch the check off.

### `FILTER PROPERTY` of a property drawn in no object group is now reported at startup

`FILTER PROPERTY` and `FILTERS PROPERTY` used to take any property of a form. User filters belong to object
groups, so for a property drawn in none of them - one without parameters, `PROPERTIES() total`, say - the
action failed with a `NullPointerException` whenever it ran on the open form. Such a property is now rejected
when the logic loads: `property 'total' cannot have a user filter: it is drawn in no object group of the form`.

What an upgrading application can notice: logic that used to start can now be rejected at startup. The fix
is to remove the action or to name a property of the group; a property drawn in the group with `DRAW` is
taken, if it is drawn there before the action: above it in its module or in a module it requires. There is no
setting to switch the check off.

### A property that depends on itself is now reported at startup

The check that looks for recursive properties used to start only from abstract properties, and it
did not follow the value an event writes (`<- ... WHEN`), only its condition. A property recalculated
from itself - directly or through other properties - therefore passed startup and only failed later,
the first time a session computed it.

The check now walks, from every property, the same dependencies the platform itself walks when it
computes one, and it runs during startup. (Its other half, the one that follows `PREV`, is a
different relation that nothing computes in that order, and it keeps looking only at abstract
properties, as before.) An application with such a cycle no longer starts: it fails with
`Property ... is recursive. One of the paths: [...]`, naming the properties on the cycle and, for
those declared in `.lsf`, the position they are declared at.

`dryRun` runs the same check - it is the same task now, not a copy: it and the finalization of the
JSON properties of forms moved out of the database-side part of startup, which they never needed.

What an upgrading application can notice: logic that used to start can now be rejected at startup.
This only happens where the cycle is real, and such logic was already broken - it crashed the first
session that computed the property. But nothing computed it until then: the pass that would build the
dependencies of every property at startup is off by default (`settings.disablePrereadCaches`), so a
cyclic property that no one uses could sit in an application for years without being noticed. There
is no setting to switch the check off - the cycle has to be removed from the logic.

### An ordered aggregation keeps its index plan when the session has unsaved changes

A `GROUP LAST` / `PARTITION` ordered by an indexed column used to degrade from an index lookup per
key to a full scan of the whole table as soon as the session held an unsaved change of the property
the aggregation is ordered by. The unsaved change is applied by substitution, so the ordering stopped
being the plain column, the planner saw no index for it, concluded that restricting the aggregation
to the requested keys buys nothing, and computed it for all keys over the whole history. Measured on
a 111M row table read for 25 keys: fractions of a second before the edit, minutes and over 8 GB of
temporary files after it - on a server with `temp_file_limit` set, a postgres error.

Such an ordering is in fact compiled per branch (the changed rows and the rest), and in each branch
the ordering is the plain column again. The planner now takes that into account when estimating, so
the per-key index plan is chosen as it is for a clean session.

What an upgrading application can notice: plans change for aggregations of this shape - ordered by a
column that has an index, read while the session holds unsaved changes of that column. There is no
dedicated setting; `settings.noOrderTopSplit=true` disables the order splitting itself and with it
this estimate, restoring the previous behaviour.

### React rows use `current` instead of `isCurrent`

React row objects now expose `current` (`true` or absent) instead of `isCurrent`, with no
compatibility alias. Update published custom JavaScript that reads `row.isCurrent` to read
`row.current`. `current` is now reserved for projected row properties. Rename any property
alias or `EXTID` that uses it. `row.selected` remains the independent range selection flag
(`true` or absent). The tree-level `current` key is unchanged.

### A window's `CUSTOM` accepts more, a `DESIGN` container's is checked, and the client must match

A React component can now draw the window the forms open in and the window the messages
appear in, and a `DESIGN` container's `custom` is read by the same rules a window's has
always been read by. Three things an upgrading application can notice:

- **the client and the server must be upgraded together**. The API version went to 392
  because every window now carries what draws it, so a client of the previous version
  refuses to connect. There is no setting for this : deploy the pair;
- **a form the server used to build can now be refused**, with the message naming the
  container. Three combinations are checked when the form is built : a `custom` literal
  that is neither a React component name nor markup (a misspelled component name, which
  the browser used to draw as its own text), `tabbed` together with `custom` (the client
  drew one of the two and ignored the other, and with a `custom` property it failed in
  the browser), and a React component paired with a `custom` property. The fix is to
  write what was meant : a component name, markup, or one of `tabbed` / `custom`;
- **`WINDOW ... CUSTOM 'literal' CUSTOM property()` written in ONE statement keeps both
  halves**. It used to drop the literal, so a window drawn from a template started empty
  until the property computed its first value ; it now shows the literal from the start,
  as two statements always did. A window written this way with a COMPONENT literal beside
  a property is refused at load, because a component draws the window itself.

A template a property computes now reports a place that names nothing, in the place and
in the browser console. That changes what such a window or container shows - a message
where there used to be a blank spot - but not whether the application starts.

### Another session and a user interaction inside a transaction now fail

Two situations that used to be tolerated now raise an error
(see [issue #1726](https://github.com/lsfusion/platform/issues/1726)):

- **another session working inside a transaction** - a session doing anything on an SQL
  session that another one (typically opened earlier in the same thread) already holds a
  transaction on. Its statements run in that transaction : they see its uncommitted data
  and disappear with its rollback, while the session itself believes it is outside any
  transaction. The extreme case is an apply, which never had a transaction of its own -
  its commit was physically nothing, so the data was silently lost, and the temp tables
  it created turned into the "relation t_N does not exist" errors of
  [issue #1716](https://github.com/lsfusion/platform/issues/1716). The service operations
  that do this knowingly (database synchronization, recalculations, checks) take it on
  with the setting below, the same way an application can;
- **a user interaction inside a transaction** - a dialog, a message or an input request
  raised from a form or navigator action executed under `APPLY` (an apply event, for
  instance). It used to be an assert, that is a log line in production, while the
  transaction and its locks were held for the user think time. Interactions from the
  contexts that can process them without a user (background tasks, the scheduler, the
  external API) are unaffected.

Symptoms after the upgrade : an action that previously "worked" now fails with
`OTHER DATASESSION IN THE MIDDLE OF TRANSACTION IN THIS THREAD` or
`USER INTERACTION IN TRANSACTION`. In both cases the flow was already broken - the
changes were being lost, or the transaction was hanging on a dialog - so the fix is to
move the work or the interaction out of the transaction.

Expect more of these than the flows you know about. Both situations used to be asserts,
that is log lines in production, so they went unnoticed for as long as they existed; and
the first one is now reported for ANY operation of the other session - a read, a write,
a temp table - not only for its apply, which is simply the point where the damage used
to become visible.

When either is intended, it can be allowed for a single stack, taking the consequences
on knowingly :

```lsf
pushSetting('allowUserInteractionInTransaction', 'true');
// ... the action that interacts inside the transaction ...
popSetting('allowUserInteractionInTransaction');
```

`allowNestedTransaction` works the same way for the other session's work. Both settings
also work globally : setting them restores the previous behavior (a log line instead of
the error), which is the quickest way back if the upgrade breaks a production flow -
the places to fix are then in the assert log, under the same messages.


### Deterministic order-dependent aggregations

Order-dependent aggregations and row picks (`GROUP LAST` / `CONCAT`,
`TOP` picks, the order-sensitive `PARTITION` types, `GROUP AGGR` / `NAGGR` / `EQUAL` on
duplicate `BY` keys, assignments with extra `WHERE` parameters, the `FOR ... NEW`
numbering) now implicitly append the object order as the `ORDER` tiebreak
(see [issue #1700](https://github.com/lsfusion/platform/issues/1700)). Results that
previously depended on the SQL scan order become stable; queries with a total explicit
`ORDER` are unaffected. The compiled plans change slightly (longer aggregate / window
`ORDER BY`), and where the order was not total the picked row / concatenation order may
differ from what a particular database happened to return before - if a specific pick is
required, specify a total `ORDER` explicitly. There is no fallback setting: the previous
behavior was nondeterministic.


### Predicate push down planning changes

7.0 reworks two aspects of predicate push down planning:

- interval comparisons on keys (`a <= key`, `key <= b`) participate in the join statistics
  (key compare joins), and interval keys are sourced by an iteration instead of being
  protected by hanging-key heuristics;
- when a predicate is pushed into an aggregation, the joins that depend on the push target
  are no longer cut from the pushed condition wholesale: their depending arguments are
  virtualized (replaced with a fresh key), so the pushed condition keeps its key sources
  (see [issue #1699](https://github.com/lsfusion/platform/issues/1699)).

Both changes affect query compilation globally: complex queries (filtered aggregations over
intervals, nested aggregations, report totals and column footers) compile into different -
usually better - plans. However, on large production volumes or in rare query shapes this
may surface as:

- queries failing with the incorrect set operation error
  (`Операция над множеством некорректна`) that worked on 6.x;
- performance degradation of specific complex queries.

#### Quick fallback

The pre-7.0 planner behavior can be restored without downgrading, via `settings.properties`
(or `-D` JVM parameters):

```
settings.removeJoinCutBackwardCompatibility = true
settings.keyExprCompareJoinBackwardCompatibility = true
```

The first setting reverts the push down recursion guard to cutting the dependent joins
wholesale, the second reverts the interval comparison handling. Setting both restores the
pre-7.0 push down planning entirely. The settings can also be applied selectively to
localize which of the two changes causes a particular problem. See the
[Working parameters](https://docs.lsfusion.org/Working_parameters/) article.


### Intervals on composite index suffixes

Until now an interval condition (`prop >= a AND prop < b`) was taken into account in the join
statistics only when the property was the **first** field of some index. A property standing
later in a composite index (say `dateTime` in `INDEX device(m), dateTime(m)`) was estimated as
if it were not indexed at all, so a filter like `device(m) = value AND dateTime(m) >= from AND
dateTime(m) < to` was estimated as a full scan of the table even though the index covers it.

Such an interval is now taken into account for any field of a btree index. How much of the
index the database can actually use - which depends on the fields preceding that one being
bound - is a separate question, and it is answered where it was answered before: by the
access cost calculation, which walks the real index field by field and stops at the first
unbound one. Fields of `LIKE` / `MATCH` indexes other than the first are not affected.

Affected queries compile into different - usually better - plans; as with any statistics
change this may surface as a performance degradation of a specific complex query.

#### Quick fallback

```
settings.prefixIndexIntervalBackwardCompatibility = true
```

This one is read while the indexes are being registered at startup, so it has to be set
before the server starts.


### Ordered aggregations over nullable columns use the index

Order-dependent group operators (`GROUP LAST` / `MAX` / `CONCAT`, ordered `PARTITION`)
whose `ORDER` expression is a nullable property now emit an `ORDER BY` whose null placement
matches the index built for that column on PostgreSQL, so the aggregation is served by an
index scan instead of a full scan of the grouped partition plus a sort
(see [issue #1727](https://github.com/lsfusion/platform/issues/1727)). Results are unchanged
(the aggregation already excludes null-ordered rows); only the plan changes, and existing
databases need no reindex. On large volumes this removes full-scan/spill behavior for such
aggregations. The change is result-safe and there is no fallback setting.

### A value a call gives the web client is read by its kind, not by JS coercion

A value a call gives the web client - a property's change from a custom view, a React view, a
custom editor or renderer, the form's controller or the page's WebMCP tools, a condition's value, a
row named by its objects' values, the result of an `INTERNAL CLIENT` function written `TO` a
property - was read by JS coercion for a logical and a number: `"false"` was written to a `BOOLEAN`
as `TRUE`, `"many"`, `[]` or `NaN` to an `INTEGER` as `0` and `true` as `1`, and the text of a
`DOUBLE` or a `NUMERIC` reached the server as a string. Now a logical is `true` or `false`, its
text - `"true"` or `"false"`, in any case - or a number, `0` being `false`; a number is a number or
its text; an empty text is `NULL`. A string is a string: another value given for one failed on the
server. A value of another kind is refused with an error that names it.

What an upgrading application can notice:

- JavaScript that gave such a value now fails with `"yes" is not a logical`, `"many" is not a
  number` or `5 is not a string`. The fix is to give a value of its kind.
- A row's handle (`row.objects`) given as the value of an object property set it to `NULL` with no
  error; it is refused now. An object is given by its id.
- An `INTERNAL CLIENT` function whose result the class of its `TO` property does not read - `"yes"`
  for a `BOOLEAN` - fails the action.

### A logical given in JSON as a string or a number is read by its value

`IMPORT JSON`, the arguments of the form controller's `exec`, `eval` and `change` and the JSON
values of the form's HTTP API read a value of a logical class so: any value but `false` was `TRUE`
for a `BOOLEAN` - `"false"` and `0` among them -, and any value but `true` and the integer `1` was
`FALSE` for a `TBOOLEAN` - `"true"` and `1.0` among them. Now a string is read as an HTTP request's
is - `"true"` or `"false"`, in any case, `""` being `NULL` -, a finite number is approximated, `0`
being `FALSE` and any other number `TRUE`, and another string, an object or an array is an error.

What an upgrading application can notice:

- A JSON import whose logical field holds another text - `"Y"`, `"1"`, `"yes"` -, imported as
  `TRUE` before, fails with `'Y' is not a logical: true or false is required`. Such a field can be
  imported into a string property and converted.
- `0` and `"false"` are imported into a `BOOLEAN` as `NULL`, where they were `TRUE`.

### Versions of guava and the PostgreSQL driver are not inherited from the parent `pom.xml`

The parent `lsfusion.platform.build:logics` no longer sets the versions of `com.google.guava:guava`
and `org.postgresql:postgresql`: an application gets them, like the other libraries of the platform,
in the versions its server is built with.

What an upgrading application can notice:

- A `pom.xml` that declares one of the two without a version stops building with
  `'dependencies.dependency.version' for com.google.guava:guava:jar is missing`. The fix is to drop
  the declaration, since the server brings the library, or to give the version - the platform's own
  are `${google.guava.version}` and `${postgresql.version}`.
- A library of the application that brings a guava of its own can now decide its version, which
  `mvn dependency:tree` shows. Declaring guava with a version settles it.

### Jackson is 2.22, and a library of the application can split its versions

An application now gets the whole Jackson family in the version the platform is built with, 2.22. It
got `jackson-databind` 2.9 beside 2.15 of the rest before.

What an upgrading application can notice:

- A library of the application that brings a Jackson of its own, `jackson-datatype-jsr310` 2.18 for
  one, can decide the version of some of the family's artifacts and leave the others at 2.22. Such a
  mix can fail with a `NoSuchMethodError` or a `NoSuchFieldError` when JSON or XML is read;
  `mvn dependency:tree -Dincludes=com.fasterxml.jackson*` shows it. Importing
  `com.fasterxml.jackson:jackson-bom` 2.22.4 (`<type>pom</type>`, `<scope>import</scope>`) in the
  `dependencyManagement` of the application's `pom.xml`, before any other import, settles it, once the
  artifacts declared there have no older version of their own.

### `SELECT` drawn by `CUSTOM` gives the view all the options

The value of a property with `SELECT` and no element type, drawn by a render function - `CUSTOM` of
the property - or in the rows of an object group with `CUSTOM`, held only the options picked where
there were more than `maxInterfaceStatForValueDropdown` (`20`) of them. It now holds all the options,
however many, in every row; the ones picked have `selected`.

What an upgrading application can notice:

- A render function that takes every option it is given for a picked one shows the others too. The
  fix is to look at the option's `selected`.
- Over a class of many objects the form is opened and updated slower. `SELECT 'input'` gives the
  options picked alone, as before: written on the form for a selection of several values in the rows
  of such a group, or in the property's own declaration, with no `SELECT` on the form, for one drawn
  by a render function. `NOSELECT` gives the value with no options.
- In the group's table view a selection of several values over so many options is a drop-down list
  with check marks instead of an input.

### `EXPORT XML ATTR FROM` writes the values to attributes again

`ATTR` of an `EXPORT XML` that lists its columns after `FROM` had no effect since version 5.0: the
values were written to child tags. They are written to the attributes of the parent tag now, as
before 5.0 and as [`EXPORT`](docs/language/en/EXPORT_operator.md) says:

```
<value name="Minsk" code="MSQ" />                          now
<value><name>Minsk</name><code>MSQ</code></value>          since 5.0
```

What an upgrading application can notice:

- What reads such a file finds no child tags in it: `IMPORT XML` without `ATTR` gets `NULL` for these
  columns.
- A tag has one attribute of a name, and its value is text: of columns with the same ID only the last
  one is left, and a value that is XML itself is escaped, where it gave nested tags.

To write child tags as before, drop `ATTR` from the `EXPORT`.

### `[FILTER]` and `[ORDER]` give the rows of a filter or an order set just before them

`[FILTER f.g]` and `[ORDER f.g]` took a new filter or order of the list only after the action that
set it, or the handler of the user's change, had ended, so both went over the rows of before. Now
the two take it at once. In `ON INIT`, before the list is first read, and inside a transaction they
work as before.

What an upgrading application can notice, with no error:

- An action that sets a filter or an order - `FILTER`, `FILTERGROUP`, `ORDER` - and then reads
  `[FILTER]` or `[ORDER]` goes over the new rows, so it can change other objects than it did.
- So do the handlers `ON FILTERGROUPS`, `ON FILTERS`, `ON FILTERS PROPERTY` and `ON ORDERS`.
- A list filtered or ordered by the current object of an upper group follows that object at once too:
  after `SEEK` to an object given by its value, and in `ON CHANGE` of the object, `[FILTER]` and
  `[ORDER]` give the rows of the new object, not of the one just left.

There is no setting to go back. An action that needs the rows of before writes them to a local
property before the change. A handler runs after the change and has no way to read them.

### `EXPORT ... FROM` and `JSON FROM` name a column with no ID by its number or its property

Among several columns, one with no ID and an expression with no name was named by an internal number
of the platform, such as `propertyDraw8101`, which any change of the application could change. It is
named `expr<column number>` now, as [`EXPORT`](docs/language/en/EXPORT_operator.md) says.

The only column has the name of its property now whatever the order of the arguments is. With the
arguments repeated or not in the order of the parameters it was `value`, which JSON, and XML without
`ATTR`, write with no name:

```
exportPrice (Sku s, Store st) { EXPORT JSON FROM price(st, s); }

{"price": 5}        now, as price(s, st) gave before
5                   before
```

What reads such a file by the old name, or takes the value itself, finds neither. To have the value
itself as before, name the column: `EXPORT JSON FROM value = price(st, s)`.

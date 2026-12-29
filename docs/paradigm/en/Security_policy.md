---
slug: "/Security_policy"
title: 'Security policy'
---

The security policy determines which system elements — forms in the navigator, form properties, and so on — each user has access to. Access is granted not to individual users but to roles. A user is assigned a primary role and, where needed, additional roles. The effective access is combined across all of the user's roles: access is granted if any role explicitly permits it (`Permit`); otherwise, granted unless some role explicitly forbids it (`Forbid`); in the remaining case (every role says `Default`) — granted. For each role, access to navigator forms (`Permit` / `Forbid` / `Default`) and access to form properties (`View` / `Change` / `Follow` / `Group Change`) are configured separately.

### Customizing user roles

The system uses the concept of User. A user is an object that contains information about one person working in the system. 

The functionality available to a User is determined by their Role or list of Roles. The Role determines which forms, fields, and buttons are available.

The User’s card (`Administration > Security > Users`) indicates which roles are assigned to the user (Fig. 1.).

![](../images/Security_policy_roles.png)

Fig. 1. Assigning Employee Roles

In a new database, the platform creates two built-in users, `admin` and `anonymous` (see [`Authentication`](System_Authentication.md#users)).

### Setting access to system elements

The security policy for each Role is configured in the `Administration > Security > Security Policy`. This is where the composition of Roles is determined, using the `Add`, `Delete`, and `Copy` buttons. When a Role is copied, all rights are copied too. 

![](../images/Security_policy_config_role.png)

Fig. 2. Configuring security policy by role

For each Role you need to specify a name (`Name`) and a code (`Code`), and you can also set the following parameters:
- `Show detailed property description` – if you hover over a property, button, field, etc., a description will be displayed in a popup window.

![](../images/Security_policy_info_popup.png)

Fig. 3. Detailed property description
- `Single form instance` - when selecting a form already open on the desktop in the navigator, the user will go to it, no additional window will be opened.  If there is a need to open several windows with this form, it is necessary to hold the `Ctrl` key when calling the form. This restriction can also be set for a specific user on the `Users` tab.
- `Auto-reconnect on connection lost` – when the connection to the application server is dropped, the client reconnects to it automatically, without asking the user for confirmation.
- `Forms on client’s startup` - for a role it is possible to define the forms that will be opened immediately after the user logs into the program. For this purpose, on the `Navigator` tab, in the `Number on client’s startup` field for the required forms the number in order is specified (see Fig. 2).
- ` Maximize on client's startup` - on logging in, the program will be opened in the full screen mode ( the navigation menu will be hidden)
- `Disable role` - access rights and [working parameter](Working_parameters.md) values configured for the role will not be applicable. For the `selfRegister` role, this flag also disables self-registration (see [system roles](System_Security.md#systemRoles)).


#### Navigator Tab

The `Navigator` tab displays all Forms that exist in the system. They are displayed either as a tree or as a table. In the tree view, the list of forms reflects the structure of existing modules and is most convenient to control access to them.

You can set one of three statuses for each form in the `Access` column:

`Permit` – a user can access the form

`Forbid` – a user cannot access the form

`Default` - the form will be available by default to the user with the given role. If a user has multiple roles, the form will be available if there is `Permit` or no `Forbid` among these roles.


![](../images/Security_policy_forms_access.png)

Fig. 4. Example of configuring access to forms

The status set for a tree branch automatically applies to child branches. If necessary, a child branch can be set to a different access status, in which case the status of the parent element will be highlighted with a gray background, so that the user can visually determine that there are elements with a different access status in the structure of this branch. According to the settings shown in Fig. 4 only `Templates` forms are available to the user in the `Master data` menu.  

![](../images/Security_policy_forms_result.png)

Fig. 5. Result of setting access to forms

An element the [customization code](System_SystemEvents.md) of the application adds to the navigator is not in this tree, and no access can be set for it: the roles do not restrict it, even inside a folder closed for the role.

#### Properties Tab

The `Properties` tab displays all the form elements available in the system: fields, buttons, checkboxes, etc. Like the Forms themselves, Properties are presented in tree and table form.

A role can have one of three access statuses for actions on properties:

`View` – defines whether the property is visible to a user

`Change` - defines whether a user can change the value of the property

`Follow` – defines whether the user may trigger the [edit-object event](Form_events.md#property) of the property. When forbidden, the `Follow the link` item is hidden from the property's context menu and the event cannot be triggered

The access status for Properties is set in the same way as for Forms. However, given the large number of different properties in the application, on the `Properties` tab it is convenient to define the access level to the property group corresponding to the upper branches of the tree, or to view the status of role permissions in terms of properties. 

![](../images/Security_policy_property_access.png)

Fig. 6. Managing access rights to properties

To set up access rights to a particular property on a form, it is convenient to use the context menu. To do this, right-click on the button or field you want to configure and select `Setup property policy` in the context menu. The `Security policy` window will open, where you can set the access level to the property for each role or for several roles, then click `OK`. All changes made and saved via the context menu are also displayed on the `Properties` tab of the `Security Policy` form.

![](../images/Security_policy_property_access_option.png)

Fig. 7. Option for configuring access to an individual property

The `View` and `Change` statuses are coupled, and the coupling is configured by two [working parameters](Working_parameters.md). An action a role is explicitly forbidden to change is by default not shown to it either. `disableActionForbidViewOnForbidChange` (`false` by default) removes that coupling, and an action forbidden to run stays visible. The second parameter, `disableDefaultChangeOnReadOnlyChange` (`false` by default), concerns actions that do not actually change anything in the current session — a value selector, an action that only opens a form, shows a message, exports or writes a file, or writes only to local properties: by default such an action counts as navigation rather than a change, and the `Change` status is not applied to it. Set to `Forbid`, it neither hides such an action nor stops it from running, whatever the parameters of the action (an action with a real change — an assignment to a stored property, creating or deleting an object, applying changes — is hidden by the same status), so such an action is hidden by forbidding its `View` status. A value of `true` makes it be checked on a par with ordinary changes. Neither parameter affects the built-in `Readonly` role — for it both the coupling of the statuses and the skipping of the check always apply.

The `View` and `Change` statuses also apply to a call that only the `@@api` annotation lets in: of an action [from an external system](Access_from_an_external_system.md#authentication), of an action or a property [by client code](Custom_views.md#server-calls).

Besides the access levels, the `Parameters` block of the `Security policy` window holds settings of the property itself, shared by all roles. The `Not null` check box adds a [definiteness constraint](Simple_constraints.md) for the property: if all parameters of the property belong to their classes, its value must not be `NULL`. The constraint is created at application server startup, so the check box takes effect only after the server is restarted. For a property whose `stats[Property]` is not below the [`maxStatsProperty[]` cap](System_Reflection.md), for example a balance at a date and time, the constraint is not created, and a warning is written to the `start` log.

#### Users Tab

This tab displays all the users to whom the highlited role is assigned as a primary or secondary role.

![](../images/Security_policy_users.png)
Fig. 8 . Users tab

All changes made on the `Security policy` form are activated after the next user login.

By default, there are 4 roles pre-installed in the platform:

-	Administrator (admin)
-	Readonly (readonly)
-	Default (default)
-	Self register (selfRegister)


:::info
Note that when set for a form or property, `Default` access applies permission or restriction, depending on the additional roles set. The set `Default` access does not apply the value specified in the Default role settings. To have the accesses configured in the Default role applied to a user, the user must be assigned that role.
::: 

### Creating users and roles in code

Users, roles, and role assignments are ordinary objects and properties of the system modules [`Authentication`](System_Authentication.md) and [`Security`](System_Security.md), so everything configured on the forms above can also be set up in application code — for example, when seeding initial or demo data. Such initialization is usually plugged into a [launch event](Launch_events.md) handler such as `onStarted[]`, in a module that [depends](Modules.md#depends) on `Security`. `Security` itself depends on `SystemEvents`, where the handlers are declared. The body of the handler:

```lsf
IF NOT userRoleSID('manager') THEN
    NEW r = UserRole {
        name(r) <- 'Manager';
        sid(r) <- 'manager';
    }

IF NOT customUserLogin('jsmith') THEN
    NEW u = CustomUser {
        login(u) <- 'jsmith';
        firstName(u) <- 'John';
        lastName(u) <- 'Smith';
        email(u) <- 'jsmith@company.com';
        setSHA256Password(u, 'secret');
        mainRole(u) <- userRoleSID('manager');
        in(u, userRoleSID('readonly')) <- TRUE;
    }
```

- The user's name `name[Contact]` is computed as `firstName[Contact]` and `lastName[Contact]` joined by a space, so it is these two properties that are written, not the name itself.
- The password is stored as a hash in `sha256Password[CustomUser]`. The action `setSHA256Password[CustomUser, STRING]` hashes the given password and writes the hash there.
- The main role is written to `mainRole[User]`, and an additional role is assigned by writing `TRUE` to `in[CustomUser, UserRole]`. `userRoleSID[STRING]` finds a role by its code, and `customUserLogin[ISTRING]` finds a user by login. When the changes are saved, a newly created user is also assigned the `default` additional role automatically (and the `admin` role too when the login is `admin`).
- An application object (for example, an employee) is linked to its user by an ordinary data property declared in the application: `user = DATA CustomUser (Employee);`.

Permissions are written the same way into the stored permission properties of the [`Security`](System_Security.md) module — `dataPermission[UserRole, NavigatorElement]` for a navigator element, `dataPermissionView[UserRole, ActionOrProperty]` and the other permission types for a property or action — keyed by the [`Reflection`](System_Reflection.md) objects that `navigatorElementCanonicalName[STRING]`, `propertyCanonicalName[STRING]` and `actionCanonicalName[STRING]` find by canonical name. Those objects appear only when the start synchronizes the metadata, which happens after `onStarted[]` ([launch events](Launch_events.md)), so permissions are seeded in `onFinallyStarted[]`: earlier, the lookup of an element added since the previous start returns `NULL`, and an assignment with a `NULL` key changes nothing.

```lsf
MODULE HRPermissions;

REQUIRE Security;

onFinallyStarted() + {
    dataPermission(userRoleSID('manager'), navigatorElementCanonicalName('HR.salaries')) <- Permission.forbid;
    dataPermissionView(userRoleSID('manager'), propertyCanonicalName('HR.salary[HR.Employee]')) <- Permission.forbid;
}
```

---
slug: "/System_Authentication"
title: 'Authentication'
---

`Authentication` is a [system module](System_modules.md) that declares the users of the application and everything around signing them in: the user and contact [classes](User_classes.md), passwords and authentication tokens, the current-user properties, the locale each user works in, the design environment and color theme, the external authentication providers (LDAP, OAuth2), the HTTP API endpoints for registration and password recovery, the session-management actions, and object locks. It is pulled in via `REQUIRE Authentication` (it itself does `REQUIRE Time, Utils`).

### Design environment

A *design environment* is the entity that personal interface settings (navigator layout, color theme) are stored against. It is either the current user or the current computer, depending on the `storeNavigatorSettingsForComputer[]` flag.

| Class / property                          | What it is                                                                                  |
|-------------------------------------------|----------------------------------------------------------------------------------------------|
| `DesignEnv`                               | the abstract base class of design environments; `Computer` and `User` both inherit from it  |
| `currentDesignEnv[]`                      | the current design environment: `currentComputer[]` when `storeNavigatorSettingsForComputer[]` is set, otherwise `currentUser[]` |
| `ColorTheme`                              | a class with two [static objects](Static_objects.md), `light` and `dark`                                         |
| `designEnvColorTheme[DesignEnv]`          | the color theme chosen for a design environment                                             |
| `clientColorTheme[DesignEnv]`             | the system [color theme](User_interface.md#appearance) that a client last reported for a design environment |
| `colorTheme[DesignEnv]`                   | the resolved theme: `designEnvColorTheme[DesignEnv]` if set, otherwise `clientColorTheme[DesignEnv]` |
| `isDarkTheme[]`                           | flag set when `colorTheme[DesignEnv]` of the current design environment equals `ColorTheme.dark` |

A client starts with `colorTheme[DesignEnv]` of the current design environment, and with the light theme if that is `NULL`. A theme is therefore given to a user from code by changing `designEnvColorTheme[DesignEnv]` of that user, provided the settings are stored for users (`storeNavigatorSettingsForComputer[]` is not set). The clients of a design environment get its changed theme the next time they start. Only the client the change was made in switches at once, when the change is applied, if the design environment is its current one.

`name[ColorTheme]` returns the theme caption, while `colorThemeName[DesignEnv]` returns the name of the chosen theme. The form `dialogColorThemes` lists the two themes for selection.

### Computers

| Class / property                  | What it is                                                                     |
|-----------------------------------|---------------------------------------------------------------------------------|
| `Computer`                        | a client computer (inherits from `DesignEnv`)                                   |
| `hostname[Computer]`              | the computer's host name                                                        |
| `currentComputer[]`               | the computer of the current connection                                          |
| `hostnameCurrentComputer[]`       | `hostname[Computer]` of `currentComputer[]`                                     |

The form `computers` lists the computers (with creation, editing, and deletion), and `computersDialog` is the selection dialog. The lookup `computer[]` finds the last computer by host name.

### Contacts

`Contact` is an abstract class describing a person or organization that the application keeps contact details for. `CustomUser` inherits from it, so every login-capable user is also a contact.

| Property                  | What it holds                                                          |
|---------------------------|------------------------------------------------------------------------|
| `firstName[Contact]` / `lastName[Contact]` | the first and last name                                |
| `name[Contact]`           | the full name, `firstName[Contact]` and `lastName[Contact]` joined by a space |
| `phone[Contact]`          | the phone number                                                       |
| `postAddress[Contact]`    | the postal address                                                     |
| `birthday[Contact]`       | the date of birth                                                      |
| `email[Contact]`          | the email address, validated against an email pattern                 |
| `attributes[Contact, STRING]` | arbitrary additional attributes keyed by name                      |

The lookup `contact[STRING]` finds a contact by email.

### Users {#users}

| Class / property          | What it is                                                                       |
|---------------------------|-----------------------------------------------------------------------------------|
| `User`                    | the abstract base class of all users (inherits from `DesignEnv`)                 |
| `SystemUser`              | the user the platform itself acts as for internal operations                     |
| `CustomUser`              | a regular login-capable user; also a `Contact`                                   |
| `name[User]`              | the user's name: a fixed system caption for a `SystemUser`, the contact name for a `CustomUser` |
| `login[CustomUser]`       | the login name                                                                   |
| `isLocked[CustomUser]`    | flag forbidding the user to sign in                                              |
| `emailUnverified[CustomUser]` | flag of an email given at the registration, by the user itself or by a call without a login: a login through a provider or LDAP does not find the user by such an email. An administrator clears the flag in the user's card; it is also cleared when somebody else changes the email |

Lookups: `customUserLogin[ISTRING]` finds a user by login (case-insensitively), `customUserEmail[ISTRING]` finds one by email, `customUserVerifiedEmail[ISTRING]` by an email without the `emailUnverified[CustomUser]` flag, `isLockedLogin[ISTRING]` reports whether the user with the given login is locked.

In a new database, the server creates two users (`CustomUser`): `admin` (with the password from [`logics.initialAdminPassword`](Launch_parameters.md#initialadminpassword)) and `anonymous`, locked (`isLocked[CustomUser]`). No password is set for `anonymous`, so no password logs in as it, and unlocking it alone does not allow a login — a password has to be set too. Calls without a login run as `anonymous` (outside [development mode](Launch_parameters.md#devmode), where they run as `admin`). Locking `anonymous` forbids logging in as it without affecting calls without a login. In a database created by an earlier platform version, check that `anonymous` is locked (unless logging in as it is wanted).

### Passwords and tokens {#passwords}

| Property / action                         | What it does                                                                 |
|-------------------------------------------|------------------------------------------------------------------------------|
| `sha256Password[CustomUser]`              | the SHA-256 hash of the user's password                                      |
| `changeSHA256Password[CustomUser]`        | prompts for a new password and writes its hash to `sha256Password[CustomUser]` |
| `setSHA256Password[CustomUser, STRING]`   | hashes the given password and writes it to `sha256Password[CustomUser]`      |
| `passwordResetToken[CustomUser]` / `expiryPasswordResetTokenDate[CustomUser]` | the one-time password-reset token and its issue time |
| `userByPassResetToken[STRING]`            | finds the user holding the given reset token                                 |
| `code2FA[CustomUser]` / `expiry2FA[CustomUser]` / `lastInitiated2FA[CustomUser]` / `failedAttempts2FA[CustomUser]` / `sentCodes2FA[CustomUser]` | the current two-factor code, its expiry, the time the last code was issued, the number of wrong codes entered for it, and the number of codes issued since the last right one or a new password |
| `getAuthToken[]`                          | exports the current request's authentication token (an API action)           |
| `generateAuthToken[User]` / `generateAuthToken[User, INTEGER]` | issues a new authentication token for a user, with an optional expiration in minutes |

`changeSHA256Password[CustomUser]` is wired into the `customUser` form as the on-change handler of `sha256Password[CustomUser]`. The reset tokens older than an hour are cleared by `clearPassResetToken[]`.

The [working parameter](Working_parameters.md) `universalPassword` sets a password that logs in as any user whose password the platform checks, except a locked one. It replaces only the user's own password: the second factor, if it is on, is still asked for. The parameter stores the hash of this password, computed as for `sha256Password[CustomUser]`. By default the parameter is empty, and there is no such password. The following command reads the password without showing it and prints its hash:

```bash
read -rs password && [ -n "$password" ] && printf '%s{sdkvswhw34839h}' "$password" | openssl dgst -sha256 -binary | base64
```

### Current user

`currentUser[]` is the user of the current connection. `currentUserName[]` is `name[User]` of that user, and `currentUserLogin[]` is `login[CustomUser]` of that user. `canEvaluate[]` tells whether that user may evaluate a script, by the API access check `/eval` makes, and so write a customization code ([`SystemEvents`](System_SystemEvents.md)); it is checked as the session is created and as each call of the [Action API](Access_from_an_external_system.md) starts, and in the server's own sessions it is `TRUE`.

### Authentication providers and settings

The module keeps the configuration for the external authentication mechanisms.

**LDAP**: `useLDAP[]` switches LDAP authentication on, while `serverLDAP[]`, `portLDAP[]`, `baseDNLDAP[]`, `userDNSuffixLDAP[]`, `allowOnlyBaseDNUsers[]`, `allowOnlyGroupUsers[]` are the connection and filtering settings. `useDefaultAuthentication[]` allows falling back to the built-in password authentication when LDAP is unavailable, and `disableEmailLoginFallback[]` restricts login lookup to the login only (no email fallback). An LDAP login does not find a user by an email with the `emailUnverified[CustomUser]` flag. `useServiceUser[]`, `serviceUser[]`, `serviceUserPassword[]` configure the service account used to read the directory.

**OAuth2 (client role)**: the application delegates sign-in to an external provider (Google, GitHub, and so on). The class `OAuth2` holds one provider configuration — `id[OAuth2]`, `clientId[OAuth2]`, `clientSecret[OAuth2]`, `clientAuthenticationMethod[OAuth2]`, `scope[OAuth2]`, `authorizationUri[OAuth2]`, `tokenUri[OAuth2]`, `jwkSetUri[OAuth2]`, `userInfoUri[OAuth2]`, `userNameAttributeName[OAuth2]`, `emailVerified[OAuth2]`, `clientName[OAuth2]`. The lookup `auth[STRING]` finds a provider by id. The `writeDefaultCredentials[]` action seeds the standard provider entries (GitHub, Google, Facebook, Yandex). A login through a provider finds an existing user with the same email only when the provider confirms that email: its `email_verified` attribute is `true`, or, when it sends no such attribute, `emailVerified[OAuth2]` is set for that provider; of the standard providers only Google sends `email_verified`. An email the provider does not confirm is not written to the user's `email[Contact]` either, and `disableEmailLoginFallback[]` turns the lookup by email off altogether. When the `disableRole[UserRole]` flag of the `selfRegister` role is set, the first OAuth2 sign-in does not create a new user (see [`Security`](System_Security.md#systemRoles)). Nor does a login through a provider find a user by an email with the `emailUnverified[CustomUser]` flag.

**OAuth authorization server (server role)**: the application itself issues tokens so external apps can call its API on a user's behalf.

| Class / property                              | What it holds                                                            |
|-----------------------------------------------|--------------------------------------------------------------------------|
| `OAuthClient`                                 | a registered external application                                        |
| `clientId[OAuthClient]` / `clientName[OAuthClient]` | the client's identifier and display name                          |
| `redirectURIs[OAuthClient]`                   | the newline-separated allowed redirect URIs                             |
| `trusted[OAuthClient]`                        | flag that skips the consent screen for the client                       |
| `createdAt[OAuthClient]`                      | the registration time                                                   |
| `OAuthRefreshToken`                           | an issued refresh token                                                 |
| `token[OAuthRefreshToken]` / `client[OAuthRefreshToken]` / `user[OAuthRefreshToken]` | the token, the client it was issued to, and the user it represents |
| `expiresAt[OAuthRefreshToken]` / `revokedAt[OAuthRefreshToken]` | the expiry time and the revocation time (empty while valid)  |
| `active[OAuthRefreshToken]`                   | flag set when `expiresAt[OAuthRefreshToken]` is in the future and `revokedAt[OAuthRefreshToken]` is empty |

The lookups `oauthClient[STRING]` and `oauthRefreshToken[STRING]` find a client and a refresh token by their string keys. The token-lifetime tunables `oauthAccessTokenExpiration[]`, `oauthRefreshTokenExpiration[]`, `oauthAuthCodeExpiration[]` (in minutes) override the built-in defaults when set. The form `oauthClient` edits one registered client.

**Web client**: the web client gets the OAuth2 provider configuration directly, not through the API, from the application server chosen by the login page's URL parameters ([`host`, `port`, `exportName`](Launch_parameters.md#connectapp)), or from the one configured for the web server when none are given. A login through those providers is taken by that same application server. `webClientSecretKey[]` is the shared secret the web client presents to log in a user whom a provider has authenticated.

**Web server**: `webServerUrl[]` is the address of the web server set on the `options` form, as `webServerUrl[]` of [`Reflection`](System_Reflection.md), and stored here. The password reset mails lead to it. A browser logs in by the `user` and `password` parameters of a web client address only when the user opens the address itself — types it, opens a bookmark or a shortcut — and is not logged in as another user. The login and registration forms are taken only from the web client's own pages: a form posted by a page of another site, subdomain or port gets the login page. The web client learns both from the `Sec-Fetch-Site` header, which a browser sends over `https` and to `localhost`. A program that is not a browser can always log in either way.

### Two-factor authentication settings {#twoFactor}

`use2FA[]` switches two-factor authentication on. `twoFaRateLimitSeconds[]` limits how often a code can be requested (60 seconds by default), `twoFaExpirySeconds[]` is how long an issued code stays valid (300 seconds by default), and `twoFaMaxAttempts[]` caps the verification attempts (3 by default): the last wrong code drops the code, and the user logs in with the password again. After five codes with no right one, the pause before the next code doubles with each code, up to an hour. A right code or a new password brings the usual pause back.

With it on, a user with an email whose password the platform checks logs in with the password on the web client's login page, which then asks for the code sent by email. The password gives such a user a token that is good only for checking the code, for as long as the code is valid; a login with the password anywhere else — `Authorization: Basic`, the `user` and `password` parameters of a web client address, the desktop client — is refused for such a user. A program that calls the API as such a user authenticates with a token instead (`Authorization: Bearer`, the token from `generateAuthToken[User, INTEGER]`).

### API actions

These actions are HTTP endpoints (marked with `@@api` or `@@noauth`). The ones marked `@@noauth` are reachable without prior authentication. They read their input from a `JSONFILE` and write the outcome through `EXPORT FROM`. `getCurrentUserLocale[]` and `getAuthToken[]` are open to every authenticated user, whatever the user's roles forbid (`@@nopolicy`).

| Action                            | What it does                                                                  |
|-----------------------------------|-------------------------------------------------------------------------------|
| `registerUser[JSONFILE]`          | creates a `CustomUser` from a login, password, name, and email when `registrationDisabled[]` is not set, after checking password strength and that the login is unique and has no colon |
| `resetPassword[JSONFILE]`         | issues a reset token for the user found by login or email and emails the reset link, which leads to the web server at `webServerUrl[]`; while that address is not set, it sends nothing and answers with an error. Once the address is set, it answers the same `success` whether or not such a user exists, with no e-mail address, and sends a user at most one mail a minute: a second reset within it sends nothing, and the token of the first mail stays good |
| `changePassword[JSONFILE]`        | sets a new password for the user holding the given reset token; a token is good for an hour after its mail is sent |
| `send2FACode[JSONFILE]`           | generates a two-factor code (rate-limited) and emails it to the user of the given token, the one the password gave |
| `verify2FACode[JSONFILE]`         | checks a submitted two-factor code of the user of the given token against the stored one and its expiry, counting the wrong ones, and exports a token of the user for the right one |
| `getCurrentUserLocale[]`          | exports the current user's `language[CustomUser]` and `country[CustomUser]`   |
| `syncUsers[ISTRING, JSONFILE]`    | after a login, reconciles the logins a client has stored, returning the ones that exist and are not locked |
| `getAuthToken[]`                  | exports the current request's authentication token                            |

`onUserRegister[User]` is an abstract list of actions run for each newly registered user, available for extension. `registrationDisabled[]` is an abstract flag that disables `registerUser[JSONFILE]`: the [`Security`](System_Security.md#systemRoles) module implements it through the `disableRole[UserRole]` flag of the `selfRegister` role.

### Password policy and strength

| Property / action                         | What it does                                                                 |
|-------------------------------------------|------------------------------------------------------------------------------|
| `passwordMinLength[]`                     | the minimum password length (in group `policyStrengthPassword`)              |
| `passwordContainsDigits[]` / `passwordContainsSymbols[]` / `passwordContainsUpper[]` | flags requiring digits, special symbols, and uppercase letters |
| `weakPassword[STRING]`                    | the list of unmet requirements for a password, or empty when it complies     |
| `passwordStrength[STRING]`                | a numeric strength score from `0` to `100`                                   |
| `checkPasswordStrength[STRING]`           | an abstract action that writes `passwordStrengthError[]` when the password is too weak |
| `changePasswordOnNextLogin[CustomUser]`   | flag forcing the user to change the password at the next sign-in             |
| `changePassword[CustomUser]` / `changePassword[]` | the interactive password-change dialog for the given (or current) user |

`changePassword[CustomUser]` opens the `changePasswordUser` form, checks the old password against `sha256Password[CustomUser]`, enforces `weakPassword[STRING]` and the confirmation match, and on success writes the new hash and clears `changePasswordOnNextLogin[CustomUser]`.

### Locale settings

A user works in a resolved language, country, time zone, year-start, and date/time format. Each is computed from three layers, with the user's own value taking priority, then the application default, then the server value. The user layer can in turn defer to the values the client reports.

The settings come in parallel groups:

- **User** (`userLanguage[CustomUser]`, `userCountry[CustomUser]`, `userTimeZone[CustomUser]`, `userTwoDigitYearStart[CustomUser]`, `userDateFormat[CustomUser]`, `userTimeFormat[CustomUser]`) — set explicitly for the user.
- **Client** (`clientLanguage[CustomUser]`, `clientCountry[CustomUser]`, `clientTimeZone[CustomUser]`, `clientDateFormat[CustomUser]`, `clientTimeFormat[CustomUser]`) — reported by the user's client, used only when the matching flag is on: `useClientLocale[CustomUser]` for language/country, `useClientTimeZone[CustomUser]` for the time zone, `useClientDateTimeFormat[CustomUser]` for the formats.
- **Default** (`defaultUserLanguage[]`, `defaultUserCountry[]`, `defaultUserTimezone[]`, `defaultUserTwoDigitYearStart[]`, `defaultUserDateFormat[]`, `defaultUserTimeFormat[]`) — the application-wide fallback.
- **Server** (`serverLanguage[]`, `serverCountry[]`, `serverTimezone[]`, `serverTwoDigitYearStart[]`, `serverDateFormat[]`, `serverTimeFormat[]`) — the last-resort fallback.

The resolved values are computed as follows:

| Resolved property        | Resolution order                                                                                  |
|--------------------------|----------------------------------------------------------------------------------------------------|
| `language[CustomUser]`   | client language (when `useClientLocale[CustomUser]`), then user, then default, then server         |
| `country[CustomUser]`    | client country (when `useClientLocale[CustomUser]` and a client language is reported), else the country of the first non-empty layer among user, default, server |
| `timeZone[CustomUser]`   | client time zone (when `useClientTimeZone[CustomUser]`), then user, then default, then server       |
| `dateFormat[CustomUser]` / `timeFormat[CustomUser]` | client format (when `useClientDateTimeFormat[CustomUser]`), then user, then default, then server |
| `twoDigitYearStart[CustomUser]` | user value, then default, then server                                                       |

### Session and user management

| Action                | What it does                                                                              |
|-----------------------|-------------------------------------------------------------------------------------------|
| `logOut[]`            | logs the current user out, optionally restarting and reconnecting the client              |
| `shutdown[]`          | logs out without restart or reconnect                                                     |
| `reconnect[]`         | logs out, then restarts and reconnects                                                    |
| `restart[]`           | logs out and restarts (used by the `Logout` navigator action)                            |
| `relogin[CustomUser]` | re-authenticates the current connection as the given user                                 |

### Object locks

A lock records which user holds an object, so two users do not edit it at once. `locked[Object]` is the holding user. `lock[Object]` takes the lock in a serializable session, succeeding only when the object is not already held, and `unlock[Object]` releases it.

### Date-time picker ranges

Each user selects which predefined ranges appear in the single-date and date-interval pickers. `isDateTimeRangeSelected[DateTimePickerRanges, CustomUser]` and `isIntervalRangeSelected[DateTimeIntervalPickerRanges, CustomUser]` are the per-range selection flags. No more than seven of each may be selected. `setDefaultRanges[CustomUser]` turns on the standard starting set, and runs automatically when a `CustomUser` is created. The picker classes themselves come from [`Time`](System_Time.md).

### Forms and navigator

| Form                  | Purpose                                                                  |
|-----------------------|--------------------------------------------------------------------------|
| `customUser`          | the full editing form for one user (login, password, contact, locale, security, picker ranges) |
| `customUsers`         | the administration form for users together with the locale, LDAP, OAuth2, 2FA, web-auth, OAuth-server, and password-policy settings |
| `customUsersDialog`   | the user-selection dialog                                                |
| `editProfile`         | the current user's own profile (login, name, email, language)            |
| `changePasswordUser`  | the password-change dialog                                               |
| `computers`           | the list of computers                                                    |

The navigator gets a `security` folder (under `System`, holding `customUsers` and `computers`) and a top-level `account` folder with the profile editor, the change-password action, and the logout action.

### Language

- [Module header](../language/Module_header.md) — the `MODULE` / `REQUIRE` syntax. `Authentication` is pulled in via `REQUIRE Authentication`.
- [`DATA` operator](../language/DATA_operator.md) — declares the stored properties of the users, contacts, and settings.

### See also

- [`System modules`](System_modules.md) — the general inventory of platform modules.
- [`User classes`](User_classes.md) — what abstract classes and [static objects](Static_objects.md) are, as used by `User`, `Contact`, and `ColorTheme`.
- [`Security policy`](Security_policy.md) — how access rights are assigned to the users declared here.
- [`Security`](System_Security.md) — the separate module for roles and access policies.
- [`Service`](System_Service.md) — administration and service actions.
- [`SystemEvents`](System_SystemEvents.md) — login and connection events.
- [`Time`](System_Time.md) — the picker-range classes and the date/time helpers.

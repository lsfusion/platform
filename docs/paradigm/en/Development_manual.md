---
slug: "/Development_manual"
title: 'For development'
---


:::info
To install the application server, IDE, and client, Java version 8u272 or later must first be installed on the computer.
:::


:::info
For the application server to work, it must have access to the PostgreSQL database management server of at least version 9.6. The PostgreSQL server must accept connections using password authentication by the md5 or trust method. You can configure authorization by editing the `pg_hba.conf` file, as described in the PostgreSQL [documentation](http://www.postgresql.org/docs/9.2/static/auth-pg-hba-conf.html).
:::

### Installing the IDE Plugin


:::info
To install the plug-in, IntelliJ IDEA version 2025.2 or higher must be installed on the computer.
:::

<iframe width="245px" height="48px" src="https://plugins.jetbrains.com/embeddable/install/7601"></iframe>

### Installing an application server via IDE

-   When [creating a new lsFusion project](IDE.md#newproject) click the `Download` button opposed to the `lsFusion library`: IDEA automatically downloads the JAR file of the latest (non-beta) version of the lsFusion server from the [central server](https://download.lsfusion.org/java/) and installs this file as a dependency of this project (or rather, as its only module: `File > Project Structure > Modules > project name > Dependencies tab`). Also, if necessary, you can download another version of the server (different from the latest) or select a previously downloaded server JAR file on the local disk.  


:::info
Note that IDEA remembers the downloaded/specified application server file in its settings and automatically sets it when creating other lsFusion projects. 
:::

### Install desktop client

-   After the server starts, in the start log one of the last lines will be a line with a link to the JNLP file (for example, https://download.lsfusion.org/java/lsfusion-client-6.2.jnlp), which when run will automatically install the client using Java Web Start technology.
-   In Maven projects the desktop client can also be [started directly from the IDE](#mavenclient).

### Install Web Client

- Install [Apache Tomcat](https://tomcat.apache.org/download-90.cgi) version 9.
- Add `--add-opens=java.base/java.util=ALL-UNNAMED` to the Apache Tomcat startup parameters if Java version higher than 11 is used.
- Download [web-client](https://download.lsfusion.org/java/lsfusion-client-6.2.war) of lsFusion platform.
- Place the war file in Apache Tomcat webapps folder, for example, with the name lsfusion.war.
- The web client will be available at http://localhost:8080/lsfusion.

## Installation in existing Java projects

### Installing an application server via IDE {#existingide}

-   Download the `lsfusion-server-<version>.jar` file of the required version (for example, `lsfusion-server-6.2.jar`) from the [central server](https://download.lsfusion.org/java/) to the folder of the required project module (we will call this folder `$FUSION_DIR$`).
-   If the database server is located on another computer, and if authorization is enabled on the database server (for example, for Postgres, using the md5 method and if the postgres password is not empty), set the [database server connection parameters](Launch_parameters.md#connectdb) (e.g., by creating a startup [settings file](Launch_parameters.md#filesettings) in the project folder)
-   Add the downloaded file as a dependency of the required project module (`File > Project Structure > Modules > module name > Dependencies tab > +`) 
-   Create a [startup configuration](IDE.md#configuration) (when creating a new lsFusion project, this and the upper two sections are done automatically). If the platform is loaded as a library, instead of creating a configuration you can use a Spring bean with the `logicsInstance` ID from the `lsfusion.xml` configuration file, and its `start()` and `stop()` methods, responsible for starting and stopping the application server, respectively.


:::info
For an existing maven project, server installation and loading can (and should) be done differently (see below). 
:::

### Installing the application server via Maven (only for Maven projects) {#maven}

-   Register in `pom.xml` or as parent `lsfusion.platform.build:logics`, or as dependency `lsfusion.platform:server` (at present these artifacts are not in the central repository, and so the path to the lsFusion repository must be specified additionally). For example:
    ```xml
    <repositories>
        <repository>
            <id>lsfusion</id>
            <name>lsFusion Public Repository</name>
            <url>https://repo.lsfusion.org</url>
        </repository>
    </repositories>

    <parent>
        <groupId>lsfusion.platform.build</groupId>
        <artifactId>logics</artifactId>
        <version>6.2</version>
    </parent>
    ```
    The first option (with parent) is good in that:

    -   Maven will automatically configure an uber-jar assembly (i.e., a single file containing all the project files). You can start this assembly using maven profile `assemble` - when this profile is activated, an additional JAR file, `lsfusion-server-<project version>.jar` in the `target` folder, is generated in the package phase, containing not only the project files, but also the files of all the project dependencies. The generated jar file will not contain only the application server files. This is useful in cases where the application server is installed separately from the application itself (for example, using [automatic installation](Execution_auto.md)), and it is undesirable to include the application server in the resulting uber-jar. Such a jar file does not start on its own: its manifest names the main class of the application server, which is not in it, so `java -jar` fails with `Could not find or load main class lsfusion.server.logics.BusinessLogicsBootstrap`. It is started [with the jar file of the application server on the classpath](Execution_manual.md#command) or placed into the classpath of an [installed server](Execution_auto.md). In addition to `assemble`, the platform also supports the maven profile `embed-server`, which, when activated (along with `assemble`), will also include application server files when generating that jar file (example command: `mvn package -P assemble,embed-server`).


    -   Maven and IDE will automatically determine the source and resources directories (for example, `src/main/lsfusion` is the default)

    -   Maven will automatically configure weaving of the application server aspects. However, this is only rarely necessary - if the project has application RMI servers (that is, objects inheriting `lsfusion.interop.server.RmiServerInterface`, which are accessed remotely via RMI), or various system annotations of the application server are used (for example, `lsfusion.server.base.caches.IdentityLazy` for caching execution results).

    In the second case, all of the above must be manually configured directly by the developer.

    As for other projects not created using the operation for creating a new lsFusion project, for a maven project you must manually create a [settings file](Launch_parameters.md#filesettings) and a [startup configuration](IDE.md#configuration) (or, if the platform needs to be loaded as a library, use a [special Spring bean](#existingide))

### Checking the logic via Maven (only for Maven projects with parent `logics`) {#mavendryrun}

If `lsfusion.platform.build:logics` is registered as parent, the logic of the project can be checked without connecting to a database. To do this, run the command in the folder of the project module:

```bash
mvn compile exec:exec@dry-run
```

The command compiles the Java classes of the project and starts the application server with the `dryRun` [parameter](Working_parameters.md) and the [settings](Launch_parameters.md#filesettings) from this folder. Additional [Java startup parameters](Launch_parameters.md#appjava) of the server are passed via the `dryRun.args` property, for example `-DdryRun.args=-Dlogics.topModule=MyModule`. If errors are found in the logic, they are written to the log and the command fails.

The logic is checked on the platform version specified in `pom.xml`. If the `assemble` profile of the project sets another version (of the `lsfusion.platform:api` and `lsfusion.platform:server` dependencies), the logic is checked on that version when the profile is activated. This is needed when the project is developed on one version of the platform and delivered for another:

```bash
mvn compile exec:exec@dry-run -P assemble
```

In the IDE this command (without `mvn`) is set in a Maven startup configuration. If the project depends on other modules opened in the IDE, `Resolve Workspace artifacts` must be turned on in the configuration, otherwise they are taken from the local Maven repository.

### Running the desktop client via Maven (only for Maven projects with parent `logics`) {#mavenclient}

If `lsfusion.platform.build:logics` is registered as parent, the desktop client can be started directly from the IDE using the maven profile `exec-client`. The client of the same platform version as the one specified in `pom.xml` is taken as a Maven dependency, so it does not need to be downloaded and installed separately.

-   Create a Maven startup configuration (`Run > Edit Configurations > + > Maven`):
    -   `Working directory` - the folder of the project module
    -   `Command line`:
        ```
        antrun:run --non-recursive -Dlsfusion.client.hostname=localhost -Dlsfusion.client.hostport=7652
        ```
    -   `Profiles` - `exec-client`
    -   `JRE` (in the `Java` section) - the Java the client will be started with

    The client is started by Maven in a separate Java process, so starting this configuration in Debug mode debugs Maven, not the client.
-   The client is configured with system properties in the `Command line`:

    |Property|Description|
    |---|---|
    |`lsfusion.client.hostname`|Application server host|
    |`lsfusion.client.hostport`|Application server port (usually `7652`), must be set together with `lsfusion.client.hostname`|
    |`lsfusion.client.exportname`|Export name of the application server (`default` by default)|
    |`lsfusion.client.user`, `lsfusion.client.password`|Login and password the client logs in with without the authorization dialog if `lsfusion.client.hostname` is also set (the dialog is shown only if authentication fails)|
    |`lsfusion.client.autologin`|If `true`, the client connects anonymously without the authorization dialog. Anonymous access to the UI must be enabled on the server (`enableUI` [parameter](Working_parameters.md) or [development mode](Launch_parameters.md#devmode))|

:::info
If Java 16 or later is used, the client requires access to the internal packages of the `java.desktop` module. Since the client is started in a separate Java process, the `VM options` of the configuration do not apply to it, so the parameters must be passed through the `JDK_JAVA_OPTIONS` environment variable (`Environment variables` field of the configuration):
```
JDK_JAVA_OPTIONS=--add-opens=java.desktop/sun.swing=ALL-UNNAMED --add-opens=java.desktop/sun.font=ALL-UNNAMED --add-opens=java.desktop/javax.swing=ALL-UNNAMED --add-opens=java.desktop/javax.swing.text=ALL-UNNAMED --add-opens=java.desktop/javax.swing.plaf.basic=ALL-UNNAMED --add-exports=java.desktop/sun.swing=ALL-UNNAMED --add-exports=java.desktop/sun.awt=ALL-UNNAMED
```
:::


:::info
If working with a large project, and [metacodes](Metaprogramming.md) are actively being used in it (such as [ERP](https://github.com/lsfusion-solutions/erp)), it is recommended that in the IDEA startup parameters (`idea.exe.vmoptions` or `idea64.exe.vmoptions`) the `Xmx` be increased to at least 2gb.
:::

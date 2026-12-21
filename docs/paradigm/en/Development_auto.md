---
slug: "/Development_auto"
title: 'For development'
---

On this page you can download installers that install everything needed for development in a single click. In addition to lsFusion, these installers also install OpenJDK, PostgreSQL, Tomcat, Jaspersoft Studio and IntelliJ IDEA with the built-in lsFusion plugin. If any of these programs are already on your computer, you can exclude them during the installation process.

## Download

### Windows

**lsFusion 6.2** (OpenJDK **25.0.2**, PostgreSQL **18.3**, Tomcat **9.0.117**, Jaspersoft Studio **6.20.0**, IntelliJ IDEA **2026.1**)

- [x64](https://download.lsfusion.org/exe/lsfusion-dev-6.2-x64.exe)

<details>
<summary><strong>Older versions</strong></summary>

- lsFusion 5.1 ([x64](https://download.lsfusion.org/exe/lsfusion-dev-5.1-x64.exe))
- lsFusion 4.1 ([x32](https://download.lsfusion.org/exe/lsfusion-dev-4.1.exe) / [x64](https://download.lsfusion.org/exe/lsfusion-dev-4.1-x64.exe))
- lsFusion 3.1 ([x32](https://download.lsfusion.org/exe/lsfusion-dev-3.1.exe) / [x64](https://download.lsfusion.org/exe/lsfusion-dev-3.1-x64.exe))
- lsFusion 2.4 ([x32](https://download.lsfusion.org/exe/lsfusion-dev-2.4.exe) / [x64](https://download.lsfusion.org/exe/lsfusion-dev-2.4-x64.exe))

</details>
   

## After installation

After the installation completes successfully, the corresponding shortcuts for launching IDE and the client will automatically be created on the desktop:

### Launching IDE

When using automatic installation, a shortcut is created that launches IDEA.

![](../images/Development_auto_IDEA.png)

A description of working with IDE after it opens is located [here](IDE.md).

### Launching the client

When using automatic installation, by default two shortcuts are created. The first shortcut opens a link in the browser to a locally installed web client. The second shortcut launches the desktop client. The password of the `admin` user is set during installation or with [`logics.initialAdminPassword`](Launch_parameters.md#initialadminpassword) before the first start of a new database.

![](../images/Development_auto_lsFusion.png)


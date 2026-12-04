---
slug: "/Icons"
title: 'Icon assignment mechanism'
---

In the lsFusion platform, developers can manually assign icons to UI elements corresponding to [properties](Properties.md), [actions](Actions.md), [forms](Forms.md), [containers](Form_design.md#containers), and [navigator elements](Navigator.md). You can specify an image file path, icon font CSS classes, or an external HTTP(S) URL.

In addition, the platform provides a mechanism that can automatically assign suitable icons for these elements. The mechanism analyzes their names and captions and selects the most appropriate icons from the available sets.

## Manual assignment {#manual}

An icon is set using a string literal, which can be specified in one of the following ways:

- File path: `'path/to/image.png'` (relative to the `images` directory)
- Icon font CSS classes: `'fa fa-user'` (Font Awesome), `'bi bi-person'` (Bootstrap Icons)
- External image URL: `'https://example.com/image.png'`
- A keyword for looking up an icon-font icon: `'user'` (a string without `/`, `.`, `;`, or `fa` / `bi` classes). The lookup runs against the [`Icon`](System_Icon.md) module catalog with the `defaultAutoImageRankingThreshold` threshold.
- Special values `'auto'` (explicit automatic selection from the element's caption or name) and `'null'` (no icon).

A URL beginning with `http://` or `https://` (case-insensitive prefix) is used unchanged as the image source in the web client. The server does not download it or prepare theme variants.

::::info
Icon font CSS classes are CSS classes for displaying vector icons from special fonts. Such icons scale without loss of quality and take up less space than raster images.
::::

The platform supports free icons from two popular sets: **Font Awesome** and **Bootstrap Icons**.

For an icon set by a file path, the platform additionally looks up a matching icon-font icon by the name of that file — with the same mechanism as [automatic assignment](#auto). If a match is found, the CSS classes of the icon found are attached to the element alongside the path, and wherever icon fonts are used it is shown rather than the raster image. The minimum rank of such a match is set by the [working parameter](Working_parameters.md) `defaultImagePathRankingThreshold`. It is `0.0` by default, which means any match found will do. To have the specified path used as it is, the threshold has to be raised.

## Automatic assignment {#auto}

::::info
Automatic icon assignment uses the [`Icon`](System_Icon.md) system module, which the platform always loads automatically regardless of `logics.topModule`.
::::

### General logic

1. Keywords are extracted from the element name or caption.
2. Candidates are selected by these keywords, and the icon with the highest match rank is chosen.
3. If the rank is not lower than the threshold for this element type, the found icon is used.
4. Otherwise, the default icon for this element type is applied (if its use is enabled).

### Determining search keywords

Keywords are formed from the caption and/or the element name according to the following rules:

1. The caption is used first. If it is localizable, its English variant is taken.
2. The text is split into keywords, and short words can be removed if necessary.
3. If there is no caption, or its processing does not produce a keyword list, the element name is used and processed in the same way.

Keywords are matched against the icon catalog imported by the [`Icon`](System_Icon.md) system module from Font Awesome and Bootstrap Icons: matching runs over the `name` / `explicit`, `label`, `terms`, and `synonyms` fields, so there is no fixed list of trigger words.

To check which icon and rank the platform picks for a given string and style (`regular` for properties and containers, `solid` for forms and navigator elements when Bootstrap is enabled), use the `Icon.icons` system form (under the `system` folder in the navigator).

### Settings and parameters

Automatic icon assignment is configured via a set of [working parameters](Working_parameters.md#iconSettings).

Parameters that change ranking thresholds:

| Parameter                                 | Scope                           | Default threshold |
|-------------------------------------------|---------------------------------|-------------------|
| `defaultImagePathRankingThreshold`        | Icons [set by a file path](#manual) | `0.0`         |
| `defaultAutoImageRankingThreshold`        | All auto-icons                  | `0.0`             |
| `defaultNavigatorImageRankingThreshold`   | Navigator elements and forms    | `0.1`             |
| `defaultContainerImageRankingThreshold`   | Containers                      | `0.6`             |
| `defaultPropertyImageRankingThreshold`    | Properties and actions          | `0.8`             |

Parameters to enable/disable default icons:

| Parameter                | Element type             | Default value |
|--------------------------|--------------------------|---------------|
| `defaultNavigatorImage`  | Navigator elements and forms | `true`    |
| `defaultContainerImage`  | Containers               | `false`       |
| `defaultPropertyImage`   | Properties and actions   | `false`       |

The default icon is substituted when no suitable match is found. With the standard settings it is enabled only for navigator elements and forms.

## Switching automatic icons off {#disable}

### Per element

| Element | How to switch the icon off |
|---|---|
| Property or action | The `NOIMAGE` option on the property or action declaration (applies to every form), in the form's `PROPERTIES` block (for that form only), or `image = 'null'` on the property component in the form design |
| Container | `image = 'null'` in the form design |
| Form | The `NOIMAGE` option on the form declaration, or `image = 'null'` on the form's main container in the form design |
| Navigator element | The `NOIMAGE` option on the navigator element declaration |
| Class and static object | The `NOIMAGE` option on the class declaration or extension |

In a form design, use the string literal `'null'` to switch the icon off rather than `NULL` (leaving `image` unset keeps automatic selection).

### Application-wide

The platform always loads the [`Icon`](System_Icon.md) system module regardless of `logics.topModule`, so switching automatic icons off globally is done through [working parameters](Working_parameters.md#iconSettings) (for example, in `lsfusion.properties` with the `settings.` prefix or in the database settings form). Raise the ranking thresholds above any reachable match rank and disable default icons for navigator elements and forms:

- `defaultPropertyImageRankingThreshold = 1000000` (properties and actions);
- `defaultContainerImageRankingThreshold = 1000000` (containers);
- `defaultNavigatorImageRankingThreshold = 1000000` (navigator elements and forms);
- `defaultNavigatorImage = false` (default icons for containers and properties are already off).

The match rank in the [`Icon`](System_Icon.md) module sums weighted scores over four catalog fields (weights total `30`, each score at most `1`) and multiplies by the number of query words, so `1000000` is guaranteed to reject every caption or name. To also disable lookup for explicit keywords (`IMAGE` / `'auto'`) and icon-font substitution for raster file paths, raise `defaultAutoImageRankingThreshold` and `defaultImagePathRankingThreshold` to the same value.

## Language

- [Property options](../language/Property_options.md) and [action options](../language/Action_options.md) — setting (`IMAGE`) and disabling (`NOIMAGE`) an icon on a property or action declaration.
- [Properties and actions block](../language/Properties_and_actions_block.md) — `IMAGE` and `NOIMAGE` options for properties and actions on a specific form.
- [`DESIGN` statement](../language/DESIGN_statement.md) — the `image` property on containers and on properties or actions in a form design (including `'null'`, `'auto'`, and keyword lookup).
- [`FORM` statement](../language/FORM_statement.md) — `IMAGE` and `NOIMAGE` options on a form declaration.
- [`NAVIGATOR` statement](../language/NAVIGATOR_statement.md) — `IMAGE` and `NOIMAGE` options on navigator elements.
- [`CLASS` statement](../language/CLASS_statement.md) and [`EXTEND CLASS` statement](../language/EXTEND_CLASS_statement.md) — `IMAGE` and `NOIMAGE` options on classes and static objects.

## Examples

```lsf
CLASS Status NOIMAGE {
    draft 'Draft' NOIMAGE,
    active 'Active'
}

name 'Name' = DATA STRING[50] (Status);
cardCode 'Card code' = DATA STRING[20] (Status) NOIMAGE;

FORM statusCard 'Status card' NOIMAGE
    OBJECTS s = Status PANEL
    PROPERTIES(s) name NOIMAGE, cardCode
;

DESIGN statusCard {
    NEW header {
        caption = 'General';
        image = 'null';
        MOVE PROPERTY(name(s));
        MOVE PROPERTY(cardCode(s));
    }
}

NAVIGATOR {
    NEW FORM statusCard NOIMAGE;
}
```


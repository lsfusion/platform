---
slug: "/How-to_Custom_client_JS_modules"
title: 'How-to: Custom client JS modules'
---

This article collects typical tasks solved with client JavaScript modules, each with its solution. The modules are specified in [Client JavaScript modules](../language/Client_JavaScript_modules.md).

### A folder for a file {#file-folder}

We need to load an order board and its stylesheet [without a build](../language/Client_JavaScript_modules.md#without-the-build).

For a self-contained board, put `helloBoard.jsx` and its stylesheet in [`resources/web/init`](../language/Client_JavaScript_modules.md#automatic-loading).

If the board needs a library before it loads, [register the files explicitly](../language/Client_JavaScript_modules.md#explicit-registration) and give the library a lower order than the board. Use the same approach to load the board conditionally.

If the board outgrows the [JSX transformation timeout](../language/Client_JavaScript_modules.md#lightweight-jsx), increase `jsxTransformTimeout` or move the component to the [build](../language/Client_JavaScript_modules.md#where-the-files-go).

### A function for a client action {#example}

We need an action that formats an order's sum on the client with a JavaScript function of the project. The solution uses a named export of a module the build compiles ([Named exports and auto-registration](../language/Client_JavaScript_modules.md#named-exports-and-auto-registration)).

Put a tiny module in _src/main/web/orderUtil.js_ that exports a formatting function:

```js
export function formatSum(amount, currency) {
    return new Intl.NumberFormat("en-US", { style: "currency", currency }).format(amount);
}
```

Bind it to a client-side action and call it:

```lsf
formatOrderSum 'Format' (Order o) {
    INTERNAL CLIENT 'formatSum' PARAMS sum(o), 'USD';
}
```

Run `formatOrderSum` for an order. The action passes its sum and `'USD'` to the [exported `formatSum` function](../language/Client_JavaScript_modules.md#named-exports-and-auto-registration) in `orderUtil.js`.

### A component's styles {#component-styles}

We need to style a component in a module compiled by the build. Choose a [styling method](../language/Client_JavaScript_modules.md#styles) according to what the styles apply to.

- Use **CSS modules** for styles local to the component.
- Use **inline `style={{ ... }}`** for values computed from data, such as a row’s color or size.
- Use a **global CSS import** for library styles or styles shared across components. Prefix your global class names to avoid collisions.
- Use **CSS-in-JS** to generate styles at runtime, for example with `styled` or `className={css(...)}`.

Native CSS (nesting, custom properties) and CSS modules cover most of what a preprocessor was used for. If you do need a CSS preprocessor (Sass/SCSS, Less, Stylus) or a utility framework (Tailwind, UnoCSS), generate the CSS with a separate step and ship the result as a plain stylesheet through `onWebClientInit`.

### Colors for the dark theme {#dark-theme-colors}

We need the colors of a component to follow the color theme of the interface. The solution uses the `data-bs-theme` attribute of the page's root element ([Color theme](../language/CSS_view_styles.md#color-theme)). The basic rules give the colors of the light theme, and the rules addressed by the attribute override them in the dark one.

```css
.board { background: #ffffff; color: #212529; }
[data-bs-theme="dark"] .board { background: #212529; color: #dee2e6; }
```

This page covers the generic packaging of any custom browser JavaScript. For the React-specific views and the controller calls a custom view makes back into the server, see [React views](../language/React_views.md) and [Form and navigator controllers](../language/Form_and_navigator_controllers.md).

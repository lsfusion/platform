---
slug: "/How-to_Custom_client_JS_modules"
title: 'How-to: Пользовательские клиентские модули JS'
---

В этой статье собраны типовые задачи, решаемые клиентскими модулями JavaScript, — каждая со своим решением. Сами модули описаны в статье [Клиентские модули JavaScript](../language/Client_JavaScript_modules.md).

### Папка для файла {#file-folder}

Нужно подключить доску заказов и её таблицу стилей [без сборки](../language/Client_JavaScript_modules.md#without-the-build).

Для самостоятельной доски поместим `helloBoard.jsx` и её таблицу стилей в [`resources/web/init`](../language/Client_JavaScript_modules.md#automatic-loading).

Если библиотека нужна уже при загрузке доски, [зарегистрируем файлы явно](../language/Client_JavaScript_modules.md#explicit-registration) и зададим библиотеке меньший номер, чем доске. Так же поступим, если доску нужно загружать по условию.

Если доска не укладывается во [время преобразования JSX](../language/Client_JavaScript_modules.md#lightweight-jsx), увеличим `jsxTransformTimeout` или перенесём компонент в [сборку](../language/Client_JavaScript_modules.md#where-the-files-go).

### Функция для клиентского действия {#example}

Нужно действие, которое форматирует сумму заказа на клиенте функцией JavaScript из проекта. Решение использует именованный экспорт модуля, который компилирует сборка ([Именованные экспорты и автоматическая регистрация](../language/Client_JavaScript_modules.md#named-exports-and-auto-registration)).

Поместим небольшой модуль в _src/main/web/orderUtil.js_, экспортирующий функцию форматирования:

```js
export function formatSum(amount, currency) {
    return new Intl.NumberFormat("en-US", { style: "currency", currency }).format(amount);
}
```

Привяжем его к клиентскому действию и вызовем:

```lsf
formatOrderSum 'Format' (Order o) {
    INTERNAL CLIENT 'formatSum' PARAMS sum(o), 'USD';
}
```

Выполним `formatOrderSum` для заказа. Действие передаст его сумму и `'USD'` в [экспортированную функцию `formatSum`](../language/Client_JavaScript_modules.md#named-exports-and-auto-registration) из `orderUtil.js`.

### Стили компонента {#component-styles}

Нужно оформить компонент модуля, который компилируется при сборке. Выберем [способ оформления](../language/Client_JavaScript_modules.md#styles) в зависимости от того, к чему применяются стили.

- Для собственных стилей компонента используйте **CSS-модули**.
- Для значений, вычисляемых из данных, например цвета или размера строки, задавайте **`style={{ ... }}`** на самом элементе.
- Для стилей библиотеки или общих стилей нескольких компонентов используйте **глобальный импорт CSS**. В имена своих глобальных классов добавляйте префикс, чтобы избежать совпадений.
- Для создания стилей во время выполнения используйте **CSS-in-JS**, например `styled` или `className={css(...)}`.

Нативный CSS (вложенность, пользовательские свойства) и CSS-модули покрывают большую часть того, ради чего применялись препроцессоры. Если препроцессор CSS (Sass/SCSS, Less, Stylus) или утилитарный фреймворк (Tailwind, UnoCSS) всё же нужен, сгенерируйте CSS отдельным шагом и поставьте результат обычной таблицей стилей через `onWebClientInit`.

### Цвета для тёмной темы {#dark-theme-colors}

Нужно, чтобы цвета компонента следовали цветовой теме интерфейса. Решение использует атрибут `data-bs-theme` корневого элемента страницы ([Цветовая тема](../language/CSS_view_styles.md#color-theme)). Основные правила задают цвета светлой темы, а правила, адресованные по атрибуту, переопределяют их в тёмной.

```css
.board { background: #ffffff; color: #212529; }
[data-bs-theme="dark"] .board { background: #212529; color: #dee2e6; }
```

Эта статья описывает общую упаковку любого пользовательского браузерного JavaScript. О представлениях, специфичных для React, и о вызовах сервера, которые пользовательское представление делает через контроллер, см. статьи [Представления React](../language/React_views.md) и [Контроллеры формы и навигатора](../language/Form_and_navigator_controllers.md).

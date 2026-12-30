package lsfusion.tests;

import lsfusion.interop.form.event.InputBindingEvent;
import lsfusion.interop.form.event.InputEvent;
import lsfusion.interop.form.event.KeyInputEvent;
import lsfusion.interop.form.event.MouseInputEvent;
import lsfusion.server.base.AppServerImage;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.form.interactive.design.ComponentView;
import lsfusion.server.logics.form.interactive.design.ContainerView;
import lsfusion.server.logics.form.interactive.design.object.GridPropertyView;
import lsfusion.server.logics.form.interactive.design.object.GridView;
import lsfusion.server.logics.form.interactive.design.object.TreeGroupView;
import lsfusion.server.logics.form.interactive.design.property.PropertyDrawView;
import lsfusion.server.logics.form.struct.FormEntity;
import lsfusion.server.logics.form.struct.property.PropertyDrawExtraType;
import lsfusion.server.logics.form.struct.property.PropertyObjectEntity;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

// the options of the design of a component a client gets - of each the value given, and the property computing it, which goes
// before the value -, and a failure naming those that are not the ones another component of the form has, both by the names
// DESIGN gives them
public class DesignOptionsAction extends InternalAction {

    public DesignOptionsAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) {
        FormEntity form = context.getBL().findForm((String) getParam(0, context));
        String componentSID = (String) getParam(1, context);
        String expectedSID = (String) getParam(2, context);

        String different = "";
        for (String option : ((String) getParam(3, context)).split(", ")) {
            String actual = option(form, componentSID, option, context);
            String expected = option(form, expectedSID, option, context);
            if (!expected.equals(actual))
                different += "\n" + option + " is " + actual + ", not " + expected;
        }
        if (!different.isEmpty())
            throw new RuntimeException(componentSID + " is not designed as " + expectedSID + ":" + different);
    }

    private static String option(FormEntity form, String componentSID, String option, ExecutionContext<ClassPropertyInterface> context) {
        ComponentView component = form.view.getComponentBySID(componentSID);
        if (option.equals("class"))
            return option(component.getElementClass(), component.getPropertyElementClass());
        if (component instanceof PropertyDrawView)
            return option((PropertyDrawView<?, ?>) component, option, form);
        if (component instanceof ContainerView)
            return option((ContainerView<?>) component, option, form, context);
        if (option.equals("pageSize"))
            return String.valueOf(((GridView) component).groupObject.entity.getPageSize());
        if (option.equals("hierarchicalCaption"))
            return option(((TreeGroupView) component).getHierarchicalCaption(), ((TreeGroupView) component).getPropertyHierarchicalCaption());
        if (option.equals("valueClass"))
            return option(((GridPropertyView<?, ?>) component).getValueClass(), ((GridPropertyView<?, ?>) component).getPropertyValueClass());
        throw new UnsupportedOperationException(option);
    }

    private static String option(PropertyDrawView<?, ?> property, String option, FormEntity form) {
        switch (option) {
            case "caption":
                return option(property.entity.getCaption(), property, PropertyDrawExtraType.CAPTION);
            case "captionClass":
                return option(property.getCaptionElementClass(form.getGlobalContext()), property, PropertyDrawExtraType.CAPTIONELEMENTCLASS);
            case "footerClass":
                return option(property.getFooterElementClass(form.getGlobalContext()), property, PropertyDrawExtraType.FOOTERELEMENTCLASS);
            case "comment":
                return option(property.getComment(), property, PropertyDrawExtraType.COMMENT);
            case "commentClass":
                return option(property.getCommentElementClass(), property, PropertyDrawExtraType.COMMENTELEMENTCLASS);
            case "tooltip":
                return option(property.getTooltip(), property, PropertyDrawExtraType.TOOLTIP);
            case "defaultValue":
                return option(property.getDefaultValue(), property, PropertyDrawExtraType.DEFAULTVALUE);
            case "changeKey":
                return option(binding(property.getChangeKey()), property, PropertyDrawExtraType.CHANGEKEY);
            case "changeMouse":
                return option(binding(property.getChangeMouse()), property, PropertyDrawExtraType.CHANGEMOUSE);
            case "background":
                return option(property.getBackground(), property, PropertyDrawExtraType.BACKGROUND);
            case "cellClass": // of a cell of a grid
                return option(property.getElementClass(), property, PropertyDrawExtraType.GRIDELEMENTCLASS);
        }
        throw new UnsupportedOperationException(option);
    }

    private static String option(ContainerView<?> container, String option, FormEntity form, ExecutionContext<ClassPropertyInterface> context) {
        switch (option) {
            case "caption":
                return option(container.getCaption(), container.getPropertyCaption());
            case "captionClass":
                return option(container.getCaptionClass(), container.getPropertyCaptionClass());
            case "valueClass":
                return option(container.getValueClass(), container.getPropertyValueClass());
            case "image":
                AppServerImage image = container.getImage(form.view, context.getRemoteContext());
                return option(image != null ? image.imagePath : null, container.getPropertyImage());
            case "collapsed":
                return String.valueOf(container.isCollapsible() && container.isCollapsed());
        }
        throw new UnsupportedOperationException(option);
    }

    private static String option(Object value, PropertyDrawView<?, ?> property, PropertyDrawExtraType type) {
        return option(value, property.entity.getPropertyExtra(type));
    }
    private static String option(Object value, PropertyObjectEntity<?> computed) {
        return value + (computed != null ? ", computed by " + computed.property : "");
    }

    private static String binding(InputBindingEvent binding) {
        InputEvent event = binding != null ? binding.inputEvent : null;
        if (event instanceof MouseInputEvent)
            return ((MouseInputEvent) event).mouseEvent;
        return event != null ? ((KeyInputEvent) event).keyStroke.toString() : null;
    }
}

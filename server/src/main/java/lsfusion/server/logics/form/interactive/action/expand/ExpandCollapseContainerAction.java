package lsfusion.server.logics.form.interactive.action.expand;

import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.logics.action.SystemExplicitAction;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.form.interactive.design.ComponentView;
import lsfusion.server.logics.form.interactive.design.ContainerView;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.i18n.LocalizedString;

import java.sql.SQLException;

public class ExpandCollapseContainerAction extends SystemExplicitAction {
    public final ComponentView component;
    private boolean collapse;

    public ExpandCollapseContainerAction(LocalizedString caption, ComponentView component, boolean collapse) {
        super(caption);
        this.component = component;
        this.collapse = collapse;
    }
    
    @Override
    protected void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        FormInstance formInstance = context.getFormInstance(false, false);
        // the container of the form that runs the action, as ACTIVATE TAB takes the tab (ActivateAction): a form a code
        // customizes is a copy with containers of its own, and a form that is not the container's - or no form - has
        // none of it
        ComponentView component = formInstance != null ? formInstance.entity.getExEntity(this.component) : null;
        if (component instanceof ContainerView) {
            ContainerView container = (ContainerView) component;
            // the visibility of a container a React component draws or places is that component's, not a scripted
            // collapse's: it has no collapse header (ContainerView.isCollapsible)
            if (container.getReactPlace() != null)
                throw new RuntimeException("cannot COLLAPSE / EXPAND container '" + container.getSID() + "', which a CUSTOM"
                        + " REACT component draws or places: its visibility is controlled by that component");
            if (container.isCollapsible()) {
                if (collapse) {
                    formInstance.collapseContainer(container);
                } else {
                    formInstance.expandContainer(container);
                }
            }
        }
    }
}

package lsfusion.gwt.client.form.property.panel.view;

import lsfusion.gwt.client.base.view.SizedWidget;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.design.view.ComponentViewWidget;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.property.GPropertyDraw;

public class ActionPanelRenderer extends PanelRenderer {

    private final SizedWidget sizedView;

    public ActionPanelRenderer(final GFormController form, ActionOrPropertyValueController controller, final GPropertyDraw property, GGroupObjectValue columnKey, GGroupObjectValue rowKey) {
        super(form, controller, property, columnKey, rowKey, false);

        sizedView = value.getSizedWidget(false);

        if (property.drawAsync)
            form.setAsyncView(this::setForceLoading);

        finalizeInit();
    }

    @Override
    public ComponentViewWidget getComponentViewWidget() {
        return sizedView.view;
    }

    // the caption is inside the element, so what renders the element draws it (ActionCellRenderer), as it does the image
    @Override
    protected void setLabelText(String text) {
        value.setCaption(text);
    }

    @Override
    protected void setLabelClasses(String classes) {
//        BaseImage.updateClasses(value.getRenderElement());
    }

    @Override
    protected void setCommentText(String text) {
    }

    @Override
    protected void setCommentClasses(String classes) {
    }

    // interface for refresh button
    public void setForceLoading(boolean set) {
        value.setForceLoading(set);
    }
}

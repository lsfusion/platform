package lsfusion.server.logics.form.interactive.design.object;

import lsfusion.base.identity.IDGenerator;
import lsfusion.server.logics.form.ObjectMapping;

public class OrdersView<AddGridParent extends GridPropertyView<AddGridParent, ?>> extends BaseGridComponentView<OrdersView<AddGridParent>, AddGridParent> {

    public OrdersView(IDGenerator idGenerator, AddGridParent groupView) {
        super(idGenerator, groupView);
    }

    // copy-constructor
    protected OrdersView(OrdersView<AddGridParent> src, ObjectMapping mapping) {
        super(src, mapping);
    }

    @Override
    public OrdersView<AddGridParent> getAddChild(AddGridParent addGridParent, ObjectMapping mapping) {
        return addGridParent.orders;
    }
    @Override
    public OrdersView<AddGridParent> copy(ObjectMapping mapping) {
        return new OrdersView<>(this, mapping);
    }
}

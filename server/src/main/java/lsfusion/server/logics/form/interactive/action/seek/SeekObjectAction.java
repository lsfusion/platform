package lsfusion.server.logics.form.interactive.action.seek;

import lsfusion.base.col.MapFact;
import lsfusion.base.col.interfaces.immutable.ImSet;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.logics.action.Action;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.form.interactive.UpdateType;
import lsfusion.server.logics.form.interactive.action.async.map.AsyncMapChange;
import lsfusion.server.logics.form.interactive.action.async.map.AsyncMapEventExec;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.interactive.instance.object.ObjectInstance;
import lsfusion.server.logics.form.struct.object.ObjectEntity;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.i18n.LocalizedString;

import java.sql.SQLException;

public class SeekObjectAction extends SeekAction {
    
    private final ObjectEntity object;
    private final UpdateType type;

    public SeekObjectAction(ObjectEntity object, UpdateType type) {
        super(LocalizedString.NONAME, object.baseClass);

        this.object = object;
        this.type = type;
    }

    protected void executeForm(FormInstance form, ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        ObjectInstance object = form.instanceFactory.getExInstance(this.object);
        if(object == null) // an object of another form: nothing to seek
            return;
        form.seekObjects(null, MapFact.singleton(object, context.getSingleKeyValue()), type, context.stack);
    }

    @Override
    protected AsyncMapEventExec<ClassPropertyInterface> calculateAsyncEventExec(boolean optimistic, ImSet<Action<?>> recursiveAbstracts) {
        return new AsyncMapChange<>(null, object, null, interfaces.single());
    }
}

package lsfusion.tests;

import com.google.common.base.Throwables;
import lsfusion.base.col.lru.LRUWWEVSMap;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.language.ScriptingErrorLog;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.language.property.LP;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;
import lsfusion.server.physics.exec.db.controller.manager.DBManager;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.sql.SQLException;

// collects garbage until a weak reference to a fresh object is cleared and writes into lfStrongCached whether the
// server's cache of LAZY STRONG values still holds a usable entry for lfStrong and the given parameter. The cache and
// its map are private fields of private classes, reached by reflection
public class ReadStrongLazyValueCachedAction extends InternalAction {

    public ReadStrongLazyValueCachedAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        try {
            WeakReference<Object> probe = new WeakReference<>(new Object());
            for (int i = 0; i < 50; i++) {
                System.gc();
                if (probe.get() == null)
                    break;
                Thread.sleep(10);
            }
            if (probe.get() != null)
                throw new RuntimeException("garbage collection did not clear a weak reference to a fresh object");

            Field cacheField = DBManager.class.getDeclaredField("strongLazyValueCache");
            cacheField.setAccessible(true);
            Object cache = cacheField.get(context.getDbManager());
            Field valuesField = cache.getClass().getDeclaredField("valueCache");
            valuesField.setAccessible(true);
            LRUWWEVSMap<Object, Object, Object> valueCache = (LRUWWEVSMap<Object, Object, Object>) valuesField.get(cache);

            LP<?> property = findProperty("lfStrong[INTEGER]");
            Object valueRef = valueCache.get(property.property, property.getMapValues(getParamValue(0, context)));
            boolean cached = false;
            if (valueRef != null) {
                Field obsoleteField = valueRef.getClass().getDeclaredField("obsolete");
                Field finishedField = valueRef.getClass().getDeclaredField("finished");
                obsoleteField.setAccessible(true);
                finishedField.setAccessible(true);
                cached = !obsoleteField.getBoolean(valueRef) && finishedField.getBoolean(valueRef);
            }
            findProperty("lfStrongCached[]").change(cached ? true : null, context);
        } catch (NoSuchFieldException | IllegalAccessException | ScriptingErrorLog.SemanticErrorException e) {
            throw Throwables.propagate(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw Throwables.propagate(e);
        }
    }
}

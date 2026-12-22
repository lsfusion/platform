package lsfusion.gwt.client.base.view;

import com.google.gwt.dom.client.Document;
import com.google.gwt.user.client.Event;
import lsfusion.gwt.client.base.GwtClientUtils;

public class EventHandler {

    public final Event event;

    public EventHandler(Event event) {
        this.event = event;
    }

    // of an editing no event of the user's starts - a custom renderer's change with no value, the input dialog's -: the
    // editors read the event they are started by, and this one is none they tell from the others
    public static EventHandler none() {
        return new EventHandler(Event.as(Document.get().createKeyDownEvent(false, false, false, false, 0)));
    }

    public boolean consumed;

    public void consume() {
        consume(false, false);
    }

    // called when we find out that event should be proceeded by native component
    // so we want to finish consuming events (for example LEFT, RIGHT in grid), but we want to be proceeded by native component (for example text input in property editor)
    public void consume(boolean propagateToNative, boolean propagateToUpper) {
        GwtClientUtils.stopPropagation(event, propagateToNative, propagateToUpper);
        consumed = true;
    }
}

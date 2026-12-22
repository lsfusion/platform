package lsfusion.gwt.client.form.controller;

import com.google.gwt.user.client.rpc.AsyncCallback;
import lsfusion.gwt.client.base.GAsync;
import lsfusion.gwt.client.base.result.ListResult;
import lsfusion.gwt.client.form.controller.GFormController.GAsyncResult;

import java.util.ArrayList;
import java.util.function.BiConsumer;

import static lsfusion.gwt.client.base.GwtClientUtils.removeLast;

// Sequences async-values lookups (dropping answers superseded by a later lookup and marking an answer with moreRequests
// when a later lookup is in flight) and converts ListResult into GAsyncResult
public class AsyncLookup {
    // shouldn't be zeroed when editing ends, since we assume that there is only one live input on the form / navigator
    private int asyncIndex;
    private int lastReceivedAsyncIndex;

    // sends a lookup: with its index, and with the callback told its answer unless a later one's has come before
    public void request(AsyncCallback<GAsyncResult> callback, BiConsumer<Integer, AsyncCallback<GAsyncResult>> send) {
        int index = next();
        send.accept(index, checkLast(index, callback));
    }

    public int next() {
        return asyncIndex++;
    }

    // an answer of a lookup received: whether it is the latest one so far, the last received then - checkLast drops one
    // that is not; a member's lookup takes every answer of its own, and orders the others' all the same
    public boolean receive(int index) {
        if (index < lastReceivedAsyncIndex)
            return false;
        lastReceivedAsyncIndex = index;
        return true;
    }

    // ... and whether a later lookup has been asked since
    public boolean hasLater(int index) {
        return index < asyncIndex - 1;
    }

    // we don't want to proceed results if "later" request results were proceeded
    private AsyncCallback<GAsyncResult> checkLast(int index, AsyncCallback<GAsyncResult> callback) {
        return new AsyncCallback<GAsyncResult>() {
            @Override
            public void onFailure(Throwable caught) {
                if (receive(index))
                    callback.onFailure(caught);
            }

            @Override
            public void onSuccess(GAsyncResult result) {
                if (receive(index)) {
                    if (!result.moreRequests && hasLater(index))
                        result = new GAsyncResult(result.asyncs, result.needMoreSymbols, true);
                    callback.onSuccess(result);
                }
            }
        };
    }

    public static GAsyncResult convertResult(ListResult result) {
        boolean needMoreSymbols = false;
        boolean moreResults = false;
        ArrayList<GAsync> values = result.value;
        if (values.size() > 0) {
            GAsync lastResult = values.get(values.size() - 1);
            if (lastResult.equals(GAsync.RECHECK)) {
                values = removeLast(values);

                moreResults = true;
            } else if (values.size() == 1 && (lastResult.equals(GAsync.CANCELED) || lastResult.equals(GAsync.NEEDMORE))) { // ignoring CANCELED results
                needMoreSymbols = lastResult.equals(GAsync.NEEDMORE);
                values = needMoreSymbols ? new ArrayList<>() : null;
            }
        }
        return new GAsyncResult(values, needMoreSymbols, moreResults);
    }
}

package lsfusion.client.base.lambda;

import lsfusion.base.lambda.Provider;

public interface InterruptibleProvider<T> extends Provider<T> {
    void interrupt(boolean cancelable);
}

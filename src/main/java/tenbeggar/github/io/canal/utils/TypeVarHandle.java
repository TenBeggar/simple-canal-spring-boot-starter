package tenbeggar.github.io.canal.utils;

import java.lang.invoke.VarHandle;

public class TypeVarHandle<T> {

    private Class<T> type;
    private VarHandle varHandle;

    public TypeVarHandle(Class<T> type, VarHandle varHandle) {
        this.type = type;
        this.varHandle = varHandle;
    }

    public Class<T> getType() {
        return type;
    }

    public void setType(Class<T> type) {
        this.type = type;
    }

    public VarHandle getVarHandle() {
        return varHandle;
    }

    public void setVarHandle(VarHandle varHandle) {
        this.varHandle = varHandle;
    }
}

package tenbeggar.github.io.canal.utils;

import org.apache.commons.pool2.BasePooledObjectFactory;
import org.apache.commons.pool2.PooledObject;
import org.apache.commons.pool2.impl.DefaultPooledObject;
import org.apache.commons.pool2.impl.GenericObjectPool;
import org.apache.commons.pool2.impl.GenericObjectPoolConfig;

import java.util.List;

public class CanalMessagePool {

    private final GenericObjectPool<CanalMessage> canalMessagePool;

    public CanalMessagePool(int totalBatchSize) {
        CanalMessageFactory canalMessageFactory = new CanalMessageFactory();
        GenericObjectPoolConfig<CanalMessage> genericObjectPoolConfig = new GenericObjectPoolConfig<>();
        genericObjectPoolConfig.setMaxTotal(totalBatchSize);
        genericObjectPoolConfig.setMaxIdle((int) (totalBatchSize * 0.75));
        genericObjectPoolConfig.setMinIdle((int) (totalBatchSize * 0.25));
        this.canalMessagePool = new GenericObjectPool<>(canalMessageFactory, genericObjectPoolConfig);
    }

    public CanalMessage borrowObject() throws Exception {
        return canalMessagePool.borrowObject();
    }

    public void returnObject(CanalMessage canalMessage) {
        if (canalMessage == null) {
            return;
        }
        canalMessagePool.returnObject(canalMessage);
    }

    public void returnObject(List<CanalMessage> canalMessages) {
        if (canalMessages == null) {
            return;
        }
        canalMessages.forEach(this::returnObject);
    }

    public static class CanalMessageFactory extends BasePooledObjectFactory<CanalMessage> {

        @Override
        public CanalMessage create() {
            return new CanalMessage();
        }

        @Override
        public PooledObject<CanalMessage> wrap(CanalMessage canalMessage) {
            return new DefaultPooledObject<>(canalMessage);
        }

        @Override
        public void passivateObject(PooledObject<CanalMessage> pooledObject) {
            pooledObject.getObject().clear();
        }
    }
}

package com.desaysv.ivi.vdb.client.bind;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public class VDThreadConfig {
    public int corePoolSize;
    public long keepAliveTime;
    public int maximumPoolSize;
    public TimeUnit timeUnit;
    public BlockingQueue<Runnable> workQueue;

    public VDThreadConfig(int i, int i2, long j, TimeUnit timeUnit, BlockingQueue<Runnable> blockingQueue) {
        this.corePoolSize = i;
        this.maximumPoolSize = i2;
        this.keepAliveTime = j;
        this.timeUnit = timeUnit;
        this.workQueue = blockingQueue;
    }
}

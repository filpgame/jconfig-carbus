package com.desaysv.ivi.vdb.client;

import android.content.Context;
import com.desaysv.ivi.vdb.IVDBusNotify;
import com.desaysv.ivi.vdb.client.bind.VDRouter;
import com.desaysv.ivi.vdb.client.bind.VDServiceDef;
import com.desaysv.ivi.vdb.client.bind.VDThreadConfig;
import com.desaysv.ivi.vdb.client.bind.VDThreadType;
import com.desaysv.ivi.vdb.client.listener.VDBindListener;
import com.desaysv.ivi.vdb.client.listener.VDCallbackListener;
import com.desaysv.ivi.vdb.client.listener.VDGetListListener;
import com.desaysv.ivi.vdb.client.listener.VDGetListener;
import com.desaysv.ivi.vdb.client.listener.VDNotifyListener;
import com.desaysv.ivi.vdb.event.VDEvent;
import com.desaysv.ivi.vdb.utils.VDConfigUtil;
import java.util.ArrayList;

public class VDBus {
    private static volatile VDBus mSelf;
    private static Object mSyncLock = new Object();
    private final VDRouter mVDRouter;

    private VDBus() {
        this(new VDRouter());
    }

    VDBus(VDRouter vDRouter) {
        this.mVDRouter = vDRouter;
    }

    public static VDBus getDefault() {
        if (mSelf == null) {
            synchronized (mSyncLock) {
                if (mSelf == null) {
                    mSelf = new VDBus();
                }
            }
        }
        return mSelf;
    }

    public void init(Context context) {
        this.mVDRouter.init(context, null, null);
    }

    public void init(Context context, VDThreadConfig vDThreadConfig, ArrayList<String> arrayList) {
        this.mVDRouter.init(context, vDThreadConfig, arrayList);
    }

    public void release() {
        this.mVDRouter.release();
    }

    public void setOnce(VDEvent vDEvent, int i) {
        this.mVDRouter.setOnce(vDEvent, i);
    }

    public void setOnce(VDEvent vDEvent) {
        this.mVDRouter.setOnce(vDEvent, 0);
    }

    public void set(VDEvent vDEvent, int i) {
        this.mVDRouter.set(vDEvent, i);
    }

    public void set(VDEvent vDEvent) {
        this.mVDRouter.set(vDEvent, 0);
    }

    public VDEvent getOnce(int i) {
        return this.mVDRouter.getOnce(new VDEvent(i));
    }

    public VDEvent getOnce(VDEvent vDEvent) {
        return this.mVDRouter.getOnce(vDEvent);
    }

    public void get(int i, int i2, VDGetListener vDGetListener) {
        this.mVDRouter.get(new VDEvent(i), i2, vDGetListener);
    }

    public void get(VDEvent vDEvent, int i, VDGetListener vDGetListener) {
        this.mVDRouter.get(vDEvent, i, vDGetListener);
    }

    public void getList(ArrayList<VDEvent> arrayList, int i, VDGetListListener vDGetListListener) {
        this.mVDRouter.getList(arrayList, i, vDGetListListener);
    }

    public void addSubscribe(int i) {
        this.mVDRouter.addSubscribe(new VDEvent(i), VDThreadType.MAIN_THREAD);
    }

    public void addSubscribe(int i, int i2) {
        this.mVDRouter.addSubscribe(new VDEvent(i), i2);
    }

    public void removeSubscribe(int i) {
        this.mVDRouter.removeSubscribe(new VDEvent(i));
    }

    public void subscribeCommit() {
        this.mVDRouter.subscribeCommit();
    }

    public void subscribe(VDEvent vDEvent, IVDBusNotify.Stub stub) {
        this.mVDRouter.subscribe(vDEvent, stub);
    }

    public void unsubscribe(VDEvent vDEvent, IVDBusNotify.Stub stub) {
        this.mVDRouter.unsubscribe(vDEvent, stub);
    }

    public boolean bindService(VDServiceDef.ServiceType serviceType) {
        return this.mVDRouter.bindService(serviceType);
    }

    public boolean unbindService(VDServiceDef.ServiceType serviceType) {
        return this.mVDRouter.unbindService(serviceType);
    }

    public boolean isServiceConnected(VDServiceDef.ServiceType serviceType) {
        return this.mVDRouter.isServiceConnected(serviceType);
    }

    public void registerVDNotifyListener(VDNotifyListener vDNotifyListener) {
        this.mVDRouter.registerVDNotifyListener(vDNotifyListener);
    }

    public void unregisterVDNotifyListener(VDNotifyListener vDNotifyListener) {
        this.mVDRouter.unregisterVDNotifyListener(vDNotifyListener);
    }

    public void registerVDCallbackListener(VDCallbackListener vDCallbackListener) {
        this.mVDRouter.registerVDCallbackListener(vDCallbackListener);
    }

    public void unregisterVDCallbackListener(VDCallbackListener vDCallbackListener) {
        this.mVDRouter.unregisterVDCallbackListener(vDCallbackListener);
    }

    public void registerVDBindListener(VDBindListener vDBindListener) {
        this.mVDRouter.registerVDBindListener(vDBindListener);
    }

    public void unregisterVDBindListener(VDBindListener vDBindListener) {
        this.mVDRouter.unregisterVDBindListener(vDBindListener);
    }

    public void enterUnitTestMode() {
        VDConfigUtil.UNIT_TEST_MODE = true;
    }
}

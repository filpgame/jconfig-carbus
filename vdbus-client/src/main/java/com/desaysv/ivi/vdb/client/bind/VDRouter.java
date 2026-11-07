package com.desaysv.ivi.vdb.client.bind;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteException;
import com.desaysv.ivi.vdb.IVDBusNotify;
import com.desaysv.ivi.vdb.client.listener.VDBindListener;
import com.desaysv.ivi.vdb.client.listener.VDCallbackListener;
import com.desaysv.ivi.vdb.client.listener.VDGetListListener;
import com.desaysv.ivi.vdb.client.listener.VDGetListener;
import com.desaysv.ivi.vdb.client.listener.VDNotifyListener;
import com.desaysv.ivi.vdb.event.VDEvent;
import com.desaysv.ivi.vdb.event.base.VDValue;
import com.desaysv.ivi.vdb.event.id.vr.VDValueVR;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class VDRouter {
    private final int CORE_POOL_SIZE;
    private final int CPU_COUNT;
    private final int KEEP_ALIVE;
    private final int MAXIMUM_POOL_SIZE;
    private Handler mDebounceHandler;
    private Handler mMainThreadHandler;
    private ThreadPoolExecutor mThreadPoolExecutor;
    private final int MSG_DISPATCH_GET_LIST_EVENT = VDValueVR.AsrStatus.ACTIVE;
    private final int MAX_DEBOUNCE_NUM = 10;
    private Context mContext = null;
    private boolean mIsInited = false;
    private ArrayList<VDConnector> mVDConnectorList = new ArrayList<>();
    private VDConnector mCurVDConnector = null;
    private Map<GetListListenerInfo, ArrayList<VDEvent>> mListenerMap = new HashMap();
    private Map<GetListListenerInfo, ArrayList<VDEvent>> mListenerMapClone = new HashMap();
    private ArrayList<VDEvent> mDebounceList = new ArrayList<>();

    public VDRouter() {
        int availableProcessors = Runtime.getRuntime().availableProcessors();
        this.CPU_COUNT = availableProcessors;
        this.CORE_POOL_SIZE = availableProcessors + 1;
        this.MAXIMUM_POOL_SIZE = (availableProcessors * 2) + 1;
        this.KEEP_ALIVE = 1;
        this.mMainThreadHandler = new Handler() {
            @Override
            public void handleMessage(Message message) {
                super.handleMessage(message);
                if (message.what != 1000) {
                    return;
                }
                Iterator it = ((Map) message.obj).entrySet().iterator();
                if (it.hasNext()) {
                    Map.Entry entry = (Map.Entry) it.next();
                    ((GetListListenerInfo) entry.getKey()).listener.onVDGetList((ArrayList) entry.getValue(), VDThreadType.MAIN_THREAD);
                }
            }
        };
        this.mDebounceHandler = new Handler() {
            @Override
            public void handleMessage(Message message) {
                super.handleMessage(message);
                VDEvent vDEvent = (VDEvent) message.obj;
                int i = message.arg1;
                VDConnector connector = VDRouter.this.getConnector(vDEvent);
                if (connector != null) {
                    if (i == 0) {
                        connector.set(vDEvent);
                    } else {
                        connector.setOnce(vDEvent);
                    }
                }
            }
        };
    }

    public void init(Context context, VDThreadConfig vDThreadConfig, ArrayList<String> arrayList) {
        if (context == null || this.mIsInited) {
            return;
        }
        this.mIsInited = true;
        this.mContext = context;
        if (vDThreadConfig == null) {
            this.mThreadPoolExecutor = new ThreadPoolExecutor(this.CORE_POOL_SIZE, this.MAXIMUM_POOL_SIZE, 1L, TimeUnit.SECONDS, new LinkedBlockingQueue(128));
        } else {
            this.mThreadPoolExecutor = new ThreadPoolExecutor(vDThreadConfig.corePoolSize, vDThreadConfig.maximumPoolSize, vDThreadConfig.keepAliveTime, vDThreadConfig.timeUnit, vDThreadConfig.workQueue);
        }
        for (VDServiceDef.ServiceInfo next : VDServiceDef.createServiceList(this.mContext)) {
            VDConnector vDConnector = new VDConnector(context, next, this.mThreadPoolExecutor);
            this.mVDConnectorList.add(vDConnector);
            if (arrayList != null) {
                for (int i = 0; i < arrayList.size(); i++) {
                    if (arrayList.get(i).equals(next.getServiceName())) {
                        vDConnector.keepBind(true);
                        arrayList.remove(i);
                        break;
                    }
                }
            }
        }
    }

    public void release() {
        for (VDConnector next : this.mVDConnectorList) {
            if (next.isServiceConnected()) {
                next.unbindService();
            }
            next.release();
        }
        this.mVDConnectorList.clear();
        this.mIsInited = false;
    }

    public void setOnce(VDEvent vDEvent, int i) {
        VDConnector connector;
        if (VDValue.isNullEvent(vDEvent)) {
            return;
        }
        vDEvent.createTimeMillis();
        if (!dealDebounce(vDEvent, i, 1) || (connector = getConnector(vDEvent)) == null) {
            return;
        }
        connector.setOnce(vDEvent);
    }

    public void set(VDEvent vDEvent, int i) {
        VDConnector connector;
        if (VDValue.isNullEvent(vDEvent)) {
            return;
        }
        vDEvent.createTimeMillis();
        if (!dealDebounce(vDEvent, i, 0) || (connector = getConnector(vDEvent)) == null) {
            return;
        }
        connector.set(vDEvent);
    }

    public VDEvent getOnce(VDEvent vDEvent) {
        VDConnector connector;
        if (VDValue.isNullEvent(vDEvent) || (connector = getConnector(vDEvent)) == null) {
            return null;
        }
        return connector.getOnce(vDEvent);
    }

    public void get(VDEvent vDEvent, int i, VDGetListener vDGetListener) {
        VDConnector connector;
        if (!VDValue.isNullEvent(vDEvent) && vDGetListener != null && (connector = getConnector(vDEvent)) != null) {
            connector.get(vDEvent, i, vDGetListener);
        }
    }

    public void getList(ArrayList<VDEvent> arrayList, int i, VDGetListListener vDGetListListener) {
        if (arrayList == null || arrayList.size() <= 0 || vDGetListListener == null) {
            return;
        }
        synchronized (this.mListenerMap) {
            GetListListenerInfo getListListenerInfo = new GetListListenerInfo(vDGetListListener, i);
            this.mListenerMap.put(getListListenerInfo, arrayList);
            this.mListenerMapClone.put(getListListenerInfo, (ArrayList) arrayList.clone());
        }
        for (VDEvent next : arrayList) {
            VDConnector connector = getConnector(next);
            if (connector != null) {
                connector.get(next, -1, new VDGetListener() {
                    @Override
                    public void onVDGet(VDEvent vDEvent, int i2) {
                        VDRouter.this.dealGetListCallback(vDEvent);
                    }
                });
            }
        }
    }

    public void dealGetListCallback(VDEvent vDEvent) {
        HashMap<GetListListenerInfo, ArrayList<VDEvent>> hashMap = new HashMap<>();
        synchronized (this.mListenerMap) {
            Iterator<Map.Entry<GetListListenerInfo, ArrayList<VDEvent>>> it = this.mListenerMap.entrySet().iterator();
            Iterator<Map.Entry<GetListListenerInfo, ArrayList<VDEvent>>> it2 = this.mListenerMapClone.entrySet().iterator();
            while (it2.hasNext() && it.hasNext()) {
                Map.Entry<GetListListenerInfo, ArrayList<VDEvent>> next = it.next();
                Map.Entry<GetListListenerInfo, ArrayList<VDEvent>> next2 = it2.next();
                ArrayList<VDEvent> value = next.getValue();
                ArrayList<VDEvent> value2 = next2.getValue();
                for (VDEvent next3 : value) {
                    if (next3.getId() == vDEvent.getId()) {
                        next3.setPayload(vDEvent.getPayload());
                    }
                }
                int i = 0;
                while (i < value2.size()) {
                    if (value2.get(i).getId() == vDEvent.getId()) {
                        value2.remove(i);
                        i--;
                    }
                    i++;
                }
                if (value2.size() <= 0) {
                    hashMap.put(next.getKey(), value);
                    it.remove();
                    it2.remove();
                }
            }
        }
        for (Map.Entry<GetListListenerInfo, ArrayList<VDEvent>> entry : hashMap.entrySet()) {
            final GetListListenerInfo getListListenerInfo = entry.getKey();
            final ArrayList<VDEvent> arrayList = entry.getValue();
            if (getListListenerInfo.threadType == VDThreadType.MAIN_THREAD || getListListenerInfo.threadType == VDThreadType.MAIN_AND_CHILD_THREAD) {
                if (isMainThread()) {
                    getListListenerInfo.listener.onVDGetList(arrayList, VDThreadType.MAIN_THREAD);
                } else {
                    HashMap hashMap2 = new HashMap();
                    hashMap2.put(getListListenerInfo, arrayList);
                    Message obtainMessage = this.mMainThreadHandler.obtainMessage();
                    obtainMessage.what = VDValueVR.AsrStatus.ACTIVE;
                    obtainMessage.obj = hashMap2;
                    this.mMainThreadHandler.sendMessage(obtainMessage);
                }
            }
            if (getListListenerInfo.threadType == VDThreadType.CHILD_THREAD || getListListenerInfo.threadType == VDThreadType.MAIN_AND_CHILD_THREAD) {
                this.mThreadPoolExecutor.execute(new Runnable() {
                    @Override
                    public void run() {
                        getListListenerInfo.listener.onVDGetList(arrayList, VDThreadType.CHILD_THREAD);
                    }
                });
            }
        }
    }

    public void addSubscribe(VDEvent vDEvent, int i) {
        if (VDValue.isNullEvent(vDEvent)) {
            return;
        }
        vDEvent.setThreadType(i);
        VDConnector connector = getConnector(vDEvent);
        if (connector != null) {
            connector.addSubscribe(vDEvent);
        }
    }

    public void removeSubscribe(VDEvent vDEvent) {
        VDConnector connector;
        if (VDValue.isNullEvent(vDEvent) || (connector = getConnector(vDEvent)) == null) {
            return;
        }
        connector.removeSubscribe(vDEvent);
    }

    public void subscribeCommit() {
        Iterator<VDConnector> it = this.mVDConnectorList.iterator();
        while (it.hasNext()) {
            it.next().subscribeCommit();
        }
    }

    public void subscribe(VDEvent vDEvent, IVDBusNotify.Stub stub) {
        VDConnector connector;
        if (!VDValue.isNullEvent(vDEvent) && stub != null && (connector = getConnector(vDEvent)) != null) {
            connector.subscribe(vDEvent, stub);
        }
    }

    public void unsubscribe(VDEvent vDEvent, IVDBusNotify.Stub stub) {
        VDConnector connector;
        if (stub != null && (connector = getConnector(vDEvent)) != null) {
            connector.unsubscribe(vDEvent, stub);
        }
    }

    public boolean bindService(VDServiceDef.ServiceType serviceType) {
        VDConnector connector = getConnector(serviceType);
        if (connector != null) {
            return connector.bindService();
        }
        return false;
    }

    public boolean unbindService(VDServiceDef.ServiceType serviceType) {
        VDConnector connector = getConnector(serviceType);
        if (connector != null) {
            return connector.unbindService();
        }
        return false;
    }

    public boolean isServiceConnected(VDServiceDef.ServiceType serviceType) {
        VDConnector connector = getConnector(serviceType);
        if (connector != null) {
            return connector.isServiceConnected();
        }
        return false;
    }

    public void registerVDNotifyListener(VDNotifyListener vDNotifyListener) {
        Iterator<VDConnector> it = this.mVDConnectorList.iterator();
        while (it.hasNext()) {
            it.next().registerVDNotifyListener(vDNotifyListener);
        }
    }

    public void unregisterVDNotifyListener(VDNotifyListener vDNotifyListener) {
        Iterator<VDConnector> it = this.mVDConnectorList.iterator();
        while (it.hasNext()) {
            it.next().unregisterVDNotifyListener(vDNotifyListener);
        }
    }

    public void registerVDCallbackListener(VDCallbackListener vDCallbackListener) {
        Iterator<VDConnector> it = this.mVDConnectorList.iterator();
        while (it.hasNext()) {
            it.next().registerVDCallbackListener(vDCallbackListener);
        }
    }

    public void unregisterVDCallbackListener(VDCallbackListener vDCallbackListener) {
        Iterator<VDConnector> it = this.mVDConnectorList.iterator();
        while (it.hasNext()) {
            it.next().unregisterVDCallbackListener(vDCallbackListener);
        }
    }

    public void registerVDBindListener(VDBindListener vDBindListener) {
        Iterator<VDConnector> it = this.mVDConnectorList.iterator();
        while (it.hasNext()) {
            it.next().registerVDBindListener(vDBindListener);
        }
    }

    public void unregisterVDBindListener(VDBindListener vDBindListener) {
        Iterator<VDConnector> it = this.mVDConnectorList.iterator();
        while (it.hasNext()) {
            it.next().unregisterVDBindListener(vDBindListener);
        }
    }

    public VDConnector getConnector(VDEvent vDEvent) {
        int id = vDEvent.getId() >> 16;
        VDConnector vDConnector = this.mCurVDConnector;
        if (vDConnector != null && vDConnector.getServiceInfo().getServiceType().getValue() == id) {
            return vDConnector;
        }
        if (id >= this.mVDConnectorList.size()) {
            return null;
        }
        VDConnector vDConnector2 = this.mVDConnectorList.get(id);
        this.mCurVDConnector = vDConnector2;
        return vDConnector2;
    }

    private VDConnector getConnector(VDServiceDef.ServiceType serviceType) {
        VDConnector vDConnector = this.mCurVDConnector;
        if (vDConnector != null && vDConnector.getServiceInfo().getServiceType() == serviceType) {
            return vDConnector;
        }
        int value = serviceType.getValue();
        if (value >= this.mVDConnectorList.size()) {
            return null;
        }
        VDConnector vDConnector2 = this.mVDConnectorList.get(value);
        this.mCurVDConnector = vDConnector2;
        return vDConnector2;
    }

    private boolean dealDebounce(VDEvent vDEvent, int i, int i2) {
        if (i <= 0) {
            return true;
        }
        synchronized (this.mDebounceList) {
            for (VDEvent next : this.mDebounceList) {
                if (next.getId() == vDEvent.getId()) {
                    this.mDebounceHandler.removeMessages(vDEvent.getId());
                    long j = i;
                    if (Math.abs(vDEvent.getTimeMillis() - next.getTimeMillis()) < j) {
                        Message obtainMessage = this.mDebounceHandler.obtainMessage();
                        obtainMessage.what = vDEvent.getId();
                        obtainMessage.obj = vDEvent;
                        obtainMessage.arg1 = i2;
                        this.mDebounceHandler.sendMessageDelayed(obtainMessage, j);
                        return false;
                    }
                    this.mDebounceList.remove(next);
                }
            }
            this.mDebounceList.add(0, vDEvent);
            if (this.mDebounceList.size() > 10) {
                this.mDebounceList.remove(10);
            }
            return true;
        }
    }

    private boolean isMainThread() {
        return Looper.getMainLooper() == Looper.myLooper();
    }

    public class GetListListenerInfo {
        public VDGetListListener listener;
        public int threadType;

        public GetListListenerInfo(VDGetListListener vDGetListListener, int i) {
            this.listener = vDGetListListener;
            this.threadType = i;
        }
    }
}

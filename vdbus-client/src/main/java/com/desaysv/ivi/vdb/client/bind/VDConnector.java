package com.desaysv.ivi.vdb.client.bind;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.os.RemoteException;
import android.text.TextUtils;
import com.desaysv.ivi.vdb.IVDBus;
import com.desaysv.ivi.vdb.IVDBusCallback;
import com.desaysv.ivi.vdb.IVDBusNotify;
import com.desaysv.ivi.vdb.client.listener.VDBindListener;
import com.desaysv.ivi.vdb.client.listener.VDCallbackListener;
import com.desaysv.ivi.vdb.client.listener.VDGetListener;
import com.desaysv.ivi.vdb.client.listener.VDNotifyListener;
import com.desaysv.ivi.vdb.event.VDEvent;
import com.desaysv.ivi.vdb.event.base.VDValue;
import com.desaysv.ivi.vdb.event.id.vr.VDValueVR;
import com.desaysv.ivi.vdb.utils.VDConfigUtil;
import com.desaysv.ivi.vdb.utils.VDServiceUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ThreadPoolExecutor;

public class VDConnector {
    public static final int RECEIVER_EXPORTED = 2;
    private Handler mChildThreadHandler;
    private Context mContext;
    private HandlerThread mDispatchEventThread;
    private IVDBusCallback.Stub mICallback;
    private VDServiceDef.ServiceInfo mServiceInfo;
    private ThreadPoolExecutor mThreadPoolExecutor;
    private final int RECONNECT_TOTAL = 10;
    private final int RECONNECT_SPACE = 3000;
    private final int MSG_RECONNECT_SERVICE = VDValueVR.AsrStatus.ACTIVE;
    private final int MSG_DISPATCH_EVENT = 2000;
    private final int MSG_DISPATCH_GET_EVENT = 3000;
    private int mPid = Process.myPid();
    private IVDBus mIVDBus = null;
    private BinderDeathRecipient mDeathRecipient = new BinderDeathRecipient();
    private RebootReceiver mRebootReceiver = null;
    private int mReconnectCount = 0;
    private boolean mKeepBind = false;
    private boolean mIsSubscribeModified = false;
    private ArrayList<VDNotifyListener> mVDNotifyListenerList = new ArrayList<>();
    private ArrayList<VDCallbackListener> mVDCallbackListenerList = new ArrayList<>();
    private ArrayList<VDBindListener> mVDBindListenerList = new ArrayList<>();
    private ArrayList<VDEvent> mSetBuffer = new ArrayList<>();
    private ArrayList<VDEvent> mGetBuffer = new ArrayList<>();
    private ArrayList<VDEvent> mSubscribeBuffer = new ArrayList<>();
    private ArrayList<VDEvent> mThreadSubscribeBuffer = new ArrayList<>();
    private ArrayList<LocalCallback> mLocalCallbackList = new ArrayList<>();
    private Map<Integer, ArrayList<GetListenerInfo>> mGetMap = new HashMap();
    private Handler mMainThreadHandler = new Handler() {
        @Override
        public void handleMessage(Message message) {
            super.handleMessage(message);
            int i = message.what;
            if (i == 1000) {
                if (VDConnector.this.mReconnectCount >= 10) {
                    VDConnector.this.mReconnectCount = 0;
                    return;
                } else {
                    VDConnector.access$108(VDConnector.this);
                    VDConnector.this.bindService();
                    return;
                }
            }
            if (i == 2000) {
                VDConnector.this.dispatchEvent((VDEvent) message.obj, VDThreadType.MAIN_THREAD);
                return;
            }
            if (i != 3000) {
                return;
            }
            Iterator it = ((Map) message.obj).entrySet().iterator();
            if (it.hasNext()) {
                Map.Entry entry = (Map.Entry) it.next();
                ((VDGetListener) entry.getKey()).onVDGet((VDEvent) entry.getValue(), VDThreadType.MAIN_THREAD);
            }
        }
    };
    private ServiceConnection mServiceConn = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName componentName, IBinder iBinder) {
            try {
                iBinder.linkToDeath(VDConnector.this.mDeathRecipient, 0);
                VDConnector.this.mIVDBus = IVDBus.Stub.asInterface(iBinder);
                VDConnector.this.stopReconnect();
                VDConnector.this.onVDBusConnected();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        @Override
        public void onServiceDisconnected(ComponentName componentName) {
            VDConnector.this.mIVDBus = null;
        }
    };

    static int access$108(VDConnector vDConnector) {
        int i = vDConnector.mReconnectCount;
        vDConnector.mReconnectCount = i + 1;
        return i;
    }

    private void createDispatchEventThread() {
        if (this.mDispatchEventThread == null) {
            HandlerThread handlerThread = new HandlerThread("VDBus_DISPATCH");
            this.mDispatchEventThread = handlerThread;
            handlerThread.start();
            this.mChildThreadHandler = new Handler(this.mDispatchEventThread.getLooper()) {
                @Override
                public void handleMessage(Message message) {
                    super.handleMessage(message);
                    if (message.what != 2000) {
                        return;
                    }
                    VDConnector.this.dispatchEvent((VDEvent) message.obj, VDThreadType.CHILD_THREAD);
                }
            };
        }
    }

    public VDConnector(Context context, VDServiceDef.ServiceInfo serviceInfo, ThreadPoolExecutor threadPoolExecutor) {
        this.mContext = null;
        this.mServiceInfo = null;
        this.mICallback = null;
        this.mContext = context;
        this.mServiceInfo = serviceInfo;
        this.mThreadPoolExecutor = threadPoolExecutor;
        this.mICallback = new IVDBusCallback.Stub() {
            @Override
            public void onVDBusCallback(VDEvent vDEvent) {
                if (vDEvent.getPayload() != null) {
                    vDEvent.getPayload().setClassLoader(VDEvent.class.getClassLoader());
                }
                synchronized (VDConnector.this.mVDCallbackListenerList) {
                    for (int i = 0; i < VDConnector.this.mVDCallbackListenerList.size(); i++) {
                        VDCallbackListener vDCallbackListener = (VDCallbackListener) VDConnector.this.mVDCallbackListenerList.get(i);
                        if (vDCallbackListener != null) {
                            vDCallbackListener.onVDCallback(vDEvent);
                        }
                    }
                }
            }

            @Override
            public void onVDBusNotify(VDEvent vDEvent) {
                if (vDEvent.getPayload() != null) {
                    vDEvent.getPayload().setClassLoader(VDEvent.class.getClassLoader());
                }
                if (VDConfigUtil.UNIT_TEST_MODE) {
                    VDConnector.this.dispatchEvent(vDEvent, VDThreadType.MAIN_THREAD);
                    return;
                }
                int i = VDThreadType.MAIN_THREAD;
                synchronized (VDConnector.this.mThreadSubscribeBuffer) {
                    for (VDEvent vDEvent2 : VDConnector.this.mThreadSubscribeBuffer) {
                        if (vDEvent.getId() == vDEvent2.getId()) {
                            int i2 = vDEvent2.getThreadType();
                            i = i2;
                            break;
                        }
                    }
                }
                if (i == VDThreadType.MAIN_THREAD || i == VDThreadType.MAIN_AND_CHILD_THREAD) {
                    Message obtainMessage = VDConnector.this.mMainThreadHandler.obtainMessage();
                    obtainMessage.what = 2000;
                    obtainMessage.obj = vDEvent;
                    VDConnector.this.mMainThreadHandler.sendMessage(obtainMessage);
                }
                if (i == VDThreadType.CHILD_THREAD || i == VDThreadType.MAIN_AND_CHILD_THREAD) {
                    Message obtainMessage2 = VDConnector.this.mChildThreadHandler.obtainMessage();
                    obtainMessage2.what = 2000;
                    obtainMessage2.obj = vDEvent;
                    VDConnector.this.mChildThreadHandler.sendMessage(obtainMessage2);
                }
            }
        };
        registerReceiver();
    }

    public void release() {
        HandlerThread handlerThread = this.mDispatchEventThread;
        if (handlerThread != null) {
            handlerThread.quit();
        }
        unregisterReceiver();
    }

    public void keepBind(boolean z) {
        this.mKeepBind = z;
    }

    public VDServiceDef.ServiceInfo getServiceInfo() {
        return this.mServiceInfo;
    }

    public void setOnce(VDEvent vDEvent) {
        if (!this.mServiceInfo.isExist()) {
            return;
        }
        if (this.mIVDBus == null) {
            bindService();
        }
        boolean z = false;
        boolean z2 = true;
        try {
            IVDBus iVDBus = this.mIVDBus;
            if (iVDBus != null) {
                iVDBus.set(vDEvent);
            } else {
                z = true;
            }
            z2 = z;
        } catch (RemoteException e) {
            e.printStackTrace();
        }
        if (z2) {
            bindService();
        }
    }

    public void set(VDEvent vDEvent) {
        if (!this.mServiceInfo.isExist()) {
            return;
        }
        if (this.mIVDBus == null) {
            bindService();
        }
        boolean z = false;
        boolean z2 = true;
        try {
            IVDBus iVDBus = this.mIVDBus;
            if (iVDBus != null) {
                iVDBus.set(vDEvent);
            } else {
                z = true;
            }
            z2 = z;
        } catch (RemoteException e) {
            e.printStackTrace();
        }
        if (z2) {
            synchronized (this.mSetBuffer) {
                for (VDEvent next : this.mSetBuffer) {
                    if (vDEvent.getId() == next.getId()) {
                        this.mSetBuffer.remove(next);
                        break;
                    }
                }
                this.mSetBuffer.add(vDEvent);
            }
            bindService();
        }
    }

    public VDEvent getOnce(VDEvent vDEvent) {
        VDEvent vDEvent2 = null;
        if (!this.mServiceInfo.isExist()) {
            return null;
        }
        if (this.mIVDBus == null) {
            bindService();
        }
        boolean z = false;
        boolean z2 = true;
        try {
            IVDBus iVDBus = this.mIVDBus;
            if (iVDBus != null) {
                VDEvent vDEvent3 = iVDBus.get(vDEvent);
                try {
                    if (VDValue.isNullEvent(vDEvent3)) {
                        return null;
                    }
                    if (vDEvent3.getPayload() != null) {
                        vDEvent3.getPayload().setClassLoader(VDEvent.class.getClassLoader());
                    }
                    vDEvent2 = vDEvent3;
                    if (z2) {
                        bindService();
                    }
                    return vDEvent2;
                } catch (Exception e) {
                    vDEvent2 = vDEvent3;
                    e.printStackTrace();
                    return vDEvent2;
                }
            }
            z = true;
            z2 = z;
        } catch (RuntimeException e2) {
            throw e2;
        } catch (Exception e3) {
        }
        if (z2) {
            bindService();
        }
        return vDEvent2;
    }

    public void get(VDEvent vDEvent, int i, VDGetListener vDGetListener) {
        ArrayList<GetListenerInfo> arrayList;
        VDEvent vDEvent2 = null;
        if (!this.mServiceInfo.isExist()) {
            callbackGet(null, i, vDGetListener);
            return;
        }
        if (this.mIVDBus == null) {
            bindService();
        }
        boolean z = false;
        boolean z2 = true;
        try {
            IVDBus iVDBus = this.mIVDBus;
            if (iVDBus != null) {
                VDEvent vDEvent3 = iVDBus.get(vDEvent);
                if (!VDValue.isNullEvent(vDEvent3)) {
                    if (vDEvent3.getPayload() != null) {
                        vDEvent3.getPayload().setClassLoader(VDEvent.class.getClassLoader());
                    }
                    vDEvent2 = vDEvent3;
                }
                callbackGet(vDEvent2, i, vDGetListener);
            } else {
                z = true;
            }
            z2 = z;
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (z2) {
            synchronized (this.mGetBuffer) {
                if (this.mGetMap.containsKey(Integer.valueOf(vDEvent.getId()))) {
                    arrayList = this.mGetMap.get(Integer.valueOf(vDEvent.getId()));
                } else {
                    arrayList = new ArrayList<>();
                    this.mGetMap.put(Integer.valueOf(vDEvent.getId()), arrayList);
                }
                arrayList.add(new GetListenerInfo(vDGetListener, i));
                for (VDEvent next : this.mGetBuffer) {
                    if (vDEvent.getId() == next.getId()) {
                        this.mGetBuffer.remove(next);
                        break;
                    }
                }
                this.mGetBuffer.add(vDEvent);
            }
            bindService();
        }
    }

    public void addSubscribe(VDEvent vDEvent) {
        if (!this.mServiceInfo.isExist()) {
            return;
        }
        synchronized (this.mSubscribeBuffer) {
            Iterator<VDEvent> it = this.mSubscribeBuffer.iterator();
            while (it.hasNext()) {
                if (vDEvent.getId() == it.next().getId()) {
                    return;
                }
            }
            this.mSubscribeBuffer.add(vDEvent);
            this.mIsSubscribeModified = true;
            synchronized (this.mThreadSubscribeBuffer) {
                if (vDEvent.getThreadType() == VDThreadType.CHILD_THREAD || vDEvent.getThreadType() == VDThreadType.MAIN_AND_CHILD_THREAD) {
                    this.mThreadSubscribeBuffer.add(vDEvent);
                }
            }
        }
    }

    public void removeSubscribe(VDEvent vDEvent) {
        if (!this.mServiceInfo.isExist()) {
            return;
        }
        synchronized (this.mSubscribeBuffer) {
            for (VDEvent next : this.mSubscribeBuffer) {
                if (vDEvent.getId() == next.getId()) {
                    this.mSubscribeBuffer.remove(next);
                    this.mIsSubscribeModified = true;
                    break;
                }
            }
        }
        synchronized (this.mThreadSubscribeBuffer) {
            for (VDEvent next2 : this.mThreadSubscribeBuffer) {
                if (vDEvent.getId() == next2.getId()) {
                    this.mThreadSubscribeBuffer.remove(next2);
                    break;
                }
            }
        }
    }

    public void subscribeCommit() {
        if (!this.mServiceInfo.isExist()) {
            return;
        }
        synchronized (this.mSubscribeBuffer) {
            if (this.mIsSubscribeModified) {
                this.mIsSubscribeModified = false;
                createDispatchEventThread();
                if (this.mIVDBus == null) {
                    if (this.mServiceInfo.isSystemService()) {
                        bindService();
                    } else {
                        sendCheckBootBroadcast();
                    }
                }
                try {
                    IVDBus iVDBus = this.mIVDBus;
                    if (iVDBus != null) {
                        iVDBus.subscribe(changeSubscribeBuffer(this.mSubscribeBuffer), this.mPid, this.mContext.getPackageName(), this.mICallback);
                    }
                } catch (RemoteException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    public void subscribe(VDEvent vDEvent, IVDBusNotify.Stub stub) {
        if (!this.mServiceInfo.isExist()) {
            return;
        }
        if (this.mIVDBus == null) {
            if (this.mServiceInfo.isSystemService()) {
                bindService();
            } else {
                sendCheckBootBroadcast();
            }
        }
        boolean z = false;
        boolean z2 = true;
        try {
            IVDBus iVDBus = this.mIVDBus;
            if (iVDBus != null) {
                iVDBus.subscribeCustomizedEvent(vDEvent, stub);
            } else {
                z = true;
            }
            z2 = z;
        } catch (RemoteException e) {
            e.printStackTrace();
        }
        if (z2) {
            synchronized (this.mLocalCallbackList) {
                for (LocalCallback next : this.mLocalCallbackList) {
                    if (vDEvent == next.getEvent() && stub == next.getCallback()) {
                        this.mLocalCallbackList.remove(next);
                        break;
                    }
                }
                this.mLocalCallbackList.add(new LocalCallback(vDEvent, stub));
            }
        }
    }

    public void unsubscribe(VDEvent vDEvent, IVDBusNotify.Stub stub) {
        if (!this.mServiceInfo.isExist()) {
            return;
        }
        try {
            IVDBus iVDBus = this.mIVDBus;
            if (iVDBus != null) {
                iVDBus.unsubscribeCustomizedEvent(vDEvent, stub);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void registerVDNotifyListener(VDNotifyListener vDNotifyListener) {
        synchronized (this.mVDNotifyListenerList) {
            if (!this.mVDNotifyListenerList.contains(vDNotifyListener)) {
                this.mVDNotifyListenerList.add(vDNotifyListener);
            }
        }
    }

    public void unregisterVDNotifyListener(VDNotifyListener vDNotifyListener) {
        synchronized (this.mVDNotifyListenerList) {
            this.mVDNotifyListenerList.remove(vDNotifyListener);
        }
    }

    public void registerVDCallbackListener(VDCallbackListener vDCallbackListener) {
        synchronized (this.mVDCallbackListenerList) {
            if (!this.mVDCallbackListenerList.contains(vDCallbackListener)) {
                this.mVDCallbackListenerList.add(vDCallbackListener);
            }
        }
    }

    public void unregisterVDCallbackListener(VDCallbackListener vDCallbackListener) {
        synchronized (this.mVDCallbackListenerList) {
            this.mVDCallbackListenerList.remove(vDCallbackListener);
        }
    }

    public void registerVDBindListener(VDBindListener vDBindListener) {
        synchronized (this.mVDBindListenerList) {
            if (!this.mVDBindListenerList.contains(vDBindListener)) {
                this.mVDBindListenerList.add(vDBindListener);
            }
        }
    }

    public void unregisterVDBindListener(VDBindListener vDBindListener) {
        synchronized (this.mVDBindListenerList) {
            this.mVDBindListenerList.remove(vDBindListener);
        }
    }

    public boolean bindService() {
        if (this.mIVDBus != null) {
            return true;
        }
        startReconnect();
        if (this.mServiceInfo.isSystemService()) {
            IBinder serviceFromServiceManager = VDServiceUtil.getServiceFromServiceManager(this.mServiceInfo.getServiceName());
            if (serviceFromServiceManager != null) {
                try {
                    serviceFromServiceManager.linkToDeath(this.mDeathRecipient, 0);
                    if (serviceFromServiceManager != null) {
                        try {
                            this.mIVDBus = IVDBus.Stub.asInterface(serviceFromServiceManager);
                            stopReconnect();
                            onVDBusConnected();
                        } catch (Exception e) {
                            e.printStackTrace();
                            return false;
                        }
                    }
                } catch (Exception e2) {
                    e2.printStackTrace();
                    return false;
                }
            } else {
                return false;
            }
        } else {
            Intent intent = new Intent();
            intent.setAction(this.mServiceInfo.getServiceAction());
            intent.setPackage(this.mServiceInfo.getPackageName());
            if (Build.VERSION.SDK_INT >= 26) {
                this.mContext.startForegroundService(intent);
            } else {
                this.mContext.startService(intent);
            }
            this.mContext.bindService(intent, this.mServiceConn, 1);
        }
        return true;
    }

    public boolean unbindService() {
        try {
            if (this.mIVDBus != null) {
                synchronized (this.mSubscribeBuffer) {
                    this.mSubscribeBuffer.clear();
                    this.mIVDBus.subscribe(changeSubscribeBuffer(this.mSubscribeBuffer), this.mPid, this.mContext.getPackageName(), this.mICallback);
                }
                synchronized (this.mThreadSubscribeBuffer) {
                    this.mThreadSubscribeBuffer.clear();
                }
                this.mIVDBus = null;
            }
            if (this.mServiceInfo.isSystemService()) {
                return true;
            }
            this.mContext.unbindService(this.mServiceConn);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean isServiceConnected() {
        return this.mIVDBus != null;
    }

    public void startReconnect() {
        this.mMainThreadHandler.removeMessages(VDValueVR.AsrStatus.ACTIVE);
        this.mMainThreadHandler.sendEmptyMessageDelayed(VDValueVR.AsrStatus.ACTIVE, 3000L);
    }

    public void stopReconnect() {
        this.mReconnectCount = 0;
        this.mMainThreadHandler.removeMessages(VDValueVR.AsrStatus.ACTIVE);
    }

    public class BinderDeathRecipient implements IBinder.DeathRecipient {
        private BinderDeathRecipient() {
        }

        @Override
        public void binderDied() {
            if (VDConnector.this.mIVDBus != null) {
                VDConnector.this.mIVDBus.asBinder().unlinkToDeath(VDConnector.this.mDeathRecipient, 0);
                VDConnector.this.mIVDBus = null;
            }
            VDConnector.this.onVDBusDisconnected();
            if (!VDConnector.this.mServiceInfo.isSystemService()) {
                if (VDConnector.this.mKeepBind) {
                    VDConnector.this.startReconnect();
                    return;
                }
                return;
            }
            VDConnector.this.startReconnect();
        }
    }

    public void onVDBusConnected() {
        synchronized (this.mSubscribeBuffer) {
            try {
                this.mIVDBus.subscribe(changeSubscribeBuffer(this.mSubscribeBuffer), this.mPid, this.mContext.getPackageName(), this.mICallback);
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
        synchronized (this.mSetBuffer) {
            try {
                Iterator<VDEvent> it = this.mSetBuffer.iterator();
                while (it.hasNext()) {
                    this.mIVDBus.set(it.next());
                }
            } catch (RemoteException e2) {
                e2.printStackTrace();
            }
            this.mSetBuffer.clear();
        }
        synchronized (this.mGetBuffer) {
            try {
                for (VDEvent next : this.mGetBuffer) {
                    dispatchGet(next, this.mIVDBus.get(next));
                }
            } catch (Exception e3) {
                e3.printStackTrace();
            }
            this.mGetBuffer.clear();
        }
        synchronized (this.mVDBindListenerList) {
            for (VDBindListener next2 : this.mVDBindListenerList) {
                if (next2 != null) {
                    next2.onVDConnected(this.mServiceInfo.getServiceType());
                }
            }
        }
        synchronized (this.mLocalCallbackList) {
            try {
                for (LocalCallback next3 : this.mLocalCallbackList) {
                    this.mIVDBus.subscribeCustomizedEvent(next3.getEvent(), next3.getCallback());
                }
            } catch (RemoteException e4) {
                e4.printStackTrace();
            }
            this.mLocalCallbackList.clear();
        }
    }

    public void onVDBusDisconnected() {
        synchronized (this.mVDBindListenerList) {
            for (VDBindListener next : this.mVDBindListenerList) {
                if (next != null) {
                    next.onVDDisconnected(this.mServiceInfo.getServiceType());
                }
            }
        }
    }

    public void dispatchEvent(VDEvent vDEvent, int i) {
        synchronized (this.mVDNotifyListenerList) {
            for (int i2 = 0; i2 < this.mVDNotifyListenerList.size(); i2++) {
                VDNotifyListener vDNotifyListener = this.mVDNotifyListenerList.get(i2);
                if (vDNotifyListener != null) {
                    vDNotifyListener.onVDNotify(vDEvent, i);
                }
            }
        }
    }

    private void dispatchGet(VDEvent vDEvent, VDEvent vDEvent2) {
        if (VDValue.isNullEvent(vDEvent2)) {
            vDEvent2 = null;
        } else if (vDEvent2.getPayload() != null) {
            vDEvent2.getPayload().setClassLoader(VDEvent.class.getClassLoader());
        }
        ArrayList<GetListenerInfo> arrayList = this.mGetMap.get(Integer.valueOf(vDEvent.getId()));
        if (arrayList != null) {
            for (GetListenerInfo next : arrayList) {
                callbackGet(vDEvent2, next.threadType, next.listener);
            }
            this.mGetMap.remove(Integer.valueOf(vDEvent.getId()));
        }
    }

    private void callbackGet(final VDEvent vDEvent, int i, final VDGetListener vDGetListener) {
        if (i == -1) {
            vDGetListener.onVDGet(vDEvent, i);
            return;
        }
        if (i == VDThreadType.MAIN_THREAD || i == VDThreadType.MAIN_AND_CHILD_THREAD) {
            if (isMainThread()) {
                vDGetListener.onVDGet(vDEvent, VDThreadType.MAIN_THREAD);
            } else {
                HashMap hashMap = new HashMap();
                hashMap.put(vDGetListener, vDEvent);
                if (VDConfigUtil.UNIT_TEST_MODE) {
                    vDGetListener.onVDGet(vDEvent, VDThreadType.MAIN_THREAD);
                } else {
                    Message obtainMessage = this.mMainThreadHandler.obtainMessage();
                    obtainMessage.what = 3000;
                    obtainMessage.obj = hashMap;
                    this.mMainThreadHandler.sendMessage(obtainMessage);
                }
            }
        }
        if (i == VDThreadType.CHILD_THREAD || i == VDThreadType.MAIN_AND_CHILD_THREAD) {
            this.mThreadPoolExecutor.execute(new Runnable() {
                @Override
                public void run() {
                    vDGetListener.onVDGet(vDEvent, VDThreadType.CHILD_THREAD);
                }
            });
        }
    }

    private boolean isMainThread() {
        return Looper.getMainLooper() == Looper.myLooper();
    }

    private void registerReceiver() {
        if (TextUtils.isEmpty(this.mServiceInfo.getServiceReboot()) || this.mRebootReceiver != null) {
            return;
        }
        this.mRebootReceiver = new RebootReceiver();
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(this.mServiceInfo.getServiceReboot());
        if (Build.VERSION.SDK_INT >= 34) {
            this.mContext.registerReceiver(this.mRebootReceiver, intentFilter, 2);
        } else {
            this.mContext.registerReceiver(this.mRebootReceiver, intentFilter);
        }
    }

    private void unregisterReceiver() {
        RebootReceiver rebootReceiver = this.mRebootReceiver;
        if (rebootReceiver == null) {
            return;
        }
        this.mContext.unregisterReceiver(rebootReceiver);
        this.mRebootReceiver = null;
    }

    private void sendCheckBootBroadcast() {
        String serviceAction = this.mServiceInfo.getServiceAction();
        if (!isSystemApp()) {
            serviceAction = serviceAction + VDServiceDef.SUFFIX_USER_APP_BROADCAST;
        }
        Intent intent = new Intent();
        intent.setAction(serviceAction);
        intent.setPackage(this.mServiceInfo.getPackageName());
        intent.putExtra("client", this.mContext.getPackageName());
        this.mContext.sendBroadcast(intent);
    }

    public class RebootReceiver extends BroadcastReceiver {
        private RebootReceiver() {
        }

        @Override
        public void onReceive(Context context, Intent intent) {
            int size;
            int size2;
            int size3;
            int size4;
            if (VDConnector.this.mIVDBus == null) {
                synchronized (VDConnector.this.mSubscribeBuffer) {
                    size = VDConnector.this.mSubscribeBuffer.size();
                }
                synchronized (VDConnector.this.mLocalCallbackList) {
                    size2 = VDConnector.this.mLocalCallbackList.size();
                }
                synchronized (VDConnector.this.mSetBuffer) {
                    size3 = VDConnector.this.mSetBuffer.size();
                }
                synchronized (VDConnector.this.mGetBuffer) {
                    size4 = VDConnector.this.mGetBuffer.size();
                }
                if (size > 0 || size2 > 0 || size3 > 0 || size4 > 0) {
                    VDConnector.this.bindService();
                }
            }
        }
    }

    private int[] changeSubscribeBuffer(ArrayList<VDEvent> arrayList) {
        int i = 0;
        if (arrayList == null || arrayList.size() <= 0) {
            return new int[0];
        }
        int[] iArr = new int[arrayList.size()];
        Iterator<VDEvent> it = arrayList.iterator();
        while (it.hasNext()) {
            iArr[i] = it.next().getId();
            i++;
        }
        return iArr;
    }

    private boolean isSystemApp() {
        String packageName = this.mContext.getPackageName();
        PackageManager packageManager = this.mContext.getPackageManager();
        try {
            ApplicationInfo applicationInfo = packageManager.getApplicationInfo(packageName, 0);
            boolean isSystemApp = (applicationInfo.flags & 1) > 0;
            return isSystemApp;
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
            return false;
        }
    }

    public class GetListenerInfo {
        public VDGetListener listener;
        public int threadType;

        public GetListenerInfo(VDGetListener vDGetListener, int i) {
            this.listener = vDGetListener;
            this.threadType = i;
        }
    }

    public class LocalCallback {
        private IVDBusNotify.Stub mCallback;
        private VDEvent mEvent;

        public LocalCallback(VDEvent vDEvent, IVDBusNotify.Stub stub) {
            this.mEvent = vDEvent;
            this.mCallback = stub;
        }

        public VDEvent getEvent() {
            return this.mEvent;
        }

        public IVDBusNotify.Stub getCallback() {
            return this.mCallback;
        }
    }
}

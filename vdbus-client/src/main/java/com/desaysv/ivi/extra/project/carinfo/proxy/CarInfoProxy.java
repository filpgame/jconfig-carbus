package com.desaysv.ivi.extra.project.carinfo.proxy;

import android.content.Context;
import android.os.Bundle;
import com.desaysv.ivi.vdb.IVDBus;
import com.desaysv.ivi.vdb.IVDBusNotify;
import com.desaysv.ivi.vdb.client.VDBus;
import com.desaysv.ivi.vdb.client.bind.VDServiceDef;
import com.desaysv.ivi.vdb.client.listener.VDBindListener;
import com.desaysv.ivi.vdb.event.VDEvent;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class CarInfoProxy implements VDBindListener {
    private static volatile CarInfoProxy mInstance;
    private Context mContext = null;
    private IVDBus mAidl = null;
    private boolean mIsServiceConnnected = false;
    private final List<IServiceConnectListener> mConnectListeners = new CopyOnWriteArrayList();

    public static CarInfoProxy getInstance() {
        if (mInstance == null) {
            synchronized (CarInfoProxy.class) {
                if (mInstance == null) {
                    mInstance = new CarInfoProxy();
                }
            }
        }
        return mInstance;
    }

    public void init(Context context) {
        this.mContext = context;
        VDBus.getDefault().init(context);
        VDBus.getDefault().registerVDBindListener(this);
        VDBus.getDefault().bindService(VDServiceDef.ServiceType.CAR_INFO);
    }

    public boolean isServiceConnnected() {
        return this.mIsServiceConnnected;
    }

    public void regServiceConnectListener(IServiceConnectListener iServiceConnectListener) {
        if (iServiceConnectListener != null) {
            synchronized (this.mConnectListeners) {
                this.mConnectListeners.add(iServiceConnectListener);
            }
        }
    }

    public void unRegServiceConnectListener(IServiceConnectListener iServiceConnectListener) {
        if (iServiceConnectListener != null) {
            synchronized (this.mConnectListeners) {
                this.mConnectListeners.remove(iServiceConnectListener);
            }
        }
    }

    public void regCallBack(int i, IVDBusNotify.Stub stub) {
        regCallBack(i, stub, new int[0]);
    }

    public void regCallBack(int i, IVDBusNotify.Stub stub, int[] iArr) {
        Bundle bundle = new Bundle();
        bundle.putIntArray(Constants.CMD_ID_ARRAY, iArr);
        VDBus.getDefault().subscribe(new VDEvent(i, bundle), stub);
    }

    public void unRegCallBack(int i, IVDBusNotify.Stub stub) {
        VDBus.getDefault().unsubscribe(new VDEvent(i, new Bundle()), stub);
    }

    public int getItemValue(int i, int i2) {
        return getItemValues(i, i2)[0];
    }

    public int[] getItemValues(int i, int i2) {
        Bundle payload;
        Bundle bundle = new Bundle();
        bundle.putInt(Constants.CMD_ID, i2);
        VDEvent once = VDBus.getDefault().getOnce(new VDEvent(i, bundle));
        return (once == null || (payload = once.getPayload()) == null || payload.getIntArray(Constants.VALUE) == null) ? new int[]{0} : payload.getIntArray(Constants.VALUE);
    }

    public void sendItemValue(int module, int setting, int value) {
        sendItemValues(module, setting, new int[]{value});
    }

    public void sendItemValues(int i, int i2, int[] iArr) {
        Bundle bundle = new Bundle();
        bundle.putInt(Constants.CMD_ID, i2);
        bundle.putIntArray(Constants.VALUE, iArr);
        VDBus.getDefault().set(new VDEvent(i, bundle));
    }

    @Override
    public void onVDConnected(VDServiceDef.ServiceType serviceType) {
        if (serviceType == VDServiceDef.ServiceType.CAR_INFO) {
            this.mIsServiceConnnected = true;
            synchronized (this.mConnectListeners) {
                for (int i = 0; i < this.mConnectListeners.size(); i++) {
                    this.mConnectListeners.get(i).onServiceConnectedChanged(1);
                }
            }
        }
    }

    @Override
    public void onVDDisconnected(VDServiceDef.ServiceType serviceType) {
        if (serviceType == VDServiceDef.ServiceType.CAR_INFO) {
            this.mIsServiceConnnected = false;
            synchronized (this.mConnectListeners) {
                for (int i = 0; i < this.mConnectListeners.size(); i++) {
                    this.mConnectListeners.get(i).onServiceConnectedChanged(0);
                }
            }
        }
    }
}

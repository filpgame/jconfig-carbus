package com.desaysv.ivi.extra.project.carinfo.proxy;

import android.os.Handler;
import android.os.Message;
import android.util.SparseArray;
import com.desaysv.ivi.vdb.IVDBusNotify;
import com.desaysv.ivi.vdb.event.VDEvent;
import java.lang.ref.WeakReference;
import java.util.ArrayList;

public class CarInfoHelper {
    private static final int NOCHECK_COUNTER_VALUE = -1;
    public static final int TIMER_DELAY_DEFAULT_COUNT = 10;
    private static final int UPDATE_COUNTER_VALUE = 0;
    private final CarInfoCallBack mCarInfoCallBack;
    private final IServiceConnectListener mConnectCallBack;
    private final Handler mHandler;
    private ISpiListener mSpiListener;
    private final SparseArray<SparseArray<Integer>> mListenIDs = new SparseArray<>();
    private final ArrayList<CacheItem> mCacheList = new ArrayList<>();

    public interface ISpiListener {
        void onReceiveSpi(int i, int i2, int i3);
    }

    public static class CacheItem {
        public int cmdId;
        public int[] data;
        public int moduleId;

        public CacheItem(int i, int i2, int[] iArr) {
            this.moduleId = i;
            this.cmdId = i2;
            this.data = iArr;
        }
    }

    public CarInfoHelper() {
        this.mHandler = new CarHandler(this);
        this.mConnectCallBack = new ServiceConnectListener(this);
        this.mCarInfoCallBack = new CarInfoCallBack(this);
    }

    public void listen(int i, int[] iArr) {
        SparseArray<Integer> sparseArray = new SparseArray<>();
        for (int i2 : iArr) {
            sparseArray.put(i2, -1);
        }
        this.mListenIDs.put(i, sparseArray);
    }

    public void start(ISpiListener iSpiListener) {
        this.mSpiListener = iSpiListener;
        regCallBack();
        CarInfoProxy.getInstance().regServiceConnectListener(this.mConnectCallBack);
        CarInfoTimer.getInstance().regTimerCallBack(this);
    }

    public void end() {
        this.mSpiListener = null;
        synchronized (this.mListenIDs) {
            CarInfoTimer.getInstance().unRegTimerCallBack(this);
            CarInfoProxy.getInstance().unRegServiceConnectListener(this.mConnectCallBack);
            for (int i = 0; i < this.mListenIDs.size(); i++) {
                CarInfoProxy.getInstance().unRegCallBack(this.mListenIDs.keyAt(i), this.mCarInfoCallBack);
            }
        }
    }

    public void setDelayTimerCount(int i, int i2, int i3) {
        synchronized (this.mListenIDs) {
            if (this.mListenIDs.get(i) != null) {
                this.mListenIDs.get(i).put(i2, Integer.valueOf(i3));
            }
        }
    }

    public void setDelayResponse(int i, int i2, int i3) {
        setDelayResponse(i, i2, new int[]{i3});
    }

    public void setDelayResponse(int i, int i2, int[] iArr) {
        removeCacheItem(i, i2);
        this.mCacheList.add(new CacheItem(i, i2, iArr));
        setDelayTimerCount(i, i2, 10);
    }

    public void removeCacheItem(int i, int i2) {
        for (int size = this.mCacheList.size() - 1; size >= 0; size--) {
            if (i == this.mCacheList.get(size).moduleId && i2 == this.mCacheList.get(size).cmdId) {
                this.mCacheList.remove(size);
            }
        }
    }

    public int[] getItemValues(int i, int i2) {
        for (int i3 = 0; i3 < this.mCacheList.size(); i3++) {
            if (i == this.mCacheList.get(i3).moduleId && i2 == this.mCacheList.get(i3).cmdId) {
                return this.mCacheList.get(i3).data;
            }
        }
        return CarInfoProxy.getInstance().getItemValues(i, i2);
    }

    public int getItemValue(int i, int i2) {
        int[] itemValues = getItemValues(i, i2);
        if (itemValues == null || itemValues.length < 1) {
            return 0;
        }
        return itemValues[0];
    }

    private void regCallBack() {
        for (int i = 0; i < this.mListenIDs.size(); i++) {
            SparseArray<Integer> valueAt = this.mListenIDs.valueAt(i);
            int[] iArr = new int[valueAt.size()];
            for (int i2 = 0; i2 < valueAt.size(); i2++) {
                iArr[i2] = valueAt.keyAt(i2);
            }
            CarInfoProxy.getInstance().regCallBack(this.mListenIDs.keyAt(i), this.mCarInfoCallBack, iArr);
        }
    }

    public void onReceiveData(int i, int i2) {
        synchronized (this.mListenIDs) {
            SparseArray<Integer> sparseArray = this.mListenIDs.get(i);
            if (sparseArray == null) {
                return;
            }
            if (sparseArray.get(i2) == null) {
                return;
            }
            int intValue = sparseArray.get(i2).intValue();
            Message message = new Message();
            message.arg1 = i;
            message.arg2 = i2;
            if (intValue <= 0) {
                message.what = 1;
            } else {
                message.what = 2;
            }
            this.mHandler.sendMessage(message);
        }
    }

    public void onSVTimer() {
        for (int i = 0; i < this.mListenIDs.size(); i++) {
            SparseArray<Integer> valueAt = this.mListenIDs.valueAt(i);
            for (int i2 = 0; i2 < valueAt.size(); i2++) {
                int keyAt = valueAt.keyAt(i2);
                int intValue = valueAt.valueAt(i2).intValue() - 1;
                valueAt.put(keyAt, Integer.valueOf(intValue));
                if (intValue == 0) {
                    Message message = new Message();
                    message.what = 0;
                    message.arg1 = this.mListenIDs.keyAt(i);
                    message.arg2 = keyAt;
                    this.mHandler.sendMessage(message);
                }
            }
        }
    }

    public void onConnectSuccess() {
        regCallBack();
        Message message = new Message();
        message.what = 3;
        this.mHandler.sendMessage(message);
    }

    private static class CarHandler extends Handler {
        private final WeakReference<CarInfoHelper> mHelper;

        private CarHandler(CarInfoHelper carInfoHelper) {
            this.mHelper = new WeakReference<>(carInfoHelper);
        }

        @Override
        public void handleMessage(Message message) {
            if (this.mHelper.get() != null) {
                if (message.what == 0) {
                    this.mHelper.get().removeCacheItem(message.arg1, message.arg2);
                }
                if (this.mHelper.get().mSpiListener != null) {
                    this.mHelper.get().mSpiListener.onReceiveSpi(message.what, message.arg1, message.arg2);
                }
            }
            super.handleMessage(message);
        }
    }

    public static class CarInfoCallBack extends IVDBusNotify.Stub {
        private final WeakReference<CarInfoHelper> mHelper;

        private CarInfoCallBack(CarInfoHelper carInfoHelper) {
            this.mHelper = new WeakReference<>(carInfoHelper);
        }

        @Override
        public void onVDBusNotify(VDEvent vDEvent) {
            vDEvent.getPayload();
            int id = vDEvent.getId();
            int i = vDEvent.getPayload().getInt(Constants.CMD_ID);
            WeakReference<CarInfoHelper> weakReference = this.mHelper;
            if (weakReference == null || weakReference.get() == null) {
                return;
            }
            this.mHelper.get().onReceiveData(id, i);
        }
    }

    private static class ServiceConnectListener implements IServiceConnectListener {
        private final WeakReference<CarInfoHelper> mHelper;

        private ServiceConnectListener(CarInfoHelper carInfoHelper) {
            this.mHelper = new WeakReference<>(carInfoHelper);
        }

        @Override
        public void onServiceConnectedChanged(int i) {
            if (i != 1 || this.mHelper.get() == null) {
                return;
            }
            this.mHelper.get().onConnectSuccess();
        }
    }
}

package com.desaysv.ivi.extra.project.carinfo.proxy;

import java.util.ArrayList;
import java.util.Iterator;

public class CarInfoTimer {
    private static volatile CarInfoTimer mInstance;
    private final ArrayList<CarInfoHelper> mTimerCallBacks = new ArrayList<>();

    public static CarInfoTimer getInstance() {
        if (mInstance == null) {
            synchronized (CarInfoTimer.class) {
                if (mInstance == null) {
                    mInstance = new CarInfoTimer();
                }
            }
        }
        return mInstance;
    }

    CarInfoTimer() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                while (true) {
                    try {
                        Thread.sleep(200L);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                    synchronized (CarInfoTimer.this.mTimerCallBacks) {
                        Iterator it = CarInfoTimer.this.mTimerCallBacks.iterator();
                        while (it.hasNext()) {
                            ((CarInfoHelper) it.next()).onSVTimer();
                        }
                    }
                }
            }
        }).start();
    }

    public void regTimerCallBack(CarInfoHelper carInfoHelper) {
        if (carInfoHelper != null) {
            synchronized (this.mTimerCallBacks) {
                this.mTimerCallBacks.add(carInfoHelper);
            }
        }
    }

    public void unRegTimerCallBack(CarInfoHelper carInfoHelper) {
        synchronized (this.mTimerCallBacks) {
            this.mTimerCallBacks.remove(carInfoHelper);
        }
    }
}

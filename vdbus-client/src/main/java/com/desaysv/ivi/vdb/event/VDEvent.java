package com.desaysv.ivi.vdb.event;

import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.SystemClock;
import com.desaysv.ivi.vdb.client.bind.VDThreadType;

public class VDEvent implements Parcelable {
    public static final Parcelable.Creator<VDEvent> CREATOR = new Parcelable.Creator<VDEvent>() {
        @Override
        public VDEvent createFromParcel(Parcel parcel) {
            return new VDEvent(parcel);
        }

        @Override
        public VDEvent[] newArray(int i) {
            return new VDEvent[i];
        }
    };
    public int mId;
    public Bundle mPayload;
    public int mThreadType;
    public long mTimeMillis;

    @Override
    public int describeContents() {
        return 0;
    }

    public int getId() {
        return this.mId;
    }

    public Bundle getPayload() {
        return this.mPayload;
    }

    public void setPayload(Bundle bundle) {
        this.mPayload = bundle;
    }

    public int getThreadType() {
        return this.mThreadType;
    }

    public void setThreadType(int i) {
        this.mThreadType = i;
    }

    public long getTimeMillis() {
        return this.mTimeMillis;
    }

    public void createTimeMillis() {
        this.mTimeMillis = SystemClock.elapsedRealtime();
    }

    public VDEvent(int i) {
        this.mId = 0;
        this.mThreadType = VDThreadType.MAIN_THREAD;
        this.mId = i;
    }

    public VDEvent(int i, Bundle bundle) {
        this.mId = 0;
        this.mThreadType = VDThreadType.MAIN_THREAD;
        this.mId = i;
        this.mPayload = bundle;
    }

    protected VDEvent(Parcel parcel) {
        this.mId = 0;
        this.mThreadType = VDThreadType.MAIN_THREAD;
        this.mId = parcel.readInt();
        this.mPayload = parcel.readBundle();
        this.mThreadType = parcel.readInt();
        this.mTimeMillis = parcel.readLong();
    }

    @Override
    public void writeToParcel(Parcel parcel, int i) {
        parcel.writeInt(this.mId);
        parcel.writeBundle(this.mPayload);
        parcel.writeInt(this.mThreadType);
        parcel.writeLong(this.mTimeMillis);
    }
}

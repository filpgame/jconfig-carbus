package com.desaysv.ivi.vdb.event.id.media.bean;

import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import com.desaysv.ivi.vdb.event.VDEvent;
import com.desaysv.ivi.vdb.event.base.VDKey;

public class VDMediaType implements Parcelable {
    public static final Parcelable.Creator<VDMediaType> CREATOR = new Parcelable.Creator<VDMediaType>() {
        @Override
        public VDMediaType createFromParcel(Parcel parcel) {
            return new VDMediaType(parcel);
        }

        @Override
        public VDMediaType[] newArray(int i) {
            return new VDMediaType[i];
        }
    };
    private int mMediaType;

    @Override
    public int describeContents() {
        return 0;
    }

    public VDMediaType() {
    }

    public int getMediaType() {
        return this.mMediaType;
    }

    public void putMediaType(int i) {
        this.mMediaType = i;
    }

    protected VDMediaType(Parcel parcel) {
        readFromParcel(parcel);
    }

    @Override
    public void writeToParcel(Parcel parcel, int i) {
        parcel.writeInt(this.mMediaType);
    }

    private void readFromParcel(Parcel parcel) {
        this.mMediaType = parcel.readInt();
    }

    public String toString() {
        return "VDMediaType{mediaType=" + this.mMediaType + "}";
    }

    public static VDMediaType getValue(VDEvent vDEvent) {
        if (vDEvent == null || vDEvent.getPayload() == null) {
            return null;
        }
        vDEvent.getPayload().setClassLoader(VDMediaType.class.getClassLoader());
        return (VDMediaType) vDEvent.getPayload().getParcelable(VDKey.TYPE);
    }

    public static Bundle createPayload(VDMediaType vDMediaType) {
        Bundle bundle = new Bundle();
        bundle.setClassLoader(VDMediaType.class.getClassLoader());
        bundle.putParcelable(VDKey.TYPE, vDMediaType);
        return bundle;
    }

    public static VDEvent createEvent(int i, VDMediaType vDMediaType) {
        return new VDEvent(i, createPayload(vDMediaType));
    }
}

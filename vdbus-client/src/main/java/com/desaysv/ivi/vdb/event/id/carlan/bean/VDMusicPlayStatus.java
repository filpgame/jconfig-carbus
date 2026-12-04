package com.desaysv.ivi.vdb.event.id.carlan.bean;

import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import com.desaysv.ivi.vdb.event.VDEvent;
import com.desaysv.ivi.vdb.event.base.VDKey;

public class VDMusicPlayStatus implements Parcelable {
    public static final Parcelable.Creator<VDMusicPlayStatus> CREATOR = new Parcelable.Creator<VDMusicPlayStatus>() {
        @Override
        public VDMusicPlayStatus createFromParcel(Parcel parcel) {
            return new VDMusicPlayStatus(parcel);
        }

        @Override
        public VDMusicPlayStatus[] newArray(int i) {
            return new VDMusicPlayStatus[i];
        }
    };
    private String MusicPlayStatus;

    @Override
    public int describeContents() {
        return 0;
    }

    public VDMusicPlayStatus() {
    }

    protected VDMusicPlayStatus(Parcel parcel) {
        this.MusicPlayStatus = parcel.readString();
    }

    @Override
    public void writeToParcel(Parcel parcel, int i) {
        parcel.writeString(this.MusicPlayStatus);
    }

    public String getMusicPlayStatus() {
        return this.MusicPlayStatus;
    }

    public void setMusicPlayStatus(String str) {
        this.MusicPlayStatus = str;
    }

    public String toString() {
        return "VDMusicPlayStatus{MusicPlayStatus='" + this.MusicPlayStatus + "'}";
    }

    public static VDMusicPlayStatus getValue(VDEvent vDEvent) {
        if (vDEvent == null || vDEvent.getPayload() == null) {
            return null;
        }
        vDEvent.getPayload().setClassLoader(VDMusicPlayStatus.class.getClassLoader());
        return (VDMusicPlayStatus) vDEvent.getPayload().getParcelable(VDKey.DATA);
    }

    public static Bundle createPayload(VDMusicPlayStatus vDMusicPlayStatus) {
        Bundle bundle = new Bundle();
        bundle.setClassLoader(VDMusicPlayStatus.class.getClassLoader());
        bundle.putParcelable(VDKey.DATA, vDMusicPlayStatus);
        return bundle;
    }

    public static VDEvent createEvent(int i, VDMusicPlayStatus vDMusicPlayStatus) {
        return new VDEvent(i, createPayload(vDMusicPlayStatus));
    }
}

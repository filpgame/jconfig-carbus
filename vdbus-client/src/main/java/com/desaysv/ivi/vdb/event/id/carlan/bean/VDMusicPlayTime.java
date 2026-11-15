package com.desaysv.ivi.vdb.event.id.carlan.bean;

import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import com.desaysv.ivi.vdb.event.VDEvent;
import com.desaysv.ivi.vdb.event.base.VDKey;

public class VDMusicPlayTime implements Parcelable {
    public static final Parcelable.Creator<VDMusicPlayTime> CREATOR = new Parcelable.Creator<VDMusicPlayTime>() {
        @Override
        public VDMusicPlayTime createFromParcel(Parcel parcel) {
            return new VDMusicPlayTime(parcel);
        }

        @Override
        public VDMusicPlayTime[] newArray(int i) {
            return new VDMusicPlayTime[i];
        }
    };
    private int CurrentPlayingTime;
    private int TotalPlayTime;

    @Override
    public int describeContents() {
        return 0;
    }

    public VDMusicPlayTime() {
    }

    public int getCurrentPlayingTime() {
        return this.CurrentPlayingTime;
    }

    public void setCurrentPlayingTime(int i) {
        this.CurrentPlayingTime = i;
    }

    public int getTotalPlayTime() {
        return this.TotalPlayTime;
    }

    public void setTotalPlayTime(int i) {
        this.TotalPlayTime = i;
    }

    protected VDMusicPlayTime(Parcel parcel) {
        this.CurrentPlayingTime = parcel.readInt();
        this.TotalPlayTime = parcel.readInt();
    }

    @Override
    public void writeToParcel(Parcel parcel, int i) {
        parcel.writeInt(this.CurrentPlayingTime);
        parcel.writeInt(this.TotalPlayTime);
    }

    public String toString() {
        return "VDMusicPlayTime{CurrentPlayingTime=" + this.CurrentPlayingTime + ", TotalPlayTime=" + this.TotalPlayTime + '}';
    }

    public static VDMusicPlayTime getValue(VDEvent vDEvent) {
        if (vDEvent == null || vDEvent.getPayload() == null) {
            return null;
        }
        vDEvent.getPayload().setClassLoader(VDMusicPlayTime.class.getClassLoader());
        return (VDMusicPlayTime) vDEvent.getPayload().getParcelable(VDKey.DATA);
    }

    public static Bundle createPayload(VDMusicPlayTime vDMusicPlayTime) {
        Bundle bundle = new Bundle();
        bundle.setClassLoader(VDMusicPlayTime.class.getClassLoader());
        bundle.putParcelable(VDKey.DATA, vDMusicPlayTime);
        return bundle;
    }

    public static VDEvent createEvent(int i, VDMusicPlayTime vDMusicPlayTime) {
        return new VDEvent(i, createPayload(vDMusicPlayTime));
    }
}

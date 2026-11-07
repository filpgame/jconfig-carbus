package com.desaysv.ivi.vdb.event.id.carlan.bean;

import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import com.desaysv.ivi.vdb.event.VDEvent;
import com.desaysv.ivi.vdb.event.base.VDKey;

public class VDARHudSettingsInfo implements Parcelable {
    public static final Parcelable.Creator<VDARHudSettingsInfo> CREATOR = new Parcelable.Creator<VDARHudSettingsInfo>() {
        @Override
        public VDARHudSettingsInfo createFromParcel(Parcel parcel) {
            return new VDARHudSettingsInfo(parcel);
        }

        @Override
        public VDARHudSettingsInfo[] newArray(int i) {
            return new VDARHudSettingsInfo[i];
        }
    };
    private int GetArHudSettingInfo;

    @Override
    public int describeContents() {
        return 0;
    }

    public VDARHudSettingsInfo() {
    }

    protected VDARHudSettingsInfo(Parcel parcel) {
        this.GetArHudSettingInfo = parcel.readInt();
    }

    public int getGetArHudSettingInfo() {
        return this.GetArHudSettingInfo;
    }

    public void setGetArHudSettingInfo(int i) {
        this.GetArHudSettingInfo = i;
    }

    public String toString() {
        return "VDARHudSettingsInfo{GetArHudSettingInfo=" + this.GetArHudSettingInfo + '}';
    }

    @Override
    public void writeToParcel(Parcel parcel, int i) {
        parcel.writeInt(this.GetArHudSettingInfo);
    }

    public static VDARHudSettingsInfo getValue(VDEvent vDEvent) {
        if (vDEvent == null || vDEvent.getPayload() == null) {
            return null;
        }
        vDEvent.getPayload().setClassLoader(VDARHudSettingsInfo.class.getClassLoader());
        return (VDARHudSettingsInfo) vDEvent.getPayload().getParcelable(VDKey.DATA);
    }

    public static Bundle createPayload(VDARHudSettingsInfo vDARHudSettingsInfo) {
        Bundle bundle = new Bundle();
        bundle.setClassLoader(VDARHudSettingsInfo.class.getClassLoader());
        bundle.putParcelable(VDKey.DATA, vDARHudSettingsInfo);
        return bundle;
    }

    public static VDEvent createEvent(int i, VDARHudSettingsInfo vDARHudSettingsInfo) {
        return new VDEvent(i, createPayload(vDARHudSettingsInfo));
    }
}

package com.desaysv.ivi.vdb.event.id.carlan.bean;

import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import com.desaysv.ivi.vdb.event.VDEvent;
import com.desaysv.ivi.vdb.event.base.VDKey;

public class VDNaviDisplayArea implements Parcelable {
    public static final Parcelable.Creator<VDNaviDisplayArea> CREATOR = new Parcelable.Creator<VDNaviDisplayArea>() {
        @Override
        public VDNaviDisplayArea createFromParcel(Parcel parcel) {
            return new VDNaviDisplayArea(parcel);
        }

        @Override
        public VDNaviDisplayArea[] newArray(int i7) {
            return new VDNaviDisplayArea[i7];
        }
    };
    private int NaviDisplayArea;
    private String NaviDisplayAreaResult;

    public VDNaviDisplayArea() {
    }

    public static VDEvent createEvent(int i7, VDNaviDisplayArea vDNaviDisplayArea) {
        return new VDEvent(i7, createPayload(vDNaviDisplayArea));
    }

    public static Bundle createPayload(VDNaviDisplayArea vDNaviDisplayArea) {
        Bundle bundle = new Bundle();
        bundle.setClassLoader(VDNaviDisplayArea.class.getClassLoader());
        bundle.putParcelable(VDKey.DATA, vDNaviDisplayArea);
        return bundle;
    }

    public static VDNaviDisplayArea getValue(VDEvent vDEvent) {
        if (vDEvent != null && vDEvent.getPayload() != null) {
            vDEvent.getPayload().setClassLoader(VDNaviDisplayArea.class.getClassLoader());
            return (VDNaviDisplayArea) vDEvent.getPayload().getParcelable(VDKey.DATA);
        }
        return null;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public int getNaviDisplayArea() {
        return this.NaviDisplayArea;
    }

    public String getNaviDisplayAreaResult() {
        return this.NaviDisplayAreaResult;
    }

    public void setNaviDisplayArea(int i7) {
        this.NaviDisplayArea = i7;
    }

    public void setNaviDisplayAreaResult(String str) {
        this.NaviDisplayAreaResult = str;
    }

    public String toString() {
        return "VDNaviDisplayArea{NaviDisplayArea=" + this.NaviDisplayArea + ", NaviDisplayAreaResult='" + this.NaviDisplayAreaResult + "'}";
    }

    @Override
    public void writeToParcel(Parcel parcel, int i7) {
        parcel.writeInt(this.NaviDisplayArea);
        parcel.writeString(this.NaviDisplayAreaResult);
    }

    protected VDNaviDisplayArea(Parcel parcel) {
        this.NaviDisplayArea = parcel.readInt();
        this.NaviDisplayAreaResult = parcel.readString();
    }
}

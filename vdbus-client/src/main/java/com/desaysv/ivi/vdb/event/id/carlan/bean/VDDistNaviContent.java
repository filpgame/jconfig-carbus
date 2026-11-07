package com.desaysv.ivi.vdb.event.id.carlan.bean;

import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import com.desaysv.ivi.vdb.event.VDEvent;
import com.desaysv.ivi.vdb.event.base.VDKey;

public class VDDistNaviContent implements Parcelable {
    public static final Parcelable.Creator<VDDistNaviContent> CREATOR = new Parcelable.Creator<VDDistNaviContent>() {
        @Override
        public VDDistNaviContent createFromParcel(Parcel parcel) {
            return new VDDistNaviContent(parcel);
        }

        @Override
        public VDDistNaviContent[] newArray(int i) {
            return new VDDistNaviContent[i];
        }
    };
    private int DistNaviContent;

    @Override
    public int describeContents() {
        return 0;
    }

    public VDDistNaviContent() {
    }

    protected VDDistNaviContent(Parcel parcel) {
        this.DistNaviContent = parcel.readInt();
    }

    @Override
    public void writeToParcel(Parcel parcel, int i) {
        parcel.writeInt(this.DistNaviContent);
    }

    public int getDistNaviContent() {
        return this.DistNaviContent;
    }

    public void setDistNaviContent(int i) {
        this.DistNaviContent = i;
    }

    public String toString() {
        return "VDDistNaviContent{DistNaviContent=" + this.DistNaviContent + '}';
    }

    public static VDDistNaviContent getValue(VDEvent vDEvent) {
        if (vDEvent == null || vDEvent.getPayload() == null) {
            return null;
        }
        vDEvent.getPayload().setClassLoader(VDDistNaviContent.class.getClassLoader());
        return (VDDistNaviContent) vDEvent.getPayload().getParcelable(VDKey.DATA);
    }

    public static Bundle createPayload(VDDistNaviContent vDDistNaviContent) {
        Bundle bundle = new Bundle();
        bundle.setClassLoader(VDDistNaviContent.class.getClassLoader());
        bundle.putParcelable(VDKey.DATA, vDDistNaviContent);
        return bundle;
    }

    public static VDEvent createEvent(int i, VDDistNaviContent vDDistNaviContent) {
        return new VDEvent(i, createPayload(vDDistNaviContent));
    }
}

package com.desaysv.ivi.vdb.event.id.media.bean;

import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import com.desaysv.ivi.vdb.event.VDEvent;
import com.desaysv.ivi.vdb.event.base.VDKey;

public class VDMediaPlay implements Parcelable {
    public static final Parcelable.Creator<VDMediaPlay> CREATOR = new Parcelable.Creator<VDMediaPlay>() {
        @Override
        public VDMediaPlay createFromParcel(Parcel parcel) {
            return new VDMediaPlay(parcel);
        }

        @Override
        public VDMediaPlay[] newArray(int i) {
            return new VDMediaPlay[i];
        }
    };
    private VDMediaPlayActionInfo mediaPlayActionInfo;
    private int mediaType;
    private int playAction;
    private int playStatus;
    private int searchStatus;

    @Override
    public int describeContents() {
        return 0;
    }

    public VDMediaPlay() {
    }

    public int getMediaType() {
        return this.mediaType;
    }

    public void putMediaType(int i) {
        this.mediaType = i;
    }

    public int getPlayStatus() {
        return this.playStatus;
    }

    public void putPlayStatus(int i) {
        this.playStatus = i;
    }

    public int getPlayAction() {
        return this.playAction;
    }

    public void putPlayAction(int i) {
        this.playAction = i;
    }

    public VDMediaPlayActionInfo getMediaPlayActionInfo() {
        return this.mediaPlayActionInfo;
    }

    public void putMediaPlayActionInfo(VDMediaPlayActionInfo vDMediaPlayActionInfo) {
        this.mediaPlayActionInfo = vDMediaPlayActionInfo;
    }

    public int getSearchStatus() {
        return this.searchStatus;
    }

    public void putSearchStatus(int i) {
        this.searchStatus = i;
    }

    protected VDMediaPlay(Parcel parcel) {
        readFromParcel(parcel);
    }

    @Override
    public void writeToParcel(Parcel parcel, int i) {
        parcel.writeInt(this.mediaType);
        parcel.writeInt(this.playStatus);
        parcel.writeInt(this.playAction);
        parcel.writeInt(this.searchStatus);
        parcel.writeParcelable(this.mediaPlayActionInfo, i);
    }

    private void readFromParcel(Parcel parcel) {
        this.mediaType = parcel.readInt();
        this.playStatus = parcel.readInt();
        this.playAction = parcel.readInt();
        this.searchStatus = parcel.readInt();
        this.mediaPlayActionInfo = (VDMediaPlayActionInfo) parcel.readParcelable(VDMediaPlayActionInfo.class.getClassLoader());
    }

    public String toString() {
        return "VDMediaPlay{mediaType=" + this.mediaType + ", playStatus=" + this.playStatus + ", playAction=" + this.playAction + ", searchStatus=" + this.searchStatus + ", mMediaPlayActionInfo=" + this.mediaPlayActionInfo + "}";
    }

    public static VDMediaPlay getValue(VDEvent vDEvent) {
        if (vDEvent == null || vDEvent.getPayload() == null) {
            return null;
        }
        vDEvent.getPayload().setClassLoader(VDMediaPlay.class.getClassLoader());
        return (VDMediaPlay) vDEvent.getPayload().getParcelable(VDKey.STATUS);
    }

    public static Bundle createPayload(VDMediaPlay vDMediaPlay) {
        Bundle bundle = new Bundle();
        bundle.setClassLoader(VDMediaPlay.class.getClassLoader());
        bundle.putParcelable(VDKey.STATUS, vDMediaPlay);
        return bundle;
    }

    public static VDEvent createEvent(int i, VDMediaPlay vDMediaPlay) {
        return new VDEvent(i, createPayload(vDMediaPlay));
    }
}

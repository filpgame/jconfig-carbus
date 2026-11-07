package com.desaysv.ivi.vdb.event.id.carlan.bean;

import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import com.desaysv.ivi.vdb.event.VDEvent;
import com.desaysv.ivi.vdb.event.base.VDKey;

public class VDARDisplayInfoResponse implements Parcelable {
    public static final Parcelable.Creator<VDARDisplayInfoResponse> CREATOR = new Parcelable.Creator<VDARDisplayInfoResponse>() {
        @Override
        public VDARDisplayInfoResponse createFromParcel(Parcel parcel) {
            return new VDARDisplayInfoResponse(parcel);
        }

        @Override
        public VDARDisplayInfoResponse[] newArray(int i) {
            return new VDARDisplayInfoResponse[i];
        }
    };
    private int ARHUD_Calibration_Sts;
    private int AdasDisplaySwitchFeedback;
    private int AutoSetBrightnessFeedback;
    private int DisplaySwitchFeedback;
    private int LanguageFeedback;
    private int ManualSetBrightnessFeedback;
    private int ManualSetHeightFeedback;
    private int NaviDisplaySwitchFeedback;
    private int PhoneDisplaySwitchFeedback;
    private int ThemeModeFeedback;

    @Override
    public int describeContents() {
        return 0;
    }

    protected VDARDisplayInfoResponse(Parcel parcel) {
        this.DisplaySwitchFeedback = 0;
        this.ThemeModeFeedback = 0;
        this.PhoneDisplaySwitchFeedback = 0;
        this.NaviDisplaySwitchFeedback = 0;
        this.AdasDisplaySwitchFeedback = 0;
        this.LanguageFeedback = 0;
        this.ARHUD_Calibration_Sts = 0;
        this.DisplaySwitchFeedback = parcel.readInt();
        this.ManualSetBrightnessFeedback = parcel.readInt();
        this.AutoSetBrightnessFeedback = parcel.readInt();
        this.ManualSetHeightFeedback = parcel.readInt();
        this.ThemeModeFeedback = parcel.readInt();
        this.PhoneDisplaySwitchFeedback = parcel.readInt();
        this.NaviDisplaySwitchFeedback = parcel.readInt();
        this.AdasDisplaySwitchFeedback = parcel.readInt();
        this.LanguageFeedback = parcel.readInt();
        this.ARHUD_Calibration_Sts = parcel.readInt();
    }

    public void setDisplaySwitchFeedback(int i) {
        this.DisplaySwitchFeedback = i;
    }

    public int getDisplaySwitchFeedback() {
        return this.DisplaySwitchFeedback;
    }

    public void setManualSetBrightnessFeedback(int i) {
        this.ManualSetBrightnessFeedback = i;
    }

    public int getManualSetBrightnessFeedback() {
        return this.ManualSetBrightnessFeedback;
    }

    public void setAutoSetBrightnessFeedback(int i) {
        this.AutoSetBrightnessFeedback = i;
    }

    public int getAutoSetBrightnessFeedback() {
        return this.AutoSetBrightnessFeedback;
    }

    public void setManualSetHeightFeedback(int i) {
        this.ManualSetHeightFeedback = i;
    }

    public int getManualSetHeightFeedback() {
        return this.ManualSetHeightFeedback;
    }

    public void setThemeModeFeedback(int i) {
        this.ThemeModeFeedback = i;
    }

    public int getThemeModeFeedback() {
        return this.ThemeModeFeedback;
    }

    public void setPhoneDisplaySwitchFeedback(int i) {
        this.PhoneDisplaySwitchFeedback = i;
    }

    public int getPhoneDisplaySwitchFeedback() {
        return this.PhoneDisplaySwitchFeedback;
    }

    public void setNaviDisplaySwitchFeedback(int i) {
        this.NaviDisplaySwitchFeedback = i;
    }

    public int getNaviDisplaySwitchFeedback() {
        return this.NaviDisplaySwitchFeedback;
    }

    public void setAdasDisplaySwitchFeedback(int i) {
        this.AdasDisplaySwitchFeedback = i;
    }

    public int getAdasDisplaySwitchFeedback() {
        return this.AdasDisplaySwitchFeedback;
    }

    public void setLanguageFeedback(int i) {
        this.LanguageFeedback = i;
    }

    public int getLanguageFeedback() {
        return this.LanguageFeedback;
    }

    public void setARHUD_Calibration_Sts(int i) {
        this.ARHUD_Calibration_Sts = i;
    }

    public int getARHUD_Calibration_Sts() {
        return this.ARHUD_Calibration_Sts;
    }

    public String toString() {
        return "VDARDisplayInfo{DisplaySwitchFeedback=" + this.DisplaySwitchFeedback + ", ManualSetBrightnessFeedback=" + this.ManualSetBrightnessFeedback + ", AutoSetBrightnessFeedback=" + this.AutoSetBrightnessFeedback + ", ManualSetHeightFeedback=" + this.ManualSetHeightFeedback + ", ThemeModeFeedback=" + this.ThemeModeFeedback + ", PhoneDisplaySwitchFeedback=" + this.PhoneDisplaySwitchFeedback + ", NaviDisplaySwitchFeedback=" + this.NaviDisplaySwitchFeedback + ", AdasDisplaySwitchFeedback=" + this.AdasDisplaySwitchFeedback + ", LanguageFeedback=" + this.LanguageFeedback + ", ARHUD_Calibration_Sts=" + this.ARHUD_Calibration_Sts + '}';
    }

    @Override
    public void writeToParcel(Parcel parcel, int i) {
        parcel.writeInt(this.DisplaySwitchFeedback);
        parcel.writeInt(this.ManualSetBrightnessFeedback);
        parcel.writeInt(this.AutoSetBrightnessFeedback);
        parcel.writeInt(this.ManualSetHeightFeedback);
        parcel.writeInt(this.ThemeModeFeedback);
        parcel.writeInt(this.PhoneDisplaySwitchFeedback);
        parcel.writeInt(this.NaviDisplaySwitchFeedback);
        parcel.writeInt(this.AdasDisplaySwitchFeedback);
        parcel.writeInt(this.LanguageFeedback);
        parcel.writeInt(this.ARHUD_Calibration_Sts);
    }

    public static VDARDisplayInfoResponse getValue(VDEvent vDEvent) {
        if (vDEvent == null || vDEvent.getPayload() == null) {
            return null;
        }
        vDEvent.getPayload().setClassLoader(VDARDisplayInfoResponse.class.getClassLoader());
        return (VDARDisplayInfoResponse) vDEvent.getPayload().getParcelable(VDKey.DATA);
    }

    public static Bundle createPayload(VDARDisplayInfoResponse vDARDisplayInfoResponse) {
        Bundle bundle = new Bundle();
        bundle.setClassLoader(VDARDisplayInfoResponse.class.getClassLoader());
        bundle.putParcelable(VDKey.DATA, vDARDisplayInfoResponse);
        return bundle;
    }

    public static VDEvent createEvent(int i, VDARDisplayInfoResponse vDARDisplayInfoResponse) {
        return new VDEvent(i, createPayload(vDARDisplayInfoResponse));
    }
}

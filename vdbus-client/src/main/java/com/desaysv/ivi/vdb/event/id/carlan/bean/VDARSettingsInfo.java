package com.desaysv.ivi.vdb.event.id.carlan.bean;

import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import com.desaysv.ivi.vdb.event.VDEvent;
import com.desaysv.ivi.vdb.event.base.VDKey;

public class VDARSettingsInfo implements Parcelable {
    public static final Parcelable.Creator<VDARSettingsInfo> CREATOR = new Parcelable.Creator<VDARSettingsInfo>() {
        @Override
        public VDARSettingsInfo createFromParcel(Parcel parcel) {
            return new VDARSettingsInfo(parcel);
        }

        @Override
        public VDARSettingsInfo[] newArray(int i) {
            return new VDARSettingsInfo[i];
        }
    };
    private int AdasDisplaySwitch;
    private int DisplaySwitch;
    private int Language;
    private int ManualSetBrightnessValue;
    private int ManualSetHeightValue;
    private int NaviDisplaySwitch;
    private int PhoneDisplaySwitch;
    private int ProjectID;
    private int ThemeMode;
    private int UserID;

    @Override
    public int describeContents() {
        return 0;
    }

    public VDARSettingsInfo() {
        this.DisplaySwitch = 0;
        this.ThemeMode = 0;
        this.PhoneDisplaySwitch = 0;
        this.NaviDisplaySwitch = 0;
        this.AdasDisplaySwitch = 0;
        this.Language = 0;
        this.ProjectID = 1;
    }

    protected VDARSettingsInfo(Parcel parcel) {
        this.DisplaySwitch = 0;
        this.ThemeMode = 0;
        this.PhoneDisplaySwitch = 0;
        this.NaviDisplaySwitch = 0;
        this.AdasDisplaySwitch = 0;
        this.Language = 0;
        this.ProjectID = 1;
        this.DisplaySwitch = parcel.readInt();
        this.ManualSetBrightnessValue = parcel.readInt();
        this.ManualSetHeightValue = parcel.readInt();
        this.ThemeMode = parcel.readInt();
        this.PhoneDisplaySwitch = parcel.readInt();
        this.NaviDisplaySwitch = parcel.readInt();
        this.AdasDisplaySwitch = parcel.readInt();
        this.Language = parcel.readInt();
        this.UserID = parcel.readInt();
        this.ProjectID = parcel.readInt();
    }

    @Override
    public void writeToParcel(Parcel parcel, int i) {
        parcel.writeInt(this.DisplaySwitch);
        parcel.writeInt(this.ManualSetBrightnessValue);
        parcel.writeInt(this.ManualSetHeightValue);
        parcel.writeInt(this.ThemeMode);
        parcel.writeInt(this.PhoneDisplaySwitch);
        parcel.writeInt(this.NaviDisplaySwitch);
        parcel.writeInt(this.AdasDisplaySwitch);
        parcel.writeInt(this.Language);
        parcel.writeInt(this.UserID);
        parcel.writeInt(this.ProjectID);
    }

    public int getDisplaySwitch() {
        return this.DisplaySwitch;
    }

    public void setDisplaySwitch(int i) {
        this.DisplaySwitch = i;
    }

    public int getManualSetBrightnessValue() {
        return this.ManualSetBrightnessValue;
    }

    public void setManualSetBrightnessValue(int i) {
        this.ManualSetBrightnessValue = i;
    }

    public int getManualSetHeightValue() {
        return this.ManualSetHeightValue;
    }

    public void setManualSetHeightValue(int i) {
        this.ManualSetHeightValue = i;
    }

    public int getThemeMode() {
        return this.ThemeMode;
    }

    public void setThemeMode(int i) {
        this.ThemeMode = i;
    }

    public int getPhoneDisplaySwitch() {
        return this.PhoneDisplaySwitch;
    }

    public void setPhoneDisplaySwitch(int i) {
        this.PhoneDisplaySwitch = i;
    }

    public int getNaviDisplaySwitch() {
        return this.NaviDisplaySwitch;
    }

    public void setNaviDisplaySwitch(int i) {
        this.NaviDisplaySwitch = i;
    }

    public int getAdasDisplaySwitch() {
        return this.AdasDisplaySwitch;
    }

    public void setAdasDisplaySwitch(int i) {
        this.AdasDisplaySwitch = i;
    }

    public int getLanguage() {
        return this.Language;
    }

    public void setLanguage(int i) {
        this.Language = i;
    }

    public int getUserID() {
        return this.UserID;
    }

    public void setUserID(int i) {
        this.UserID = i;
    }

    public int getProjectID() {
        return this.ProjectID;
    }

    public void setProjectID(int i) {
        this.ProjectID = i;
    }

    public String toString() {
        return "VDARSettingsInfo{DisplaySwitch=" + this.DisplaySwitch + ", ManualSetBrightnessValue=" + this.ManualSetBrightnessValue + ", ManualSetHeightValue=" + this.ManualSetHeightValue + ", ThemeMode=" + this.ThemeMode + ", PhoneDisplaySwitch=" + this.PhoneDisplaySwitch + ", NaviDisplaySwitch=" + this.NaviDisplaySwitch + ", AdasDisplaySwitch=" + this.AdasDisplaySwitch + ", Language=" + this.Language + ", UserID=" + this.UserID + ", ProjectID=" + this.ProjectID + '}';
    }

    public static VDARSettingsInfo getValue(VDEvent vDEvent) {
        if (vDEvent == null || vDEvent.getPayload() == null) {
            return null;
        }
        vDEvent.getPayload().setClassLoader(VDARSettingsInfo.class.getClassLoader());
        return (VDARSettingsInfo) vDEvent.getPayload().getParcelable(VDKey.DATA);
    }

    public static Bundle createPayload(VDARSettingsInfo vDARSettingsInfo) {
        Bundle bundle = new Bundle();
        bundle.setClassLoader(VDARSettingsInfo.class.getClassLoader());
        bundle.putParcelable(VDKey.DATA, vDARSettingsInfo);
        return bundle;
    }

    public static VDEvent createEvent(int i, VDARSettingsInfo vDARSettingsInfo) {
        return new VDEvent(i, createPayload(vDARSettingsInfo));
    }
}

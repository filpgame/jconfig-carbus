package com.desaysv.ivi.vdb.event.id.carlan.bean;

import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import com.desaysv.ivi.vdb.event.VDEvent;
import com.desaysv.ivi.vdb.event.base.VDKey;

public class VDMusicID3Info implements Parcelable {
    public static final Parcelable.Creator<VDMusicID3Info> CREATOR = new Parcelable.Creator<VDMusicID3Info>() {
        @Override
        public VDMusicID3Info createFromParcel(Parcel parcel) {
            return new VDMusicID3Info(parcel);
        }

        @Override
        public VDMusicID3Info[] newArray(int i) {
            return new VDMusicID3Info[i];
        }
    };
    public String IsChangeAlbumPic;
    public int Origin;
    public String SongAges;
    public String SongAlbum;
    public String SongAlbumPicture;
    public String SongArtist;
    public int SongIndex;
    public String SongName;
    public String SongSchools;

    @Override
    public int describeContents() {
        return 0;
    }

    public VDMusicID3Info() {
        this.Origin = 0;
    }

    protected VDMusicID3Info(Parcel parcel) {
        this.Origin = 0;
        this.Origin = parcel.readInt();
        this.SongIndex = parcel.readInt();
        this.SongName = parcel.readString();
        this.SongArtist = parcel.readString();
        this.SongAlbum = parcel.readString();
        this.SongSchools = parcel.readString();
        this.SongAges = parcel.readString();
        this.IsChangeAlbumPic = parcel.readString();
        this.SongAlbumPicture = parcel.readString();
    }

    @Override
    public void writeToParcel(Parcel parcel, int i) {
        parcel.writeInt(this.Origin);
        parcel.writeInt(this.SongIndex);
        parcel.writeString(this.SongName);
        parcel.writeString(this.SongArtist);
        parcel.writeString(this.SongAlbum);
        parcel.writeString(this.SongSchools);
        parcel.writeString(this.SongAges);
        parcel.writeString(this.IsChangeAlbumPic);
        parcel.writeString(this.SongAlbumPicture);
    }

    public int getOrigin() {
        return this.Origin;
    }

    public void setOrigin(int i) {
        this.Origin = i;
    }

    public int getSongIndex() {
        return this.SongIndex;
    }

    public void setSongIndex(int i) {
        this.SongIndex = i;
    }

    public String getSongName() {
        return this.SongName;
    }

    public void setSongName(String str) {
        this.SongName = str;
    }

    public String getSongArtist() {
        return this.SongArtist;
    }

    public void setSongArtist(String str) {
        this.SongArtist = str;
    }

    public String getSongAlbum() {
        return this.SongAlbum;
    }

    public void setSongAlbum(String str) {
        this.SongAlbum = str;
    }

    public String getSongSchools() {
        return this.SongSchools;
    }

    public void setSongSchools(String str) {
        this.SongSchools = str;
    }

    public String getSongAges() {
        return this.SongAges;
    }

    public void setSongAges(String str) {
        this.SongAges = str;
    }

    public String getIsChangeAlbumPic() {
        return this.IsChangeAlbumPic;
    }

    public void setIsChangeAlbumPic(String str) {
        this.IsChangeAlbumPic = str;
    }

    public String getSongAlbumPicture() {
        return this.SongAlbumPicture;
    }

    public void setSongAlbumPicture(String str) {
        this.SongAlbumPicture = str;
    }

    public static VDMusicID3Info getValue(VDEvent vDEvent) {
        if (vDEvent == null || vDEvent.getPayload() == null) {
            return null;
        }
        vDEvent.getPayload().setClassLoader(VDMusicID3Info.class.getClassLoader());
        return (VDMusicID3Info) vDEvent.getPayload().getParcelable(VDKey.DATA);
    }

    public static Bundle createPayload(VDMusicID3Info vDMusicID3Info) {
        Bundle bundle = new Bundle();
        bundle.setClassLoader(VDMusicID3Info.class.getClassLoader());
        bundle.putParcelable(VDKey.DATA, vDMusicID3Info);
        return bundle;
    }

    public static VDEvent createEvent(int i, VDMusicID3Info vDMusicID3Info) {
        return new VDEvent(i, createPayload(vDMusicID3Info));
    }
}

package com.desaysv.ivi.vdb.event.id.media.bean;

import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import com.desaysv.ivi.vdb.event.VDEvent;
import com.desaysv.ivi.vdb.event.base.VDKey;

/**
 * Request and reply bean of {@code VDEventMedia.MEDIA_SOURCE_INFO}: the media type plus the
 * track info of that source.
 *
 * <p>On the wire the media info is followed by two tuner beans (FM/AM and DAB). They are not
 * part of this copy: one of them needs a system-only radio class, and the head unit's own
 * launcher reads radio text from the tuner events instead. They are written as null and a
 * non-null one in a reply is skipped, so ask for this event only on non-tuner sources.
 */
public class VDMediaItem implements Parcelable {
    public static final Parcelable.Creator<VDMediaItem> CREATOR = new Parcelable.Creator<VDMediaItem>() {
        @Override
        public VDMediaItem createFromParcel(Parcel parcel) {
            return new VDMediaItem(parcel);
        }

        @Override
        public VDMediaItem[] newArray(int i) {
            return new VDMediaItem[i];
        }
    };
    private int mMediaType;
    private VDMediaInfo mMediaInfo = null;

    @Override
    public int describeContents() {
        return 0;
    }

    public VDMediaItem() {
    }

    public int getMediaType() {
        return this.mMediaType;
    }

    public void putMediaType(int i) {
        this.mMediaType = i;
    }

    public VDMediaInfo getMediaInfo() {
        return this.mMediaInfo;
    }

    public void putMediaInfo(VDMediaInfo vDMediaInfo) {
        this.mMediaInfo = vDMediaInfo;
    }

    protected VDMediaItem(Parcel parcel) {
        readFromParcel(parcel);
    }

    @Override
    public void writeToParcel(Parcel parcel, int i) {
        parcel.writeInt(this.mMediaType);
        parcel.writeParcelable(this.mMediaInfo, i);
        parcel.writeParcelable(null, i);
        parcel.writeParcelable(null, i);
    }

    private void readFromParcel(Parcel parcel) {
        this.mMediaType = parcel.readInt();
        this.mMediaInfo = (VDMediaInfo) parcel.readParcelable(VDMediaInfo.class.getClassLoader());
        try {
            parcel.readParcelable(VDMediaItem.class.getClassLoader());
            parcel.readParcelable(VDMediaItem.class.getClassLoader());
        } catch (RuntimeException e) {
            // A tuner bean this copy does not carry. It is the tail of the item; drop it.
        }
    }

    public static VDMediaItem getValue(VDEvent vDEvent) {
        if (vDEvent == null || vDEvent.getPayload() == null) {
            return null;
        }
        vDEvent.getPayload().setClassLoader(VDMediaItem.class.getClassLoader());
        return (VDMediaItem) vDEvent.getPayload().getParcelable(VDKey.INFO);
    }

    public static Bundle createPayload(VDMediaItem vDMediaItem) {
        Bundle bundle = new Bundle();
        bundle.setClassLoader(VDMediaItem.class.getClassLoader());
        bundle.putParcelable(VDKey.INFO, vDMediaItem);
        return bundle;
    }

    public static VDEvent createEvent(int i, VDMediaItem vDMediaItem) {
        return new VDEvent(i, createPayload(vDMediaItem));
    }
}

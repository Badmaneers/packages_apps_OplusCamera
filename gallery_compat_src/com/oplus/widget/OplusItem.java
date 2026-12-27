package com.oplus.widget;

import android.graphics.drawable.Drawable;

/**
 * Compatibility implementation of com.oplus.widget.OplusItem.
 */
public class OplusItem {
    private String mLabel;
    private String mText;
    private Drawable mIcon;

    public OplusItem() {}

    public OplusItem(String label, String text, Drawable icon) {
        mLabel = label;
        mText = text;
        mIcon = icon;
    }

    public String getLabel() {
        return mLabel;
    }

    public void setLabel(String label) {
        mLabel = label;
    }

    public String getText() {
        return mText;
    }

    public void setText(String text) {
        mText = text;
    }

    public Drawable getIcon() {
        return mIcon;
    }

    public void setIcon(Drawable icon) {
        mIcon = icon;
    }
}

package com.umotion.app.ui.timetable;

import android.content.Context;
import android.util.AttributeSet;

import androidx.appcompat.widget.AppCompatTextView;

/** Dropdown row text that always wraps onto more lines, never scrolls sideways. Owner: Member 2. */
public class WrappingTextView extends AppCompatTextView {

    public WrappingTextView(Context context) {
        super(context);
    }

    public WrappingTextView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public WrappingTextView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    /**
     * Android's dropdown list (DropDownListView.obtainView) turns this on for every row, whatever
     * the layout says, so long text runs off the row instead of wrapping. Ignore it.
     */
    @Override
    public void setHorizontallyScrolling(boolean whether) {
        super.setHorizontallyScrolling(false);
    }
}

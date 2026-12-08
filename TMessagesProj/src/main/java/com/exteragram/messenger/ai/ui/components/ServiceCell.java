package com.exteragram.messenger.ai.ui.components;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.exteragram.messenger.ai.data.Service;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RadioButton;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

/**
 * One row of the AI service list: model name, endpoint URL, and a right-aligned radio button.
 */
@SuppressLint("ViewConstructor")
public class ServiceCell extends FrameLayout {

    private final TextView titleView;
    private final TextView subtitleView;
    private final RadioButton radioButton;
    private Service boundService;
    private boolean needDivider;

    public ServiceCell(Context context, Theme.ResourcesProvider resourcesProvider) {
        super(context);
        setWillNotDraw(false);

        int leftMargin = LocaleController.isRTL ? 62 : 21;
        int rightMargin = LocaleController.isRTL ? 21 : 62;

        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(LinearLayout.VERTICAL);
        addView(texts, LayoutHelper.createFrame(
                LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT,
                (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL,
                leftMargin, 0, rightMargin, 0
        ));

        titleView = new TextView(context);
        titleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourcesProvider));
        titleView.setTextSize(1, 16.0f);
        titleView.setSingleLine(true);
        titleView.setMaxLines(1);
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        titleView.setGravity(LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT);
        titleView.setIncludeFontPadding(false);
        texts.addView(titleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        subtitleView = new TextView(context);
        subtitleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2, resourcesProvider));
        subtitleView.setTextSize(1, 13.0f);
        subtitleView.setSingleLine(true);
        subtitleView.setMaxLines(1);
        subtitleView.setEllipsize(TextUtils.TruncateAt.END);
        subtitleView.setGravity(LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT);
        subtitleView.setIncludeFontPadding(false);
        texts.addView(subtitleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 4, 0, 0));

        radioButton = new RadioButton(context);
        radioButton.setSize(AndroidUtilities.dp(20.0f));
        radioButton.setColor(
                Theme.getColor(Theme.key_radioBackground, resourcesProvider),
                Theme.getColor(Theme.key_radioBackgroundChecked, resourcesProvider)
        );
        addView(radioButton, LayoutHelper.createFrame(
                22, 22,
                (LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT) | Gravity.CENTER_VERTICAL,
                21, 0, 21, 0
        ));
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(
                MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(62.0f) + (needDivider ? 1 : 0), MeasureSpec.EXACTLY)
        );
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (needDivider) {
            canvas.drawLine(
                    LocaleController.isRTL ? 0 : AndroidUtilities.dp(21.0f),
                    getMeasuredHeight() - 1,
                    getMeasuredWidth() - (LocaleController.isRTL ? AndroidUtilities.dp(21.0f) : 0),
                    getMeasuredHeight() - 1,
                    Theme.dividerPaint
            );
        }
    }

    public void set(Service service, boolean checked, boolean divider) {
        boolean animated = boundService != null && boundService.equals(service);
        boundService = service;
        needDivider = divider;
        titleView.setText(service.getModel());
        subtitleView.setText(service.getUrl());
        radioButton.setChecked(checked, animated);
        invalidate();
    }

    public static class Factory extends UItem.UItemFactory<ServiceCell> {
        static {
            UItem.UItemFactory.setup(new Factory());
        }

        @Override
        public ServiceCell createView(Context context, RecyclerListView listView, int currentAccount, int classGuid, Theme.ResourcesProvider resourcesProvider) {
            return new ServiceCell(context, resourcesProvider);
        }

        @Override
        public void bindView(View view, UItem item, boolean divider, UniversalAdapter adapter, UniversalRecyclerView listView) {
            if (view instanceof ServiceCell && item.object instanceof Service) {
                ((ServiceCell) view).set((Service) item.object, item.checked, divider);
            }
        }

        @Override
        public boolean contentsEquals(UItem a, UItem b) {
            if (!(a.object instanceof Service) || !(b.object instanceof Service)) {
                return false;
            }
            Service first = (Service) a.object;
            Service second = (Service) b.object;
            return a.checked == b.checked
                    && first.getProtocol() == second.getProtocol()
                    && first.isReasoningEnabled() == second.isReasoningEnabled()
                    && TextUtils.equals(first.getModel(), second.getModel())
                    && TextUtils.equals(first.getUrl(), second.getUrl());
        }

        public static UItem asServiceCell(Service service) {
            UItem item = UItem.ofFactory(Factory.class);
            item.object = service;
            item.checked = service.isSelected();
            return item;
        }
    }
}

package org.telegram.ui;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.utils.settings.SharedSettings;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.utils.recorder.round.RoundVideoSession;

/** Configures round-video recording. */
public class RoundVideoSettingsActivity extends BaseFragment {
    private static final int TYPE_HEADER = 0;
    private static final int TYPE_CHECK = 1;
    private static final int TYPE_VALUE = 2;
    private static final int TYPE_INFO = 3;

    private static final int ROW_GENERAL_HEADER = 0;
    private static final int ROW_OUTPUT_RESOLUTION = 1;
    private static final int ROW_CAMERA_RESOLUTION = 2;
    private static final int ROW_FRAME_RATE = 3;
    private static final int ROW_BITRATE = 4;
    private static final int ROW_LOW_LIGHT = 5;
    private static final int ROW_BRIGHTNESS = 6;
    private static final int ROW_SHADOWS = 7;
    private static final int ROW_COLOR = 8;
    private static final int ROW_WARMTH = 9;
    private static final int ROW_FRAMING = 10;
    private static final int ROW_INSTANT_SWITCH = 11;
    private static final int ROW_GENERAL_INFO = 12;
    private static final int ROW_COMPOSITION_HEADER = 13;
    private static final int ROW_COMPOSITION = 14;
    private static final int ROW_COMPOSITION_INFO = 15;
    private static final int ROW_COUNT = BuildConfig.DEBUG_PRIVATE_VERSION ? 16 : 13;

    private static final int[] BITRATES = {
            750_000,
            1_000_000,
            1_200_000,
            2_000_000,
            3_000_000,
            4_000_000,
            6_000_000
    };

    private static final RoundVideoSession.OutputResolution[] OUTPUT_RESOLUTIONS = {
            RoundVideoSession.OutputResolution.P640,
            RoundVideoSession.OutputResolution.P480,
            RoundVideoSession.OutputResolution.P360
    };

    private RecyclerListView listView;
    private ListAdapter adapter;

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        simpleActionBar.setBackButtonImage(R.drawable.ic_ab_back);
        simpleActionBar.setTitle(LocaleController.getString(R.string.RoundVideoSettings));
        simpleActionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        FrameLayout frameLayout = new FrameLayout(context);
        fragmentView = frameLayout;

        listView = new RecyclerListView(context);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        listView.setLayoutManager(new LinearLayoutManager(context));
        listView.setVerticalScrollBarEnabled(false);
        listView.setAdapter(adapter = new ListAdapter(context));
        listView.setOnItemClickListener((view, position) -> onRowClicked(position));
        frameLayout.addView(listView, LayoutHelper.createFrame(
                LayoutHelper.MATCH_PARENT,
                LayoutHelper.MATCH_PARENT
        ));
        return fragmentView;
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @Nullable
    @Override
    protected RecyclerListView getListViewForSimpleGlass() {
        return listView;
    }

    private void onRowClicked(int position) {
        if (position == ROW_OUTPUT_RESOLUTION) {
            showChoice(
                    R.string.RoundVideoOutputResolution,
                    new CharSequence[]{"640p", "480p", "360p"},
                    index -> SharedSettings.roundVideoOutputResolution.set(OUTPUT_RESOLUTIONS[index])
            );
        } else if (position == ROW_CAMERA_RESOLUTION) {
            showChoice(
                    R.string.RoundVideoCameraResolution,
                    new CharSequence[]{
                            LocaleController.getString(R.string.RoundVideoCameraResolutionHigh),
                            LocaleController.getString(R.string.RoundVideoCameraResolutionMedium),
                            LocaleController.getString(R.string.RoundVideoCameraResolutionLow)
                    },
                    index -> SharedSettings.roundVideoCameraResolution.set(
                            RoundVideoSession.CameraResolution.values()[index]
                    )
            );
        } else if (position == ROW_FRAME_RATE) {
            showChoice(
                    R.string.RoundVideoFrameRate,
                    new CharSequence[]{"30 FPS", "60 FPS"},
                    index -> SharedSettings.roundVideoFrameRate.set(index == 0
                            ? RoundVideoSession.FrameRate.FPS_30
                            : RoundVideoSession.FrameRate.FPS_60)
            );
        } else if (position == ROW_BITRATE) {
            CharSequence[] labels = new CharSequence[BITRATES.length];
            for (int i = 0; i < BITRATES.length; i++) {
                labels[i] = formatBitrate(BITRATES[i]);
            }
            showChoice(
                    R.string.RoundVideoBitrate,
                    labels,
                    index -> SharedSettings.roundVideoVideoBitrate.set(BITRATES[index])
            );
        } else if (position == ROW_LOW_LIGHT) {
            showChoice(
                    R.string.RoundVideoLowLight,
                    new CharSequence[]{
                            lowLightLabel(RoundVideoSession.LowLight.SMOOTHEST),
                            lowLightLabel(RoundVideoSession.LowLight.BALANCED),
                            lowLightLabel(RoundVideoSession.LowLight.BRIGHTER),
                            lowLightLabel(RoundVideoSession.LowLight.BRIGHTEST)
                    },
                    index -> SharedSettings.roundVideoLowLight.set(
                            RoundVideoSession.LowLight.values()[index]
                    )
            );
        } else if (position == ROW_BRIGHTNESS) {
            showChoice(
                    R.string.RoundVideoBrightness,
                    new CharSequence[]{
                            brightnessLabel(RoundVideoSession.Brightness.NORMAL),
                            brightnessLabel(RoundVideoSession.Brightness.SLIGHT),
                            brightnessLabel(RoundVideoSession.Brightness.BRIGHTER),
                            brightnessLabel(RoundVideoSession.Brightness.BRIGHTEST)
                    },
                    index -> SharedSettings.roundVideoBrightness.set(
                            RoundVideoSession.Brightness.values()[index]
                    )
            );
        } else if (position == ROW_SHADOWS) {
            showChoice(
                    R.string.RoundVideoShadows,
                    new CharSequence[]{
                            shadowsLabel(RoundVideoSession.Shadows.NORMAL),
                            shadowsLabel(RoundVideoSession.Shadows.LIFTED),
                            shadowsLabel(RoundVideoSession.Shadows.LIFTED_MORE)
                    },
                    index -> SharedSettings.roundVideoShadows.set(
                            RoundVideoSession.Shadows.values()[index]
                    )
            );
        } else if (position == ROW_COLOR) {
            showChoice(
                    R.string.RoundVideoColor,
                    new CharSequence[]{
                            colorLabel(RoundVideoSession.ColorStrength.NORMAL),
                            colorLabel(RoundVideoSession.ColorStrength.SOFTER),
                            colorLabel(RoundVideoSession.ColorStrength.SOFTEST)
                    },
                    index -> SharedSettings.roundVideoColorStrength.set(
                            RoundVideoSession.ColorStrength.values()[index]
                    )
            );
        } else if (position == ROW_WARMTH) {
            showChoice(
                    R.string.RoundVideoWarmth,
                    new CharSequence[]{
                            warmthLabel(RoundVideoSession.Warmth.NORMAL),
                            warmthLabel(RoundVideoSession.Warmth.SLIGHT),
                            warmthLabel(RoundVideoSession.Warmth.WARMER),
                            warmthLabel(RoundVideoSession.Warmth.WARMEST)
                    },
                    index -> SharedSettings.roundVideoWarmth.set(
                            RoundVideoSession.Warmth.values()[index]
                    )
            );
        } else if (position == ROW_FRAMING) {
            showChoice(
                    R.string.RoundVideoFraming,
                    new CharSequence[]{
                            framingLabel(RoundVideoSession.Framing.WIDE),
                            framingLabel(RoundVideoSession.Framing.CLOSER),
                            framingLabel(RoundVideoSession.Framing.CLOSE),
                            framingLabel(RoundVideoSession.Framing.CLOSEST)
                    },
                    index -> SharedSettings.roundVideoFraming.set(
                            RoundVideoSession.Framing.values()[index]
                    )
            );
        } else if (position == ROW_INSTANT_SWITCH) {
            SharedSettings.roundVideoInstantSwitch.set(!SharedSettings.roundVideoInstantSwitch.get());
            adapter.notifyItemChanged(position);
        } else if (position == ROW_COMPOSITION) {
            SharedSettings.roundVideoComposition.set(!SharedSettings.roundVideoComposition.get());
            adapter.notifyItemChanged(position);
        }
    }

    private void showChoice(int titleResId, CharSequence[] choices, ChoiceHandler handler) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(LocaleController.getString(titleResId));
        builder.setItems(choices, (dialog, index) -> {
            handler.onChoice(index);
            adapter.notifyDataSetChanged();
        });
        showDialog(builder.create());
    }

    private static String formatBitrate(int bitrate) {
        if (bitrate % 1_000_000 == 0) {
            return (bitrate / 1_000_000) + " Mbps";
        }
        if (bitrate > 1_000_000) {
            return String.format(java.util.Locale.US, "%.1f Mbps", bitrate / 1_000_000f);
        }
        return (bitrate / 1_000) + " kbps";
    }

    private interface ChoiceHandler {
        void onChoice(int index);
    }

    private static String lowLightLabel(RoundVideoSession.LowLight mode) {
        switch (mode) {
            case BALANCED:
                return LocaleController.getString(R.string.RoundVideoLowLightBalanced);
            case BRIGHTER:
                return LocaleController.getString(R.string.RoundVideoLowLightBrighter);
            case BRIGHTEST:
                return LocaleController.getString(R.string.RoundVideoLowLightBrightest);
            default:
                return LocaleController.getString(R.string.RoundVideoLowLightSmoothest);
        }
    }

    private static String brightnessLabel(RoundVideoSession.Brightness brightness) {
        switch (brightness) {
            case SLIGHT:
                return LocaleController.getString(R.string.RoundVideoBrightnessSlight);
            case BRIGHTER:
                return LocaleController.getString(R.string.RoundVideoBrightnessBrighter);
            case BRIGHTEST:
                return LocaleController.getString(R.string.RoundVideoBrightnessBrightest);
            default:
                return LocaleController.getString(R.string.RoundVideoBrightnessNormal);
        }
    }

    private static String shadowsLabel(RoundVideoSession.Shadows shadows) {
        switch (shadows) {
            case LIFTED:
                return LocaleController.getString(R.string.RoundVideoShadowsLifted);
            case LIFTED_MORE:
                return LocaleController.getString(R.string.RoundVideoShadowsLiftedMore);
            default:
                return LocaleController.getString(R.string.RoundVideoShadowsNormal);
        }
    }

    private static String colorLabel(RoundVideoSession.ColorStrength strength) {
        switch (strength) {
            case SOFTER:
                return LocaleController.getString(R.string.RoundVideoColorSofter);
            case SOFTEST:
                return LocaleController.getString(R.string.RoundVideoColorSoftest);
            default:
                return LocaleController.getString(R.string.RoundVideoColorNormal);
        }
    }

    private static String warmthLabel(RoundVideoSession.Warmth warmth) {
        switch (warmth) {
            case SLIGHT:
                return LocaleController.getString(R.string.RoundVideoWarmthSlight);
            case WARMER:
                return LocaleController.getString(R.string.RoundVideoWarmthWarmer);
            case WARMEST:
                return LocaleController.getString(R.string.RoundVideoWarmthWarmest);
            default:
                return LocaleController.getString(R.string.RoundVideoWarmthNormal);
        }
    }

    private static String framingLabel(RoundVideoSession.Framing framing) {
        switch (framing) {
            case CLOSER:
                return LocaleController.getString(R.string.RoundVideoFramingCloser);
            case CLOSE:
                return LocaleController.getString(R.string.RoundVideoFramingClose);
            case CLOSEST:
                return LocaleController.getString(R.string.RoundVideoFramingClosest);
            default:
                return LocaleController.getString(R.string.RoundVideoFramingWide);
        }
    }

    private static String cameraResolutionLabel(RoundVideoSession.CameraResolution resolution) {
        if (resolution == RoundVideoSession.CameraResolution.HIGH) {
            return LocaleController.getString(R.string.RoundVideoCameraResolutionHigh);
        } else if (resolution == RoundVideoSession.CameraResolution.MEDIUM) {
            return LocaleController.getString(R.string.RoundVideoCameraResolutionMedium);
        }
        return LocaleController.getString(R.string.RoundVideoCameraResolutionLow);
    }

    private class ListAdapter extends RecyclerListView.SelectionAdapter {
        private final Context context;

        private ListAdapter(Context context) {
            this.context = context;
        }

        @Override
        public int getItemCount() {
            return ROW_COUNT;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int position = holder.getAdapterPosition();
            return position == ROW_OUTPUT_RESOLUTION
                    || position == ROW_CAMERA_RESOLUTION
                    || position == ROW_FRAME_RATE
                    || position == ROW_BITRATE
                    || position == ROW_LOW_LIGHT
                    || position == ROW_BRIGHTNESS
                    || position == ROW_SHADOWS
                    || position == ROW_COLOR
                    || position == ROW_WARMTH
                    || position == ROW_FRAMING
                    || position == ROW_INSTANT_SWITCH
                    || position == ROW_COMPOSITION;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view;
            if (viewType == TYPE_HEADER) {
                view = new HeaderCell(context);
            } else if (viewType == TYPE_CHECK) {
                view = new TextCheckCell(context);
            } else if (viewType == TYPE_VALUE) {
                TextSettingsCell cell = new TextSettingsCell(context);
                cell.setCanDisable(true);
                view = cell;
            } else {
                view = new TextInfoPrivacyCell(context);
            }
            view.setLayoutParams(new RecyclerView.LayoutParams(
                    RecyclerView.LayoutParams.MATCH_PARENT,
                    RecyclerView.LayoutParams.WRAP_CONTENT
            ));
            return new RecyclerListView.Holder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            if (holder.getItemViewType() == TYPE_HEADER) {
                HeaderCell cell = (HeaderCell) holder.itemView;
                cell.setText(position == ROW_GENERAL_HEADER
                        ? LocaleController.getString(R.string.RoundVideoGeneral)
                        : LocaleController.getString(R.string.RoundVideoComposition));
            } else if (holder.getItemViewType() == TYPE_CHECK) {
                TextCheckCell cell = (TextCheckCell) holder.itemView;
                if (position == ROW_INSTANT_SWITCH) {
                    cell.setTextAndCheck(
                            LocaleController.getString(R.string.RoundVideoInstantSwitch),
                            SharedSettings.roundVideoInstantSwitch.get(),
                            false
                    );
                } else {
                    cell.setTextAndCheck(
                            LocaleController.getString(R.string.RoundVideoCompositionEnabled),
                            SharedSettings.roundVideoComposition.get(),
                            false
                    );
                }
            } else if (holder.getItemViewType() == TYPE_VALUE) {
                TextSettingsCell cell = (TextSettingsCell) holder.itemView;
                if (position == ROW_OUTPUT_RESOLUTION) {
                    cell.setTextAndValue(
                            LocaleController.getString(R.string.RoundVideoOutputResolution),
                            SharedSettings.roundVideoOutputResolution.get().getSize() + "p",
                            true
                    );
                } else if (position == ROW_CAMERA_RESOLUTION) {
                    cell.setTextAndValue(
                            LocaleController.getString(R.string.RoundVideoCameraResolution),
                            cameraResolutionLabel(SharedSettings.roundVideoCameraResolution.get()),
                            true
                    );
                } else if (position == ROW_FRAME_RATE) {
                    cell.setTextAndValue(
                            LocaleController.getString(R.string.RoundVideoFrameRate),
                            SharedSettings.roundVideoFrameRate.get().getValue() + " FPS",
                            true
                    );
                } else if (position == ROW_LOW_LIGHT) {
                    cell.setTextAndValue(
                            LocaleController.getString(R.string.RoundVideoLowLight),
                            lowLightLabel(SharedSettings.roundVideoLowLight.get()),
                            true
                    );
                } else if (position == ROW_BRIGHTNESS) {
                    cell.setTextAndValue(
                            LocaleController.getString(R.string.RoundVideoBrightness),
                            brightnessLabel(SharedSettings.roundVideoBrightness.get()),
                            true
                    );
                } else if (position == ROW_SHADOWS) {
                    cell.setTextAndValue(
                            LocaleController.getString(R.string.RoundVideoShadows),
                            shadowsLabel(SharedSettings.roundVideoShadows.get()),
                            true
                    );
                } else if (position == ROW_COLOR) {
                    cell.setTextAndValue(
                            LocaleController.getString(R.string.RoundVideoColor),
                            colorLabel(SharedSettings.roundVideoColorStrength.get()),
                            true
                    );
                } else if (position == ROW_WARMTH) {
                    cell.setTextAndValue(
                            LocaleController.getString(R.string.RoundVideoWarmth),
                            warmthLabel(SharedSettings.roundVideoWarmth.get()),
                            true
                    );
                } else if (position == ROW_FRAMING) {
                    cell.setTextAndValue(
                            LocaleController.getString(R.string.RoundVideoFraming),
                            framingLabel(SharedSettings.roundVideoFraming.get()),
                            true
                    );
                } else {
                    cell.setTextAndValue(
                            LocaleController.getString(R.string.RoundVideoBitrate),
                            formatBitrate(SharedSettings.roundVideoVideoBitrate.get()),
                            true
                    );
                }
            } else {
                TextInfoPrivacyCell cell = (TextInfoPrivacyCell) holder.itemView;
                cell.setText(position == ROW_GENERAL_INFO
                        ? LocaleController.getString(R.string.RoundVideoGeneralInfo)
                        + "\n\n" + LocaleController.getString(R.string.RoundVideoBitrateInfo)
                        + "\n\n" + LocaleController.getString(R.string.RoundVideoLowLightInfo)
                        + "\n\n" + LocaleController.getString(R.string.RoundVideoBrightnessInfo)
                        + "\n\n" + LocaleController.getString(R.string.RoundVideoLookInfo)
                        + "\n\n" + LocaleController.getString(R.string.RoundVideoFramingInfo)
                        + "\n\n" + LocaleController.getString(R.string.RoundVideoInstantSwitchInfo)
                        : LocaleController.getString(R.string.RoundVideoCompositionInfo));
            }
        }

        @Override
        public int getItemViewType(int position) {
            if (position == ROW_GENERAL_HEADER || position == ROW_COMPOSITION_HEADER) {
                return TYPE_HEADER;
            }
            if (position == ROW_INSTANT_SWITCH
                    || position == ROW_COMPOSITION) {
                return TYPE_CHECK;
            }
            if (position == ROW_GENERAL_INFO || position == ROW_COMPOSITION_INFO) {
                return TYPE_INFO;
            }
            return TYPE_VALUE;
        }
    }
}

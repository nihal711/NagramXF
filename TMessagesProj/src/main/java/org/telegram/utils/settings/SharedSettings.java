package org.telegram.utils.settings;

import org.telegram.messenger.BuildConfig;
import org.telegram.ui.ActionBar.SimpleActionBarDoneButton;
import org.telegram.utils.recorder.round.RoundVideoSession;
import org.telegram.utils.recorder.audio.AudioRecordingSession;

public final class SharedSettings {

    public static final BooleanSetting experimentalSettingsAllowed =
        BooleanSetting.of("experimental_settings_allowed", BuildConfig.DEBUG_VERSION);

    public static final BooleanSetting audioRecorderV2Enabled =
        BooleanSetting.of("audio_recorder_v2_enabled", BuildConfig.DEBUG_VERSION);

    public static final EnumSetting<AudioRecordingSession.NoiseSuppression> audioRecorderNoiseSuppression =
        EnumSetting.of("audio_recorder_noise_suppression", AudioRecordingSession.NoiseSuppression.DISABLED);

    public static final EnumSetting<RoundVideoSession.OutputResolution> roundVideoOutputResolution =
        EnumSetting.of("round_video_output_resolution", RoundVideoSession.OutputResolution.P640);

    public static final EnumSetting<RoundVideoSession.CameraResolution> roundVideoCameraResolution =
        EnumSetting.of("round_video_camera_resolution", RoundVideoSession.CameraResolution.HIGH);

    public static final EnumSetting<RoundVideoSession.FrameRate> roundVideoFrameRate =
        EnumSetting.of("round_video_frame_rate", RoundVideoSession.FrameRate.FPS_30);

    public static final IntSetting roundVideoVideoBitrate =
        IntSetting.of("round_video_video_bitrate", 3_000_000);

    /** How far the camera may slow down in dim light for a brighter but less smooth video. */
    public static final EnumSetting<RoundVideoSession.LowLight> roundVideoLowLight =
        EnumSetting.of("round_video_low_light", RoundVideoSession.LowLight.SMOOTHEST);

    /** Exposes video messages a little brighter than the camera would on its own. */
    public static final EnumSetting<RoundVideoSession.Brightness> roundVideoBrightness =
        EnumSetting.of("round_video_brightness", RoundVideoSession.Brightness.SLIGHT);

    /** Brightens the dark parts of video messages for a softer look. */
    public static final EnumSetting<RoundVideoSession.Shadows> roundVideoShadows =
        EnumSetting.of("round_video_shadows", RoundVideoSession.Shadows.NORMAL);

    /** Tones down the colors of video messages. */
    public static final EnumSetting<RoundVideoSession.ColorStrength> roundVideoColorStrength =
        EnumSetting.of("round_video_color_strength", RoundVideoSession.ColorStrength.NORMAL);

    /** Warms the white balance of video messages. */
    public static final EnumSetting<RoundVideoSession.Warmth> roundVideoWarmth =
        EnumSetting.of("round_video_warmth", RoundVideoSession.Warmth.NORMAL);

    /** Crops the front camera so the face fills more of the circle. */
    public static final EnumSetting<RoundVideoSession.Framing> roundVideoFraming =
        EnumSetting.of("round_video_framing", RoundVideoSession.Framing.WIDE);

    /**
     * The flicker of mains lighting the camera last reported while recording, one of the
     * CameraMetadata.STATISTICS_SCENE_FLICKER values, or 0 before any was seen. Kept by the
     * recorder itself, not shown in the settings.
     */
    public static final IntSetting roundVideoSceneFlicker =
        IntSetting.of("round_video_scene_flicker", 0);

    /** Keeps the other camera streaming while recording so switching cameras is instant. */
    public static final BooleanSetting roundVideoInstantSwitch =
        BooleanSetting.of("round_video_instant_switch", true);

    public static final BooleanSetting roundVideoComposition =
        BooleanSetting.of("round_video_composition", true);

    public static final EnumSetting<RoundVideoSession.CameraFacing> roundVideoLastCamera =
        EnumSetting.of("round_video_last_camera", RoundVideoSession.CameraFacing.FRONT);

    public static final EnumSetting<SimpleActionBarDoneButton.Style> headerDoneButtonStyle =
        EnumSetting.of("header_done_button_style", SimpleActionBarDoneButton.Style.GLASS);

    public static final EnumSetting<SimpleActionBarDoneButton.Shape> headerDoneButtonShape =
        EnumSetting.of("header_done_button_shape", SimpleActionBarDoneButton.Shape.TEXT);

    private SharedSettings() {
    }
}

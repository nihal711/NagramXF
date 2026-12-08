package com.exteragram.messenger.ai.ui.activities;

import android.content.Context;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;

import com.exteragram.messenger.ai.AiConfig;
import com.exteragram.messenger.ai.AiController;
import com.exteragram.messenger.ai.data.Service;
import com.exteragram.messenger.ai.data.Suggestions;
import com.exteragram.messenger.ai.network.Client;
import com.exteragram.messenger.ai.network.GenerationCallback;
import com.exteragram.messenger.ai.network.NativeChatClient;
import com.exteragram.messenger.preferences.BasePreferencesActivity;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.Cells.EditTextCell;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;
import java.util.List;

import tw.nekomimi.nekogram.llm.net.OpenAICompatClient;
import tw.nekomimi.nekogram.llm.utils.LlmUrlNormalizer;

/**
 * Create or edit an AI service endpoint: provider preset selector, inline endpoint/model/key
 * fields, protocol & reasoning controls, plus model fetching and connection testing.
 */
public class EditServiceActivity extends BasePreferencesActivity {

    private static final int MENU_DONE = 1;

    private static final int ID_PRESET_BASE = 100;
    private static final int ID_URL = 201;
    private static final int ID_MODEL = 202;
    private static final int ID_KEY = 203;
    private static final int ID_PROTOCOL = 204;
    private static final int ID_REASONING = 205;
    private static final int ID_FETCH_MODELS = 301;
    private static final int ID_TEST_CONNECTION = 302;

    private static final int URL_MAX_LENGTH = 256;
    private static final int MODEL_MAX_LENGTH = 128;

    private static final int[] PRESET_ORDER = {
            ProviderPresets.PRESET_GEMINI,
            ProviderPresets.PRESET_OPENAI,
            ProviderPresets.PRESET_CLAUDE,
            ProviderPresets.PRESET_DEEPSEEK,
            ProviderPresets.PRESET_OPENROUTER,
            ProviderPresets.PRESET_GROQ,
            ProviderPresets.PRESET_XAI,
            ProviderPresets.PRESET_CUSTOM
    };

    private final Service currentService;
    private int presetIndex;
    private int protocol = Service.PROTOCOL_OPENAI;
    private boolean reasoningEnabled;

    private EditTextCell urlCell;
    private EditTextCell modelCell;
    private EditTextCell keyCell;
    private View doneButton;

    public EditServiceActivity() {
        this.currentService = null;
        this.presetIndex = ProviderPresets.PRESET_GEMINI;
        this.protocol = defaultProtocolForPreset(this.presetIndex);
    }

    public EditServiceActivity(int preset) {
        this.currentService = null;
        this.presetIndex = (preset >= 0 && preset < ProviderPresets.PRESET_NAMES.length)
                ? preset
                : ProviderPresets.PRESET_CUSTOM;
        this.protocol = defaultProtocolForPreset(this.presetIndex);
    }

    public EditServiceActivity(Service service) {
        this.currentService = service;
        this.presetIndex = service != null ? detectPreset(service.getUrl()) : ProviderPresets.PRESET_GEMINI;
        if (service != null) {
            this.protocol = service.getProtocol();
            this.reasoningEnabled = service.isReasoningEnabled();
        } else {
            this.protocol = defaultProtocolForPreset(this.presetIndex);
        }
    }

    private static int detectPreset(String url) {
        if (TextUtils.isEmpty(url)) {
            return ProviderPresets.PRESET_CUSTOM;
        }
        String trimmed = url.trim();
        for (int i = 1; i < ProviderPresets.PRESET_URLS.length; i++) {
            if (trimmed.equals(ProviderPresets.PRESET_URLS[i])) {
                return i;
            }
        }
        return ProviderPresets.PRESET_CUSTOM;
    }

    private static int defaultProtocolForPreset(int preset) {
        if (preset == ProviderPresets.PRESET_CLAUDE) {
            return Service.PROTOCOL_CLAUDE;
        }
        if (preset == ProviderPresets.PRESET_GEMINI) {
            return Service.PROTOCOL_GEMINI;
        }
        return Service.PROTOCOL_OPENAI;
    }

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    protected CharSequence getTitle() {
        return LocaleController.getString(currentService != null ? R.string.AIChatEditService : R.string.AIChatNewService);
    }

    @Override
    public View createView(Context context) {
        createFields(context);
        View view = super.createView(context);

        simpleActionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == MENU_DONE) {
                    saveConfig();
                }
            }
        });
        SimpleActionBarMenu menu = simpleActionBar.createMenu();
        doneButton = menu.addItemWithWidth(MENU_DONE, R.drawable.ic_ab_done, AndroidUtilities.dp(56));
        doneButton.setContentDescription(LocaleController.getString(R.string.Done));
        updateDoneButton();

        return view;
    }

    private void createFields(Context context) {
        int plainInputType = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS;

        urlCell = new EditTextCell(context, LocaleController.getString(R.string.AIChatServiceURL), false, false, URL_MAX_LENGTH, getResourceProvider()) {
            @Override
            protected void onTextChanged(CharSequence newText) {
                updateDoneButton();
            }
        };
        urlCell.editText.setInputType(plainInputType);
        urlCell.editText.setRawInputType(plainInputType);
        urlCell.setShowLimitWhenEmpty(false);
        urlCell.setDivider(true);

        modelCell = new EditTextCell(context, LocaleController.getString(R.string.AIChatServiceModel), false, false, MODEL_MAX_LENGTH, getResourceProvider()) {
            @Override
            protected void onTextChanged(CharSequence newText) {
                updateDoneButton();
            }
        };
        modelCell.editText.setInputType(plainInputType);
        modelCell.editText.setRawInputType(plainInputType);
        modelCell.setShowLimitWhenEmpty(false);
        modelCell.setDivider(true);

        keyCell = new EditTextCell(context, LocaleController.getString(R.string.AIChatServiceKey), false, false, -1, getResourceProvider()) {
            @Override
            protected void onTextChanged(CharSequence newText) {
                updateDoneButton();
            }
        };
        keyCell.editText.setInputType(plainInputType);
        keyCell.editText.setRawInputType(plainInputType);
        keyCell.setDivider(true);

        if (currentService != null) {
            urlCell.setText(currentService.getUrl() != null ? currentService.getUrl() : "");
            modelCell.setText(currentService.getModel() != null ? currentService.getModel() : "");
            keyCell.setText(currentService.getKey() != null ? currentService.getKey() : "");
        } else {
            applyPresetFields(presetIndex, true);
        }
    }

    private void applyPresetFields(int newPreset, boolean initial) {
        if (urlCell == null || modelCell == null) {
            return;
        }
        if (newPreset == ProviderPresets.PRESET_CUSTOM) {
            String currentUrl = getEffectiveUrl();
            if (initial || TextUtils.isEmpty(currentUrl) || detectPreset(currentUrl) != ProviderPresets.PRESET_CUSTOM) {
                urlCell.setText(initial ? AiConfig.DEFAULT_SERVICE.getUrl() : "");
                modelCell.setText(initial ? AiConfig.DEFAULT_SERVICE.getModel() : "");
            }
            protocol = Service.PROTOCOL_OPENAI;
        } else {
            urlCell.setText(ProviderPresets.PRESET_URLS[newPreset]);
            modelCell.setText(ProviderPresets.PRESET_DEFAULT_MODELS[newPreset]);
            protocol = defaultProtocolForPreset(newPreset);
        }
        updateDoneButton();
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(LocaleController.getString(R.string.AIChatProvider)));
        for (int preset : PRESET_ORDER) {
            String label = preset == ProviderPresets.PRESET_CUSTOM
                    ? LocaleController.getString(R.string.AIChatCustomRoles)
                    : ProviderPresets.PRESET_NAMES[preset];
            items.add(UItem.asRadio(ID_PRESET_BASE + preset, label).setChecked(presetIndex == preset));
        }
        items.add(UItem.asShadow(LocaleController.getString(R.string.AIChatProviderInfo)));

        items.add(UItem.asHeader(LocaleController.getString(R.string.AIChatServiceInfo)));
        items.add(UItem.asCustom(ID_URL, urlCell));
        items.add(UItem.asCustom(ID_MODEL, modelCell));
        items.add(UItem.asCustom(ID_KEY, keyCell));
        items.add(UItem.asSettingsCell(ID_PROTOCOL, LocaleController.getString(R.string.AIChatProtocol), protocolName(protocol)));
        items.add(UItem.asCheck(
                ID_REASONING,
                LocaleController.getString(R.string.AIChatReasoning),
                LocaleController.getString(R.string.AIChatReasoningInfo),
                true
        ).setChecked(reasoningEnabled));
        items.add(UItem.asShadow(null));

        items.add(UItem.asButton(ID_FETCH_MODELS, LocaleController.getString(R.string.AIChatFetchModels)).accent());
        items.add(UItem.asButton(ID_TEST_CONNECTION, LocaleController.getString(R.string.AIChatTestConnection)).accent());
        items.add(UItem.asShadow(null));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id >= ID_PRESET_BASE && item.id < ID_PRESET_BASE + ProviderPresets.PRESET_NAMES.length) {
            int chosen = item.id - ID_PRESET_BASE;
            if (presetIndex != chosen) {
                presetIndex = chosen;
                applyPresetFields(chosen, false);
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
            }
            return;
        }
        if (item.id == ID_PROTOCOL) {
            showProtocolPicker();
        } else if (item.id == ID_REASONING) {
            reasoningEnabled = !reasoningEnabled;
            if (listView != null && listView.adapter != null) {
                listView.adapter.update(true);
            }
        } else if (item.id == ID_FETCH_MODELS) {
            fetchModels();
        } else if (item.id == ID_TEST_CONNECTION) {
            testConnection();
        }
    }

    private String getEffectiveUrl() {
        return urlCell != null ? urlCell.getText().toString().trim() : "";
    }

    private String getEffectiveModel() {
        return modelCell != null ? modelCell.getText().toString().trim() : "";
    }

    private String getEffectiveKey() {
        return keyCell != null ? keyCell.getText().toString().trim() : "";
    }

    /** The Google preset targets the OpenAI surface, so its native base is the parent path. */
    private static String nativeBaseUrl(String url) {
        String trimmed = url == null ? "" : url.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        if (trimmed.endsWith("/openai")) {
            trimmed = trimmed.substring(0, trimmed.length() - "/openai".length());
        }
        return LlmUrlNormalizer.normalizeBaseUrl(trimmed);
    }

    private static String protocolName(int protocol) {
        switch (protocol) {
            case Service.PROTOCOL_CLAUDE:
                return LocaleController.getString(R.string.AIChatProtocolAnthropic);
            case Service.PROTOCOL_GEMINI:
                return LocaleController.getString(R.string.AIChatProtocolGemini);
            case Service.PROTOCOL_OPENAI:
            default:
                return LocaleController.getString(R.string.AIChatProtocolOpenAi);
        }
    }

    private void showProtocolPicker() {
        if (getParentActivity() == null) {
            return;
        }
        String[] options = new String[]{
                protocolName(Service.PROTOCOL_OPENAI),
                protocolName(Service.PROTOCOL_CLAUDE),
                protocolName(Service.PROTOCOL_GEMINI)
        };
        int selected = protocol == Service.PROTOCOL_CLAUDE ? 1 : protocol == Service.PROTOCOL_GEMINI ? 2 : 0;
        AlertsCreator.createSingleChoiceDialog(
                getParentActivity(),
                options,
                LocaleController.getString(R.string.AIChatProtocol),
                selected,
                (dialog, which) -> {
                    protocol = which == 1 ? Service.PROTOCOL_CLAUDE : which == 2 ? Service.PROTOCOL_GEMINI : Service.PROTOCOL_OPENAI;
                    if (listView != null && listView.adapter != null) {
                        listView.adapter.update(true);
                    }
                }
        ).show();
    }

    private void updateDoneButton() {
        if (doneButton == null) {
            return;
        }
        boolean canSave = !TextUtils.isEmpty(getEffectiveUrl())
                && !TextUtils.isEmpty(getEffectiveModel())
                && !TextUtils.isEmpty(getEffectiveKey());
        doneButton.setEnabled(canSave);
        doneButton.animate().alpha(canSave ? 1.0f : 0.5f).setDuration(150).start();
    }

    private void fetchModels() {
        String rawUrl = getEffectiveUrl();
        String url = protocol == Service.PROTOCOL_OPENAI
                ? LlmUrlNormalizer.normalizeBaseUrl(rawUrl)
                : nativeBaseUrl(rawUrl);
        String key = getEffectiveKey();
        if (TextUtils.isEmpty(url) || TextUtils.isEmpty(key)) {
            if (TextUtils.isEmpty(url) && urlCell != null) AndroidUtilities.shakeView(urlCell);
            if (TextUtils.isEmpty(key) && keyCell != null) AndroidUtilities.shakeView(keyCell);
            return;
        }

        if (getParentActivity() == null) {
            return;
        }
        AlertDialog progressDialog = new AlertDialog(getParentActivity(), AlertDialog.ALERT_TYPE_SPINNER);
        final boolean[] cancelled = {false};
        progressDialog.setOnCancelListener(d -> cancelled[0] = true);
        progressDialog.show();

        final int requestProtocol = protocol;
        new Thread(() -> {
            OpenAICompatClient.LlmResponse<List<String>> response = requestProtocol == Service.PROTOCOL_OPENAI
                    ? OpenAICompatClient.fetchModels(url, key)
                    : NativeChatClient.fetchModels(requestProtocol, url, key);
            AndroidUtilities.runOnUIThread(() -> {
                dismissProgress(progressDialog);
                if (cancelled[0] || isFinishing() || getParentActivity() == null) {
                    return;
                }
                if (response.isSuccess() && response.data() != null) {
                    ArrayList<String> models = new ArrayList<>(response.data());
                    models.sort(String::compareToIgnoreCase);
                    showModelPicker(models);
                } else {
                    String error = response.error() != null ? response.error() : "Network error";
                    BulletinFactory.of(EditServiceActivity.this).createErrorBulletin(error).show();
                }
            });
        }).start();
    }

    private void showModelPicker(ArrayList<String> models) {
        if (models.isEmpty() || getParentActivity() == null) {
            return;
        }
        String[] items = models.toArray(new String[0]);
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
        builder.setTitle(LocaleController.getString(R.string.AIChatServiceModel));
        builder.setItems(items, (dialog, which) -> {
            if (modelCell != null) {
                modelCell.setText(items[which]);
                updateDoneButton();
            }
        });
        showDialog(builder.create());
    }

    private void testConnection() {
        String url = getEffectiveUrl();
        String key = getEffectiveKey();
        String model = getEffectiveModel();
        if (TextUtils.isEmpty(url) || TextUtils.isEmpty(key) || TextUtils.isEmpty(model)) {
            if (TextUtils.isEmpty(url) && urlCell != null) AndroidUtilities.shakeView(urlCell);
            if (TextUtils.isEmpty(model) && modelCell != null) AndroidUtilities.shakeView(modelCell);
            if (TextUtils.isEmpty(key) && keyCell != null) AndroidUtilities.shakeView(keyCell);
            return;
        }
        if (getParentActivity() == null) {
            return;
        }

        Service service = new Service(url, model, key, protocol, reasoningEnabled);
        Client client = new Client.Builder()
                .serviceOverride(service)
                .roleOverride(Suggestions.ASSISTANT.getRole())
                .build();

        AlertDialog progressDialog = new AlertDialog(getParentActivity(), AlertDialog.ALERT_TYPE_SPINNER);
        String requestId = client.getResponse("Say 'hi'.", new GenerationCallback() {
            @Override
            public void onResponse(String response) {
                dismissProgress(progressDialog);
                if (!isFinishing() && !TextUtils.isEmpty(response)) {
                    BulletinFactory.of(EditServiceActivity.this)
                            .createSimpleBulletin(R.raw.contact_check, LocaleController.getString(R.string.AIChatTestSuccess))
                            .show();
                }
            }

            @Override
            public void onChunk(String chunk) {}

            @Override
            public void onError(int code, String message) {
                dismissProgress(progressDialog);
                if (isFinishing()) {
                    return;
                }
                if (code == 400 && modelCell != null) {
                    AndroidUtilities.shakeView(modelCell);
                } else if ((code == 401 || code == 403) && keyCell != null) {
                    AndroidUtilities.shakeView(keyCell);
                } else if (code == 404 && urlCell != null) {
                    AndroidUtilities.shakeView(urlCell);
                }
                AiController.showErrorBulletin(EditServiceActivity.this, code);
            }
        });
        progressDialog.setOnCancelListener(dialog -> client.stopRequest(requestId));
        progressDialog.show();
    }

    private void saveConfig() {
        String url = getEffectiveUrl();
        String model = getEffectiveModel();
        String key = getEffectiveKey();
        if (TextUtils.isEmpty(url) || TextUtils.isEmpty(model) || TextUtils.isEmpty(key)) {
            if (TextUtils.isEmpty(url) && urlCell != null) AndroidUtilities.shakeView(urlCell);
            if (TextUtils.isEmpty(model) && modelCell != null) AndroidUtilities.shakeView(modelCell);
            if (TextUtils.isEmpty(key) && keyCell != null) AndroidUtilities.shakeView(keyCell);
            return;
        }

        Service service = new Service(url, model, key, protocol, reasoningEnabled);

        boolean sameIdentity = currentService != null && currentService.equals(service);
        if (sameIdentity && currentService.getProtocol() == service.getProtocol()) {
            if (currentService.isReasoningEnabled() != service.isReasoningEnabled()) {
                AiController.getInstance().updateService(currentService, service);
                AiConfig.setSelectedServices(service);
                getNotificationCenter().postNotificationName(NotificationCenter.servicesUpdated);
            }
            finishFragment();
            return;
        }

        if (!sameIdentity && AiController.getInstance().contains(service)) {
            finishFragment();
            return;
        }

        if (getParentActivity() == null) {
            return;
        }
        Client client = new Client.Builder()
                .serviceOverride(service)
                .roleOverride(Suggestions.ASSISTANT.getRole())
                .build();

        AlertDialog progressDialog = new AlertDialog(getParentActivity(), AlertDialog.ALERT_TYPE_SPINNER);
        String requestId = client.getResponse("Say 'hi'.", new GenerationCallback() {
            @Override
            public void onResponse(String response) {
                dismissProgress(progressDialog);
                if (isFinishing() || TextUtils.isEmpty(response)) {
                    return;
                }
                if (currentService != null) {
                    AiController.getInstance().updateService(currentService, service);
                } else {
                    AiController.getInstance().addService(service);
                }
                AiConfig.setSelectedServices(service);
                getNotificationCenter().postNotificationName(NotificationCenter.servicesUpdated);
                finishFragment();
            }

            @Override
            public void onChunk(String chunk) {}

            @Override
            public void onError(int code, String message) {
                dismissProgress(progressDialog);
                if (isFinishing()) {
                    return;
                }
                AiController.showErrorBulletin(EditServiceActivity.this, code);
                if (urlCell != null) AndroidUtilities.shakeView(urlCell);
                if (modelCell != null) AndroidUtilities.shakeView(modelCell);
                if (keyCell != null) AndroidUtilities.shakeView(keyCell);
            }
        });

        progressDialog.setOnCancelListener(dialog -> client.stopRequest(requestId));
        progressDialog.show();
    }

    private void dismissProgress(AlertDialog dialog) {
        if (dialog != null && dialog.isShowing()) {
            try {
                dialog.dismiss();
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
    }
}

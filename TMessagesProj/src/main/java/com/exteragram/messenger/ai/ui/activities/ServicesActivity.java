package com.exteragram.messenger.ai.ui.activities;

import android.view.View;

import com.exteragram.messenger.ai.AiConfig;
import com.exteragram.messenger.ai.AiController;
import com.exteragram.messenger.ai.data.Service;
import com.exteragram.messenger.ai.ui.components.ServiceCell;
import com.exteragram.messenger.preferences.BasePreferencesActivity;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;
import java.util.List;

/**
 * List of configured AI service endpoints. Tap a row to make it the active service,
 * long-press to edit or delete, or tap "New Service" to add another endpoint.
 */
public class ServicesActivity extends BasePreferencesActivity implements NotificationCenter.NotificationCenterDelegate {

    private static final int ID_ADD_SERVICE = 1;

    private List<Service> services = new ArrayList<>();

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    protected CharSequence getTitle() {
        return LocaleController.getString(R.string.AIChatServices);
    }

    @Override
    public boolean onFragmentCreate() {
        boolean result = super.onFragmentCreate();
        NotificationCenter.getInstance(currentAccount).addObserver(this, NotificationCenter.servicesUpdated);
        reloadServices();
        return result;
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        NotificationCenter.getInstance(currentAccount).removeObserver(this, NotificationCenter.servicesUpdated);
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.servicesUpdated) {
            refreshRows();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshRows();
    }

    private void reloadServices() {
        AiController.getInstance().loadServices();
        services = AiController.getInstance().getAll();
    }

    private void refreshRows() {
        reloadServices();
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(LocaleController.getString(R.string.AIChatServices)));
        for (int i = 0; i < services.size(); i++) {
            items.add(ServiceCell.Factory.asServiceCell(services.get(i)));
        }
        items.add(UItem.asButton(ID_ADD_SERVICE, R.drawable.msg_add, LocaleController.getString(R.string.AIChatNewService)).accent());
        items.add(UItem.asShadow(LocaleController.getString(R.string.AIChatServicesInfo)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_ADD_SERVICE) {
            presentFragment(new EditServiceActivity());
            return;
        }
        if (item.object instanceof Service) {
            Service service = (Service) item.object;
            if (!service.isSelected()) {
                AiConfig.setSelectedServices(service);
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
            }
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        if (!(item.object instanceof Service)) {
            return false;
        }
        Service service = (Service) item.object;
        ItemOptions.makeOptions(this, view)
                .add(R.drawable.msg_edit, LocaleController.getString(R.string.Edit), () -> presentFragment(new EditServiceActivity(service)))
                .add(R.drawable.msg_delete, LocaleController.getString(R.string.Delete), true, () -> {
                    if (AiController.getInstance().removeService(service)) {
                        if (service.isSelected()) {
                            AiConfig.clearSelectedService();
                        }
                        refreshRows();
                    }
                })
                .setScrimViewBackground(listView.getClipBackground(view))
                .setGravity(LocaleController.isRTL ? 3 : 5)
                .show();
        return true;
    }
}

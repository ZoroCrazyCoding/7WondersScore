package com.example.sevenwondersscore;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.Observer;

final class SyncPrompt implements DefaultLifecycleObserver, Observer<GameStore.Sync> {
    private final AppCompatActivity activity;
    private final GameStore store;
    private AlertDialog dialog;

    static void bind(AppCompatActivity activity) {
        activity.getLifecycle().addObserver(new SyncPrompt(activity));
    }

    private SyncPrompt(AppCompatActivity activity) {
        this.activity = activity;
        store = GameStore.get(activity);
    }

    @Override
    public void onResume(LifecycleOwner owner) {
        store.sync.observeForever(this);
    }

    @Override
    public void onPause(LifecycleOwner owner) {
        store.sync.removeObserver(this);
    }

    @Override
    public void onDestroy(LifecycleOwner owner) {
        if (dialog != null) dialog.dismiss();
    }

    @Override
    public void onChanged(GameStore.Sync state) {
        if (state != GameStore.Sync.DEFERRED && dialog != null) dialog.dismiss();
        GameTransfer transfer = store.takePrompt();
        if (transfer == null) return;

        CharSequence[] choices = {activity.getText(R.string.sync_merge),
                activity.getText(R.string.sync_replace), activity.getText(R.string.sync_keep)};
        dialog = new AlertDialog.Builder(activity)
                .setTitle(activity.getString(R.string.sync_conflict, transfer.local.size(),
                        transfer.online.getRef().getRoot().toString()))
                .setItems(choices, (d, index) -> {
                    if (index == 0) store.resolve(transfer, GameTransfer.Choice.MERGE);
                    else confirm(transfer, index == 1);
                })
                .setNegativeButton(R.string.sync_later, null)
                .show();
    }

    private void confirm(GameTransfer transfer, boolean replace) {
        dialog = new AlertDialog.Builder(activity)
                .setTitle(replace ? R.string.sync_replace : R.string.sync_keep)
                .setMessage(replace ? R.string.sync_replace_warning : R.string.sync_keep_warning)
                .setPositiveButton(replace ? R.string.sync_replace_button : R.string.sync_discard_button,
                        (d, which) -> {
                            if (replace) {
                                DeletionPassword.confirm(activity,
                                        () -> store.resolve(transfer, GameTransfer.Choice.REPLACE));
                            } else {
                                store.resolve(transfer, GameTransfer.Choice.KEEP_ONLINE);
                            }
                        })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}

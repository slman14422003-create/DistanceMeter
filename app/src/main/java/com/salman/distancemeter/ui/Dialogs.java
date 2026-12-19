package com.salman.distancemeter.ui;

import android.content.Context;
import android.view.LayoutInflater;

import androidx.annotation.StringRes;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.salman.distancemeter.R;
import com.salman.distancemeter.databinding.DialogInputBinding;

public final class Dialogs {

    public interface TextCallback {
        void onText(String text);
    }

    public interface ConfirmCallback {
        void onConfirmed();
    }

    private Dialogs() {
    }

    public static void prompt(Context context, @StringRes int titleRes, String initial, final TextCallback callback) {
        final DialogInputBinding binding = DialogInputBinding.inflate(LayoutInflater.from(context));
        binding.dialogInput.setText(initial);
        binding.dialogInput.setSelection(binding.dialogInput.getText().length());
        new MaterialAlertDialogBuilder(context)
                .setTitle(titleRes)
                .setView(binding.getRoot())
                .setPositiveButton(R.string.dialog_ok, (dialog, which) ->
                        callback.onText(binding.dialogInput.getText().toString().trim()))
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    public static void confirm(Context context, @StringRes int titleRes, @StringRes int messageRes,
                               final ConfirmCallback callback) {
        new MaterialAlertDialogBuilder(context)
                .setTitle(titleRes)
                .setMessage(messageRes)
                .setPositiveButton(R.string.dialog_ok, (dialog, which) -> callback.onConfirmed())
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }
}

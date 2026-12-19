package com.salman.distancemeter.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.salman.distancemeter.R;
import com.salman.distancemeter.data.HistoryStore;
import com.salman.distancemeter.data.Measurement;
import com.salman.distancemeter.data.RecordFormatter;
import com.salman.distancemeter.databinding.FragmentHistoryBinding;
import com.salman.distancemeter.util.InsetsUtil;

import java.util.List;

public class HistoryFragment extends BaseTabFragment implements HistoryAdapter.Listener {

    private FragmentHistoryBinding b;
    private HistoryStore store;
    private HistoryAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentHistoryBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        store = new HistoryStore(requireContext());
        adapter = new HistoryAdapter(this);
        b.historyList.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.historyList.setAdapter(adapter);
        b.btnClearAll.setOnClickListener(v -> Dialogs.confirm(requireContext(), R.string.history_clear_all,
                R.string.history_clear_confirm, () -> {
                    store.clear();
                    reload();
                }));
        InsetsUtil.applyPadding(b.historyContent, getResources().getDimensionPixelSize(R.dimen.content_top_extra),
                getResources().getDimensionPixelSize(R.dimen.content_bottom_extra), false);
        reload();
    }

    private void reload() {
        if (b == null) {
            return;
        }
        List<Measurement> items = store.list();
        adapter.submit(items);
        b.historyEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        b.historyList.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
        b.btnClearAll.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
        b.historyCount.setText(items.isEmpty() ? "" : getString(R.string.history_count, items.size()));
    }

    @Override
    public void onMenuClicked(View anchor, final Measurement m) {
        PopupMenu menu = new PopupMenu(requireContext(), anchor);
        menu.inflate(R.menu.history_item);
        menu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_rename) {
                Dialogs.prompt(requireContext(), R.string.action_rename, m.label, text -> {
                    store.rename(m.id, text);
                    reload();
                });
                return true;
            } else if (id == R.id.action_copy) {
                ClipboardManager cm = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name),
                            RecordFormatter.shareText(requireContext(), m)));
                    Toast.makeText(requireContext(), R.string.msg_copied, Toast.LENGTH_SHORT).show();
                }
                return true;
            } else if (id == R.id.action_share) {
                Intent send = new Intent(Intent.ACTION_SEND);
                send.setType("text/plain");
                send.putExtra(Intent.EXTRA_TEXT, RecordFormatter.shareText(requireContext(), m));
                startActivity(Intent.createChooser(send, getString(R.string.action_share)));
                return true;
            } else if (id == R.id.action_delete) {
                store.remove(m.id);
                reload();
                return true;
            }
            return false;
        });
        menu.show();
    }

    @Override
    protected void onTabActive() {
        reload();
    }

    @Override
    protected void onTabInactive() {
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}

package app.relay.chat.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import app.relay.chat.R;
import app.relay.chat.RelayApp;
import app.relay.chat.core.docs.FileBlocks;
import app.relay.chat.data.Chat;
import app.relay.chat.data.ChatStore;
import app.relay.chat.data.Msg;
import app.relay.chat.engine.Async;
import app.relay.chat.engine.ChatEngine;
import app.relay.chat.engine.FileOps;
import com.google.android.material.snackbar.Snackbar;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** The drawer: searchable chat history grouped by day, with pin, rename, share and swipe-to-delete (with undo). */
public final class HistoryFragment extends Fragment implements ChatStore.Observer {
    private RelayApp app;
    private ChatViewModel vm;
    private View root;
    private RecyclerView listView;
    private View empty;
    private TextView quota;
    private HistoryAdapter adapter;
    private String query = "";
    private final Set<Long> hidden = new HashSet<>();
    private final Runnable reloadRunnable = new Runnable() {
        @Override
        public void run() {
            reload();
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_history, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        vm = new ViewModelProvider(requireActivity()).get(ChatViewModel.class);
        app = vm.app();
        root = view;
        listView = view.findViewById(R.id.chat_list);
        empty = view.findViewById(R.id.history_empty);
        quota = view.findViewById(R.id.history_quota);
        final View header = view.findViewById(R.id.history_header);
        final View footer = view.findViewById(R.id.history_footer);
        final int headTop = header.getPaddingTop();
        final int footBottom = footer.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(view, new OnApplyWindowInsetsListener() {
            @NonNull
            @Override
            public WindowInsetsCompat onApplyWindowInsets(@NonNull View v, @NonNull WindowInsetsCompat insets) {
                Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
                header.setPadding(header.getPaddingLeft(), headTop + sys.top, header.getPaddingRight(), header.getPaddingBottom());
                footer.setPadding(footer.getPaddingLeft(), footer.getPaddingTop(), footer.getPaddingRight(), footBottom + sys.bottom);
                return insets;
            }
        });

        adapter = new HistoryAdapter();
        listView.setLayoutManager(new LinearLayoutManager(requireContext()));
        listView.setAdapter(adapter);
        listView.setItemAnimator(null);
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh, @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public int getSwipeDirs(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh) {
                return vh instanceof HistoryAdapter.ChatVH ? super.getSwipeDirs(rv, vh) : 0;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int direction) {
                Haptics.play(vh.itemView, Haptics.Kind.THRESHOLD);
                Chat c = adapter.chatAt(vh.getBindingAdapterPosition());
                if (c != null) deleteWithUndo(c);
                else adapter.notifyDataSetChanged();
            }
        }).attachToRecyclerView(listView);

        Motion.press(view.findViewById(R.id.btn_new_chat));
        view.findViewById(R.id.btn_new_chat).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Haptics.play(v, Haptics.Kind.SELECT);
                vm.startDraft();
                ((MainActivity) requireActivity()).closeDrawer();
            }
        });
        View settings = view.findViewById(R.id.btn_settings);
        settings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Haptics.play(v, Haptics.Kind.TAP);
                ((MainActivity) requireActivity()).openSettings();
            }
        });
        EditText search = view.findViewById(R.id.search);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable e) {
                query = e.toString();
                Async.cancel(reloadRunnable);
                Async.postDelayed(reloadRunnable, 180);
            }
        });
        vm.chat.observe(getViewLifecycleOwner(), new Observer<Chat>() {
            @Override
            public void onChanged(Chat c) {
                adapter.setSelected(c == null ? 0 : c.id);
            }
        });
        vm.usage.observe(getViewLifecycleOwner(), new Observer<Integer>() {
            @Override
            public void onChanged(Integer n) {
                quota.setText(n == null || n == 0 ? "" : n + " requests today");
            }
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        app.store.addObserver(this);
        reload();
    }

    @Override
    public void onStop() {
        app.store.removeObserver(this);
        Async.cancel(reloadRunnable);
        super.onStop();
    }

    @Override
    public void onChatsChanged() {
        Async.cancel(reloadRunnable);
        Async.postDelayed(reloadRunnable, 120);
    }

    @Override
    public void onMessagesChanged(long chatId) {
        // the list only shows titles and times: nothing to do per streamed token
    }

    private void reload() {
        final String q = query;
        Async.io(new Runnable() {
            @Override
            public void run() {
                List<Chat> chats = app.store.listChats(q);
                final List<Object> rows = group(chats);
                Async.main(new Runnable() {
                    @Override
                    public void run() {
                        if (!isAdded() || getView() == null) return;
                        adapter.set(rows, vm.chatId());
                        empty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
                        ((TextView) empty).setText(query.trim().isEmpty() ? "Your conversations will show up here." : "No chats match.");
                    }
                });
            }
        });
    }

    private List<Object> group(List<Chat> chats) {
        List<Object> rows = new ArrayList<>();
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        long today = cal.getTimeInMillis();
        long yesterday = today - 86_400_000L;
        long week = today - 6 * 86_400_000L;
        String[] titles = {"Pinned", "Today", "Yesterday", "Previous 7 days", "Earlier"};
        List<List<Chat>> buckets = new ArrayList<>();
        for (int i = 0; i < titles.length; i++) buckets.add(new ArrayList<Chat>());
        for (Chat c : chats) {
            if (hidden.contains(c.id)) continue;
            int b;
            if (c.pinned) b = 0;
            else if (c.updated >= today) b = 1;
            else if (c.updated >= yesterday) b = 2;
            else if (c.updated >= week) b = 3;
            else b = 4;
            buckets.get(b).add(c);
        }
        for (int i = 0; i < titles.length; i++) {
            if (buckets.get(i).isEmpty()) continue;
            rows.add(titles[i]);
            rows.addAll(buckets.get(i));
        }
        return rows;
    }

    private void deleteWithUndo(final Chat c) {
        hidden.add(c.id);
        if (vm.chatId() == c.id) vm.startDraft();
        reload();
        Snackbar sb = Snackbar.make(root, "Chat deleted", Snackbar.LENGTH_LONG);
        sb.setAction("Undo", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hidden.remove(c.id);
                reload();
            }
        });
        sb.addCallback(new Snackbar.Callback() {
            @Override
            public void onDismissed(Snackbar transientBottomBar, int event) {
                if (event != DISMISS_EVENT_ACTION && hidden.remove(c.id)) {
                    Async.io(new Runnable() {
                        @Override
                        public void run() {
                            app.store.deleteChat(c.id);
                            FileOps.deleteChatFiles(app, c.id);
                        }
                    });
                }
            }
        });
        sb.show();
    }

    private void showMenu(final Chat c, View anchor) {
        PopupMenu pm = new PopupMenu(requireContext(), anchor);
        Menu m = pm.getMenu();
        m.add(Menu.NONE, 1, 1, "Rename");
        m.add(Menu.NONE, 2, 2, c.pinned ? "Unpin" : "Pin to top");
        m.add(Menu.NONE, 3, 3, "Share as text");
        m.add(Menu.NONE, 4, 4, "Delete");
        pm.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            @Override
            public boolean onMenuItemClick(MenuItem item) {
                switch (item.getItemId()) {
                    case 1:
                        Dialogs.input(requireContext(), "Rename chat", "Chat name", c.title, false, "Save", new Dialogs.TextResult() {
                            @Override
                            public void onText(final String text) {
                                if (text.isEmpty()) return;
                                Async.io(new Runnable() {
                                    @Override
                                    public void run() {
                                        app.store.renameChat(c.id, text);
                                    }
                                });
                            }
                        });
                        return true;
                    case 2:
                        app.store.setPinned(c.id, !c.pinned);
                        return true;
                    case 3:
                        shareChat(c);
                        return true;
                    case 4:
                        deleteWithUndo(c);
                        return true;
                    default:
                        return false;
                }
            }
        });
        pm.show();
    }

    private void shareChat(final Chat c) {
        Async.io(new Runnable() {
            @Override
            public void run() {
                StringBuilder sb = new StringBuilder("# ").append(c.title.isEmpty() ? "Relay chat" : c.title).append("\n\n");
                for (Msg m : app.store.messages(c.id)) {
                    sb.append(m.isUser() ? "**You**\n\n" : "**" + (m.modelLabel.isEmpty() ? "Relay" : m.modelLabel) + "**\n\n");
                    String t = m.isUser() ? m.content : FileBlocks.textOnly(m.content);
                    sb.append(t).append("\n\n");
                }
                final String text = sb.toString();
                Async.main(new Runnable() {
                    @Override
                    public void run() {
                        if (isAdded()) FileOps.shareText(requireContext(), text, c.title);
                    }
                });
            }
        });
    }

    // ------------------------------------------------------------------ adapter

    private final class HistoryAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private List<Object> rows = new ArrayList<>();
        private long selected;
        private final DateFormat time = DateFormat.getTimeInstance(DateFormat.SHORT);
        private final DateFormat day = new java.text.SimpleDateFormat("MMM d", Locale.getDefault());

        void set(List<Object> list, long selectedId) {
            rows = list;
            selected = selectedId;
            notifyDataSetChanged();
        }

        void setSelected(long id) {
            if (id == selected) return;
            selected = id;
            notifyDataSetChanged();
        }

        Chat chatAt(int pos) {
            if (pos < 0 || pos >= rows.size()) return null;
            Object o = rows.get(pos);
            return o instanceof Chat ? (Chat) o : null;
        }

        @Override
        public int getItemViewType(int position) {
            return rows.get(position) instanceof Chat ? 1 : 0;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater inf = LayoutInflater.from(parent.getContext());
            if (viewType == 1) return new ChatVH(inf.inflate(R.layout.item_chat, parent, false));
            return new HeaderVH(inf.inflate(R.layout.item_chat_header, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int position) {
            Object o = rows.get(position);
            if (h instanceof ChatVH) ((ChatVH) h).bind((Chat) o);
            else ((TextView) h.itemView).setText((String) o);
        }

        @Override
        public int getItemCount() {
            return rows.size();
        }

        final class HeaderVH extends RecyclerView.ViewHolder {
            HeaderVH(View v) {
                super(v);
            }
        }

        final class ChatVH extends RecyclerView.ViewHolder {
            final TextView title, sub;
            final ImageView pin;

            ChatVH(View v) {
                super(v);
                title = v.findViewById(R.id.title);
                sub = v.findViewById(R.id.sub);
                pin = v.findViewById(R.id.pin);
            }

            void bind(final Chat c) {
                title.setText(c.title.isEmpty() ? "New chat" : c.title);
                String when;
                Calendar cal = Calendar.getInstance();
                cal.set(Calendar.HOUR_OF_DAY, 0);
                cal.set(Calendar.MINUTE, 0);
                cal.set(Calendar.SECOND, 0);
                cal.set(Calendar.MILLISECOND, 0);
                when = c.updated >= cal.getTimeInMillis() ? time.format(new Date(c.updated)) : day.format(new Date(c.updated));
                String who = c.isAuto() ? "Auto" : ChatEngine.prettify(c.manualModel);
                sub.setText(who + " \u00B7 " + when);
                pin.setVisibility(c.pinned ? View.VISIBLE : View.GONE);
                itemView.setBackgroundResource(c.id == selected ? R.drawable.bg_row_selected : R.drawable.bg_ripple_round);
                itemView.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Haptics.play(v, Haptics.Kind.SELECT);
                        vm.openChat(c.id);
                        ((MainActivity) requireActivity()).closeDrawer();
                    }
                });
                itemView.setOnLongClickListener(new View.OnLongClickListener() {
                    @Override
                    public boolean onLongClick(View v) {
                        Haptics.play(v, Haptics.Kind.LONG_PRESS);
                        showMenu(c, v);
                        return true;
                    }
                });
            }
        }
    }
}

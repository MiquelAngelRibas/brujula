package com.miquel.brujula;

import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import java.util.ArrayList;
import java.util.List;

public class AgendaWidgetService extends RemoteViewsService {

    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new AgendaRemoteViewsFactory(this.getApplicationContext());
    }

    private static class AgendaRemoteViewsFactory implements RemoteViewsFactory {
        private final Context context;
        private List<AgendaItem> items = new ArrayList<>();
        private boolean isDark = true;

        AgendaRemoteViewsFactory(Context context) {
            this.context = context;
        }

        @Override
        public void onCreate() {
            reload();
        }

        @Override
        public void onDataSetChanged() {
            reload();
        }

        private void reload() {
            isDark = BrujulaPrefs.isDarkActive(context);
            BrujulaRepository.Snapshot snap = BrujulaRepository.loadCached(context);
            items = snap.agenda != null ? snap.agenda : new ArrayList<>();
        }

        @Override
        public void onDestroy() {
            items.clear();
        }

        @Override
        public int getCount() {
            return items.size();
        }

        @Override
        public RemoteViews getViewAt(int position) {
            if (position < 0 || position >= items.size()) return null;
            AgendaItem item = items.get(position);

            int layoutRes = isDark ? R.layout.widget_agenda_item : R.layout.widget_agenda_item_light;
            RemoteViews rv = new RemoteViews(context.getPackageName(), layoutRes);
            rv.setTextViewText(R.id.tv_item_meta, item.meta);
            rv.setTextViewText(R.id.tv_item_title, item.title);

            int barRes;
            switch (item.category) {
                case AgendaItem.CAT_GARMIN:
                    barRes = R.drawable.bar_green;
                    break;
                case AgendaItem.CAT_ESTUDIO:
                    barRes = R.drawable.bar_purple;
                    break;
                case AgendaItem.CAT_HOGAR:
                    barRes = R.drawable.bar_amber;
                    break;
                case AgendaItem.CAT_CALENDAR:
                default:
                    barRes = R.drawable.bar_blue;
                    break;
            }
            rv.setImageViewResource(R.id.iv_bar, barRes);

            Intent fillIn = new Intent();
            fillIn.putExtra(BrujulaWidgetProvider.EXTRA_TARGET, item.target);
            rv.setOnClickFillInIntent(R.id.agenda_item_root, fillIn);

            return rv;
        }

        @Override
        public RemoteViews getLoadingView() {
            return null;
        }

        @Override
        public int getViewTypeCount() {
            return 2;
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public boolean hasStableIds() {
            return false;
        }
    }
}

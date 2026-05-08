package com.busyorder.collegeeventmanager;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.ImageView;

import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class EventAdapter extends RecyclerView.Adapter<EventAdapter.VH> {

    private Context ctx;
    private ArrayList<Event> list;        // shown list
    private ArrayList<Event> fullList;    // backup for search

    public EventAdapter(Context ctx, ArrayList<Event> list) {
        this.ctx = ctx;
        this.list = list;
        this.fullList = new ArrayList<>(list);
    }

    @Override
    public VH onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(ctx).inflate(R.layout.item_event, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(VH holder, int position) {
        Event e = list.get(position);

        holder.name.setText(e.getName());

        // Format date
        String dateStr = android.text.format.DateFormat.format(
                "dd MMM yyyy, HH:mm",
                new Date(e.getDateTimeMillis())
        ).toString();
        holder.datetime.setText(dateStr);

        holder.location.setText(e.getLocation());

        // 🖼️ IMAGE LOAD (UPDATED)
        if (e.getImageUrl() != null && !e.getImageUrl().isEmpty()) {
            Glide.with(ctx)
                    .load(e.getImageUrl())
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_report_image)
                    .into(holder.thumb);
        } else {
            holder.thumb.setImageResource(android.R.drawable.ic_menu_agenda);
        }

        // -------- Event Status --------
        String status;
        long now = System.currentTimeMillis();

        if (e.isFinished()) status = "Finished";
        else if (now > e.getDateTimeMillis()) status = "Passed";
        else status = "Upcoming";

        holder.status.setText(status);

        // -------- Click Event --------
        holder.itemView.setOnClickListener(v -> {
            Intent i = new Intent(ctx, EventDetailActivity.class);
            i.putExtra("eventId", e.getId());   // String id now
            ctx.startActivity(i);
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    // ------------------------------------------------------------------
    // 🔍 SEARCH / FILTER METHODS
    // ------------------------------------------------------------------

    /** Call this when loading events initially */
    public void setFullList(ArrayList<Event> newList) {
        fullList = new ArrayList<>(newList);
    }

    /** Filter by name or date */
    public void filter(String text) {
        ArrayList<Event> filtered = new ArrayList<>();

        if (text == null || text.trim().isEmpty()) {
            filtered.addAll(fullList);
        } else {
            text = text.toLowerCase();

            SimpleDateFormat sdf =
                    new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());

            for (Event e : fullList) {

                String name = e.getName().toLowerCase();
                String date = sdf.format(new Date(e.getDateTimeMillis())).toLowerCase();

                if (name.contains(text) || date.contains(text)) {
                    filtered.add(e);
                }
            }
        }

        updateList(filtered);
    }

    /** Update adapter list */
    public void updateList(ArrayList<Event> newList) {
        list = newList;
        notifyDataSetChanged();
    }

    // ------------------------------------------------------------------
    // ViewHolder
    // ------------------------------------------------------------------
    public static class VH extends RecyclerView.ViewHolder {
        TextView name, datetime, location, status;
        ImageView thumb;

        public VH(View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.ev_name);
            datetime = itemView.findViewById(R.id.ev_datetime);
            location = itemView.findViewById(R.id.ev_location);
            status = itemView.findViewById(R.id.ev_status);
            thumb = itemView.findViewById(R.id.ev_thumb);
        }
    }
}

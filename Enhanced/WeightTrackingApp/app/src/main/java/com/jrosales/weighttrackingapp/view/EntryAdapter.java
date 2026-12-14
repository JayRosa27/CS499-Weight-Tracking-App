package com.jrosales.weighttrackingapp.view;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.jrosales.weighttrackingapp.R;
import com.jrosales.weighttrackingapp.model.Entry;

import java.util.List;

/*
 * EntryAdapter
 * This connects the list of Entry objects to the RecyclerView.
 * It controls how each row looks and what happens when we click it.
 */
public class EntryAdapter extends RecyclerView.Adapter<EntryAdapter.EntryViewHolder> {

    /*
     * This interface lets HomeActivity know
     * when the user clicks a row or clicks delete.
     */
    public interface EntryActionListener {
        void onRowClick(Entry entry);   // Used for updating an entry
        void onDelete(Entry entry);     // Used for deleting an entry
    }

    private final List<Entry> entries;              // List of weight entries
    private final EntryActionListener listener;     // Listener for button actions

    // Constructor
    // We pass in the list of entries and the listener from HomeActivity
    public EntryAdapter(List<Entry> entries, EntryActionListener listener) {
        this.entries = entries;
        this.listener = listener;
    }

    // This creates one row layout (row_weight_entry.xml)
    @NonNull
    @Override
    public EntryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {


        View row = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.row_weight_entry, parent, false);

        return new EntryViewHolder(row);
    }

    // This fills each row with data from the Entry object
    @Override
    public void onBindViewHolder(@NonNull EntryViewHolder holder, int position) {

        // Get the entry for this position
        Entry entry = entries.get(position);

        // Set text values into the row
        holder.textDate.setText(entry.date);
        holder.textWeight.setText(String.valueOf(entry.weight));
        holder.textUnit.setText(entry.unit);

        // If the user taps the row, we allow editing (Update)
        holder.itemView.setOnClickListener(v -> listener.onRowClick(entry));

        // If the user taps delete button, we remove the entry (Delete)
        holder.buttonDelete.setOnClickListener(v -> listener.onDelete(entry));
    }

    // Returns how many rows we have
    @Override
    public int getItemCount() {
        return entries.size();
    }

    /*
     * ViewHolder class
     * This holds the views for one row.
     * It prevents unnecessary findViewById calls.
     */
    static class EntryViewHolder extends RecyclerView.ViewHolder {

        TextView textDate;
        TextView textWeight;
        TextView textUnit;
        MaterialButton buttonDelete;

        public EntryViewHolder(@NonNull View itemView) {
            super(itemView);

            // Link Java variables to XML IDs
            textDate = itemView.findViewById(R.id.textDate);
            textWeight = itemView.findViewById(R.id.textWeight);
            textUnit = itemView.findViewById(R.id.textUnit);
            buttonDelete = itemView.findViewById(R.id.buttonDelete);
        }
    }
}
package com.busyorder.collegeeventmanager;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class FeedbackAdapter extends RecyclerView.Adapter<FeedbackAdapter.FeedbackViewHolder> {

    private List<FeedbackModel> feedbackList;
    private OnDeleteClickListener listener;

    public interface OnDeleteClickListener {
        void onDeleteClick(String feedbackId, int position);
    }

    public FeedbackAdapter(List<FeedbackModel> feedbackList,
                           OnDeleteClickListener listener) {
        this.feedbackList = feedbackList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public FeedbackViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_feedback, parent, false);
        return new FeedbackViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FeedbackViewHolder holder, int position) {

        FeedbackModel model = feedbackList.get(position);

        holder.txtName.setText(
                model.getStudentName() != null ? model.getStudentName() : "Unknown"
        );

        holder.txtDeptYear.setText(
                (model.getDepartment() != null ? model.getDepartment() : "")
                        + " | "
                        + (model.getYear() != null ? model.getYear() : "")
        );

        holder.txtFeedback.setText(
                model.getFeedback() != null ? model.getFeedback() : ""
        );

        holder.btnDelete.setOnClickListener(v -> {

            if (listener == null || model.getId() == null) return;

            new AlertDialog.Builder(holder.itemView.getContext())
                    .setTitle("Delete Feedback")
                    .setMessage("Are you sure you want to delete this feedback?")
                    .setPositiveButton("Delete", (dialog, which) ->
                            listener.onDeleteClick(
                                    model.getId(),
                                    holder.getAdapterPosition()
                            )
                    )
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    @Override
    public int getItemCount() {
        return feedbackList != null ? feedbackList.size() : 0;
    }

    public static class FeedbackViewHolder extends RecyclerView.ViewHolder {

        TextView txtName, txtDeptYear, txtFeedback;
        ImageButton btnDelete;

        public FeedbackViewHolder(@NonNull View itemView) {
            super(itemView);

            txtName = itemView.findViewById(R.id.txt_student_name);
            txtDeptYear = itemView.findViewById(R.id.txt_department_year);
            txtFeedback = itemView.findViewById(R.id.txt_feedback);
            btnDelete = itemView.findViewById(R.id.btn_delete_feedback);
        }
    }
}

package com.busyorder.collegeeventmanager;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Spinner;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class StudentAdapter
        extends RecyclerView.Adapter<StudentAdapter.VH> {

    private final List<Student> students;

    public StudentAdapter(List<Student> students) {
        this.students = students;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_student, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {

        Student s = students.get(pos);

        h.name.setText(s.name);
        h.roll.setText(s.rollNo);

        // Setup department spinner
        ArrayAdapter<CharSequence> deptAdapter =
                ArrayAdapter.createFromResource(
                        h.itemView.getContext(),
                        R.array.department_list,
                        android.R.layout.simple_spinner_item);

        deptAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        h.department.setAdapter(deptAdapter);

        // Setup year spinner
        ArrayAdapter<CharSequence> yearAdapter =
                ArrayAdapter.createFromResource(
                        h.itemView.getContext(),
                        R.array.year_list,
                        android.R.layout.simple_spinner_item);

        yearAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);

        h.year.setAdapter(yearAdapter);

        // Restore previous selection
        if (s.department != null) {
            int index = deptAdapter.getPosition(s.department);
            if (index >= 0) h.department.setSelection(index);
        }

        if (s.year != null) {
            int index = yearAdapter.getPosition(s.year);
            if (index >= 0) h.year.setSelection(index);
        }

        h.name.addTextChangedListener(
                new SimpleTextWatcher(t -> s.name = t));

        h.roll.addTextChangedListener(
                new SimpleTextWatcher(t -> s.rollNo = t));

        h.department.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent,
                                               View view,
                                               int position,
                                               long id) {
                        s.department =
                                parent.getItemAtPosition(position).toString();
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {}
                });

        h.year.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent,
                                               View view,
                                               int position,
                                               long id) {
                        s.year =
                                parent.getItemAtPosition(position).toString();
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {}
                });

        h.remove.setOnClickListener(v -> {
            int currentPos = h.getAdapterPosition();
            if (currentPos != RecyclerView.NO_POSITION) {
                students.remove(currentPos);
                notifyItemRemoved(currentPos);
            }
        });
    }

    @Override
    public int getItemCount() {
        return students.size();
    }

    static class VH extends RecyclerView.ViewHolder {

        EditText name, roll;
        Spinner department, year;
        ImageButton remove;

        VH(View v) {
            super(v);
            name = v.findViewById(R.id.et_student_name);
            roll = v.findViewById(R.id.et_student_roll);
            department = v.findViewById(R.id.sp_student_department);
            year = v.findViewById(R.id.sp_student_year);
            remove = v.findViewById(R.id.btn_remove);
        }
    }
}
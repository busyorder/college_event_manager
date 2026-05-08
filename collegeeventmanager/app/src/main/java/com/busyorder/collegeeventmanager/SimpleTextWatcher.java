package com.busyorder.collegeeventmanager;

import android.text.Editable;
import android.text.TextWatcher;

import java.util.function.Consumer;

public class SimpleTextWatcher implements TextWatcher {

    private final Consumer<String> consumer;

    public SimpleTextWatcher(Consumer<String> c) {
        consumer = c;
    }

    @Override public void beforeTextChanged(CharSequence s,int a,int b,int c){}
    @Override public void afterTextChanged(Editable e){}

    @Override
    public void onTextChanged(CharSequence s,int a,int b,int c) {
        consumer.accept(s.toString());
    }
}

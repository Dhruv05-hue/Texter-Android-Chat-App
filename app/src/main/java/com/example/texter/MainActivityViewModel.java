package com.example.texter;

import androidx.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivityViewModel extends ViewModel {
    public List<Users> chatUserList = new ArrayList<>();
    public Map<String, Boolean> loadedImages = new HashMap<>();
}

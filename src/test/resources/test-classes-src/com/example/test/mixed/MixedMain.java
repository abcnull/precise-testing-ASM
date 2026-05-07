package com.example.test.mixed;

import java.util.ArrayList;
import java.util.List;

public class MixedMain {
    public void testMixed() {
        // JDK 类调用
        List<String> list = new ArrayList<>();
        list.add("test");

        // 项目类调用
        ProjectClass project = new ProjectClass();
        project.projectMethod();
    }
}

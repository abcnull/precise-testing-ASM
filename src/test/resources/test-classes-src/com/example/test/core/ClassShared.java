package com.example.test.core;

public class ClassShared {
    public void methodStart() {
        ClassB1 b1 = new ClassB1();
        b1.methodB1();
        ClassB2 b2 = new ClassB2();
        b2.methodB2();
    }
}

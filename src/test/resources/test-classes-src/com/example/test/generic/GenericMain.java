package com.example.test.generic;

import java.util.List;

public class GenericMain {
    public void testGenericDeclClass() {
        GenericClass<String> obj = new GenericClass<>();
        obj.genericMethod("test");
    }

    public void testGenericImplClass() {
        GenericChild obj = new GenericChild();
        obj.genericMethod("test");
    }

    public void testGenericParams() {
        GenericClass<String> obj = new GenericClass<>();
        obj.genericMethod("test");
    }

    public void testComplexGeneric() {
        ComplexGeneric<String, Integer> obj = new ComplexGeneric<>();
        obj.complexMethod("test", 123);
    }
}

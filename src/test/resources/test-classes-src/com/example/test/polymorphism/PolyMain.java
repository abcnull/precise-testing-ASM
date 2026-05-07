package com.example.test.polymorphism;

public class PolyMain {
    public void testClassInheritance() {
        PolyA a = new PolyB();
        a.func();
    }

    public void testInterfaceImplementation() {
        InterfaceA a = new ImplB();
        a.func();
    }

    public void testAbstractClassImplementation() {
        AbstractA a = new ConcreteB();
        a.func();
    }
}

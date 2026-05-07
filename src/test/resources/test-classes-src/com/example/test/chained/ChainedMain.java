package com.example.test.chained;

public class ChainedMain {
    public void testChained() {
        ChainBuilder builder = new ChainBuilder();
        builder.func1().func2();
    }

    public void testNested() {
        ChainBuilder builder = new ChainBuilder();
        int result = builder.func2WithReturn();
        builder.func1();
    }
}

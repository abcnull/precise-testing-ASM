package com.example.test.chained;

public class ChainBuilder {
    public ChainBuilder func1() {
        return this;
    }

    public void func2() {
        // 连续调用的目标方法
    }

    public int func2WithReturn() {
        return 0;
    }
}

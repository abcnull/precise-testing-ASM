package com.example.test.params;

public class ParamMain {
    public void testNoParams() {
        ParamTarget target = new ParamTarget();
        target.noParams();
    }

    public void testIntParam() {
        ParamTarget target = new ParamTarget();
        target.intParam(123);
    }

    public void testStringParam() {
        ParamTarget target = new ParamTarget();
        target.stringParam("test");
    }

    public void testMultipleParams() {
        ParamTarget target = new ParamTarget();
        target.multipleParams(123, "test", true);
    }

    public void testArrayParam() {
        ParamTarget target = new ParamTarget();
        target.arrayParam(new int[]{1, 2, 3});
    }

    public void testVarArgsParam() {
        ParamTarget target = new ParamTarget();
        target.varArgsParam("a", "b", "c");
    }
}

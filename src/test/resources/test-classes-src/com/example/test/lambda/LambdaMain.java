package com.example.test.lambda;

public class LambdaMain {
    public void testLambda() {
        Runnable runnable = () -> {
            LambdaTarget target = new LambdaTarget();
            target.targetMethod();
        };
        runnable.run();
    }
}

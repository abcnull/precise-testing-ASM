package org.example.model;

import java.util.List;

import lombok.Data;

/**
 * 方法签名类，作为方法的唯一标识符
 * 用于在 HashMap 中作为键来共享 DagNode
 */
@Data
public class MethodSignature {
    /** 方法所属类的全限定名 */
    private String ownerClass;
    /** 方法名 */
    private String methodName;
    /** 方法参数类型列表 */
    private List<String> paramTypes;

    /**
     * 静态工厂方法，创建方法签名实例
     * 
     * @param ownerClass  方法所属类的全限定名
     * @param methodName  方法名
     * @param paramTypes  方法参数类型列表
     * @return 方法签名实例
     */
    public static MethodSignature of(String ownerClass, String methodName, List<String> paramTypes) {
        MethodSignature signature = new MethodSignature();
        signature.setOwnerClass(ownerClass);
        signature.setMethodName(methodName);
        signature.setParamTypes(paramTypes);
        return signature;
    }
}
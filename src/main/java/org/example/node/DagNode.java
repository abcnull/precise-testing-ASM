package org.example.node;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;

/**
 * DAG 图中的节点，每个节点代表一个方法调用
 */
@Data
@EqualsAndHashCode(exclude = {"children", "parents"})
public class DagNode {

    /**
     * 方法的声明类或接口（多态场景下变量的声明类型）
     * eg: 多态场景下 A a = new B(); 这里的 A 即是 declClass
     */
    private String declClass;

    /**
     * 方法的真实实现类（运行时实际执行的类型）
     * eg: 多态场景下 A a = new B(); 这里的 B 即是 implClass
     * eg: 普通场景 B b = new B(); 这里的 B 即是 implClass
     */
    private String implClass;

    /** 方法名 */
    private String funcName;

    /**
     * 方法参数类型列表
     * eg: ["java.lang.String", "int"]
     */
    private List<String> funcParams;

    /**
     * 方法返回类型
     * eg: "java.lang.String", "int"
     */
    private String funcReturnType;

    /** 是否出现了循环调用，正常为 false，检测到循环时为 true */
    private boolean isloop;

    /** 子节点列表（当前节点调用的方法节点） */
    private List<DagNode> children = new ArrayList<>();

    /** 父节点列表（调用当前方法的节点） */
    private List<DagNode> parents = new ArrayList<>();

    /**
     * 添加子节点，同时建立双向关系
     *
     * @param child 子节点
     */
    public void addChildAndParent(DagNode child) {
        this.children.add(child);
        child.parents.add(this);
    }

    @Override
    public String toString() {
        String params = funcParams == null ? "" : String.join(", ", funcParams);
        return implClass + "#" + funcName + "(" + params + ")";
    }
}

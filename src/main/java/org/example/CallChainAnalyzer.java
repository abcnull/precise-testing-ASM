package org.example;

import org.example.builder.CallChainBuilder;
import org.example.graph.InheritanceGraph;
import org.example.node.DagNode;
import org.example.parser.BytecodeParser;
import org.objectweb.asm.tree.ClassNode;

import java.util.List;

/**
 * 入口类，用户直接使用的 API
 * 封装了字节码扫描、继承图谱构建、调用链分析的完整流程
 */
public class CallChainAnalyzer {

    /** 字节码文件目录路径 */
    private final String bytecodePath;

    /** 继承关系图谱 */
    private InheritanceGraph inheritanceGraph;

    /** 是否已初始化 */
    private boolean initialized;

    /**
     * 构造方法
     * @param bytecodePath 字节码文件目录路径（包含 .class 文件的目录）
     */
    public CallChainAnalyzer(String bytecodePath) {
        this.bytecodePath = bytecodePath;
        this.initialized = false;
    }

    /**
     * 初始化：扫描所有字节码文件并构建继承关系图谱
     * 首次调用 analyze() 时会自动执行，也可手动调用提前初始化
     */
    public void init() {
        if (initialized) {
            return;
        }

        BytecodeParser parser = new BytecodeParser();
        List<ClassNode> classNodes = parser.parseAllClasses(bytecodePath);

        inheritanceGraph = new InheritanceGraph();
        inheritanceGraph.build(classNodes);

        initialized = true;
    }

    /**
     * 分析指定方法的调用链，返回根 DagNode
     * @param className 方法所属类的全限定名
     * @param methodName 方法名
     * @param paramTypes 方法参数类型列表（全限定名）
     * @return 调用链的根 DagNode
     */
    public DagNode analyze(String className, String methodName, List<String> paramTypes) {
        if (!initialized) {
            init();
        }

        CallChainBuilder builder = new CallChainBuilder(inheritanceGraph);
        return builder.build(className, methodName, paramTypes);
    }
}

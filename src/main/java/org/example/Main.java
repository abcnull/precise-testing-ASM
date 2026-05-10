package org.example;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import org.example.node.DagNode;
import org.example.traverser.DagTraverser;

// demo
public class Main {
    public static void main(String[] args) throws IOException {
        // jar 包路径及解压目录
        String jarPath = "src/main/resources/demo/java-web-demo-1.0-SNAPSHOT.jar";
        String extractDir = "build/extracted-classes";

        // 从 jar 包创建分析器并初始化
        CallChainAnalyzer analyzer = new CallChainAnalyzer(jarPath, extractDir);

        // 分析 StudentListServlet#handle 的调用链
        String className = "com.example.student.servlet.StudentListServlet";
        String methodName = "handle";
        List<String> paramTypes = Arrays.asList(
                "javax.servlet.http.HttpServletRequest",
                "javax.servlet.http.HttpServletResponse"
        );

        DagNode rootNode = analyzer.analyze(className, methodName, paramTypes);

        // 打印调用链树形结构
        DagTraverser traverser = new DagTraverser();
        System.out.println("\n=== 调用链树形结构 ===\n");
        traverser.printTree(rootNode);
        System.out.println();
    }
}
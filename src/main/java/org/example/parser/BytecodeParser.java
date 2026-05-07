package org.example.parser;

import org.example.util.TypeUtils;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 字节码解析器，使用 ASM Tree API 解析 .class 文件
 * 维护类全限定名到 .class 文件路径的映射关系
 */
public class BytecodeParser {

    /** 类全限定名 -> .class 文件绝对路径的映射 */
    private Map<String, String> classNameToPath = new HashMap<>();

    /**
     * 解析单个 .class 文件，返回对应的 ClassNode
     *
     * @param classFilePath .class 文件的绝对路径
     * @return 解析后的 ClassNode
     * @throws IOException 读取文件失败时抛出
     */
    public ClassNode parseClass(String classFilePath) throws IOException {
        ClassReader cr = new ClassReader(new FileInputStream(classFilePath));
        ClassNode cn = new ClassNode();
        cr.accept(cn, ClassReader.SKIP_DEBUG);
        return cn;
    }

    /**
     * 递归扫描目录下所有 .class 文件并解析，同时构建 classNameToPath 映射
     * 单个文件解析失败时打印警告并跳过，不影响其他文件的解析
     *
     * @param directory 要扫描的根目录路径
     * @return 所有成功解析的 ClassNode 列表
     */
    public List<ClassNode> parseAllClasses(String directory) {
        List<ClassNode> classNodes = new ArrayList<>();
        File dir = new File(directory);
        if (!dir.exists() || !dir.isDirectory()) {
            return classNodes;
        }
        collectClassFiles(dir, classNodes);
        return classNodes;
    }

    /**
     * 递归收集并解析目录下的 .class 文件
     *
     * @param file       当前遍历的文件或目录
     * @param classNodes 用于收集解析结果的列表
     */
    private void collectClassFiles(File file, List<ClassNode> classNodes) {
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    collectClassFiles(child, classNodes);
                }
            }
        } else if (file.getName().endsWith(".class")) {
            try {
                ClassNode cn = parseClass(file.getAbsolutePath());
                String fqn = TypeUtils.internalNameToFqn(cn.name);
                classNameToPath.put(fqn, file.getAbsolutePath());
                classNodes.add(cn);
            } catch (IOException e) {
                System.err.println("警告: 解析文件失败，已跳过 -> " + file.getAbsolutePath() + "，原因: " + e.getMessage());
            }
        }
    }

    /**
     * 获取类全限定名到 .class 文件路径的映射
     *
     * @return 类名到路径的映射
     */
    public Map<String, String> getClassNameToPath() {
        return classNameToPath;
    }
}

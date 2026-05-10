package org.example;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Enumeration;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

import org.example.builder.CallChainBuilder;
import org.example.graph.InheritanceGraph;
import org.example.node.DagNode;
import org.example.parser.BytecodeParser;
import org.objectweb.asm.tree.ClassNode;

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
     * 构造方法（直接传入字节码目录路径）
     * 
     * @param bytecodePath 字节码文件目录路径（包含 .class 文件的目录）
     */
    public CallChainAnalyzer(String bytecodePath) {
        this.bytecodePath = bytecodePath;
        this.initialized = false;
    }

    /**
     * 构造方法（传入 jar 包路径，自动解压到指定目录）
     * 
     * @param jarPath    jar 包文件路径
     * @param extractDir 预期解压的目标目录路径
     * @throws IOException 解压失败时抛出
     */
    public CallChainAnalyzer(String jarPath, String extractDir) throws IOException {
        // 解压 jar 包到目标目录
        extractJar(jarPath, extractDir);
        this.bytecodePath = extractDir;
        this.initialized = false;
    }

    /**
     * 解压 jar 包到指定目录
     * 如果目标目录已存在且非空，则跳过解压直接使用
     * 
     * @param jarPath jar 包路径
     * @param destDir 目标目录
     * @throws IOException IO 异常
     */
    private void extractJar(String jarPath, String destDir) throws IOException {
        File destFile = new File(destDir);
        // 如果目录已存在且非空，说明已解压过，直接复用
        if (destFile.exists() && destFile.isDirectory() && destFile.list() != null && destFile.list().length > 0) {
            return;
        }
        if (!destFile.exists()) {
            destFile.mkdirs();
        }

        try (JarFile jarFile = new JarFile(jarPath)) {
            Enumeration<JarEntry> entries = jarFile.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                File entryFile = new File(destDir, entry.getName());

                // 防止 Zip Slip 漏洞：确保解压路径在目标目录内
                if (!entryFile.getCanonicalPath().startsWith(destFile.getCanonicalPath() + File.separator)) {
                    throw new IOException("Zip Slip 检测: " + entry.getName());
                }

                if (entry.isDirectory()) {
                    entryFile.mkdirs();
                } else {
                    // 确保父目录存在
                    entryFile.getParentFile().mkdirs();
                    try (InputStream is = jarFile.getInputStream(entry);
                            FileOutputStream fos = new FileOutputStream(entryFile)) {
                        byte[] buffer = new byte[4096];
                        int len;
                        while ((len = is.read(buffer)) != -1) {
                            fos.write(buffer, 0, len);
                        }
                    }
                }
            }
        }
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
     * 
     * @param className  方法所属类的全限定名
     * @param methodName 方法名
     * @param paramTypes 方法参数类型列表（全限定名）
     * @return 调用链的根 DagNode
     */
    public DagNode analyze(String className, String methodName, List<String> paramTypes) {
        if (!initialized) {
            init();
        }
        // read
        CallChainBuilder builder = new CallChainBuilder(inheritanceGraph);
        return builder.build(className, methodName, paramTypes);
    }
}

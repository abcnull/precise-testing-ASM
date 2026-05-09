package org.example.builder;

import org.example.graph.InheritanceGraph;
import org.example.model.MethodSignature;
import org.example.node.DagNode;
import org.example.util.TypeUtils;
import org.objectweb.asm.Handle;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 调用链构建器，从入口方法开始递归分析方法调用链，构建 DAG 结构
 * 核心能力：JDK 类过滤、循环调用检测、DagNode 共享、Lambda 处理
 */
public class CallChainBuilder {

    private final InheritanceGraph inheritanceGraph;

    /** 已创建的 DagNode 缓存，用于节点共享（同一方法只创建一个 DagNode） */
    private final Map<MethodSignature, DagNode> nodeCache = new HashMap<>();

    /** 当前递归路径上的方法签名集合，用于检测循环调用 */
    private final Set<MethodSignature> currentPath = new HashSet<>();

    public CallChainBuilder(InheritanceGraph inheritanceGraph) {
        this.inheritanceGraph = inheritanceGraph;
    }

    /**
     * 构建从指定方法开始的调用链 DAG
     * @param declClass 入口方法所属类的全限定名
     * @param methodName 入口方法名
     * @param paramTypes 入口方法参数类型列表
     * @return 根 DagNode
     */
    public DagNode build(String declClass, String methodName, List<String> paramTypes) {
        return buildChain(declClass, methodName, paramTypes);
    }

    /**
     * 递归构建调用链
     * @param ownerClass 当前方法的声明类全限定名
     * @param methodName 方法名
     * @param paramTypes 方法参数类型列表
     * @return 当前方法对应的 DagNode
     */
    private DagNode buildChain(String ownerClass, String methodName, List<String> paramTypes) {
        // 推断 implClass
        String implClass = resolveImplClass(ownerClass, methodName, paramTypes);

        // 先用 implClass 作为 key 来查找缓存和检测循环
        MethodSignature signature = MethodSignature.of(implClass, methodName, paramTypes);

        // 检查缓存（节点共享：同一方法复用同一 DagNode）
        if (nodeCache.containsKey(signature)) {
            DagNode cached = nodeCache.get(signature);
            // 如果当前路径上出现了这个已缓存的节点，说明是循环调用
            if (currentPath.contains(signature)) {
                DagNode loopNode = createNode(ownerClass, implClass, methodName, paramTypes);
                loopNode.setIsloop(true);
                return loopNode;
            }
            return cached;
        }

        // 检查循环调用（当前路径上已经出现过该方法）
        if (currentPath.contains(signature)) {
            DagNode loopNode = createNode(ownerClass, implClass, methodName, paramTypes);
            loopNode.setIsloop(true);
            return loopNode;
        }

        // 创建新 DagNode
        DagNode dagNode = createNode(ownerClass, implClass, methodName, paramTypes);
        nodeCache.put(signature, dagNode);
        currentPath.add(signature);

        // 查找 implClass 中的方法体
        MethodNode methodNode = findMethodNode(implClass, methodName, paramTypes);
        if (methodNode == null) {
            // 方法体未找到（抽象方法或 native 方法），作为叶子节点
            currentPath.remove(signature);
            return dagNode;
        }

        // 遍历方法体的指令，提取方法调用
        for (AbstractInsnNode insn = methodNode.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode) {
                MethodInsnNode methodInsn = (MethodInsnNode) insn;
                String calleeOwner = TypeUtils.internalNameToFqn(methodInsn.owner);

                // 跳过 JDK 自带类
                if (isJdkClass(calleeOwner)) {
                    continue;
                }

                // 跳过静态代码块 <clinit>
                if ("<clinit>".equals(methodInsn.name)) {
                    continue;
                }

                String calleeName = methodInsn.name;
                List<String> calleeParams = TypeUtils.descriptorToParamTypes(methodInsn.desc);

                // 递归构建子链
                DagNode childNode = buildChain(calleeOwner, calleeName, calleeParams);
                dagNode.addChild(childNode);

            } else if (insn instanceof InvokeDynamicInsnNode) {
                // 处理 Lambda 表达式
                InvokeDynamicInsnNode indy = (InvokeDynamicInsnNode) insn;
                handleInvokeDynamic(indy, dagNode);
            }
        }

        currentPath.remove(signature);
        return dagNode;
    }

    /**
     * 处理 invokedynamic 指令（Lambda 表达式）
     * @param indy invokedynamic 指令节点
     * @param parentDagNode 父 DagNode
     */
    private void handleInvokeDynamic(InvokeDynamicInsnNode indy, DagNode parentDagNode) {
        if (!"java/lang/invoke/LambdaMetafactory".equals(indy.bsm.getOwner())) {
            return;
        }
        // bsmArgs[1] 是 MethodHandle，指向 Lambda 实现方法
        if (indy.bsmArgs.length < 2) {
            return;
        }
        Object arg = indy.bsmArgs[1];
        if (!(arg instanceof Handle)) {
            return;
        }
        Handle handle = (Handle) arg;
        String lambdaOwner = TypeUtils.internalNameToFqn(handle.getOwner());

        // 跳过 JDK 类的 Lambda
        if (isJdkClass(lambdaOwner)) {
            return;
        }

        String lambdaName = handle.getName();
        List<String> lambdaParams = TypeUtils.descriptorToParamTypes(handle.getDesc());

        DagNode childNode = buildChain(lambdaOwner, lambdaName, lambdaParams);
        parentDagNode.addChild(childNode);
    }

    /**
     * 在指定类中查找匹配的方法节点
     * @param className 类全限定名
     * @param methodName 方法名
     * @param paramTypes 参数类型列表
     * @return MethodNode，如果未找到返回 null
     */
    private MethodNode findMethodNode(String className, String methodName, List<String> paramTypes) {
        ClassNode cn = inheritanceGraph.getClassNode(className);
        if (cn == null) {
            return null;
        }
        for (MethodNode mn : cn.methods) {
            if (mn.name.equals(methodName)) {
                List<String> mnParams = TypeUtils.descriptorToParamTypes(mn.desc);
                if (mnParams.equals(paramTypes)) {
                    return mn;
                }
            }
        }
        return null;
    }

    /**
     * 推断方法的真实实现类
     * 对 invokeinterface/invokevirtual 尝试从子类中查找实现
     * 对 invokespecial 直接返回 declClass
     * @param declClass 声明类
     * @param methodName 方法名
     * @param paramTypes 参数类型
     * @return 实现类全限定名
     */
    private String resolveImplClass(String declClass, String methodName, List<String> paramTypes) {
        if ("<init>".equals(methodName) || "<clinit>".equals(methodName)) {
            return declClass;
        }

        ClassNode cn = inheritanceGraph.getClassNode(declClass);
        if (cn == null) {
            return declClass;
        }

        // 如果是接口或者有子类，尝试推断
        if ((cn.access & org.objectweb.asm.Opcodes.ACC_INTERFACE) != 0
                || !getSubClasses(declClass).isEmpty()) {
            return inheritanceGraph.resolveImplClass(declClass, methodName, paramTypes);
        }
        return declClass;
    }

    private List<String> getSubClasses(String className) {
        return inheritanceGraph.getSubClasses(className);
    }

    /**
     * 判断是否为 JDK 自带类
     * 通过包名前缀白名单匹配
     * @param fqn 类的全限定名
     * @return true 如果是 JDK 类
     */
    private boolean isJdkClass(String fqn) {
        return fqn.startsWith("java.")
                || fqn.startsWith("javax.")
                || fqn.startsWith("jdk.")
                || fqn.startsWith("sun.")
                || fqn.startsWith("com.sun.")
                || fqn.startsWith("org.w3c.")
                || fqn.startsWith("org.xml.")
                || fqn.startsWith("org.ietf.")
                || fqn.startsWith("org.omg.");
    }

    /**
     * 创建 DagNode 实例并设置基本字段
     * @param declClass 声明类
     * @param implClass 实现类
     * @param methodName 方法名
     * @param paramTypes 参数类型列表
     * @return 新创建的 DagNode
     */
    private DagNode createNode(String declClass, String implClass, String methodName, List<String> paramTypes) {
        DagNode node = new DagNode();
        node.setDeclClass(declClass);
        node.setImplClass(implClass);
        node.setFuncName(methodName);
        node.setFuncParams(new ArrayList<>(paramTypes));
        node.setIsloop(false);
        return node;
    }
}

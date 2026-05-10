package org.example.traverser;

import org.example.node.DagNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * DAG 图遍历器，提供向上查找根节点和向下打印树形结构的能力
 */
public class DagTraverser {

    /**
     * 传入 DagNode 列表，向上查找每个节点的根节点
     * @param nodes 用户指定的 DagNode 列表
     * @return Map: key = 传入的 DagNode, value = 该节点对应的根节点列表
     */
    public Map<DagNode, List<DagNode>> findRoots(List<DagNode> nodes) {
        Map<DagNode, List<DagNode>> result = new HashMap<>();
        for (DagNode node : nodes) {
            Set<DagNode> visited = new HashSet<>();
            List<DagNode> roots = new ArrayList<>();
            dfsFindRoots(node, visited, roots);
            result.put(node, roots);
        }
        return result;
    }

    /**
     * 从指定 DagNode 开始，向下遍历并打印树形结构
     * @param node 根节点
     */
    public void printTree(DagNode node) {
        System.out.println(formatNode(node));
        printChildren(node, "");
    }

    /**
     * DFS 向上查找根节点（无父节点的节点）
     * @param current 当前遍历节点
     * @param visited 已访问集合，避免重复遍历共享节点
     * @param roots   收集到的根节点列表
     */
    private void dfsFindRoots(DagNode current, Set<DagNode> visited, List<DagNode> roots) {
        if (!visited.add(current)) {
            return;
        }
        if (current.getParents().isEmpty()) {
            roots.add(current);
            return;
        }
        for (DagNode parent : current.getParents()) {
            dfsFindRoots(parent, visited, roots);
        }
    }

    /**
     * 递归打印子节点的树形结构
     * @param node   当前节点
     * @param prefix 当前行的缩进前缀
     */
    private void printChildren(DagNode node, String prefix) {
        List<DagNode> children = node.getChildren();
        if (children == null || children.isEmpty()) {
            return;
        }
        for (int i = 0; i < children.size(); i++) {
            DagNode child = children.get(i);
            boolean isLast = (i == children.size() - 1);
            String connector = isLast ? "└── " : "├── ";
            System.out.println(prefix + connector + formatNode(child));
            if (child.isIsloop()) {
                System.out.println(prefix + (isLast ? "    " : "│   ") + "└── " + "[出现循环]");
            } else {
                printChildren(child, prefix + (isLast ? "    " : "│   "));
            }
        }
    }

    /**
     * 先序遍历（根-子节点顺序），往孩子节点寻找，收集所有节点
     * @param node 根节点
     * @return 遍历结果列表
     */
    public List<DagNode> preorderTraversal(DagNode node) {
        List<DagNode> result = new ArrayList<>();
        preorder(node, result, new HashSet<>());
        return result;
    }

    /**
     * 后序遍历（子节点-根顺序），往孩子节点寻找，收集所有节点
     * @param node 根节点
     * @return 遍历结果列表
     */
    public List<DagNode> postorderTraversal(DagNode node) {
        List<DagNode> result = new ArrayList<>();
        postorder(node, result, new HashSet<>());
        return result;
    }

    private void preorder(DagNode node, List<DagNode> result, Set<DagNode> visited) {
        if (node == null || !visited.add(node)) {
            return;
        }
        result.add(node);
        for (DagNode child : node.getChildren()) {
            preorder(child, result, visited);
        }
    }

    private void postorder(DagNode node, List<DagNode> result, Set<DagNode> visited) {
        if (node == null || !visited.add(node)) {
            return;
        }
        for (DagNode child : node.getChildren()) {
            postorder(child, result, visited);
        }
        result.add(node);
    }

    /**
     * 格式化节点显示：declClass#funcName(简单参数类型)
     * 类名和参数使用简单类名（去掉包名和泛型），构造方法 <init> 显示为类名
     * @param node DagNode 节点
     * @return 格式化后的字符串
     */
    private String formatNode(DagNode node) {
        String simpleClass = toSimpleName(node.getDeclClass());
        String funcName = resolveFuncName(node.getFuncName(), simpleClass);
        String params = node.getFuncParams() == null ? ""
                : node.getFuncParams().stream()
                        .map(this::toSimpleName)
                        .collect(Collectors.joining(", "));
        return simpleClass + "#" + funcName + "(" + params + ")";
    }

    /**
     * 全限定名转简单类名：去掉包名和泛型
     * 例：com.example.model.Student → Student，java.util.List&lt;String&gt; → List，int → int
     */
    private String toSimpleName(String fqn) {
        if (fqn == null) {
            return "";
        }
        // 去掉泛型部分
        int genericIdx = fqn.indexOf('<');
        String raw = genericIdx > 0 ? fqn.substring(0, genericIdx) : fqn;
        // 取最后一个 . 之后的部分
        int lastDot = raw.lastIndexOf('.');
        return lastDot >= 0 ? raw.substring(lastDot + 1) : raw;
    }

    /**
     * 处理特殊方法名：<init> 转为类简单名，其余原样返回
     */
    private String resolveFuncName(String funcName, String simpleClassName) {
        if ("<init>".equals(funcName)) {
            return simpleClassName;
        }
        return funcName;
    }
}

package org.example.graph;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.example.util.TypeUtils;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * 继承关系图谱，记录所有类的继承和实现关系
 * 用于在多态场景下推断方法的真实实现类（implClass）
 */
public class InheritanceGraph {

    /** 子类全限定名 -> 直接父类全限定名 */
    private final Map<String, String> superClassMap = new HashMap<>();

    /** 接口/父类全限定名 -> 所有已知子类/实现类的全限定名列表 */
    private final Map<String, List<String>> subClassMap = new HashMap<>();

    /** 已加载的所有全限定类名集合 */
    private final Set<String> allClassNames = new HashSet<>();

    /** 类全限定名 -> ClassNode 的映射，用于查找方法体 */
    private final Map<String, ClassNode> classNodeMap = new HashMap<>();

    /**
     * 构建继承关系图谱
     * 
     * @param classNodes 所有解析出的 ClassNode 列表
     */
    public void build(List<ClassNode> classNodes) {
        for (ClassNode cn : classNodes) {
            String className = TypeUtils.internalNameToFqn(cn.name);
            allClassNames.add(className);
            classNodeMap.put(className, cn);

            // 记录父类关系
            if (cn.superName != null) {
                String superName = TypeUtils.internalNameToFqn(cn.superName);
                superClassMap.put(className, superName);
                subClassMap.computeIfAbsent(superName, k -> new ArrayList<>()).add(className);
            }

            // 记录接口实现关系
            if (cn.interfaces != null) {
                for (String iface : cn.interfaces) {
                    String ifaceName = TypeUtils.internalNameToFqn(iface);
                    subClassMap.computeIfAbsent(ifaceName, k -> new ArrayList<>()).add(className);
                }
            }
        }
    }

    /**
     * 查询类的直接父类
     * 
     * @param className 全限定类名
     * @return 父类全限定名，如果没有则返回 null
     */
    public String getSuperClass(String className) {
        return superClassMap.get(className);
    }

    /**
     * 查询接口/父类的所有已知子类/实现类
     * 
     * @param className 接口或父类的全限定名
     * @return 子类/实现类列表
     */
    public List<String> getSubClasses(String className) {
        return subClassMap.getOrDefault(className, new ArrayList<>());
    }

    /**
     * 判断某个类是否是另一个类的子类或实现
     * 
     * @param child  子类名
     * @param parent 父类/接口名
     * @return true 如果 child 继承/实现了 parent
     */
    public boolean isSubclassOf(String child, String parent) {
        if (child.equals(parent)) {
            return true;
        }
        Set<String> visited = new HashSet<>();
        String current = child;
        while (current != null) {
            if (!visited.add(current)) {
                break;
            }
            if (current.equals(parent)) {
                return true;
            }
            // 检查直接实现的接口
            ClassNode cn = classNodeMap.get(current);
            if (cn != null && cn.interfaces != null) {
                for (String iface : cn.interfaces) {
                    String ifaceName = TypeUtils.internalNameToFqn(iface);
                    if (ifaceName.equals(parent) || isSubclassOf(ifaceName, parent)) {
                        return true;
                    }
                }
            }
            current = superClassMap.get(current);
        }
        return false;
    }

    /**
     * 在多态场景下推断方法的真实实现类（implClass）
     * 策略：遍历 owner 的所有子类/实现类，找到唯一拥有同名同参数方法的子类
     *
     * @param declClass  声明类/接口的全限定名
     * @param methodName 方法名
     * @param paramTypes 方法参数类型列表
     * @return 推断出的实现类全限定名，如果无法推断则返回 declClass
     */
    public String resolveImplClass(String declClass, String methodName, List<String> paramTypes) {
        List<String> subClasses = getSubClasses(declClass);
        String found = null;

        for (String subClass : subClasses) {
            if (hasMethod(subClass, methodName, paramTypes)) {
                if (found != null) {
                    // 找到多个子类都有该方法，无法确定，保守返回 declClass
                    return declClass;
                }
                found = subClass;
            }
        }

        if (found != null) {
            return found;
        }
        return declClass;
    }

    /**
     * 判断指定类中是否存在指定签名的方法
     * 
     * @param className  类全限定名
     * @param methodName 方法名
     * @param paramTypes 参数类型列表
     * @return true 如果该类中存在此方法
     */
    public boolean hasMethod(String className, String methodName, List<String> paramTypes) {
        ClassNode cn = classNodeMap.get(className);
        if (cn == null) {
            return false;
        }
        for (MethodNode mn : cn.methods) {
            if (mn.name.equals(methodName)) {
                List<String> mnParams = TypeUtils.descriptorToParamTypes(mn.desc);
                if (mnParams.equals(paramTypes)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 根据类全限定名获取 ClassNode
     * 
     * @param className 类全限定名
     * @return ClassNode，如果未找到则返回 null
     */
    public ClassNode getClassNode(String className) {
        return classNodeMap.get(className);
    }

    /**
     * 判断是否为已知类
     * 
     * @param className 类全限定名
     * @return true 如果该类在图谱中
     */
    public boolean containsClass(String className) {
        return allClassNames.contains(className);
    }
}

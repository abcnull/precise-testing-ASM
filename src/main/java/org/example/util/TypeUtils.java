package org.example.util;

import java.util.ArrayList;
import java.util.List;

/**
 * 类型描述符工具类，用于解析 JVM 字节码中的类型描述符。
 * <p>
 * 主要功能包括：
 * <ul>
 *   <li>将 JVM 内部名称转换为 Java 完全限定类名</li>
 *   <li>解析方法描述符中的参数类型列表</li>
 *   <li>提取方法描述符中的返回类型</li>
 *   <li>将基本类型字符转换为对应的 Java 类型名称</li>
 * </ul>
 * </p>
 */
public class TypeUtils {

    private TypeUtils() {
    }

    /**
     * 将 JVM 内部名称转换为 Java 完全限定类名。
     * <p>
     * JVM 内部名称使用 '/' 作为包分隔符，而 Java 使用 '.'。
     * 例如："java/lang/String" -> "java.lang.String"
     * </p>
     *
     * @param internalName JVM 内部名称（使用 '/' 分隔）
     * @return Java 完全限定类名（使用 '.' 分隔）
     */
    public static String internalNameToFqn(String internalName) {
        return internalName.replace('/', '.');
    }

    /**
     * 将方法描述符中的参数类型解析为完全限定类型名称列表。
     * <p>
     * 方法描述符格式示例：
     * <ul>
     *   <li>"(I)V" -> ["int"]</li>
     *   <li>"(Ljava/lang/String;I)V" -> ["java.lang.String", "int"]</li>
     *   <li>"([I[Ljava/lang/String;)V" -> ["int[]", "java.lang.String[]"]</li>
     * </ul>
     * </p>
     *
     * @param descriptor 方法描述符（包含括号的完整描述符）
     * @return 参数类型列表，每个元素为完全限定类型名称
     */
    public static List<String> descriptorToParamTypes(String descriptor) {
        List<String> paramTypes = new ArrayList<>();
        // 定位括号内的参数区域：'(' 后一位到 ')' 前一位
        int start = descriptor.indexOf('(') + 1;
        int end = descriptor.indexOf(')');

        int i = start;
        // 逐个解析参数类型，直到遇到 ')'
        while (i < end) {
            // 统计数组维度，如 '[[I' 表示 int[][]
            int arrayDimensions = 0;
            while (descriptor.charAt(i) == '[') {
                arrayDimensions++;
                i++;
            }

            // 'L' 开头表示对象类型，以 ';' 结尾；否则为基本类型
            String type;
            char c = descriptor.charAt(i);
            if (c == 'L') {
                int semicolonIndex = descriptor.indexOf(';', i);
                type = descriptor.substring(i + 1, semicolonIndex).replace('/', '.');
                i = semicolonIndex + 1;
            } else {
                type = primitiveTypeToFqn(c);
                i++;
            }

            // 拼接数组维度后缀
            StringBuilder result = new StringBuilder(type);
            for (int d = 0; d < arrayDimensions; d++) {
                result.append("[]");
            }
            paramTypes.add(result.toString());
        }

        return paramTypes;
    }
    
    /**
     * 从方法描述符中提取返回类型并转换为完全限定类型名称。
     * <p>
     * 例如：
     * <ul>
     *   <li>"(I)V" -> "void"</li>
     *   <li>"(Ljava/lang/String;)I" -> "int"</li>
     *   <li>"()Ljava/util/List;" -> "java.util.List"</li>
     * </ul>
     * </p>
     *
     * @param descriptor 方法描述符（包含括号的完整描述符）
     * @return 返回类型的完全限定名称
     */
    public static String descriptorToReturnType(String descriptor) {
        // 截取 ')' 之后的部分作为返回类型描述符
        int returnStart = descriptor.indexOf(')') + 1;
        String returnDescriptor = descriptor.substring(returnStart);
        return descriptorToFqn(returnDescriptor);
    }

    /**
     * 将单个类型描述符转换为 Java 完全限定类型名称。
     * <p>
     * 支持的类型描述符格式：
     * <ul>
     *   <li>基本类型：I->int, J->long, Z->boolean, B->byte, S->short, C->char, F->float, D->double, V->void</li>
     *   <li>对象类型：Ljava/lang/String; -> java.lang.String</li>
     *   <li>数组类型：[I -> int[], [[Ljava/lang/String; -> java.lang.String[][]</li>
     * </ul>
     * </p>
     *
     * @param typeDescriptor 类型描述符
     * @return Java 完全限定类型名称
     * @throws IllegalArgumentException 如果类型描述符无效
     */
    public static String descriptorToFqn(String typeDescriptor) {
        // 先统计前导的数组维度标记 '['
        int arrayDimensions = 0;
        int i = 0;
        while (i < typeDescriptor.length() && typeDescriptor.charAt(i) == '[') {
            arrayDimensions++;
            i++;
        }

        // 解析基础类型：'L' 开头为对象类型，截取到末尾 ';'；否则为基本类型字符
        String type;
        if (i < typeDescriptor.length()) {
            char c = typeDescriptor.charAt(i);
            if (c == 'L') {
                // 去掉首尾的 'L' 和 ';'，将 '/' 替换为 '.'
                type = typeDescriptor.substring(i + 1, typeDescriptor.length() - 1).replace('/', '.');
            } else {
                type = primitiveTypeToFqn(c);
            }
        } else {
            throw new IllegalArgumentException("Invalid type descriptor: " + typeDescriptor);
        }

        // 拼接数组维度后缀
        StringBuilder result = new StringBuilder(type);
        for (int d = 0; d < arrayDimensions; d++) {
            result.append("[]");
        }
        return result.toString();
    }
    
    /**
     * 将 JVM 基本类型字符转换为对应的 Java 类型名称。
     * <p>
     * 类型映射关系：
     * <ul>
     *   <li>I -> int</li>
     *   <li>J -> long</li>
     *   <li>Z -> boolean</li>
     *   <li>B -> byte</li>
     *   <li>S -> short</li>
     *   <li>C -> char</li>
     *   <li>F -> float</li>
     *   <li>D -> double</li>
     *   <li>V -> void</li>
     * </ul>
     * </p>
     *
     * @param c 基本类型字符
     * @return 对应的 Java 类型名称
     * @throws IllegalArgumentException 如果字符不是有效的基本类型标识符
     */
    private static String primitiveTypeToFqn(char c) {
        // JVM 类型描述符到 Java 类型名的标准映射
        switch (c) {
            case 'I': return "int";
            case 'J': return "long";
            case 'Z': return "boolean";
            case 'B': return "byte";
            case 'S': return "short";
            case 'C': return "char";
            case 'F': return "float";
            case 'D': return "double";
            case 'V': return "void";
            default: throw new IllegalArgumentException("Unknown primitive type: " + c);
        }
    }
}
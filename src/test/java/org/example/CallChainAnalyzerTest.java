package org.example;

import org.example.node.DagNode;
import org.example.traverser.DagTraverser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CallChainAnalyzer 测试")
class CallChainAnalyzerTest {

    private static final String TEST_CLASSES_PATH = "src/test/resources/test-classes";
    private static CallChainAnalyzer analyzer;

    @BeforeAll
    static void setUp() {
        analyzer = new CallChainAnalyzer(TEST_CLASSES_PATH);
        analyzer.init();
    }

    @Nested
    @DisplayName("核心基本测试场景")
    class CoreBasicTests {

        @Test
        @DisplayName("case1: 入口类能正确返回 DagNode")
        void testCase1_AnalyzeReturnsDagNode() {
            DagNode root = analyzer.analyze(
                    "com.example.test.core.ClassA",
                    "methodA",
                    Arrays.asList()
            );
            assertNotNull(root);
            assertEquals("com.example.test.core.ClassA", root.getImplClass());
            assertEquals("methodA", root.getFuncName());
        }

        @Test
        @DisplayName("case2: DagNode 可以正常遍历")
        void testCase2_DagNodeTraversal() {
            DagNode root = analyzer.analyze(
                    "com.example.test.core.ClassA",
                    "methodA",
                    Arrays.asList()
            );
            assertNotNull(root);
            assertNotNull(root.getChildren());
            assertFalse(root.getChildren().isEmpty(), "根节点应该有子节点");
        }

        @Test
        @DisplayName("case3: findRoots 返回正确的根节点映射")
        void testCase3_FindRoots() {
            DagNode root = analyzer.analyze(
                    "com.example.test.core.ClassA",
                    "methodA",
                    Arrays.asList()
            );
            DagTraverser traverser = new DagTraverser();
            DagNode leafNode = findFirstLeaf(root);
            assertNotNull(leafNode, "应该能找到叶子节点");

            List<DagNode> inputNodes = Arrays.asList(leafNode);
            Map<DagNode, List<DagNode>> rootsMap = traverser.findRoots(inputNodes);

            assertNotNull(rootsMap);
            assertTrue(rootsMap.containsKey(leafNode));
            List<DagNode> roots = rootsMap.get(leafNode);
            assertFalse(roots.isEmpty(), "叶子节点应该能找到根节点");
        }

        @Test
        @DisplayName("case4: printTree 能正确输出树形结构")
        void testCase4_PrintTree() {
            DagNode root = analyzer.analyze(
                    "com.example.test.core.ClassA",
                    "methodA",
                    Arrays.asList()
            );
            DagTraverser traverser = new DagTraverser();
            assertDoesNotThrow(() -> traverser.printTree(root), "printTree 不应该抛出异常");
        }

        @Test
        @DisplayName("case5: 共享节点场景，同一方法只创建一个 DagNode 实例")
        void testCase5_SharedNode() {
            DagNode root = analyzer.analyze(
                    "com.example.test.core.ClassShared",
                    "methodStart",
                    Arrays.asList()
            );
            assertNotNull(root);
            DagNode sharedNode = findSharedNode(root);
            assertNotNull(sharedNode, "应该能找到被共享的节点");
        }
    }

    @Nested
    @DisplayName("多态相关场景")
    class PolymorphismTests {

        @Test
        @DisplayName("case1: 普通类继承场景 - B 继承 A")
        void testCase1_ClassInheritance() {
            DagNode root = analyzer.analyze(
                    "com.example.test.polymorphism.PolyMain",
                    "testClassInheritance",
                    Arrays.asList()
            );
            assertNotNull(root);
            DagNode funcNode = findChildByName(root, "func");
            assertNotNull(funcNode, "应能找到 func 节点");
            assertEquals("com.example.test.polymorphism.PolyA", funcNode.getDeclClass());
            assertEquals("com.example.test.polymorphism.PolyB", funcNode.getImplClass());
        }

        @Test
        @DisplayName("case2: 接口实现场景 - B 实现 A")
        void testCase2_InterfaceImplementation() {
            DagNode root = analyzer.analyze(
                    "com.example.test.polymorphism.PolyMain",
                    "testInterfaceImplementation",
                    Arrays.asList()
            );
            assertNotNull(root);
            DagNode funcNode = findChildByName(root, "func");
            assertNotNull(funcNode, "应能找到 func 节点");
            assertEquals("com.example.test.polymorphism.InterfaceA", funcNode.getDeclClass());
            assertEquals("com.example.test.polymorphism.ImplB", funcNode.getImplClass());
        }

        @Test
        @DisplayName("case3: 抽象类实现场景 - B 继承抽象类 A")
        void testCase3_AbstractClassImplementation() {
            DagNode root = analyzer.analyze(
                    "com.example.test.polymorphism.PolyMain",
                    "testAbstractClassImplementation",
                    Arrays.asList()
            );
            assertNotNull(root);
            DagNode funcNode = findChildByName(root, "func");
            assertNotNull(funcNode, "应能找到 func 节点");
            assertEquals("com.example.test.polymorphism.AbstractA", funcNode.getDeclClass());
            assertEquals("com.example.test.polymorphism.ConcreteB", funcNode.getImplClass());
        }
    }

    @Nested
    @DisplayName("泛型场景")
    class GenericTests {

        @Test
        @DisplayName("case1: declClass 含有泛型，DagNode 中不应包含泛型")
        void testCase1_GenericDeclClass() {
            DagNode root = analyzer.analyze(
                    "com.example.test.generic.GenericMain",
                    "testGenericDeclClass",
                    Arrays.asList()
            );
            assertNotNull(root);
            DagNode funcNode = findChildByName(root, "genericMethod");
            assertNotNull(funcNode, "应能找到 genericMethod 节点");
            assertFalse(funcNode.getDeclClass().contains("<"), "declClass 不应包含泛型");
        }

        @Test
        @DisplayName("case2: implClass 含有泛型，DagNode 中不应包含泛型")
        void testCase2_GenericImplClass() {
            DagNode root = analyzer.analyze(
                    "com.example.test.generic.GenericMain",
                    "testGenericImplClass",
                    Arrays.asList()
            );
            assertNotNull(root);
            DagNode funcNode = findChildByName(root, "genericMethod");
            assertNotNull(funcNode, "应能找到 genericMethod 节点");
            assertFalse(funcNode.getImplClass().contains("<"), "implClass 不应包含泛型");
        }

        @Test
        @DisplayName("case3: 方法参数含泛型，funcParams 中不应包含泛型")
        void testCase3_GenericParams() {
            DagNode root = analyzer.analyze(
                    "com.example.test.generic.GenericMain",
                    "testGenericParams",
                    Arrays.asList()
            );
            assertNotNull(root);
            DagNode funcNode = findChildByName(root, "genericMethod");
            assertNotNull(funcNode, "应能找到 genericMethod 节点");
            for (String param : funcNode.getFuncParams()) {
                assertFalse(param.contains("<"), "funcParams 中不应包含泛型: " + param);
            }
        }

        @Test
        @DisplayName("case4: 复杂嵌套泛型，DagNode 中不应包含泛型")
        void testCase4_ComplexGeneric() {
            DagNode root = analyzer.analyze(
                    "com.example.test.generic.GenericMain",
                    "testComplexGeneric",
                    Arrays.asList()
            );
            assertNotNull(root);
            DagNode funcNode = findChildByName(root, "complexMethod");
            assertNotNull(funcNode, "应能找到 complexMethod 节点");
            assertFalse(funcNode.getImplClass().contains("<"), "implClass 不应包含泛型");
        }
    }

    @Nested
    @DisplayName("方法各种参数场景")
    class ParameterTests {

        @Test
        @DisplayName("case1: 无参数方法")
        void testCase1_NoParams() {
            DagNode root = analyzer.analyze(
                    "com.example.test.params.ParamMain",
                    "testNoParams",
                    Arrays.asList()
            );
            assertNotNull(root);
            DagNode funcNode = findChildByName(root, "noParams");
            assertNotNull(funcNode, "应能找到 noParams 节点");
            assertNotNull(funcNode.getFuncParams());
            assertTrue(funcNode.getFuncParams().isEmpty(), "无参数方法的 funcParams 应为空");
        }

        @Test
        @DisplayName("case2: int 参数")
        void testCase2_IntParam() {
            DagNode root = analyzer.analyze(
                    "com.example.test.params.ParamMain",
                    "testIntParam",
                    Arrays.asList()
            );
            assertNotNull(root);
            DagNode funcNode = findChildByName(root, "intParam");
            assertNotNull(funcNode, "应能找到 intParam 节点");
            assertEquals(1, funcNode.getFuncParams().size());
            assertEquals("int", funcNode.getFuncParams().get(0));
        }

        @Test
        @DisplayName("case3: String 参数")
        void testCase3_StringParam() {
            DagNode root = analyzer.analyze(
                    "com.example.test.params.ParamMain",
                    "testStringParam",
                    Arrays.asList()
            );
            assertNotNull(root);
            DagNode funcNode = findChildByName(root, "stringParam");
            assertNotNull(funcNode, "应能找到 stringParam 节点");
            assertEquals(1, funcNode.getFuncParams().size());
            assertEquals("java.lang.String", funcNode.getFuncParams().get(0));
        }

        @Test
        @DisplayName("case4: 多参数组合")
        void testCase4_MultipleParams() {
            DagNode root = analyzer.analyze(
                    "com.example.test.params.ParamMain",
                    "testMultipleParams",
                    Arrays.asList()
            );
            assertNotNull(root);
            DagNode funcNode = findChildByName(root, "multipleParams");
            assertNotNull(funcNode, "应能找到 multipleParams 节点");
            assertTrue(funcNode.getFuncParams().size() >= 2, "多参数方法应有多个参数");
        }

        @Test
        @DisplayName("case5: 数组类型参数")
        void testCase5_ArrayParam() {
            DagNode root = analyzer.analyze(
                    "com.example.test.params.ParamMain",
                    "testArrayParam",
                    Arrays.asList()
            );
            assertNotNull(root);
            DagNode funcNode = findChildByName(root, "arrayParam");
            assertNotNull(funcNode, "应能找到 arrayParam 节点");
            assertFalse(funcNode.getFuncParams().isEmpty());
            String param = funcNode.getFuncParams().get(0);
            assertTrue(param.contains("[]"), "数组参数应包含 []: " + param);
        }

        @Test
        @DisplayName("case6: 可变参数类型")
        void testCase6_VarArgsParam() {
            DagNode root = analyzer.analyze(
                    "com.example.test.params.ParamMain",
                    "testVarArgsParam",
                    Arrays.asList()
            );
            assertNotNull(root);
            DagNode funcNode = findChildByName(root, "varArgsParam");
            assertNotNull(funcNode, "应能找到 varArgsParam 节点");
            assertFalse(funcNode.getFuncParams().isEmpty());
            String param = funcNode.getFuncParams().get(0);
            assertTrue(param.contains("[]"), "可变参数应表示为数组类型: " + param);
            assertTrue(param.startsWith("java.lang."), "可变参数应使用全限定名: " + param);
        }
    }

    @Nested
    @DisplayName("循环调用场景")
    class LoopTests {

        @Test
        @DisplayName("case1: A -> B -> C -> A 循环调用")
        void testCase1_ThreeNodeLoop() {
            DagNode root = analyzer.analyze(
                    "com.example.test.loop.LoopA",
                    "methodA",
                    Arrays.asList()
            );
            assertNotNull(root);
            assertFalse(root.isIsloop(), "根节点 A 的 isloop 应为 false");

            DagNode nodeB = findChildByName(root, "methodB");
            assertNotNull(nodeB, "应能找到 B 节点");
            assertFalse(nodeB.isIsloop(), "B 的 isloop 应为 false");

            DagNode nodeC = findChildByName(nodeB, "methodC");
            assertNotNull(nodeC, "应能找到 C 节点");
            assertFalse(nodeC.isIsloop(), "C 的 isloop 应为 false");

            DagNode loopA = findChildByName(nodeC, "methodA");
            assertNotNull(loopA, "应能找到循环的 A 节点");
            assertTrue(loopA.isIsloop(), "循环的 A 的 isloop 应为 true");
        }

        @Test
        @DisplayName("case2: A -> A 自循环调用")
        void testCase2_SelfLoop() {
            DagNode root = analyzer.analyze(
                    "com.example.test.loop.SelfLoop",
                    "selfCall",
                    Arrays.asList()
            );
            assertNotNull(root);
            assertFalse(root.isIsloop(), "根节点 A 的 isloop 应为 false");

            DagNode loopNode = findChildByName(root, "selfCall");
            assertNotNull(loopNode, "应能找到自循环节点");
            assertTrue(loopNode.isIsloop(), "自循环节点的 isloop 应为 true");
        }
    }

    @Nested
    @DisplayName("不同类场景")
    class DifferentClassTests {

        @Test
        @DisplayName("case1: 普通类方法")
        void testCase1_NormalClass() {
            DagNode root = analyzer.analyze(
                    "com.example.test.classtype.NormalClass",
                    "normalMethod",
                    Arrays.asList()
            );
            assertNotNull(root);
            assertEquals("com.example.test.classtype.NormalClass", root.getImplClass());
        }

        @Test
        @DisplayName("case2: 枚举类方法")
        void testCase2_EnumClass() {
            DagNode root = analyzer.analyze(
                    "com.example.test.classtype.EnumClass",
                    "enumMethod",
                    Arrays.asList()
            );
            assertNotNull(root);
            assertEquals("com.example.test.classtype.EnumClass", root.getImplClass());
        }

        @Test
        @DisplayName("case3: 抽象类方法")
        void testCase3_AbstractClass() {
            DagNode root = analyzer.analyze(
                    "com.example.test.classtype.AbstractClassImpl",
                    "abstractMethod",
                    Arrays.asList()
            );
            assertNotNull(root);
            assertEquals("com.example.test.classtype.AbstractClassImpl", root.getImplClass());
        }
    }

    @Nested
    @DisplayName("Lambda 表达式场景")
    class LambdaTests {

        @Test
        @DisplayName("case1: Lambda 表达式调用")
        void testCase1_Lambda() {
            DagNode root = analyzer.analyze(
                    "com.example.test.lambda.LambdaMain",
                    "testLambda",
                    Arrays.asList()
            );
            assertNotNull(root);
            assertFalse(root.getChildren().isEmpty(), "Lambda 场景应有子节点");
        }
    }

    @Nested
    @DisplayName("连续调用和嵌套调用场景")
    class ChainedAndNestedTests {

        @Test
        @DisplayName("case1: 连续调用 a.func1().func2()")
        void testCase1_ChainedCall() {
            DagNode root = analyzer.analyze(
                    "com.example.test.chained.ChainedMain",
                    "testChained",
                    Arrays.asList()
            );
            assertNotNull(root);
            assertFalse(root.getChildren().isEmpty(), "连续调用应有子节点");
        }

        @Test
        @DisplayName("case1: 嵌套调用 a.func1(b.func2())")
        void testCase1_NestedCall() {
            DagNode root = analyzer.analyze(
                    "com.example.test.chained.ChainedMain",
                    "testNested",
                    Arrays.asList()
            );
            assertNotNull(root);
            assertFalse(root.getChildren().isEmpty(), "嵌套调用应有子节点");
        }
    }

    @Nested
    @DisplayName("JDK/项目类/第三方依赖混合场景")
    class MixedClassTests {

        @Test
        @DisplayName("case1: 混合调用场景，不包含 JDK 类")
        void testCase1_MixedClasses() {
            DagNode root = analyzer.analyze(
                    "com.example.test.mixed.MixedMain",
                    "testMixed",
                    Arrays.asList()
            );
            assertNotNull(root);
            assertNoJdkClasses(root, "根节点");
        }
    }

    private DagNode findFirstLeaf(DagNode node) {
        if (node.getChildren().isEmpty()) {
            return node;
        }
        return findFirstLeaf(node.getChildren().get(0));
    }

    private DagNode findSharedNode(DagNode node) {
        if (node.getParents().size() > 1) {
            return node;
        }
        for (DagNode child : node.getChildren()) {
            DagNode found = findSharedNode(child);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private DagNode findChildByName(DagNode node, String funcName) {
        for (DagNode child : node.getChildren()) {
            if (child.getFuncName().equals(funcName)) {
                return child;
            }
            // 递归查找
            DagNode found = findChildByName(child, funcName);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private void assertNoJdkClasses(DagNode node, String path) {
        String implClass = node.getImplClass();
        assertFalse(isJdkClass(implClass), path + " 不应包含 JDK 类: " + implClass);
        for (int i = 0; i < node.getChildren().size(); i++) {
            assertNoJdkClasses(node.getChildren().get(i), path + " -> " + implClass);
        }
    }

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
}

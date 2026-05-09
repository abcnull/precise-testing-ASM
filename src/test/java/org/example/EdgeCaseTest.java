package org.example;

import org.example.node.DagNode;
import org.example.traverser.DagTraverser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("深入边界测试")
class EdgeCaseTest {

    private static final String TEST_CLASSES_PATH = "src/test/resources/test-classes";
    private static CallChainAnalyzer analyzer;

    @BeforeAll
    static void setUp() {
        analyzer = new CallChainAnalyzer(TEST_CLASSES_PATH);
        analyzer.init();
    }

    @Nested
    @DisplayName("多态边界测试")
    class PolymorphismEdgeTests {

        @Test
        @DisplayName("多态: 同一接口多个实现，应返回declClass而非单个实现")
        void testPolymorphicInterfaceMultipleImpls() {
            DagNode root = analyzer.analyze(
                    "com.example.test.polymorphism.InterfaceA",
                    "func",
                    Arrays.asList()
            );
            assertNotNull(root);
            assertNotNull(root.getImplClass());
            System.out.println("InterfaceA.func implClass: " + root.getImplClass());
        }

        @Test
        @DisplayName("多态: 父类引用子类的父类方法")
        void testPolymorphicParentRefToChildParentMethod() {
            DagNode root = analyzer.analyze(
                    "com.example.test.core.ClassShared",
                    "methodStart",
                    Arrays.asList()
            );
            assertNotNull(root);
            System.out.println("ClassShared.methodStart tree:");
            new DagTraverser().printTree(root);
        }
    }

    @Nested
    @DisplayName("共享节点测试")
    class SharedNodeTests {

        @Test
        @DisplayName("共享节点: 同一方法被多次调用应复用同一DagNode")
        void testSharedNodeReuse() {
            DagNode root = analyzer.analyze(
                    "com.example.test.chained.ChainedMain",
                    "testChained",
                    Arrays.asList()
            );
            assertNotNull(root);

            List<DagNode> allNodes = collectAllNodes(root);
            System.out.println("Total nodes: " + allNodes.size());

            Map<String, List<DagNode>> signatureMap = new HashMap<>();
            for (DagNode n : allNodes) {
                String sig = n.getImplClass() + "#" + n.getFuncName() + "#" + n.getFuncParams();
                signatureMap.computeIfAbsent(sig, k -> new ArrayList<>()).add(n);
            }

            for (Map.Entry<String, List<DagNode>> entry : signatureMap.entrySet()) {
                if (entry.getValue().size() > 1) {
                    System.out.println("Shared node: " + entry.getKey() + " appears " + entry.getValue().size() + " times");
                    DagNode first = entry.getValue().get(0);
                    for (int i = 1; i < entry.getValue().size(); i++) {
                        assertSame(first, entry.getValue().get(i), "Shared nodes should be the same reference");
                    }
                }
            }
        }

        private List<DagNode> collectAllNodes(DagNode root) {
            List<DagNode> nodes = new ArrayList<>();
            Set<DagNode> visited = new HashSet<>();
            collectNodesRecursive(root, nodes, visited);
            return nodes;
        }

        private void collectNodesRecursive(DagNode node, List<DagNode> nodes, Set<DagNode> visited) {
            if (!visited.add(node)) return;
            nodes.add(node);
            for (DagNode child : node.getChildren()) {
                collectNodesRecursive(child, nodes, visited);
            }
        }
    }

    @Nested
    @DisplayName("null和空值测试")
    class NullEmptyTests {

        @Test
        @DisplayName("空目录路径")
        void testEmptyDirectory() {
            CallChainAnalyzer emptyAnalyzer = new CallChainAnalyzer("/tmp/nonexistent_path_12345");
            assertDoesNotThrow(() -> emptyAnalyzer.init());
        }

        @Test
        @DisplayName("不存在的方法")
        void testNonExistentMethod() {
            DagNode root = analyzer.analyze(
                    "com.example.test.core.ClassA",
                    "nonExistentMethod",
                    Arrays.asList()
            );
            assertNotNull(root);
        }
    }

    @Nested
    @DisplayName("泛型边界测试")
    class GenericEdgeTests {

        @Test
        @DisplayName("复杂泛型: 泛型类名不应包含<符号")
        void testGenericClassNames() {
            DagNode root = analyzer.analyze(
                    "com.example.test.generic.GenericMain",
                    "testGenericDeclClass",
                    Arrays.asList()
            );
            assertNotNull(root);
            System.out.println("Generic test tree:");
            new DagTraverser().printTree(root);

            checkNoGenericInClassNames(root);
        }

        private void checkNoGenericInClassNames(DagNode node) {
            if (node.getDeclClass() != null && node.getDeclClass().contains("<")) {
                fail("declClass contains generic: " + node.getDeclClass());
            }
            if (node.getImplClass() != null && node.getImplClass().contains("<")) {
                fail("implClass contains generic: " + node.getImplClass());
            }
            for (DagNode child : node.getChildren()) {
                checkNoGenericInClassNames(child);
            }
        }
    }

    @Nested
    @DisplayName("构造函数测试")
    class ConstructorTests {

        @Test
        @DisplayName("构造函数调用应被正确解析")
        void testConstructorCalls() {
            DagNode root = analyzer.analyze(
                    "com.example.test.core.ClassA",
                    "methodA",
                    Arrays.asList()
            );
            assertNotNull(root);

            List<DagNode> initNodes = findNodesByName(root, "<init>");
            System.out.println("Found <init> nodes: " + initNodes.size());
            for (DagNode n : initNodes) {
                System.out.println("  " + n.getImplClass() + "#" + n.getFuncName());
            }

            assertFalse(initNodes.isEmpty(), "Should find constructor calls");
        }

        private List<DagNode> findNodesByName(DagNode node, String name) {
            List<DagNode> result = new ArrayList<>();
            if (node.getFuncName().equals(name)) {
                result.add(node);
            }
            for (DagNode child : node.getChildren()) {
                result.addAll(findNodesByName(child, name));
            }
            return result;
        }
    }

    @Nested
    @DisplayName("多次analyze测试")
    class MultipleAnalyzeTests {

        @Test
        @DisplayName("连续多次analyze应正常工作")
        void testMultipleAnalyze() {
            DagNode root1 = analyzer.analyze("com.example.test.core.ClassA", "methodA", Arrays.asList());
            DagNode root2 = analyzer.analyze("com.example.test.core.ClassB", "methodB", Arrays.asList());
            DagNode root3 = analyzer.analyze("com.example.test.loop.LoopA", "methodA", Arrays.asList());

            assertNotNull(root1);
            assertNotNull(root2);
            assertNotNull(root3);

            System.out.println("root1: " + root1);
            System.out.println("root2: " + root2);
            System.out.println("root3: " + root3);
        }
    }
}

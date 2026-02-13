import javax.tools.*;
import com.sun.source.tree.*;
import com.sun.source.util.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class HalsteadParser {
    
    private static Map<String, Integer> operatorFrequency = new HashMap<>();  // f1j
    private static Map<String, Integer> operandFrequency = new HashMap<>();   // f2i
    
    private static int totalOperators = 0;  // N1
    private static int totalOperands = 0;   // N2
    
    private static Set<String> uniqueOperators = new HashSet<>();
    private static Set<String> uniqueOperands = new HashSet<>();
    
    private static boolean inIfStatement = false;
    private static boolean inForStatement = false;
    private static boolean inWhileStatement = false;
    private static boolean inDoStatement = false;
    
    public static void main(String[] args) {
        String fileName = "analyzed.java";
        if (args.length > 0) {
            fileName = args[0];
        }
        analyzeFile(fileName);
    }
    
    private static void analyzeFile(String fileName) {
        
        operatorFrequency.clear();
        operandFrequency.clear();
        uniqueOperators.clear();
        uniqueOperands.clear();
        totalOperators = 0;
        totalOperands = 0;
        
        try {
            JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
            if (compiler == null) {
                System.out.println("Ошибка: JavaCompiler не найден. Запустите с JDK.");
                return;
            }
            
            StandardJavaFileManager fileManager = compiler.getStandardFileManager(null, null, null);
            Iterable<? extends JavaFileObject> compilationUnits = 
                fileManager.getJavaFileObjectsFromStrings(Arrays.asList(fileName));
            
            JavacTask task = (JavacTask) compiler.getTask(
                null, fileManager, null, 
                Arrays.asList("-proc:none"), 
                null, compilationUnits
            );
            
            Iterable<? extends CompilationUnitTree> trees = task.parse();
            
            for (CompilationUnitTree tree : trees) {
                scanTree(tree);
            }
            
            fileManager.close();
            printResults();
            
        } catch (IOException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }
    }
    
    private static void scanTree(CompilationUnitTree tree) {
        TreeScanner<Void, Void> scanner = new TreeScanner<Void, Void>() {
            
            //операторы
            
            @Override
            public Void visitIf(IfTree node, Void p) {
                addOperator("if...else", 1); 
                return super.visitIf(node, p);
            }
            
            @Override
            public Void visitForLoop(ForLoopTree node, Void p) {
                addOperator("for", 1);
                return super.visitForLoop(node, p);
            }
            
            @Override
            public Void visitWhileLoop(WhileLoopTree node, Void p) {
                addOperator("while", 1);
                return super.visitWhileLoop(node, p);
            }
            
            @Override
            public Void visitDoWhileLoop(DoWhileLoopTree node, Void p) {
                addOperator("do...while", 1);
                return super.visitDoWhileLoop(node, p);
            }
            
            @Override
            public Void visitSwitch(SwitchTree node, Void p) {
                addOperator("switch", 1);
                return super.visitSwitch(node, p);
            }
            
            @Override
            public Void visitCase(CaseTree node, Void p) {
                addOperator("case", 1);
                return super.visitCase(node, p);
            }
            
            @Override
            public Void visitBreak(BreakTree node, Void p) {
                addOperator("break", 1);
                return super.visitBreak(node, p);
            }
            
            @Override
            public Void visitContinue(ContinueTree node, Void p) {
                addOperator("continue", 1);
                return super.visitContinue(node, p);
            }
            
            @Override
            public Void visitReturn(ReturnTree node, Void p) {
                addOperator("return", 1);
                return super.visitReturn(node, p);
            }
            
            @Override
            public Void visitAssignment(AssignmentTree node, Void p) {
                addOperator("=", 1);  
                return super.visitAssignment(node, p);
            }
            
            @Override
            public Void visitBinary(BinaryTree node, Void p) {
                String op = node.getKind().toString();
                String operator = mapBinaryOperator(op);
                addOperator(operator, 1);
                return super.visitBinary(node, p);
            }
            
            @Override
            public Void visitUnary(UnaryTree node, Void p) {
                String op = node.getKind().toString();
                String operator = mapUnaryOperator(op);
                addOperator(operator, 1);
                return super.visitUnary(node, p);
            }
            
            @Override
            public Void visitBlock(BlockTree node, Void p) {
                if (!node.isStatic()) {  
                    addOperator("{...}", 1);
                }
                return super.visitBlock(node, p);
            }
            
            @Override
            public Void visitMethodInvocation(MethodInvocationTree node, Void p) {
                addOperator("method_call", 1);
                return super.visitMethodInvocation(node, p);
            }
            
            @Override
            public Void visitNewClass(NewClassTree node, Void p) {
                addOperator("new", 1);
                return super.visitNewClass(node, p);
            }
            
            // операнды
            
            @Override
            public Void visitVariable(VariableTree node, Void p) {
                String varName = node.getName().toString();
                addOperand(varName, 1);
                return super.visitVariable(node, p);
            }
            
            @Override
            public Void visitIdentifier(IdentifierTree node, Void p) {
                String varName = node.getName().toString();
                if (!isKeyword(varName)) {
                    addOperand(varName, 1);
                }
                return super.visitIdentifier(node, p);
            }
            
            @Override
            public Void visitLiteral(LiteralTree node, Void p) {
                Object value = node.getValue();
                if (value != null) {
                    addOperand(value.toString(), 1);
                } else {
                    addOperand("null", 1);
                }
                return super.visitLiteral(node, p);
            }
            
            @Override
            public Void visitExpressionStatement(ExpressionStatementTree node, Void p) {
                addOperator(";", 1);
                return super.visitExpressionStatement(node, p);
            }
            
            @Override
            public Void visitMethod(MethodTree node, Void p) {
                return super.visitMethod(node, p);
            }
            @Override
            public Void visitParenthesized(ParenthesizedTree node, Void p) {
                addOperator("( )", 1);
                return super.visitParenthesized(node, p);
            }
        };
        
        scanner.scan(tree, null);
    }
    
    private static void addOperator(String operator, int count) {
        uniqueOperators.add(operator);
        operatorFrequency.put(operator, operatorFrequency.getOrDefault(operator, 0) + count);
        totalOperators += count;
    }
    
    private static void addOperand(String operand, int count) {
        uniqueOperands.add(operand);
        operandFrequency.put(operand, operandFrequency.getOrDefault(operand, 0) + count);
        totalOperands += count;
    }
    
    private static String mapBinaryOperator(String kind) {
        switch (kind) {
            case "PLUS": return "+";
            case "MINUS": return "-";
            case "MULTIPLY": return "*";
            case "DIVIDE": return "/";
            case "LESS_THAN": return "<";
            case "GREATER_THAN": return ">";
            case "LESS_THAN_EQUAL": return "<=";
            case "GREATER_THAN_EQUAL": return ">=";
            case "EQUAL_TO": return "==";
            case "NOT_EQUAL_TO": return "<>";
            case "AND": return "And";
            case "OR": return "Or";
            case "XOR": return "Xor";
            default: return kind;
        }
    }
    
    private static String mapUnaryOperator(String kind) {
        switch (kind) {
            case "LOGICAL_COMPLEMENT": return "Not";
            case "UNARY_PLUS": return "+";
            case "UNARY_MINUS": return "-";
            case "POSTFIX_INCREMENT": return "++";
            case "PREFIX_INCREMENT": return "++";
            case "POSTFIX_DECREMENT": return "--";
            case "PREFIX_DECREMENT": return "--";
            default: return kind;
        }
    }
    
    private static boolean isKeyword(String word) {
        Set<String> keywords = new HashSet<>(Arrays.asList(
            "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", 
            "class", "const", "continue", "default", "do", "double", "else", "enum", 
            "extends", "final", "finally", "float", "for", "goto", "if", "implements", 
            "import", "instanceof", "int", "interface", "long", "native", "new", "package", 
            "private", "protected", "public", "return", "short", "static", "strictfp", 
            "super", "switch", "synchronized", "this", "throw", "throws", "transient", 
            "try", "void", "volatile", "while"
        ));
        return keywords.contains(word);
    }
    
    private static void printResults() {
        int n1 = uniqueOperators.size();
        int n2 = uniqueOperands.size();
        int N1 = totalOperators;
        int N2 = totalOperands;
        
        int n = n1 + n2;
        int N = N1 + N2;
        
        double V = N * (Math.log(n) / Math.log(2));
        double D = (n1 / 2.0) * ((double) N2 / n2);
        double E = D * V;
        double T = E / 18;
        System.out.printf("η1 (уникальных операторов)   : %d%n", n1);
        System.out.printf("η2 (уникальных операндов)    : %d%n", n2);
        System.out.printf("N1 (всего операторов)        : %d%n", N1);
        System.out.printf("N2 (всего операндов)         : %d%n", N2);
        System.out.printf("η  (словарь программы)       : %d%n", n);
        System.out.printf("N  (длина программы)         : %d%n", N);
        System.out.printf("V  (объем)                   : %.2f%n", V);
        System.out.printf("D  (сложность)               : %.2f%n", D);
        System.out.printf("E  (усилия)                  : %.2f%n", E);
        System.out.printf("T  (время, сек)              : %.2f%n", T);
        
        System.out.println("\nДетализация операторов (f1j):");
        for (Map.Entry<String, Integer> entry : operatorFrequency.entrySet()) {
            System.out.printf("%-15s : %d%n", entry.getKey(), entry.getValue());
        }
        
        System.out.println("\nДетализация операндов (f2i): первые 20");
        int count = 0;
        for (Map.Entry<String, Integer> entry : operandFrequency.entrySet()) {
            if (count++ < 20) {
                System.out.printf("%-30s : %d%n", entry.getKey(), entry.getValue());
            }
        }
    }
}
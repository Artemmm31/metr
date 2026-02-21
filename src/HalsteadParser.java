import javax.tools.*;
import com.sun.source.tree.*;
import com.sun.source.util.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class HalsteadParser {
    
    private static Map<String, Integer> operatorFrequency = new TreeMap<>();
    private static Map<String, Integer> operandFrequency = new TreeMap<>();
    
    private static int totalOperators = 0;
    private static int totalOperands = 0;
    
    private static Set<String> uniqueOperators = new HashSet<>();
    private static Set<String> uniqueOperands = new HashSet<>();
    
    private static boolean inIfStatement = false;
    private static boolean inForStatement = false;
    private static boolean inWhileStatement = false;
    private static boolean inDoStatement = false;
    private static boolean inSwitchStatement = false;
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new HalsteadParserUI().setVisible(true);
        });
    }
    
    public static void parseFile(String fileName) {
        operatorFrequency.clear();
        operandFrequency.clear();
        uniqueOperators.clear();
        uniqueOperands.clear();
        totalOperators = 0;
        totalOperands = 0;
        
        inIfStatement = false;
        inForStatement = false;
        inWhileStatement = false;
        inDoStatement = false;
        inSwitchStatement = false;
        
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
            
        } catch (IOException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }
    }
    
    private static void scanTree(CompilationUnitTree tree) {
        TreeScanner<Void, Void> scanner = new TreeScanner<Void, Void>() {
            
            @Override
            public Void visitIf(IfTree node, Void p) {
                if (!inIfStatement) {
                    addOperator("if...else", 1);
                    inIfStatement = true;
                    super.visitIf(node, p);
                    inIfStatement = false;
                } else {
                    super.visitIf(node, p);
                }
                return null;
            }
            
            @Override
            public Void visitForLoop(ForLoopTree node, Void p) {
                if (!inForStatement) {
                    addOperator("for", 1);
                    inForStatement = true;
                    super.visitForLoop(node, p);
                    inForStatement = false;
                } else {
                    super.visitForLoop(node, p);
                }
                return null;
            }
            
            @Override
            public Void visitWhileLoop(WhileLoopTree node, Void p) {
                if (!inWhileStatement) {
                    addOperator("while", 1);
                    inWhileStatement = true;
                    super.visitWhileLoop(node, p);
                    inWhileStatement = false;
                } else {
                    super.visitWhileLoop(node, p);
                }
                return null;
            }
            
            @Override
            public Void visitDoWhileLoop(DoWhileLoopTree node, Void p) {
                if (!inDoStatement) {
                    addOperator("do...while", 1);
                    inDoStatement = true;
                    super.visitDoWhileLoop(node, p);
                    inDoStatement = false;
                } else {
                    super.visitDoWhileLoop(node, p);
                }
                return null;
            }
            
            @Override
            public Void visitSwitch(SwitchTree node, Void p) {
                if (!inSwitchStatement) {
                    addOperator("switch", 1);
                    inSwitchStatement = true;
                    super.visitSwitch(node, p);
                    inSwitchStatement = false;
                } else {
                    super.visitSwitch(node, p);
                }
                return null;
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
                addOperator(":=", 1);
                return super.visitAssignment(node, p);
            }
            
            @Override
            public Void visitCompoundAssignment(CompoundAssignmentTree node, Void p) {
                String op = node.getKind().toString();
                switch (op) {
                    case "PLUS_ASSIGNMENT": addOperator("+=", 1); break;
                    case "MINUS_ASSIGNMENT": addOperator("-=", 1); break;
                    case "MULTIPLY_ASSIGNMENT": addOperator("*=", 1); break;
                    case "DIVIDE_ASSIGNMENT": addOperator("/=", 1); break;
                    default: addOperator(op, 1);
                }
                return super.visitCompoundAssignment(node, p);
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
                addOperator("begin...end", 1);
                return super.visitBlock(node, p);
            }
            
            @Override
            public Void visitMethodInvocation(MethodInvocationTree node, Void p) {
                String methodName = node.getMethodSelect().toString();
                if (methodName.contains(".")) {
                    methodName = methodName.substring(methodName.lastIndexOf('.') + 1);
                }
                if (!methodName.equals("readln") && !methodName.equals("read") && 
                    !methodName.equals("write") && !methodName.equals("writeln")) {
                    addOperator(methodName + "()", 1);
                } else {
                    addOperator(methodName + "()", 1);
                }
                return super.visitMethodInvocation(node, p);
            }
            
            @Override
            public Void visitNewClass(NewClassTree node, Void p) {
                addOperator("new", 1);
                return super.visitNewClass(node, p);
            }
            
            @Override
            public Void visitExpressionStatement(ExpressionStatementTree node, Void p) {
                addOperator(";", 1);
                return super.visitExpressionStatement(node, p);
            }
            
            @Override
            public Void visitParenthesized(ParenthesizedTree node, Void p) {
                addOperator("( )", 1);
                return super.visitParenthesized(node, p);
            }
            
            @Override
            public Void visitVariable(VariableTree node, Void p) {
                String varName = node.getName().toString();
                addOperand(varName, 1);
                return super.visitVariable(node, p);
            }
            
            @Override
            public Void visitIdentifier(IdentifierTree node, Void p) {
                String name = node.getName().toString();
                if (!isKeyword(name) && !isMethodName(name) && !name.equals("out") && !name.equals("in") && !name.equals("System")) {
                    addOperand(name, 1);
                }
                return super.visitIdentifier(node, p);
            }
            
            @Override
            public Void visitLiteral(LiteralTree node, Void p) {
                Object value = node.getValue();
                if (value != null) {
                    if (value instanceof String) {
                        addOperand("string_literal", 1);
                    } else if (value instanceof Character) {
                        addOperand("char_literal", 1);
                    } else if (value instanceof Integer) {
                        addOperand("int_literal", 1);
                    } else if (value instanceof Double || value instanceof Float) {
                        addOperand("float_literal", 1);
                    } else if (value instanceof Boolean) {
                        addOperand("bool_literal", 1);
                    } else {
                        addOperand("literal", 1);
                    }
                } else {
                    addOperand("null", 1);
                }
                return super.visitLiteral(node, p);
            }
            
            @Override
            public Void visitMemberSelect(MemberSelectTree node, Void p) {
                String field = node.getIdentifier().toString();
                if (!isKeyword(field) && !field.equals("out") && !field.equals("in") && !field.equals("System")) {
                    addOperand(field, 1);
                }
                return super.visitMemberSelect(node, p);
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
            case "AND": return "and";
            case "OR": return "or";
            case "XOR": return "xor";
            case "REMAINDER": return "mod";
            case "LEFT_SHIFT": return "shl";
            case "RIGHT_SHIFT": return "shr";
            default: return kind.toLowerCase();
        }
    }
    
    private static String mapUnaryOperator(String kind) {
        switch (kind) {
            case "LOGICAL_COMPLEMENT": return "not";
            case "UNARY_PLUS": return "+";
            case "UNARY_MINUS": return "-";
            case "POSTFIX_INCREMENT": return "++";
            case "PREFIX_INCREMENT": return "++";
            case "POSTFIX_DECREMENT": return "--";
            case "PREFIX_DECREMENT": return "--";
            default: return kind.toLowerCase();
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
            "try", "void", "volatile", "while", "true", "false", "null"
        ));
        return keywords.contains(word);
    }
    
    private static boolean isMethodName(String name) {
        Set<String> methods = new HashSet<>(Arrays.asList(
            "main", "toString", "hashCode", "equals", "println", "print", 
            "readln", "read", "write", "writeln", "abs", "sqrt", "pow",
            "sin", "cos", "tan", "round", "floor", "ceil"
        ));
        return methods.contains(name);
    }
    
    public static int getUniqueOperatorsCount() { return uniqueOperators.size(); }
    public static int getUniqueOperandsCount() { return uniqueOperands.size(); }
    public static int getTotalOperators() { return totalOperators; }
    public static int getTotalOperands() { return totalOperands; }
    public static Map<String, Integer> getOperatorFrequency() { 
        return new TreeMap<>(operatorFrequency); 
    }
    public static Map<String, Integer> getOperandFrequency() { 
        return new TreeMap<>(operandFrequency); 
    }
}

class HalsteadParserUI extends JFrame {
    private JTextArea inputArea;
    private JTable metricsTable;
    private JTable extendedMetricsTable;
    private JTable operatorsTable;
    private JTable operandsTable;
    private DefaultTableModel metricsModel;
    private DefaultTableModel extendedMetricsModel;
    private DefaultTableModel operatorsModel;
    private DefaultTableModel operandsModel;
    private JLabel filePathLabel;
    
    public HalsteadParserUI() {
        setTitle("Halstead Metrics Parser");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);
        
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Анализ файла", createFileAnalysisPanel());
        tabbedPane.addTab("Базовые метрики", createBaseMetricsPanel());
        tabbedPane.addTab("Расширенные метрики", createExtendedMetricsPanel());
        tabbedPane.addTab("Операторы (f1j)", createOperatorsPanel());
        tabbedPane.addTab("Операнды (f2i)", createOperandsPanel());
        
        add(tabbedPane);
        
        analyzeDefaultFile();
    }
    
    private JPanel createFileAnalysisPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JPanel infoPanel = new JPanel(new BorderLayout());
        filePathLabel = new JLabel("Файл для анализа: ../analyzed.java");
        filePathLabel.setFont(new Font("Arial", Font.BOLD, 12));
        
        JButton analyzeButton = new JButton("Анализировать файл");
        analyzeButton.setFont(new Font("Arial", Font.BOLD, 14));
        analyzeButton.addActionListener(e -> analyzeDefaultFile());
        
        infoPanel.add(filePathLabel, BorderLayout.CENTER);
        infoPanel.add(analyzeButton, BorderLayout.EAST);
        
        inputArea = new JTextArea(20, 60);
        inputArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        inputArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(inputArea);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Содержимое файла analyzed.java:"));
        
        panel.add(infoPanel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private JPanel createBaseMetricsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        String[] columns = {"Метрика", "Обозначение", "Значение", "Описание"};
        metricsModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        
        metricsTable = new JTable(metricsModel);
        metricsTable.setFont(new Font("Arial", Font.PLAIN, 14));
        metricsTable.setRowHeight(25);
        
        metricsTable.getColumnModel().getColumn(0).setPreferredWidth(200);
        metricsTable.getColumnModel().getColumn(1).setPreferredWidth(80);
        metricsTable.getColumnModel().getColumn(2).setPreferredWidth(100);
        metricsTable.getColumnModel().getColumn(3).setPreferredWidth(500);
        
        JScrollPane scrollPane = new JScrollPane(metricsTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("6 базовых метрик Холстеда"));
        
        panel.add(scrollPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private JPanel createExtendedMetricsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        String[] columns = {"Метрика", "Обозначение", "Значение", "Формула", "Описание"};
        extendedMetricsModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        
        extendedMetricsTable = new JTable(extendedMetricsModel);
        extendedMetricsTable.setFont(new Font("Arial", Font.PLAIN, 14));
        extendedMetricsTable.setRowHeight(25);
        
        extendedMetricsTable.getColumnModel().getColumn(0).setPreferredWidth(150);
        extendedMetricsTable.getColumnModel().getColumn(1).setPreferredWidth(60);
        extendedMetricsTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        extendedMetricsTable.getColumnModel().getColumn(3).setPreferredWidth(150);
        extendedMetricsTable.getColumnModel().getColumn(4).setPreferredWidth(450);
        
        JScrollPane scrollPane = new JScrollPane(extendedMetricsTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Расширенные метрики Холстеда"));
        
        panel.add(scrollPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private JPanel createOperatorsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        String[] columns = {"№", "Оператор (j)", "Количество (f1j)"};
        operatorsModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        
        operatorsTable = new JTable(operatorsModel);
        operatorsTable.setFont(new Font("Monospaced", Font.PLAIN, 12));
        operatorsTable.getColumnModel().getColumn(0).setPreferredWidth(50);
        operatorsTable.getColumnModel().getColumn(1).setPreferredWidth(250);
        operatorsTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        
        JScrollPane scrollPane = new JScrollPane(operatorsTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Детализация операторов (f1j)"));
        
        panel.add(scrollPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private JPanel createOperandsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        String[] columns = {"№", "Операнд (i)", "Количество (f2i)"};
        operandsModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        
        operandsTable = new JTable(operandsModel);
        operandsTable.setFont(new Font("Monospaced", Font.PLAIN, 12));
        operandsTable.getColumnModel().getColumn(0).setPreferredWidth(50);
        operandsTable.getColumnModel().getColumn(1).setPreferredWidth(350);
        operandsTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        
        JScrollPane scrollPane = new JScrollPane(operandsTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Детализация операндов (f2i)"));
        
        panel.add(scrollPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private void analyzeDefaultFile() {
        String filePath = "../analyzed.java";
        
        try {
            Path path = Paths.get(filePath);
            if (!Files.exists(path)) {
                JOptionPane.showMessageDialog(this, 
                    "Файл не найден: " + path.toAbsolutePath() + "\nСоздайте файл analyzed.java в родительской директории.", 
                    "Ошибка", 
                    JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            String content = Files.readString(path);
            inputArea.setText(content);
            
            HalsteadParser.parseFile(filePath);
            
            updateTables();
            
            filePathLabel.setText("Файл проанализирован: " + path.toAbsolutePath());
            
            JOptionPane.showMessageDialog(this, 
                "Анализ завершен успешно!", 
                "Успех", 
                JOptionPane.INFORMATION_MESSAGE);
            
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, 
                "Ошибка при анализе: " + ex.getMessage(), 
                "Ошибка", 
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void updateTables() {
        metricsModel.setRowCount(0);
        extendedMetricsModel.setRowCount(0);
        operatorsModel.setRowCount(0);
        operandsModel.setRowCount(0);
        
        int n1 = HalsteadParser.getUniqueOperatorsCount();
        int n2 = HalsteadParser.getUniqueOperandsCount();
        int N1 = HalsteadParser.getTotalOperators();
        int N2 = HalsteadParser.getTotalOperands();
        
        addBaseMetric("Уникальные операторы", "η₁", n1, "Число уникальных операторов программы");
        addBaseMetric("Уникальные операнды", "η₂", n2, "Число уникальных операндов программы");
        addBaseMetric("Всего операторов", "N₁", N1, "Общее число операторов в программе");
        addBaseMetric("Всего операндов", "N₂", N2, "Общее число операндов в программе");
        
        int n = n1 + n2;
        int N = N1 + N2;
        
        double V = (n > 0) ? N * (Math.log(n) / Math.log(2)) : 0;
        double D = (n2 > 0 && n1 > 0) ? ((double)n1 / 2) * ((double)N2 / n2) : 0;
        double E = D * V;
        double T = (E > 0) ? E / 18 : 0;
        
        addBaseMetric("Словарь программы", "η", n, "Общее число уникальных операторов и операндов (η₁ + η₂)");
        addBaseMetric("Длина программы", "N", N, "Общее количество операторов и операндов (N₁ + N₂)");
        
        addExtendedMetric("Объем программы", "V", String.format("%.2f бит", V), 
            "V = N * log₂η", "Число битов для записи программы");
        addExtendedMetric("Сложность", "D", String.format("%.2f", D), 
            "D = (η₁/2) * (N₂/η₂)", "Сложность понимания программы");
        addExtendedMetric("Усилия", "E", String.format("%.2f", E), 
            "E = D * V", "Усилия по реализации программы");
        addExtendedMetric("Время", "T", String.format("%.2f сек", T), 
            "T = E / 18", "Время на реализацию программы");
        
        Map<String, Integer> operators = HalsteadParser.getOperatorFrequency();
        int index = 1;
        for (Map.Entry<String, Integer> entry : operators.entrySet()) {
            operatorsModel.addRow(new Object[]{index++, entry.getKey(), entry.getValue()});
        }
        
        Map<String, Integer> operands = HalsteadParser.getOperandFrequency();
        index = 1;
        for (Map.Entry<String, Integer> entry : operands.entrySet()) {
            operandsModel.addRow(new Object[]{index++, entry.getKey(), entry.getValue()});
        }
    }
    
    private void addBaseMetric(String name, String notation, Object value, String description) {
        metricsModel.addRow(new Object[]{name, notation, value, description});
    }
    
    private void addExtendedMetric(String name, String notation, String value, String formula, String description) {
        extendedMetricsModel.addRow(new Object[]{name, notation, value, formula, description});
    }
}

/* 
import javax.tools.*;
import com.sun.source.tree.*;
import com.sun.source.util.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class HalsteadParser {
    
    private static Map<String, Integer> operatorFrequency = new TreeMap<>();
    private static Map<String, Integer> operandFrequency = new TreeMap<>();
    
    private static int totalOperators = 0;
    private static int totalOperands = 0;
    
    private static Set<String> uniqueOperators = new HashSet<>();
    private static Set<String> uniqueOperands = new HashSet<>();
    
    private static boolean inIfStatement = false;
    private static boolean inForStatement = false;
    private static boolean inWhileStatement = false;
    private static boolean inDoStatement = false;
    private static boolean inSwitchStatement = false;
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new HalsteadParserUI().setVisible(true);
        });
    }
    
    public static void parseFile(String fileName) {
        operatorFrequency.clear();
        operandFrequency.clear();
        uniqueOperators.clear();
        uniqueOperands.clear();
        totalOperators = 0;
        totalOperands = 0;
        
        inIfStatement = false;
        inForStatement = false;
        inWhileStatement = false;
        inDoStatement = false;
        inSwitchStatement = false;
        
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
            
        } catch (IOException e) {
            System.out.println("Ошибка: " + e.getMessage());
        }
    }
    
    private static void scanTree(CompilationUnitTree tree) {
        TreeScanner<Void, Void> scanner = new TreeScanner<Void, Void>() {
            
            @Override
            public Void visitIf(IfTree node, Void p) {
                if (!inIfStatement) {
                    addOperator("if...else", 1);
                    inIfStatement = true;
                    super.visitIf(node, p);
                    inIfStatement = false;
                } else {
                    super.visitIf(node, p);
                }
                return null;
            }
            
            @Override
            public Void visitForLoop(ForLoopTree node, Void p) {
                if (!inForStatement) {
                    addOperator("for", 1);
                    inForStatement = true;
                    super.visitForLoop(node, p);
                    inForStatement = false;
                } else {
                    super.visitForLoop(node, p);
                }
                return null;
            }
            
            @Override
            public Void visitWhileLoop(WhileLoopTree node, Void p) {
                if (!inWhileStatement) {
                    addOperator("while", 1);
                    inWhileStatement = true;
                    super.visitWhileLoop(node, p);
                    inWhileStatement = false;
                } else {
                    super.visitWhileLoop(node, p);
                }
                return null;
            }
            
            @Override
            public Void visitDoWhileLoop(DoWhileLoopTree node, Void p) {
                if (!inDoStatement) {
                    addOperator("do...while", 1);
                    inDoStatement = true;
                    super.visitDoWhileLoop(node, p);
                    inDoStatement = false;
                } else {
                    super.visitDoWhileLoop(node, p);
                }
                return null;
            }
            
            @Override
            public Void visitSwitch(SwitchTree node, Void p) {
                if (!inSwitchStatement) {
                    addOperator("switch", 1);
                    inSwitchStatement = true;
                    super.visitSwitch(node, p);
                    inSwitchStatement = false;
                } else {
                    super.visitSwitch(node, p);
                }
                return null;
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
                addOperator(":=", 1);
                return super.visitAssignment(node, p);
            }
            
            @Override
            public Void visitCompoundAssignment(CompoundAssignmentTree node, Void p) {
                String op = node.getKind().toString();
                switch (op) {
                    case "PLUS_ASSIGNMENT": addOperator("+=", 1); break;
                    case "MINUS_ASSIGNMENT": addOperator("-=", 1); break;
                    case "MULTIPLY_ASSIGNMENT": addOperator("*=", 1); break;
                    case "DIVIDE_ASSIGNMENT": addOperator("/=", 1); break;
                    default: addOperator(op, 1);
                }
                return super.visitCompoundAssignment(node, p);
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
                addOperator("begin...end", 1);
                return super.visitBlock(node, p);
            }
            
            @Override
            public Void visitMethodInvocation(MethodInvocationTree node, Void p) {
                String methodName = node.getMethodSelect().toString();
                if (methodName.contains(".")) {
                    methodName = methodName.substring(methodName.lastIndexOf('.') + 1);
                }
                addOperator(methodName + "()", 1);
                return super.visitMethodInvocation(node, p);
            }
            
            @Override
            public Void visitNewClass(NewClassTree node, Void p) {
                addOperator("new", 1);
                return super.visitNewClass(node, p);
            }
            
            @Override
            public Void visitExpressionStatement(ExpressionStatementTree node, Void p) {
                addOperator(";", 1);
                return super.visitExpressionStatement(node, p);
            }
            
            @Override
            public Void visitParenthesized(ParenthesizedTree node, Void p) {
                addOperator("( )", 1);
                return super.visitParenthesized(node, p);
            }
            
            @Override
            public Void visitVariable(VariableTree node, Void p) {
                String varName = node.getName().toString();
                addOperand(varName, 1);
                return super.visitVariable(node, p);
            }
            
            @Override
            public Void visitIdentifier(IdentifierTree node, Void p) {
                String name = node.getName().toString();
                if (!isKeyword(name) && !isMethodName(name) && !name.equals("out") && !name.equals("in")) {
                    addOperand(name, 1);
                }
                return super.visitIdentifier(node, p);
            }
            
            @Override
            public Void visitLiteral(LiteralTree node, Void p) {
                Object value = node.getValue();
                if (value != null) {
                    if (value instanceof String) {
                        addOperand("\"" + value + "\"", 1);
                    } else if (value instanceof Character) {
                        addOperand("'" + value + "'", 1);
                    } else {
                        addOperand(value.toString(), 1);
                    }
                } else {
                    addOperand("null", 1);
                }
                return super.visitLiteral(node, p);
            }
            
            @Override
            public Void visitMemberSelect(MemberSelectTree node, Void p) {
                String field = node.getIdentifier().toString();
                if (!isKeyword(field) && !field.equals("out") && !field.equals("in")) {
                    addOperand(field, 1);
                }
                return super.visitMemberSelect(node, p);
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
            case "AND": return "and";
            case "OR": return "or";
            case "XOR": return "xor";
            case "REMAINDER": return "mod";
            case "LEFT_SHIFT": return "shl";
            case "RIGHT_SHIFT": return "shr";
            default: return kind.toLowerCase();
        }
    }
    
    private static String mapUnaryOperator(String kind) {
        switch (kind) {
            case "LOGICAL_COMPLEMENT": return "not";
            case "UNARY_PLUS": return "+";
            case "UNARY_MINUS": return "-";
            case "POSTFIX_INCREMENT": return "++";
            case "PREFIX_INCREMENT": return "++";
            case "POSTFIX_DECREMENT": return "--";
            case "PREFIX_DECREMENT": return "--";
            default: return kind.toLowerCase();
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
            "try", "void", "volatile", "while", "true", "false", "null"
        ));
        return keywords.contains(word);
    }
    
    private static boolean isMethodName(String name) {
        Set<String> methods = new HashSet<>(Arrays.asList(
            "main", "toString", "hashCode", "equals", "println", "print", 
            "readln", "read", "write", "writeln", "abs", "sqrt", "pow",
            "sin", "cos", "tan", "round", "floor", "ceil"
        ));
        return methods.contains(name);
    }
    
    public static int getUniqueOperatorsCount() { return uniqueOperators.size(); }
    public static int getUniqueOperandsCount() { return uniqueOperands.size(); }
    public static int getTotalOperators() { return totalOperators; }
    public static int getTotalOperands() { return totalOperands; }
    public static Map<String, Integer> getOperatorFrequency() { 
        return new TreeMap<>(operatorFrequency); 
    }
    public static Map<String, Integer> getOperandFrequency() { 
        return new TreeMap<>(operandFrequency); 
    }
}

class HalsteadParserUI extends JFrame {
    private JTextArea inputArea;
    private JTable metricsTable;
    private JTable extendedMetricsTable;
    private JTable operatorsTable;
    private JTable operandsTable;
    private DefaultTableModel metricsModel;
    private DefaultTableModel extendedMetricsModel;
    private DefaultTableModel operatorsModel;
    private DefaultTableModel operandsModel;
    private JLabel filePathLabel;
    
    public HalsteadParserUI() {
        setTitle("Halstead Metrics Parser");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);
        
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Анализ файла", createFileAnalysisPanel());
        tabbedPane.addTab("Базовые метрики", createBaseMetricsPanel());
        tabbedPane.addTab("Расширенные метрики", createExtendedMetricsPanel());
        tabbedPane.addTab("Операторы (f1j)", createOperatorsPanel());
        tabbedPane.addTab("Операнды (f2i)", createOperandsPanel());
        
        add(tabbedPane);
        
        analyzeDefaultFile();
    }
    
    private JPanel createFileAnalysisPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JPanel infoPanel = new JPanel(new BorderLayout());
        filePathLabel = new JLabel("Файл для анализа: ../analyzed.java");
        filePathLabel.setFont(new Font("Arial", Font.BOLD, 12));
        
        JButton analyzeButton = new JButton("Анализировать файл");
        analyzeButton.setFont(new Font("Arial", Font.BOLD, 14));
        analyzeButton.addActionListener(e -> analyzeDefaultFile());
        
        infoPanel.add(filePathLabel, BorderLayout.CENTER);
        infoPanel.add(analyzeButton, BorderLayout.EAST);
        
        inputArea = new JTextArea(20, 60);
        inputArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        inputArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(inputArea);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Содержимое файла analyzed.java:"));
        
        panel.add(infoPanel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private JPanel createBaseMetricsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        String[] columns = {"Метрика", "Обозначение", "Значение", "Описание"};
        metricsModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        
        metricsTable = new JTable(metricsModel);
        metricsTable.setFont(new Font("Arial", Font.PLAIN, 14));
        metricsTable.setRowHeight(25);
        
        metricsTable.getColumnModel().getColumn(0).setPreferredWidth(200);
        metricsTable.getColumnModel().getColumn(1).setPreferredWidth(80);
        metricsTable.getColumnModel().getColumn(2).setPreferredWidth(100);
        metricsTable.getColumnModel().getColumn(3).setPreferredWidth(500);
        
        JScrollPane scrollPane = new JScrollPane(metricsTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("6 базовых метрик Холстеда"));
        
        panel.add(scrollPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private JPanel createExtendedMetricsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        String[] columns = {"Метрика", "Обозначение", "Значение", "Формула", "Описание"};
        extendedMetricsModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        
        extendedMetricsTable = new JTable(extendedMetricsModel);
        extendedMetricsTable.setFont(new Font("Arial", Font.PLAIN, 14));
        extendedMetricsTable.setRowHeight(25);
        
        extendedMetricsTable.getColumnModel().getColumn(0).setPreferredWidth(150);
        extendedMetricsTable.getColumnModel().getColumn(1).setPreferredWidth(60);
        extendedMetricsTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        extendedMetricsTable.getColumnModel().getColumn(3).setPreferredWidth(150);
        extendedMetricsTable.getColumnModel().getColumn(4).setPreferredWidth(450);
        
        JScrollPane scrollPane = new JScrollPane(extendedMetricsTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Расширенные метрики Холстеда"));
        
        panel.add(scrollPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private JPanel createOperatorsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        String[] columns = {"№", "Оператор (j)", "Количество (f1j)"};
        operatorsModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        
        operatorsTable = new JTable(operatorsModel);
        operatorsTable.setFont(new Font("Monospaced", Font.PLAIN, 12));
        operatorsTable.getColumnModel().getColumn(0).setPreferredWidth(50);
        operatorsTable.getColumnModel().getColumn(1).setPreferredWidth(250);
        operatorsTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        
        JScrollPane scrollPane = new JScrollPane(operatorsTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Детализация операторов (f1j)"));
        
        panel.add(scrollPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private JPanel createOperandsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        String[] columns = {"№", "Операнд (i)", "Количество (f2i)"};
        operandsModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        
        operandsTable = new JTable(operandsModel);
        operandsTable.setFont(new Font("Monospaced", Font.PLAIN, 12));
        operandsTable.getColumnModel().getColumn(0).setPreferredWidth(50);
        operandsTable.getColumnModel().getColumn(1).setPreferredWidth(350);
        operandsTable.getColumnModel().getColumn(2).setPreferredWidth(120);
        
        JScrollPane scrollPane = new JScrollPane(operandsTable);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Детализация операндов (f2i)"));
        
        panel.add(scrollPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private void analyzeDefaultFile() {
        String filePath = "../analyzed.java";
        
        try {
            Path path = Paths.get(filePath);
            if (!Files.exists(path)) {
                JOptionPane.showMessageDialog(this, 
                    "Файл не найден: " + path.toAbsolutePath(), 
                    "Ошибка", 
                    JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            String content = Files.readString(path);
            inputArea.setText(content);
            
            HalsteadParser.parseFile(filePath);
            
            updateTables();
            
            filePathLabel.setText("Файл проанализирован: " + path.toAbsolutePath());
            
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, 
                "Ошибка при анализе: " + ex.getMessage(), 
                "Ошибка", 
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void updateTables() {
        metricsModel.setRowCount(0);
        extendedMetricsModel.setRowCount(0);
        operatorsModel.setRowCount(0);
        operandsModel.setRowCount(0);
        
        int n1 = HalsteadParser.getUniqueOperatorsCount();
        int n2 = HalsteadParser.getUniqueOperandsCount();
        int N1 = HalsteadParser.getTotalOperators();
        int N2 = HalsteadParser.getTotalOperands();
        
        addBaseMetric("Уникальные операторы", "η₁", n1, "Число уникальных операторов программы");
        addBaseMetric("Уникальные операнды", "η₂", n2, "Число уникальных операндов программы");
        addBaseMetric("Всего операторов", "N₁", N1, "Общее число операторов в программе");
        addBaseMetric("Всего операндов", "N₂", N2, "Общее число операндов в программе");
        
        int n = n1 + n2;
        int N = N1 + N2;
        
        double V = (n > 0) ? N * (Math.log(n) / Math.log(2)) : 0;
        double D = (n2 > 0) ? ((double)n1 / 2) * ((double)N2 / n2) : 0;
        double E = D * V;
        double T = (E > 0) ? E / 18 : 0;
        
        addBaseMetric("Словарь программы", "η", n, "Общее число уникальных операторов и операндов (η₁ + η₂)");
        addBaseMetric("Длина программы", "N", N, "Общее количество операторов и операндов (N₁ + N₂)");
        
        addExtendedMetric("Объем программы", "V", String.format("%.2f бит", V), 
            "V = N * log₂η", "Число битов для записи программы");
        addExtendedMetric("Сложность", "D", String.format("%.2f", D), 
            "D = (η₁/2) * (N₂/η₂)", "Сложность понимания программы");
        addExtendedMetric("Усилия", "E", String.format("%.2f", E), 
            "E = D * V", "Усилия по реализации программы");
        addExtendedMetric("Время", "T", String.format("%.2f сек", T), 
            "T = E / 18", "Время на реализацию программы");
        
        Map<String, Integer> operators = HalsteadParser.getOperatorFrequency();
        int index = 1;
        for (Map.Entry<String, Integer> entry : operators.entrySet()) {
            operatorsModel.addRow(new Object[]{index++, entry.getKey(), entry.getValue()});
        }
        
        Map<String, Integer> operands = HalsteadParser.getOperandFrequency();
        index = 1;
        for (Map.Entry<String, Integer> entry : operands.entrySet()) {
            operandsModel.addRow(new Object[]{index++, entry.getKey(), entry.getValue()});
        }
    }
    
    private void addBaseMetric(String name, String notation, Object value, String description) {
        metricsModel.addRow(new Object[]{name, notation, value, description});
    }
    
    private void addExtendedMetric(String name, String notation, String value, String formula, String description) {
        extendedMetricsModel.addRow(new Object[]{name, notation, value, formula, description});
    }
}
*/
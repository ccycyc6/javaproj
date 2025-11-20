package com.functionplotter.parser;

import java.util.ArrayList;
import java.util.List;

import net.objecthunter.exp4j.Expression;
import net.objecthunter.exp4j.ExpressionBuilder;
import net.objecthunter.exp4j.function.Function;

/**
 * 强化版函数解析器：支持大量数学表达式
 * 基于 exp4j
 */
public class ExpressionParser {

    private final List<Expression> expressions;
    private final List<String> expressionStrings;
    private final List<Boolean> validExpressions;
    private final List<String> errors;

    // ==== 自定义扩展函数 ====

    // 多参数函数
    private static final Function MAX = new Function("max", 2) {
        @Override
        public double apply(double... args) {
            return Math.max(args[0], args[1]);
        }
    };

    private static final Function MIN = new Function("min", 2) {
        @Override
        public double apply(double... args) {
            return Math.min(args[0], args[1]);
        }
    };

    private static final Function CLAMP = new Function("clamp", 3) {
        @Override
        public double apply(double... args) {
            return Math.max(args[1], Math.min(args[0], args[2]));
        }
    };

    // 单参数激活函数
    private static final Function RELU = new Function("relu", 1) {
        @Override
        public double apply(double... args) {
            return Math.max(0, args[0]);
        }
    };

    private static final Function SIGMOID = new Function("sigmoid", 1) {
        @Override
        public double apply(double... args) {
            return 1.0 / (1.0 + Math.exp(-args[0]));
        }
    };

    private static final Function STEP = new Function("step", 1) {
        @Override
        public double apply(double... args) {
            return args[0] >= 0 ? 1.0 : 0.0;
        }
    };

    public ExpressionParser() {
        expressions = new ArrayList<>();
        expressionStrings = new ArrayList<>();
        validExpressions = new ArrayList<>();
        errors = new ArrayList<>();
    }

    /** 新增/更新表达式 */
    public boolean setExpression(int index, String exprString) {
        while (expressions.size() <= index) {
            expressions.add(null);
            expressionStrings.add("");
            validExpressions.add(false);
            errors.add("");
        }

        expressionStrings.set(index, exprString);

        try {
            Expression exp = new ExpressionBuilder(exprString)
                    .variable("x")
                    .function(MAX)
                    .function(MIN)
                    .function(CLAMP)
                    .function(RELU)
                    .function(SIGMOID)
                    .function(STEP)
                    .build();

            expressions.set(index, exp);
            validExpressions.set(index, true);
            errors.set(index, "");

            return true;

        } catch (Exception e) {
            expressions.set(index, null);
            validExpressions.set(index, false);
            errors.set(index, e.getMessage());
            return false;
        }
    }

    /** 计算单点 */
    public double evaluate(int index, double x) throws Exception {
        if (!isValid(index))
            throw new Exception("表达式无效: " + errors.get(index));

        Expression exp = expressions.get(index);

        try {
            return exp.setVariable("x", x).evaluate();
        } catch (Exception e) {
            throw new Exception("计算错误: " + e.getMessage());
        }
    }

    /** 批量计算 */
    public double[] evaluateRange(int index, double[] xs) {
        double[] ys = new double[xs.length];
        if (!isValid(index))
            return ys;

        Expression exp = expressions.get(index);

        for (int i = 0; i < xs.length; i++) {
            try {
                ys[i] = exp.setVariable("x", xs[i]).evaluate();
            } catch (Exception e) {
                ys[i] = Double.NaN;
            }
        }

        return ys;
    }

    public boolean isValid(int index) {
        return index < validExpressions.size() && validExpressions.get(index);
    }

    public void clearAll() {
        expressions.clear();
        expressionStrings.clear();
        validExpressions.clear();
        errors.clear();
    }

    /** UI展示的支持函数 */
    public static String[] getSupportedFunctions() {
        return new String[]{
                "基本运算: +, -, *, /, ^",
                "三角函数: sin, cos, tan, asin, acos, atan",
                "双曲: sinh, cosh, tanh",
                "指数对数: exp, log, log10",
                "取整: floor, ceil",
                "绝对值: abs",
                "常数: pi, e",
                "比较: max(a,b), min(a,b)",
                "范围: clamp(x,a,b)",
                "激活函数: relu, sigmoid, step"
        };
    }
}
